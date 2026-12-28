# -*- coding: utf-8 -*-
"""W5：由 tools/subjects/<key>/tree.json 生成对应的 tree.py（唯一方向：json → py）。

用法（仓库根）：
    python tools/gen_tree_py.py                 # 生成全部九科
    python tools/gen_tree_py.py math chinese    # 只生成指定科目
生成后 tree.py 应满足 check_generated.tree.py 与 tree.json 一致（check_all 会校验）。
"""
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
import content_store as CS


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    keys = argv or CS.SUBJECT_KEYS
    bad = 0
    for key in keys:
        if key not in CS.SUBJECT_KEYS:
            print("未知科目：%s" % key)
            bad += 1
            continue
        try:
            nodes = CS.load_tree(key)
            CS.write_tree_py(key, nodes)
            print("  %s -> %s" % (CS.tree_json_path(key), CS.tree_py_path(key)))
        except Exception as e:
            print("  %s：%s" % (key, e))
            bad += 1
    if bad:
        print("生成 tree.py 失败：%d 项" % bad)
        return 1
    print("已由 tree.json 生成 tree.py：%d 科" % len(keys))
    return 0


if __name__ == "__main__":
    sys.exit(main())
