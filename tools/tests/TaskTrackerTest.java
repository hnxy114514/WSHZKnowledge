package com.lizard.hsknowledge;

import java.util.List;

/** W7：可取消后台任务追踪器；四条关键链路（下载/更新/云同步/自定义导入）的生命周期与失败记录。 */
final class TaskTrackerTest {
    public static void main(String[] args) { run(); }

    static void run() {
        try {
            T.o("TaskTracker 取消与页面销毁");
            TaskTracker tr = new TaskTracker();
            TaskTracker.Token dl = tr.start("download-subject");
            TaskTracker.Token up = tr.start("app-update");
            TaskTracker.Token ws = tr.start("word-sync");
            TaskTracker.Token ci = tr.start("custom-import");
            T.eq(tr.activeCount(), 4, "四个活动任务");
            T.ok(!tr.isCancelled(dl) && !tr.isCancelled(up) && !tr.isCancelled(ws) && !tr.isCancelled(ci), "初始都未取消");
            tr.finish(dl);
            T.eq(tr.activeCount(), 3, "finish 移除活动项");
            T.ok(!tr.isDisposed(), "未销毁");
            tr.cancelAll();
            T.ok(tr.isDisposed(), "cancelAll 标记已销毁");
            T.ok(tr.isCancelled(up) && tr.isCancelled(ws) && tr.isCancelled(ci), "活动任务全部取消");
            T.ok(tr.isCancelled(dl), "已结束的旧令牌在销毁后也视为取消");
            T.eq(tr.activeCount(), 0, "取消后无活动任务");
            TaskTracker.Token late = tr.start("late-task");
            T.ok(late.isCancelled(), "销毁后新任务立即取消");
            T.eq(tr.activeCount(), 0, "销毁后新任务不进活动表");
            tr.finish(late);

            T.o("四条链路失败记录带模块/上下文/来源");
            TaskTracker tr2 = new TaskTracker();
            tr2.recordFailure("download", "subject-pack", new RuntimeException("sha mismatch"));
            tr2.recordFailure("app-update", "apk-download", new IllegalStateException("timeout"));
            tr2.recordFailure("word-sync", "webdav-push", new Exception("502"));
            tr2.recordFailure("custom-import", "zip-validate", new Exception("bad zip"));
            List<String> fs = tr2.failures();
            T.eq(fs.size(), 4, "记录四条失败");
            T.ok(fs.get(0).contains("[download]") && fs.get(0).contains("subject-pack") && fs.get(0).contains("sha mismatch"), "下载失败带来源");
            T.ok(fs.get(1).contains("[app-update]") && fs.get(1).contains("apk-download") && fs.get(1).contains("timeout"), "更新失败带来源");
            T.ok(fs.get(2).contains("[word-sync]") && fs.get(2).contains("webdav-push") && fs.get(2).contains("502"), "云同步失败带来源");
            T.ok(fs.get(3).contains("[custom-import]") && fs.get(3).contains("zip-validate") && fs.get(3).contains("bad zip"), "自定义导入失败带来源");
            T.eq(TaskTracker.describe("m", "c", new RuntimeException("boom")), "[m] c -> RuntimeException: boom", "describe 格式");
            T.ok(TaskTracker.describe("m", "c", null).contains("unknown"), "空异常也有说明");
            for (int i = 0; i < 25; i++) tr2.recordFailure("download", "retry-" + i, new Exception("e" + i));
            T.eq(tr2.failures().size(), 20, "失败记录只保留最近 20 条");
            T.ok(tr2.failures().get(19).contains("retry-24"), "保留的是最新失败");
            tr2.clearFailures();
            T.eq(tr2.failures().size(), 0, "clearFailures 清空");

            T.o("任务结束不误伤其它任务");
            TaskTracker tr3 = new TaskTracker();
            TaskTracker.Token a = tr3.start("a");
            TaskTracker.Token b = tr3.start("b");
            tr3.finish(a);
            T.ok(!tr3.isCancelled(b) && tr3.activeCount() == 1, "finish a 不影响 b");
            T.eq(a.tag(), "a", "tag 保留");
            tr3.cancelAll();
            T.ok(tr3.isCancelled(b), "销毁后 b 取消");
        } catch (Exception e) {
            T.ok(false, "异常: " + e);
        }
        System.exit(T.done("TaskTrackerTest"));
    }
}
