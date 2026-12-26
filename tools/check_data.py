# -*- coding: utf-8 -*-
"""知识点数据体检：重复编号 / 重复标题 / 空内容 / 标记与 LaTeX 显示隐患。
只读，不改数据。用法（在仓库根跑）：python tools/check_data.py"""
import json, os, re, sys, collections

try:                                  # Windows 控制台默认 GBK，样例里出现 › 等字符会直接抛编码错误
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

from latex_spec import audit_text
import formulas as formula_mod
import equations as equation_mod
import ptable as ptable_mod

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))   # tools/check_data.py -> 仓库根
DATA = os.path.join(ROOT, "app", "src", "main", "assets", "data")
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")

SUBJ_CODE = {"chinese":"CH","math":"MA","english":"EN","physics":"PH","chem":"CM",
             "bio":"BI","politics":"PL","history":"HI","geography":"GE"}

SUP_MAP = {'⁰':'0','¹':'1','²':'2','³':'3','⁴':'4','⁵':'5','⁶':'6','⁷':'7','⁸':'8','⁹':'9','⁺':'+','⁻':'-'}

problems = collections.OrderedDict()
def add(kind, msg):
    problems.setdefault(kind, []).append(msg)

# P2-B 数据迁移已完成（Unicode 希腊字母 / ×÷≤≥≠±∓ / 裸函数名 → LaTeX 命令），转严格检查
STRICT_LATEX = True
latex_stats = collections.OrderedDict()
def note_latex(kind, where, snip):
    ent = latex_stats.setdefault(kind, [0, []])
    ent[0] += 1
    if len(ent[1]) < 6:
        ent[1].append('%s：%s' % (where, (snip or '').replace('\n', '\\n')))
    if STRICT_LATEX:
        add(kind, '%s：%s' % (where, (snip or '').replace('\n', '\\n')))

def check_text(where, s):
    if not s:
        return
    # 1) 加粗标记必须成对
    if s.count('**') % 2 == 1:
        add('加粗标记未配对', '%s：%s' % (where, s[:70]))
        return  # 后面判定不稳，跳过
    # 2)~9) 共享 LaTeX 体检：括号 / 命令白名单 / 上下标 / frac / 非规范写法等
    audit_text(where, s, add, note_latex)

def norm(t):
    """标题归一化：去空格/标点/LaTeX，用来找近似重复"""
    t = re.sub(r'\\[A-Za-z]+', '', t)
    t = re.sub(r'[{}$\\^*\s，。、（）()·:：;；,.\-—－_]', '', t)
    return t.lower()

order_list = []
try:
    order_list = json.load(open(os.path.join(DATA, "order.json"), encoding="utf-8")).get("order") or []
except Exception as e:
    add('order.json 读不了', str(e))
all_ids = {}
all_titles = collections.defaultdict(list)   # 科目|归一化标题 -> [(父路径, 标题)]
groups = 0
leaves = 0
formula_groups = 0
formula_items = 0
equation_groups = 0
equation_items = 0
ptable_count = 0
image_refs = set()
examples_total = 0

# v3 编号：分组 <科目码>-<序号>…；叶子 <日期YYMMDD>-<科目码>-<序号>…（日期在最前）
# 正文里的注音是「字（拼音）」，译文页的原文行不带拼音（读音放在注释里），
# 比对时两边都先剥掉拼音括号，只比字句本身。
PINYIN_RE = re.compile(r'（[a-zāáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜü ]+）')


def strip_pinyin(t):
    return PINYIN_RE.sub('', t or '')


def stable_id(nid):
    if isinstance(nid, str) and len(nid) > 7 and nid[6] == '-' and nid[:6].isdigit():
        return nid[7:]
    return nid or ''


def check_image_ref(where, p, subj, kind):
    """图片引用写相对 knowledge/ 或 examples/ 的 img/...；实际在 data/<subj>/<kind>/img/ 下。"""
    if not isinstance(p, str) or not p.strip():
        add('配图路径为空', where)
        return
    if '\\' in p or p.startswith('/') or '..' in p.split('/'):
        add('配图路径写法不规范', '%s：%s' % (where, p))
        return
    prefix = 'img/'
    if not p.startswith(prefix):
        add('配图不在本科目 img/ 目录', '%s：%s（应为 img/...）' % (where, p))
        return
    if os.path.splitext(p)[1].lower() not in ('.png', '.jpg', '.jpeg', '.webp'):
        add('配图格式不支持', '%s：%s' % (where, p))
        return
    fp = os.path.join(ASSETS, 'data', subj, kind, p.replace('/', os.sep))
    if not os.path.isfile(fp):
        add('引用的配图文件不存在', '%s：%s' % (where, p))
        return
    image_refs.add('data/%s/%s/%s' % (subj, kind, p))


GROUP_RE = re.compile(r'^[A-Z]{2}(-\d+)+$')
LEAF_RE = re.compile(r'^(\d{6})-([A-Z]{2})(-\d+)+$')


def walk(nodes, subj, path):
    """递归遍历 nodes：有 children 是分组，否则是叶子（与 App 的判断完全一致）。"""
    global groups, leaves
    seen = {}
    for n in nodes:
        name = (n.get('name') or '').strip()
        nid = n.get('id', '')
        kids = n.get('children') or []
        here = path + [name or '(无标题)']
        where = '%s › %s' % (subj, ' › '.join(x[:24] for x in here))

        if not name:
            add('标题为空', where)
        if not nid:
            add('缺编号', where)
        elif nid in all_ids:
            add('编号重复', '%s  与  %s' % (where, all_ids[nid]))
        else:
            all_ids[nid] = where

        if kids:                                   # ---------- 分组 ----------
            groups += 1
            if not GROUP_RE.match(nid or ''):
                add('分组编号格式不对', '%s：%s' % (where, nid))
            elif not nid.startswith(SUBJ_CODE.get(subj, 'XX')):
                add('编号科目码不符', '%s：%s' % (where, nid))
            if (n.get('body') or '').strip():
                add('分组带了正文（界面不会显示）', where)
            nk = norm(name)
            if nk:
                if nk in seen:
                    add('同一层标题重复', where)
                seen[nk] = 1
                all_titles[nk + '||' + subj].append((tuple(path), name))
            walk(kids, subj, here)
        else:                                      # ---------- 叶子 ----------
            leaves += 1
            dd = n.get('d', '')
            m = LEAF_RE.match(nid or '')
            if not m:
                add('叶子编号格式不对', '%s：%s' % (where, nid))
            else:
                if m.group(1) != dd:
                    add('编号日期与 d 不一致', '%s：id=%s d=%s' % (where, nid, dd))
                if m.group(2) != SUBJ_CODE.get(subj, 'XX'):
                    add('编号科目码不符', '%s：%s' % (where, nid))

            # 星级：0 = 不标星（新增内容常用），1~3 = 真实分级
            st = n.get('star', None)
            if st not in (0, 1, 2, 3):
                add('星级异常', '%s：star=%r' % (where, st))

            body = n.get('body') or ''
            daily = n.get('daily') or ''
            if not body.strip() and not daily:
                add('正文为空', where)
            check_text(where, body)
            check_text(where + '（标题）', name)
            if n.get('img'):
                check_image_ref(where, n['img'], subj, 'knowledge')

            # 原文页不许出现圈号角标：角标只属于译文页那一行原文（课本习惯）
            if re.search(r'\^\{[\u2460-\u2473]', body):
                add('正文里有圈号角标（应只在译文页的原文行）', where)

            # 附加内容块：例题、译文共用同一套结构，这里只校验结构完整性
            for b in (n.get('extra') or []):
                bn = b.get('name') or ''
                if '例题' in bn and b.get('_origin') != 'examples':
                    add('例题块仍在 knowledge/nodes.json 里', where)
                img_kind = 'examples' if b.get('_origin') == 'examples' else 'knowledge'
                if not bn.strip():
                    add('附加块缺 name（按钮文案来自这里）', where)
                items = b.get('items') or []
                if not items:
                    add('附加块没有内容', '%s：%s' % (where, bn))
                for it in items:
                    lines = it.get('lines') or []
                    if not lines:
                        add('附加块有空组', '%s：%s' % (where, bn))
                    for ln in lines:
                        if ln.get('tone') not in ('head', 'body', 'note'):
                            add('附加行 tone 非法', '%s：%s / %r' % (where, bn, ln.get('tone')))
                        check_text('%s（%s·%s）' % (where, bn, ln.get('tag') or '-'),
                                   ln.get('text') or '')
                        imgs = ln.get('imgs') or []
                        if not isinstance(imgs, list):
                            add('附加行 imgs 不是数组', '%s：%s / %r' % (where, bn, imgs))
                            continue
                        for p in imgs:
                            check_image_ref('%s（%s·%s）' % (where, bn, ln.get('tag') or '-'),
                                            p, subj, img_kind)
                        if not (ln.get('text') or '').strip() and not imgs:
                            add('附加行既无文字也无图片', '%s：%s / %s' % (where, bn, ln.get('tag') or '-'))

                # 译文块：每条原文去掉角标后，必须能在正文里按顺序找到，防止切句漏句/错位。
                # 正文的 \n 只是排版（诗词可逐句换行），比对时必须忽略，否则换个换行方式就误报。
                if '译文' in bn:
                    pos = 0
                    body_cmp = strip_pinyin(body).replace('\n', '')
                    for it in items:
                        lines = it.get('lines') or []
                        src = ''
                        for ln in lines:
                            if ln.get('tag') == '原文':
                                src = ln.get('text') or ''
                                break
                        if not src:
                            # 没有「原文」tag 的组是例题组（合并块里译文在前、例题在后），
                            # 例题组只校验题干/答案，不参与译文对正文的校验。
                            continue
                        plain = strip_pinyin(re.sub(r'\^\{[^}]*\}', '', src).strip()).replace('\n', '')
                        k = body_cmp.find(plain, pos)
                        if k < 0:
                            add('译文原文对不上正文（顺序或字句不符）',
                                '%s：%s' % (where, plain[:30]))
                        else:
                            pos = k + len(plain)


if not order_list:
    add('科目清单为空', 'assets/data/order.json 里没有 order')
for oe in order_list:
    subj = (oe or {}).get('s', '')
    if not subj:
        add('order.json 条目缺 s', repr(oe))
        continue
    ddir = os.path.join(DATA, subj)
    sfp = os.path.join(ddir, 'subject.json')
    nfp = os.path.join(ddir, 'knowledge', 'nodes.json')
    if not os.path.isfile(sfp):
        add('缺 subject.json', '%s（%s）' % (subj, sfp))
        continue
    if not os.path.isfile(nfp):
        add('缺 nodes.json', '%s（%s）' % (subj, nfp))
        continue
    try:
        so = json.load(open(sfp, encoding='utf-8'))
        nd = json.load(open(nfp, encoding='utf-8'))
    except Exception as e:
        add('数据不是合法 JSON', '%s：%s' % (subj, e))
        continue
    if so.get('s') != subj:
        add('subject.json 的 s 与目录名不一致', '%s：%s' % (subj, so.get('s')))
    if not (so.get('name') or '').strip():
        add('subject.json 缺 name', subj)
    if not isinstance(so.get('rev'), int) or so.get('rev', 0) <= 0:
        add('subject.json 缺正整数 rev', subj)
    if not (so.get('updated') or '').strip():
        add('subject.json 缺 updated', subj)
    if not (so.get('digest') or '').strip():
        add('subject.json 缺内容 digest', subj)
    if not isinstance(so.get('minApp'), int) or so.get('minApp', 0) <= 0:
        add('subject.json 缺 minApp', subj)
    if oe.get('name') and so.get('name') and oe.get('name') != so.get('name'):
        add('order.json 与 subject.json 的 name 不一致', '%s：%s / %s' % (subj, oe.get('name'), so.get('name')))
    nodes = nd.get('nodes')
    if nodes is None:
        add('数据格式不对', '%s：nodes.json 没有 nodes 字段' % subj)
        continue
    # 例题在 examples/examples.json，按 node 稳定编号挂回叶子后一起检查（不改源文件）。
    leaf_by_key = {}
    def index_leaves(ns, out):
        for n in ns:
            if not isinstance(n, dict):
                continue
            kids = n.get('children')
            if kids:
                index_leaves(kids, out)
            else:
                out[stable_id(n.get('id', ''))] = n
    index_leaves(nodes, leaf_by_key)
    exp_fp = os.path.join(ddir, 'examples', 'examples.json')
    if os.path.isfile(exp_fp):
        try:
            exo = json.load(open(exp_fp, encoding='utf-8'))
        except Exception as e:
            add('例题文件不是合法 JSON', '%s：%s' % (subj, e))
        else:
            blks = exo.get('blocks') if isinstance(exo, dict) else None
            if not isinstance(blks, list):
                add('例题文件缺 blocks 数组', '%s：%s' % (subj, exp_fp))
            else:
                for b in blks:
                    if not isinstance(b, dict):
                        add('例题条目不是对象', subj)
                        continue
                    nk = b.get('node', '')
                    target = leaf_by_key.get(nk)
                    if target is None:
                        add('例题挂靠的知识点不存在', '%s：node=%r' % (subj, nk))
                        continue
                    bb = dict(b)
                    bb.pop('node', None)
                    bb['_origin'] = 'examples'
                    extra = target.get('extra')
                    if not isinstance(extra, list):
                        extra = []
                    extra.append(bb)
                    target['extra'] = extra
                    examples_total += len(bb.get('items') or [])
    walk(nodes, subj, [])
    # 公式汇总（可选文件）：复用 formulas.py 的同一套校验
    ffp = os.path.join(ddir, 'modules', 'formulas.json')
    if os.path.isfile(ffp):
        try:
            fo = json.load(open(ffp, encoding='utf-8'))
        except Exception as e:
            add('公式文件不是合法 JSON', '%s：%s' % (subj, e))
        else:
            formula_mod.validate_output(subj, fo, add, note_latex)
            if isinstance(fo, dict) and isinstance(fo.get('groups'), list):
                formula_groups += len(fo['groups'])
                for g in fo['groups']:
                    if isinstance(g, dict) and isinstance(g.get('items'), list):
                        formula_items += len(g['items'])
    # 化学方程式（可选文件）：复用 equations.py 的同一套校验
    efp = os.path.join(ddir, 'modules', 'equations.json')
    if os.path.isfile(efp):
        try:
            eo = json.load(open(efp, encoding='utf-8'))
        except Exception as e:
            add('方程式文件不是合法 JSON', '%s：%s' % (subj, e))
        else:
            equation_mod.validate_output(subj, eo, add, note_latex)
            if isinstance(eo, dict) and isinstance(eo.get('groups'), list):
                equation_groups += len(eo['groups'])
                for g in eo['groups']:
                    if isinstance(g, dict) and isinstance(g.get('items'), list):
                        equation_items += len(g['items'])
    # 元素周期表（可选文件）：复用 ptable.py 的同一套校验
    pfp = os.path.join(ddir, 'modules', 'ptable.json')
    if os.path.isfile(pfp):
        try:
            po = json.load(open(pfp, encoding='utf-8'))
        except Exception as e:
            add('周期表文件不是合法 JSON', '%s：%s' % (subj, e))
        else:
            ptable_mod.validate_output(po, add, note_latex)
            if isinstance(po, dict) and isinstance(po.get('elements'), list):
                ptable_count += len(po['elements'])

# 同一科目里同一个标题出现在不同父路径下：可能是重复录入
for key, lst in all_titles.items():
    if len(lst) > 1:
        subj = key.split('||')[1]
        parents = set(x[0] for x in lst)
        if len(parents) > 1:
            add('同科目内重复标题', '%s：「%s」出现在 %d 个不同位置'
                % (subj, lst[0][1], len(parents)))

# 图片在各科数据文件夹的 img/ 里，不允许出现没人引用的图（导入按科目文件夹整包打包）
old_img_root = os.path.join(ASSETS, 'img')
if os.path.exists(old_img_root):
    add('旧的顶层 assets/img 目录还在', old_img_root)
orphans = []
data_root = os.path.join(ASSETS, 'data')
for dp, _dirs, fns in os.walk(data_root):
    for fn in fns:
        if os.path.splitext(fn)[1].lower() not in ('.png', '.jpg', '.jpeg', '.webp'):
            continue
        rel = os.path.relpath(os.path.join(dp, fn), ASSETS).replace(os.sep, '/')
        if rel not in image_refs:
            orphans.append(rel)
if orphans:
    add('配图未被任何知识点/例题引用', '、'.join(sorted(orphans)[:20]))

print('分组节点：%d' % groups)
print('叶子节点：%d' % leaves)
print('编号总数：%d' % len(all_ids))
if formula_groups or formula_items:
    print('公式：%d 组 / %d 条' % (formula_groups, formula_items))
if equation_groups or equation_items:
    print('方程式：%d 组 / %d 条' % (equation_groups, equation_items))
if ptable_count:
    print('元素周期表：%d 条元素' % ptable_count)
print('引用配图：%d 张' % len(image_refs))
print('例题：%d 道' % examples_total)
if latex_stats:
    print('\n非规范 LaTeX 写法统计（%s）：' % (
        '严格检查' if STRICT_LATEX else 'P2-B 迁移前只统计，不计入问题'))
    for k, ent in latex_stats.items():
        print('【%s】%d 处' % (k, ent[0]))
        for x in ent[1]:
            print('  - ' + x)
else:
    print('\n非规范 LaTeX 写法统计：无。')
if not problems:
    print('\n未发现问题。')
else:
    print('\n发现问题：')
    for k, v in problems.items():
        print('\n【%s】%d 处' % (k, len(v)))
        for x in v[:40]:
            print('  -', x)
        if len(v) > 40:
            print('  ... 其余 %d 处省略' % (len(v) - 40))
    sys.exit(1)
