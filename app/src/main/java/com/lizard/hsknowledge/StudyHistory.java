package com.lizard.hsknowledge;

import org.json.JSONObject;
import org.json.JSONException;
import java.util.Iterator;

/** 每本书独立保存。按轮覆盖快照，续背与结算不重复计数。 */
final class StudyHistory {
    private static final String PREFIX = "word_history_v1_";
    static JSONObject load(android.content.SharedPreferences prefs, String book, int today) throws JSONException {
        String prefix = PREFIX + book + ":";
        JSONObject days = new JSONObject();
        for (String date : prefs.getStringSet(prefix, java.util.Collections.<String>emptySet())) {
            String raw = prefs.getString(prefix + date, null);
            if (raw != null) days.put(date, new JSONObject(raw));
        }
        prune(prefs, prefix, today, days);
        return days;
    }
    private static void prune(android.content.SharedPreferences prefs, String prefix, int today, JSONObject days) throws JSONException {
        android.content.SharedPreferences.Editor edit = prefs.edit();
        range(days, today, 0, true);
        for (Iterator<String> it = days.keys(); it.hasNext();) {
            String key = it.next();
            String raw = days.getJSONObject(key).toString();
            if (!raw.equals(prefs.getString(prefix + key, null))) edit.putString(prefix + key, raw);
        }
        edit.apply();
    }
    static void save(MainActivity a, WordStudyScreen.RoundScores scores) {
        if (a.curBook == null || scores.rows.isEmpty()) return;
        String prefix = PREFIX + a.curBook.id + ":";
        int day = a.todayDay();
        String date = String.valueOf(day);
        android.content.SharedPreferences prefs = a.prefs;
        try {
            java.util.Set<String> index = prefs.getStringSet(prefix, java.util.Collections.<String>emptySet());
            android.content.SharedPreferences.Editor edit = prefs.edit();
            if (!index.contains(date)) {
                load(prefs, a.curBook.id, day);
                index = new java.util.HashSet<>(index);
                index.add(date);
                edit.putStringSet(prefix, index);
            }
            JSONObject days = new JSONObject().put(date, new JSONObject(prefs.getString(prefix + date, "{}")));
            record(days, day, scores, a.wMode, a.isBrush());
            edit.putString(prefix + date, days.getJSONObject(date).toString()).apply();
        } catch (JSONException invalid) { a.toast("统计记录异常，已保留原数据"); }
    }
    static final class Totals {
        long fresh, review, ms, correct, tested;
        int days, state;
    }
    static String describe(Totals t) {
        if (t.tested == 0) return "暂无学习记录";
        return "学习 " + t.days + " 天 · 新学 " + t.fresh + " · 复习 " + t.review
                + "\n有效用时 " + t.ms / 60000 + " 分 " + t.ms / 1000 % 60 + " 秒"
                + "\n首次答对率 " + Math.round(100.0 * t.correct / t.tested) + "%（" + t.correct + "/" + t.tested + "）";
    }
    static void record(JSONObject days, int day, WordStudyScreen.RoundScores scores, int mode, boolean brush) throws JSONException {
        if (scores.rows.isEmpty() || day <= 0) return;
        String key = String.valueOf(day);
        JSONObject rounds = days.optJSONObject(key);
        if (rounds == null) days.put(key, rounds = new JSONObject());
        JSONObject old = rounds.optJSONObject(scores.eventId);
        if (old != null && old.optBoolean("finished")) return;
        int fresh = 0, review = 0, correct = 0;
        for (int[] row : scores.rows.values()) {
            if (row[5] == 1) fresh++;
            if (row[5] == 2) review++;
            if (row[0] == 5) correct++;
        }
        int state = !scores.finished || brush ? 1 : mode == 3 ? 3 : mode == 0 ? 2 : 1;
        rounds.put(scores.eventId, new JSONObject().put("finished", scores.finished).put("state", state)
                .put("fresh", fresh).put("review", review).put("ms", scores.elapsed)
                .put("correct", correct).put("tested", scores.rows.size()).put("rows", scores.pack()));
    }
    static Totals range(JSONObject days, int today, int span, boolean prune) {
        Totals t = new Totals();
        for (Iterator<String> it = days.keys(); it.hasNext();) {
            String key = it.next();
            int day;
            try { day = Integer.parseInt(key); } catch (NumberFormatException bad) { continue; }
            JSONObject rounds = days.optJSONObject(key);
            if (rounds == null || day <= 0 || day > today) continue;
            boolean counted = false;
            for (Iterator<String> ids = rounds.keys(); ids.hasNext();) {
                JSONObject r = rounds.optJSONObject(ids.next());
                if (r == null) continue;
                if (prune && today - day >= 90) r.remove("rows");
                if ((span > 0 && today - day >= span) || r.optInt("tested") <= 0) continue;
                if (!counted) { counted = true; t.days++; }
                t.fresh += r.optInt("fresh"); t.review += r.optInt("review");
                t.ms += r.optLong("ms"); t.correct += r.optInt("correct");
                t.tested += r.optInt("tested"); t.state = Math.max(t.state, r.optInt("state"));
            }
        }
        return t;
    }
}
