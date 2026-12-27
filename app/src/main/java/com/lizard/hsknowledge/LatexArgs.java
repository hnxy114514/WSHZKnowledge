package com.lizard.hsknowledge;

/**
 * LaTeX 命令参数读取（纯逻辑，可桌面单测）。
 *
 * 为什么不能只跳空格：FormulaWrap 会给行内公式插入 WORD JOINER（U+2060），
 * 用来阻止 TextView 在公式中间断行。遇到 {@code \sqrt{\frac{GM}{R}}} 这种
 * 命令套命令的结构时，WJ 会落在 \frac 的分子与分母之间。若这里把 WJ 当成
 * 第二个参数，真正的 {R} 就会落到分数外面，原样显示成 {R}。
 */
final class LatexArgs {

    private LatexArgs() { }

    /** 读参数前要跳过的不可见/空白字符：ASCII 空白、NBSP、WJ、ZWSP、BOM。 */
    private static boolean isGap(char c) {
        return c == ' ' || c == '\n' || c == '\t' || c == '\r'
                || c == '\u00A0' || c == '\u2060' || c == '\u200B' || c == '\uFEFF';
    }

    static String read(String s, int pos, int[] used) {
        int n = s.length();
        while (pos < n && isGap(s.charAt(pos))) pos++;
        if (pos >= n) { used[0] = pos; return ""; }
        if (s.charAt(pos) == '{') {
            int depth = 0, i = pos;
            StringBuilder sb = new StringBuilder();
            while (i < n) {
                char c = s.charAt(i);
                if (c == '{') { depth++; if (depth > 1) sb.append(c); }
                else if (c == '}') {
                    depth--;
                    if (depth == 0) { i++; break; }
                    sb.append(c);
                } else sb.append(c);
                i++;
            }
            used[0] = i;
            return sb.toString();
        }
        char c = s.charAt(pos);
        if (c == '\\') {
            int j = pos + 1;
            while (j < n && Character.isLetter(s.charAt(j))) j++;
            if (j > pos + 1) { used[0] = j; return s.substring(pos, j); }
            used[0] = Math.min(n, pos + 2);
            return s.substring(pos, used[0]);
        }
        used[0] = pos + 1;
        return String.valueOf(c);
    }
}
