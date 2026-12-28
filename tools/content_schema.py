# -*- coding: utf-8 -*-
"""W5 内容源 schema 校验（九科 tree.json 的节点树）。

在构建之前把坏内容拦下来：节点/分组/叶子/extra/items/图片引用字段与类型、
以及 LaTeX 写法（先按构建同款规则做规范化再体检，与构建后的 check_data 一致）。

用法（仓库根）：
    python tools/content_schema.py [科目key ...]   # 校验源文件；不写任何文件
也作为 content_store.save_tree/load_tree 的内置校验。
"""
import os
import re
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
sys.path.insert(0, TOOLS)

from latex_spec import audit_text
import latex_migrate as LM

SUBJECT_KEYS = ["chinese", "math", "english", "physics", "chem", "bio", "politics", "history", "geography"]
_GROUP_KEYS = {"name", "children"}
_LEAF_KEYS = {"name", "body", "extra", "lvl", "img", "daily"}
_EXTRA_KEYS = {"name", "unit", "mark", "items"}
_ITEM_KEYS = {"lines"}
_LINE_KEYS = {"tag", "text", "tone", "imgs"}
_ALLOWED_LEVELS = (0, 1, 2, 3)
_ALLOWED_TONES = ("head", "body", "note", "")
_IMG_EXTS = (".png", ".jpg", ".jpeg", ".webp")

# 与 build_authored.latexify 同一套简化规则（构建前体检用；不引入 build_authored 避免循环依赖）
_SUP_MAP = {'⁰': '0', '¹': '1', '²': '2', '³': '3', '⁴': '4',
            '⁵': '5', '⁶': '6', '⁷': '7', '⁸': '8', '⁹': '9',
            '⁺': '+', '⁻': '-'}


def _latexify(s):
    if not s:
        return s
    s = re.sub(r'[⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻]+',
               lambda m: '^{' + ''.join(_SUP_MAP[c] for c in m.group(0)) + '}', s)
    s = re.sub(r'(?<![A-Za-z\\_])([A-Za-z]+)(\d+)',
               lambda m: m.group(1) + '_{' + m.group(2) + '}', s)
    s = re.sub(r'\)(\d+)', lambda m: ')_{' + m.group(1) + '}', s)
    return s


def normalized_for_audit(s):
    """与 build_authored 的文本规范化方向一致：normalize → latexify → migrate。"""
    return LM.migrate_text(_latexify(LM.normalize_text(s)))


def _image_rel_ok(rel):
    if not isinstance(rel, str) or not rel.startswith("img/") or len(rel) <= 4:
        return False
    if "\\" in rel or "\0" in rel or rel.startswith("/"):
        return False
    if any(p in ("", ".", "..") for p in rel.split("/")):
        return False
    return rel.lower().endswith(_IMG_EXTS)


def validate_tree(key, nodes, errors=None, image_root=None):
    """校验一棵树；errors 里追加中文问题，返回 errors 列表。

    image_root 传科目源 assets 目录（tools/subjects/<key>/assets）时会检查图片文件存在；
    不传则只校验图片引用写法（迁移初期 / 单独校验格式时可用）。
    """
    if errors is None:
        errors = []

    def add(kind, msg):
        errors.append("【%s】%s" % (kind, msg))

    def audit(where, s):
        if isinstance(s, str) and s:
            audit_text(where, normalized_for_audit(s), add)

    def check_img(where, rel, folder):
        if not _image_rel_ok(rel):
            add("图片引用写法不对", "%s：%r" % (where, rel))
            return
        if image_root is not None:
            fp = os.path.join(image_root, folder, rel.replace("/", os.sep))
            if not os.path.isfile(fp):
                add("引用的图片不存在", "%s：%s（应在 %s/%s）" % (where, rel, folder, rel))

    if not isinstance(nodes, list) or not nodes:
        add("内容源为空", "%s：nodes 必须是非空列表" % key)
        return errors

    def walk(ns, path, depth):
        if depth > 8:
            add("层级过深", "%s：超过 8 层" % " › ".join(path))
        for i, n in enumerate(ns):
            where = "%s › %s" % (key, " › ".join(path + ["[%d]" % i]))
            if not isinstance(n, dict):
                add("节点不是对象", where)
                continue
            name = n.get("name")
            if not isinstance(name, str) or not name.strip():
                add("节点缺少 name / name 不是字符串", where)
                name = ""
            else:
                where = "%s › %s…%s" % (key, " › ".join(path), name[:24])
                audit(where + "（标题）", name)
            is_group = "children" in n
            allowed = _GROUP_KEYS if is_group else _LEAF_KEYS
            extra_keys = set(n.keys()) - allowed
            if extra_keys:
                add("节点有未知字段", "%s：%s" % (where, ", ".join(sorted(extra_keys))))
            if is_group:
                kids = n.get("children")
                if not isinstance(kids, list) or not kids:
                    add("分组 children 必须是非空列表", where)
                    continue
                walk(kids, path + [name], depth + 1)
                continue
            if "body" in n and not isinstance(n.get("body"), str):
                add("叶子 body 不是字符串", where)
            body = n.get("body") if isinstance(n.get("body"), str) else ""
            daily = n.get("daily")
            if daily is not None and not isinstance(daily, str):
                add("daily 不是字符串", where)
            if not body.strip() and not daily:
                add("叶子缺少 body（且不是每日一句入口）", where)
            if body:
                audit(where + "（正文）", body)
            if "lvl" in n:
                lvl = n.get("lvl")
                if isinstance(lvl, bool) or not isinstance(lvl, int) or lvl not in _ALLOWED_LEVELS:
                    add("lvl 必须是 0–3 的整数", "%s：%r" % (where, lvl))
            if "img" in n:
                check_img(where + "（img）", n.get("img"), "knowledge")
            if "extra" in n:
                blocks = n.get("extra")
                if not isinstance(blocks, list):
                    add("extra 必须是列表", where)
                else:
                    walk_extra(blocks, where, "extra", add, audit, check_img)

    def walk_extra(blocks, where, label, add, audit, check_img):
        for bi, b in enumerate(blocks):
            bp = "%s.%s[%d]" % (where, label, bi)
            if not isinstance(b, dict):
                add("附加块不是对象", bp)
                continue
            bk = set(b.keys()) - _EXTRA_KEYS
            if bk:
                add("附加块有未知字段", "%s：%s" % (bp, ", ".join(sorted(bk))))
            bname = b.get("name")
            if not isinstance(bname, str) or not bname.strip():
                add("附加块缺少 name", bp)
                bname = ""
            for f in ("unit", "mark"):
                if f in b and not isinstance(b.get(f), str):
                    add("附加块 %s 不是字符串" % f, bp)
            items = b.get("items")
            if not isinstance(items, list) or not items:
                add("附加块 items 必须是非空列表", bp)
                continue
            folder = "examples" if bname == "例题" else "knowledge"
            for ii, it in enumerate(items):
                ip = "%s.items[%d]" % (bp, ii)
                if not isinstance(it, dict):
                    add("附加项不是对象", ip)
                    continue
                ik = set(it.keys()) - _ITEM_KEYS
                if ik:
                    add("附加项有未知字段", "%s：%s" % (ip, ", ".join(sorted(ik))))
                lines = it.get("lines")
                if not isinstance(lines, list) or not lines:
                    add("附加项 lines 必须是非空列表", ip)
                    continue
                for li, ln in enumerate(lines):
                    lp = "%s.lines[%d]" % (ip, li)
                    if not isinstance(ln, dict):
                        add("附加行不是对象", lp)
                        continue
                    lk = set(ln.keys()) - _LINE_KEYS
                    if lk:
                        add("附加行有未知字段", "%s：%s" % (lp, ", ".join(sorted(lk))))
                    for f in ("tag", "text", "tone"):
                        if f in ln and not isinstance(ln.get(f), str):
                            add("附加行 %s 不是字符串" % f, lp)
                    tone = ln.get("tone", "")
                    if tone not in _ALLOWED_TONES:
                        add("附加行 tone 只能是 head/body/note 或省略", "%s：%r" % (lp, tone))
                    text = ln.get("text") if isinstance(ln.get("text"), str) else ""
                    imgs = ln.get("imgs")
                    if imgs is not None and not isinstance(imgs, list):
                        add("附加行 imgs 必须是列表", lp)
                        imgs = None
                    if text.strip():
                        audit("%s（%s）" % (lp, ln.get("tag", "")), text)
                    if imgs:
                        for im in imgs:
                            check_img("%s（%s）" % (lp, ln.get("tag", "")), im, folder)
                    if not text.strip() and not (imgs or []):
                        add("附加行需要 text 或 imgs", lp)

    walk(nodes, [], 1)
    return errors


def source_assets_dir(key, root=None):
    if root is None:
        root = os.path.join(TOOLS, "subjects")
    return os.path.join(root, key, "assets")


def validate_subject(key, nodes, errors=None, image_root=None):
    if image_root is None:
        image_root = source_assets_dir(key)
    return validate_tree(key, nodes, errors, image_root)


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    keys = argv or SUBJECT_KEYS
    import json
    total_err = 0
    for key in keys:
        p = os.path.join(TOOLS, "subjects", key, "tree.json")
        errs = []
        try:
            data = json.load(open(p, encoding="utf-8"))
            if not isinstance(data, dict) or data.get("v") != 1 or not isinstance(data.get("nodes"), list):
                errs.append("【结构】%s：tree.json 顶层必须是 {\"v\":1,\"nodes\":[...]}" % key)
            else:
                validate_subject(key, data["nodes"], errs)
        except Exception as e:
            errs.append("【读取】%s：%s" % (key, e))
        if errs:
            total_err += len(errs)
            print("%s：%d 处问题" % (key, len(errs)))
            for x in errs[:40]:
                print("  -", x)
            if len(errs) > 40:
                print("  ... 其余 %d 处省略" % (len(errs) - 40))
        else:
            print("%s：OK" % key)
    if total_err:
        print("\n内容源 schema 校验失败：共 %d 处" % total_err)
        return 1
    print("内容源 schema 校验通过。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
