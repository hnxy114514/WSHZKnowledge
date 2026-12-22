package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * 行内公式与标记解析（纯函数，不依赖 Android）。
 *
 * 把原来挤在 MainActivity.applyMarkup 里的「扫描 + 分支」抽出来：
 * 输入是已经过 mdFold/latexToText 的文本，输出 token 列表；
 * 渲染仍是 MainActivity 的事（把 token 转成 Span）。
 *
 * 规则与旧实现逐条对齐（上下标、**重点**、行内代码、分式/根号/向量的占位块），
 * 这样抽出来只是换位置，显示结果不变。
 */
final class EquationParser {

    static final char F_BEG = '\uE000';   // 分数块开始
    static final char F_MID = '\uE001';   // 分子/分母分隔
    static final char F_END = '\uE002';   // 分数块结束
    static final char R_BEG = '\uE003';   // 根号块开始
    static final char R_END = '\uE004';   // 根号块结束
    static final char V_BEG = '\uE005';   // 向量块开始
    static final char V_END = '\uE006';   // 向量块结束
    static final char X_BEG = '\uE007';   // 带条件等号块开始（\xequal{条件}）
    static final char X_END = '\uE008';   // 带条件等号块结束
    static final char A_BEG = '\uE00B';   // 关系箭头块开始（\to / \rightleftharpoons）
    static final char A_END = '\uE00C';   // 关系箭头块结束
    static final char C_BEG = '\uE009';   // 行内代码开始
    static final char C_END = '\uE00A';   // 行内代码结束

    /** 普通文字。 */
    static final int TEXT = 0;
    /** 分式/根号/向量占位块，text 是原始块字符串，script 表示是否被上/下标包着。 */
    static final int BLOCK = 1;
    /** 上标，text 是内容。 */
    static final int SUP = 2;
    /** 下标，text 是内容。 */
    static final int SUB = 3;
    /** **重点**，inner 是内部 token（可再含上下标/公式块）。 */
    static final int BOLD = 4;
    /** 行内代码，text 是内容。 */
    static final int CODE = 5;

    static final class Tok {
        final int kind;
        final String text;
        final List<Tok> inner;
        /** 仅 BLOCK 用：0 独立块，1 上标里的块，2 下标里的块。 */
        final int script;

        Tok(int kind, String text, List<Tok> inner, int script) {
            this.kind = kind;
            this.text = text;
            this.inner = inner;
            this.script = script;
        }
    }

    private EquationParser() {
    }

    /** 找到分数/根号占位块的结束位置（支持嵌套），返回 {分子分母分隔位, 结束位}。 */
    static int[] findBlock(String s, int from) {
        int depth = 1, mid = -1, i = from;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == F_BEG || c == R_BEG) depth++;
            else if (c == F_END || c == R_END) {
                depth--;
                if (depth == 0) return new int[]{mid, i};
            } else if (c == F_MID && depth == 1) mid = i;
            i++;
        }
        return new int[]{mid, -1};
    }

    /** 把一段文本拆成 token；空字符串返回空列表。 */
    static List<Tok> parse(String s) {
        List<Tok> out = new ArrayList<Tok>();
        StringBuilder buf = new StringBuilder();
        int i = 0, n = s == null ? 0 : s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == F_BEG || c == R_BEG || c == V_BEG || c == X_BEG || c == A_BEG) {
                int[] b;
                if (c == V_BEG) b = new int[]{-1, vecEnd(s, i + 1)};
                else if (c == X_BEG) b = new int[]{-1, s.indexOf(X_END, i + 1)};
                else if (c == A_BEG) b = new int[]{-1, s.indexOf(A_END, i + 1)};
                else {
                    b = findBlock(s, i + 1);
                }
                if (b[1] > i) {
                    flush(out, buf);
                    out.add(new Tok(BLOCK, s.substring(i, b[1] + 1), null, 0));
                    i = b[1] + 1;
                    continue;
                }
                buf.append(c);
                i++;
                continue;
            }
            if (c == C_BEG) {
                int e = s.indexOf(C_END, i + 1);
                if (e > i) {
                    flush(out, buf);
                    out.add(new Tok(CODE, s.substring(i + 1, e), null, 0));
                    i = e + 1;
                    continue;
                }
                buf.append(c);
                i++;
                continue;
            }
            if ((c == '^' || c == '_') && i + 1 < n) {
                boolean sup = (c == '^');
                int j = i + 1;
                // 跳过 ^ / _ 后的空白（C_6 ^{2} 这种写法）：否则把空格当参数
                while (j < n) {
                    char ws = s.charAt(j);
                    if (ws == ' ' || ws == '\n' || ws == '\t' || ws == '\r') j++;
                    else break;
                }
                if (j >= n) { buf.append(c); i++; continue; }
                String inner;
                int next;
                if (s.charAt(j) == '{') {
                    int depth = 0, e = j;
                    StringBuilder sb = new StringBuilder();
                    while (e < n) {
                        char cc = s.charAt(e);
                        if (cc == '{') {
                            depth++;
                            if (depth > 1) sb.append(cc);
                        } else if (cc == '}') {
                            depth--;
                            if (depth == 0) {
                                e++;
                                break;
                            }
                            sb.append(cc);
                        } else {
                            sb.append(cc);
                        }
                        e++;
                    }
                    inner = sb.toString();
                    next = e;
                } else {
                    char nx = s.charAt(j);
                    boolean mark = Character.isLetterOrDigit(nx)
                            || nx == '+' || nx == '-' || nx == '−' || nx == '°' || nx == '′';
                    if (!mark) {
                        buf.append(c);
                        i++;
                        continue;
                    }
                    inner = String.valueOf(nx);
                    next = j + 1;
                }
                flush(out, buf);
                if (inner.indexOf(F_BEG) >= 0 || inner.indexOf(R_BEG) >= 0
                        || inner.indexOf(V_BEG) >= 0 || inner.indexOf(X_BEG) >= 0
                        || inner.indexOf(A_BEG) >= 0) {
                    out.add(new Tok(BLOCK, inner, null, sup ? 1 : 2));
                } else {
                    out.add(new Tok(sup ? SUP : SUB, inner, null, 0));
                }
                i = next;
                continue;
            }
            if (c == '*' && i + 1 < n && s.charAt(i + 1) == '*') {
                int end = s.indexOf("**", i + 2);
                if (end < 0) {
                    buf.append(c);
                    i++;
                    continue;
                }
                flush(out, buf);
                out.add(new Tok(BOLD, null, parse(s.substring(i + 2, end)), 0));
                i = end + 2;
                continue;
            }
            buf.append(c);
            i++;
        }
        flush(out, buf);
        return out;
    }

    private static int vecEnd(String s, int from) {
        int i = s.indexOf(V_END, from);
        return i;
    }

    private static void flush(List<Tok> out, StringBuilder buf) {
        if (buf.length() > 0) {
            out.add(new Tok(TEXT, buf.toString(), null, 0));
            buf.setLength(0);
        }
    }
}
