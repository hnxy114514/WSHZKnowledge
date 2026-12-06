package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * 快速测试的结果历史（只存内存，最多 10 次）。规范见 docs/测试页规范与计划.md。
 * 不做持久化：重启后丢失可接受；要落盘时在这里加 prefs 序列化即可。
 */
final class TestHistory {
    static final int MAX = 10;

    static final class Record {
        final String time;
        final int total, failed;
        final long costMs;
        final List<String> lines;

        Record(String time, int total, int failed, long costMs, List<String> lines) {
            this.time = time;
            this.total = total;
            this.failed = failed;
            this.costMs = costMs;
            this.lines = lines;
        }
    }

    private static final TestHistory INSTANCE = new TestHistory();
    private final List<Record> list = new ArrayList<Record>();

    static TestHistory get() { return INSTANCE; }

    void add(Record r) {
        list.add(0, r);
        while (list.size() > MAX) list.remove(list.size() - 1);
    }

    Record last() { return list.isEmpty() ? null : list.get(0); }

    void clear() { list.clear(); }

    List<Record> all() { return list; }
}
