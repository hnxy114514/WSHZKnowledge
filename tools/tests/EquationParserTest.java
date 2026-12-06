package com.lizard.hsknowledge;

import java.util.List;

/** EquationParser 的规则单测：与旧 applyMarkup 的扫描行为对齐。 */
public final class EquationParserTest {

    static boolean one(String s, int kind, String text) {
        List<EquationParser.Tok> ts = EquationParser.parse(s);
        if (ts.size() != 1) return false;
        EquationParser.Tok t = ts.get(0);
        return t.kind == kind && (text == null ? t.text == null : text.equals(t.text));
    }

    public static void main(String[] a) {
        T.ok(one("abc", EquationParser.TEXT, "abc"), "plain text");

        List<EquationParser.Tok> ts = EquationParser.parse("x^2");
        T.eq(ts.size(), 2, "x^2 -> 2 toks");
        T.eq(ts.get(0).kind, EquationParser.TEXT, "x^2[0] TEXT");
        T.eq(ts.get(1).kind, EquationParser.SUP, "x^2[1] SUP");
        T.eq(ts.get(1).text, "2", "x^2[1] text");

        ts = EquationParser.parse("H_2O");
        T.eq(ts.size(), 3, "H_2O -> 3 toks");
        T.eq(ts.get(1).kind, EquationParser.SUB, "H_2O[1] SUB");
        T.eq(ts.get(1).text, "2", "H_2O[1] text");

        ts = EquationParser.parse("a^{2}");
        T.eq(ts.size(), 2, "a^{2} -> 2 toks");
        T.eq(ts.get(1).text, "2", "a^{2} content");

        ts = EquationParser.parse("x^{a^{b}}");
        T.eq(ts.size(), 2, "nested sup -> 2 toks");
        T.eq(ts.get(1).text, "a^{b}", "nested sup content");

        T.ok(one("a^", EquationParser.TEXT, "a^"), "unclosed ^ stays text");

        ts = EquationParser.parse("**abc**");
        T.eq(ts.size(), 1, "bold -> 1 tok");
        T.eq(ts.get(0).kind, EquationParser.BOLD, "bold kind");
        T.eq(ts.get(0).inner.size(), 1, "bold inner 1");
        T.eq(ts.get(0).inner.get(0).text, "abc", "bold inner text");

        ts = EquationParser.parse("**A^{2}**");
        T.eq(ts.get(0).kind, EquationParser.BOLD, "bold+sup kind");
        T.eq(ts.get(0).inner.size(), 2, "bold+sup inner 2");
        T.eq(ts.get(0).inner.get(1).kind, EquationParser.SUP, "bold+sup inner[1] SUP");

        ts = EquationParser.parse("" + EquationParser.C_BEG + "c" + EquationParser.C_END);
        T.eq(ts.size(), 1, "code -> 1 tok");
        T.eq(ts.get(0).kind, EquationParser.CODE, "code kind");
        T.eq(ts.get(0).text, "c", "code text");

        String blk = "" + EquationParser.F_BEG + "a" + EquationParser.F_MID + "b" + EquationParser.F_END;
        ts = EquationParser.parse(blk);
        T.eq(ts.size(), 1, "frac block -> 1 tok");
        T.eq(ts.get(0).kind, EquationParser.BLOCK, "frac kind");

        ts = EquationParser.parse("x^{" + blk + "}");
        T.eq(ts.size(), 2, "sup frac -> 2 toks");
        T.eq(ts.get(1).kind, EquationParser.BLOCK, "sup frac kind");
        T.eq(ts.get(1).script, 1, "sup frac script");

        ts = EquationParser.parse("x_{" + blk + "}");
        T.eq(ts.get(1).script, 2, "sub frac script");

        String vec = "" + EquationParser.V_BEG + "a" + EquationParser.V_END;
        ts = EquationParser.parse(vec);
        T.eq(ts.size(), 1, "vec block -> 1 tok");
        T.eq(ts.get(0).kind, EquationParser.BLOCK, "vec kind");

        System.exit(T.done("EquationParserTest"));
    }
}
