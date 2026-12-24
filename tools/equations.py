# -*- coding: utf-8 -*-
r"""化学方程式汇总（P4）：读 tools/subjects/<s>/equations.py 的 EQUATIONS，校验，
输出 assets/data/<s>/modules/equations.json。

源格式（与输出的 groups 同构）：
EQUATIONS = [
    {"name": "钠及其化合物", "items": [
        {"name": "钠在常温下氧化", "eq": "4Na+O_{2}\\to2Na_{2}O", "type": "化合反应",
         "note": "常温；钠表面变暗", "level": "教材"},
    ]},
]
可选 level："教材"（默认）/ "补充"。条件、现象都写在 note 里，不扩展 \xrightarrow。

用法（仓库根）：
    python tools/equations.py            # 校验并写入（没有 EQUATIONS 的科目会清掉旧 equations.json）
    python tools/equations.py --check    # 只校验，不写文件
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

EQUATION_VERSION = 1
NOTE_MAX = 120
SUBJECTS_ORDER = ["chinese", "math", "english", "physics", "chem", "bio", "politics", "history", "geography"]
LEVELS = ("教材", "补充")
_GROUP_KEYS = {"name", "items"}
_ITEM_KEYS = {"name", "eq", "type", "note", "level"}


def _audit(where, text, add, note):
    if isinstance(text, str) and text:
        audit_text(where, text, add, note)


def validate_groups(s, groups, add, note=None):
    """校验一组方程式（源结构或输出结构里的 groups）。add(kind, msg) 收集问题。"""
    if groups is None:
        return
    if not isinstance(groups, list):
        add('方程式结构', '%s：EQUATIONS/groups 必须是分组列表' % s)
        return
    group_names = set()
    item_names = set()
    for gi, g in enumerate(groups):
        gwhere = '%s 方程式分组[%d]' % (s, gi)
        if not isinstance(g, dict):
            add('方程式结构', '%s：分组必须是对象' % gwhere)
            continue
        extra = set(g.keys()) - _GROUP_KEYS
        if extra:
            add('方程式分组有未知字段', '%s：%s' % (gwhere, ', '.join(sorted(extra))))
        gname = g.get('name')
        if not isinstance(gname, str) or not gname.strip():
            add('方程式分组缺 name', gwhere)
            gname = ''
        else:
            gname = gname.strip()
            if gname in group_names:
                add('方程式分组重名', '%s：「%s」' % (s, gname))
            group_names.add(gname)
            _audit(gwhere + '（%s）' % gname, gname, add, note)
        items = g.get('items')
        if not isinstance(items, list) or not items:
            add('方程式章节为空', '%s「%s」没有 items' % (s, gname or ('#' + str(gi))))
            continue
        for ii, item in enumerate(items):
            iwhere = '%s 方程式「%s」' % (s, gname or ('#' + str(gi)))
            if not isinstance(item, dict):
                add('方程式条目格式不对', '%s[%d]：不是对象' % (iwhere, ii))
                continue
            extra = set(item.keys()) - _ITEM_KEYS
            if extra:
                add('方程式条目有未知字段', '%s[%d]：%s' % (iwhere, ii, ', '.join(sorted(extra))))
            name = item.get('name')
            eq = item.get('eq')
            if not isinstance(name, str) or not name.strip():
                add('方程式缺名称', '%s[%d]' % (iwhere, ii))
                name = ''
            else:
                name = name.strip()
                if name in item_names:
                    add('方程式名称重复', '%s：「%s」' % (s, name))
                item_names.add(name)
            if not isinstance(eq, str) or not eq.strip():
                add('方程式缺 eq', '%s：%s' % (iwhere, name or ('[%d]' % ii)))
                eq = ''
            else:
                eq = eq.strip()
            type_s = item.get('type')
            if type_s is not None and not isinstance(type_s, str):
                add('方程式 type 不是字符串', '%s：%s' % (iwhere, name or ('[%d]' % ii)))
                type_s = ''
            else:
                type_s = (type_s or '').strip()
            note_s = item.get('note')
            if note_s is not None and not isinstance(note_s, str):
                add('方程式 note 不是字符串', '%s：%s' % (iwhere, name or ('[%d]' % ii)))
                note_s = ''
            else:
                note_s = (note_s or '').strip()
            if note_s and len(note_s) > NOTE_MAX:
                add('方程式 note 太长', '%s：%s（%d 字，上限 %d）'
                    % (iwhere, name or ('[%d]' % ii), len(note_s), NOTE_MAX))
            level = item.get('level')
            if level is not None and level not in LEVELS:
                add('方程式 level 非法', '%s：%s 的值是 %r'
                    % (iwhere, name or ('[%d]' % ii), level))
            if name:
                _audit(iwhere + '（名称）', name, add, note)
            if eq:
                _audit(iwhere + '（eq）', eq, add, note)
                if '$' in eq:
                    add('方程式字段带 $', '%s：%s' % (iwhere, eq[:60]))
                if '\\ce' in eq or '\\chem' in eq:
                    add('方程式不要用 \\ce', '%s：%s' % (iwhere, eq[:60]))
            if type_s:
                _audit(iwhere + '（type）', type_s, add, note)
            if note_s:
                _audit(iwhere + '（note）', note_s, add, note)


def validate_output(s, obj, add, note=None):
    """校验读回来的 equations.json 对象（check_data 用）。"""
    if not isinstance(obj, dict):
        add('方程式文件格式不对', '%s：equations.json 不是 JSON 对象' % s)
        return
    if obj.get('v') != EQUATION_VERSION:
        add('方程式文件版本不对', '%s：v=%r，期望 %d' % (s, obj.get('v'), EQUATION_VERSION))
    groups = obj.get('groups')
    if not isinstance(groups, list):
        add('方程式文件缺 groups', '%s：groups 必须是列表' % s)
        return
    if not groups:
        add('方程式文件没有方程式', '%s：groups 为空' % s)
        return
    validate_groups(s, groups, add, note)


def validate_all(by_subject, keys, note=None):
    """校验多个科目的源 EQUATIONS，返回 OrderedDict(kind -> [msg])。"""
    problems = collections.OrderedDict()

    def add(kind, msg):
        problems.setdefault(kind, []).append(msg)

    for s in keys:
        validate_groups(s, by_subject.get(s), add, note)
    return problems


def clean_groups(groups):
    """输出的干净结构：只保留约定字段，去掉空 type/note/level。"""
    out = []
    for g in groups:
        items = []
        for it in g.get('items', []):
            item = {'name': it.get('name', '').strip(), 'eq': it.get('eq', '').strip()}
            type_s = it.get('type')
            if isinstance(type_s, str) and type_s.strip():
                item['type'] = type_s.strip()
            note = it.get('note')
            if isinstance(note, str) and note.strip():
                item['note'] = note.strip()
            level = it.get('level')
            if isinstance(level, str) and level.strip():
                item['level'] = level.strip()
            items.append(item)
        out.append({'name': g.get('name', '').strip(), 'items': items})
    return out


def write_outputs(data_dir, by_subject, keys):
    """写各科 equations.json；没有方程式的科目删除旧文件。返回 {s: (组数, 条数)}。"""
    stats = {}
    for s in keys:
        groups = by_subject.get(s)
        fp = os.path.join(data_dir, s, 'modules', 'equations.json')
        if not groups:
            if os.path.exists(fp):
                os.remove(fp)
            stats[s] = (0, 0)
            continue
        obj = {'v': EQUATION_VERSION, 'groups': clean_groups(groups)}
        os.makedirs(os.path.dirname(fp), exist_ok=True)
        with io.open(fp, 'w', encoding='utf-8', newline='') as f:
            json.dump(obj, f, ensure_ascii=False, separators=(',', ':'))
        gi = len(obj['groups'])
        ii = sum(len(g['items']) for g in obj['groups'])
        stats[s] = (gi, ii)
    return stats


def load_sources(subjects_dir=SUBJECTS_DIR):
    """独立运行时加载各科 EQUATIONS（build_authored 自己已有模块，会直接把 dict 传进来）。"""
    out = {}
    for key in SUBJECTS_ORDER:
        pkg_fp = os.path.join(subjects_dir, key, 'equations.py')
        if os.path.isfile(pkg_fp):
            spec = importlib.util.spec_from_file_location('equation_src_' + key, pkg_fp)
            mod = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(mod)
            out[key] = getattr(mod, 'EQUATIONS', None)
            continue
        if os.path.isdir(os.path.join(subjects_dir, key)):
            out[key] = None      # 包目录存在但没有 equations.py = 这一科没有方程式
            continue
        path = os.path.join(subjects_dir, key + '.py')
        if not os.path.exists(path):
            continue
        spec = importlib.util.spec_from_file_location('equation_src_' + key, path)
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        out[key] = getattr(mod, 'EQUATIONS', None)
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description='化学方程式汇总（P4）：校验并输出 data/<s>/modules/equations.json')
    ap.add_argument('--check', action='store_true', help='只校验，不写文件')
    args = ap.parse_args(argv)
    by_subject = load_sources()
    keys = [k for k in SUBJECTS_ORDER if k in by_subject]
    problems = validate_all(by_subject, keys)
    if problems:
        print('方程式校验失败：')
        for k, v in problems.items():
            print('【%s】%d 处' % (k, len(v)))
            for x in v[:40]:
                print('  -', x)
        return 1
    if args.check:
        print('方程式校验通过（未写文件）。')
        return 0
    stats = write_outputs(DATA_DIR, by_subject, keys)
    total_g = total_i = 0
    for s, (g, i) in stats.items():
        if g:
            print('  %-10s %d 组 / %d 条' % (s, g, i))
            total_g += g
            total_i += i
    print('方程式汇总：%d 科 %d 组 %d 条 -> assets/data/<s>/modules/equations.json' % (sum(1 for s in stats if stats[s][0]), total_g, total_i))
    return 0


if __name__ == '__main__':
    sys.exit(main())
