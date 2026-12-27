package com.lizard.hsknowledge;

import java.util.List;

/** ChemEqData：解析、缓存、搜索归一化（P4）。 */
public final class ChemEqDataTest {
    public static void main(String[] a) {
        T.o("parse");
        ChemEqData.clearCache();
        String json = "{\"v\":1,\"groups\":["
                + "{\"name\":\"钠及其化合物\",\"items\":["
                + "{\"name\":\"钠与水反应\",\"eq\":\"2Na+2H_{2}O\\\\to2NaOH+H_{2}\\\\uparrow\",\"type\":\"置换反应\",\"note\":\"浮、熔、游、响、红\"},"
                + "{\"name\":\"钠在空气中燃烧\",\"eq\":\"2Na+O_{2}\\\\to Na_{2}O_{2}\",\"type\":\"化合反应\",\"level\":\"补充\"}]},"
                + "{\"name\":\"电化学\",\"items\":["
                + "{\"name\":\"电解水\",\"eq\":\"2H_{2}O\\\\to2H_{2}\\\\uparrow+O_{2}\\\\uparrow\"}]}"
                + "]}";
        List<ChemEqData.Group> gs = ChemEqData.parse(json);
        T.eq(gs.size(), 2, "两组");
        T.eq(gs.get(0).items.size(), 2, "第一组两条");
        T.eq(gs.get(0).items.get(0).name, "钠与水反应", "名称");
        T.eq(gs.get(0).items.get(0).eq, "2Na+2H_{2}O\\to2NaOH+H_{2}\\uparrow", "方程式");
        T.eq(gs.get(0).items.get(0).type, "置换反应", "类型");
        T.eq(gs.get(0).items.get(0).levelText(), "", "教材不显示标签");
        T.eq(gs.get(0).items.get(1).levelText(), "补充", "补充标签");

        T.o("tolerant");
        T.eq(ChemEqData.parse(null).size(), 0, "null 空");
        T.eq(ChemEqData.parse("").size(), 0, "空串");
        T.eq(ChemEqData.parse("{bad").size(), 0, "坏 JSON 不抛");
        T.eq(ChemEqData.parse("{\"v\":1}").size(), 0, "无 groups");
        T.eq(ChemEqData.parse("{\"groups\":[1,null,{\"name\":\"x\"}]}").size(), 1, "坏条目跳过");
        T.eq(ChemEqData.parse("{\"groups\":[{\"name\":\"x\",\"items\":[1,null,{\"name\":\"y\",\"eq\":\"1\"}]}]}").get(0).items.size(), 1, "坏 item 跳过");

        T.o("cache");
        ChemEqData.clearCache();
        List<ChemEqData.Group> a1 = ChemEqData.get("chem", json);
        List<ChemEqData.Group> a2 = ChemEqData.get("chem", "{\"groups\":[]}");
        T.ok(a1 == a2, "同科第二次取缓存，不重新解析");
        T.eq(ChemEqData.countItems(a1), 3, "条数");
        T.eq(ChemEqData.get("physics", null).size(), 0, "无数据空列表");
        ChemEqData.clearCache();
        T.ok(ChemEqData.get("chem", null).isEmpty(), "清缓存后重新取");

        T.o("search");
        T.eq(ChemEqData.search(gs, "").size(), 2, "空查询全量");
        T.eq(ChemEqData.search(gs, "钠").size(), 1, "按条目名称命中");
        T.eq(ChemEqData.search(gs, "置换").size(), 1, "按类型命中");
        T.eq(ChemEqData.search(gs, "电解水").size(), 1, "按名称命中");
        T.eq(ChemEqData.search(gs, "氧气").size(), 0, "无命中");
        T.eq(ChemEqData.search(null, "x").size(), 0, "null 组列表");

        T.o("normalized search");
        String g2 = "{\"groups\":[{\"name\":\"氯及其化合物\",\"items\":["
                + "{\"name\":\"氯气与水反应\",\"eq\":\"Cl_{2}+H_{2}O\\\\rightleftharpoons HCl+HClO\"},"
                + "{\"name\":\"氢氧燃料电池\",\"eq\":\"2H_{2}+O_{2}\\\\to2H_{2}O\"}]}]}";
        List<ChemEqData.Group> sg = ChemEqData.parse(g2);
        T.eq(ChemEqData.search(sg, "Cl2").size(), 1, "搜 Cl2 命中 Cl_{2}");
        T.eq(ChemEqData.search(sg, "⇌").size(), 1, "搜 ⇌ 命中 \\rightleftharpoons");
        T.eq(ChemEqData.search(sg, "×").size(), 0, "搜 × 无命中");
        T.eq(ChemEqData.search(sg, "  ").size(), 1, "空白查询全量");
        System.exit(T.done("ChemEqDataTest"));
    }
}
