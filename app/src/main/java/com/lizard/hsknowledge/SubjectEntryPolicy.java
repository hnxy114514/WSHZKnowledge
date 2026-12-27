package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * 科目页顶部入口按钮策略（P3-4）：纯逻辑，不依赖 Android，桌面可单测。
 *
 * 输入是科目 subject.features 集合，输出按固定顺序排列的入口规格：
 *   - 哪些 feature 对应按钮、按钮文案、点击后打开哪个屏幕、是否主按钮；
 *   - 图上只认这里定义的 feature，不写死科目 id。
 *
 * 目前支持：wordbook → 背单词 / 搜单词；formula → 公式汇总；后续 equations / ptable 直接加表。
 */
final class SubjectEntryPolicy {
    private SubjectEntryPolicy() {}

    static final class Entry {
        final String feature;
        final String label;
        final String target;    // "word_home" / "word_search" / "formula" / "equations" / "ptable"
        final boolean primary;  // 主按钮 / 次要按钮

        Entry(String feature, String label, String target, boolean primary) {
            this.feature = feature;
            this.label = label;
            this.target = target;
            this.primary = primary;
        }
    }

    private static final Entry[] TABLE = {
        new Entry("wordbook", "背单词", "word_home", true),
        new Entry("wordbook", "搜单词", "word_search", true),
        new Entry("formula", "公式汇总", "formula", true),
        new Entry("equations", "化学方程式", "equations", true),
        new Entry("ptable", "元素周期表", "ptable", true),
    };

    /** 按 feature 表给出入口；同一 feature 可出现多个按钮（如 wordbook 两个）。顺序固定。 */
    static List<Entry> entries(java.util.Set<String> features) {
        List<Entry> out = new ArrayList<Entry>();
        if (features == null || features.isEmpty()) return out;
        for (Entry e : TABLE) {
            if (features.contains(e.feature)) out.add(e);
        }
        return out;
    }

    /** 有没有任何入口（决定入口栏显隐）。 */
    static boolean hasAny(java.util.Set<String> features) {
        return !entries(features).isEmpty();
    }
}
