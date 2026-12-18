package com.lizard.hsknowledge;

/** LatexNorm：搜索归一化规则（P2-C）。 */
public final class LatexNormTest {
    public static void main(String[] a) {
        T.o("basic maps");
        T.eq(LatexNorm.norm(null), "", "null safe");
        T.eq(LatexNorm.norm(""), "", "empty");
        T.eq(LatexNorm.norm("\\theta"), "θ", "theta -> Greek");
        T.eq(LatexNorm.norm("\\Theta"), "θ", "Theta -> lowercase Greek");
        T.eq(LatexNorm.norm("\\times"), "×", "times -> times sign");
        T.eq(LatexNorm.norm("\\div"), "÷", "div -> division sign");
        T.eq(LatexNorm.norm("\\le"), "≤", "le -> leq");
        T.eq(LatexNorm.norm("\\geq"), "≥", "geq -> geq");
        T.eq(LatexNorm.norm("\\ne"), "≠", "ne -> neq");
        T.eq(LatexNorm.norm("\\pm"), "±", "pm -> plus-minus");
        T.eq(LatexNorm.norm("\\mp"), "∓", "mp -> minus-plus");
        T.eq(LatexNorm.norm("\\sin"), "sin", "sin command -> bare name");
        T.eq(LatexNorm.norm("\\sin\\theta"), "sinθ", "sin + theta");
        T.eq(LatexNorm.norm("A\\sin(\\omega{}x+\\varphi)+b"), "asin(ωx+φ)+b", "formula normalized");

        T.o("format stripping");
        T.eq(LatexNorm.norm("**\\alpha{}粒子**"), "α粒子", "bold + empty group");
        T.eq(LatexNorm.norm("H_{2}O"), "h2o", "subscript stripped and lowercased");
        T.eq(LatexNorm.norm("x^{2} + y_{1}"), "x2+y1", "superscript/subscript stripped");
        T.eq(LatexNorm.norm(" a \\, b\\quad c "), "abc", "spaces and spacing commands");
        T.eq(LatexNorm.norm("\\frac{\\Delta{}x}{\\Delta{}t}"), "δxδt", "structural command keeps args");
        T.eq(LatexNorm.norm("\\sqrt{x^{2}+1}"), "x2+1", "sqrt keeps content");
        T.eq(LatexNorm.norm("\\text{根号}"), "根号", "text wrapper keeps content");
        T.eq(LatexNorm.norm("\\unknown{abc}"), "abc", "unknown command keeps arg");

        T.o("search examples");
        T.ok(LatexNorm.norm("\\theta").contains(LatexNorm.norm("θ")), "query theta hits command");
        T.ok(LatexNorm.norm("\\times").contains(LatexNorm.norm("×")), "query times hits command");
        T.ok(LatexNorm.norm("\\sin x").contains(LatexNorm.norm("sin")), "query sin hits command");
        T.ok(LatexNorm.norm("\\Delta{}x").contains(LatexNorm.norm("Δx")), "query Delta x hits command");
        T.ok(LatexNorm.norm("\\le{}B").contains(LatexNorm.norm("≤b")), "query leq B hits command");
        T.ok(LatexNorm.norm("\\frac{1}{2}").contains(LatexNorm.norm("1")), "query inside fraction hits");

        T.o("stability");
        String once = LatexNorm.norm("\\frac{\\alpha}{2}");
        T.eq(LatexNorm.norm(once), once, "idempotent");
        T.eq(once, "α2", "fraction content order");
        System.exit(T.done("LatexNormTest"));
    }
}
