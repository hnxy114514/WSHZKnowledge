package com.lizard.hsknowledge;

import java.util.List;

/** FormulaData：解析、缓存、搜索归一化（P3-3）。 */
public final class FormulaDataTest {
    public static void main(String[] a) {
        T.o("parse");
        FormulaData.clearCache();
        String json = "{\"v\":1,\"groups\":["
                + "{\"name\":\"集合与逻辑\",\"items\":["
                + "{\"name\":\"子集个数\",\"f\":\"2^{n}\",\"note\":\"n 元集合的子集个数\"},"
                + "{\"name\":\"二次方程求根\",\"f\":\"x=\\\\frac{-b\\\\pm\\\\sqrt{b^{2}-4ac}}{2a}\",\"note\":\"a\\\\ne0\"}]},"
                + "{\"name\":\"三角函数\",\"items\":["
                + "{\"name\":\"同角关系\",\"f\":\"\\\\sin^{2}\\\\alpha+\\\\cos^{2}\\\\alpha=1\",\"level\":\"结论\"}]}"
                + "]}";
        List<FormulaData.Group> gs = FormulaData.parse(json);
        T.eq(gs.size(), 2, "两组");
        T.eq(gs.get(0).items.size(), 2, "第一组两条");
        T.eq(gs.get(0).items.get(0).name, "子集个数", "名称");
        T.eq(gs.get(0).items.get(0).f, "2^{n}", "公式");
        T.eq(gs.get(0).items.get(0).levelText(), "", "教材不显示标签");
        T.eq(gs.get(1).items.get(0).levelText(), "结论", "结论标签");

        T.o("tolerant");
        T.eq(FormulaData.parse(null).size(), 0, "null 空");
        T.eq(FormulaData.parse("").size(), 0, "空串");
        T.eq(FormulaData.parse("{bad").size(), 0, "坏 JSON 不抛");
        T.eq(FormulaData.parse("{\"v\":1}").size(), 0, "无 groups");
        T.eq(FormulaData.parse("{\"groups\":[1,null,{\"name\":\"x\"}]}").size(), 1, "坏条目跳过");
        T.eq(FormulaData.parse("{\"groups\":[{\"name\":\"x\",\"items\":[1,null,{\"name\":\"y\",\"f\":\"1\"}]}]}").get(0).items.size(), 1, "坏 item 跳过");

        T.o("cache");
        FormulaData.clearCache();
        List<FormulaData.Group> a1 = FormulaData.get("math", json);
        List<FormulaData.Group> a2 = FormulaData.get("math", "{\"groups\":[]}");
        T.ok(a1 == a2, "同科第二次取缓存，不重新解析");
        T.eq(FormulaData.countItems(a1), 3, "条数");
        T.eq(FormulaData.get("physics", null).size(), 0, "无数据空列表");
        FormulaData.clearCache();
        T.ok(FormulaData.get("math", null).isEmpty(), "清缓存后重新取");

        T.o("search");
        T.eq(FormulaData.search(gs, "").size(), 2, "空查询全量");
        T.eq(FormulaData.search(gs, "集合").size(), 1, "按分组下的名称命中");
        T.eq(FormulaData.search(gs, "子集").size(), 1, "按条目名称命中");
        T.eq(FormulaData.search(gs, "求根").size(), 1, "名称片段");
        T.eq(FormulaData.search(gs, "n 元集合").size(), 1, "按说明命中");
        T.eq(FormulaData.search(gs, "θ").size(), 0, "无命中");

        T.o("normalized search");
        String g2 = "{\"groups\":[{\"name\":\"三角函数\",\"items\":["
                + "{\"name\":\"正弦平方和\",\"f\":\"\\\\sin^{2}\\\\theta+\\\\cos^{2}\\\\theta=1\"},"
                + "{\"name\":\"两边乘积\",\"f\":\"a\\\\times b\"}]}]}";
        List<FormulaData.Group> sg = FormulaData.parse(g2);
        T.eq(FormulaData.search(sg, "sin").size(), 1, "搜 sin 命中 \\sin");
        T.eq(FormulaData.search(sg, "θ").size(), 1, "搜 θ 命中 \\theta");
        T.eq(FormulaData.search(sg, "×").size(), 1, "搜 × 命中 \\times");
        T.eq(FormulaData.search(sg, "xyz").size(), 0, "无命中");
        T.eq(FormulaData.search(sg, "  ").size(), 1, "空白查询全量");
        T.eq(FormulaData.search(null, "x").size(), 0, "null 组列表");
        System.exit(T.done("FormulaDataTest"));
    }
}
