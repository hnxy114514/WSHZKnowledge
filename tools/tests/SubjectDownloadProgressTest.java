package com.lizard.hsknowledge;

import java.util.Arrays;
import java.util.List;

/** 自动更新总体进度：按包大小加权、20% 里程碑、安装回退不重复、失败重试。 */
public final class SubjectDownloadProgressTest {
    public static void main(String[] args) {
        SubjectDownloadBatch b = new SubjectDownloadBatch();
        SubjectDownloadProgress p = new SubjectDownloadProgress();
        T.eq(p.percent(b), 0, "empty batch 0");
        p.addTarget("a", 100);
        p.addTarget("b", 300);
        T.eq(p.targetCount(), 2, "target count");
        T.eq(p.percent(b), 0, "not started 0");
        b.add("a");
        b.add("b");
        T.eq(p.percent(b), 0, "queued/active 0");
        b.setProgress("a", "下载中", 50);
        b.setProgress("b", "下载中", 50);
        T.eq(p.percent(b), 50, "weighted overall 50");
        T.eq(p.takeMilestones(b), Arrays.asList(20, 40), "crossed 20/40");
        T.eq(p.takeMilestones(b), Arrays.asList(), "no duplicate 20/40");

        // 下载完进入校验/解压会把单科 pct 重置为 0；总体不能倒退，也不能重报旧档。
        b.setProgress("a", "校验中", 0);
        T.eq(p.percent(b), 50, "install reset keeps high water");
        T.eq(p.takeMilestones(b), Arrays.asList(), "install reset no repeat");

        b.setProgress("a", "下载中", 100);
        b.setProgress("b", "下载中", 100);
        T.eq(p.percent(b), 95, "active download caps at 95 until DONE");
        T.eq(p.takeMilestones(b), Arrays.asList(60, 80), "jump to 95 emits 60/80");
        T.eq(p.takeMilestones(b), Arrays.asList(), "100 waits for DONE");
        b.finish("a", true, null);
        T.eq(p.percent(b), 96, "one DONE one active");
        T.eq(p.takeMilestones(b), Arrays.asList(), "still no 100");
        b.finish("b", true, null);
        T.eq(p.percent(b), 100, "all DONE 100");
        T.eq(p.takeMilestones(b), Arrays.asList(100), "100 after all DONE");
        T.eq(p.takeMilestones(b), Arrays.asList(), "100 once");

        SubjectDownloadBatch c = new SubjectDownloadBatch();
        SubjectDownloadProgress q = new SubjectDownloadProgress();
        q.addTarget("x", 10);
        c.add("x");
        c.setProgress("x", "下载中", 80);
        T.eq(q.percent(c), 80, "single 80");
        T.eq(q.takeMilestones(c), Arrays.asList(20, 40, 60, 80), "all four milestones");
        c.finish("x", false, "boom");
        T.eq(q.percent(c), 0, "failed contributes 0");
        T.eq(q.takeMilestones(c), Arrays.asList(), "failure does not repeat");
        c.retry("x");
        c.setProgress("x", "下载中", 30);
        T.eq(q.percent(c), 30, "retry restarts at 30");
        T.eq(q.takeMilestones(c), Arrays.asList(), "retry does not repeat old milestones");
        c.finish("x", true, null);
        T.eq(q.percent(c), 100, "retry DONE 100");
        T.eq(q.takeMilestones(c), Arrays.asList(100), "only 100 remains");

        SubjectDownloadBatch d = new SubjectDownloadBatch();
        SubjectDownloadProgress r = new SubjectDownloadProgress();
        r.addTarget("z", 0);
        T.eq(r.targetCount(), 1, "zero size still tracked");
        T.eq(r.percent(d), 0, "missing target 0");
        SubjectDownloadBatch e = new SubjectDownloadBatch();
        e.add("y");
        e.setProgress("y", "下载中", 100);
        SubjectDownloadProgress s = new SubjectDownloadProgress();
        s.addTarget("y", 1);
        T.eq(s.percent(e), 95, "single active at 95");
        T.eq(s.takeMilestones(e), Arrays.asList(20, 40, 60, 80), "a jump queues all crossed levels");
        T.eq(s.notifiedPercent(), 80, "notified high water");
        System.exit(T.done("SubjectDownloadProgressTest"));
    }
}
