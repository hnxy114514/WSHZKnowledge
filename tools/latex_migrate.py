# -*- coding: utf-8 -*-
"""P2-B/W5：把知识点源树（tools/subjects/<key>/tree.json）里的 Unicode 数学写法迁成 LaTeX 命令（也可被 build_authored / content_schema 复用）。

迁移范围（与 check_data.py 的「非规范写法统计」一致）：
  Unicode 希腊字母 → \\alpha …；× ÷ ≤ ≥ ≠ ± ∓ → \\times \\div \\le \\ge \\ne \\pm \\mp；
  裸函数名 sin/cos/... → \\sin \\cos ...

直接在解析后的 JSON 对象字符串上迁移，不再按 Python 源码行/字面量改；源文件写 ``\\alpha``（JSON 里是双反斜杠）。
命令后面紧跟字母或汉字时插一个空组 ``{}`` 当分隔符（如 ``\\Delta{}x``），渲染器会吃掉空组，
避免把后面的字并进命令名（本项目的 LaTeX 解析把汉字也当字母）。

用法：python tools/latex_migrate.py            # 只预览统计，不写文件
      python tools/latex_migrate.py --apply    # 写回 tree.json 并重新生成 tree.py
"""
import argparse
import ast
import collections
import io
import os
import re
import sys
import tokenize

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SUBJ_DIR = os.path.join(ROOT, "tools", "subjects")

# 只收当前数据里出现过的 + LaTeX 标准的大写希腊字母；没映射的希腊字母留着，由 check_data 统计提醒
GREEK_CMD = {
    "α": "alpha", "β": "beta", "γ": "gamma", "δ": "delta", "ε": "varepsilon",
    "ζ": "zeta", "η": "eta", "θ": "theta", "ι": "iota", "κ": "kappa",
    "λ": "lambda", "μ": "mu", "ν": "nu", "ξ": "xi", "π": "pi",
    "ρ": "rho", "σ": "sigma", "τ": "tau", "υ": "upsilon", "φ": "varphi",
    "χ": "chi", "ψ": "psi", "ω": "omega",
    "Γ": "Gamma", "Δ": "Delta", "Θ": "Theta", "Λ": "Lambda", "Ξ": "Xi",
    "Π": "Pi", "Σ": "Sigma", "Υ": "Upsilon", "Φ": "Phi", "Ψ": "Psi", "Ω": "Omega",
}
OP_CMD = {"×": "times", "÷": "div", "≤": "le", "≥": "ge", "≠": "ne", "±": "pm", "∓": "mp"}
FUNC_NAMES = ("arcsin", "arccos", "arctan", "sin", "cos", "tan", "cot", "sec", "csc",
              "log", "ln", "lg", "lim", "exp", "max", "min", "sup", "inf", "det", "gcd")
FUNC_RE = re.compile(r"(?<![\\A-Za-z])(" + "|".join(FUNC_NAMES) + r")(?![A-Za-z])")
CMD_RE = re.compile(r"\\([A-Za-z]+)")

# 供 normalize_text（构建管线里把命令还原成 Unicode，保证老的分式/上标处理逻辑不受影响）
CMD_TO_SYMBOL = {}
for _ch, _cmd in GREEK_CMD.items():
    CMD_TO_SYMBOL[_cmd] = _ch
for _ch, _cmd in OP_CMD.items():
    CMD_TO_SYMBOL[_cmd] = _ch
for _name in FUNC_NAMES:
    CMD_TO_SYMBOL[_name] = _name
FUNC_CMD_SET = set(FUNC_NAMES)


def _needs_sep(s, i):
    """命令后面紧跟字母（含汉字）时要插空组断开；后面是另一个要转成命令的希腊字母则不用。"""
    return i < len(s) and s[i].isalpha() and s[i] not in GREEK_CMD


def _scan(s):
    """返回 (迁移后的字符串, 事件列表)。事件 = (起, 止, 类别, 命令名, 是否插了空组)。"""
    out = []
    events = []
    i = 0
    n = len(s)
    while i < n:
        c = s[i]
        if c in GREEK_CMD:
            cmd = GREEK_CMD[c]
            j = i + 1
            brace = _needs_sep(s, j)
            out.append("\\" + cmd + ("{}" if brace else ""))
            events.append((i, j, "greek", cmd, brace))
            i = j
            continue
        if c in OP_CMD:
            cmd = OP_CMD[c]
            j = i + 1
            brace = _needs_sep(s, j)
            out.append("\\" + cmd + ("{}" if brace else ""))
            events.append((i, j, "op", cmd, brace))
            i = j
            continue
        m = FUNC_RE.match(s, i)
        if m:
            name = m.group(1)
            j = m.end()
            brace = _needs_sep(s, j)
            out.append("\\" + name + ("{}" if brace else ""))
            events.append((i, j, "func", name, brace))
            i = j
            continue
        out.append(c)
        i += 1
    return "".join(out), events


def migrate_text(s):
    """把一段文本里的目标写法换成 LaTeX 命令（含断开用的空组）。幂等。"""
    if not s:
        return s
    return _scan(s)[0]


def normalize_text(s):
    """migrate_text 的反向：目标命令 → 原来的 Unicode / 裸函数名，并去掉迁移时插的空组。
    用于构建管线：先还原成老写法喂给分式化 / latexify，输出前再 migrate_text 回去。"""
    if not s or "\\" not in s:
        return s
    out = []
    i = 0
    n = len(s)
    while i < n:
        if s[i] == "\\":
            m = CMD_RE.match(s, i)
            if m:
                cmd = m.group(1)
                if cmd in CMD_TO_SYMBOL:
                    if cmd in FUNC_CMD_SET and i > 0:
                        prev = s[i - 1]
                        # 老数据里早就有的 \sin 可能紧贴在字母后面（如 A\sin）；它本来就不是本次迁进去的，
                        # 还原成裸名后再迁不回来（函数名前面是字母时不算独立函数），所以原样保留
                        if ("A" <= prev <= "Z") or ("a" <= prev <= "z") or prev == "\\":
                            out.append(m.group(0))
                            i = m.end()
                            continue
                    out.append(CMD_TO_SYMBOL[cmd])
                    i = m.end()
                    if s.startswith("{}", i):
                        i += 2
                    continue
                out.append(m.group(0))
                i = m.end()
                continue
            out.append(s[i])
            i += 1
            continue
        out.append(s[i])
        i += 1
    return "".join(out)


_SIMPLE_ESC = {"\\": "\\", "'": "'", '"': '"', "a": "\a", "b": "\b", "f": "\f",
               "n": "\n", "r": "\r", "t": "\t", "v": "\v"}


def decode_with_map(body):
    """解码一个普通（非 raw）Python 字符串字面量的内容，并给每个解码字符记它在源码 body 里的起始下标。
    只处理迁移所需的定位；调用方会用 ast.literal_eval 校验解码结果。"""
    chars = []
    starts = []
    i = 0
    n = len(body)
    while i < n:
        c = body[i]
        if c == "\r" or c == "\n":
            # Python 解析源码时会把字面量里的 CRLF / 单独 CR 统一成 LF（三引号多行字符串常见）
            if c == "\r" and i + 1 < n and body[i + 1] == "\n":
                chars.append("\n")
                starts.append(i)
                i += 2
            else:
                chars.append("\n")
                starts.append(i)
                i += 1
            continue
        if c != "\\":
            chars.append(c)
            starts.append(i)
            i += 1
            continue
        if i + 1 >= n:
            chars.append("\\")
            starts.append(i)
            i += 1
            continue
        e = body[i + 1]
        if e in _SIMPLE_ESC:
            chars.append(_SIMPLE_ESC[e])
            starts.append(i)
            i += 2
            continue
        if e == "\n":
            i += 2
            continue
        if e == "\r" and i + 2 < n and body[i + 2] == "\n":
            i += 3
            continue
        if e in "01234567":
            j = i + 1
            while j < n and j < i + 4 and body[j] in "01234567":
                j += 1
            chars.append(chr(int(body[i + 1:j], 8)))
            starts.append(i)
            i = j
            continue
        if e == "x" and i + 3 < n:
            try:
                chars.append(chr(int(body[i + 2:i + 4], 16)))
                starts.append(i)
                i += 4
                continue
            except ValueError:
                pass
        if e == "u" and i + 5 < n:
            try:
                chars.append(chr(int(body[i + 2:i + 6], 16)))
                starts.append(i)
                i += 6
                continue
            except ValueError:
                pass
        if e == "U" and i + 9 < n:
            try:
                chars.append(chr(int(body[i + 2:i + 10], 16)))
                starts.append(i)
                i += 10
                continue
            except ValueError:
                pass
        # 未知转义：CPython 保留反斜杠和字符（和 ast.literal_eval 一致）
        chars.append("\\")
        starts.append(i)
        chars.append(e)
        starts.append(i + 1)
        i += 2
    return "".join(chars), starts


def _line_starts(src):
    starts = [0]
    for ln in src.splitlines(True):
        starts.append(starts[-1] + len(ln))
    return starts


def _abs_pos(starts, pos):
    row, col = pos
    return starts[row - 1] + col


def migrate_obj(obj, counts, changed):
    """递归迁移一个 JSON 对象里的所有字符串；counts 按 greek/op/func 计数，changed[0] 记改动字符串数。"""
    if isinstance(obj, str):
        new, events = _scan(obj)
        if new != obj:
            for _i, _j, kind, _name, _brace in events:
                counts[kind] += 1
            changed[0] += 1
        return new
    if isinstance(obj, list):
        return [migrate_obj(x, counts, changed) for x in obj]
    if isinstance(obj, dict):
        return {k: migrate_obj(v, counts, changed) for k, v in obj.items()}
    return obj


def main():
    ap = argparse.ArgumentParser(description="把知识点源树（tree.json）里的 Unicode 数学写法迁成 LaTeX 命令（P2-B）")
    ap.add_argument("--apply", action="store_true", help="写回 tree.json 并重新生成 tree.py；不加只预览统计")
    args = ap.parse_args()
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import content_store as CS
    total = collections.Counter()
    total_strings = 0
    changed_files = 0
    for key in CS.SUBJECT_KEYS:
        nodes = CS.load_tree(key, validate=False, check_images=False)
        counts = collections.Counter()
        changed = [0]
        new_nodes = migrate_obj(nodes, counts, changed)
        if changed[0]:
            changed_files += 1
            total.update(counts)
            total_strings += changed[0]
            print("%-10s 字符串 %3d 个：希腊字母 %4d，运算符 %3d，裸函数名 %3d" % (
                key, changed[0], counts["greek"], counts["op"], counts["func"]))
            if args.apply:
                CS.save_tree(key, new_nodes)
    print("合计：%d 个文件 %d 个字符串；希腊字母 %d，运算符 %d，裸函数名 %d %s" % (
        changed_files, total_strings, total["greek"], total["op"], total["func"],
        "（已写回 tree.json）" if args.apply else "（预览，未写文件；加 --apply 写回）"))


if __name__ == "__main__":
    main()
