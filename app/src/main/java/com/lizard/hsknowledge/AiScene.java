package com.lizard.hsknowledge;

import java.util.HashMap;
import java.util.Map;

/** 5.0「问 AI」的场景常量与模板（纯逻辑，不碰 UI/Context，可单测）。 */
public final class AiScene {
    private AiScene() {}

    public static final String KNOWLEDGE = "knowledge";
    public static final String TRANSLATION = "translation";
    public static final String EXAMPLE = "example";
    public static final String WORD = "word";
    public static final String SENTENCE = "sentence";
    /** 公式汇总页的一条公式。 */
    public static final String FORMULA = "formula";
    /** 化学方程式页的一条方程式。 */
    public static final String EQUATION = "equation";

    /** 引用正文的上限（超过截断，防 token 爆炸）。 */
    public static final int BODY_LIMIT = 1500;

    private static final Map<String, String> TEMPLATES = new HashMap<String, String>();

    static {
        TEMPLATES.put(KNOWLEDGE, "用户在「{subject} / {parent}」的《{name}》页面提问，正文：{body}");
        TEMPLATES.put(TRANSLATION, "用户在语文「{parent}」的译文页提问，原文：{src}；译文：{dst}");
        TEMPLATES.put(EXAMPLE, "用户在「{subject} / {parent}」的例题页提问，题干：{q}；解析：{a}");
        TEMPLATES.put(WORD, "用户在单词「{word}」（{book}）的详情页提问，释义：{meaning}");
        TEMPLATES.put(SENTENCE, "用户在每日一句页提问，句子：{sentence}");
        TEMPLATES.put(FORMULA, "用户在「{subject}」的公式汇总页提问，公式：{name}：{body}");
        TEMPLATES.put(EQUATION, "用户在「{subject}」的化学方程式页提问，方程式：{name}：{body}");
    }

    public static String defaultTemplate(String scene) {
        String t = TEMPLATES.get(scene);
        return t == null ? "" : t;
    }

    /** 科目 aiTemplate 非空就用它，否则用场景默认。 */
    public static String template(String scene, String subjectTemplate) {
        if (subjectTemplate != null && subjectTemplate.trim().length() > 0) return subjectTemplate;
        return defaultTemplate(scene);
    }

    /** 变量表：只收非空值，空变量不会把模板替换成空串。 */
    public static Map<String, String> vars(String scene, String name, String subject, String parent,
                                           String body, String src, String dst, String q, String a,
                                           String word, String meaning, String book, String sentence) {
        Map<String, String> m = new HashMap<String, String>();
        put(m, "name", name);
        put(m, "subject", subject);
        put(m, "parent", parent);
        put(m, "body", body);
        put(m, "src", src);
        put(m, "dst", dst);
        put(m, "q", q);
        put(m, "a", a);
        put(m, "word", word);
        put(m, "meaning", meaning);
        put(m, "book", book);
        put(m, "sentence", sentence);
        return m;
    }

    private static void put(Map<String, String> m, String k, String v) {
        if (v != null && v.length() > 0) m.put(k, v);
    }

    /** 模板变量替换（单遍替换：变量值里的 {xxx} 不会被二次替换；未知变量保留原样）+ 引用内容截断。 */
    public static String render(String template, Map<String, String> vars) {
        if (template == null || template.length() == 0) return "";
        if (vars == null || vars.isEmpty()) return template;
        java.util.regex.Matcher mt = java.util.regex.Pattern
                .compile("\\{([A-Za-z0-9_]+)\\}").matcher(template);
        StringBuffer sb = new StringBuffer();
        while (mt.find()) {
            String k = mt.group(1);
            String v = vars.get(k);
            if (v == null) {
                mt.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(mt.group(0)));
            } else {
                mt.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(shorten(v, BODY_LIMIT)));
            }
        }
        mt.appendTail(sb);
        return sb.toString();
    }

    public static String shorten(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, max) + "…";
    }
}
