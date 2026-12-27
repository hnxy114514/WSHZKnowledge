# -*- coding: utf-8 -*-
"""LaTeX 子集的共享白名单和文本体检（check_data.py / formulas.py 共用）。

白名单与 MainActivity 的 LX / LX_ACC / LX_WRAP 保持一致；这里只检查一段文本的
LaTeX 写法，不依赖数据文件结构。
"""
import re

# ---- 渲染器认识的 LaTeX 命令（与 MainActivity 的 LX / LX_ACC / LX_WRAP 保持一致）----
LX = """alpha beta gamma Gamma delta Delta epsilon varepsilon zeta eta theta Theta iota kappa lambda Lambda
mu nu xi Xi pi Pi rho sigma Sigma tau upsilon Upsilon phi varphi Phi chi psi Psi omega Omega
times cdot div pm mp ast star circ bullet oplus otimes sum prod int oint partial nabla hbar ell infty
le leq leqslant ge geq geqslant ne neq approx equiv sim simeq propto ll gg in notin ni subset subseteq
subsetneqq supset supseteq cup cap emptyset varnothing complement forall exists nexists neg land lor
to rightarrow leftarrow leftrightarrow Rightarrow Leftarrow Leftrightarrow implies iff
longlongrightarrow longrightarrow longleftarrow Longleftarrow Longrightarrow uparrow downarrow updownarrow
nearrow searrow mapsto angle perp parallel therefore because degree prime ldots dots cdots vdots ddots
rightleftharpoons leftrightharpoons rightleftarrows leftrightarrows rightleftharpoonup
triangle odot square bigcirc arc backslash mid nmid
sin cos tan cot sec csc arcsin arccos arctan log ln lg lim exp max min sup inf det gcd quad qquad""".split()

LX_ACC = "overline bar hat widehat tilde widetilde dot ddot underline".split()
LX_WRAP = "text textrm mathrm mathbf mathit operatorname mbox mathbb mathcal mathfrak mathsf mathtt ce chem".split()
NOARG = ("left right displaystyle textstyle limits nolimits big Big bigl bigr Bigl Bigr "
         "begin end frac dfrac tfrac binom dbinom tbinom sqrt vec overrightarrow "
         "xequal xlongequal").split()
KNOWN = set(LX) | set(LX_ACC) | set(LX_WRAP) | set(NOARG)

# ---- 非规范写法（P2-A 统计；P2-B 迁移完成后 STRICT 由调用方决定）----
GREEK_CHARS = set("αβγδεζηθικλμνξοπρστυφχψωΑΒΓΔΕΖΗΘΙΚΛΜΝΞΟΠΡΣΤΥΦΧΨΩϑϕϖϱς")
UNI_OPERATORS = "×÷≤≥≠±∓"
BARE_FUNC_RE = re.compile(
    r"(?<![\\A-Za-z])(arcsin|arccos|arctan|sin|cos|tan|cot|sec|csc|log|ln|lg|lim|exp|max|min|sup|inf|det|gcd)(?![A-Za-z])")


def braces_ok(s):
    """忽略 \\{ \\} 后的花括号配平"""
    d = 0
    i = 0
    while i < len(s):
        c = s[i]
        if c == '\\':
            i += 2
            continue
        if c == '{':
            d += 1
        elif c == '}':
            d -= 1
            if d < 0:
                return False
        i += 1
    return d == 0


def audit_text(where, s, add, note=None):
    """检查一段文本里的 LaTeX 写法。add(kind, msg) 报问题；
    note(kind, where, snip) 用于非规范写法（check_data 用来统计）；不传时按问题报。
    """
    if not s:
        return
    if note is None:
        def note(kind, w, snip):
            add(kind, '%s：%s' % (w, (snip or '').replace('\n', '\\n')))
    # 花括号配平
    if not braces_ok(s):
        add('花括号不配平', '%s：%s' % (where, s[:70]))
    # 不认识的 LaTeX 命令（会原样显示成 \xxx）
    for m in re.finditer(r'\\([A-Za-z]+)', s):
        cmd = m.group(1)
        if cmd not in KNOWN:
            add('未支持的 LaTeX 命令', '%s：\\%s ｜ %s' % (where, cmd, s[:60]))
    # 裸 ^ 或 _ 后面没跟 { 也没跟单个字符（渲染成上/下标失败）
    for m in re.finditer(r'(?<!\\)[\^_](?!\{|\w)', s):
        add('上/下标写法异常', '%s：%s' % (where, s[:70]))
        break
    # \frac 必须有两个参数
    for m in re.finditer(r'\\(?:frac|dfrac|tfrac)\s*\{', s):
        i = m.end() - 1
        cnt = 0
        n1 = n2 = False
        j, d = i, 0
        while j < len(s):
            if s[j] == '\\':
                j += 2
                continue
            if s[j] == '{':
                d += 1
            elif s[j] == '}':
                d -= 1
                if d == 0:
                    cnt += 1
                    j += 1
                    break
            j += 1
        n1 = cnt == 1
        # 第二组必须紧挨着第一组（中间只允许空格）：\frac{a^{m}{n}} 不能拿后面的 { 蒙混过关
        while j < len(s) and s[j] == ' ':
            j += 1
        d = 0
        if j < len(s) and s[j] == '{':
            while j < len(s):
                if s[j] == '\\':
                    j += 2
                    continue
                if s[j] == '{':
                    d += 1
                elif s[j] == '}':
                    d -= 1
                    if d == 0:
                        n2 = True
                        break
                j += 1
        if not (n1 and n2):
            add('frac 参数不完整', '%s：%s' % (where, s[:70]))
    # 残留未转换的上标字符
    if re.search(r'[⁰¹²³⁴⁵⁶⁷⁸⁹]', s):
        add('残留上标字符', '%s：%s' % (where, s[:70]))
    # 行尾反斜杠 / 连续空行
    if s.rstrip().endswith('\\'):
        add('行尾多余反斜杠', '%s：%s' % (where, s[-40:]))
    if '\n\n\n' in s:
        add('连续空行', '%s' % where)
    # 希腊字母后直接跟数字：多半是漏了 _{}（issue #73）
    for m in re.finditer(r'[α-ωΑ-Ω][0-9]', s):
        add('疑似下标漏写', '%s：%s' % (where, s[max(0, m.start() - 20):m.end() + 10]))
        break
    # 非规范 LaTeX 写法
    for idx, ch in enumerate(s):
        if ch in GREEK_CHARS:
            note('Unicode 希腊字母', where, s[max(0, idx - 15):idx + 15])
        if ch in UNI_OPERATORS:
            note('Unicode 运算符', where, s[max(0, idx - 15):idx + 15])
    for m in BARE_FUNC_RE.finditer(s):
        note('裸函数名', where, s[max(0, m.start() - 15):m.end() + 15])
