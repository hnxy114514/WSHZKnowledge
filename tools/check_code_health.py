# -*- coding: utf-8 -*-
"""P0 代码健康门禁（2026-12-30）。

不是“代码风格警察”，只守几条能直接变屎山的线：
- MainActivity 行数只降不升（棘轮，当前基线 see tools/code_health_baseline.json）；
- 每个文件的裸 `new Thread(` 数量、`catch (Throwable` 数量只降不升；
- >=200 行的方法数量、>2000 行的 Java 文件数量只降不升；
- docs/开发手册.md 与 docs/总方案.md 里 `MainActivity.java` 的现查行数必须等于实测值。

用法（仓库根）：
    python tools/check_code_health.py                 # 检查；违规退出 1
    python tools/check_code_health.py --write-baseline  # 在“确认是改进”后下调基线
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA_DIR = os.path.join(ROOT, "app", "src", "main", "java", "com", "lizard", "hsknowledge")
BASELINE = os.path.join(ROOT, "tools", "code_health_baseline.json")
DOC_DEV = os.path.join(ROOT, "docs", "开发手册.md")
DOC_PLAN = os.path.join(ROOT, "docs", "总方案.md")
MAIN = os.path.join(JAVA_DIR, "MainActivity.java")

THREAD_RE = re.compile(r"new\s+Thread\s*\(")
CATCH_RE = re.compile(r"catch\s*\(\s*Throwable\b")
METHOD_RE = re.compile(
    r'(?m)^    (?:public |private |protected |static |final |synchronized )*'
    r'(?:<[^>]+>\s+)?[\w.\[\]<>]+\s+(\w+)\s*\([^;{}]*\)\s*(?:throws [^{]+)?\{'
)


def _match_brace(text, i):
    """从 text[i]=='{' 找到匹配的右括号；跳过字符串/字符/注释。"""
    depth = 0
    j = i
    n = len(text)
    state = 0
    while j < n:
        c = text[j]
        if state == 0:
            if c == '"':
                state = 1
            elif c == "'":
                state = 2
            elif c == '/' and j + 1 < n and text[j + 1] == '/':
                state = 3
                j += 2
                continue
            elif c == '/' and j + 1 < n and text[j + 1] == '*':
                state = 4
                j += 2
                continue
            elif c == '{':
                depth += 1
            elif c == '}':
                depth -= 1
                if depth == 0:
                    return j
        elif state == 1:
            if c == '\\':
                j += 2
                continue
            if c == '"':
                state = 0
        elif state == 2:
            if c == '\\':
                j += 2
                continue
            if c == "'":
                state = 0
        elif state == 3:
            if c == '\n':
                state = 0
        elif state == 4:
            if c == '*' and j + 1 < n and text[j + 1] == '/':
                state = 0
                j += 2
                continue
        j += 1
    return -1


def _java_files():
    return sorted(fn for fn in os.listdir(JAVA_DIR) if fn.endswith(".java"))


def _line_count(path):
    with open(path, "r", encoding="utf-8", errors="replace") as f:
        return sum(1 for _ in f)


def _metrics():
    files = _java_files()
    raw_threads = {}
    catches = {}
    long_methods = []
    over_2000 = []
    total_lines = 0
    for fn in files:
        p = os.path.join(JAVA_DIR, fn)
        text = open(p, "r", encoding="utf-8", errors="replace").read()
        lines = _line_count(p)
        total_lines += lines
        nt = len(THREAD_RE.findall(text))
        nc = len(CATCH_RE.findall(text))
        if nt:
            raw_threads[fn] = nt
        if nc:
            catches[fn] = nc
        if lines > 2000:
            over_2000.append(fn)
        for m in METHOD_RE.finditer(text):
            b = text.find("{", m.end() - 1)
            if b < 0:
                continue
            e = _match_brace(text, b)
            if e < 0:
                continue
            size = text.count("\n", b, e) + 1
            if size >= 200:
                line = text.count("\n", 0, m.start()) + 1
                long_methods.append((size, fn, m.group(1), line))
    long_methods.sort(reverse=True)
    return {
        "main_activity_lines": _line_count(MAIN),
        "java_files": len(files),
        "total_java_lines": total_lines,
        "raw_threads": dict(sorted(raw_threads.items())),
        "catch_throwable": dict(sorted(catches.items())),
        "long_methods_200": len(long_methods),
        "long_methods_detail": ["%s:%d %s (%d)" % (fn, ln, name, size) for size, fn, name, ln in long_methods],
        "files_over_2000_lines": len(over_2000),
        "files_over_2000_detail": over_2000,
    }


def _docs_errors(main_lines):
    errors = []
    try:
        dev = open(DOC_DEV, encoding="utf-8").read()
        vals = re.findall(r"MainActivity\.java[^\n]{0,140}?现查\s*([\d,]+)\s*行", dev)
        if not vals:
            errors.append("开发手册里没有找到「MainActivity.java … 现查 N 行」，请补上现查行数")
        for v in vals:
            if int(v.replace(",", "")) != main_lines:
                errors.append("开发手册写 MainActivity.java 现查 %s 行，实测 %d 行" % (v, main_lines))
    except Exception as e:
        errors.append("读取 docs/开发手册.md 失败：%s" % e)
    try:
        plan = open(DOC_PLAN, encoding="utf-8").read()
        vals = re.findall(r"MainActivity\.java[^\n]{0,60}?([\d][\d,]*)\s*行", plan)
        if not vals:
            errors.append("总方案里没有找到「MainActivity.java N 行」，请补上现查行数")
        for v in vals:
            if int(v.replace(",", "")) != main_lines:
                errors.append("总方案写 MainActivity.java %s 行，实测 %d 行" % (v, main_lines))
    except Exception as e:
        errors.append("读取 docs/总方案.md 失败：%s" % e)
    return errors


def _load_baseline():
    if not os.path.isfile(BASELINE):
        return None
    return json.load(open(BASELINE, encoding="utf-8"))


def _compare(cur, base):
    errors = []
    if cur["main_activity_lines"] > base.get("main_activity_lines", 0):
        errors.append("MainActivity 行数增长：%d > 基线 %d（禁止继续膨胀）"
                      % (cur["main_activity_lines"], base.get("main_activity_lines", 0)))
    elif cur["main_activity_lines"] < base.get("main_activity_lines", 0):
        print("提示：MainActivity 已从 %d 降到 %d，可考虑 --write-baseline 下调基线"
              % (base.get("main_activity_lines", 0), cur["main_activity_lines"]))
    for key, label in (("long_methods_200", "≥200 行的方法"), ("files_over_2000_lines", ">2000 行的 Java 文件")):
        if cur[key] > base.get(key, 0):
            errors.append("%s数量增长：%d > 基线 %d" % (label, cur[key], base.get(key, 0)))
    for key, label in (("raw_threads", "裸 new Thread("), ("catch_throwable", "catch (Throwable")):
        base_map = base.get(key) or {}
        for fn, n in (cur[key] or {}).items():
            old = base_map.get(fn, 0)
            if n > old:
                errors.append("%s 新增/增加：%s %d > 基线 %d" % (label, fn, n, old))
    return errors


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    cur = _metrics()
    if "--write-baseline" in argv:
        data = dict(cur)
        data["updated"] = "2026-12-30"
        data["note"] = "P0 代码健康门禁基线；只降不升，确认改进后手动 --write-baseline"
        with open(BASELINE, "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps(data, ensure_ascii=False, indent=1) + "\n")
        print("已写入基线：%s" % BASELINE)
        print("MainActivity %d 行 / Java %d 文件 %d 行 / 裸线程 %d / catchThrowable %d / ≥200行方法 %d / >2000行文件 %d"
              % (cur["main_activity_lines"], cur["java_files"], cur["total_java_lines"],
                 sum(cur["raw_threads"].values()), sum(cur["catch_throwable"].values()),
                 cur["long_methods_200"], cur["files_over_2000_lines"]))
        return 0

    base = _load_baseline()
    if base is None:
        print("缺少基线 %s，先运行：python tools/check_code_health.py --write-baseline" % BASELINE)
        return 1
    errors = _compare(cur, base)
    errors += _docs_errors(cur["main_activity_lines"])

    print("MainActivity %d 行（基线 %d）" % (cur["main_activity_lines"], base.get("main_activity_lines", 0)))
    print("Java %d 文件 / %d 行；裸 new Thread %d；catch(Throwable) %d；≥200 行方法 %d；>2000 行文件 %d"
          % (cur["java_files"], cur["total_java_lines"], sum(cur["raw_threads"].values()),
             sum(cur["catch_throwable"].values()), cur["long_methods_200"], cur["files_over_2000_lines"]))
    if cur["long_methods_detail"]:
        print("超长方法：")
        for x in cur["long_methods_detail"]:
            print("  - " + x)
    if cur["files_over_2000_detail"]:
        print("超大文件：" + ", ".join(cur["files_over_2000_detail"]))
    if errors:
        print("\n代码健康门禁失败（%d 项）：" % len(errors))
        for e in errors:
            print("  - " + e)
        return 1
    print("\n代码健康门禁通过。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
