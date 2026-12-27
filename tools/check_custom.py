# -*- coding: utf-8 -*-
"""校验 W6 自定义内容包（一个 zip = 一个拓展包或一个独立自定义科目）。

用法（仓库根目录）：
    python tools/check_custom.py 我的拓展包.zip

规则与 App 内置校验一致（见 docs/内容格式规范.md）；另外复用 tools/formulas.py 的公式体检
（含 LaTeX 白名单）做更严格的公式检查。退出码：0 通过，1 有错，2 用法/读取失败。
"""
import json
import os
import sys
import zipfile

TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
sys.path.insert(0, TOOLS)
try:
    from formulas import validate_output
except Exception:          # 极端情况下仓库不完整也不崩
    validate_output = None

DATA_VERSION = 17
MAX_NODES = 5000
MAX_DEPTH = 6
MAX_BODY = 20000
MAX_NAME = 60
MAX_PACK_NAME = 30
MAX_TEXT = 20000
MAX_ZIP_BYTES = 20 * 1024 * 1024
MAX_TOTAL_BYTES = 50 * 1024 * 1024
MAX_ENTRY_BYTES = 10 * 1024 * 1024
MAX_ENTRIES = 2000
MAX_FORMULA_NOTE = 120
MIN_UID = 6
MAX_UID = 64
MAX_NODE_ID = 80

OFFICIAL_KEYS = ["chinese", "math", "english", "physics", "chem", "bio", "politics", "history", "geography"]
ALLOWED_IMAGES = (".png", ".jpg", ".jpeg", ".webp")
ALLOWED_ACTIONS = ("daily", "wordbook", "search")
ALLOWED_TONES = ("head", "body", "note")
ALLOWED_LEVELS = ("", "教材", "结论")


def is_six(s):
    return len(s) == 6 and all('0' <= c <= '9' for c in s)


def stable_key(node_id):
    if not node_id:
        return ""
    return "-".join(seg for seg in node_id.split("-") if not is_six(seg))


def has_six_segment(text):
    return any(is_six(seg) for seg in (text or "").split("-"))


def is_official_key(s):
    return s in OFFICIAL_KEYS


def is_new_node_id(node_id):
    if not isinstance(node_id, str) or not node_id.startswith("u-"):
        return False
    if not (4 <= len(node_id) <= MAX_NODE_ID):
        return False
    if any(not ('a' <= c <= 'z' or '0' <= c <= '9' or c == '-') for c in node_id[2:]):
        return False
    return not has_six_segment(node_id)


def is_any_node_id(node_id):
    if not isinstance(node_id, str) or not (1 <= len(node_id) <= 100):
        return False
    return all(('A' <= c <= 'Z') or ('a' <= c <= 'z') or ('0' <= c <= '9') or c == '-' for c in node_id)


def is_uid(uid):
    if not isinstance(uid, str) or not (MIN_UID <= len(uid) <= MAX_UID):
        return False
    if uid[0] == '-' or uid[-1] == '-':
        return False
    if any(not ('a' <= c <= 'z' or '0' <= c <= '9' or c == '-') for c in uid):
        return False
    return not has_six_segment(uid) and not is_official_key(uid)


def is_image_rel(rel):
    if not isinstance(rel, str) or not rel.startswith("img/") or len(rel) <= 4:
        return False
    if "\\" in rel or "\0" in rel:
        return False
    parts = rel.split("/")
    if any(p in ("", ".", "..") for p in parts):
        return False
    return rel.lower().endswith(ALLOWED_IMAGES)


def has_formula_feature(meta):
    fs = meta.get("features") if isinstance(meta, dict) else None
    return isinstance(fs, list) and "formula" in fs


def validate_meta(meta, errors):
    if not isinstance(meta, dict):
        errors.append("subject.json 不是 JSON 对象")
        return
    if meta.get("v") != DATA_VERSION:
        errors.append("subject.json 的 v 必须是 %d（当前 %r）" % (DATA_VERSION, meta.get("v")))
    kind = meta.get("kind")
    if kind not in ("extension", "subject"):
        errors.append("kind 必须是 extension（拓展包）或 subject（独立自定义科目）")
    uid = meta.get("uid")
    if not isinstance(uid, str) or not uid:
        errors.append("缺少 uid")
    elif not is_uid(uid):
        errors.append("uid 非法：需 6–64 位小写字母/数字/连字符，首尾不能是连字符，不能含 6 位纯数字段，且不能占用官方科目 UID（当前 %r）" % uid)
    name = meta.get("name")
    if not isinstance(name, str) or not name.strip():
        errors.append("缺少 name")
    elif len(name) > MAX_PACK_NAME:
        errors.append("name 不能超过 %d 个字" % MAX_PACK_NAME)
    if kind == "extension":
        ext = meta.get("extends")
        if not ext:
            errors.append("拓展包必须用 extends 显式声明是哪个官方科目的拓展包")
        elif ext not in OFFICIAL_KEYS:
            errors.append("extends 必须是官方科目 key（chinese/math/english/physics/chem/bio/politics/history/geography），当前 %r" % ext)
        if isinstance(meta.get("s"), str) and meta.get("s"):
            errors.append("拓展包不要写 s，请用 extends 指定底包")
    elif kind == "subject":
        s = meta.get("s")
        if not isinstance(s, str) or not re_fullmatch(r"[a-z0-9][a-z0-9-]{0,31}", s):
            errors.append("独立自定义科目的 s 只能用小写字母/数字/连字符，1–32 字符")
        elif is_official_key(s):
            errors.append("独立自定义科目的 s 不能是官方科目 key：%s" % s)
        if isinstance(meta.get("extends"), str) and meta.get("extends"):
            errors.append("独立自定义科目不要写 extends")
    if "features" in meta and meta["features"] is not None:
        fs = meta["features"]
        if not isinstance(fs, list):
            errors.append("features 必须是数组")
        else:
            seen = set()
            for f in fs:
                if not isinstance(f, str) or f != "formula":
                    errors.append("自定义内容只开放 formula 功能入口，不支持 features：%r" % (f,))
                elif f in seen:
                    errors.append("features 重复：formula")
                else:
                    seen.add(f)


def re_fullmatch(pattern, text):
    import re
    return isinstance(text, str) and re.fullmatch(pattern, text) is not None


def validate_extra_blocks(blocks, path, folder, refs, errors, require_name=True):
    if not isinstance(blocks, list):
        errors.append("%s 必须是数组" % path)
        return
    for i, b in enumerate(blocks):
        bp = "%s[%d]" % (path, i)
        if not isinstance(b, dict):
            errors.append("%s 不是对象" % bp)
            continue
        name = b.get("name")
        if require_name and (not isinstance(name, str) or not name.strip()):
            errors.append("%s 缺少 name" % bp)
        items = b.get("items")
        if not isinstance(items, list) or not items:
            errors.append("%s 缺少 items 或为空" % bp)
            continue
        for j, it in enumerate(items):
            ip = "%s.items[%d]" % (bp, j)
            if not isinstance(it, dict):
                errors.append("%s 不是对象" % ip)
                continue
            lines = it.get("lines")
            if not isinstance(lines, list) or not lines:
                errors.append("%s 缺少 lines 或为空" % ip)
                continue
            for k, ln in enumerate(lines):
                lp = "%s.lines[%d]" % (ip, k)
                if not isinstance(ln, dict):
                    errors.append("%s 不是对象" % lp)
                    continue
                tone = ln.get("tone", "")
                if tone not in ("",) + ALLOWED_TONES:
                    errors.append("%s 的 tone 只能是 head/body/note 或省略" % lp)
                text = ln.get("text", "")
                if not isinstance(text, str):
                    errors.append("%s 的 text 必须是字符串" % lp)
                    text = ""
                if len(text) > MAX_TEXT:
                    errors.append("%s 的 text 超过 %d 字" % (lp, MAX_TEXT))
                has_img = False
                if "imgs" in ln and ln["imgs"] is not None:
                    imgs = ln["imgs"]
                    if not isinstance(imgs, list):
                        errors.append("%s 的 imgs 必须是数组" % lp)
                    else:
                        for z, rel in enumerate(imgs):
                            if not is_image_rel(rel):
                                errors.append("%s.imgs[%d] 必须是以 img/ 开头的相对路径，且 png/jpg/jpeg/webp" % (lp, z))
                            else:
                                refs.append(folder + "/" + rel)
                                has_img = True
                if not text.strip() and not has_img:
                    errors.append("%s 需要 text 或 imgs" % lp)


def validate_nodes(nodes_file, kind, errors):
    out = {"count": 0, "maxDepth": 0, "leafStableIds": set(), "imageRefs": []}
    if not isinstance(nodes_file, dict):
        errors.append("缺少 knowledge/nodes.json 或不是 JSON 对象")
        return out
    if nodes_file.get("v") != DATA_VERSION:
        errors.append("knowledge/nodes.json 的 v 必须是 %d（当前 %r）" % (DATA_VERSION, nodes_file.get("v")))
    roots = nodes_file.get("nodes")
    if not isinstance(roots, list) or not roots:
        errors.append("knowledge/nodes.json 缺少 nodes 或为空")
        return out
    subject_kind = kind == "subject"
    seen = set()

    def walk(n, path, depth, under_new):
        out["count"] += 1
        out["maxDepth"] = max(out["maxDepth"], depth)
        if depth > MAX_DEPTH:
            errors.append("%s 层级超过上限 %d 层" % (path, MAX_DEPTH))
        if not isinstance(n, dict):
            errors.append("%s 不是对象" % path)
            return
        node_id = n.get("id", "")
        if not isinstance(node_id, str) or not node_id:
            errors.append("%s 缺少 id" % path)
            node_id = ""
        else:
            if under_new:
                if not is_new_node_id(node_id):
                    errors.append("%s 的新节点 id 非法（必须以 u- 开头、只用小写字母/数字/连字符、不含 6 位数字段）：%s" % (path, node_id))
            elif not is_any_node_id(node_id):
                errors.append("%s 的 id 非法：%s" % (path, node_id))
            k = stable_key(node_id)
            if k in seen:
                errors.append("%s 节点 id 重复（稳定编号）：%s" % (path, node_id))
            seen.add(k)
        name = n.get("name", "")
        if not isinstance(name, str) or not name.strip():
            errors.append("%s 缺少 name" % path)
        elif len(name) > MAX_NAME:
            errors.append("%s 的 name 不能超过 %d 个字" % (path, MAX_NAME))
        if "children" in n and n["children"] is not None:
            kids = n["children"]
            if not isinstance(kids, list):
                errors.append("%s 的 children 必须是数组" % path)
                return
            if not kids:
                errors.append("%s 分组 children 不能为空" % path)
                return
            for j, co in enumerate(kids):
                walk(co, "%s.children[%d]" % (path, j), depth + 1, under_new)
            return
        action = n.get("action", "")
        if action:
            if action not in ALLOWED_ACTIONS:
                errors.append("%s 的 action 只能是 daily/wordbook/search" % path)
        body = n.get("body", "")
        if not isinstance(body, str):
            errors.append("%s 的 body 必须是字符串" % path)
            body = ""
        if not action and not body.strip():
            errors.append("%s 叶子需要 body 或 action" % path)
        if len(body) > MAX_BODY:
            errors.append("%s 正文超过 %d 字" % (path, MAX_BODY))
        if "star" in n and n["star"] is not None:
            st = n["star"]
            if isinstance(st, bool) or not isinstance(st, int):
                errors.append("%s 的 star 必须是 0–3 的数字" % path)
            elif not (0 <= st <= 3):
                errors.append("%s 的 star 只能是 0–3" % path)
        if "d" in n and n["d"] is not None:
            d = n["d"]
            if not isinstance(d, str) or (d and not is_six(d)):
                errors.append("%s 的 d 必须是 6 位日期字符串（如 261228）" % path)
        img = n.get("img", "")
        if isinstance(img, str) and img:
            if not is_image_rel(img):
                errors.append("%s 的 img 必须是以 img/ 开头的相对路径，且 png/jpg/jpeg/webp" % path)
            else:
                out["imageRefs"].append("knowledge/" + img)
        elif "img" in n and n["img"] is not None and not isinstance(img, str):
            errors.append("%s 的 img 必须是字符串" % path)
        if "extra" in n and n["extra"] is not None:
            validate_extra_blocks(n["extra"], path + ".extra", "knowledge", out["imageRefs"], errors)
        if node_id:
            out["leafStableIds"].add(stable_key(node_id))

    for i, root in enumerate(roots):
        if not isinstance(root, dict):
            errors.append("nodes[%d] 不是对象" % i)
            continue
        rid = root.get("id", "")
        under_new = subject_kind or (isinstance(rid, str) and rid.startswith("u-"))
        walk(root, "nodes[%d]" % i, 1, under_new)
    if out["count"] > MAX_NODES:
        errors.append("节点总数超过上限 %d（当前 %d）" % (MAX_NODES, out["count"]))
    return out


def validate_examples(examples, node_check, errors):
    if examples is None:
        return
    if not isinstance(examples, dict):
        errors.append("examples/examples.json 不是 JSON 对象")
        return
    if examples.get("v") != DATA_VERSION:
        errors.append("examples/examples.json 的 v 必须是 %d（当前 %r）" % (DATA_VERSION, examples.get("v")))
    blocks = examples.get("blocks")
    if not isinstance(blocks, list):
        errors.append("examples/examples.json 缺少 blocks")
        return
    for i, b in enumerate(blocks):
        bp = "examples.blocks[%d]" % i
        if not isinstance(b, dict):
            errors.append("%s 不是对象" % bp)
            continue
        node = b.get("node", "")
        if not isinstance(node, str) or not node:
            errors.append("%s 缺少 node" % bp)
        elif stable_key(node) not in node_check["leafStableIds"]:
            errors.append("%s 的 node 不在本包的叶子节点里：%s" % (bp, node))
        name = b.get("name", "")
        if not isinstance(name, str) or not name.strip():
            errors.append("%s 缺少 name" % bp)
        items = b.get("items")
        if not isinstance(items, list) or not items:
            errors.append("%s 缺少 items 或为空" % bp)
            continue
        tmp = {"name": name or "x", "items": items}
        validate_extra_blocks([tmp], bp, "examples", node_check["imageRefs"], errors)


def validate_formulas(formulas, errors):
    if formulas is None:
        return
    if not isinstance(formulas, dict):
        errors.append("modules/formulas.json 不是 JSON 对象")
        return
    if validate_output is not None:
        def add(kind, msg):
            errors.append("【%s】%s" % (kind, msg))
        validate_output("formulas", formulas, add)
        return
    if formulas.get("v") != 1:
        errors.append("modules/formulas.json 的 v 必须是 1")
    groups = formulas.get("groups")
    if not isinstance(groups, list) or not groups:
        errors.append("modules/formulas.json 缺少 groups 或为空")
        return
    gnames, inames = set(), set()
    for i, g in enumerate(groups):
        if not isinstance(g, dict):
            errors.append("formulas.groups[%d] 不是对象" % i)
            continue
        gn = g.get("name", "")
        if not isinstance(gn, str) or not gn.strip():
            errors.append("formulas.groups[%d] 缺少 name" % i)
        elif gn.strip() in gnames:
            errors.append("公式分组重名：%s" % gn.strip())
        else:
            gnames.add(gn.strip())
        items = g.get("items")
        if not isinstance(items, list) or not items:
            errors.append("formulas.groups[%d] 缺少 items 或为空" % i)
            continue
        for j, it in enumerate(items):
            ip = "formulas.groups[%d].items[%d]" % (i, j)
            if not isinstance(it, dict):
                errors.append("%s 不是对象" % ip)
                continue
            nm = it.get("name", "")
            if not isinstance(nm, str) or not nm.strip():
                errors.append("%s 缺少 name" % ip)
            elif nm.strip() in inames:
                errors.append("公式名称重复：%s" % nm.strip())
            else:
                inames.add(nm.strip())
            f = it.get("f", "")
            if not isinstance(f, str) or not f.strip():
                errors.append("%s 缺少 f" % ip)
            elif "$" in f:
                errors.append("%s 的 f 不能带 $：%s" % (ip, nm))
            note = it.get("note", "") or ""
            if not isinstance(note, str):
                errors.append("%s 的 note 必须是字符串" % ip)
            elif len(note) > MAX_FORMULA_NOTE:
                errors.append("%s 的 note 不能超过 %d 字" % (ip, MAX_FORMULA_NOTE))
            lv = it.get("level", "")
            if lv not in ALLOWED_LEVELS:
                errors.append("%s 的 level 只能是 教材 / 结论" % ip)


def check_zip(zip_path):
    errors = []
    warnings = []
    if not os.path.isfile(zip_path):
        return [], ["找不到文件：%s" % zip_path], warnings
    size = os.path.getsize(zip_path)
    if size > MAX_ZIP_BYTES:
        return [], ["zip 文件太大（上限 20MB）"], warnings
    files = {}
    try:
        z = zipfile.ZipFile(zip_path)
    except Exception as e:
        return [], ["不是有效的 zip 文件：%s" % e], warnings
    try:
        infos = z.infolist()
        if len(infos) > MAX_ENTRIES:
            errors.append("压缩包条目太多（上限 %d）" % MAX_ENTRIES)
        total = 0
        seen = set()
        for zi in infos:
            name = zi.filename
            if not name:
                errors.append("压缩包里有空路径")
                continue
            if name.startswith("/") or "\\" in name or "\0" in name:
                errors.append("压缩包路径非法：%s" % name)
                continue
            if ".." in name.split("/") or "." in name.split("/") or "" in name.split("/"):
                if not name.endswith("/"):
                    errors.append("压缩包路径非法：%s" % name)
                    continue
            if zi.is_dir() or name.endswith("/"):
                continue
            if name in seen:
                errors.append("压缩包里有重复条目：%s" % name)
                continue
            seen.add(name)
            allowed = name in ("subject.json", "knowledge/nodes.json", "examples/examples.json", "modules/formulas.json") \
                or (name.startswith("knowledge/img/") or name.startswith("examples/img/"))
            if not allowed:
                errors.append("压缩包内有未识别的文件：%s" % name)
                continue
            if (name.startswith("knowledge/img/") or name.startswith("examples/img/")) and not name.lower().endswith(ALLOWED_IMAGES):
                errors.append("图片格式不支持：%s" % name)
                continue
            try:
                with z.open(zi) as fp:
                    chunks = []
                    entry_bytes = 0
                    while True:
                        chunk = fp.read(65536)
                        if not chunk:
                            break
                        entry_bytes += len(chunk)
                        total += len(chunk)
                        if entry_bytes > MAX_ENTRY_BYTES:
                            errors.append("压缩包内单个文件太大（上限 10MB）：%s" % name)
                            break
                        if total > MAX_TOTAL_BYTES:
                            errors.append("压缩包解压后总大小超过上限（50MB）")
                            break
                        chunks.append(chunk)
                    files[name] = b"".join(chunks)
            except Exception as e:
                errors.append("读取压缩包内的 %s 失败：%s" % (name, e))
        if errors:
            return files, errors, warnings
        if "subject.json" not in files or "knowledge/nodes.json" not in files:
            errors.append("压缩包里缺少 subject.json 或 knowledge/nodes.json")
            return files, errors, warnings
        try:
            meta = json.loads(files["subject.json"].decode("utf-8"))
            nodes = json.loads(files["knowledge/nodes.json"].decode("utf-8"))
            examples = json.loads(files["examples/examples.json"].decode("utf-8")) if "examples/examples.json" in files else None
            formulas = json.loads(files["modules/formulas.json"].decode("utf-8")) if "modules/formulas.json" in files else None
        except Exception as e:
            errors.append("JSON 解析失败：%s" % e)
            return files, errors, warnings
        validate_meta(meta, errors)
        kind = meta.get("kind") if isinstance(meta, dict) else ""
        node_check = validate_nodes(nodes, kind, errors)
        validate_examples(examples, node_check, errors)
        validate_formulas(formulas, errors)
        has_formula = has_formula_feature(meta)
        if has_formula and formulas is None:
            errors.append('features 声明了 formula，但缺少 modules/formulas.json')
        if not has_formula and formulas is not None:
            errors.append('包含 modules/formulas.json 时 features 必须声明 formula')
        for ref in node_check["imageRefs"]:
            if ref not in files:
                errors.append("引用的图片不存在：%s" % ref)
        # 与仓库当前官方底包对照（如果存在）
        if isinstance(meta, dict) and kind == "extension" and isinstance(meta.get("extends"), str):
            base = meta["extends"]
            base_nodes_path = os.path.join(ROOT, "app", "src", "main", "assets", "data", base, "knowledge", "nodes.json")
            if os.path.isfile(base_nodes_path):
                try:
                    base_nodes = json.load(open(base_nodes_path, encoding="utf-8"))
                    base_ids = set()

                    def collect(arr):
                        for nd in arr or []:
                            if not isinstance(nd, dict):
                                continue
                            nid = nd.get("id", "")
                            if isinstance(nid, str) and nid:
                                base_ids.add(stable_key(nid))
                            if isinstance(nd.get("children"), list):
                                collect(nd["children"])
                    collect(base_nodes.get("nodes"))
                    roots = nodes.get("nodes") if isinstance(nodes, dict) else []
                    for i, nd in enumerate(roots or []):
                        if not isinstance(nd, dict):
                            continue
                        nid = nd.get("id", "")
                        if isinstance(nid, str) and nid and not nid.startswith("u-") and stable_key(nid) not in base_ids:
                            errors.append("覆盖目标不存在：底包 %s 里没有节点 %s" % (base, nid))
                    base_formula_path = os.path.join(ROOT, "app", "src", "main", "assets", "data", base, "modules", "formulas.json")
                    if formulas is not None and os.path.isfile(base_formula_path):
                        try:
                            bf = json.load(open(base_formula_path, encoding="utf-8"))
                            base_groups = {g.get("name") for g in bf.get("groups", []) if isinstance(g, dict)}
                            for g in formulas.get("groups", []):
                                if isinstance(g, dict) and g.get("name") in base_groups:
                                    errors.append("公式分组重名：底包里已有「%s」" % g.get("name"))
                        except Exception:
                            pass
                except Exception as e:
                    warnings.append("读取官方底包数据失败，跳过覆盖目标核对：%s" % e)
            else:
                warnings.append("仓库里没有官方底包 %s 的展开数据，跳过覆盖目标核对（App 导入时仍会检查）" % base)
        return files, errors, warnings
    finally:
        z.close()


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    if len(argv) != 1 or argv[0] in ("-h", "--help"):
        print("用法：python tools/check_custom.py <自定义内容包.zip>")
        return 2
    files, errors, warnings = check_zip(argv[0])
    for w in warnings:
        print("提示：" + w)
    if errors:
        print("校验失败（%d 处）：" % len(errors))
        for e in errors:
            print("  - " + e)
        return 1
    meta = None
    node_count = 0
    if "subject.json" in files:
        try:
            meta = json.loads(files["subject.json"].decode("utf-8"))
        except Exception:
            pass
    if "knowledge/nodes.json" in files:
        try:
            nf = json.loads(files["knowledge/nodes.json"].decode("utf-8"))

            def _cnt(arr):
                n = 0
                for nd in arr or []:
                    if not isinstance(nd, dict):
                        continue
                    n += 1
                    if isinstance(nd.get("children"), list):
                        n += _cnt(nd["children"])
                return n
            node_count = _cnt(nf.get("nodes"))
        except Exception:
            pass
    if isinstance(meta, dict):
        print("校验通过：%s包「%s」%s（uid=%s，%d 个节点，%d 个文件）" % (
            "拓展" if meta.get("kind") == "extension" else "独立自定义科目",
            meta.get("name", ""), ("→ " + str(meta.get("extends"))) if meta.get("kind") == "extension" else ("s=" + str(meta.get("s"))),
            meta.get("uid", ""), node_count, len(files)))
    else:
        print("校验通过")
    return 0


if __name__ == "__main__":
    sys.exit(main())
