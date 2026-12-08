package com.lizard.hsknowledge;

/** ReviewQueue：新词/到期/排序/截断/mode2/mode3/mode4。 */
public final class ReviewQueueTest {
    private static final int TODAY = 30000;

    private static byte[] prog() {
        byte[] p = WordProgress.alloc(10);
        // 3,4,5 到期今天；9 到期今天且 lapse 3（应排最前）
        for (int i = 3; i <= 5; i++) { WordProgress.setInterval(p, i, 2); WordProgress.setDue(p, i, TODAY - 1); WordProgress.setReps(p, i, 1); }
        WordProgress.setInterval(p, 9, 1); WordProgress.setDue(p, 9, TODAY - 1); WordProgress.setReps(p, 9, 1); WordProgress.setLapse(p, 9, 3);
        // 6 明天到期，不该进今天
        WordProgress.setInterval(p, 6, 2); WordProgress.setDue(p, 6, TODAY + 1); WordProgress.setReps(p, 6, 1);
        // 7 已掌握（间隔 30）
        WordProgress.setInterval(p, 7, 30); WordProgress.setDue(p, 7, TODAY + 20); WordProgress.setReps(p, 7, 6);
        // 8 已学但还没到期
        WordProgress.setInterval(p, 8, 5); WordProgress.setDue(p, 8, TODAY + 10); WordProgress.setReps(p, 8, 1);
        // 0,1,2 新词
        return p;
    }

    public static void main(String[] args) {
        byte[] p = prog();

        ReviewQueue.Plan plan = ReviewQueue.build(p, 10, TODAY, 0, 50, 10, 0, 0);
        T.arr(plan.due, new int[]{9, 3, 4, 5}, "due sorted by due asc then lapse desc");
        T.arr(plan.fresh, new int[]{0, 1, 2}, "fresh words in order");
        T.eq(plan.reviewTotal, 4, "reviewTotal = today's plan");

        ReviewQueue.Plan capped = ReviewQueue.build(p, 10, TODAY, 0, 2, 10, 0, 0);
        T.arr(capped.due, new int[]{9, 3}, "cap 2 keeps top 2 due");
        T.eq(capped.reviewTotal, 2, "cap 2 reviewTotal");

        ReviewQueue.Plan done = ReviewQueue.build(p, 10, TODAY, 0, 50, 10, 3, 4);
        T.arr(done.due, new int[]{9, 3, 4, 5}, "reviewDone only reduces cap, queue not skipped");
        T.eq(done.reviewTotal, 7, "reviewDone 3 + 4 due");
        T.arr(done.fresh, new int[]{0, 1, 2}, "quota left 6, take all 3 fresh");

        ReviewQueue.Plan zero = ReviewQueue.build(p, 10, TODAY, 0, 50, 10, 0, 4);
        T.eq(zero.fresh.length, 3, "newDone 4 leaves quota 6, all 3 taken");

        ReviewQueue.Plan mode2 = ReviewQueue.build(p, 10, TODAY, 2, 50, 10, 0, 0);
        T.arr(mode2.due, new int[]{9}, "mode2 only lapse>=2");
        T.eq(mode2.reviewTotal, 0, "mode2 no review plan");

        // mode 4：今天的清单（去重、丢越界/负数，保持清单顺序，不排序）
        ReviewQueue.Plan mode4 = ReviewQueue.build(p, 10, TODAY, 4, 50, 10, 0, 0,
                new int[]{5, 3, 5, 99, -1});
        T.arr(mode4.due, new int[]{5, 3}, "mode4 uses today's miss list, dedup + drop invalid");
        T.eq(mode4.reviewTotal, 0, "mode4 no review plan");
        T.eq(mode4.fresh.length, 0, "mode4 no fresh words");

        ReviewQueue.Plan mode4empty = ReviewQueue.build(p, 10, TODAY, 4, 50, 10, 0, 0);
        T.eq(mode4empty.due.length, 0, "mode4 with null miss list = empty queue");

        ReviewQueue.Plan mode3 = ReviewQueue.build(p, 10, TODAY, 3, 50, 10, 0, 99);
        T.arr(mode3.due, new int[]{9, 3, 4, 5}, "mode3 extra round: due first, ignores 50 cap");
        T.arr(mode3.fresh, new int[]{0, 1, 2}, "mode3 fresh breaks quota to fill round");

        ReviewQueue.Plan extra = ReviewQueue.build(p, 10, TODAY, 3, 50, 4, 0, 99);
        T.arr(extra.due, new int[]{9, 3, 4, 5}, "mode3 round size 4: due fills first");
        T.eq(extra.fresh.length, 0, "mode3 round full with due");

        ReviewQueue.Plan extra2 = ReviewQueue.build(p, 10, TODAY, 3, 50, 10, 0, 99);
        T.eq(extra2.due.length + extra2.fresh.length, 7, "mode3 total capped by available words");

        System.exit(T.done("ReviewQueueTest"));
    }
}
