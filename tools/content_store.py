# -*- coding: utf-8 -*-
"""W5 内容源唯一存储：tools/subjects/<key>/tree.json。

- tree.json 是人工/脚本修改知识树的唯一来源：{"v": 1, "nodes": [...]}，UTF-8、缩进统一；
- tree.py 是生成物（给旧工具/check_notes/兼容导入用），由 render_tree_py 生成；
- `python tools/gen_tree_py.py` 从 tree.json 重新生成全部 tree.py；
- 图片源在 tools/subjects/<key>/assets/{knowledge,examples}/img/，构建时复制到 build/generated/data。

写入统一走 save_tree（先跑 content_schema 校验，校验失败拒绝写盘，原子替换）。
"""
import ast
import io
import json
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
sys.path.insert(0, TOOLS)

import content_schema as schema

SUBJECTS = os.path.join(TOOLS, "subjects")
SUBJECT_KEYS = schema.SUBJECT_KEYS
TREE_VERSION = 1


class ContentError(Exception):
    pass


def subject_dir(key, root=None):
    return os.path.join(root or SUBJECTS, key)


def tree_json_path(key, root=None):
    return os.path.join(subject_dir(key, root), "tree.json")


def tree_py_path(key, root=None):
    return os.path.join(subject_dir(key, root), "tree.py")


def source_assets_dir(key, root=None):
    return os.path.join(subject_dir(key, root), "assets")


def load_meta(key, root=None):
    """读 __init__.py 的 NAME / FEATURES（只接受字面量，不执行任意代码）。"""
    p = os.path.join(subject_dir(key, root), "__init__.py")
    name, feats = key, []
    if not os.path.isfile(p):
        return name, feats
    try:
        tree = ast.parse(io.open(p, encoding="utf-8").read())
        for node in tree.body:
            if not isinstance(node, ast.Assign):
                continue
            for t in node.targets:
                if isinstance(t, ast.Name) and t.id == "NAME":
                    v = ast.literal_eval(node.value)
                    if isinstance(v, str):
                        name = v
                elif isinstance(t, ast.Name) and t.id == "FEATURES":
                    v = ast.literal_eval(node.value)
                    if isinstance(v, (list, tuple)):
                        feats = [str(x) for x in v]
    except Exception:
        pass
    return name, feats


def render_tree_py(key, nodes):
    head = ('# -*- coding: utf-8 -*-\n'
            '"""%s · 知识点树 TREE（由 tree.json 生成，请勿手改；\n'
            '改内容请改 tools/subjects/%s/tree.json，再运行 python tools/gen_tree_py.py）。"""\n'
            % (key, key))
    return head + "TREE = " + json.dumps(nodes, ensure_ascii=False, indent=1) + "\n"


def load_tree(key, root=None, validate=True, check_images=True):
    p = tree_json_path(key, root)
    if not os.path.isfile(p):
        raise ContentError("缺少内容源文件：%s" % p)
    try:
        data = json.loads(io.open(p, encoding="utf-8").read())
    except Exception as e:
        raise ContentError("%s 不是有效 JSON：%s" % (p, e))
    if not isinstance(data, dict) or data.get("v") != TREE_VERSION or not isinstance(data.get("nodes"), list):
        raise ContentError("%s 顶层必须是 {\"v\": %d, \"nodes\": [...]}" % (p, TREE_VERSION))
    nodes = data["nodes"]
    if validate:
        errs = []
        schema.validate_tree(key, nodes, errs, source_assets_dir(key, root) if check_images else None)
        if errs:
            raise ContentError("%s 内容源校验失败（%d 处）：\n%s" % (
                key, len(errs), "\n".join("  - " + x for x in errs[:30])))
    return nodes


def _write_atomic(path, text):
    tmp = path + ".tmp"
    with io.open(tmp, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    os.replace(tmp, path)


def write_tree_py(key, nodes, root=None):
    """只重新生成 tree.py（不改 tree.json）。"""
    _write_atomic(tree_py_path(key, root), render_tree_py(key, nodes))


def save_tree(key, nodes, root=None, write_legacy=True):
    """校验通过后原子写入 tree.json（并可同步生成 tree.py）。校验失败抛 ContentError，不写任何文件。"""
    errs = []
    schema.validate_tree(key, nodes, errs, source_assets_dir(key, root))
    if errs:
        raise ContentError("%s 内容源校验失败（%d 处），未写入：\n%s" % (
            key, len(errs), "\n".join("  - " + x for x in errs[:30])))
    p = tree_json_path(key, root)
    text = json.dumps({"v": TREE_VERSION, "nodes": nodes}, ensure_ascii=False, indent=1) + "\n"
    _write_atomic(p, text)
    if write_legacy:
        write_tree_py(key, nodes, root)


def tree_py_matches(key, root=None):
    """tree.py 是否与 tree.json 的生成结果逐字节一致（生成副本门禁用）。"""
    jp, yp = tree_json_path(key, root), tree_py_path(key, root)
    if not os.path.isfile(jp) or not os.path.isfile(yp):
        return False
    try:
        nodes = load_tree(key, root, validate=False, check_images=False)
    except Exception:
        return False
    want = render_tree_py(key, nodes).replace("\r\n", "\n")
    got = io.open(yp, encoding="utf-8", newline="").read().replace("\r\n", "\n")
    return want == got


def iter_source_files(root=None):
    """返回所有内容源文件（tree.json + __init__/formulas/equations/ptable + assets 图片）用于构建指纹。"""
    base = root or SUBJECTS
    out = []
    for key in SUBJECT_KEYS:
        d = subject_dir(key, root)
        if not os.path.isdir(d):
            continue
        for dp, dirs, fns in os.walk(d):
            dirs[:] = sorted(x for x in dirs if x != "__pycache__")
            for fn in sorted(fns):
                if fn.endswith((".pyc", ".tmp")):
                    continue
                out.append(os.path.join(dp, fn))
    return out
