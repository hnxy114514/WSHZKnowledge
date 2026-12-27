package com.lizard.hsknowledge;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 行内公式引擎：LaTeX 命令映射、占位块解析、节点树、测量和 Canvas 自绘。
 *
 * 从 MainActivity 抽出来的纯渲染子系统，行为与原实现保持一致。它仍然使用
 * Android Canvas/Paint 完成测量与绘制；MainActivity.InlineSpan 只负责把它
 * 接到 ReplacementSpan 上。参数读取由 LatexArgs 完成。
 */
final class FormulaEngine {
    private FormulaEngine() { }

    // ================= LaTeX 渲染引擎（子集） =================
    private static final HashMap<String, String> LX = new HashMap<String, String>();
    private static final HashMap<String, String> LX_ACC = new HashMap<String, String>();
    private static final HashMap<String, String> LX_WRAP = new HashMap<String, String>();
    static {
        // 符号 / 函数映射；LatexNorm.SYM 是搜索用的同一份（P2-C），加命令时两处一起补。
        String[] pairs = {
            "alpha","α","beta","β","gamma","γ","Gamma","Γ","delta","δ","Delta","Δ",
            "epsilon","ε","varepsilon","ε","zeta","ζ","eta","η","theta","θ","Theta","Θ",
            "iota","ι","kappa","κ","lambda","λ","Lambda","Λ","mu","μ","nu","ν","xi","ξ","Xi","Ξ",
            "pi","π","Pi","Π","rho","ρ","sigma","σ","Sigma","Σ","tau","τ","upsilon","υ","Upsilon","Υ",
            "phi","φ","varphi","φ","Phi","Φ","chi","χ","psi","ψ","Psi","Ψ",
            "omega","ω","Omega","Ω",
            "times","×","cdot","·","div","÷","pm","±","mp","∓","ast","*","star","⋆",
            "circ","∘","bullet","•","oplus","⊕","otimes","⊗","sum","∑","prod","∏",
            "int","∫","oint","∮","partial","∂","nabla","∇","hbar","ℏ","ell","ℓ","infty","∞",
            "le","≤","leq","≤","ge","≥","geq","≥","ne","≠","neq","≠","approx","≈",
            "equiv","≡","sim","∼","simeq","≃","propto","∝","ll","≪","gg","≫",
            "in","∈","notin","∉","ni","∋","subset","⊂","subseteq","⊆","subsetneqq","⫋",
            "supset","⊃","supseteq","⊇","cup","∪","cap","∩","emptyset","∅","varnothing","∅",
            "complement","∁","forall","∀","exists","∃","nexists","∄","neg","¬","land","∧","lor","∨",
            "to","→","rightarrow","→","leftarrow","←","leftrightarrow","↔",
            // 化学平衡用得多：可逆箭头 ⇌ 这类字体经常缺字，先映射成符号，后面再按字形兜底
            "rightleftharpoons","⇌","leftrightharpoons","⇌","rightleftarrows","⇄",
            "leftrightarrows","⇄","rightleftharpoonup","↼","updownarrow","↕",
            "longlongrightarrow","⟶","longrightarrow","⟶","longleftarrow","⟵","Longrightarrow","⟹","Longleftarrow","⟸",
            "Rightarrow","⇒","Leftarrow","⇐","Leftrightarrow","⇔","implies","⇒","iff","⇔",
            "longrightarrow","⟶","longrightarrow","⟶","uparrow","↑","downarrow","↓",
            "nearrow","↗","searrow","↘","mapsto","↦",
            "angle","∠","perp","⊥","parallel","∥","therefore","∴","because","∵",
            "triangle","△","odot","⊙","square","□","bigcirc","○","arc","⌒",
            "leqslant","≤","geqslant","≥","backslash","＼","mid","|","nmid","∤",
            "degree","°","prime","′","ldots","…","dots","…","cdots","⋯","vdots","⋮","ddots","⋱",
            "sin","sin","cos","cos","tan","tan","cot","cot","sec","sec","csc","csc",
            "arcsin","arcsin","arccos","arccos","arctan","arctan",
            "log","log","ln","ln","lg","lg","lim","lim","exp","exp",
            "max","max","min","min","sup","sup","inf","inf","det","det","gcd","gcd",
            "quad"," ","qquad","\u3000","%","%"
        };
        for (int i = 0; i + 1 < pairs.length; i += 2) LX.put(pairs[i], pairs[i + 1]);
        String[] accs = {
            "overline","\u0305","bar","\u0304",
            "hat","\u0302","widehat","\u0302","tilde","\u0303","widetilde","\u0303",
            "dot","\u0307","ddot","\u0308","underline","\u0332"
        };
        for (int i = 0; i + 1 < accs.length; i += 2) LX_ACC.put(accs[i], accs[i + 1]);
        LX_WRAP.put("text", "");
        LX_WRAP.put("textrm", "");
        LX_WRAP.put("mathrm", "");
        LX_WRAP.put("mathbf", "");
        LX_WRAP.put("mathit", "");
        LX_WRAP.put("operatorname", "");
        LX_WRAP.put("mbox", "");
        // 化学式：\ce{H2O} 之类直接输出内部文本，别把 \ce 露在正文里
        LX_WRAP.put("mathbb", "");
        LX_WRAP.put("mathcal", "");
        LX_WRAP.put("mathfrak", "");
        LX_WRAP.put("mathsf", "");
        LX_WRAP.put("mathtt", "");
        LX_WRAP.put("ce", "");
        LX_WRAP.put("chem", "");
    }

    private static String readArg(String s, int pos, int[] used) {
        // 统一交给可单测的 LatexArgs：除了 ASCII 空白，还要跳过 FormulaWrap
        // 插入的 WORD JOINER，否则嵌套分数会把它当分母、真正的 {R} 漏到外面。
        return LatexArgs.read(s, pos, used);
    }

    static String latexToText(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder();
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '$') { i++; continue; }
            if (c == '&') { out.append(' '); i++; continue; }   // cases/矩阵里的列分隔
            if (c != '\\') { out.append(c); i++; continue; }
            int j = i + 1;
            if (j >= n) { out.append(c); i++; continue; }
            char c1 = s.charAt(j);
            if (!Character.isLetter(c1)) {
                if (c1 == ',' || c1 == ';' || c1 == ':' || c1 == ' ' || c1 == '!') { out.append(' '); }
                else if (c1 == '\\') { out.append('\n'); }
                // 反斜杠加括号/中括号只是公式定界符（模型常用 \( \) 这种写法），丢掉，
                // 别把括号画到正文里
                else if (c1 == '(' || c1 == ')' || c1 == '[' || c1 == ']') { }
                else { out.append(c1); }
                i = j + 1;
                continue;
            }
            int k = j;
            while (k < n && Character.isLetter(s.charAt(k))) k++;
            String cmd = s.substring(j, k);
            int[] used = new int[1];

            if ("vec".equals(cmd) || "overrightarrow".equals(cmd)) {
                String a = latexToText(readArg(s, k, used));
                out.append(MK_V_BEG).append(a).append(MK_V_END);
                i = used[0];
                continue;
            }

            String acc = LX_ACC.get(cmd);
            if (acc != null) {
                String inner = latexToText(readArg(s, k, used));
                if (inner.length() > 0) out.append(inner).append(acc);
                i = used[0];
                continue;
            }
            if ("frac".equals(cmd) || "dfrac".equals(cmd) || "tfrac".equals(cmd)) {
                String a = latexToText(readArg(s, k, used));
                String b = latexToText(readArg(s, used[0], used));
                // 用占位符保留上下结构，交给 applyMarkup 渲染成真分数
                out.append('\uE000').append(a).append('\uE001').append(b).append('\uE002');
                i = used[0];
                continue;
            }
            if ("binom".equals(cmd) || "dbinom".equals(cmd) || "tbinom".equals(cmd)) {
                String a = latexToText(readArg(s, k, used));
                String b = latexToText(readArg(s, used[0], used));
                out.append("C(").append(a).append(",").append(b).append(")");
                i = used[0];
                continue;
            }
            if ("sqrt".equals(cmd)) {
                int p = k;
                String idx = "";
                if (p < n && s.charAt(p) == '[') {
                    int e = s.indexOf(']', p);
                    if (e > 0) { idx = latexToText(s.substring(p + 1, e)); p = e + 1; }
                }
                String a = latexToText(readArg(s, p, used));
                // 根号用占位符保留结构，由 UI 画成带顶部横线的根式
                // n 次根（立方根等）：把次数写成上标，否则只是一个普通数字贴在根号前
                if (idx.length() > 0) out.append("^{").append(idx).append('}');
                out.append('\uE003').append(a).append('\uE004');
                i = used[0];
                continue;
            }
            // 带条件等号：\xequal{点燃} → 等号，条件小字画在等号上方。
            // 也支持 \xequal{}（无条件，就是普通等号）。
            if ("xequal".equals(cmd) || "xlongequal".equals(cmd)) {
                String cond = "";
                if (k < n && s.charAt(k) == '{') {
                    cond = latexToText(readArg(s, k, used));
                    i = used[0];
                } else {
                    i = k;
                }
                out.append('\uE007').append(cond).append('\uE008');
                continue;
            }
            // 关系箭头：统一画成固定宽度的自绘块（2em + 两侧留白），与带条件等号同一套规则。
            // 状态符号（↑↓）不走这里，保持普通字形。
            if ("to".equals(cmd) || "rightarrow".equals(cmd)) {
                out.append(MK_A_BEG).append('1').append(MK_A_END);
                i = k;
                continue;
            }
            if ("longto".equals(cmd) || "longrightarrow".equals(cmd)
                    || "longlongrightarrow".equals(cmd)) {
                out.append(MK_A_BEG).append('1').append(MK_A_END);
                i = k;
                continue;
            }
            if ("rightleftharpoons".equals(cmd) || "leftrightharpoons".equals(cmd)
                    || "leftrightarrow".equals(cmd) || "Leftrightarrow".equals(cmd)) {
                out.append(MK_A_BEG).append('2').append(MK_A_END);
                i = k;
                continue;
            }
            // ⇄ 与 ⇌ 不同：⇄ 上下都是完整箭头，用样式码 '3'
            if ("rightleftarrows".equals(cmd) || "leftrightarrows".equals(cmd)) {
                out.append(MK_A_BEG).append('3').append(MK_A_END);
                i = k;
                continue;
            }
            String wrap = LX_WRAP.get(cmd);
            if (wrap != null) {
                out.append(latexToText(readArg(s, k, used)));
                i = used[0];
                continue;
            }
            if ("left".equals(cmd) || "right".equals(cmd) || "displaystyle".equals(cmd)
                    || "textstyle".equals(cmd) || "limits".equals(cmd) || "nolimits".equals(cmd)
                    || "big".equals(cmd) || "Big".equals(cmd) || "bigl".equals(cmd)
                    || "bigr".equals(cmd) || "Bigl".equals(cmd) || "Bigr".equals(cmd)) {
                i = k;
                if (i < n && (s.charAt(i) == '.' || s.charAt(i) == '{' || s.charAt(i) == '}')) {
                    if (s.charAt(i) == '.') i++;
                }
                continue;
            }
            if ("begin".equals(cmd) || "end".equals(cmd)) {
                readArg(s, k, used);
                i = used[0];
                continue;
            }
            String sym = LX.get(cmd);
            if (sym != null) {
                out.append(sym);
                i = k;
                // 数据里的空组 {} 只当命令分隔符用（\Delta{}x），不显示花括号
                if (i + 1 < n && s.charAt(i) == '{' && s.charAt(i + 1) == '}') i += 2;
                continue;
            }
            // 不认识的命令：把参数内容留下、命令名丢掉（\textbf{x} → x）。
            // 这样最多丢样式，不会把 LaTeX 源码当正文显示出来。
            if (k < n && s.charAt(k) == '{') {
                out.append(latexToText(readArg(s, k, used)));
                i = used[0];
                continue;
            }
            i = k;
        }
        return out.toString();
    }

    private static String wrapNum(String a) {
        if (a.length() <= 1) return a;
        return "(" + a + ")";
    }

    // ================= 行内数学排版 =================
    // 结构：文本 / 上标 / 下标 / 分数 / 根号，可任意嵌套（根号里有分数、分数里有根号都能画）
    private static final char MK_F_BEG = '\uE000';
    private static final char MK_F_MID = '\uE001';
    private static final char MK_F_END = '\uE002';
    private static final char MK_R_BEG = '\uE003';
    private static final char MK_R_END = '\uE004';
    private static final char MK_V_BEG = '\uE005';
    private static final char MK_V_END = '\uE006';
    /** 带条件等号：\xequal{条件} → MK_X_BEG 条件 MK_X_MID。等号本体由绘制端补，条件画在等号上方。 */
    private static final char MK_X_BEG = '\uE007';
    private static final char MK_X_END = '\uE008';
    /**
     * 关系箭头（\to / \rightarrow / \rightleftharpoons 等）→ 自绘块。
     * 用固定的 2em 宽度 + 两侧各 0.18em 留白，与带条件等号同一套规则，
     * 避免不同设备字体把 ⇌ 画得过窄、或缺字时被替换成 <-> 导致宽度乱跳。
     * 内容格式：MK_A_BEG 样式码 箭头字符 MK_A_END（样式码 '1' 单线、'2' 可逆双线）。
     */
    private static final char MK_A_BEG = '\uE00B';
    private static final char MK_A_END = '\uE00C';
    /** 关系箭头的本体宽度、两侧留白：与 \xequal 保持一致。 */
    private static final float ARROW_W = 2.0f;
    private static final float ARROW_PAD = 0.18f;
    private static final float SUB_SCALE = 0.62f;    // 上下标相对字号
    private static final float FRAC_SCALE = 0.74f;   // 分子分母相对字号
    /** 等号上方反应条件的字号比例：比正文小，但手表上要看得清。 */
    private static final float XEQ_COND_SCALE = 0.58f;

    static class Inl {
        int type;                 // 0 文本 1 上标 2 下标 3 分数 4 根号 5 组
        String s;
        List<Inl> kids = new ArrayList<Inl>();

        Inl(int t) { type = t; }

        static Inl txt(String v) {
            Inl x = new Inl(0);
            x.s = v;
            return x;
        }

        static Inl script(int t, String v) {
            Inl x = new Inl(t);
            x.s = v;
            return x;
        }

        static Inl frac(Inl a, Inl b) {
            Inl x = new Inl(3);
            x.kids.add(a);
            x.kids.add(b);
            return x;
        }

        static Inl sqrt(Inl a) {
            Inl x = new Inl(4);
            x.kids.add(a);
            return x;
        }

        static Inl vec(Inl a) {
            Inl x = new Inl(6);
            x.kids.add(a);
            return x;
        }

        /** type 7：等号 + 上方条件（条件在 kids.get(0)，可为空）。 */
        static Inl xequal(Inl cond) {
            Inl x = new Inl(7);
            x.kids.add(cond);
            return x;
        }

        /** type 8：关系箭头（s = "1" 单线，"2" 可逆双线）。宽度固定 2em + 两侧留白。 */
        static Inl arrow(String style) {
            Inl x = new Inl(8);
            x.s = style == null ? "1" : style;
            return x;
        }

        /** type 10：上下标对（同一基底的 ^ 和 _ 紧挨着，如 C_6^2、_{Z}^{A}X）：
         *  两个脚本水平居中到同一个中心（用户 2026-12-22 选了「全对齐」）。kids: [上标, 下标]。 */
        static Inl supSub(String sup, String sub) {
            Inl x = new Inl(10);
            x.kids.add(Inl.script(1, sup));
            x.kids.add(Inl.script(2, sub));
            return x;
        }

        /** 把列表包成一个组；空列表给空文本，单元素直接返回。 */
        static Inl group(List<Inl> list) {
            if (list.isEmpty()) return Inl.txt("");
            if (list.size() == 1) return list.get(0);
            Inl x = new Inl(5);
            x.kids.addAll(list);
            return x;
        }
    }

    /** 找到分数/根号占位块的结束位置（支持嵌套），返回 {分子分母分隔位, 结束位}。 */
    private static int[] findBlock(String s, int from) {
        int depth = 1, mid = -1, i = from;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == MK_F_BEG || c == MK_R_BEG) depth++;
            else if (c == MK_F_END || c == MK_R_END) {
                depth--;
                if (depth == 0) return new int[]{mid, i};
            } else if (c == MK_F_MID && depth == 1) mid = i;
            i++;
        }
        return new int[]{mid, -1};
    }

    static List<Inl> parseInl(String s) {
        List<Inl> out = new ArrayList<Inl>();
        StringBuilder buf = new StringBuilder();
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == MK_F_BEG) {
                int[] b = findBlock(s, i + 1);
                if (b[1] < 0 || b[0] < 0) { buf.append(c); i++; continue; }
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.frac(Inl.group(parseInl(s.substring(i + 1, b[0]))),
                        Inl.group(parseInl(s.substring(b[0] + 1, b[1])))));
                i = b[1] + 1;
            } else if (c == MK_R_BEG) {
                int[] b = findBlock(s, i + 1);
                if (b[1] < 0) { buf.append(c); i++; continue; }
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.sqrt(Inl.group(parseInl(s.substring(i + 1, b[1])))));
                i = b[1] + 1;
            } else if (c == MK_V_BEG) {
                int e = s.indexOf(MK_V_END, i + 1);
                if (e < 0) { buf.append(c); i++; continue; }
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.vec(Inl.group(parseInl(s.substring(i + 1, e)))));
                i = e + 1;
            } else if (c == MK_X_BEG) {
                int e = s.indexOf(MK_X_END, i + 1);
                if (e < 0) { buf.append(c); i++; continue; }
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.xequal(Inl.group(parseInl(s.substring(i + 1, e)))));
                i = e + 1;
            } else if (c == MK_A_BEG) {
                int e = s.indexOf(MK_A_END, i + 1);
                if (e < 0) { buf.append(c); i++; continue; }
                String style = s.substring(i + 1, e);   // '1' 单线箭头，'2' 可逆双线
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.arrow(style));
                i = e + 1;
            } else if (c == '^' || c == '_') {
                int j = i + 1;
                while (j < n) {
                    char ws = s.charAt(j);
                    if (ws == ' ' || ws == '\n' || ws == '\t' || ws == '\r') j++;
                    else break;
                }
                if (j >= n) { buf.append(c); i++; continue; }
                String arg;
                int next;
                if (s.charAt(j) == '{') {
                    int depth = 0, e = j;
                    StringBuilder sb = new StringBuilder();
                    while (e < n) {
                        char cc = s.charAt(e);
                        if (cc == '{') { depth++; if (depth > 1) sb.append(cc); }
                        else if (cc == '}') {
                            depth--;
                            if (depth == 0) { e++; break; }
                            sb.append(cc);
                        } else sb.append(cc);
                        e++;
                    }
                    arg = sb.toString();
                    next = e;
                } else {
                    arg = String.valueOf(s.charAt(j));
                    next = j + 1;
                }
                if (buf.length() > 0) { out.add(Inl.txt(buf.toString())); buf.setLength(0); }
                out.add(Inl.script(c == '^' ? 1 : 2, arg));
                i = next;
            } else {
                buf.append(c);
                i++;
            }
        }
        if (buf.length() > 0) out.add(Inl.txt(buf.toString()));
        return out;
    }

    /** 测量一组元素，返回 {宽, 基线上高度, 基线下高度}。 */
    /** 墨迹上沿：基线以上多少像素。
     *  文本节点必须用 getTextBounds 量真实字高，不能用 FontMetrics.ascent——后者是整行字体的
     *  上沿（西文约 0.9em），而 x、a 这类字母只有 0.5em 高，用字体上沿画根号横线，
     *  横线就会飘在字母上方老远，看着跟字母没关系（v3.2.0 真机反馈就是这个）。 */
    private static float inkTop(Inl t, Paint p, float size) {
        if (t == null) return size * 0.5f;
        if (t.type == 0) return inkTopText(t.s, p, size);
        if (t.type == 1 || t.type == 2) {
            // 上下标节点的文字存在 s 里，kids 是空的：不能递归 kids，否则直接越界崩掉
            float inner = inkTopText(t.s, p, size * SUB_SCALE);
            if (t.type == 1) return inner + size * 0.34f;
            return Math.max(size * 0.34f, inner - size * 0.20f);
        }
        if (t.type == 3) {
            float s2 = size * FRAC_SCALE;
            return s2 * 0.30f + s2 * 0.14f + inkTop(t.kids.get(0), p, s2);
        }
        if (t.type == 4) return inkTop(t.kids.get(0), p, size) + size * 0.14f;
        if (t.type == 6) return inkTop(t.kids.get(0), p, size) + size * 0.30f;
        if (t.type == 8) return size * 0.42f;
        if (t.type == 7) {
            float[] cm = measList(t.kids.get(0), p, size * XEQ_COND_SCALE);
            float condH = cm[0] == 0f ? 0f : (cm[1] + cm[2] + size * 0.10f);
            return size * 0.40f + condH;
        }
        float m = size * 0.5f;
        for (Inl k : t.kids) m = Math.max(m, inkTop(k, p, size));
        return m;
    }

    /** 字体自带的根号字形：返回 {宽度, 基线以上高度, 基线以下高度}。 */
    private static float[] sqrtGlyph(Paint p, float size) {
        p.setTextSize(size);
        Rect r = new Rect();
        p.getTextBounds("\u221A", 0, 1, r);
        float top = Math.max(1f, -r.top);
        float bot = Math.max(1f, r.bottom);
        float w = p.measureText("\u221A");
        if (w < 1f) w = size * 0.5f;
        return new float[]{w, top, bot};
    }

    /** 一段文字的墨迹上沿（基线以上）；空白或量不到时给 0.5em 的常规高度。 */
    private static float inkTopText(String str, Paint p, float size) {
        p.setTextSize(size);
        String s = str == null ? "" : str;
        if (s.trim().length() == 0) return size * 0.5f;
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        float h = -r.top;
        return h <= 1f ? size * 0.5f : h;
    }

    /** 一段文字的墨迹下沿（基线以下）；量不到就是 0。 */
    private static float inkBottomText(String str, Paint p, float size) {
        p.setTextSize(size);
        String s = str == null ? "" : str;
        if (s.trim().length() == 0) return 0f;
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        return Math.max(0f, r.bottom);
    }

    /** 墨迹下沿：基线以下多少像素。分式的分子要按这个贴到横线上方，
     *  用字体 descent 会把分子顶得太高、分母又被推得太低，中间空一大截。 */
    private static float inkBottom(Inl t, Paint p, float size) {
        if (t == null) return 0f;
        if (t.type == 0) {
            p.setTextSize(size);
            String str = t.s == null ? "" : t.s;
            if (str.trim().length() == 0) return 0f;
            Rect r = new Rect();
            p.getTextBounds(str, 0, str.length(), r);
            return Math.max(0f, r.bottom);
        }
        if (t.type == 1 || t.type == 2) {
            float inner = inkBottomText(t.s, p, size * SUB_SCALE);
            if (t.type == 1) return Math.max(0f, inner - size * 0.34f);
            return inner + size * 0.20f;
        }
        if (t.type == 3) {
            float s2 = size * FRAC_SCALE;
            float gap = s2 * 0.14f, barUp = s2 * 0.30f;
            float d = inkTop(t.kids.get(1), p, s2) + inkBottom(t.kids.get(1), p, s2) + gap - barUp;
            return Math.max(d, s2 * 0.18f);
        }
        if (t.type == 4) {
            return Math.max(inkBottom(t.kids.get(0), p, size), size * 0.06f) + size * 0.08f;
        }
        if (t.type == 6) return inkBottom(t.kids.get(0), p, size);
        if (t.type == 8) return size * 0.16f;
        if (t.type == 7) return size * 0.20f;
        float m = 0f;
        for (Inl k : t.kids) m = Math.max(m, inkBottom(k, p, size));
        return m;
    }

    static float[] measList(Inl grp, Paint p, float size) {
        if (grp.type == 0) {
            p.setTextSize(size);
            float tw = p.measureText(grp.s);
            Paint.FontMetrics fm = p.getFontMetrics();
            return new float[]{tw, Math.max(1f, -fm.ascent), Math.max(1f, fm.descent)};
        }
        if (grp.type == 1 || grp.type == 2) {
            float s2 = size * SUB_SCALE;
            p.setTextSize(s2);
            float tw = p.measureText(grp.s);
            Paint.FontMetrics fm = p.getFontMetrics();
            float up = Math.max(1f, -fm.ascent), dn = Math.max(1f, fm.descent);
            if (grp.type == 1) {
                float shift = size * 0.34f;
                return new float[]{tw, up + shift, Math.max(1f, dn - shift)};
            }
            float shift = size * 0.20f;
            return new float[]{tw, Math.max(1f, up - shift), dn + shift};
        }
        if (grp.type == 3) {
            float s2 = size * FRAC_SCALE;
            float[] a = measList(grp.kids.get(0), p, s2);
            float[] b = measList(grp.kids.get(1), p, s2);
            float gap = s2 * 0.14f, barUp = s2 * 0.30f;
            float w = Math.max(a[0], b[0]) + s2 * 0.26f;
            float asc = barUp + gap + inkBottom(grp.kids.get(0), p, s2)
                    + inkTop(grp.kids.get(0), p, s2);
            float desc = Math.max(inkTop(grp.kids.get(1), p, s2)
                    + inkBottom(grp.kids.get(1), p, s2) + gap - barUp, s2 * 0.18f);
            return new float[]{w, asc, desc};
        }
        if (grp.type == 4) {
            float[] in = measList(grp.kids.get(0), p, size);
            float barH = Math.max(inkTop(grp.kids.get(0), p, size) + size * 0.10f, size * 0.62f);
            float w = size * 0.52f + in[0] + size * 0.03f;
            // 根号里是分式时，分母会探到基线以下远超根号本身的 0.10×字号；旧值把行高锁成
            // 0.10×字号，分母就被裁掉（\sqrt{\frac{GM}{R}} 的 R 不见了）。下伸要取内部实际高度。
            float desc = Math.max(size * 0.10f, in[2] + size * 0.02f);
            return new float[]{w, barH, desc};
        }
        if (grp.type == 6) {
            float[] in = measList(grp.kids.get(0), p, size);
            return new float[]{in[0], in[1] + size * 0.30f, in[2]};
        }
        if (grp.type == 7) {
            // 等号本体宽度：两个汉字宽；两侧对称留白由 barPad 提供（不靠文本里的 NBSP）
            p.setTextSize(size);
            float eqW = size * 2.0f;
            Inl cond = grp.kids.get(0);
            float[] cm = measList(cond, p, size * XEQ_COND_SCALE);
            float barPad = size * 0.18f;
            float w = Math.max(eqW + barPad * 2f, cm[0] + size * 0.36f);
            // 上方要装下条件的高度，下方按等号本身的 descent
            float condH = cm[0] == 0f ? 0f : (cm[1] + cm[2] + size * 0.10f);
            Paint.FontMetrics fm = p.getFontMetrics();
            return new float[]{w, Math.max(1f, -fm.ascent) + condH, Math.max(1f, fm.descent)};
        }
        if (grp.type == 8) {
            // 关系箭头：本体 2em + 两侧各 0.18em 留白，与带条件等号同一套规则
            float w = size * (ARROW_W + ARROW_PAD * 2f);
            return new float[]{w, size * 0.42f, size * 0.16f};
        }
        if (grp.type == 10) {
            // 上下标对：宽度取两者最大，高取上标的上扩 + 下标的下扩（各自只扩一次）
            float s2 = size * SUB_SCALE;
            p.setTextSize(s2);
            Paint.FontMetrics fm = p.getFontMetrics();
            float up = Math.max(1f, -fm.ascent), dn = Math.max(1f, fm.descent);
            Inl sup = grp.kids.get(0), sub = grp.kids.get(1);
            float sw = p.measureText(sup.s), bw = p.measureText(sub.s);
            float shiftUp = size * 0.34f, shiftDn = size * 0.20f;
            return new float[]{Math.max(sw, bw), up + shiftUp, dn + shiftDn};
        }
        float w = 0f, asc = 1f, desc = 1f;
        for (Inl k : grp.kids) {
            float[] m = measList(k, p, size);
            w += m[0];
            asc = Math.max(asc, m[1]);
            desc = Math.max(desc, m[2]);
        }
        return new float[]{w, asc, desc};
    }

    private static void drawList(Canvas c, Paint p, Inl grp, float x, float base,
                                 float size, int color) {
        if (grp.type != 5) {
            drawInl(c, p, grp, x, base, size, color);
            return;
        }
        float cur = x;
        for (Inl k : grp.kids) {
            float[] m = measList(k, p, size);
            drawInl(c, p, k, cur, base, size, color);
            cur += m[0];
        }
    }

    private static void drawCentered(Canvas c, Paint p, Inl grp, float cx, float base,
                                     float size, int color) {
        float[] m = measList(grp, p, size);
        drawList(c, p, grp, cx - m[0] / 2f, base, size, color);
    }

    static void drawInl(Canvas c, Paint p, Inl t, float x, float base,
                                float size, int color) {
        if (t.type == 0) {
            p.setTextSize(size);
            p.setColor(color);
            p.setTextAlign(Paint.Align.LEFT);
            p.setStyle(Paint.Style.FILL);
            c.drawText(t.s, x, base, p);
        } else if (t.type == 1) {
            p.setTextSize(size * SUB_SCALE);
            p.setColor(color);
            p.setTextAlign(Paint.Align.LEFT);
            p.setStyle(Paint.Style.FILL);
            c.drawText(t.s, x, base - size * 0.34f, p);
        } else if (t.type == 2) {
            p.setTextSize(size * SUB_SCALE);
            p.setColor(color);
            p.setTextAlign(Paint.Align.LEFT);
            p.setStyle(Paint.Style.FILL);
            c.drawText(t.s, x, base + size * 0.20f, p);
        } else if (t.type == 3) {
            float s2 = size * FRAC_SCALE;
            float[] a = measList(t.kids.get(0), p, s2);
            float[] b = measList(t.kids.get(1), p, s2);
            float w = Math.max(a[0], b[0]) + s2 * 0.26f;
            float cx = x + w / 2f;
            float gap = s2 * 0.14f, barUp = s2 * 0.30f;
            float barY = base - barUp;
            // 分子贴横线上方、分母贴下方，用墨迹下沿/上沿定位；用字体 descent 会留出很大一段空白
            drawCentered(c, p, t.kids.get(0), cx,
                    barY - gap - inkBottom(t.kids.get(0), p, s2), s2, color);
            Paint.Style oldStyle = p.getStyle();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f, s2 * 0.07f));
            p.setColor(color);
            float half = Math.max(a[0], b[0]) / 2f + s2 * 0.10f;
            c.drawLine(cx - half, barY, cx + half, barY, p);
            p.setStyle(oldStyle);
            drawCentered(c, p, t.kids.get(1), cx,
                    barY + gap + inkTop(t.kids.get(1), p, s2), s2, color);
        } else if (t.type == 4) {
            Inl kid = t.kids.get(0);
            float[] in = measList(kid, p, size);
            float ink = inkTop(kid, p, size);
            // 模仿字体里的 √：左上短横 → 斜向右下到最低点 → 斜向右上到横线高度 → 横线盖住被开方数。
            // 整条是一条 Path 一笔画完，笔宽统一、拐角圆接，勾和横线自然连在一起。
            float barH = Math.max(ink + size * 0.10f, size * 0.62f);
            float barY = base - barH;
            float tickY = Math.min(base - size * 0.10f, barY + size * 0.16f);
            float botY = base + size * 0.10f;
            float x0 = x + size * 0.02f;      // 短横左端
            float x1 = x + size * 0.20f;      // 短横右端
            float x2 = x + size * 0.32f;      // 最低点
            float x3 = x + size * 0.50f;      // 斜升到横线的位置
            float innerX = x + size * 0.52f;  // 被开方数起点
            float right = innerX + in[0] + size * 0.03f;
            Path rad = new Path();
            rad.moveTo(x0, tickY);
            rad.lineTo(x1, tickY);
            rad.lineTo(x2, botY);
            rad.lineTo(x3, barY);
            rad.lineTo(right, barY);
            Paint.Style oldStyle = p.getStyle();
            Paint.Cap oldCap = p.getStrokeCap();
            Paint.Join oldJoin = p.getStrokeJoin();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(Math.max(1.3f, size * 0.055f));
            p.setColor(color);
            c.drawPath(rad, p);
            p.setStyle(oldStyle);
            p.setStrokeCap(oldCap);
            p.setStrokeJoin(oldJoin);
            drawList(c, p, kid, innerX, base, size, color);
        } else if (t.type == 6) {
            drawList(c, p, t.kids.get(0), x, base, size, color);
            float[] in = measList(t.kids.get(0), p, size);
            float ay = base - in[1] - size * 0.10f;
            float x1 = x + in[0] * 0.08f, x2 = x + in[0] * 0.88f;
            Paint.Style oldStyle = p.getStyle();
            Paint.Cap oldCap = p.getStrokeCap();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f, size * 0.055f));
            p.setColor(color);
            c.drawLine(x1, ay, x2, ay, p);
            float h = size * 0.13f;
            c.drawLine(x2, ay, x2 - h, ay - h * 0.75f, p);
            c.drawLine(x2, ay, x2 - h, ay + h * 0.75f, p);
            p.setStyle(oldStyle);
            p.setStrokeCap(oldCap);
        } else if (t.type == 7) {
            // 带条件等号：画两横「=」，条件小字居中压在它上方
            Inl cond = t.kids.get(0);
            float[] cm = measList(cond, p, size * XEQ_COND_SCALE);
            p.setTextSize(size);
            float eqW = size * 2.0f;
            float barPad = size * 0.18f;
            float w = Math.max(eqW + barPad * 2f, cm[0] + size * 0.36f);
            float cx = x + w / 2f;
            // 等号两横，位置按正文字号的常规高度取
            // 等号长度与测量保持一致：条件比 2em 长时，两横跟着延伸到条件宽度
            float barW = Math.max(eqW, cm[0]);
            float y1 = base - size * 0.34f;
            float y2 = base - size * 0.14f;
            Paint.Style oldStyle = p.getStyle();
            Paint.Cap oldCap = p.getStrokeCap();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f, size * 0.062f));
            p.setColor(color);
            c.drawLine(cx - barW / 2f, y1, cx + barW / 2f, y1, p);
            c.drawLine(cx - barW / 2f, y2, cx + barW / 2f, y2, p);
            // 条件文字：画在等号上方，水平居中
            if (cm[0] > 0f) {
                float condBase = y1 - size * 0.10f;
                drawCentered(c, p, cond, cx, condBase, size * XEQ_COND_SCALE, color);
            }
            p.setStyle(oldStyle);
            p.setStrokeCap(oldCap);
        } else if (t.type == 8) {
            // 关系箭头：固定 2em 宽、居中画；'2' 是两线的可逆符号（⇌），'1' 是单线（→）
            float w = size * (ARROW_W + ARROW_PAD * 2f);
            float inner = size * ARROW_W;
            float cx = x + w / 2f;
            float y = base - size * 0.26f;
            Paint.Style oldStyle = p.getStyle();
            Paint.Cap oldCap = p.getStrokeCap();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f, size * 0.058f));
            p.setColor(color);
            // 单线：中间一条 + 右端箭头
            c.drawLine(cx - inner / 2f, y, cx + inner / 2f - size * 0.02f, y, p);
            float h = size * 0.15f;
            c.drawLine(cx + inner / 2f - size * 0.02f, y, cx + inner / 2f - size * 0.22f, y - h, p);
            c.drawLine(cx + inner / 2f - size * 0.02f, y, cx + inner / 2f - size * 0.22f, y + h, p);
            if ("2".equals(t.s)) {
                // 可逆：上面那条向右、下面那条向左（harpoons 的经典画法）
                float y2 = y + size * 0.22f;
                float xl = cx - inner / 2f;                     // 下横线左端（箭头尖所在）
                float xr = cx + inner / 2f;                     // 下横线右端，与上横线对齐
                c.drawLine(xl, y2, xr, y2, p);                   // 下横线画满整段
                c.drawLine(xl, y2, xl + size * 0.20f, y2 - h, p); // 左端箭头尖（向上）
                c.drawLine(xl, y2, xl + size * 0.20f, y2 + h, p); // 左端箭头尖（向下）
            } else if ("3".equals(t.s)) {
                // ⇄：上下两条都是完整箭头，上向右、下向左，两端各带箭头尖
                float y2 = y + size * 0.22f;
                float xl = cx - inner / 2f;
                float xr = cx + inner / 2f;
                c.drawLine(xl, y2, xr, y2, p);
                c.drawLine(xl, y2, xl + size * 0.20f, y2 - h, p);
                c.drawLine(xl, y2, xl + size * 0.20f, y2 + h, p);
                // 下横线右端也补箭头尖（指向左）——上面那条已经带了向右的尖
                c.drawLine(xr, y2, xr - size * 0.20f, y2 - h, p);
                c.drawLine(xr, y2, xr - size * 0.20f, y2 + h, p);
            }
            p.setStyle(oldStyle);
            p.setStrokeCap(oldCap);
        } else if (t.type == 10) {
            // 上下标对：两者水平居中到同一中心（同一基底的 ^ 和 _ 紧挨着）
            float s2 = size * SUB_SCALE;
            Inl sup = t.kids.get(0), sub = t.kids.get(1);
            p.setTextSize(s2);
            float sw = p.measureText(sup.s), bw = p.measureText(sub.s);
            float w = Math.max(sw, bw);
            float cx = x + w / 2f;
            p.setColor(color);
            p.setTextAlign(Paint.Align.CENTER);
            p.setStyle(Paint.Style.FILL);
            c.drawText(sup.s, cx, base - size * 0.34f, p);
            c.drawText(sub.s, cx, base + size * 0.20f, p);
            p.setTextAlign(Paint.Align.LEFT);
        } else {
            drawList(c, p, t, x, base, size, color);
        }
    }

}
