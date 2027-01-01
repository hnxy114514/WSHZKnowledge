package com.lizard.hsknowledge;

import com.lizard.hsknowledge.WordStudyScreen.RoundScores;
import org.json.JSONArray;

public final class WordRoundTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
    public static void main(String[] args) throws Exception {
        WordStudyScreen.Drill drill = new WordStudyScreen.Drill(java.util.Arrays.asList(2,2,3,4,5));
        check(drill.ids.size() == 4 && drill.advance(2, 3) && !drill.advance(2, 1), "薄弱去重与防重复评分");
        check(drill.advance(3, 1) && drill.advance(4, 5) && drill.advance(5, 0), "巩固自评与缺词跳过");
        check(drill.skipped == 1 && drill.retry.equals(java.util.Arrays.asList(2,3)) && !drill.advance(5, 5), "仅重练模糊与不认识");
        java.util.Calendar date = new java.util.GregorianCalendar(2026, 11, 31);
        check(WordHomeScreen.bookProgress(0, 0, 10, 0, date).equals("词书暂无单词"), "空词书");
        check(!WordHomeScreen.bookProgress(10, 10, 0, 0, date).contains("预计"), "零计划不预测");
        check(WordHomeScreen.bookProgress(10, 0, 0, 0, date).contains("100%\n新词已学完"), "全书完成");
        check(WordHomeScreen.bookProgress(10, 10, 10, 0, date).contains("2026-12-31"), "当日学完");
        check(WordHomeScreen.bookProgress(20, 8, 10, 3, date).contains("2027-01-01"), "扣当日已用名额");
        check(WordHomeScreen.bookProgress(20, 11, 10, 10, date).contains("2027-01-02"), "跨年向上取整");
        check(date.get(java.util.Calendar.YEAR) == 2026, "不修改调用方日期");
        org.json.JSONObject pending = new org.json.JSONObject("{day:8,book:'A',mode:3,queue:[0,1],main:[0,1,2],pos:1,due:2,retryN:1}");
        check(java.util.Arrays.equals(WordSession.pending(pending.toString(), "A", 8), new int[]{3,3}), "追加续背含新学和重试");
        check(WordSession.pending(pending.toString(), "B", 8) == null, "换书不接");
        check(WordSession.pending(pending.toString(), "A", 9) == null, "跨天不接");
        check(WordSession.pending(pending.put("brush", "miss").toString(), "A", 8) == null, "专项不占主按钮");
        check(!WordSession.matches(0, 1) && !WordSession.matches(1, 3) && WordSession.matches(1, 1), "模式隔离");
        check(WordSession.remaining(3, 1, 1, 9, 4, 1, 3) == 2, "末轮不加重试");
        check(!WordStudyScreen.hasProgress(0, 0), "误点追加不算开轮");
        check(WordStudyScreen.hasProgress(0, 2), "切阶段后保留续背");
        check(WordStudyScreen.hasProgress(1, 0), "旧会话按位置续背");
        check(!WordStudyScreen.hasProgress(-1, 1), "非法位置");
        RoundScores r = new RoundScores(false);
        WordStudyScreen.PendingRating ticket = new WordStudyScreen.PendingRating(r, 1, 10, 2, "A");
        check(ticket.take(r, 1, 10, 2, "A") && !ticket.take(r, 1, 10, 2, "A"), "末题只结算一次");
        ticket = new WordStudyScreen.PendingRating(r, 1, 10, 2, "A");
        ticket.resolved = true;
        check(!ticket.take(r, 1, 10, 2, "A") && r.rows.isEmpty(), "撤销后延迟提交无效");
        check(!new WordStudyScreen.PendingRating(r, 1, 10, 2, "A").take(r, 1, 11, 2, "A"), "跨天拒绝提交");
        check(!new WordStudyScreen.PendingRating(r, 1, 10, 2, "A").take(r, 1, 10, 2, "B"), "切书拒绝提交");
        check(!new WordStudyScreen.PendingRating(r, 1, 10, 2, "A").take(new RoundScores(false), 1, 10, 2, "A"), "换轮拒绝提交");
        StringBuilder empty = new StringBuilder();
        r.appendTo(empty);
        check(empty.indexOf("暂无") >= 0 && empty.indexOf("%") < 0, "无评分");
        r.tick(0, true); r.tick(90000, true);
        check(r.elapsed == 60000, "空闲上限");
        r.tick(91000, false); r.tick(92000, false);
        r.tick(200000, true); r.tick(202000, false);
        check(r.elapsed == 63000, "重复暂停与后台恢复");
        r.record(0, 1, false, RoundScores.NEW);
        r.record(0, 3, false, RoundScores.UNKNOWN);
        r.record(0, 5, true, RoundScores.REVIEW);
        r.record(1, 5, false, RoundScores.NEW); r.record(2, 5, true, RoundScores.REVIEW);
        RoundScores restored = RoundScores.unpack(new JSONArray(r.pack().toString()), 3);
        check(!restored.partial && restored.last == -1, "恢复不继承时钟原点");
        check(restored.rows.get(0)[5] == RoundScores.NEW, "重答保留新学分类");
        check(restored.rows.get(2)[5] == RoundScores.REVIEW, "复习分类恢复");
        check(WordStudyScreen.filtered(restored, 0).equals(java.util.Arrays.asList(0, 1, 2)), "全部按首次作答排序");
        check(WordStudyScreen.filtered(restored, 1).equals(java.util.Arrays.asList(0, 1)), "新学筛选");
        check(WordStudyScreen.filtered(restored, 2).equals(java.util.Arrays.asList(2)), "复习筛选");
        check(WordStudyScreen.filtered(restored, 3).equals(java.util.Arrays.asList(0)), "最终正确仍列入薄弱");
        RoundScores old = RoundScores.unpack(new JSONArray("[false,[0,1,5,1,2,0]]"), 1);
        check(old.rows.get(0)[5] == RoundScores.UNKNOWN && old.rows.get(0)[3] == 2, "旧评分不猜分类");
        StringBuilder out = new StringBuilder();
        restored.appendTo(out);
        for (String text : new String[]{"首次自评认识 1/2", "选择题首次答对 1/1",
                "最终通过率 100%", "薄弱词 1 个", "加练 2 次"})
            check(out.indexOf(text) >= 0, text);
        check(RoundScores.unpack(null, 3).partial, "旧会话");
        check(RoundScores.unpack(r.pack(), 2).partial, "词书越界");
        JSONArray dup = r.pack(); dup.put(dup.getJSONArray(1));
        check(RoundScores.unpack(dup, 4).partial, "重复索引");
        org.json.JSONObject first = WordStudyScreen.settle(null, "A", 10, r);
        check(first.getLong("todayMs") == 63000 && first.getInt("words") == 3, "首轮去重累计");
        String before = first.toString();
        for (int i = 0; i < 2; i++) {
            RoundScores view = WordStudyScreen.readSummary(first, "A", 3);
            check(view.finished && view.elapsed == 63000 && view.rows.size() == 3, "总结恢复");
            view.rows.clear();
        }
        check(first.toString().equals(before), "回看不改原统计");
        check(WordStudyScreen.readSummary(first, "B", 3) == null, "拒绝串书回看");
        check(WordStudyScreen.readSummary(first, "A", 2) == null, "拒绝越界回看");
        restored.eventId = r.eventId;
        check(WordStudyScreen.settle(first, "A", 10, restored) == first, "恢复后重复结算");
        RoundScores second = new RoundScores(false);
        check(WordStudyScreen.settle(first, "A", 10, second) == null, "空轮不生成总结");
        second.record(1, 3, false, RoundScores.REVIEW);
        second.elapsed = 1000;
        org.json.JSONObject same = WordStudyScreen.settle(first, "A", 10, second);
        check(same.getLong("todayMs") == 64000, "当日追加");
        StringBuilder times = new StringBuilder();
        WordStudyScreen.appendTimes(times, same);
        check(times.indexOf("平均每词 16.0 秒") >= 0, "按各轮去重词次加权");
        org.json.JSONObject later = WordStudyScreen.settle(first, "A", 11, second);
        check(later.getLong("todayMs") == 1000 && later.getLong("totalMs") == 64000, "跨日");
        check(WordStudyScreen.settle(first, "B", 10, second).getLong("totalMs") == 1000, "词书隔离");
        System.out.println("WordRoundTest: PASS");
    }
}
