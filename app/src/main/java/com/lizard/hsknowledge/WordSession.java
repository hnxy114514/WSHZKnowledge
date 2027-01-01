package com.lizard.hsknowledge;

import org.json.JSONObject;

/** 会话（「背到哪了」）的协议判定，集中在这里。
 *
 *  以前 active/ts/mode 的判定散在 buildSessionJson 和 applySession 里，
 *  两边各写一份条件，改一处忘另一处就会出现「空会话盖掉手表进度」这种 bug。
 */
final class WordSession {

    private WordSession() { }
    private static final String LEGACY = "word_round_state";
    static String key(String book) { return LEGACY + ":" + book; }
    static String legacyBook(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        try { return new JSONObject(raw).optString("book", ""); }
        catch (org.json.JSONException bad) { return ""; }
    }
    static String local(MainActivity a) {
        if (a.curBook == null) return "";
        String id = a.curBook.id;
        String raw = a.prefs.getString(LEGACY, null);
        if (!id.isEmpty() && id.equals(legacyBook(raw))) {
            android.content.SharedPreferences.Editor edit = a.prefs.edit().remove(LEGACY);
            if (!a.prefs.contains(key(id))) edit.putString(key(id), raw);
            edit.apply();
        }
        return a.prefs.getString(key(id), "");
    }
    static void clear(android.content.SharedPreferences prefs, String book) {
        android.content.SharedPreferences.Editor edit = prefs.edit().remove(key(book));
        if (book.equals(legacyBook(prefs.getString(LEGACY, null)))) edit.remove(LEGACY);
        edit.apply();
    }

    static boolean matches(int saved, int requested) {
        return (saved == -1 ? 0 : saved) == requested && (requested == 0 || requested == 1 || requested == 3);
    }

    static int remaining(int length, int pos, int stage, int main, int due, int retry, int round) {
        if (pos < 0 || pos >= length) return 0;
        return length - pos + (stage == 0 ? Math.max(0, main - Math.max(0, due)) : 0)
                + (round < 3 ? Math.max(0, retry) : 0);
    }

    static int[] pending(String raw, String book, int today) {
        if (raw.isEmpty() || book.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject(raw);
            int mode = o.optInt("mode", 0);
            if (!matches(mode, mode) || !sameDay(o, today) || !book.equals(o.optString("book"))
                    || !o.optString("brush").isEmpty()) return null;
            int pos = o.optInt("pos", -1);
            if (pos == 0 && (o.optJSONArray("counted") == null || o.optJSONArray("counted").length() == 0)) return null;
            int n = remaining(o.getJSONArray("queue").length(), pos, o.optInt("stage"),
                    o.getJSONArray("main").length(), o.optInt("due"), o.optInt("retryN"), o.optInt("round", 1));
            return n > 0 ? new int[]{mode, n} : null;
        } catch (org.json.JSONException invalid) { return null; }
    }

    /** 会话超过两天就过期：旧设备残留的会话不该把现在正在背的盖掉。 */
    static final long EXPIRE_MS = 2L * 86400000L;

    /** 有没有真实进度：队列没走完，并且已经推进过或背过词。
     *  点开学习页没背就退，队列虽然没走完，也不能算「进行中」。 */
    static boolean active(int[] queue, int pos, boolean countedOrDone) {
        return queue != null && pos < queue.length && (pos > 0 || countedOrDone);
    }

    static boolean expired(long ts) {
        return ts > 0 && System.currentTimeMillis() - ts > EXPIRE_MS;
    }

    static int mode(JSONObject o) {
        return o == null ? -1 : o.optInt("mode", -1);
    }

    static long ts(JSONObject o) {
        return o == null ? 0 : o.optLong("ts", 0);
    }

    /** 会话是不是「今天」的。跨天不续背：昨天的轮今天从新的一轮开始。
     *  新会话带 day 字段；旧会话没有 day，按 ts 换算成本地日号兜底。 */
    static boolean sameDay(JSONObject o, int today) {
        if (o == null) return false;
        int d = o.optInt("day", 0);
        if (d > 0) return d == today;
        long t = ts(o);
        if (t <= 0) return false;
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        return (int) ((t + tz.getOffset(t)) / 86400000L) == today;
    }
}
