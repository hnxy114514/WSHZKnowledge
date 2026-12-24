# -*- coding: utf-8 -*-
r"""化学元素周期表（P5）：读 tools/subjects/chem/ptable.py 的 PTABLE，校验，
输出 assets/data/chem/modules/ptable.json。

源格式（list，118 条，按原子序数）：
PTABLE = [
    {"z": 1, "sym": "H", "zh": "氢", "mass": 1.008, "group": 1, "period": 1,
     "category": "非金属", "config": "1s^{1}", "valences": "+1, -1", "note": "..."},
]

用法（仓库根）：
    python tools/ptable.py            # 校验并写入
    python tools/ptable.py --check    # 只校验，不写文件
"""
import argparse
import collections
import importlib.util
import io
import json
import os
import sys

from latex_spec import audit_text

TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
SUBJECTS_DIR = os.path.join(TOOLS, "subjects")
DATA_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "data")

PTABLE_VERSION = 1
CATEGORIES = ("碱金属", "碱土金属", "过渡金属", "主族金属", "准金属", "非金属", "稀有气体", "镧系", "锕系")
_ITEM_KEYS = {"z", "sym", "zh", "mass", "group", "period", "category", "config", "valences", "note"}


def _audit(where, text, add, note):
    if isinstance(text, str) and text:
        audit_text(where, text, add, note)


def validate_elements(elements, add, note=None):
    """校验全部元素。add(kind, msg) 收集问题。"""
    if elements is None:
        return
    if not isinstance(elements, list):
        add('周期表结构', 'PTABLE 必须是元素列表')
        return
    if len(elements) != 118:
        add('周期表数量不对', '应有 118 条，实际 %d 条' % len(elements))
    zs, syms, zhs = set(), set(), set()
    for i, e in enumerate(elements):
        where = '周期表第 %d 条' % (i + 1)
        if not isinstance(e, dict):
            add('周期表条目格式不对', '%s：不是对象' % where)
            continue
        extra = set(e.keys()) - _ITEM_KEYS
        if extra:
            add('周期表条目有未知字段', '%s：%s' % (where, ', '.join(sorted(extra))))
        z = e.get('z')
        if isinstance(z, bool) or not isinstance(z, int) or not (1 <= z <= 118):
            add('周期表 z 非法', '%s：%r' % (where, z))
            z = None
        else:
            if z in zs:
                add('周期表 z 重复', '%s：%d' % (where, z))
            zs.add(z)
        for key, label in (('sym', '符号'), ('zh', '中文名')):
            v = e.get(key)
            if not isinstance(v, str) or not v.strip():
                add('周期表缺%s' % label, '%s：z=%r' % (where, z))
            else:
                v = v.strip()
                if key == 'sym':
                    if v in syms:
                        add('周期表符号重复', '%s：%s' % (where, v))
                    syms.add(v)
                else:
                    if v in zhs:
                        add('周期表中中文名重复', '%s：%s' % (where, v))
                    zhs.add(v)
        mass = e.get('mass')
        if isinstance(mass, bool) or not isinstance(mass, (int, float)) or not (0 < mass < 400):
            add('周期表 mass 非法', '%s：%r' % (where, mass))
        for key, lo, hi, label in (('group', 1, 18, 'group'), ('period', 1, 7, 'period')):
            v = e.get(key)
            if isinstance(v, bool) or not isinstance(v, int) or not (lo <= v <= hi):
                add('周期表 %s 非法' % label, '%s：%r' % (where, v))
        cat = e.get('category')
        if cat not in CATEGORIES:
            add('周期表 category 非法', '%s：%r' % (where, cat))
        for key, label in (('config', '电子排布'), ('valences', '常见化合价')):
            v = e.get(key)
            if not isinstance(v, str) or not v.strip():
                add('周期表缺%s' % label, '%s：z=%r' % (where, z))
            else:
                _audit('%s（%s）' % (where, label), v, add, note)
        note_s = e.get('note')
        if note_s is not None and not isinstance(note_s, str):
            add('周期表 note 不是字符串', '%s：z=%r' % (where, z))
        elif note_s:
            _audit('%s（note）' % where, note_s, add, note)
    missing = sorted(set(range(1, 119)) - zs)
    if missing:
        add('周期表缺元素', '缺原子序数：%s' % ', '.join(str(x) for x in missing))


def validate_output(obj, add, note=None):
    """校验读回来的 ptable.json 对象（check_data 用）。"""
    if not isinstance(obj, dict):
        add('周期表文件格式不对', 'ptable.json 不是 JSON 对象')
        return
    if obj.get('v') != PTABLE_VERSION:
        add('周期表文件版本不对', 'v=%r，期望 %d' % (obj.get('v'), PTABLE_VERSION))
    validate_elements(obj.get('elements'), add, note)


def validate_all(by_subject, keys, note=None):
    """校验多个科目的源 PTABLE，返回 OrderedDict(kind -> [msg])。"""
    problems = collections.OrderedDict()

    def add(kind, msg):
        problems.setdefault(kind, []).append(msg)

    for s in keys:
        validate_elements(by_subject.get(s), add, note)
    return problems


def clean_elements(elements):
    out = []
    for e in elements:
        item = {
            'z': e.get('z'),
            'sym': e.get('sym', '').strip(),
            'zh': e.get('zh', '').strip(),
            'mass': e.get('mass'),
            'group': e.get('group'),
            'period': e.get('period'),
            'category': e.get('category', '').strip(),
            'config': e.get('config', '').strip(),
            'valences': e.get('valences', '').strip(),
        }
        note = e.get('note')
        if isinstance(note, str) and note.strip():
            item['note'] = note.strip()
        out.append(item)
    return out


def write_outputs(data_dir, by_subject, keys):
    """写各科 ptable.json；没有元素的科目删除旧文件。返回 {s: 条数}。"""
    stats = {}
    for s in keys:
        elements = by_subject.get(s)
        fp = os.path.join(data_dir, s, 'modules', 'ptable.json')
        if not elements:
            if os.path.exists(fp):
                os.remove(fp)
            stats[s] = 0
            continue
        obj = {'v': PTABLE_VERSION, 'elements': clean_elements(elements)}
        os.makedirs(os.path.dirname(fp), exist_ok=True)
        with io.open(fp, 'w', encoding='utf-8', newline='') as f:
            json.dump(obj, f, ensure_ascii=False, separators=(',', ':'))
        stats[s] = len(obj['elements'])
    return stats


def load_sources(subjects_dir=SUBJECTS_DIR):
    """独立运行时加载各科 PTABLE。"""
    out = {}
    for key in ('chem',):
        pkg_fp = os.path.join(subjects_dir, key, 'ptable.py')
        if os.path.isfile(pkg_fp):
            spec = importlib.util.spec_from_file_location('ptable_src_' + key, pkg_fp)
            mod = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(mod)
            out[key] = getattr(mod, 'PTABLE', None)
        else:
            out[key] = None
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description='化学元素周期表（P5）：校验并输出 data/chem/modules/ptable.json')
    ap.add_argument('--check', action='store_true', help='只校验，不写文件')
    args = ap.parse_args(argv)
    by_subject = load_sources()
    keys = list(by_subject.keys())
    problems = validate_all(by_subject, keys)
    if problems:
        print('周期表校验失败：')
        for k, v in problems.items():
            print('【%s】%d 处' % (k, len(v)))
            for x in v[:40]:
                print('  -', x)
        return 1
    if args.check:
        print('周期表校验通过（未写文件）。')
        return 0
    stats = write_outputs(DATA_DIR, by_subject, keys)
    for s, n in stats.items():
        if n:
            print('  %-10s %d 条元素' % (s, n))
    print('周期表：%s -> assets/data/chem/modules/ptable.json' % '；'.join('%s %d 条' % (s, n) for s, n in stats.items() if n))
    return 0


if __name__ == '__main__':
    sys.exit(main())
