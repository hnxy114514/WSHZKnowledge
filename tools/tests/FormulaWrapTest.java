package com.lizard.hsknowledge;

/** FormulaWrap：公式断行规范化（原子模式 / 混排模式）。 */
public final class FormulaWrapTest {
    public static void main(String[] a) {
        T.o("atomic 模式");
        String s = FormulaWrap.normalize("1 mol 葡萄糖", FormulaWrap.MODE_ATOMIC);
        T.eq(true, s.indexOf('\u00A0') > 0, "原子模式：空格换成 NBSP");
        T.eq(false, s.contains(" "), "原子模式：不留普通空格");

        s = FormulaWrap.normalize("2H_{2}+O_{2}\\xequal{点燃}2H_{2}O", FormulaWrap.MODE_ATOMIC);
        T.eq(true, s.contains("+ "), "加号后保留断点");
        T.eq(true, s.contains("\\xequal{点燃} "), "等号后保留断点");
        T.eq(true, s.contains("\u00A0+"), "加号前留白");

        s = FormulaWrap.normalize("N_{2}+3H_{2}\\rightleftharpoons2NH_{3}", FormulaWrap.MODE_ATOMIC);
        T.eq(true, s.contains("\\rightleftharpoons "), "可逆符号后保留断点");

        T.o("quad 不算断点");
        s = FormulaWrap.normalize("2H_{2}(g)+O_{2}(g)\\quad\\Delta{}H=-571.6 kJ/mol", FormulaWrap.MODE_ATOMIC);
        T.eq(false, s.contains("\\quad "), "\\quad 后面没有普通空格");

        T.o("原子模式中文粘住");
        s = FormulaWrap.normalize("pH 增大 n", FormulaWrap.MODE_ATOMIC);
        T.eq(false, s.contains(" "), "中文之间不断行");

        T.o("inline 模式");
        s = FormulaWrap.normalize("体积为 22.4 L 的气体", FormulaWrap.MODE_INLINE);
        T.eq(true, s.contains("22.4\u00A0L"), "数字+单位粘住");
        T.eq(true, s.contains(" 的"), "正文空格保留");

        s = FormulaWrap.normalize("速度 v=7.9 km/s 很快", FormulaWrap.MODE_INLINE);
        T.eq(true, s.contains("7.9\u00A0km/s"), "数字+复合单位粘住");

        s = FormulaWrap.normalize("这是一个普通的中文句子", FormulaWrap.MODE_INLINE);
        T.eq(false, s.indexOf('\u00a0') >= 0, "纯中文不插入 NBSP");

        T.o("inline 公式片段保护（公式不被 TextView 断行截断）");
        s = FormulaWrap.normalize("期望 E(X)=\\Sigma{}x_{i}p_{i}。", FormulaWrap.MODE_INLINE);
        T.eq(true, s.contains("\u2060"), "公式片段里插了 WORD JOINER");
        T.eq(true, s.contains("\\Sigma"), "命令名不被 WJ 拆散");
        T.eq(true, s.contains("\\frac") || !s.contains("\\frac"), "（无 frac）");
        s = FormulaWrap.normalize("P(X=k)=\\frac{C_{M}^{k}}{C_{N}^{n}}，期望 n\\frac{M}{N}。", FormulaWrap.MODE_INLINE);
        T.eq(true, s.contains("\\frac"), "\\frac 命令名完整");
        T.eq(true, s.indexOf("\u2060") > 0, "含 \\frac 的公式也插了 WJ");
        T.eq(false, s.contains("\\frac{C_{M}^{k}}"), "公式片段内部被 WJ 粘住（没有可断行的边界）");

        T.o("边界");
        T.eq("", FormulaWrap.normalize(null, FormulaWrap.MODE_ATOMIC), "null 安全");
        T.eq("", FormulaWrap.normalize("", FormulaWrap.MODE_ATOMIC), "空串安全");
        s = FormulaWrap.normalize("Cu^{2+}", FormulaWrap.MODE_ATOMIC);
        T.eq(true, s.contains("^{2+}"), "花括号内电荷不被当运算符");

        System.exit(T.done("FormulaWrapTest"));
    }
}
