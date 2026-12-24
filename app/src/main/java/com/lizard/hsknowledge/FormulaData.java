package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 公式汇总（P3-3）：纯逻辑，不依赖 Context / View / Android，桌面可单测。
 *
 * - 只解析 data/<s>/modules/formulas.json 的 {v, groups:[{name, items:[{name,f,note,level}]}]}；
 * - 每科按需解析，结果缓存在内存里（进公式页才调用 parse / get）；
 * - 搜索过滤在已解析的列表里做：名称 / 说明 / 公式原文都过 LatexNorm 归一化后匹配，大小写不敏感。
 */
final class FormulaData {
    private FormulaData() {}

    static final int VERSION = 1;

    static final class Item {
        String name = "";
        String f = "";
        String note = "";
        String level = "";          // 教材（空串表示默认）/ 结论
        private String nName, nF, nNote;   // 搜索用归一化缓存，第一次搜索才算

        String searchName() {
            if (nName == null) nName = LatexNorm.norm(name);
            return nName;
        }

        String searchF() {
            if (nF == null) nF = LatexNorm.norm(f);
            return nF;
        }

        String searchNote() {
            if (nNote == null) nNote = LatexNorm.norm(note);
            return nNote;
        }

        boolean matches(String qn) {
            return searchName().contains(qn) || searchF().contains(qn) || searchNote().contains(qn);
        }

        String levelText() {
            // 教材不单独展示；结论显示「结论」标签
            return "结论".equals(level) ? "结论" : "";
        }
    }

    static final class Group {
        String name = "";
        final List<Item> items = new ArrayList<Item>();
    }

    /** 按科目缓存：s -> 分组列表；解析失败为空列表（页面显示空态，不崩）。 */
    private static final Map<String, List<Group>> CACHE = new HashMap<String, List<Group>>();

    static void clearCache() {
        CACHE.clear();
    }

    /** 取某科公式；没有就返回空列表（非 null）。 */
    static List<Group> get(String subject, String json) {
        if (subject == null) return new ArrayList<Group>();
        List<Group> hit = CACHE.get(subject);
        if (hit != null) return hit;
        List<Group> groups = json == null ? new ArrayList<Group>() : parse(json);
        CACHE.put(subject, groups);
        return groups;
    }

    /** 解析 formulas.json；字段缺失/不是数组时跳过，不抛异常。 */
    static List<Group> parse(String json) {
        List<Group> out = new ArrayList<Group>();
        if (json == null || json.length() == 0) return out;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray gs = root.optJSONArray("groups");
            if (gs == null) return out;
            for (int i = 0; i < gs.length(); i++) {
                JSONObject go = gs.optJSONObject(i);
                if (go == null) continue;
                Group g = new Group();
                g.name = go.optString("name", "");
                JSONArray its = go.optJSONArray("items");
                if (its != null) {
                    for (int j = 0; j < its.length(); j++) {
                        JSONObject io = its.optJSONObject(j);
                        if (io == null) continue;
                        Item it = new Item();
                        it.name = io.optString("name", "");
                        it.f = io.optString("f", "");
                        it.note = io.optString("note", "");
                        it.level = io.optString("level", "");
                        g.items.add(it);
                    }
                }
                out.add(g);
            }
        } catch (Exception e) {
            return new ArrayList<Group>();
        }
        return out;
    }

    /** 搜索过滤：query 为空返回全部；否则按名称 / 公式 / 说明匹配，保留有命中条目的分组。 */
    static List<Group> search(List<Group> groups, String query) {
        if (groups == null) return new ArrayList<Group>();
        String qn = LatexNorm.norm(query == null ? "" : query);
        if (qn.length() == 0) return groups;
        List<Group> out = new ArrayList<Group>();
        for (Group g : groups) {
            Group ng = new Group();
            ng.name = g.name;
            for (Item it : g.items) {
                if (it.matches(qn)) ng.items.add(it);
            }
            if (!ng.items.isEmpty()) out.add(ng);
        }
        return out;
    }

    /** 条数统计，供页面标题显示。 */
    static int countItems(List<Group> groups) {
        int n = 0;
        if (groups != null) for (Group g : groups) n += g.items.size();
        return n;
    }
}
