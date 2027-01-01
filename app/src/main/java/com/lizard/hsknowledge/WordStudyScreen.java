package com.lizard.hsknowledge;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** 背单词 · 学习页（组队列 / 出卡 / 评分 / 完成）。持有 MainActivity，走 a.* 访问宿主。 */
final class WordStudyScreen {
    final MainActivity a;
    /** 四选一：每个单词上次给的词性下标，避免连着两次都是同一条释义。 */
    private final java.util.HashMap<Integer, Integer> lastMeaning =
            new java.util.HashMap<Integer, Integer>();

    WordStudyScreen(MainActivity a) {
        this.a = a;
    }

    void build() {
        a.wordStudyScroll = new OverScrollScrollView(a);
        a.wordStudyScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordStudyScroll);
        a.wordStudyInner = new LinearLayout(a);
        a.wordStudyInner.setOrientation(LinearLayout.VERTICAL);
        a.wordStudyScroll.addView(a.wordStudyInner);
        a.wordStudyScreen.addView(a.wordStudyScroll, a.lw());
    }

    void startWordSession(int mode, int extra) {
        if (!a.ensureWordIndex()) { a.toast("词书还没准备好"); return; }
        boolean stale = a.hasStaleRound();
        skipped = PersonalWords.skipped(a);
        // 仅接续同一模式的本地轮。
        if (restoreLocalRound(null)) {
            a.showScreen(MainActivity.S_WORD_STUDY);
            nextCard();
            return;
        }
        // 云端拉回且还没背完的会话：直接接上，不重新组队列
        // 模式也要对得上：拿「只复习」去接「混合」会话，用户会看到新词突然冒出来
        // 刷词轮不接云端会话；跨天的会话也不接（昨天没背完，今天新开一轮）
        if (a.wBrush == null && a.wSessionRestored && a.wQueue != null && a.wQueuePos < a.wQueue.length
                && a.wSessionDay == a.todayDay()
                && WordSession.matches(a.wSessionMode, mode)) {
            a.wSessionRestored = false;
            scores = new RoundScores(true);
            a.wMode = mode;
            a.showScreen(MainActivity.S_WORD_STUDY);
            nextCard();
            return;
        }
        buildWordQueue(mode, extra);
        a.wQueuePos = 0;
        a.wCurIdx = -1;
        a.wFlipped = false;
        a.showScreen(MainActivity.S_WORD_STUDY);
        nextCard();
        if (stale) a.toast("昨天那轮没背完，今天从新的一轮开始");
    }

    /** 刷词入口：src 是来源标识（relearn / miss / learned / reviewed），ids 是本次要刷的词号。
     *  刷词与学习流程解耦，不再用 mode 数字区分。 */
    void startBrush(String src, int[] ids) {
        if (!a.ensureWordIndex()) { a.toast("词书还没准备好"); return; }
        // 刷词轮本地接着刷（同一来源才接）；刷词不进云端，会话由 buildSessionJson 跳过
        if (!src.startsWith("vocab:") && restoreLocalRound(src)) {
            a.showScreen(MainActivity.S_WORD_STUDY);
            nextCard();
            return;
        }
        buildBrushQueue(ids);
        a.wQueuePos = 0;
        a.wCurIdx = -1;
        a.wFlipped = false;
        a.showScreen(MainActivity.S_WORD_STUDY);
        nextCard();
    }

    /** 按清单组刷词队列：不排序、不截断、不计复习计划。 */
    private void buildBrushQueue(int[] ids) {
        ReviewQueue.Plan plan = ReviewQueue.fromIds(a.wProg, a.wWords.size(), ids);
        int[] due = plan.due;
        a.wMainQueue = due;
        a.wDueCount = due.length;
        a.wStage = 0;
        a.wQueue = (due.length == 0) ? null : due;
        int cap = (a.wQueue == null) ? 8 : a.wQueue.length;
        a.wRetry = new int[Math.max(8, cap + 8)];
        a.wRetryN = 0;
        a.wRound = 1;
        a.wStatDue = due.length;
        a.wStatFresh = 0;
        a.wStatNewDone = 0;
        a.wStatReviewDone = 0;
        a.wStatHard = 0;
        scores = new RoundScores(false);
        a.wCounted.clear();
        a.wMissed.clear();
    }

    // ---- 本地轮状态：退出再进接着这一轮，不重新抽词 ----

    void saveLocalRound() {
        if (a.wBrush != null && a.wBrush.startsWith("vocab:")) return;
        // 刷词轮本地也存一份（只作备份），但云端不推；重进时不接这份状态，从第一个开始
        // 一个词都没背就退出（刚点进来 / 误点追加）：不算开启这一轮，别留轮状态，
        // 否则主页会以为有进行中的轮、按钮一直蓝（v5.1.6）
        if (a.wQueue == null || a.wQueue.length == 0 || !hasProgress(a.wQueuePos, a.wCounted.size())
                || a.wQueuePos >= a.wQueue.length) {
            clearLocalRound();
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("day", a.todayDay());
            o.put("book", a.curBook == null ? "" : a.curBook.id);
            o.put("mode", a.wMode);
            o.put("brush", a.wBrush == null ? "" : a.wBrush);
            o.put("pos", a.wQueuePos);
            o.put("stage", a.wStage);
            o.put("round", a.wRound);
            o.put("due", a.wDueCount);
            o.put("main", intArray(a.wMainQueue));
            o.put("queue", intArray(a.wQueue));
            o.put("retry", intArray(a.wRetryN > 0
                    ? java.util.Arrays.copyOf(a.wRetry, a.wRetryN) : new int[0]));
            o.put("retryN", a.wRetryN);
            o.put("statDue", a.wStatDue);
            o.put("statFresh", a.wStatFresh);
            o.put("statNewDone", a.wStatNewDone);
            o.put("statReviewDone", a.wStatReviewDone);
            o.put("statHard", a.wStatHard);
            o.put("scoresV2", scores.pack());
            o.put("activeMs", scores.elapsed);
            o.put("eventId", scores.eventId);
            // 已评词/忘记词必须整份存：只按队列位置推会丢之前轮次的词，重来词会被当成新词（重复计数、变四选一）
            o.put("counted", RoundState.toArray(a.wCounted));
            o.put("missed", RoundState.toArray(a.wMissed));
            if (a.curBook != null) a.prefs.edit().putString(WordSession.key(a.curBook.id), o.toString()).apply();
        } catch (Throwable ignored) { }
    }

    private boolean restoreLocalRound(String brushReq) {
        String raw = WordSession.local(a);
        if (raw.length() == 0) return false;
        try {
            JSONObject o = new JSONObject(raw);
            if (o.optInt("day", 0) != a.todayDay()) { clearLocalRound(); return false; }
            // 词书也要对得上：换书后不能拿旧书的队列恢复（下标越界会闪退，轻则串书）
            String savedBook = o.optString("book", "");
            if (savedBook.length() == 0
                    || !savedBook.equals(a.curBook == null ? "" : a.curBook.id)) {
                clearLocalRound();
                return false;
            }
            int[] queue = toIntArray(o.optJSONArray("queue"));
            int pos = o.optInt("pos", 0);
            if (queue.length == 0 || pos < 0 || pos >= queue.length) { clearLocalRound(); return false; }
            int[] savedMain = toIntArray(o.optJSONArray("main"));
            int[] savedRetry = toIntArray(o.optJSONArray("retry"));
            if (!inRange(queue) || !inRange(savedMain) || !inRange(savedRetry)) {
                clearLocalRound();
                return false;
            }
            if (brushReq == null ? !o.optString("brush").isEmpty() || !WordSession.matches(o.optInt("mode", 0), a.wMode)
                    : !brushReq.equals(o.optString("brush"))) return false;
            a.wMainQueue = savedMain;
            a.wQueue = queue;
            a.wQueuePos = pos;
            a.wStage = (o.optInt("stage", 0) == 0) ? 0 : 1;
            a.wRound = Math.max(1, o.optInt("round", 1));
            a.wDueCount = Math.min(Math.max(0, o.optInt("due", 0)), a.wMainQueue.length);
            a.wRetry = savedRetry;
            if (a.wRetry.length < 8) a.wRetry = java.util.Arrays.copyOf(a.wRetry, 8);
            a.wRetryN = Math.min(o.optInt("retryN", 0), a.wRetry.length);
            a.wStatDue = o.optInt("statDue", 0);
            a.wStatFresh = o.optInt("statFresh", 0);
            a.wStatNewDone = o.optInt("statNewDone", 0);
            a.wStatReviewDone = o.optInt("statReviewDone", 0);
            a.wStatHard = o.optInt("statHard", 0);
            int saved = o.optInt("mode", 0);
            String savedBrush = o.optString("brush", "");
            a.wMode = saved;
            scores = RoundScores.unpack(o.optJSONArray(o.has("scoresV2") ? "scoresV2" : "scoresV1"), a.wWords.size());
            scores.elapsed = Math.max(0L, o.optLong("activeMs", 0L));
            scores.eventId = o.optString("eventId", scores.eventId);
            a.wBrush = savedBrush.length() == 0 ? null : savedBrush;
            RoundState.toSet(o.optJSONArray("counted"), a.wCounted);
            RoundState.toSet(o.optJSONArray("missed"), a.wMissed);
            if (o.optJSONArray("counted") == null) {
                // 旧版本存的状态没有 counted：退回按位置推断，至少当前队列评过的词不算新词
                a.wCounted.clear();
                for (int k = 0; k < pos && k < queue.length; k++) a.wCounted.add(queue[k]);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    void clearLocalRound() {
        if (a.curBook != null) WordSession.clear(a.prefs, a.curBook.id);
        // 轮结束/清空：进行中标记一起清掉，主页按钮才会转灰（跨设备也同步这个字段）
        WordDayStats.setRoundActive(a, false);
    }

    private static JSONArray intArray(int[] v) {
        JSONArray a = new JSONArray();
        if (v != null) for (int i = 0; i < v.length; i++) a.put(v[i]);
        return a;
    }

    private static int[] toIntArray(JSONArray a) {
        if (a == null) return new int[0];
        int[] out = new int[a.length()];
        for (int i = 0; i < a.length(); i++) out[i] = a.optInt(i, -1);
        return out;
    }

    /** 组今日队列：到期复习在前，再补每日新词（规则见 ReviewQueue）。 */
    static int roundSize(int mode, int daily, int extra) {
        return mode == 3 && extra > 0 && extra <= 200 ? extra : daily;
    }
    private void buildWordQueue(int mode, int extra) {
        int n = a.wWords.size(), today = a.todayDay();
        ReviewQueue.Plan plan = ReviewQueue.build(a.wProg, n, today, mode,
                a.wordDailyReview, roundSize(mode, a.wordDailyNew, extra), a.reviewDoneToday(), a.wordNewToday(), skipped);

        // 今日行要显示「复习 10/20」：把今天的计划数记下来（跨设备取大的）
        if (mode == 0) a.bumpReviewTotal(plan.reviewTotal);

        int[] due = plan.due;
        int[] fresh = plan.fresh;
        int take = fresh.length;
        a.wMainQueue = new int[due.length + take];
        int k = 0;
        for (int i = 0; i < due.length; i++) a.wMainQueue[k++] = due[i];
        for (int i = 0; i < take; i++) a.wMainQueue[k++] = fresh[i];

        // 阶段切分：到期的先复习，复习全部走完再学新词；没有到期词就直接进学习阶段
        a.wDueCount = due.length;
        a.wStage = (a.wDueCount > 0) ? 0 : 1;
        a.wQueue = (a.wStage == 0)
                ? java.util.Arrays.copyOfRange(a.wMainQueue, 0, a.wDueCount)
                : java.util.Arrays.copyOfRange(a.wMainQueue, a.wDueCount, a.wMainQueue.length);
        if (a.wQueue.length == 0) a.wQueue = null;     // 今天没词可背

        // 重来池：上限就是队列长度（每个词最多进一次）
        int cap = (a.wQueue == null) ? 8 : a.wQueue.length;
        a.wRetry = new int[Math.max(8, cap + 8)];
        a.wRetryN = 0;
        a.wRound = 1;
        a.wStatDue = due.length;
        a.wStatFresh = take;
        a.wStatNewDone = 0;
        a.wStatReviewDone = 0;
        a.wStatHard = 0;
        scores = new RoundScores(false);
        a.wCounted.clear();
        a.wMissed.clear();
    }

    /** 完成一次完整会话就记一天；昨天打过卡就续，断了从 1 重新算。 */
    private void doCheckin() {
        int today = a.todayDay();
        int last = a.prefs.getInt("word_ci_last", 0);
        if (last == today) return;
        int streak = (last == today - 1) ? a.prefs.getInt("word_ci_streak", 0) + 1 : 1;
        ArrayList<String> days = a.checkinHistory();
        if (!days.contains(String.valueOf(today))) days.add(String.valueOf(today));
        while (days.size() > 30) days.remove(0);
        a.prefs.edit().putInt("word_ci_last", today)
                .putInt("word_ci_streak", streak)
                .putString("word_ci_hist", android.text.TextUtils.join(",", days))
                .apply();
    }

    private void addRetry(int idx) {
        if (a.wRetryN >= a.wRetry.length) {
            int[] t = new int[a.wRetry.length * 2];
            System.arraycopy(a.wRetry, 0, t, 0, a.wRetry.length);
            a.wRetry = t;
        }
        a.wRetry[a.wRetryN++] = idx;
    }

    /** 下标是否都在当前词书范围内（换书 / 词书更新后防越界）。 */
    private boolean inRange(int[] x) {
        if (x == null) return true;
        int n = (a.wWords == null) ? 0 : a.wWords.size();
        for (int v : x) if (v < 0 || v >= n) return false;
        return true;
    }

    /** 只看不切：下一个会出现的词下标；没有就 -1。分支与 nextCard 保持一致。 */
    int peekNext() {
        if (a.wQueue == null) return -1;
        int pos = a.wQueuePos;
        if (pos + 1 < a.wQueue.length) return a.wQueue[pos + 1];
        // 当前是这一队最后一个（或已越界）：下一个来自重来池，或切到学习阶段
        if (a.wRetryN > 0 && a.wRound < 3) return a.wRetry[0];
        if (a.wStage == 0 && a.wDueCount < (a.wMainQueue == null ? 0 : a.wMainQueue.length)) {
            return a.wMainQueue[a.wDueCount];
        }
        return -1;
    }

    /** 预取下一个词的助记图/发音，让下一张卡秒开。失败不影响当前词。 */
    private void prefetchNext() {
        int idx = peekNext();
        if (idx < 0 || a.wWords == null || idx >= a.wWords.size()) return;
        String head = a.wordHeadAt(idx);
        if (head.length() > 0) a.prefetchWordAssets(head);
    }

    private java.util.BitSet skipped = new java.util.BitSet();
    static int advanceKnown(int[] queue, int pos, java.util.BitSet known) {
        while (pos < queue.length && known.get(queue[pos])) pos++;
        return pos;
    }
    private boolean exhausted() {
        if (!a.isBrush()) a.wQueuePos = advanceKnown(a.wQueue, a.wQueuePos, skipped);
        return a.wQueuePos >= a.wQueue.length;
    }
    /** 下一张卡。一轮走完还有「不认识」的，本阶段内再走一轮（最多 3 轮）；本阶段走完就切下一阶段。 */
    void nextCard() {
        if (a.wQueue == null) {
            finishSession();
            return;
        }
        while (exhausted()) {
            if (a.wRetryN > 0 && a.wRound < 3) {
                // 本阶段还有没记住的，再来一轮
                a.wRound++;
                a.wQueue = java.util.Arrays.copyOf(a.wRetry, a.wRetryN);
                a.wRetryN = 0;
                a.wQueuePos = 0;
                a.toast((a.wStage == 0 ? "复习" : "学习") + " 第 " + a.wRound + " 轮 · "
                        + a.wQueue.length + " 个还不熟的");
            } else if (a.wStage == 0 && a.wDueCount < (a.wMainQueue == null ? 0 : a.wMainQueue.length)) {
                // 复习阶段结束，进学习阶段
                a.wStage = 1;
                a.wRound = 1;
                a.wRetryN = 0;
                a.wQueuePos = 0;
                a.wQueue = java.util.Arrays.copyOfRange(a.wMainQueue, a.wDueCount, a.wMainQueue.length);
                a.toast("复习完成 · 开始学 " + a.wQueue.length + " 个新词");
            } else {
                if (!a.isBrush() && a.wCounted.isEmpty() && scores.rows.isEmpty()
                        && a.wStatNewDone == 0 && a.wStatReviewDone == 0) {
                    clearLocalRound();
                    a.wQueue = null;
                }
                finishSession();
                return;
            }
        }
        // 切到重试或新学阶段后位置归零，但此前作答必须随新队列一起保存。
        if (!a.wCounted.isEmpty()) saveLocalRound();
        a.wCurIdx = a.wQueue[a.wQueuePos];
        a.wFlipped = false;
        if (a.wQuizNext != null) {
            a.wQuizHandler.removeCallbacks(a.wQuizNext);
            a.wQuizNext = null;
        }
        a.wAutoSpoken = -1;          // 每个词重新出现都该读一次
        a.wPicBm = null;
        a.wPicUrl = null;
        a.stopVoice();
        renderWordStudy(false);
        prefetchNext();   // 下一张卡的图/发音提前下好
    }

    /**
     * 全部阶段走完：把今天到期、但最终仍没记住的词推到明天，再进完成页。
     * 答错时到期日设的是「今天」，所以中途退出再进来它还会出现；
     * 只有走完全部阶段，才统一收尾到明天——这样中途退出不会被误判成「背完了」。
     */
    private void finishSession() {
        a.stopVoice();
        studying = false;
        pauseClock();
        if (a.wQueue == null || a.wQueue.length == 0) {
            renderWordStudy(true);
            return;
        }
        if (scores.finished) return;
        scores.finished = true;
        if (!a.isBrush()) doCheckin();
        // 这一轮背完了：清掉本地轮状态，轮次 +1（第一轮/追加轮都算，每天最多 3 轮）
        int mode = a.wMode;
        if (!a.isBrush() && (mode == 0 || mode == 3)) {
            WordDayStats.bumpRound(a);
            WordDayStats.setPlanDone(a);
        }
        if (a.wMainQueue != null) {
            int today = a.todayDay();
            for (int k = 0; k < a.wMainQueue.length; k++) {
                int i = a.wMainQueue[k];
                if (!a.isBrush() && skipped.get(i)) continue;
                if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) continue;
                if (a.progShort(i, 3) <= today) {
                    a.setProgShort(i, 3, Math.min(65535, today + 1));
                }
            }
            a.saveWordProgress();
        }
        StudyHistory.save(a, scores);
        saveSummary();
        // 背完自动推一次云端，换设备能接着背（没绑定就什么都不做）。
        // 必须走后台线程：原来直接调 WordCloud.push，主线程发网络会抛
        // NetworkOnMainThreadException，异常被 req() 吞掉就永远传不上去。
        a.autoPush();
        if (!a.isBrush()) a.clearCloudSession();   // 这轮已背完，云端别再留着「进行中」
        renderWordStudy(true);
    }

    private static final String SUMMARY_KEY = "word_local_summary_v1_";
    static boolean hasSummary(MainActivity a) {
        return a.curBook != null && a.prefs.contains(SUMMARY_KEY + a.curBook.id);
    }

    static RoundScores readSummary(JSONObject data, String book, int size) {
        if (data.optInt("v") != 1 || !book.equals(data.optString("book"))
                || data.optString("eventId").isEmpty() || data.optInt("day") <= 0) return null;
        RoundScores saved = RoundScores.unpack(data.optJSONArray("scoresV2"), size);
        if (saved.rows.isEmpty() || data.optLong("activeMs", -1) < 0) return null;
        saved.elapsed = data.optLong("activeMs");
        saved.eventId = data.optString("eventId");
        saved.finished = true;
        return saved;
    }

    static void showSummary(MainActivity a) {
        if (!hasSummary(a) || a.wWords == null) { a.toast("词书尚未加载"); return; }
        JSONObject data;
        try { data = new JSONObject(a.prefs.getString(SUMMARY_KEY + a.curBook.id, "")); }
        catch (org.json.JSONException invalid) { a.toast("总结记录无法读取"); return; }
        RoundScores saved = readSummary(data, a.curBook.id, a.wWords.size());
        if (saved == null) { a.toast("总结与当前词书不匹配"); return; }
        boolean today = data.optInt("day") == a.todayDay();
        android.widget.LinearLayout box = new android.widget.LinearLayout(a);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        String mode = data.optBoolean("brush") ? "专项练习" : data.optInt("mode") == 1 ? "只复习"
                : data.optInt("mode") == 3 ? "追加学习" : "每日计划";
        box.addView(a.pageTitle((today ? "今天" : "上次") + " · " + mode), a.wrap());
        StringBuilder text = new StringBuilder("新学 ").append(data.optInt("fresh"))
                .append(" · 复习 ").append(data.optInt("review"));
        saved.appendTo(text);
        if (!data.optBoolean("brush")) text.append("\n当时连续打卡 ").append(data.optInt("streak")).append(" 天");
        text.append("\n当时预计次日复习 ").append(data.optInt("tomorrow")).append(" 个");
        box.addView(a.grayTip(text.toString()), a.wrapGap(6));
        StringBuilder times = new StringBuilder();
        appendTimes(times, data);
        box.addView(a.grayTip(times.toString().replace("今日", "学习当天")), a.wrapGap(6));
        addDetails(a, box, saved);
        TextView close = a.wordBtn("返回", false);
        box.addView(close, a.wrapGap(6));
        a.padInner(box);
        android.widget.ScrollView sc = new android.widget.ScrollView(a);
        sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box);
        WordPopup.background(a, sc);
        android.app.AlertDialog d = new android.app.AlertDialog.Builder(a).setView(sc).create();
        close.setOnClickListener(v -> d.dismiss());
        a.tuneDialogWindow(d);
        a.showDialog(d);
        a.sizeDialog(d, 0.9f);
    }

    private static void addDetails(MainActivity a, android.widget.LinearLayout box, RoundScores round) {
        if (round.rows.isEmpty()) return;
        TextView button = a.wordBtn("查看本轮单词", false);
        button.setOnClickListener(v -> new RoundList(a, round).show());
        box.addView(button, a.wrapGap(8));
        java.util.List<Integer> weak = filtered(round, 3);
        if (!weak.isEmpty()) {
            TextView drill = a.wordBtn("巩固薄弱词 · " + weak.size() + " 个", false);
            drill.setOnClickListener(v -> {
                RoundList list = new RoundList(a, round);
                list.drill(new Drill(weak));
                list.display();
            });
            box.addView(drill, a.wrapGap(8));
        }
    }

    // 只持有本次练习的词号副本，不接触正常学习队列或进度。
    static final class Drill {
        final java.util.List<Integer> ids;
        final java.util.List<Integer> retry = new java.util.ArrayList<>();
        int pos, skipped;
        Drill(java.util.List<Integer> source) {
            ids = new java.util.ArrayList<>(new java.util.LinkedHashSet<>(source));
        }
        boolean advance(int expected, int q) {
            if (pos >= ids.size() || ids.get(pos) != expected || (q != 0 && !RoundScores.valid(q))) return false;
            if (q == 0) skipped++;
            else if (q != 5) retry.add(expected);
            pos++;
            return true;
        }
    }

    static java.util.List<Integer> filtered(RoundScores round, int filter) {
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        for (int id : round.rows.keySet()) {
            int[] row = round.rows.get(id);
            if (filter == 0 || (filter == 3 ? row[2] == 1 : row[5] == filter)) ids.add(id);
        }
        return ids;
    }

    static void showHistory(MainActivity a) {
        if (a.curBook == null || !a.ensureWordIndex()) return;
        try {
            int today = a.todayDay();
            JSONObject days = StudyHistory.load(a.prefs, a.curBook.id, today);
            RoundList panel = new RoundList(a, new RoundScores(false));
            panel.calendar(days, today, 7, 0);
            panel.display();
        } catch (org.json.JSONException bad) { a.toast("学习记录无法读取"); }
    }

    static void showSavedRound(MainActivity a, RoundScores scores) {
        new RoundList(a, scores).show();
    }

    static void practiceIds(MainActivity a, java.util.List<Integer> ids) {
        RoundList panel = new RoundList(a, new RoundScores(false));
        panel.drill(new Drill(ids));
        panel.display();
    }

    private static final class RoundList {
        void calendar(JSONObject days, int today, int span, int offset) {
            box.removeAllViews();
            button("‹ 返回背单词", v -> dialog.dismiss());
            box.addView(a.pageTitle("本机 · " + a.curBook.name), a.wrap());
            button((span == 0 ? "全部记录" : "近 " + span + " 天") + " · 切换范围", v ->
                    calendar(days, today, span == 7 ? 30 : span == 30 ? 90 : span == 90 ? 0 : 7, 0));
            StudyHistory.Totals t = StudyHistory.range(days, today, span, false);
            box.addView(a.grayTip(StudyHistory.describe(t)), a.wrapGap(6));
            if (span > 0) box.addView(a.grayTip("上个 " + span + " 天\n" + StudyHistory.describe(StudyHistory.range(days, today - span, span, false))), a.wrapGap(6));
            button("复习间隔表现", v -> ReviewEvidence.show(a));
            box.addView(a.pageTitle("学习日历"), a.wrap());
            box.addView(a.grayTip("仅统计启用后的本机作答，逐词明细保留 90 天。"), a.wrap());
            if (offset > 0) button("较新一周", v -> calendar(days, today, span, offset - 7));
            int earliest = today;
            for (java.util.Iterator<String> it = days.keys(); it.hasNext();) {
                try { earliest = Math.min(earliest, Integer.parseInt(it.next())); }
                catch (NumberFormatException ignored) { continue; }
            }
            java.util.Calendar date = java.util.Calendar.getInstance();
            date.add(java.util.Calendar.DATE, -offset);
            for (int i = 0; i < 7; i++, date.add(java.util.Calendar.DATE, -1)) {
                int day = today - offset - i;
                StudyHistory.Totals d = StudyHistory.range(days, day, 1, false);
                String stamp = String.format(java.util.Locale.ROOT, "%tF", date);
                String state = d.state == 3 ? "追加" : d.state == 2 ? "完成" : d.state == 1 ? "部分完成" : day < earliest || t.days == 0 && days.length() == 0 ? "无记录" : "未学";
                if (d.days == 0) box.addView(a.grayTip(stamp + " · " + state), a.wrapGap(5));
                else button(stamp + " · " + state + "\n新学 " + d.fresh + " · 复习 " + d.review, v -> {
                    RoundList detail = new RoundList(a, round);
                    detail.dayView(stamp, d, days.optJSONObject(String.valueOf(day)));
                });
            }
            if (today - offset - 7 >= earliest) button("较早一周", v -> calendar(days, today, span, offset + 7));
            a.padInner(box);
            scroll.post(() -> scroll.scrollTo(0, 0));
        }
        void dayView(String stamp, StudyHistory.Totals totals, JSONObject rounds) {
            button("‹ 返回日历", v -> dialog.dismiss());
            box.addView(a.pageTitle(stamp), a.wrap());
            box.addView(a.grayTip(StudyHistory.describe(totals)), a.wrapGap(6));
            java.util.Set<Integer> ids = new java.util.LinkedHashSet<>();
            int n = 0;
            for (java.util.Iterator<String> it = rounds.keys(); it.hasNext();) {
                JSONObject item = rounds.optJSONObject(it.next());
                if (item == null) continue;
                RoundScores saved = RoundScores.unpack(item.optJSONArray("rows"), a.wWords.size());
                if (saved.rows.isEmpty()) continue;
                ids.addAll(saved.rows.keySet());
                button("记录 " + (++n) + " · " + saved.rows.size() + " 个词", v -> new RoundList(a, saved).show());
            }
            if (ids.isEmpty()) box.addView(a.grayTip("仅保留汇总，暂无可用明细"), a.wrap());
            else button("重练当天单词 · " + ids.size() + " 个", v -> {
                RoundList practice = new RoundList(a, round);
                practice.drill(new Drill(new java.util.ArrayList<>(ids)));
                practice.display();
            });
            a.padInner(box);
            display();
        }
        final MainActivity a;
        final RoundScores round;
        final android.widget.LinearLayout box;
        final android.widget.ScrollView scroll;
        final android.app.AlertDialog dialog;
        final String[] names = {"全部", "新学", "复习", "薄弱"};
        RoundList(MainActivity a, RoundScores round) {
            this.a = a; this.round = round;
            box = new android.widget.LinearLayout(a);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
            scroll = new android.widget.ScrollView(a);
            scroll.addView(box, a.wrap());
            a.tuneDialogScroll(scroll, box);
            WordPopup.background(a, scroll);
            dialog = new android.app.AlertDialog.Builder(a).setView(scroll).create();
            dialog.setOnDismissListener(d -> a.stopVoice());
        }
        void show() {
            render(0, 0);
            display();
        }
        void display() {
            a.tuneDialogWindow(dialog);
            a.showDialog(dialog);
            a.sizeDialog(dialog, 0.9f);
        }
        void button(String label, View.OnClickListener click) {
            TextView t = a.wordBtn(label, false);
            t.setSingleLine(false);
            t.setMaxLines(Integer.MAX_VALUE);
            t.setEllipsize(null);
            t.setOnClickListener(click);
            box.addView(t, a.wrapGap(8));
        }
        String grade(int q) { return q == 5 ? "通过" : q == 3 ? "模糊" : "未通过"; }
        // 单独自测只翻面核对，不进入学习队列，也不写入本轮评分。
        void practice(String head, String meaning) {
            box.addView(a.pageTitle("单词自测"), a.wrap());
            box.addView(a.grayTip("先回想释义 · 不计入学习进度"), a.wrapGap(4));
            button(head + " · 发音", v -> a.speakWord(head));
            TextView answer = a.grayTip(meaning);
            answer.setVisibility(View.GONE);
            box.addView(answer, a.wrapGap(6));
            button("查看释义", v -> {
                boolean reveal = answer.getVisibility() != View.VISIBLE;
                answer.setVisibility(reveal ? View.VISIBLE : View.GONE);
                ((TextView) v).setText(reveal ? "再练一次" : "查看释义");
                scroll.post(() -> scroll.scrollTo(0, 0));
            });
            button("返回列表", v -> dialog.dismiss());
            a.padInner(box);
            display();
        }
        void drill(Drill state) {
            a.stopVoice();
            box.removeAllViews();
            scroll.scrollTo(0, 0);
            button("‹ 返回总结", v -> dialog.dismiss());
            if (state.pos == state.ids.size()) {
                box.addView(a.pageTitle("巩固结束"), a.wrap());
                box.addView(a.grayTip("认识 " + (state.pos - state.skipped - state.retry.size())
                        + " · 待巩固 " + state.retry.size() + " · 跳过 " + state.skipped), a.wrap());
                if (!state.retry.isEmpty()) button("再练待巩固词", v -> drill(new Drill(state.retry)));
            } else {
                int id = state.ids.get(state.pos);
                box.addView(a.grayTip("巩固 " + (state.pos + 1) + " / " + state.ids.size() + " · 不计入计划"), a.wrap());
                JSONObject o = a.readWordLine(id);
                JSONObject c = o == null ? null : o.optJSONObject("content");
                JSONObject w = c == null ? null : c.optJSONObject("word");
                JSONObject body = w == null ? null : w.optJSONObject("content");
                org.json.JSONArray tr = body == null ? null : body.optJSONArray("trans");
                StringBuilder answer = new StringBuilder();
                for (int i = 0; tr != null && i < tr.length(); i++) {
                    JSONObject t = tr.optJSONObject(i);
                    if (t != null) answer.append(t.optString("tranCn")).append('\n');
                }
                String head = w == null ? "" : w.optString("wordHead");
                if (head.isEmpty() || answer.toString().trim().isEmpty()) {
                    button("词条不可用 · 跳过", v -> { if (state.advance(id, 0)) drill(state); });
                } else {
                    button(head + " · 发音", v -> a.speakWord(head));
                    button("查看释义", v -> {
                        v.setEnabled(false);
                        ((TextView)v).setText(answer.toString().trim());
                        for (int q : new int[]{5, 3, 1}) {
                            button(q == 5 ? "认识" : q == 3 ? "模糊" : "不认识", b -> {
                                if (state.advance(id, q)) drill(state);
                            });
                        }
                        a.padInner(box);
                    });
                    return;
                }
            }
            a.padInner(box);
        }
        void render(int filter, int start) {
            a.stopVoice();
            box.removeAllViews();
            java.util.List<Integer> ids = filtered(round, filter);
            button("‹ 返回总结", v -> dialog.dismiss());
            button("筛选：" + names[filter] + " · " + ids.size() + " 个 ▾", v -> {
                RoundList menu = new RoundList(a, round);
                for (int i = 0; i < names.length; i++) {
                    final int selected = i;
                    menu.button(names[i], item -> { menu.dialog.dismiss(); render(selected, 0); });
                }
                a.padInner(menu.box);
                menu.display();
            });
            if (ids.isEmpty()) box.addView(a.grayTip("此分类暂无单词"), a.wrap());
            if (start > 0) button("上一页", v -> render(filter, start - 12));
            int end = Math.min(start + 12, ids.size());
            for (int i = start; i < end; i++) {
                int id = ids.get(i);
                JSONObject o = a.readWordLine(id);
                JSONObject c = o == null ? null : o.optJSONObject("content");
                JSONObject w = c == null ? null : c.optJSONObject("word");
                if (w == null) { box.addView(a.grayTip("词条暂不可用"), a.wrap()); continue; }
                JSONObject body = w.optJSONObject("content");
                org.json.JSONArray tr = body == null ? null : body.optJSONArray("trans");
                JSONObject first = tr == null ? null : tr.optJSONObject(0);
                int[] row = round.rows.get(id);
                String head = w.optString("wordHead");
                button(head + (first == null ? "" : "\n" + first.optString("tranCn")), v -> a.showWordDetail(id));
                if (!head.isEmpty()) {
                    button("播放发音", v -> a.speakWord(head));
                    String meaning = first == null ? "" : first.optString("tranCn").trim();
                    if (!meaning.isEmpty()) button("单独自测", v -> new RoundList(a, round).practice(head, meaning));
                }
                String type = row[5] == 0 ? "分类未知" : names[row[5]];
                box.addView(a.grayTip(type + (row[2] == 1 ? " · 薄弱" : "") + " · " + row[3] + " 次\n首次"
                        + (row[4] == 1 ? "选择" : "自评") + grade(row[0]) + " · 最终" + grade(row[1])), a.wrap());
            }
            if (end < ids.size()) button("下一页", v -> render(filter, end));
            a.padInner(box);
            scroll.post(() -> scroll.scrollTo(0, 0));
        }
    }

    private JSONObject summary;

    static JSONObject settle(JSONObject old, String book, int day, RoundScores r) throws org.json.JSONException {
        if (r.rows.isEmpty() || book.isEmpty()) return null;
        if (old == null || old.optInt("v") != 1 || !book.equals(old.optString("book"))) old = new JSONObject();
        if (r.eventId.equals(old.optString("eventId"))) return old;
        long today = old.optInt("day") == day ? old.optLong("todayMs") : 0;
        return new JSONObject().put("v", 1).put("book", book).put("day", day)
                .put("eventId", r.eventId).put("scoresV2", r.pack())
                .put("activeMs", r.elapsed).put("todayMs", today + r.elapsed)
                .put("totalMs", old.optLong("totalMs") + r.elapsed)
                .put("words", old.optLong("words") + r.rows.size());
    }

    private void saveSummary() {
        summary = null;
        android.content.SharedPreferences.Editor edit = a.prefs.edit();
        if (a.curBook != null && (a.wBrush == null || !a.wBrush.startsWith("vocab:"))) edit.remove(WordSession.key(a.curBook.id));
        try {
            if (a.curBook == null || scores.rows.isEmpty()) return;
            String key = SUMMARY_KEY + a.curBook.id;
            JSONObject old = new JSONObject(a.prefs.getString(key, "{}"));
            JSONObject next = settle(old, a.curBook.id, a.todayDay(), scores);
            if (next == null) return;
            next.put("mode", a.wMode).put("brush", a.isBrush())
                    .put("fresh", a.wStatNewDone).put("review", a.wStatReviewDone)
                    .put("hard", a.wStatHard).put("streak", a.prefs.getInt("word_ci_streak", 0))
                    .put("tomorrow", a.countDueAt(a.todayDay() + 1));
            edit.putString(key, next.toString());
            summary = next;
        } catch (org.json.JSONException invalid) {
            a.toast("本轮总结未保存，原统计已保留");
        } finally { edit.apply(); }
    }

    static void appendTimes(StringBuilder out, JSONObject data) {
        if (data == null || data.optLong("words") <= 0) return;
        out.append("\n本机本书 · 已完成轮次");
        for (String key : new String[]{"todayMs", "totalMs"}) {
            long seconds = data.optLong(key) / 1000;
            out.append(key.equals("todayMs") ? "\n今日 " : " · 累计 ")
                    .append(seconds / 60).append(" 分 ").append(seconds % 60).append(" 秒");
        }
        out.append("\n平均每词 ").append(String.format(java.util.Locale.ROOT, "%.1f",
                data.optLong("totalMs") / 1000.0 / data.optLong("words"))).append(" 秒");
    }

    private void summaryCard(String title, CharSequence body) {
        if (body.length() == 0) return;
        TextView card = new TextView(a);
        card.setText(title + "\n" + body.toString().trim());
        card.setTextSize(a.m.subtitleSize);
        card.setTextColor(MainActivity.C_TEXT);
        card.setGravity(Gravity.CENTER);
        card.setLineSpacing(a.dp(2), 1.12f);
        card.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(a.dp(14));
        bg.setColor(MainActivity.C_PILL);
        card.setBackground(bg);
        a.wordStudyInner.addView(card, a.wrapGap(6));
    }

    void renderWordStudy(boolean finished) {
        showingResult = false;
        a.wordStudyInner.removeAllViews();
        a.wordStudyInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.backTarget()); }
        }), a.wrapM());

        int total = (a.wQueue == null) ? 0 : a.wQueue.length;
        // 今天这一轮「进行中」标记：至少背过一个词、且还有词没走完才算。
        studying = !finished && total > 0;
        if (studying && !a.isFinishing()) touchClock(); else pauseClock();
        // 误点追加后一个词没背就退出，不算开启这一轮。
        if (!a.isBrush()) {
            boolean shouldActive = !finished && total > 0 && hasProgress(a.wQueuePos, a.wCounted.size());
            if (WordDayStats.isRoundActive(a) != shouldActive) WordDayStats.setRoundActive(a, shouldActive);
        }
        if (finished || total == 0) {
            // 错词本是单独刷词，不算当天任务完成，也不计打卡
            TextView done = new TextView(a);
            done.setText(total == 0 ? "本次没有待学单词"
                    : a.isBrush() ? "专项练习完成"
                    : a.wMode == 1 ? "本次复习完成"
                    : a.wMode == 3 ? "追加学习完成" : "今日计划已完成");
            done.setTextSize(a.m.backSize);
            done.setTextColor(MainActivity.C_PRIMARY);
            done.setGravity(Gravity.CENTER);
            done.setPadding(0, a.dp(24), 0, a.dp(10));
            a.wordStudyInner.addView(done, a.wrap());
            TextView tip = new TextView(a);
            if (total == 0) {
                tip.setText("去设置里换一本词书，或者明天再来。");
            } else {
                StringBuilder sb = new StringBuilder();
                if (a.wStatReviewDone > 0) sb.append("复习 ").append(a.wStatReviewDone).append(" 个");
                if (a.wStatNewDone > 0) {
                    if (sb.length() > 0) sb.append(" · ");
                    sb.append("新学 ").append(a.wStatNewDone).append(" 个");
                }
                if (a.wStatHard > 0) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("未记住 ").append(a.wStatHard).append(" 次");
                }
                if (!a.isBrush()) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("连续打卡 ").append(a.prefs.getInt("word_ci_streak", 0)).append(" 天");
                }
                int tomorrowDue = a.countDueAt(a.todayDay() + 1);
                if (sb.length() > 0) sb.append("\n");
                sb.append("明日预计复习 ").append(tomorrowDue).append(" 个");
                if (a.wordDailyReview > 0 && tomorrowDue > a.wordDailyReview) {
                    sb.append("（先做 ").append(a.wordDailyReview).append(" 个）");
                }
                if (a.wStatHard > 0) sb.append("\n没记住的已经记进错词本");
                if (a.wStatNewDone > 0 && a.wordStats()[2] == 0) sb.append("\n全书新词已学完，继续按期复习");
                summaryCard("本轮学习", sb);
                StringBuilder results = new StringBuilder();
                scores.appendTo(results);
                summaryCard("作答表现", results);
                addDetails(a, a.wordStudyInner, scores);
                StringBuilder times = new StringBuilder();
                appendTimes(times, summary);
                summaryCard("有效用时", times);
            }
            tip.setTextSize(a.m.subtitleSize - 1f);
            tip.setTextColor(MainActivity.C_SUB);
            tip.setGravity(Gravity.CENTER);
            tip.setPadding(a.dp(12), 0, a.dp(12), a.dp(16));
            if (total == 0) a.wordStudyInner.addView(tip, a.wrap());
            TextView back = new TextView(a);
            back.setText("回到背单词");
            back.setTextSize(a.m.subtitleSize);
            back.setGravity(Gravity.CENTER);
            back.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
            back.setTextColor(MainActivity.C_PRIMARY);
            back.setBackground(a.clickBg(MainActivity.C_PILL));
            back.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { a.goBack(MainActivity.S_WORD_HOME); }
            });
            a.wordStudyInner.addView(back, a.wrapGap(6));
            a.padInner(a.wordStudyInner);
            return;
        }

        // 顶部进度：复习阶段和学习阶段各算各的，不再混成一个总数
        TextView prog = new TextView(a);
        String prefix;
        if (a.wStage == 0) {
            prefix = (a.wRound > 1) ? ("复习 · 第 " + a.wRound + " 遍 · ") : "复习 ";
        } else {
            prefix = "第 " + a.wRound + " 遍 · ";
        }
        prog.setText(prefix + (a.wQueuePos + 1) + " / " + total);
        prog.setTextSize(a.m.subtitleSize - 1f);
        prog.setTextColor(MainActivity.C_SUB);
        prog.setGravity(Gravity.CENTER);
        a.wordStudyInner.addView(prog, a.wrapGap(4));

        if (shouldQuiz(a.wCurIdx)) {
            renderWordQuiz();
        } else {
            renderSelfRateCard();
        }

        if (!a.online()) {
            a.wordStudyInner.addView(a.grayTip("离线模式：无法查看助记图片和收听单词发音"), a.wrapGap(6));
        }
        a.padInner(a.wordStudyInner);
    }

    /** 背过至少一次的词才出选择题；新词第一次见还是看卡片自评。 */
    private boolean shouldQuiz(int idx) {
        if (idx < 0) return false;
        if (!a.prefs.getBoolean("word_quiz", true)) return false;
        if (a.wMissed.contains(idx)) return false;   // 这轮答错过的，下次先给卡片看释义
        return WordProgress.started(a.wProg, idx);
    }

    /** 取一条中文释义，形如「n. 通道；进入」。随机起点：一个词多个词性时不再总显示第一条。 */
    private String firstMeaning(JSONObject cc) {
        if (cc == null) return "";
        JSONArray tr = cc.optJSONArray("trans");
        if (tr == null || tr.length() == 0) return "";
        int n = tr.length();
        int start = (int) (Math.random() * n);
        for (int k = 0; k < n; k++) {
            JSONObject t = tr.optJSONObject((start + k) % n);
            if (t == null) continue;
            String cn = t.optString("tranCn", "").trim();
            if (cn.length() == 0) continue;
            String pos = t.optString("pos", "").trim();
            return (pos.length() > 0 ? pos + " " : "") + cn;
        }
        return "";
    }

    /** 四选一的正确释义：多词性随机，但同一个词避免连续两次给同一条。 */
    private String meaningFor(int idx, JSONObject cc) {
        if (cc == null) return "";
        JSONArray tr = cc.optJSONArray("trans");
        if (tr == null || tr.length() == 0) return "";
        int n = tr.length();
        int start = (int) (Math.random() * n);
        Integer last = lastMeaning.get(idx);
        if (last != null && n > 1 && start == last.intValue()) start = (start + 1) % n;
        for (int k = 0; k < n; k++) {
            int i = (start + k) % n;
            JSONObject t = tr.optJSONObject(i);
            if (t == null) continue;
            String cn = t.optString("tranCn", "").trim();
            if (cn.length() == 0) continue;
            String pos = t.optString("pos", "").trim();
            lastMeaning.put(idx, i);
            return (pos.length() > 0 ? pos + " " : "") + cn;
        }
        return "";
    }

    /** 第 i 个词的第一条释义。 */
    private String meaningAt(int i) {
        JSONObject o = a.readWordLine(i);
        JSONObject w = (o == null) ? null : o.optJSONObject("content");
        if (w != null) w = w.optJSONObject("word");
        return firstMeaning(w == null ? null : w.optJSONObject("content"));
    }

    /** 随机找几个别的词的释义当干扰项（去重）。挑不满就返回已有的，按实际数量出题。 */
    private ArrayList<String> randomMeanings(int exclude, String avoid, int count) {
        ArrayList<String> out = new ArrayList<String>();
        int n = a.wWords.size();
        if (n < 16) return out;
        int tries = 0;
        while (out.size() < count && tries < 40) {
            tries++;
            int i = (int) (Math.random() * n);
            if (i == exclude) continue;
            String m = meaningAt(i);
            if (m.length() == 0 || m.equals(avoid) || out.contains(m)) continue;
            out.add(m);
        }
        return out;
    }

    /** 复习词的四选一：给英文，选正确的中文释义。点对算「认识」，点错算「不认识」。 */
    private void renderWordQuiz() {
        a.wQuizAnswered = false;
        a.wCardBox = null;              // 选择题不用那张可翻面的卡
        a.wFlipped = true;

        JSONObject o = a.readWordLine(a.wCurIdx);
        JSONObject word = (o == null) ? null : o.optJSONObject("content");
        JSONObject w = (word == null) ? null : word.optJSONObject("word");
        JSONObject cc = (w == null) ? null : w.optJSONObject("content");
        String head = (w == null) ? "" : w.optString("wordHead", "");
        a.wCurHead = head;

        final String right = meaningFor(a.wCurIdx, cc);
        ArrayList<String> wrongs = (right.length() == 0)
                ? new ArrayList<String>() : randomMeanings(a.wCurIdx, right, 3);
        if (right.length() == 0 || wrongs.isEmpty()) {
            renderSelfRateCard();     // 没释义或凑不出干扰项，退回自评
            return;
        }

        if (a.autoSpeakOn()) a.speakWord(head, true);

        // 题干：词 + 音标（静音时不出喇叭）
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(MainActivity.C_PILL);
        cbg.setCornerRadius(a.dp(16));
        card.setBackgroundDrawable(cbg);

        TextView tv = new TextView(a);
        tv.setText(head);
        tv.setTextSize(a.m.titleSize - 1f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Color.WHITE);
        tv.setGravity(Gravity.CENTER);
        card.addView(tv);

        String phone = (cc == null) ? "" : cc.optString("usphone", "");
        if (phone.length() == 0 && cc != null) phone = cc.optString("ukphone", "");
        LinearLayout phRow = new LinearLayout(a);
        phRow.setOrientation(LinearLayout.HORIZONTAL);
        phRow.setGravity(Gravity.CENTER);
        if (phone.length() > 0) {
            TextView ph = new TextView(a);
            ph.setText("/" + phone + "/");
            ph.setTextSize(a.m.subtitleSize);
            ph.setTextColor(MainActivity.C_SUB);
            if (!a.muteOn()) ph.setPadding(0, 0, a.dp(8), 0);
            phRow.addView(ph);
        }
        if (!a.muteOn()) {
            TextView spk = new TextView(a);
            spk.setPadding(a.dp(9), a.dp(7), a.dp(9), a.dp(7));
            spk.setBackground(a.clickBg(0xFF14384A));
            a.applyIconOnly(spk, "ic_volume", MainActivity.C_PRIMARY, 15);
            spk.setContentDescription("播放发音");
            spk.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    a.speakWord(a.wCurHead);
                }
            });
            phRow.addView(spk);
        }
        if (phRow.getChildCount() > 0) {
            LinearLayout.LayoutParams plp = a.wrap();
            plp.topMargin = a.dp(4);
            card.addView(phRow, plp);
        }
        a.wordStudyInner.addView(card, a.wrapGap(8));

        // 选项竖着排：圆屏横着放不下四个，竖着每个都是整行，点起来也准
        final int total = wrongs.size() + 1;
        final String[] opts = new String[total];
        a.wQuizAnswer = (int) (Math.random() * total);
        opts[a.wQuizAnswer] = right;
        int k = 0;
        for (int i = 0; i < total; i++) {
            if (i == a.wQuizAnswer) continue;
            opts[i] = wrongs.get(k++);
        }

        final TextView[] btns = new TextView[total];
        for (int i = 0; i < total; i++) {
            final int idx = i;
            TextView b = new TextView(a);
            b.setText((char) ('A' + i) + ". " + opts[i]);
            b.setTextSize(a.m.subtitleSize - 0.5f);
            b.setTextColor(MainActivity.C_TEXT);
            b.setGravity(Gravity.CENTER);
            b.setPadding(a.dp(10), a.dp(11), a.dp(10), a.dp(11));
            b.setBackground(a.pill(MainActivity.C_PILL));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (a.wQuizAnswered || pending != null) return;
                    a.wQuizAnswered = true;
                    a.vibrate();
                    boolean ok = (idx == a.wQuizAnswer);
                    for (int j = 0; j < btns.length; j++) {
                        if (btns[j] != null) btns[j].setClickable(false);
                    }
                    btns[idx].setTextColor(ok ? MainActivity.C_PRIMARY : 0xFFFF8A80);
                    btns[idx].setBackground(a.pill(ok ? 0xFF14384A : 0xFF3A1A1A));
                    if (!ok) {
                        btns[a.wQuizAnswer].setTextColor(MainActivity.C_PRIMARY);
                        btns[a.wQuizAnswer].setBackground(a.pill(0xFF14384A));
                    }
                    stageRating(ok ? 5 : 1, true, ok ? "答对了" : "答错了",
                            ok ? "" : "正确答案：" + opts[a.wQuizAnswer]);
                }
            });
            btns[i] = b;
            a.wordStudyInner.addView(b, a.wrapGap(5));
        }
    }

    /** 自评卡片：新词第一次见、或者这个课程关了选择题时走这里。 */
    private void renderSelfRateCard() {
        // 卡片区
        a.wCardBox = new LinearLayout(a);
        a.wCardBox.setOrientation(LinearLayout.VERTICAL);
        a.wCardBox.setPadding(a.dp(14), a.dp(16), a.dp(14), a.dp(16));
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(MainActivity.C_PILL);
        cbg.setCornerRadius(a.dp(16));
        a.wCardBox.setBackgroundDrawable(cbg);
        a.wordStudyInner.addView(a.wCardBox, a.wrapGap(10));
        renderWordCard();

        if (!a.wFlipped) {
            TextView reveal = a.wordBtn("查看释义", true);
            reveal.setOnClickListener(v -> {
                a.vibrate();
                a.wFlipped = true;
                renderWordStudy(false);
            });
            a.wordStudyInner.addView(reveal, a.wrapGap(8));
            return;
        }

        // 三档评分只出现在释义下方。
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        final String[] labels = {"不认识", "模糊", "认识"};
        final int[] qs = {1, 3, 5};
        final int[] colors = {0xFFFF8A80, 0xFFFFB74D, MainActivity.C_PRIMARY};
        for (int i = 0; i < labels.length; i++) {
            final int q = qs[i];
            TextView b = new TextView(a);
            b.setText(labels[i]);
            b.setTextSize(a.m.subtitleSize - 1f);
            b.setGravity(Gravity.CENTER);
            b.setPadding(a.dp(6), a.dp(9), a.dp(6), a.dp(9));
            b.setTextColor(colors[i]);
            b.setBackground(a.pill(q == 5 ? 0xFF14384A : MainActivity.C_PILL));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    rateWord(q);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = a.dp(3);
            lp.rightMargin = a.dp(3);
            bar.addView(b, lp);
        }
        a.wordStudyInner.addView(bar, a.wrapGap(6));
    }

    /** 只重画卡片内容（翻面/切词都不重建整页，避免滚动位置跳动）。 */
    private void renderWordCard() {
        if (a.wCardBox == null) return;
        a.wCardBox.removeAllViews();
        JSONObject o = a.readWordLine(a.wCurIdx);
        JSONObject word = (o == null) ? null : o.optJSONObject("content");
        JSONObject w = (word == null) ? null : word.optJSONObject("word");
        JSONObject cc = (w == null) ? null : w.optJSONObject("content");

        TextView head = new TextView(a);
        head.setText(w == null ? "（读取失败）" : w.optString("wordHead", ""));
        head.setTextSize(a.m.titleSize);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(Color.WHITE);
        head.setGravity(Gravity.CENTER);
        a.wCardBox.addView(head, a.wrap());

        final String headWord = (w == null) ? "" : w.optString("wordHead", "");
        a.wCurHead = headWord;

        // 音标 + 发音按钮同一行：只给音标不会读，按钮必须挨着它
        if (cc != null) {
            String phone = cc.optString("usphone", "");
            if (phone.length() == 0) phone = cc.optString("ukphone", "");
            LinearLayout phRow = new LinearLayout(a);
            phRow.setOrientation(LinearLayout.HORIZONTAL);
            phRow.setGravity(Gravity.CENTER);

            if (phone.length() > 0) {
                TextView ph = new TextView(a);
                ph.setText("/" + phone + "/");
                ph.setTextSize(a.m.subtitleSize);
                ph.setTextColor(MainActivity.C_SUB);
                ph.setPadding(0, 0, a.dp(8), 0);
                phRow.addView(ph);
            }

            if (!a.muteOn()) {
                TextView spk = new TextView(a);
                spk.setPadding(a.dp(9), a.dp(7), a.dp(9), a.dp(7));
                spk.setBackground(a.clickBg(0xFF14384A));
                a.applyIconOnly(spk, "ic_volume", MainActivity.C_PRIMARY, 15);
                spk.setContentDescription("播放发音");
                spk.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.speakWord(headWord);
                    }
                });
                phRow.addView(spk);
            }

            LinearLayout.LayoutParams plp = a.wrap();
            plp.topMargin = a.dp(4);
            a.wCardBox.addView(phRow, plp);
        }

        // 自动发音：卡片一出现就读一遍。翻面会再调一次 renderWordCard，靠 wAutoSpoken 挡住不重复响
        if (a.autoSpeakOn() && a.wCurIdx >= 0 && a.wAutoSpoken != a.wCurIdx) {
            a.wAutoSpoken = a.wCurIdx;
            a.speakWord(headWord, true);
        }

        if (!a.wFlipped) {
            return;
        }

        StringBuilder savedMeaning = new StringBuilder();
        JSONArray trans = (cc == null) ? null : cc.optJSONArray("trans");
        if (trans != null) {
            for (int i = 0; i < trans.length(); i++) {
                JSONObject t = trans.optJSONObject(i);
                if (t == null) continue;
                String pos = t.optString("pos", "");
                String cn = t.optString("tranCn", "");
                if (cn.length() == 0) continue;
                TextView tv = new TextView(a);
                tv.setText((pos.length() > 0 ? pos + "  " : "") + cn);
                if (savedMeaning.length() > 0) savedMeaning.append('\n');
                savedMeaning.append(tv.getText());
                tv.setTextSize(a.m.backSize - 1f);
                tv.setTextColor(MainActivity.C_TEXT);
                tv.setPadding(0, a.dp(6), 0, 0);
                a.wCardBox.addView(tv, a.wrap());
            }
        }

        PersonalLibrary.actions(a, a.wCardBox, headWord, savedMeaning.toString(), null);
        if (!showingResult && !a.isBrush() && !headWord.trim().isEmpty() && a.curBook != null) {
            final int index = a.wCurIdx;
            final String source = a.curBook.id;
            final RoundScores owner = scores;
            TextView known = a.wordBtn("标为熟词并跳过", false);
            known.setOnClickListener(v -> a.confirmAction("跳过「" + headWord + "」？",
                    "仅对当前词书生效，不评分、不清除进度。可在个人词库恢复。", "确认跳过", MainActivity.C_PRIMARY, () -> {
                if (!studying || pending != null || scores != owner || index != a.wCurIdx || a.curBook == null
                        || !source.equals(a.curBook.id) || a.screen != MainActivity.S_WORD_STUDY) return;
                try {
                    PersonalWords p = PersonalWords.load(a.prefs);
                    p.put(PersonalWords.familiar(source, a.wWords.get(index)), headWord);
                    p.save(a.prefs);
                    skipped = p.skipped(source, a.wWords);
                    a.wQueuePos++;
                    nextCard();
                } catch (org.json.JSONException invalid) { a.toast("熟词未保存"); }
            }));
            a.wCardBox.addView(known, a.wrapGap(5));
        }
        // 助记图：词条自带就用自己的；没有就查全局索引，任何词书的同一个词都能配上图
        String picUrl = (cc == null) ? "" : cc.optString("picture", "");
        if (picUrl.length() == 0) picUrl = a.picUrlFor(headWord);
        if (picUrl.length() > 0) a.addWordPicture(picUrl);

        JSONObject sen = (cc == null) ? null : cc.optJSONObject("sentence");
        JSONArray ss = (sen == null) ? null : sen.optJSONArray("sentences");
        if (ss != null && ss.length() > 0) {
            JSONObject s0 = ss.optJSONObject(0);
            if (s0 != null) {
                String en = s0.optString("sContent", "");
                String cn = s0.optString("sCn", "");
                if (en.length() > 0) {
                    TextView e1 = new TextView(a);
                    e1.setText(en);
                    e1.setTextSize(a.m.subtitleSize - 1f);
                    e1.setTextColor(0xFFB0BEC5);
                    e1.setPadding(0, a.dp(10), 0, 0);
                    a.wCardBox.addView(e1, a.wrap());
                }
                if (cn.length() > 0) {
                    TextView e2 = new TextView(a);
                    e2.setText(cn);
                    e2.setTextSize(a.m.subtitleSize - 2f);
                    e2.setTextColor(MainActivity.C_SUB);
                    a.wCardBox.addView(e2, a.wrap());
                }
            }
        }
    }

    /** 记忆曲线 1 → 2 → 4 → 7 → 15 → 30 → 60 天。q=5 认识 / 3 模糊 / 1 不认识。
     *  「不认识」不往后推，而是明天再见 + 本轮进重来池，当天就要再碰一次。 */
    static boolean hasProgress(int position, int counted) {
        return position > 0 || (position == 0 && counted > 0);
    }
    private boolean studying;
    void touchClock() {
        if (studying && a.canTimeStudy()) scores.tick(android.os.SystemClock.elapsedRealtime(), true);
    }
    void pauseClock() { scores.tick(android.os.SystemClock.elapsedRealtime(), false); }
    static final class RoundScores {
        String eventId = java.util.UUID.randomUUID().toString();
        boolean finished;
        long elapsed, last = -1;
        void tick(long now, boolean running) {
            if (last >= 0) elapsed += Math.min(60000L, Math.max(0L, now - last));
            last = running ? now : -1;
        }
        final java.util.LinkedHashMap<Integer, int[]> rows = new java.util.LinkedHashMap<>();
        final boolean partial;
        RoundScores(boolean partial) { this.partial = partial; }
        static final int UNKNOWN = 0, NEW = 1, REVIEW = 2;
        void record(int id, int q, boolean quiz, int source) {
            int[] row = rows.get(id);
            // 首次评分、末次评分、是否薄弱、作答次数、首次题型、首次作答前的分类。
            if (row == null) rows.put(id, row = new int[]{q, q, 0, 0, quiz ? 1 : 0, source});
            row[1] = q;
            if (q != 5) row[2] = 1;
            row[3]++;
        }
        org.json.JSONArray pack() {
            org.json.JSONArray out = new org.json.JSONArray().put(partial);
            for (int id : rows.keySet()) {
                org.json.JSONArray item = new org.json.JSONArray().put(id);
                for (int v : rows.get(id)) item.put(v);
                out.put(item);
            }
            return out;
        }
        static RoundScores unpack(org.json.JSONArray data, int size) {
            if (data == null || data.length() < 1 || data.length() > size + 1) return new RoundScores(true);
            RoundScores result = new RoundScores(data.optBoolean(0, true));
            for (int i = 1; i < data.length(); i++) {
                org.json.JSONArray item = data.optJSONArray(i);
                if (item == null || (item.length() != 6 && item.length() != 7)) return new RoundScores(true);
                int id = item.optInt(0, -1);
                if (id < 0 || id >= size || result.rows.containsKey(id)) return new RoundScores(true);
                int[] row = new int[6];
                for (int j = 0; j < item.length() - 1; j++) row[j] = item.optInt(j + 1, -1);
                if (row[5] < UNKNOWN || row[5] > REVIEW) return new RoundScores(true);
                if (!valid(row[0]) || !valid(row[1]) || row[2] < 0 || row[2] > 1 || row[3] < 1
                        || row[4] < 0 || row[4] > 1) return new RoundScores(true);
                result.rows.put(id, row);
            }
            return result;
        }
        static boolean valid(int q) { return q == 1 || q == 3 || q == 5; }
        void appendTo(StringBuilder out) {
            if (partial) out.append("\n仅统计本机续背后的作答");
            out.append("\n本轮有效用时 ").append(elapsed / 60000).append(" 分 ").append(elapsed / 1000 % 60).append(" 秒");
            if (rows.isEmpty()) { out.append("\n暂无作答数据"); return; }
            int[] total = new int[2], first = new int[2];
            int passed = 0, weak = 0, extra = 0;
            for (int[] row : rows.values()) {
                total[row[4]]++;
                if (row[0] == 5) first[row[4]]++;
                if (row[1] == 5) passed++;
                weak += row[2]; extra += row[3] - 1;
            }
            for (int i = 0; i < 2; i++) if (total[i] > 0) {
                out.append(i == 0 ? "\n首次自评认识 " : "\n选择题首次答对 ").append(first[i]).append('/').append(total[i])
                        .append(" · ").append(Math.round(100f * first[i] / total[i])).append('%');
            }
            out.append("\n最终通过率 ").append(Math.round(100f * passed / rows.size())).append('%')
                    .append("\n薄弱词 ").append(weak).append(" 个 · 加练 ").append(extra).append(" 次");
        }
    }
    private RoundScores scores = new RoundScores(false);
    static final class PendingRating {
        final RoundScores owner;
        final int id, day, position;
        final String book;
        final int q;
        final boolean quiz;
        final String title, detail;
        boolean resolved;
        boolean committed;
        PendingRating(RoundScores owner, int id, int day, int position, String book) {
            this(owner, id, day, position, book, 5, false, "答对了", "");
        }
        PendingRating(RoundScores owner, int id, int day, int position, String book,
                      int q, boolean quiz, String title, String detail) {
            this.owner = owner; this.id = id; this.day = day; this.position = position; this.book = book;
            this.q = q; this.quiz = quiz; this.title = title; this.detail = detail;
        }
        boolean take(RoundScores current, int index, int today, int pos, String currentBook) {
            if (resolved) return false;
            resolved = true;
            return owner == current && !owner.finished && id == index && day == today
                    && position == pos && book.equals(currentBook);
        }
    }
    private PendingRating pending;
    private boolean showingResult;
    void cancelAndRestoreRating() {
        if (pending == null) return;
        PendingRating ticket = pending;
        if (ticket.committed) {
            cancelRating();
            nextCard();
        } else {
            cancelRating();
            renderWordStudy(false);
        }
    }
    void cancelRating() {
        if (pending == null) return;
        pending.resolved = true;
        pending = null;
        showingResult = false;
        if (a.wQuizNext != null) a.wQuizHandler.removeCallbacks(a.wQuizNext);
        a.wQuizNext = null;
        a.wQuizAnswered = false;
    }
    private static String resultTitle(int q) { return q == 5 ? "答对了" : q == 3 ? "模糊" : "答错了"; }
    void rateWord(int q) { stageRating(q, false, resultTitle(q), ""); }
    private void stageRating(int q, boolean quiz, String title, String detail) {
        if (pending != null || !studying || a.curBook == null || scores.finished) return;
        PendingRating ticket = new PendingRating(scores, a.wCurIdx, a.todayDay(), a.wQueuePos,
                a.curBook.id, q, quiz, title, detail);
        pending = ticket;
        studying = false;
        pauseClock();
        renderResultPage(ticket);
        Runnable submit = () -> { if (pending == ticket) commitPending(ticket); };
        a.wQuizNext = submit;
        a.wQuizHandler.postDelayed(submit, 3000L);
    }
    private void commitPending(PendingRating ticket) {
        if (pending != ticket || ticket.committed) return;
        boolean valid = ticket.take(scores, a.wCurIdx, a.todayDay(), a.wQueuePos,
                a.curBook == null ? "" : a.curBook.id);
        if (!valid) {
            cancelRating();
            if (a.screen == MainActivity.S_WORD_STUDY) a.goBack(MainActivity.S_WORD_HOME);
            return;
        }
        applyRating(ticket.q, ticket.quiz);
        ticket.committed = true;
        saveLocalRound();
        if (a.screen == MainActivity.S_WORD_STUDY) renderResultPage(ticket);
    }
    private void continuePending(PendingRating ticket) {
        if (pending != ticket) return;
        if (!ticket.committed) {
            commitPending(ticket);
            if (pending != ticket) return;
        }
        cancelRating();
        nextCard();
    }
    private void renderResultPage(PendingRating ticket) {
        showingResult = true;
        a.wordStudyInner.removeAllViews();
        TextView back = a.makeBack("‹ 返回", v -> {
            if (pending != ticket) { a.goBack(MainActivity.S_WORD_HOME); return; }
            if (ticket.committed) { cancelRating(); nextCard(); }
            else { cancelRating(); renderWordStudy(false); }
        });
        a.wordStudyInner.addView(back, a.wrapM());
        TextView big = new TextView(a);
        big.setText(ticket.title);
        big.setTextSize(a.m.backSize + 8f);
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setGravity(Gravity.CENTER);
        big.setTextColor(ticket.q == 5 ? 0xFF66BB6A : ticket.q == 3 ? 0xFFFFB74D : 0xFFFF8A80);
        big.setPadding(0, a.dp(16), 0, a.dp(6));
        a.wordStudyInner.addView(big, a.wrapGap(4));
        if (!ticket.detail.isEmpty()) {
            TextView detail = a.grayTip(ticket.detail);
            detail.setGravity(Gravity.CENTER);
            a.wordStudyInner.addView(detail, a.wrapGap(6));
        }
        a.wCardBox = new LinearLayout(a);
        a.wCardBox.setOrientation(LinearLayout.VERTICAL);
        a.wCardBox.setPadding(a.dp(14), a.dp(14), a.dp(14), a.dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MainActivity.C_PILL);
        bg.setCornerRadius(a.dp(16));
        a.wCardBox.setBackgroundDrawable(bg);
        a.wFlipped = true;
        renderWordCard();
        a.wordStudyInner.addView(a.wCardBox, a.wrapGap(10));
        TextView next = a.wordBtn("继续下一题", true);
        next.setOnClickListener(v -> continuePending(ticket));
        a.wordStudyInner.addView(next, a.wrapGap(8));
        TextView undo = a.wordBtn(ticket.committed ? "撤销已超时" : "撤销上一次评分", false);
        if (ticket.committed) {
            undo.setTextColor(0xFF666666);
            undo.setEnabled(false);
        }
        undo.setOnClickListener(v -> {
            if (pending != ticket) return;
            if (ticket.committed) { a.toast("已超过撤销时间"); return; }
            cancelRating();
            renderWordStudy(false);
        });
        a.wordStudyInner.addView(undo, a.wrapGap(8));
        a.padInner(a.wordStudyInner);
        a.wordStudyScroll.scrollTo(0, 0);
    }
    private void rateWord(int q, boolean quiz) { applyRating(q, quiz); nextCard(); }
    private void applyRating(int q, boolean quiz) {
        int i = a.wCurIdx;
        int interval = a.progShort(i, 1);
        int reps = a.progByte(i, 5);
        int today = a.todayDay();
        boolean wasNew = (interval == 0 && reps == 0);
        ReviewEvidence.record(a, i, today, q, quiz, wasNew);
        WeakHistory.save(a.prefs, a.curBook.id, i, today, q);
        scores.record(i, q, quiz, a.wCounted.contains(i) ? RoundScores.UNKNOWN
                : wasNew ? RoundScores.NEW : RoundScores.REVIEW);

        if (q >= 3) {
            int next;
            if (interval <= 0) next = 1;
            else if (interval < 2) next = 2;
            else if (interval < 4) next = 4;
            else if (interval < 7) next = 7;
            else if (interval < 15) next = 15;
            else if (interval < 30) next = 30;
            else next = Math.min(60, interval * 2);
            // 模糊：不往后推，也不允许比原来更短（4→7/2=3 那种倒退没道理）
            if (q == 3 && interval > 0) next = Math.max(interval, Math.max(1, next / 2));
            interval = next;
            reps = Math.min(255, reps + 1);
            a.wMissed.remove(i);      // 看过卡片答对了，下次回到选择题
            // 「记住了」：新词第一次就点「认识」，说明没出现模糊 / 不认识
            if (wasNew && q == 5) a.setProgByte(i, 0, 1);
            // 复习时点「模糊」，不再算「记住了」
            if (q == 3) a.setProgByte(i, 0, 0);
        } else {
            // 记一次忘记（第 6 字节），明天再见，本轮还会在重来池里再出现
            a.setProgByte(i, 0, 0);   // 点过「不认识」，不再算「记住了」
            a.setProgByte(i, 6, Math.min(255, a.progByte(i, 6) + 1));
            reps = 0;
            interval = 1;
            addRetry(i);
            a.wMissed.add(i);         // 下一轮先给卡片看释义，不连着考
            a.wStatHard++;
            a.markReviewMiss(i);   // 记进错词本「今天」段
        }

        a.setProgShort(i, 1, interval);
        // 答对：按间隔排到将来；答错：到期日留「今天」，退出再进来它还会出现，
        // 直到全部阶段走完由 finishSession 统一推到明天
        a.setProgShort(i, 3, Math.min(65535, (q >= 3) ? (today + interval) : today));
        a.setProgByte(i, 5, reps);
        a.saveWordProgress();

        // 同一个词在重来轮里会再评一次，只按「第一次见到」记一笔
        if (a.wCounted.add(i)) {
            if (wasNew) { a.wStatNewDone++; a.bumpNewToday(); a.markNewLearned(i); }
            else {
                a.wStatReviewDone++;
                if (!a.isBrush() && a.wStage == 0) {
                    a.bumpReviewDone();
                    a.markReviewed(i);   // 记进「今天背了的词 · 今天复习的」
                }
            }
        }
        a.wQueuePos++;
        StudyHistory.save(a, scores);
    }
}
