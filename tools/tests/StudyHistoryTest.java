package com.lizard.hsknowledge;
import org.json.JSONObject;
public class StudyHistoryTest {
    public static void main(String[] args) throws Exception {
        JSONObject days = new JSONObject();
        WordStudyScreen.RoundScores r = new WordStudyScreen.RoundScores(false);
        r.record(0, 3, false, 1);
        StudyHistory.record(days, 10, r, 0, false);
        if (StudyHistory.range(days, 10, 1, false).state != 1) throw new AssertionError();
        r.record(0, 5, false, 1); r.record(1, 5, true, 2); r.finished = true; r.elapsed = 5000;
        StudyHistory.record(days, 10, r, 0, false);
        StudyHistory.record(days, 10, r, 0, false);
        StudyHistory.Totals t = StudyHistory.range(days, 16, 7, false);
        if (t.days != 1 || t.state != 2 || t.correct != 1 || t.tested != 2 || t.ms != 5000 || t.fresh != 1 || t.review != 1) throw new AssertionError();
        if (StudyHistory.range(days, 17, 7, false).days != 0) throw new AssertionError();
        JSONObject entry = days.getJSONObject("10").getJSONObject(r.eventId);
        StudyHistory.range(days, 99, 90, true);
        if (!entry.has("rows") || StudyHistory.range(days, 100, 0, true).days != 1 || entry.has("rows")) throw new AssertionError();
        JSONObject legacy = new JSONObject().put("totalMs", 60000);
        if (StudyHistory.describe(StudyHistory.range(legacy, 100, 0, false)).contains("%")) throw new AssertionError("旧累计不推算正确率");
        WordStudyScreen.RoundScores extra = new WordStudyScreen.RoundScores(false);
        extra.record(2, 5, true, 2); extra.finished = true;
        StudyHistory.record(days, 100, extra, 3, false);
        WordStudyScreen.RoundScores brush = new WordStudyScreen.RoundScores(false);
        brush.record(3, 1, false, 2); brush.finished = true;
        StudyHistory.record(days, 100, brush, 0, true);
        t = StudyHistory.range(days, 129, 30, false);
        if (t.days != 1 || t.state != 3 || t.tested != 2 || t.correct != 1) throw new AssertionError("追加和专项同日去重");
        if (StudyHistory.range(days, 130, 30, false).days != 0 || StudyHistory.range(days, 100, 90, false).days != 1
                || StudyHistory.range(days, 100, 0, false).days != 2 || StudyHistory.range(days, 99, 0, false).days != 1) throw new AssertionError("周期边界及未来记录");
        System.out.println("StudyHistoryTest: PASS");
    }
}
