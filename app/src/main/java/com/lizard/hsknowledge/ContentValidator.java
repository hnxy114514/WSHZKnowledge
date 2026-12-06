package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 自定义内容的格式校验（纯 JSON，可桌面单测）。规则见 docs/内容格式规范.md。 */
final class ContentValidator {
    private ContentValidator() { }

    /** 校验一个导入文件；errors 非空表示不合法。 */
    static void validate(JSONObject root, List<String> errors) {
        if (root == null) {
            errors.add("不是有效 JSON");
            return;
        }
        int v = root.optInt("v", 0);
        if (v != 16) errors.add("v 必须是 16（当前 " + v + "）");
        JSONObject so = root.optJSONObject("subject");
        if (so == null) {
            errors.add("缺少 subject");
            return;
        }
        String s = so.optString("s", "");
        if (s.length() == 0) {
            errors.add("subject.s 不能为空");
        } else if (!s.matches("[a-z0-9][a-z0-9-]{0,31}")) {
            errors.add("subject.s 只能用 a-z/0-9/-，1~32 字符");
        }
        JSONArray ns = so.optJSONArray("nodes");
        if (ns == null || ns.length() == 0) {
            errors.add("subject.nodes 不能为空");
            return;
        }
        Set<String> ids = new HashSet<String>();
        validateNodes(ns, "nodes", ids, errors);
    }

    private static void validateNodes(JSONArray arr, String path, Set<String> ids, List<String> errors) {
        for (int i = 0; i < arr.length(); i++) {
            JSONObject n = arr.optJSONObject(i);
            String p = path + "[" + i + "]";
            if (n == null) {
                errors.add(p + " 不是对象");
                continue;
            }
            String id = n.optString("id", "");
            boolean leaf = n.optJSONArray("children") == null;
            if (leaf) {
                if (id.length() == 0) errors.add(p + " 叶子必须有 id");
                else if (!ids.add(id)) errors.add(p + " id 重复：" + id);
                if (n.optString("name", "").length() == 0) errors.add(p + " 叶子 name 不能为空");
                String act = n.optString("action", "");
                if (n.optString("body", "").length() == 0 && act.length() == 0)
                    errors.add(p + " 叶子需要 body 或 action");
                if (act.length() > 0 && !"daily".equals(act) && !"wordbook".equals(act) && !"search".equals(act))
                    errors.add(p + " action 只能是 daily/wordbook/search");
            } else {
                if (n.optString("name", "").length() == 0) errors.add(p + " 分组 name 不能为空");
                validateNodes(n.optJSONArray("children"), p + ".children", ids, errors);
            }
        }
    }
}
