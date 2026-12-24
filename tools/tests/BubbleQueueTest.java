package com.lizard.hsknowledge;

/** 气泡队列：>=5 1 秒、<=4 3 秒；最多 10，第 11 条砍当前头。 */
public final class BubbleQueueTest {
    public static void main(String[] args) {
        BubbleQueue q = new BubbleQueue();
        T.eq(q.size(), 0, "empty");
        T.ok(!q.add("a"), "add a no overflow");
        T.eq(q.current(), "a", "a is current");
        T.eq(q.currentDurationMs(), 3000L, "1 item = 3s");
        T.ok(!q.add("b"), "add b");
        T.ok(!q.add("c"), "add c");
        T.ok(!q.add("d"), "add d");
        T.eq(q.size(), 4, "4 items");
        T.ok(!q.add("e"), "add e -> 5");
        T.eq(q.size(), 5, "5 items");
        T.eq(q.currentDurationMs(), 1000L, ">=5 means 1s for the current");
        T.eq(BubbleQueue.durationForCount(4), 3000L, "4 count = 3s");
        T.eq(BubbleQueue.durationForCount(5), 1000L, "5 count = 1s");
        q.removeCurrent();
        T.eq(q.size(), 4, "remove current -> 4");
        T.eq(q.currentDurationMs(), 3000L, "back to 3s at 4");
        // 填到 10 条（当前 4 条已剩，再补 6）
        for (int i = 0; i < 6; i++) T.ok(!q.add("x" + i), "add to 10 without overflow " + i);
        T.eq(q.size(), 10, "max 10");
        T.eq(q.currentDurationMs(), 1000L, "10 is 1s");
        T.eq(q.current(), "b", "head is oldest after previous remove");

        BubbleQueue full = new BubbleQueue();
        for (int i = 0; i < 10; i++) full.add("m" + i);
        T.eq(full.size(), 10, "fill 10");
        T.eq(full.current(), "m0", "head m0 before 11th");
        T.ok(full.add("m10"), "11th returns overflow/preempt");
        T.eq(full.size(), 10, "still max 10 after 11th");
        T.eq(full.current(), "m1", "current advances to next (m0 cut)");
        T.eq(full.currentDurationMs(), 1000L, "10 -> 1s continues");
        // 新提示不丢：接下来 9 次 remove 后最后应是 m10
        for (int i = 0; i < 9; i++) full.removeCurrent();
        T.eq(full.current(), "m10", "new 11th was kept at tail");
        full.removeCurrent();
        T.ok(full.isEmpty(), "drained");

        BubbleQueue empty = new BubbleQueue();
        empty.add("x");
        T.ok(!empty.add(""), "empty ignored? docs: not counted");
        T.eq(empty.size(), 1, "empty message not queued");
        System.exit(T.done("BubbleQueueTest"));
    }
}
