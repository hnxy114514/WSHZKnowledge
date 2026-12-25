package com.lizard.hsknowledge;

import java.util.List;

/** 多下载状态机：最多 3 并发、排队补位、完成后保留状态、失败重试、迟到进度忽略。 */
public final class SubjectDownloadBatchTest {
    public static void main(String[] args) {
        SubjectDownloadBatch b = new SubjectDownloadBatch();
        List<SubjectDownloadBatch.Item> s1 = b.add("a");
        List<SubjectDownloadBatch.Item> s2 = b.add("b");
        List<SubjectDownloadBatch.Item> s3 = b.add("c");
        List<SubjectDownloadBatch.Item> s4 = b.add("d");
        List<SubjectDownloadBatch.Item> s5 = b.add("e");
        T.eq(s1.size(), 1, "a starts");
        T.eq(s2.size(), 1, "b starts");
        T.eq(s3.size(), 1, "c starts");
        T.eq(s4.size(), 0, "d queued at max 3");
        T.eq(s5.size(), 0, "e queued at max 3");
        T.eq(b.count(SubjectDownloadBatch.ACTIVE), 3, "3 active");
        T.eq(b.count(SubjectDownloadBatch.QUEUED), 2, "2 queued");
        T.ok(!b.contains("zzz"), "unknown key");

        T.ok(b.setProgress("a", "下载中", 40), "progress active a");
        T.ok(!b.setProgress("d", "下载中", 40), "progress queued d ignored");
        T.eq(b.get("a").pct, 40, "a pct 40");

        List<SubjectDownloadBatch.Item> next = b.finish("a", true, null);
        T.eq(next.size(), 1, "finishing a starts one queued");
        T.eq(next.get(0).key, "d", "next key is d");
        T.eq(b.get("a").status, SubjectDownloadBatch.DONE, "a DONE kept");
        T.eq(b.count(SubjectDownloadBatch.ACTIVE), 3, "active still 3 after refill");
        T.ok(!b.setProgress("a", "下载中", 99), "late progress on DONE ignored");
        T.eq(b.get("a").pct, 100, "DONE stays at 100");

        List<SubjectDownloadBatch.Item> n2 = b.finish("b", false, "boom");
        T.eq(n2.size(), 1, "failing b starts one queued");
        T.eq(n2.get(0).key, "e", "next key e");
        T.eq(b.get("b").status, SubjectDownloadBatch.FAILED, "b FAILED kept");
        T.eq(b.get("b").error, "boom", "error saved");
        T.ok(b.hasDone(), "has done a");
        T.ok(b.hasActiveOrQueued(), "still active");

        T.eq(b.retry("b").size(), 0, "retry b queued while 3 active");
        T.eq(b.get("b").status, SubjectDownloadBatch.QUEUED, "b queued after retry");
        List<SubjectDownloadBatch.Item> n3 = b.finish("c", true, null);
        T.eq(n3.size(), 1, "finishing c fills a slot");
        T.eq(n3.get(0).key, "b", "retry b takes next slot");
        T.eq(b.get("b").status, SubjectDownloadBatch.ACTIVE, "b active again");
        T.eq(b.count(SubjectDownloadBatch.DONE), 2, "2 done (a,c)");
        T.eq(b.count(SubjectDownloadBatch.FAILED), 0, "no failed left");

        b.clearDone();
        T.ok(b.get("a") == null, "clearDone removes a");
        T.ok(b.get("b") != null, "clearDone keeps b");
        T.eq(b.count(SubjectDownloadBatch.DONE), 0, "no done after clear");
        T.eq(b.count(SubjectDownloadBatch.ACTIVE), 3, "3 active remain");

        SubjectDownloadBatch empty = new SubjectDownloadBatch();
        T.ok(empty.summary().length() == 0, "empty summary empty");
        T.ok(b.summary().contains("下载中"), "summary mentions active");
        System.exit(T.done("SubjectDownloadBatchTest"));
    }
}
