package com.lizard.hsknowledge;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** WordProgress：字节格式、统计、mergeInto、loadCompat。 */
public final class WordProgressTest {
    public static void main(String[] args) {
        // 格式与字段往返
        byte[] p = WordProgress.alloc(3);
        T.eq(p.length, 24, "alloc 3 words = 24 bytes");
        WordProgress.setInterval(p, 1, 5);
        WordProgress.setDue(p, 1, 1000);
        WordProgress.setReps(p, 1, 3);
        WordProgress.setLapse(p, 1, 2);
        T.eq(WordProgress.interval(p, 1), 5, "interval roundtrip");
        T.eq(WordProgress.due(p, 1), 1000, "due roundtrip");
        T.eq(WordProgress.reps(p, 1), 3, "reps roundtrip");
        T.eq(WordProgress.lapse(p, 1), 2, "lapse roundtrip");
        T.ok(WordProgress.started(p, 1), "started when interval>0");
        T.ok(!WordProgress.started(p, 0), "not started when empty");

        int[] st = WordProgress.stats(p, 3);
        T.arr(st, new int[]{0, 1, 2}, "stats: 1 learning, 2 fresh");
        WordProgress.setInterval(p, 0, 21);
        T.arr(WordProgress.stats(p, 3), new int[]{1, 1, 1}, "interval>=21 = mastered");
        T.eq(WordProgress.learnedCount(p, 3), 2, "learnedCount");
        T.eq(WordProgress.freshCount(p, 3), 1, "freshCount");

        // known
        T.ok(!WordProgress.known(p, 0), "known false by default");
        WordProgress.setKnown(p, 0, true);
        T.ok(WordProgress.known(p, 0), "setKnown true");

        // mergeInto：更推进的一方胜出
        byte[] dst = WordProgress.alloc(1);
        byte[] src = WordProgress.alloc(1);
        WordProgress.setInterval(src, 0, 5);
        WordProgress.setDue(src, 0, 5000);
        WordProgress.setReps(src, 0, 2);
        T.ok(WordProgress.mergeInto(dst, src), "merge into empty -> changed");
        T.eq(WordProgress.interval(dst, 0), 5, "merged interval from src");
        T.eq(WordProgress.due(dst, 0), 5000, "merged due from src");

        // dst 更推进，src 旧 -> 不改（除 known/lapse/sec 规则外均无变化）
        byte[] older = WordProgress.alloc(1);
        WordProgress.setInterval(older, 0, 3);
        WordProgress.setDue(older, 0, 4000);
        WordProgress.setReps(older, 0, 1);
        T.ok(!WordProgress.mergeInto(dst, older), "older src does not override");

        // lapse 取大：src 更旧但忘得多，dst 的 lapse 也要更新
        byte[] forgot = WordProgress.alloc(1);
        WordProgress.setInterval(forgot, 0, 3);
        WordProgress.setLapse(forgot, 0, 2);
        T.ok(WordProgress.mergeInto(dst, forgot), "lapse propagates");
        T.eq(WordProgress.lapse(dst, 0), 2, "lapse takes max");

        // known 合并：一边未学取 OR
        byte[] knull = WordProgress.alloc(1);
        byte[] kset = WordProgress.alloc(1);
        WordProgress.setInterval(kset, 0, 5);
        WordProgress.setKnown(kset, 0, true);
        WordProgress.mergeInto(knull, kset);
        T.eq(WordProgress.getByte(knull, 0, 0), 1, "known OR when one side unlearned");

        // known 合并：两边都学取 AND
        byte[] ka = WordProgress.alloc(1);
        byte[] kb = WordProgress.alloc(1);
        WordProgress.setInterval(ka, 0, 5); WordProgress.setKnown(ka, 0, true);
        WordProgress.setInterval(kb, 0, 5); WordProgress.setKnown(kb, 0, false);
        WordProgress.mergeInto(ka, kb);
        T.eq(WordProgress.getByte(ka, 0, 0), 0, "known AND when both learned");

        // 遗忘次数跨过有符号字节边界，进度更靠前的一侧也要保留较大值
        WordProgress.setLapse(ka, 0, 127);
        WordProgress.setLapse(kb, 0, 128);
        WordProgress.mergeInto(ka, kb);
        T.eq(WordProgress.lapse(ka, 0), 128, "lapse unsigned max");

        // 学习时长取大
        byte[] da = WordProgress.alloc(1);
        byte[] db = WordProgress.alloc(1);
        WordProgress.setInterval(da, 0, 5); WordProgress.setByte(da, 0, 7, 3);
        WordProgress.setInterval(db, 0, 5); WordProgress.setByte(db, 0, 7, 7);
        WordProgress.mergeInto(da, db);
        T.eq(WordProgress.getByte(da, 0, 7), 7, "study seconds takes max");

        // loadCompat：文件短于 buf，只读文件长度
        File f = null;
        try {
            f = File.createTempFile("wp-test", ".prog");
            FileOutputStream out = new FileOutputStream(f);
            byte[] shortBuf = new byte[]{0, 0, 5, 0, 0, 0, 1, 0};
            out.write(shortBuf);
            out.close();
            byte[] buf = new byte[16];
            int n = WordProgress.loadCompat(f, buf);
            T.eq(n, 8, "loadCompat reads file length");
            T.eq(WordProgress.interval(buf, 0), 5, "loadCompat partial value");
            T.eq(WordProgress.getByte(buf, 1, 1), 0, "tail stays zero");
        } catch (IOException e) {
            T.ok(false, "temp file failed: " + e);
        } finally {
            if (f != null) f.delete();
        }

        // statsUsable：未就绪绝不能被读成「未学 0 = 背完了」（2026-12-20 用户截图那个 bug）
        T.o("statsUsable 未就绪判定");
        T.ok(WordProgress.statsUsable(true, true, 3668, true), "全都满足才可用");
        T.ok(!WordProgress.statsUsable(false, true, 3668, true), "索引没加载 → 不可用");
        T.ok(!WordProgress.statsUsable(true, false, 3668, true), "进度没分配 → 不可用");
        T.ok(!WordProgress.statsUsable(true, true, 0, true), "词表是空 → 不可用");
        T.ok(!WordProgress.statsUsable(true, true, 3668, false), "内存里是旧书 → 不可用");
        T.ok(!WordProgress.statsUsable(false, false, 0, false), "全空 → 不可用");
        // 关键对照：未就绪时 stats 的未学数是 0，正是误判来源；因此必须先过 statsUsable
        T.arr(WordProgress.stats(null, 0), new int[]{0, 0, 0}, "stats(null,0) 未学数也是 0（所以要靠 statsUsable 区分）");
        T.arr(WordProgress.stats(WordProgress.alloc(3), 3), new int[]{0, 0, 3}, "新书全未学 = 3");

        System.exit(T.done("WordProgressTest"));
    }
}
