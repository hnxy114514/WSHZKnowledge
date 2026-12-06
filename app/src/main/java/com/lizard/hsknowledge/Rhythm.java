package com.lizard.hsknowledge;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/**
 * 每日学习节奏：每天新词数、每天复习上限。
 *
 * 数据只在 prefs 里（word_daily_new / word_daily_review / word_rhythm_at），
 * 云端清单用 dailyNew / dailyReview / rhythmAt 三个字段同步；
 * rhythmAt 是修改时间，云端比本地旧就不覆盖，避免「刚改完设置、同步一下又变回去」。
 *
 * 纯逻辑可桌面单测：accept() 不依赖 Android。
 */
final class Rhythm {
    static final String K_NEW = "word_daily_new";
    static final String K_REVIEW = "word_daily_review";
    static final String K_AT = "word_rhythm_at";

    private static volatile boolean changed;

    private Rhythm() {}

    static int dailyNew(Context c) { return prefs(c).getInt(K_NEW, 10); }

    static int dailyReview(Context c) { return prefs(c).getInt(K_REVIEW, 50); }

    /** 用户改了节奏：写 prefs、记修改时间、标记「本机改过」让同步推上去。 */
    static void set(Context c, int dailyNew, int dailyReview) {
        prefs(c).edit()
                .putInt(K_NEW, Math.max(0, Math.min(200, dailyNew)))
                .putInt(K_REVIEW, Math.max(0, Math.min(300, dailyReview)))
                .putLong(K_AT, System.currentTimeMillis())
                .apply();
        changed = true;
    }

    /**
     * 云端节奏能不能用：只认比本地新的；0 视为「没填」不覆盖。
     * 返回 {new, review}，两值都为 -1 表示不应用。
     */
    static int[] accept(long remoteAt, long localAt, int dn, int dr) {
        if (remoteAt < localAt) return new int[]{-1, -1};
        int n = (dn > 0 && dn <= 200) ? dn : -1;
        int r = (dr > 0 && dr <= 300) ? dr : -1;
        return new int[]{n, r};
    }

    /** 把云端节奏应用到本地，返回是否真的改了。 */
    static boolean applyRemote(Context c, JSONObject remote) {
        if (remote == null) return false;
        SharedPreferences pr = prefs(c);
        int[] v = accept(remote.optLong("rhythmAt", 0), pr.getLong(K_AT, 0),
                remote.optInt("dailyNew", 0), remote.optInt("dailyReview", 0));
        boolean hit = false;
        SharedPreferences.Editor ed = pr.edit();
        if (v[0] > 0 && v[0] != pr.getInt(K_NEW, 10)) {
            ed.putInt(K_NEW, v[0]);
            hit = true;
        }
        if (v[1] > 0 && v[1] != pr.getInt(K_REVIEW, 50)) {
            ed.putInt(K_REVIEW, v[1]);
            hit = true;
        }
        if (hit) {
            ed.putLong(K_AT, remote.optLong("rhythmAt", 0)).apply();
            changed = true;
        }
        return hit;
    }

    /** 写进云端清单。 */
    static void putJson(Context c, JSONObject o) throws org.json.JSONException {
        o.put("dailyNew", dailyNew(c));
        o.put("dailyReview", dailyReview(c));
        o.put("rhythmAt", prefs(c).getLong(K_AT, 0));
    }

    /** 本次同步有没有改到节奏；取走即清零。 */
    static boolean takeChanged() {
        boolean v = changed;
        changed = false;
        return v;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
