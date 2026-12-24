package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 元素周期表（P5）：纯逻辑，不依赖 Context / View / Android，桌面可单测。
 *
 * - 解析 data/chem/modules/ptable.json 的 {v, elements:[{z,sym,zh,mass,group,period,category,config,valences,note}]}；
 * - 只加载一次，结果缓存在内存里；
 * - 按原子序数排序、按周期/族查位置；搜索按符号 / 中文名 / 序数归一化匹配。
 */
final class PtableData {
    private PtableData() {}

    static final int VERSION = 1;
    static final int COUNT = 118;

    static final class Element {
        int z;
        String sym = "";
        String zh = "";
        String mass = "";
        int group;
        int period;
        String category = "";
        String config = "";
        String valences = "";
        String note = "";
        private String nSym, nZh;

        String searchSym() {
            if (nSym == null) nSym = LatexNorm.norm(sym);
            return nSym;
        }

        String searchZh() {
            if (nZh == null) nZh = LatexNorm.norm(zh);
            return nZh;
        }

        /** 是否匹配查询（已归一化）：符号、中文名、原子序数纯数字。 */
        boolean matches(String qn) {
            if (qn.length() == 0) return true;
            if (searchSym().contains(qn) || searchZh().contains(qn)) return true;
            return String.valueOf(z).equals(qn);
        }

        boolean isMetal() {
            return category.contains("金属") || category.startsWith("镧") || category.startsWith("锕");
        }
    }

    private static List<Element> CACHE;

    static void clearCache() {
        CACHE = null;
    }

    static List<Element> get(String json) {
        if (CACHE != null) return CACHE;
        CACHE = json == null ? new ArrayList<Element>() : parse(json);
        return CACHE;
    }

    /** 解析 ptable.json；字段缺失/坏条目跳过，不抛异常；结果按 z 排序。 */
    static List<Element> parse(String json) {
        List<Element> out = new ArrayList<Element>();
        if (json == null || json.length() == 0) return out;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("elements");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Element e = new Element();
                e.z = o.optInt("z", 0);
                if (e.z <= 0 || e.z > COUNT) continue;
                e.sym = o.optString("sym", "");
                e.zh = o.optString("zh", "");
                e.mass = o.optString("mass", "");
                e.group = o.optInt("group", 0);
                e.period = o.optInt("period", 0);
                e.category = o.optString("category", "");
                e.config = o.optString("config", "");
                e.valences = o.optString("valences", "");
                e.note = o.optString("note", "");
                out.add(e);
            }
        } catch (Exception e) {
            return new ArrayList<Element>();
        }
        // 按原子序数排序（源数据本来有序；这里防御一下）
        for (int i = 1; i < out.size(); i++) {
            Element cur = out.get(i);
            int j = i - 1;
            while (j >= 0 && out.get(j).z > cur.z) {
                out.set(j + 1, out.get(j));
                j--;
            }
            out.set(j + 1, cur);
        }
        return out;
    }

    /** 按原子序数取元素；没有返回 null。 */
    static Element byZ(List<Element> list, int z) {
        if (list == null) return null;
        for (Element e : list) if (e.z == z) return e;
        return null;
    }

    /** 按符号取元素（大小写不敏感）。 */
    static Element bySym(List<Element> list, String sym) {
        if (list == null || sym == null) return null;
        for (Element e : list) if (e.sym.equalsIgnoreCase(sym)) return e;
        return null;
    }

    /** 搜索过滤：query 为空返回全部；否则按符号 / 中文名 / 序数匹配。 */
    static List<Element> search(List<Element> list, String query) {
        if (list == null) return new ArrayList<Element>();
        String qn = LatexNorm.norm(query == null ? "" : query);
        if (qn.length() == 0) return list;
        List<Element> out = new ArrayList<Element>();
        for (Element e : list) if (e.matches(qn)) out.add(e);
        return out;
    }

    /** 周期表网格中某元素的格子位置（0 基列、行）；镧系/锕系放在下面的两行（第 8、9 行）。 */
    static final int COLS = 18;
    static int colOf(Element e) {
        if (e == null) return -1;
        if (e.z >= 57 && e.z <= 71) return e.z - 57;
        if (e.z >= 89 && e.z <= 103) return e.z - 89;
        return e.group - 1;
    }

    static int rowOf(Element e) {
        if (e == null) return -1;
        if (e.z >= 57 && e.z <= 71) return 8;    // 第 9 行
        if (e.z >= 89 && e.z <= 103) return 9;   // 第 10 行
        return e.period - 1;
    }

    static List<Element> filterCategory(List<Element> list, String cat) {
        List<Element> out = new ArrayList<Element>();
        if (list == null) return out;
        for (Element e : list) if (cat == null || cat.equals(e.category)) out.add(e);
        return out;
    }
}
