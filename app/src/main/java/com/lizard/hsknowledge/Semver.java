package com.lizard.hsknowledge;

/**
 * 版本号解析与比较：纯 Java，不依赖 Android，桌面可单测。
 *
 * 规则（与发布流程的约定一致）：
 *  - 先比 major.minor.patch 三段；
 *  - 三段相同再比测试版序号：pre2 比 pre1 新，但任何 pre 都比同号正式版旧；
 *  - 只写 "pre" 不带数字按 pre1 算。
 */
final class Semver {
    private Semver() {}

    /** 解析 "v4.3.2" / "4.3.2pre3" → {major, minor, patch}；缺的段按 0。 */
    static int[] parse(String v) {
        int[] parts = new int[3];
        if (v == null) return parts;
        int idx = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length() && idx < 3; i++) {
            char c = v.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            } else if (sb.length() > 0) {
                parts[idx++] = parseIntSafe(sb.toString());
                sb.setLength(0);
                if (idx >= 3) break;
            }
        }
        if (sb.length() > 0 && idx < 3) parts[idx++] = parseIntSafe(sb.toString());
        return parts;
    }

    /** 测试版序号：3.12.5pre2 → 2；不是测试版 → 0；只写 pre 不带数字按 1。 */
    static int pre(String v) {
        if (v == null) return 0;
        String s = v.toLowerCase();
        int i = s.indexOf("pre");
        if (i < 0) return 0;
        int j = i + 3, n = 0;
        while (j < s.length() && s.charAt(j) >= '0' && s.charAt(j) <= '9') {
            n = n * 10 + (s.charAt(j) - '0');
            j++;
        }
        return n > 0 ? n : 1;
    }

    /** a 比 b 新返回 1，旧返回 -1，相同返回 0。 */
    static int compare(String a, String b) {
        int[] x = parse(a), y = parse(b);
        for (int i = 0; i < 3; i++) {
            if (x[i] < y[i]) return -1;
            if (x[i] > y[i]) return 1;
        }
        int p = pre(a), q = pre(b);
        if (p == 0 && q == 0) return 0;
        if (p == 0) return 1;      // a 是正式版 → 比 b 的测试版新
        if (q == 0) return -1;
        return (p < q) ? -1 : (p > q ? 1 : 0);
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }
}
