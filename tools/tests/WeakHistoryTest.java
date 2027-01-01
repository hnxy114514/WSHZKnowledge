package com.lizard.hsknowledge;

public class WeakHistoryTest {
    public static void main(String[] args) {
        WeakHistory h = new WeakHistory();
        h.record(1, 3); h.record(1, 5);
        if (h.weakToday(1) != 3) throw new AssertionError("仅模糊");
        h.record(1, 1); h.record(1, 3);
        if (h.weakToday(1) != 1 || h.acrossDays()) throw new AssertionError("同日去重");
        h.record(3, 3);
        if (!h.acrossDays() || h.weakToday(4) != 0) throw new AssertionError("跨日");
        h.record(4, 5); h.record(4, 5); h.record(7, 5);
        if (h.consolidated()) throw new AssertionError("重复评分");
        h.record(9, 5);
        if (!h.consolidated() || h.acrossDays()) throw new AssertionError("三个学习日");
        h.record(9, 1);
        if (!h.acrossDays() || h.weakDays != 3) throw new AssertionError("再次遗忘");
        h = WeakHistory.decode(h.encode());
        if (h.weakToday(9) != 1 || !h.acrossDays()) throw new AssertionError("恢复历史");
        h.record(10, 5); h = WeakHistory.decode(h.encode());
        h.record(10, 5);
        if (h.correctDays != 1) throw new AssertionError("恢复后同日去重");
        if (WeakHistory.decode(null).weakDays != 0 || WeakHistory.decode("x:1:1:3:0") != null
                || WeakHistory.decode("2:3:1:3:0") != null) throw new AssertionError("旧版与异常记录");
        if (WeakHistory.key("A", 1).equals(WeakHistory.key("B", 1))) throw new AssertionError("串书");
        WeakHistory.Groups groups = new WeakHistory.Groups();
        groups.add(1, h, 10, false, true);
        groups.add(2, null, 10, true, true);
        h.record(10, 3); groups.add(3, h, 10, true, false);
        if (groups.all.size() != 3 || groups.across.size() != 2 || groups.repeated.size() != 2
                || !groups.legacy.contains(2) || !groups.fuzzy.contains(3)) throw new AssertionError("分组与旧数据");
        if (WeakHistory.sample(groups.all, 2).size() != 2 || WeakHistory.sample(groups.all, 20).size() != 3
                || !WeakHistory.sample(groups.all, 0).isEmpty() || groups.all.size() != 3) throw new AssertionError("抽样边界");
        System.out.println("WeakHistoryTest: PASS");
    }
}
