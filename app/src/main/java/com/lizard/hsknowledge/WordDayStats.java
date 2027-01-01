package com.lizard.hsknowledge;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;

/** 今日统计的唯一读写入口。
 *
 *  这套东西以前散在 MainActivity 和 WordCloud 两处：键名各写各的、日期判断各写各的，
 *  一处漏了日期过滤就会把「昨天 100 个」算成今天。集中在这里以后：
 *  - 本地 prefs 键（新词数、复习数、今日新学词号、错词清单、复习计划数）只从这里读写；
 *  - 云端 today 块协议（fv=2：清单必须带自己的日期；旧清单只合并计数）也只在这里实现。
 *  任何新增的「今天」字段，先加到这里，再去别处调用。
 */
final class WordDayStats {

    private WordDayStats() { }

    /** 今日清单协议版本。v2 = 清单自带日期，旧版清单不再信任。 */
    static final int FV = 2;

    // 本地 prefs 键（都在 "settings" 里）
    static final String K_NEW_DAY = "word_new_day";
    static final String K_NEW_CNT = "word_new_cnt";
    static final String K_NEW_IDS = "word_new_ids_";          // + 词书 id
    static final String K_NEW_IDS_DAY = "word_new_ids_day_";  // + 词书 id
    static final String K_REVIEW = "word_review_";            // + 词书 id，错词清单
    static final String K_REVIEWED = "word_reviewed_";        // + 词书 id，今天复习过的词
    static final String K_REVIEWED_DAY = "word_reviewed_day_"; // + 词书 id
    static final String K_REVIEW_DAY = "word_review_day";     // 旧版全局日期，兼容用
    static final String K_REVIEW_DAY_BOOK = "word_review_day_"; // + 词书 id
    static final String K_REVIEW_DONE_DAY = "word_review_done_day";
    static final String K_REVIEW_DONE_CNT = "word_review_done_cnt";
    static final String K_REVIEW_TOTAL_DAY = "word_review_total_day";
    static final String K_REVIEW_TOTAL = "word_review_total";
    static final String K_PLAN_DONE_DAY = "word_plan_done_day";
    static final String K_ROUND_ACTIVE_DAY = "word_round_active_day";   // 今天有一轮正在进行（进了学习页还没背完）

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    /** 本地日号，口径和 MainActivity.todayDay()、WordCloud.localDay() 一致。 */
    static int today() {
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        long now = System.currentTimeMillis();
        return (int) ((now + tz.getOffset(now)) / 86400000L);
    }

    // ---- 今日数量 ----

    /** 今天已经学了多少个新词。跨天自动归零。 */
    static int newCount(Context c) {
        SharedPreferences p = prefs(c);
        return p.getInt(K_NEW_DAY, 0) == today() ? p.getInt(K_NEW_CNT, 0) : 0;
    }

    static void bumpNew(Context c) {
        SharedPreferences p = prefs(c);
        int day = today();
        int n = (p.getInt(K_NEW_DAY, 0) == day) ? p.getInt(K_NEW_CNT, 0) : 0;
        p.edit().putInt(K_NEW_DAY, day).putInt(K_NEW_CNT, n + 1).apply();
    }

    /** 今天已经复习了多少个到期词。跨天自动归零。 */
    static int reviewDone(Context c) {
        SharedPreferences p = prefs(c);
        return p.getInt(K_REVIEW_DONE_DAY, 0) == today() ? p.getInt(K_REVIEW_DONE_CNT, 0) : 0;
    }

    static void bumpReviewDone(Context c) {
        SharedPreferences p = prefs(c);
        int day = today();
        int n = (p.getInt(K_REVIEW_DONE_DAY, 0) == day) ? p.getInt(K_REVIEW_DONE_CNT, 0) : 0;
        p.edit().putInt(K_REVIEW_DONE_DAY, day).putInt(K_REVIEW_DONE_CNT, n + 1).apply();
    }

    /** 今天计划复习多少个（已复习 + 今天还能复习的），跨设备取大的。 */
    static int reviewTotal(Context c) {
        SharedPreferences p = prefs(c);
        return p.getInt(K_REVIEW_TOTAL_DAY, 0) == today() ? p.getInt(K_REVIEW_TOTAL, 0) : 0;
    }

    static void bumpReviewTotal(Context c, int plan) {
        if (plan <= reviewTotal(c)) return;
        prefs(c).edit().putInt(K_REVIEW_TOTAL_DAY, today()).putInt(K_REVIEW_TOTAL, plan).apply();
    }

    // ---- 今天这一轮计划背完了没（「开始背单词」按钮灰化的依据，要跨设备一致）----

    static boolean isPlanDone(Context c) {
        return prefs(c).getInt(K_PLAN_DONE_DAY, 0) == today();
    }

    static void setPlanDone(Context c) {
        prefs(c).edit().putInt(K_PLAN_DONE_DAY, today()).apply();
    }

    /** 今天有没有一轮正在进行（已进学习页、还没背完）。跨设备同步，决定按钮是不是蓝的。 */
    static boolean isRoundActive(Context c) {
        return prefs(c).getInt(K_ROUND_ACTIVE_DAY, 0) == today();
    }

    static void setRoundActive(Context c, boolean active) {
        SharedPreferences.Editor ed = prefs(c).edit();
        if (active) ed.putInt(K_ROUND_ACTIVE_DAY, today());
        else ed.remove(K_ROUND_ACTIVE_DAY);
        ed.apply();
    }

    // ---- 今天背完几轮（默认第一轮 + 长按追加，每天最多 3 轮）----

    static int rounds(Context c) {
        SharedPreferences p = prefs(c);
        return p.getInt("word_round_day", 0) == today() ? p.getInt("word_round_cnt", 0) : 0;
    }

    /** 背完一整轮（含重来池）后调用；上限 3 轮。 */
    static void bumpRound(Context c) {
        int n = rounds(c);
        if (n >= 3) return;
        prefs(c).edit().putInt("word_round_day", today()).putInt("word_round_cnt", n + 1).apply();
    }

    static void setRounds(Context c, int n) {
        if (n <= rounds(c)) return;
        prefs(c).edit().putInt("word_round_day", today())
                .putInt("word_round_cnt", Math.min(3, n)).apply();
    }

    // ---- 今日新学词号 ----

    /** 今天新学过的词号（指定词书）。清单自带日期，跨天作废。 */
    static ArrayList<Integer> newIds(Context c, String bookId) {
        ArrayList<Integer> out = new ArrayList<Integer>();
        if (bookId == null || bookId.length() == 0) return out;
        SharedPreferences p = prefs(c);
        // 只看清单自己的日期：K_NEW_DAY 是「当天新词计数」的日期，
        // 清空某本书的记录会把它删掉，不能拿它当清单的门（否则别本书今天的清单会看不见）。
        if (p.getInt(K_NEW_IDS_DAY + bookId, 0) != today()) return out;
        String raw = p.getString(K_NEW_IDS + bookId, "");
        if (raw.length() == 0) return out;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                int idx = a.optInt(i, -1);
                if (idx >= 0) out.add(idx);
            }
        } catch (Throwable ignored) { }
        // 旧版本 bug 会把历史清单累积进来（条数远超当天新词数）：判定为污染，
        // 清掉这份清单，让今天剩下的新词重新记；分母不再虚高，第二天自然正常。
        // 只在计数 > 0 时判，避免「清空某本书记录」（计数被删）时误清别本书的清单。
        int cnt = newCount(c);
        if (cnt > 0 && out.size() > cnt) {
            prefs(c).edit().remove(K_NEW_IDS + bookId).remove(K_NEW_IDS_DAY + bookId).apply();
            out.clear();
        }
        return out;
    }

    /** 记下今天新学的词号，同时写清单日期。 */
    static void markNewLearned(Context c, String bookId, int idx) {
        if (bookId == null || bookId.length() == 0 || idx < 0) return;
        SharedPreferences p = prefs(c);
        int day = today();
        try {
            JSONArray a;
            // 用「清单自己的日期」判断，不能用 K_NEW_DAY（那是今天新词计数的日期）：
            // rateWord 里 bumpNew 先执行，K_NEW_DAY 已经是今天，但清单还是昨天的，
            // 用 K_NEW_DAY 判断会把昨天的清单继承进来，日积月累变成整本书。
            if (p.getInt(K_NEW_IDS_DAY + bookId, 0) == day) {
                String raw = p.getString(K_NEW_IDS + bookId, "");
                a = raw.length() > 0 ? new JSONArray(raw) : new JSONArray();
            } else {
                a = new JSONArray();
            }
            for (int i = 0; i < a.length(); i++) if (a.optInt(i, -1) == idx) return;
            a.put(idx);
            // 只写清单自己的日期，不碰 K_NEW_DAY（那是计数的日期，由 bumpNew 负责），
            // 两者彻底解耦，避免再互相污染。
            p.edit().putInt(K_NEW_IDS_DAY + bookId, day)
                    .putString(K_NEW_IDS + bookId, a.toString()).apply();
        } catch (Throwable ignored) { }
    }

    /** 重置某本词书时，把它的今日份额也扣掉，别让今日计数虚高。 */
    static void removeBook(Context c, String bookId) {
        if (bookId == null || bookId.length() == 0) return;
        SharedPreferences p = prefs(c);
        int removed = 0;
        String raw = p.getString(K_NEW_IDS + bookId, "");
        if (raw.length() > 0) {
            try { removed = new JSONArray(raw).length(); } catch (Throwable ignored) { }
        }
        SharedPreferences.Editor ed = p.edit()
                .remove(K_NEW_IDS + bookId)
                .remove(K_NEW_IDS_DAY + bookId)
                .remove(K_REVIEW + bookId)
                .remove(K_REVIEW_DAY_BOOK + bookId);
        if (p.getInt(K_NEW_DAY, 0) == today()) {
            ed.putInt(K_NEW_CNT, Math.max(0, p.getInt(K_NEW_CNT, 0) - removed));
        }
        ed.apply();
    }

    /** 清空进度时用：今日计数、今日清单全部清掉。 */
    static void clearToday(Context c) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor ed = p.edit()
                .remove(K_NEW_DAY).remove(K_NEW_CNT).remove(K_REVIEW_DAY)
                .remove(K_PLAN_DONE_DAY).remove(K_ROUND_ACTIVE_DAY);
        for (Map.Entry<String, ?> en : p.getAll().entrySet()) {
            String k = en.getKey();
            if (k.startsWith(K_NEW_IDS) || k.startsWith(K_REVIEW)) ed.remove(k);
        }
        ed.apply();
    }

    // ---- 错词清单（今天没记住的词） ----

    /** 今天没记住的词号（指定词书）。跨天自动作废。 */
    static ArrayList<Integer> missList(Context c, String bookId) {
        ArrayList<Integer> out = new ArrayList<Integer>();
        if (bookId == null || bookId.length() == 0) return out;
        SharedPreferences p = prefs(c);
        int day = today();
        if (p.getInt(K_REVIEW_DAY_BOOK + bookId, 0) != day
                && p.getInt(K_REVIEW_DAY, 0) != day) return out;
        String raw = p.getString(K_REVIEW + bookId, "");
        if (raw.length() == 0) return out;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                int idx = a.optInt(i, -1);
                if (idx >= 0 && !out.contains(idx)) out.add(idx);
            }
        } catch (Throwable ignored) { }
        return out;
    }

    static void saveMiss(Context c, String bookId, ArrayList<Integer> list) {
        JSONArray a = new JSONArray();
        for (int i = 0; i < list.size(); i++) a.put(list.get(i));
        psaveMiss(c, bookId, a);
    }

    private static void psaveMiss(Context c, String bookId, JSONArray a) {
        int day = today();
        prefs(c).edit()
                .putInt(K_REVIEW_DAY, day)                 // 旧版全局日期：让旧设备也能显示
                .putInt(K_REVIEW_DAY_BOOK + bookId, day)
                .putString(K_REVIEW + bookId, a.toString()).apply();
    }

    static void markMiss(Context c, String bookId, int idx) {
        ArrayList<Integer> list = missList(c, bookId);
        if (idx < 0 || list.contains(idx)) return;
        list.add(idx);
        saveMiss(c, bookId, list);
    }

    static void clearMiss(Context c, String bookId) {
        if (bookId == null || bookId.length() == 0) return;
        prefs(c).edit().remove(K_REVIEW + bookId).apply();
    }

    // ---- 今天复习过的词号 ----

    /** 今天复习过的词号（指定词书）。清单自带日期，跨天作废。 */
    static ArrayList<Integer> reviewedList(Context c, String bookId) {
        ArrayList<Integer> out = new ArrayList<Integer>();
        if (bookId == null || bookId.length() == 0) return out;
        SharedPreferences p = prefs(c);
        if (p.getInt(K_REVIEWED_DAY + bookId, 0) != today()) return out;
        String raw = p.getString(K_REVIEWED + bookId, "");
        if (raw.length() == 0) return out;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                int idx = a.optInt(i, -1);
                if (idx >= 0 && !out.contains(idx)) out.add(idx);
            }
        } catch (Throwable ignored) { }
        return out;
    }

    /** 记一个今天复习过的词；重复调用只记一次。 */
    static void markReviewed(Context c, String bookId, int idx) {
        if (bookId == null || bookId.length() == 0 || idx < 0) return;
        ArrayList<Integer> list = reviewedList(c, bookId);
        if (list.contains(idx)) return;
        list.add(idx);
        JSONArray a = new JSONArray();
        for (int i = 0; i < list.size(); i++) a.put(list.get(i));
        prefs(c).edit()
                .putInt(K_REVIEWED_DAY + bookId, today())
                .putString(K_REVIEWED + bookId, a.toString()).apply();
    }

    // ---- 云端 today 块（sync / push 共用） ----

    /** 把本地今天的记录读成 JSON；没有今天的记录就返回空对象。 */
    static JSONObject readToday(Context c) {
        JSONObject t = new JSONObject();
        try {
            int day = today();
            SharedPreferences p = prefs(c);
            int nd = p.getInt(K_NEW_DAY, 0);
            int rd = p.getInt(K_REVIEW_DONE_DAY, 0);
            int rtd = p.getInt(K_REVIEW_TOTAL_DAY, 0);
            int rnd = p.getInt("word_round_day", 0);
            int pd = p.getInt(K_PLAN_DONE_DAY, 0);
            int act = p.getInt(K_ROUND_ACTIVE_DAY, 0) == day ? 1 : 0;
            if (nd != day && rd != day && rtd != day && rnd != day && pd != day && act == 0) return t;
            t.put("day", day);
            t.put("new", nd == day ? p.getInt(K_NEW_CNT, 0) : 0);
            t.put("review", rd == day ? p.getInt(K_REVIEW_DONE_CNT, 0) : 0);
            t.put("reviewTotal", rtd == day ? p.getInt(K_REVIEW_TOTAL, 0) : 0);
            t.put("rounds", rnd == day ? p.getInt("word_round_cnt", 0) : 0);
            t.put("planDone", pd == day ? 1 : 0);
            t.put("active", act);
            JSONObject newIds = new JSONObject();
            JSONObject miss = new JSONObject();
            JSONObject reviewed = new JSONObject();
            for (Map.Entry<String, ?> en : p.getAll().entrySet()) {
                String k = en.getKey();
                if (!(en.getValue() instanceof String)) continue;
                if (k.startsWith(K_NEW_IDS) && !k.startsWith(K_NEW_IDS_DAY)) {
                    String book = k.substring(K_NEW_IDS.length());
                    if (p.getInt(K_NEW_IDS_DAY + book, 0) != day) continue;
                    JSONArray a = safeArr((String) en.getValue());
                    if (a != null && a.length() > 0) newIds.put(book, a);
                } else if (k.startsWith(K_REVIEW) && !isTodayScalar(k)
                        && !k.startsWith(K_REVIEW_DAY_BOOK)) {
                    String book = k.substring(K_REVIEW.length());
                    // 默认 0 而不是 day：没有日期标记的旧清单一律不算今天
                    if (p.getInt(K_REVIEW_DAY_BOOK + book, 0) != day) continue;
                    JSONArray a = safeArr((String) en.getValue());
                    if (a != null && a.length() > 0) miss.put(book, a);
                } else if (k.startsWith(K_REVIEWED) && !k.startsWith(K_REVIEWED_DAY)) {
                    String book = k.substring(K_REVIEWED.length());
                    if (p.getInt(K_REVIEWED_DAY + book, 0) != day) continue;
                    JSONArray a = safeArr((String) en.getValue());
                    if (a != null && a.length() > 0) reviewed.put(book, a);
                }
            }
            t.put("newIds", newIds);
            t.put("miss", miss);
            t.put("reviewed", reviewed);
            t.put("fv", FV);
        } catch (Throwable ignored) { }
        return t;
    }

    private static boolean isTodayScalar(String k) {
        return k.equals(K_REVIEW_DAY) || k.equals(K_REVIEW_DONE_DAY)
                || k.equals(K_REVIEW_DONE_CNT) || k.equals(K_REVIEW_TOTAL)
                || k.equals(K_REVIEW_TOTAL_DAY);
    }

    private static JSONArray safeArr(String s) {
        try { return new JSONArray(s); } catch (Throwable t) { return null; }
    }

    /** 合并两份 today：day 不同取新的；同一天计数取大、清单取并集。 */
    static JSONObject mergeToday(JSONObject a, JSONObject b) {
        if (a == null || a.length() == 0) return b;
        if (b == null || b.length() == 0) return a;
        int da = a.optInt("day", 0), db = b.optInt("day", 0);
        if (da == 0) return b;
        if (db == 0) return a;
        if (da != db) return da > db ? a : b;
        try {
            JSONObject out = new JSONObject();
            out.put("day", da);
            // 只信任协议 2 的清单：旧客户端传的清单没带日期，并进来会把历史错词当今天的
            JSONObject aIds = a.optInt("fv", 0) >= FV ? a.optJSONObject("newIds") : null;
            JSONObject bIds = b.optInt("fv", 0) >= FV ? b.optJSONObject("newIds") : null;
            JSONObject aMiss = a.optInt("fv", 0) >= FV ? a.optJSONObject("miss") : null;
            JSONObject bMiss = b.optInt("fv", 0) >= FV ? b.optJSONObject("miss") : null;
            JSONObject aRev = a.optInt("fv", 0) >= FV ? a.optJSONObject("reviewed") : null;
            JSONObject bRev = b.optInt("fv", 0) >= FV ? b.optJSONObject("reviewed") : null;
            JSONObject newIds = unionMap(aIds, bIds);
            int unionNew = countIds(newIds);
            // 清单是事实来源：清空某本书时云端旧计数还在，取 max 会把已清空的词算回来
            int newCnt = (aIds == null && bIds == null)
                    ? Math.max(a.optInt("new", 0), b.optInt("new", 0))
                    : unionNew;
            out.put("new", newCnt);
            out.put("review", Math.max(a.optInt("review", 0), b.optInt("review", 0)));
            out.put("reviewTotal", Math.max(a.optInt("reviewTotal", 0), b.optInt("reviewTotal", 0)));
            out.put("rounds", Math.min(3, Math.max(a.optInt("rounds", 0), b.optInt("rounds", 0))));
            // 今天背完过就是完成，两边取或（1 优先）
            out.put("planDone", Math.max(a.optInt("planDone", 0), b.optInt("planDone", 0)));
            // 进行中的轮不能简单取或：背完一轮后 active 会变 0，取或会让「进行中」永远粘住。
            // 以轮数大的一方为准（完成更多轮的设备才知道现在到底有没有进行中的轮），轮数相同才取或。
            int ra = a.optInt("rounds", 0), rb = b.optInt("rounds", 0);
            int active;
            if (ra > rb) active = a.optInt("active", 0);
            else if (rb > ra) active = b.optInt("active", 0);
            else active = Math.max(a.optInt("active", 0), b.optInt("active", 0));
            out.put("active", active);
            // 缺失清单不等于明确清空，否则下次合并会把旧版计数归零。
            if (aIds != null || bIds != null) out.put("newIds", newIds);
            out.put("miss", unionMap(aMiss, bMiss));
            out.put("reviewed", unionMap(aRev, bRev));
            out.put("fv", FV);
            return out;
        } catch (Throwable t) {
            return a;
        }
    }

    /** 数一个 {书: [词号]} 里所有词号的总数。 */
    static int countIds(JSONObject m) {
        if (m == null) return 0;
        int c = 0;
        Iterator<?> it = m.keys();
        while (it.hasNext()) {
            JSONArray a = m.optJSONArray(String.valueOf(it.next()));
            if (a != null) c += a.length();
        }
        return c;
    }

    /** 两个 {书: [词号]} 按书取并集去重。 */
    private static JSONObject unionMap(JSONObject a, JSONObject b) throws Exception {
        JSONObject out = new JSONObject();
        java.util.LinkedHashSet<String> books = new java.util.LinkedHashSet<String>();
        if (a != null) {
            Iterator<?> it = a.keys();
            while (it.hasNext()) books.add(String.valueOf(it.next()));
        }
        if (b != null) {
            Iterator<?> it = b.keys();
            while (it.hasNext()) books.add(String.valueOf(it.next()));
        }
        for (String book : books) {
            JSONArray outArr = new JSONArray();
            java.util.TreeSet<Integer> seen = new java.util.TreeSet<Integer>();
            addIds(seen, a == null ? null : a.optJSONArray(book));
            addIds(seen, b == null ? null : b.optJSONArray(book));
            for (Integer v : seen) outArr.put(v);
            if (outArr.length() > 0) out.put(book, outArr);
        }
        return out;
    }

    private static void addIds(java.util.TreeSet<Integer> seen, JSONArray a) {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) {
            int v = a.optInt(i, -1);
            if (v >= 0) seen.add(v);
        }
    }

    /** 云端 today 里的 planDone 落到本地该怎么做：1 = 置「今天背完」，0 = 清掉，null = 旧客户端没这字段、别动。
     *  单独抽出来是为了能脱离 SharedPreferences 做单元测试（applyToday 本身要 Context）。 */
    static Integer planDoneAction(JSONObject t) {
        if (t == null || !t.has("planDone")) return null;
        return t.optInt("planDone", 0) == 1 ? Integer.valueOf(1) : Integer.valueOf(0);
    }

    /** 同 planDoneAction：1 = 今天有进行中的轮，0 = 没有，null = 旧客户端没这字段、别动。 */
    static Integer roundActiveAction(JSONObject t) {
        if (t == null || !t.has("active")) return null;
        return t.optInt("active", 0) == 1 ? Integer.valueOf(1) : Integer.valueOf(0);
    }

    /** 把合并好的 today 写回本地 prefs（只应用今天的；跨天直接丢弃）。 */
    static void applyToday(Context c, JSONObject t) {
        if (t == null) return;
        int day = t.optInt("day", 0);
        if (day != today()) return;
        try {
            int fv = t.optInt("fv", 0);
            SharedPreferences p = prefs(c);
            SharedPreferences.Editor ed = p.edit();
            ed.putInt(K_NEW_DAY, day).putInt(K_NEW_CNT, t.optInt("new", 0));
            ed.putInt(K_REVIEW_DAY, day)
                    .putInt(K_REVIEW_DONE_DAY, day)
                    .putInt(K_REVIEW_DONE_CNT, t.optInt("review", 0))
                    .putInt(K_REVIEW_TOTAL_DAY, day)
                    .putInt(K_REVIEW_TOTAL, t.optInt("reviewTotal", 0))
                    .putInt("word_round_day", day)
                    .putInt("word_round_cnt", Math.min(3, t.optInt("rounds", 0)));
            // planDone 是「今天已背完」的唯一标记：云端为 1 才置位，为 0（清空记录）就清掉。
            // 旧客户端没有这个字段，has() 为假时不动本地，免得旧设备一同步就把今天的状态抹了。
            Integer pa = planDoneAction(t);
            if (pa != null) {
                if (pa.intValue() == 1) ed.putInt(K_PLAN_DONE_DAY, day);
                else ed.remove(K_PLAN_DONE_DAY);
            }
            if (t.has("active")) {
                Integer aa = roundActiveAction(t);
                if (aa != null) {
                    if (aa.intValue() == 1) ed.putInt(K_ROUND_ACTIVE_DAY, day);
                    else ed.remove(K_ROUND_ACTIVE_DAY);
                }
            }
            JSONObject newIds = (fv >= FV) ? t.optJSONObject("newIds") : null;
            if (newIds != null) {
                Iterator<?> it = newIds.keys();
                while (it.hasNext()) {
                    String book = String.valueOf(it.next());
                    JSONArray a = newIds.optJSONArray(book);
                    if (a != null) {
                        ed.putString(K_NEW_IDS + book, a.toString());
                        ed.putInt(K_NEW_IDS_DAY + book, day);
                    }
                }
            }
            JSONObject miss = (fv >= FV) ? t.optJSONObject("miss") : null;
            if (miss != null) {
                Iterator<?> it = miss.keys();
                while (it.hasNext()) {
                    String book = String.valueOf(it.next());
                    JSONArray a = miss.optJSONArray(book);
                    if (a != null) {
                        ed.putString(K_REVIEW + book, a.toString());
                        ed.putInt(K_REVIEW_DAY_BOOK + book, day);
                    }
                }
            }
            JSONObject reviewed = (fv >= FV) ? t.optJSONObject("reviewed") : null;
            if (reviewed != null) {
                Iterator<?> it = reviewed.keys();
                while (it.hasNext()) {
                    String book = String.valueOf(it.next());
                    JSONArray a = reviewed.optJSONArray(book);
                    if (a != null) {
                        ed.putString(K_REVIEWED + book, a.toString());
                        ed.putInt(K_REVIEWED_DAY + book, day);
                    }
                }
            }
            // 今天清单里没有的书：清掉「今天」的旧残留，别把昨天的清单串到明天
            for (Map.Entry<String, ?> en : p.getAll().entrySet()) {
                String k = en.getKey();
                if (k.startsWith(K_REVIEW_DAY_BOOK)) {
                    if (miss == null || !miss.has(k.substring(K_REVIEW_DAY_BOOK.length()))) ed.remove(k);
                    continue;
                }
                if (k.startsWith(K_REVIEWED_DAY)) {
                    if (reviewed == null || !reviewed.has(k.substring(K_REVIEWED_DAY.length()))) ed.remove(k);
                    continue;
                }
                if (!(en.getValue() instanceof String)) continue;
                if (k.startsWith(K_NEW_IDS) && (newIds == null || !newIds.has(k.substring(K_NEW_IDS.length())))) {
                    ed.remove(k);
                }
                if (k.startsWith(K_REVIEW) && !isTodayScalar(k)
                        && (miss == null || !miss.has(k.substring(K_REVIEW.length())))) {
                    ed.remove(k);
                }
                if (k.startsWith(K_REVIEWED) && (reviewed == null || !reviewed.has(k.substring(K_REVIEWED.length())))) {
                    ed.remove(k);
                }
            }
            ed.apply();
        } catch (Throwable ignored) { }
    }

    /** 规范化 today 成字符串，用来判断合并前后有没有真的变化（不含 at）。 */
    static String canonToday(JSONObject t) {
        if (t == null || t.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(t.optInt("day", 0)).append('|')
                .append(t.optInt("new", 0)).append('|')
                .append(t.optInt("review", 0)).append('|')
                .append(t.optInt("reviewTotal", 0)).append('|')
                .append(t.optInt("planDone", 0)).append('|')
                .append(t.optInt("rounds", 0)).append('|')
                .append(t.optInt("active", 0));
        appendMap(sb, t.optJSONObject("newIds"));
        appendMap(sb, t.optJSONObject("miss"));
        appendMap(sb, t.optJSONObject("reviewed"));
        return sb.toString();
    }

    private static void appendMap(StringBuilder sb, JSONObject m) {
        if (m == null) return;
        sb.append('#');
        java.util.TreeSet<String> keys = new java.util.TreeSet<String>();
        Iterator<?> it = m.keys();
        while (it.hasNext()) keys.add(String.valueOf(it.next()));
        for (String k : keys) {
            sb.append(k).append(':');
            JSONArray a = m.optJSONArray(k);
            if (a == null) continue;
            java.util.TreeSet<Integer> vals = new java.util.TreeSet<Integer>();
            for (int i = 0; i < a.length(); i++) vals.add(a.optInt(i));
            for (Integer v : vals) sb.append(v).append(',');
        }
    }
}
