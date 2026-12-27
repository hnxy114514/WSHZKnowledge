package com.lizard.hsknowledge;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** SubjectEntryPolicy：features → 顶部入口按钮（P3-4）。 */
public final class SubjectEntryPolicyTest {
    static Set<String> set(String... xs) {
        Set<String> s = new LinkedHashSet<String>();
        for (String x : xs) s.add(x);
        return s;
    }

    public static void main(String[] a) {
        T.o("empty");
        T.eq(SubjectEntryPolicy.entries(null).size(), 0, "null 无入口");
        T.eq(SubjectEntryPolicy.entries(set()).size(), 0, "空集合无入口");
        T.ok(!SubjectEntryPolicy.hasAny(set()), "空集合 hasAny=false");
        T.eq(SubjectEntryPolicy.entries(set("translation", "examples", "daily")).size(), 0, "无关 feature 不产生入口");

        T.o("formula");
        List<SubjectEntryPolicy.Entry> f = SubjectEntryPolicy.entries(set("formula"));
        T.eq(f.size(), 1, "formula 一个入口");
        T.eq(f.get(0).label, "公式汇总", "文案");
        T.eq(f.get(0).target, "formula", "打开公式页");
        T.ok(SubjectEntryPolicy.hasAny(set("formula")), "formula hasAny");

        T.o("wordbook");
        List<SubjectEntryPolicy.Entry> w = SubjectEntryPolicy.entries(set("wordbook"));
        T.eq(w.size(), 2, "wordbook 两个入口");
        T.eq(w.get(0).label, "背单词", "第一个");
        T.eq(w.get(1).label, "搜单词", "第二个");
        T.eq(w.get(0).target, "word_home", "背单词目标");
        T.eq(w.get(1).target, "word_search", "搜单词目标");

        T.o("combined / order");
        List<SubjectEntryPolicy.Entry> c = SubjectEntryPolicy.entries(set("formula", "wordbook", "unknown"));
        T.eq(c.size(), 3, "wordbook 2 + formula 1");
        T.eq(c.get(0).label, "背单词", "顺序固定：背单词在前");
        T.eq(c.get(1).label, "搜单词", "顺序固定：搜单词第二");
        T.eq(c.get(2).label, "公式汇总", "顺序固定：公式汇总第三");

        T.o("future features declared");
        T.eq(SubjectEntryPolicy.entries(set("equations")).size(), 1, "equations 入口预留");
        T.eq(SubjectEntryPolicy.entries(set("ptable")).size(), 1, "ptable 入口预留");
        T.eq(SubjectEntryPolicy.entries(set("formula")).size(), 1, "formula 仍是一个");
        System.exit(T.done("SubjectEntryPolicyTest"));
    }
}
