package com.lizard.hsknowledge;

import java.util.HashMap;
import java.util.Locale;

/**
 * 搜索用的 LaTeX 归一化（P2-C）。纯 Java，不依赖 Context / View / Android。
 *
 * 规则：
 * 1. 渲染器 LX 里的符号 / 函数命令 → 显示字符（\theta→θ、\times→×、\le→≤、\sin→sin）；
 * 2. 其它命令（\frac、\sqrt、\bar、\text、\left…）只丢掉命令名，参数内容保留；
 * 3. 去掉空白和格式符（**、{}、_、^、$、&、反斜杠定界命令），转小写后用于比较；
 * 4. 只用于匹配，不改显示文本。符号映射与 MainActivity 的 LX 保持一致，新增白名单时两边一起补。
 */
public final class LatexNorm {
    private LatexNorm() {}

    private static final HashMap<String, String> SYM = new HashMap<String, String>();
    static {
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
            "rightleftharpoons","⇌","leftrightharpoons","⇌","rightleftarrows","⇄",
            "leftrightarrows","⇄","rightleftharpoonup","↼","updownarrow","↕",
            "longlongrightarrow","⟶","longrightarrow","⟶","longleftarrow","⟵","Longrightarrow","⟹","Longleftarrow","⟸",
            "Rightarrow","⇒","Leftarrow","⇐","Leftrightarrow","⇔","implies","⇒","iff","⇔",
            "uparrow","↑","downarrow","↓",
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
        for (int i = 0; i + 1 < pairs.length; i += 2) SYM.put(pairs[i], pairs[i + 1]);
    }

    /** 归一化：命令 → 显示符号 / 裸函数名，去掉空白和格式符，转小写；null 当空串。 */
    public static String norm(String s) {
        if (s == null || s.length() == 0) return "";
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c != '\\') {
                sb.append(c);
                i++;
                continue;
            }
            int j = i + 1;
            if (j >= n) {
                i = n;
                break;
            }
            char c1 = s.charAt(j);
            if (!isAsciiLetter(c1)) {
                // 与渲染器一致：间距类命令丢空、括号定界符丢掉、\\ 当换行；其它保留字符本身
                if (c1 == '\\' || c1 == '(' || c1 == ')' || c1 == '[' || c1 == ']'
                        || c1 == ',' || c1 == ';' || c1 == ':' || c1 == ' ' || c1 == '!') {
                    i = j + 1;
                    continue;
                }
                sb.append(c1);          // \% → %，\{ → {（花括号下面统一去掉）
                i = j + 1;
                continue;
            }
            int k = j;
            while (k < n && isAsciiLetter(s.charAt(k))) k++;
            String sym = SYM.get(s.substring(j, k));
            if (sym != null) sb.append(sym);
            // 不认识的结构命令（frac/sqrt/text/left…）只丢掉命令名，参数内容还在
            i = k;
        }
        StringBuilder out = new StringBuilder(sb.length());
        for (int k = 0; k < sb.length(); k++) {
            char c = sb.charAt(k);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) continue;
            if (c == '{' || c == '}' || c == '_' || c == '^' || c == '$' || c == '*' || c == '&') continue;
            out.append(c);
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }
}
