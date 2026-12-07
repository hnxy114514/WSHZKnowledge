package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** AI 上下文纯逻辑：关键词提取、标题打分、模板变量展开。
 *  不依赖 Activity，可直接单元测试（tools/tests/AiContextTest.java）。
 *  从 AiChatScreen 抽出（2026-12-07）；后续 5.0「AI 按钮」直接复用。 */
final class AiContext {

    private AiContext() { }

    /** 回答末尾的关键词行标记：模型按 system prompt 输出「【相关:a|b|c】」，应用解析后隐藏。 */
    static final String REL_TAG = "【相关";
    /** 一条回答最多展示几个相关知识点。 */
    static final int REL_LIMIT = 3;

    /** 太泛的关键词：几乎每科都有，拿它匹配会命中一堆不相干的标题。 */
    private static final String[] REL_STOP = {
            "公式", "方法", "定义", "性质", "概念", "原理", "结论", "应用",
            "计算", "求解", "问题", "题目", "考点", "知识点", "内容", "区别", "关系"
    };

    private static final ConcurrentHashMap<String, String> NORM_CACHE =
            new ConcurrentHashMap<String, String>();

    static boolean isGenericKey(String k) {
        if (k == null) return true;
        String t = k.trim();
        if (t.length() < 2) return true;                 // 单字必泛
        for (String s : REL_STOP) if (s.equals(t)) return true;
        return false;
    }

    /** 把正文末尾的【相关:…】整行剔掉（流式输出到一半时连半截一起藏住）。 */
    static String stripRelatedTag(String text) {
        if (text == null) return "";
        int i = text.lastIndexOf(REL_TAG);
        if (i < 0) return text;
        int end = text.indexOf('】', i);
        if (end < 0) return text.substring(0, i);      // 还没写完：先藏掉
        return (text.substring(0, i) + text.substring(end + 1)).trim();
    }

    /** 取出【相关:…】里的关键词，最多 6 个、每个 2~12 字。 */
    static List<String> parseRelatedKeys(String text) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        int i = text.lastIndexOf(REL_TAG);
        if (i < 0) return out;
        int end = text.indexOf('】', i);
        if (end < 0) return out;
        String inner = text.substring(i + REL_TAG.length(), end)
                .replace("：", "").replace(":", "").trim();
        for (String p : inner.split("[|｜/、,，]")) {
            String k = p.trim();
            if (k.length() >= 2 && k.length() <= 12 && !isGenericKey(k) && !out.contains(k)) out.add(k);
            if (out.size() >= 6) break;
        }
        return out;
    }

    /** 去掉编号、括号注解、空白和「的」，只留主干用来比对标题。 */
    static String normTitle(String s) {
        if (s == null) return "";
        String hit = NORM_CACHE.get(s);
        if (hit != null) return hit;
        String t = s.replaceAll("^[0-9０-９.．、\\s]+", "");
        t = t.replaceAll("[（(][^）)]*[）)]", "");
        t = t.replace("的", "").replaceAll("\\s+", "");
        if (NORM_CACHE.size() < 4000) NORM_CACHE.put(s, t);
        return t;
    }

    /** 标题匹配打分：完全同名最高，其次是去编号/括号后同名，再看前缀、包含；
     *  同等条件下叶子比分组高 10 分。 */
    static int score(String kw, String name, boolean group) {
        if (name == null) return -1;
        String k = kw == null ? "" : kw.trim();
        if (k.length() == 0) return -1;
        int bonus = group ? 0 : 10;
        if (name.equals(k)) return 1000 + bonus;
        String nk = normTitle(k), nn = normTitle(name);
        if (nn.length() > 0 && nn.equals(nk)) return 900 + bonus;
        if (nn.length() > 0 && nn.startsWith(nk)) return 700 - (nn.length() - nk.length()) + bonus;
        if (nn.length() > 0 && nn.contains(nk)) return 500 - (nn.length() - nk.length()) + bonus;
        if (nn.length() > 0 && nk.contains(nn)) return 300 - (nk.length() - nn.length()) + bonus;
        return -1;
    }

    /** 模板变量展开：{name} / {body} / {subject} / {parent} 等；未声明的变量保留原样，方便排查。 */
    static String expand(String template, Map<String, String> vars) {
        if (template == null) return "";
        String out = template;
        if (vars != null) {
            for (Map.Entry<String, String> e : vars.entrySet()) {
                String v = e.getValue();
                out = out.replace("{" + e.getKey() + "}", v == null ? "" : v);
            }
        }
        return out;
    }
}
