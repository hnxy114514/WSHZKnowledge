package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/**
 * 今日学习队列：纯逻辑，不依赖 Android，桌面可单测。
 *
 * 规则（与原 buildWordQueue 一致）：
 *  - 从没学过的词（interval==0 且 reps==0）进新词；
 *  - 有档位且到期日 <= today 的进复习；
 *  - 复习按到期日升序、同一天按 lapse 降序；
 *  - 每天最多复习「复习上限 - 今天已复习」，其余顺延；
 *  - 新词按配额取前 N 个；mode 3（长按继续）不扣配额。
 *
 * 刷词（反复错的词 / 今天不认识的 / 今天新学的 / 今天复习的）不走 mode，
 * 统一走 fromIds()：调用方把词号清单算好传进来。
 */
final class ReviewQueue {
    private ReviewQueue() {}

    static final class Plan {
        final int[] due;        // 复习词下标（已排序、已截断）
        final int[] fresh;      // 新词下标（按词序取前 quota 个）
        final int reviewTotal;  // 今天计划复习数（用于「复习 10/20」），fromIds 时为 0

        Plan(int[] due, int[] fresh, int reviewTotal) {
            this.due = due;
            this.fresh = fresh;
            this.reviewTotal = reviewTotal;
        }
    }

    /** 学习队列：mode 0 混合 / 1 只复习 / 3 追加轮。 */
    static Plan build(byte[] prog, int n, int today, int mode,
                      int dailyReview, int dailyNew, int reviewDone, int newDone) {
        return build(prog, n, today, mode, dailyReview, dailyNew, reviewDone, newDone, new java.util.BitSet());
    }
    static Plan build(byte[] prog, int n, int today, int mode,
                      int dailyReview, int dailyNew, int reviewDone, int newDone, java.util.BitSet skipped) {
        final byte[] p = prog;
        ArrayList<Integer> due = new ArrayList<Integer>();
        ArrayList<Integer> fresh = new ArrayList<Integer>();

        for (int i = 0; i < n; i++) {
            if (skipped.get(i)) continue;
            int interval = WordProgress.interval(p, i);
            int reps = WordProgress.reps(p, i);
            if (interval == 0 && reps == 0) fresh.add(i);
            else if (WordProgress.due(p, i) <= today) due.add(i);
        }

        Collections.sort(due, new Comparator<Integer>() {
            public int compare(Integer x, Integer y) {
                int da = WordProgress.due(p, x), db = WordProgress.due(p, y);
                if (da != db) return da - db;
                return WordProgress.lapse(p, y) - WordProgress.lapse(p, x);
            }
        });

        if (mode == 3) {
            // 追加轮优先到期复习，再以新词补满。
            // 不碰今天不该复习的词，所以各词的间隔曲线 / 21 天「已掌握」判定不受影响。
            int roundSize = Math.max(1, dailyNew);
            int takeDue = Math.min(roundSize, due.size());
            ArrayList<Integer> dueTake = new ArrayList<Integer>(due.subList(0, takeDue));
            int takeFresh = Math.min(roundSize - takeDue, fresh.size());
            ArrayList<Integer> freshTake = new ArrayList<Integer>(fresh.subList(0, takeFresh));
            return new Plan(toArray(dueTake), toArray(freshTake), 0);
        }

        int reviewLeft = Math.max(0, dailyReview - reviewDone);
        int reviewTotal = reviewDone + Math.min(reviewLeft, due.size());
        if (reviewLeft < due.size()) {
            due = new ArrayList<Integer>(due.subList(0, reviewLeft));
        }

        int quotaLeft = (mode == 3) ? dailyNew : Math.max(0, dailyNew - newDone);
        int take = (mode == 0 || mode == 3) ? Math.min(quotaLeft, fresh.size()) : 0;
        ArrayList<Integer> freshTake = new ArrayList<Integer>(fresh.subList(0, take));
        return new Plan(toArray(due), toArray(freshTake), reviewTotal);
    }

    /** 刷词队列：按调用方给的词号清单组队列。去重、滤越界、保持顺序；
     *  不排序、不截断、不计复习计划。清单来源（反复错的 / 今天的某份清单）由调用方决定。 */
    static Plan fromIds(byte[] prog, int n, int[] ids) {
        ArrayList<Integer> list = new ArrayList<Integer>();
        if (ids != null) {
            for (int k = 0; k < ids.length; k++) {
                int i = ids[k];
                if (i >= 0 && i < n && !list.contains(i)) list.add(i);
            }
        }
        return new Plan(toArray(list), new int[0], 0);
    }

    private static int[] toArray(ArrayList<Integer> list) {
        int[] a = new int[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return a;
    }
}
