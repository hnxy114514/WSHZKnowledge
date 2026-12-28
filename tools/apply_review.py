# -*- coding: utf-8 -*-
"""把人工写好的正文落到统一内容源 tools/subjects/<key>/tree.json（W5 起不再按行改 tree.py）。

**这个脚本不生成任何内容**：正文全部由人工在 build/_review/editN.txt 里逐条写好，
这里只做两件机械活：按「科目 + 标题」定位唯一叶子，把它的 body 替换掉（校验通过后
原子写 tree.json 并重新生成 tree.py；校验失败不写盘）。

格式（多行正文原样写，不需要转义）：
    @@@ <科目key> | <条目标题>
    <新正文第一行>
    <新正文第二行>
    ...

用法（仓库根）：
    python tools/apply_review.py build/_review/edit1.txt          # 预演，只报告
    python tools/apply_review.py build/_review/edit1.txt --write   # 真正写入
"""
import collections
import datetime
import io
import json
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
import content_store as CS


def parse(path):
    blocks = []
    cur = None
    for raw in io.open(path, encoding='utf-8').read().split('\n'):
        if raw.startswith('@@@ '):
            if cur:
                blocks.append(cur)
            head = raw[4:].strip()
            key, title = head.split('|', 1)
            cur = {'key': key.strip(), 'title': title.strip(), 'lines': []}
        elif cur is not None:
            cur['lines'].append(raw)
    if cur:
        blocks.append(cur)
    for b in blocks:
        while b['lines'] and not b['lines'][0].strip():
            b['lines'].pop(0)
        while b['lines'] and not b['lines'][-1].strip():
            b['lines'].pop()
        b['body'] = '\n'.join(b['lines'])
    return blocks


def find_leaves(nodes, title):
    """返回所有 title 匹配的叶子节点（列表元素就是树里的 dict，可直接改）。"""
    hits = []

    def walk(ns):
        for n in ns:
            if not isinstance(n, dict):
                continue
            if 'children' in n:
                walk(n['children'])
            elif n.get('name') == title:
                hits.append(n)

    walk(nodes)
    return hits


def touch_ids(titles):
    """内容改过的条目，编号里的日期段改成今天（日期=最后修改日期），序号段不动。"""
    today = datetime.date.today().strftime('%y%m%d')
    path = os.path.join(TOOLS, 'ids.json')
    data = json.load(io.open(path, encoding='utf-8'))
    nodes = data.setdefault('nodes', {})
    done = []
    for t in titles:
        cands = [k for k, v in nodes.items() if k.endswith('|' + t) and 'd' in v]
        if len(cands) == 1:
            rec = nodes[cands[0]]
            parts = rec['id'].split('-')
            parts[0] = today
            rec['id'] = '-'.join(parts)
            rec['d'] = today
            done.append((t, rec['id']))
        elif len(cands) > 1:
            print('  ! 台账里同名 %d 条，日期未改：%s' % (len(cands), t))
        else:
            print('  ! 台账里没找到叶子，日期未改：%s' % t)
    io.open(path, 'w', encoding='utf-8').write(json.dumps(data, ensure_ascii=False, indent=0))
    return done


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    if not argv:
        print(__doc__)
        return 1
    f = argv[0]
    write = '--write' in argv
    blocks = parse(f)
    by_key = collections.OrderedDict()
    bad = 0
    for b in blocks:
        by_key.setdefault(b['key'], []).append(b)
    ok = 0
    changed_titles = []
    for key, bs in by_key.items():
        if key not in CS.SUBJECT_KEYS:
            for b in bs:
                print('FAIL %-28s 未知科目：%s' % (b['title'][:28], key))
                bad += 1
            continue
        try:
            nodes = CS.load_tree(key)
        except Exception as e:
            for b in bs:
                print('FAIL %-28s 读取内容源失败：%s' % (b['title'][:28], e))
                bad += 1
            continue
        key_changed = False
        for b in bs:
            hits = find_leaves(nodes, b['title'])
            if not hits:
                print('FAIL %-28s 找不到标题' % b['title'][:28])
                bad += 1
                continue
            if len(hits) > 1:
                print('FAIL %-28s 标题重复 %d 处，需人工确认' % (b['title'][:28], len(hits)))
                bad += 1
                continue
            old_len = len(hits[0].get('body') or '')
            hits[0]['body'] = b['body']
            key_changed = True
            ok += 1
            changed_titles.append(b['title'])
            print('OK   %-28s 原 %4d 字符 → 新 %4d 字符' % (b['title'][:28], old_len, len(b['body'])))
        if write and key_changed:
            try:
                CS.save_tree(key, nodes)
            except Exception as e:
                print('FAIL %s 写入失败（校验未通过，未写盘）：\n%s' % (key, e))
                bad += sum(1 for _ in bs)
                continue
    total = len(blocks)
    # 重新统计成功/失败（save 失败会把已计入 ok 的块变成失败）
    if write and ok > 0 and bad == 0:
        pass
    print('\n共 %d 条：成功 %d，失败 %d %s' % (total, ok, bad, '(已写入)' if write else '(预演，未写入)'))
    if write and changed_titles and bad == 0:
        done = touch_ids(changed_titles)
        today = datetime.date.today().strftime('%y%m%d')
        print('编号日期已更新为 %s：%d 条（另 %d 条未匹配）' % (today, len(done), len(changed_titles) - len(done)))
    return 1 if bad else 0


if __name__ == '__main__':
    sys.exit(main())
