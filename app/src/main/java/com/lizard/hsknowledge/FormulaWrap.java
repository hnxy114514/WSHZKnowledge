package com.lizard.hsknowledge;

/**
 * 公式断行规范化（纯逻辑，可桌面单测）。
 *
 * 背景：公式里的化学式、数字+单位、上下标一旦被 TextView 按字符断行，就会出现
 * 「H₂」被拆成「H」和「₂」、「1 mol」被拆成「1」和「mol」这种难看情况。
 * 本类把不适合断行的位置换成不换行空格（U+00A0），只在真正该断的地方留普通空格。
 *
 * 两种模式：
 *  - MODE_ATOMIC：整条就是公式（公式汇总、方程式、电子排布）。只在运算符两侧留断点，
 *    其余空格全部粘住，中文也粘住；
 *  - MODE_INLINE：公式夹在自然语言正文里（知识点正文、AI 回复）。只保护「数字+单位」
 *    「数字+运算符+数字」这类片段，正文的中文断点保持原样，避免整段变成不断行的大块。
 */
final class FormulaWrap {
    private FormulaWrap() {}

    /** 整条公式：只在运算符处断行。 */
    static final int MODE_ATOMIC = 0;
    /** 公式夹在正文里：只保护数字/单位这类片段，正文断点保留。 */
    static final int MODE_INLINE = 1;

    private static final char NBSP = '\u00A0';

    /** 紧跟数字后面、应当与之粘在一起的常见单位。小写比较。 */
    private static final String[] UNITS = {
            "mol", "mmol", "kmol", "km", "cm", "mm", "nm", "pm", "kg", "mg", "ug", "ml", "ml",
            "kj", "j", "kj/mol", "j/(mol·k)", "kw", "w", "kpa", "pa", "mpa", "atm", "l", "s", "min",
            "h", "km/s", "m/s", "m/s2", "g", "k", "度", "秒", "分钟", "小时", "升", "毫升", "克",
            "千克", "毫克", "米", "厘米", "毫米", "千米"
    };

    /** 顶层运算符：允许在这里断行（并且后面补一个普通空格）。 */
    private static boolean isOperatorAtTop(String cmd) {
        return "\\xequal".equals(cmd) || "\\xlongequal".equals(cmd)
                || "\\to".equals(cmd) || "\\rightarrow".equals(cmd)
                || "\\longto".equals(cmd) || "\\longrightarrow".equals(cmd)
                || "\\longlongrightarrow".equals(cmd)
                || "\\rightleftharpoons".equals(cmd) || "\\leftrightharpoons".equals(cmd)
                || "\\rightleftarrows".equals(cmd) || "\\leftrightarrows".equals(cmd)
                || "\\leftrightarrow".equals(cmd) || "\\Rightarrow".equals(cmd)
                || "\\Leftrightarrow".equals(cmd);
    }

    /**
     * 规范化一段公式 / 含公式的正文。
     *
     * @param src  原始文本（已经过 mdFold，还没过 latexToText 或已经过都可以）
     * @param mode MODE_ATOMIC / MODE_INLINE
     */
    static String normalize(String src, int mode) {
        if (src == null || src.length() == 0) return "";
        StringBuilder sb = new StringBuilder(src.length() + 16);
        int i = 0;
        int depth = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (c == '{') { depth++; sb.append(c); i++; continue; }
            if (c == '}') { if (depth > 0) depth--; sb.append(c); i++; continue; }

            // 命令：整体复制（含花括号参数），顶层运算符留断点
            if (c == '\\') {
                int j = i + 1;
                while (j < src.length() && Character.isLetter(src.charAt(j))) j++;
                String cmd = src.substring(i, j);
                boolean op = depth == 0 && isOperatorAtTop(cmd);
                // 复制可能的参数（\xequal{点燃}、\text{浓}、\ce{H2O}…）
                if (j < src.length() && src.charAt(j) == '{') {
                    int d2 = 0;
                    while (j < src.length()) {
                        char cc = src.charAt(j);
                        if (cc == '{') d2++;
                        else if (cc == '}') { d2--; if (d2 == 0) { j++; break; } }
                        j++;
                    }
                }
                String whole = src.substring(i, j);
                if (op) {
                    trimTrailingSpace(sb);
                    if (sb.length() > 0) sb.append(NBSP);
                    sb.append(whole);
                    sb.append(' ');
                } else if ("\\quad".equals(cmd) || "\\qquad".equals(cmd)) {
                    // 热化学方程式里的 \quad 只是排版间距，不该成为断点
                    sb.append(NBSP);
                } else {
                    sb.append(whole);
                }
                i = j;
                continue;
            }

            // 顶层加号：公式里的运算符（化学式里的电荷 + 在花括号内，depth>0 不受影响）
            if (c == '+' && depth == 0 && mode == MODE_ATOMIC) {
                trimTrailingSpace(sb);
                if (sb.length() > 0) sb.append(NBSP);
                sb.append('+').append(' ');
                i++;
                continue;
            }

            if (c == ' ') {
                if (mode == MODE_ATOMIC) {
                    sb.append(NBSP);          // 整条公式：空格一律粘住
                    i++;
                    continue;
                }
                // 混排模式：只有「数字 + 单位」这种片段才粘住
                if (isNumberUnitGap(sb, src, i)) {
                    sb.append(NBSP);
                } else {
                    sb.append(' ');
                }
                i++;
                continue;
            }

            // 混排模式下的中文断点保护：\text{...} 内部已经在命令分支整体复制，这里不再处理
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    /** 末尾若是数字或小数点（含上标闭合），判断后一个词是不是单位，是就不让断。 */
    private static boolean isNumberUnitGap(StringBuilder sb, String src, int spaceIdx) {
        // 向前找数字（允许 } ^{} 结尾，如 10^{23} mol）
        int p = sb.length() - 1;
        while (p >= 0) {
            char c = sb.charAt(p);
            if (Character.isDigit(c) || c == '.' || c == '}' || c == '^' || c == '{' || c == ')') {
                p--;
                continue;
            }
            break;
        }
        boolean hasNumber = false;
        for (int k = p + 1; k < sb.length(); k++) {
            if (Character.isDigit(sb.charAt(k))) { hasNumber = true; break; }
        }
        if (!hasNumber) return false;

        // 向后取一个词
        int q = spaceIdx + 1;
        while (q < src.length()) {
            char c = src.charAt(q);
            if (Character.isLetterOrDigit(c) || c == '/' || c == '·' || c == '(' || c == ')'
                    || c == '^' || c == '{' || c == '}' || c == '%') q++;
            else break;
        }
        String word = src.substring(spaceIdx + 1, q).toLowerCase();
        if (word.length() == 0) return false;
        for (String u : UNITS) {
            if (word.equals(u) || word.startsWith(u + "/") || word.startsWith(u + "(")) return true;
        }
        return false;
    }

    private static void trimTrailingSpace(StringBuilder sb) {
        while (sb.length() > 0) {
            char last = sb.charAt(sb.length() - 1);
            if (last == ' ' || last == NBSP) sb.setLength(sb.length() - 1);
            else break;
        }
    }
}
