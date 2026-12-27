package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/** 公式引擎结构回归：FormulaWrap → latexToText → parseInl 的嵌套结构。 */
public final class FormulaEngineTest {

    private static void collect(FormulaEngine.Inl n, int type, List<FormulaEngine.Inl> out) {
        if (n == null) return;
        if (n.type == type) out.add(n);
        for (FormulaEngine.Inl k : n.kids) collect(k, type, out);
    }

    private static String textOf(FormulaEngine.Inl n) {
        StringBuilder sb = new StringBuilder();
        collectText(n, sb);
        return sb.toString().replace("\u2060", "").replace("\u00A0", "").trim();
    }

    private static void collectText(FormulaEngine.Inl n, StringBuilder sb) {
        if (n == null) return;
        if (n.type == 0) sb.append(n.s == null ? "" : n.s);
        for (FormulaEngine.Inl k : n.kids) collectText(k, sb);
    }

    public static void main(String[] args) {
        String norm = FormulaWrap.normalize("v=\\sqrt{\\frac{GM}{R}}", FormulaWrap.MODE_INLINE);
        String out = FormulaEngine.latexToText(norm);
        T.eq(false, out.contains("{R}"), "WJ 不会把 R 漏到分式外");
        FormulaEngine.Inl root = FormulaEngine.Inl.group(FormulaEngine.parseInl(out));
        List<FormulaEngine.Inl> sqrts = new ArrayList<FormulaEngine.Inl>();
        collect(root, 4, sqrts);
        T.eq(1, sqrts.size(), "产生一个根号节点");
        List<FormulaEngine.Inl> fracs = new ArrayList<FormulaEngine.Inl>();
        collect(sqrts.get(0), 3, fracs);
        T.eq(1, fracs.size(), "根号里产生一个分数节点");
        FormulaEngine.Inl frac = fracs.get(0);
        T.eq("GM", textOf(frac.kids.get(0)), "分子 GM 在分数内");
        T.eq("R", textOf(frac.kids.get(1)), "分母 R 在分数内");

        String set = "\\left\\{ \\sin \\frac{7\\pi}{6},\\cos \\frac{5\\pi}{3},\\tan \\frac{5\\pi}{4} \\right\\}";
        String setOut = FormulaEngine.latexToText(FormulaWrap.normalize(set, FormulaWrap.MODE_INLINE));
        T.eq(false, setOut.contains("{6}") || setOut.contains("{3}") || setOut.contains("{4}"),
                "集合题分母不会漏到分数外");
        FormulaEngine.Inl setRoot = FormulaEngine.Inl.group(FormulaEngine.parseInl(setOut));
        List<FormulaEngine.Inl> fr = new ArrayList<FormulaEngine.Inl>();
        collect(setRoot, 3, fr);
        T.eq(3, fr.size(), "集合题产生三个分数节点");
        T.eq("6", textOf(fr.get(0).kids.get(1)), "第一个分母 6");
        T.eq("3", textOf(fr.get(1).kids.get(1)), "第二个分母 3");
        T.eq("4", textOf(fr.get(2).kids.get(1)), "第三个分母 4");
        System.exit(T.done("FormulaEngineTest"));
    }
}
