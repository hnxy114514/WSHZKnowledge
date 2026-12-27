package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * W6 自定义内容合并的纯逻辑（org.json，可桌面单测）。
 *
 * 拓展包规则：
 *  - 顶层节点 ID 按稳定编号匹配现有树（底包 + 之前已叠加的包）：命中 → 该节点（含分组整棵子树）原地替换；
 *  - 顶层节点 ID 以 u- 开头且没命中 → 新节点，收进末尾的「拓展·<包名>」顶层分组；
 *  - 非 u- 开头且没命中 → 记 missing，跳过（底包更新删掉了目标）；
 *  - 后面的包覆盖前面的。
 */
final class CustomPackMerge {
    private CustomPackMerge() { }

    static final class Result {
        int overrides;
        int added;
        int missing;
    }

    /** 递归查找稳定编号对应的节点，返回 [父 JSONArray, 下标]；找不到返回 null。 */
    private static Object[] find(JSONArray roots, String stable) {
        if (roots == null) return null;
        for (int i = 0; i < roots.length(); i++) {
            JSONObject n = roots.optJSONObject(i);
            if (n == null) continue;
            String id = n.optString("id", "");
            if (id.length() > 0 && ContentValidator.stableKey(id).equals(stable)) return new Object[]{roots, Integer.valueOf(i)};
            JSONArray kids = n.optJSONArray("children");
            if (kids != null) {
                Object[] hit = find(kids, stable);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    static void collectStableIds(JSONArray roots, Set<String> out) {
        if (roots == null) return;
        for (int i = 0; i < roots.length(); i++) {
            JSONObject n = roots.optJSONObject(i);
            if (n == null) continue;
            String id = n.optString("id", "");
            if (id.length() > 0) out.add(ContentValidator.stableKey(id));
            JSONArray kids = n.optJSONArray("children");
            if (kids != null) collectStableIds(kids, out);
        }
    }

    static Set<String> collectStableIds(JSONObject nodesFile) {
        Set<String> out = new HashSet<String>();
        if (nodesFile != null) collectStableIds(nodesFile.optJSONArray("nodes"), out);
        return out;
    }

    private static boolean containsId(JSONArray roots, String id) {
        return find(roots, ContentValidator.stableKey(id)) != null;
    }

    /**
     * 把拓展包的 nodes 叠加进底包的 nodesFile（原地修改）。extNodesFile 的 nodes 数组里是顶层节点；
     * 其子树原样带走。packName 用于自动分组名，uid 用于生成不冲突的分组 ID。
     */
    static Result applyExtension(JSONObject baseNodesFile, JSONObject extNodesFile, String packName, String uid) {
        Result r = new Result();
        if (baseNodesFile == null || extNodesFile == null) return r;
        JSONArray base = baseNodesFile.optJSONArray("nodes");
        if (base == null) {
            base = new JSONArray();
            try { baseNodesFile.put("nodes", base); } catch (Exception ignored) { }
        }
        JSONArray ext = extNodesFile.optJSONArray("nodes");
        if (ext == null) return r;
        JSONArray newRoots = new JSONArray();
        for (int i = 0; i < ext.length(); i++) {
            JSONObject node = ext.optJSONObject(i);
            if (node == null) continue;
            String id = node.optString("id", "");
            if (id.length() == 0) continue;
            String stable = ContentValidator.stableKey(id);
            Object[] hit = find(base, stable);
            if (hit != null) {
                JSONArray parent = (JSONArray) hit[0];
                int idx = ((Integer) hit[1]).intValue();
                try {
                    parent.put(idx, node);
                    r.overrides++;
                } catch (Exception ignored) { }
            } else if (id.startsWith("u-")) {
                newRoots.put(node);
            } else {
                r.missing++;
            }
        }
        if (newRoots.length() > 0) {
            String gid = "u-ext-" + uid;
            int n = 2;
            while (containsId(base, gid)) gid = "u-ext-" + uid + "-" + (n++);
            try {
                JSONObject group = new JSONObject();
                group.put("id", gid);
                group.put("name", "拓展·" + packName);
                group.put("children", newRoots);
                base.put(group);
                r.added = newRoots.length();
            } catch (Exception ignored) { }
        }
        return r;
    }

    /** 把底包与若干拓展包的 formulas.json 合并成一份（按分组名去重、前面的优先）。 */
    static String mergeFormulas(String baseJson, List<String> overlays) {
        JSONArray groups = new JSONArray();
        Set<String> names = new HashSet<String>();
        List<String> all = new ArrayList<String>();
        if (baseJson != null && baseJson.length() > 0) all.add(baseJson);
        if (overlays != null) for (String s : overlays) if (s != null && s.length() > 0) all.add(s);
        for (String text : all) {
            try {
                JSONObject root = new JSONObject(text);
                JSONArray gs = root.optJSONArray("groups");
                if (gs == null) continue;
                for (int i = 0; i < gs.length(); i++) {
                    JSONObject g = gs.optJSONObject(i);
                    if (g == null) continue;
                    String name = g.optString("name", "");
                    if (name.length() == 0 || !names.add(name)) continue;
                    groups.put(g);
                }
            } catch (Exception ignored) { }
        }
        try {
            JSONObject out = new JSONObject();
            out.put("v", 1);
            out.put("groups", groups);
            return out.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** 从 formulas.json 文本收集分组名（给导入校验查重）。 */
    static Set<String> formulaGroupNames(String formulasText) {
        Set<String> out = new HashSet<String>();
        if (formulasText == null || formulasText.length() == 0) return out;
        try {
            JSONObject root = new JSONObject(formulasText);
            JSONArray gs = root.optJSONArray("groups");
            if (gs == null) return out;
            for (int i = 0; i < gs.length(); i++) {
                JSONObject g = gs.optJSONObject(i);
                if (g == null) continue;
                String name = g.optString("name", "");
                if (name.length() > 0) out.add(name);
            }
        } catch (Exception ignored) { }
        return out;
    }
}
