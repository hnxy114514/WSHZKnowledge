package com.lizard.hsknowledge;

import java.util.List;

/** PtableData：解析、排序、查找、搜索、网格行列（P5）。 */
public final class PtableDataTest {
    public static void main(String[] a) {
        T.o("parse");
        PtableData.clearCache();
        String json = "{\"v\":1,\"elements\":["
                + "{\"z\":6,\"sym\":\"C\",\"zh\":\"碳\",\"mass\":12.011,\"group\":14,\"period\":2,\"category\":\"非金属\",\"config\":\"1s^{2} 2s^{2} 2p^{2}\",\"valences\":\"+4、+2、-4\"},"
                + "{\"z\":1,\"sym\":\"H\",\"zh\":\"氢\",\"mass\":1.008,\"group\":1,\"period\":1,\"category\":\"非金属\",\"config\":\"1s^{1}\",\"valences\":\"+1、-1\"},"
                + "{\"z\":57,\"sym\":\"La\",\"zh\":\"镧\",\"mass\":138.905,\"group\":3,\"period\":6,\"category\":\"镧系\",\"config\":\"[Xe] 5d^{1} 6s^{2}\",\"valences\":\"+3\"},"
                + "1,null,{\"z\":0,\"sym\":\"X\"},{\"z\":119,\"sym\":\"Y\"}"
                + "]}";
        List<PtableData.Element> es = PtableData.parse(json);
        T.eq(es.size(), 3, "坏条目跳过、有效 3 条");
        T.eq(es.get(0).z, 1, "按 z 排序");
        T.eq(es.get(2).z, 57, "镧系在后");
        T.eq(es.get(0).sym, "H", "符号");
        T.eq(es.get(0).zh, "氢", "中文名");

        T.o("tolerant");
        T.eq(PtableData.parse(null).size(), 0, "null 空");
        T.eq(PtableData.parse("{bad").size(), 0, "坏 JSON 不抛");
        T.eq(PtableData.get(null).size(), 0, "无数据空列表");

        T.o("lookup");
        T.eq(PtableData.byZ(es, 6).sym, "C", "按序数取");
        T.eq(PtableData.bySym(es, "c").z, 6, "按符号取（大小写不敏感）");
        T.eq(PtableData.byZ(es, 99), null, "没有返回 null");
        T.eq(PtableData.colOf(es.get(0)), 0, "H 第 1 列");
        T.eq(PtableData.rowOf(es.get(0)), 0, "H 第 1 行");
        T.eq(PtableData.rowOf(es.get(2)), 8, "La 在镧系行");

        T.o("search");
        T.eq(PtableData.search(es, "").size(), 3, "空查询全量");
        T.eq(PtableData.search(es, "碳").size(), 1, "按中文名");
        T.eq(PtableData.search(es, "C").size(), 1, "按符号");
        T.eq(PtableData.search(es, "57").size(), 1, "按序数");
        T.eq(PtableData.search(null, "h").size(), 0, "null 列表");

        T.o("cache");
        PtableData.clearCache();
        List<PtableData.Element> a1 = PtableData.get(json);
        List<PtableData.Element> a2 = PtableData.get("{\"elements\":[]}");
        T.ok(a1 == a2, "第二次取缓存");
        PtableData.clearCache();
        T.ok(PtableData.get("{\"elements\":[]}").isEmpty(), "清缓存后重新解析");
        System.exit(T.done("PtableDataTest"));
    }
}
