# -*- coding: utf-8 -*-
"""按标题删除内容源 tree.json 里的一条知识点（基于解析后的对象，W5 起不再按行/括号匹配）。

只做结构删除，不生成内容。用于人工判断「两条其实是同一个知识点」之后清理重复项。
删之前请先确认保留哪一条、内容是否已并入保留项。写盘前会过 content_schema 校验并重新生成 tree.py。

用法（仓库根）：
    python tools/drop_nodes.py math "异面直线与角" "异面直线所成的角与距离"
    python tools/drop_nodes.py math "异面直线与角" --write
（也兼容传 tools/subjects/math/tree.json 或旧路径 tools/subjects/math/tree.py）
"""
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
import content_store as CS


def key_from_arg(arg):
    s = arg.replace("\\", "/").rstrip("/")
    for key in CS.SUBJECT_KEYS:
        if arg == key or s.endswith("/" + key) or ("/subjects/" + key + "/") in (s + "/"):
            return key
    return None


def remove_first(nodes, title):
    """深度优先删除第一个 name==title 的节点；返回 (是否删除, 剩余同名数)。"""
    def walk(ns):
        for i, n in enumerate(ns):
            if not isinstance(n, dict):
                continue
            if "children" in n:
                done, left = walk(n["children"])
                if done:
                    return True, left
            elif n.get("name") == title:
                ns.pop(i)
                return True, count_name(ns, title)
        return False, 0

    done, _left = walk(nodes)
    return done, count_name(nodes, title)


def count_name(nodes, title):
    n = 0
    for x in nodes:
        if not isinstance(x, dict):
            continue
        if "children" in x:
            n += count_name(x["children"], title)
        elif x.get("name") == title:
            n += 1
    return n


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    write = "--write" in argv
    args = [a for a in argv if a != "--write"]
    if len(args) < 2:
        print(__doc__)
        return 1
    key = key_from_arg(args[0])
    if not key:
        print("无法识别科目：%s（可用：%s）" % (args[0], ", ".join(CS.SUBJECT_KEYS)))
        return 1
    try:
        nodes = CS.load_tree(key)
    except Exception as e:
        print("读取 %s 失败：%s" % (key, e))
        return 1
    total = 0
    for t in args[1:]:
        before = count_name(nodes, t)
        if before == 0:
            print("找不到：%s" % t)
            continue
        if before > 1:
            print("提示：同名 %d 处，只删除第一个：%s" % (before, t))
        done, left = remove_first(nodes, t)
        if done:
            total += 1
            print("删除 %-28s（剩余同名 %d）" % (t[:28], left))
    if write and total:
        try:
            CS.save_tree(key, nodes)
        except Exception as e:
            print("\n写入失败（校验未通过，未写盘）：\n%s" % e)
            return 1
        print("\n已写入 %s 的内容源（tree.json，并重新生成 tree.py），删除 %d 条" % (key, total))
    else:
        print("\n预演：将删除 %d 条（未写入；加 --write 写盘）" % total)
    return 0


if __name__ == "__main__":
    sys.exit(main())
