# -*- coding: utf-8 -*-
"""把 tools/bei60_more_q.py 里人工/网上找的题追加进 chinese 的例题块（W5：基于 tree.json 对象写入）。

只认一个硬指标：**答案必须逐空出现在该篇正文里**（去标点、去注音后比对）。
对不上的直接报错并跳过——网上抄来的题错字不少，宁可少一条。

用法（仓库根）：
    python tools/apply_more_q.py           # 只校验，不写入（有问题退出 1）
    python tools/apply_more_q.py --write   # 校验通过后写入 tree.json 并重新生成 tree.py
"""
import importlib.util
import os
import re
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
import content_store as CS


def _load_mq():
    path = os.path.join(TOOLS, 'bei60_more_q.py')
    spec = importlib.util.spec_from_file_location('mq', path)
    mq = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mq)
    return mq


def strip_all(s):
    """去掉注音括号、标点、空白，只留字，用于跟正文比对。"""
    s = re.sub(r'[（(][a-zA-Zāáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜüńňǹ\s,，·\-]+[）)]', '', s)
    return re.sub(r'[^\u4e00-\u9fff]', '', s)


def leaves(t):
    st = list(t)
    while st:
        n = st.pop()
        if n.get('children'):
            st.extend(n['children'])
        else:
            yield n


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    mq = _load_mq()
    nodes = CS.load_tree('chinese')
    body_of = {}
    for leaf in leaves(nodes):
        body_of[leaf['name']] = strip_all(leaf.get('body') or '')
    ok, bad = 0, []
    for name, qs in mq.Q.items():
        if name not in body_of:
            bad.append((name, '找不到这一篇'))
            continue
        body = body_of[name]
        for stem, ans, src in qs:
            holes = stem.count('＿＿')
            spans = [x for x in ans.split('；') if x]
            if holes != len(spans):
                bad.append((name, '空数(%d)与答案数(%d)不符：%s' % (holes, len(spans), stem[:30])))
                continue
            miss = [a for a in spans if strip_all(a) not in body]
            if miss:
                bad.append((name, '答案正文里找不到「%s」' % '、'.join(miss)))
                continue
            ok += 1
    print('通过 %d 条，问题 %d 条' % (ok, len(bad)))
    for name, msg in bad:
        print('  [%s] %s' % (name, msg))
    print('覆盖篇目：%d 篇 / 目标 %d 篇' % (len([n for n in mq.Q if n in body_of]), len(mq.Q)))
    if '--write' not in argv:
        print('（预演，未写入）')
        return 1 if bad else 0
    if bad:
        print('存在问题，未写入。')
        return 1
    added = 0
    for leaf in leaves(nodes):
        name = leaf['name']
        if name not in mq.Q:
            continue
        blocks = leaf.setdefault('extra', [])
        ex = None
        for b in blocks:
            if b.get('name') == '例题':
                ex = b
                break
        if ex is None:
            ex = {'name': '例题', 'unit': '道', 'mark': '例', 'items': []}
            blocks.append(ex)
        have = {(it['lines'][0]['text'], it['lines'][1]['text']) for it in ex['items']}
        for stem, ans, src in mq.Q[name]:
            fm = '补写出下列句子中的空缺部分。\n' + stem
            am = '答案：' + ans + '（' + src + '）'
            if (fm, am) in have:
                continue
            ex['items'].append({'lines': [
                {'tag': '题干', 'text': fm, 'tone': 'head'},
                {'tag': '答案与解析', 'text': am, 'tone': 'body'},
            ]})
            added += 1
    CS.save_tree('chinese', nodes)
    print('追加 %d 条（已写入 chinese/tree.json 并重新生成 tree.py）' % added)
    return 0


if __name__ == '__main__':
    sys.exit(main())
