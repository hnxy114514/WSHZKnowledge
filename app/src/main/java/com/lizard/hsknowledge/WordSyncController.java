package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 背单词的「自动同步 + 会话序列化」控制器。
 * 从 MainActivity 搬出来的纯逻辑：自动同步（进主页/回前台）、自动推送、会话 JSON 的生成与恢复。
 * UI 细节（进度框、toast、页面刷新）仍调用 MainActivity 的包可见方法；不持有静态引用。
 */
final class WordSyncController {
    private final MainActivity a;

    WordSyncController(MainActivity activity) {
        this.a = activity;
    }

    // ---------------- 会话 JSON ----------------

    String buildSessionJson() {
        // 刷词轮不保留进度、也不做会话同步：退出重进从第一个开始
        if (a.isBrush()) return null;
        try {
            JSONObject o = new JSONObject();
            o.put("book", a.curBook == null ? "" : a.curBook.id);
            o.put("stage", a.wStage);
            o.put("round", a.wRound);
            o.put("day", a.todayDay());   // 会话属于哪一天：跨天不续背
            o.put("pos", a.wQueuePos);
            o.put("dueCount", a.wDueCount);
            o.put("main", intArrayJson(a.wMainQueue));
            o.put("queue", intArrayJson(a.wQueue));
            o.put("retry", intArrayJson(a.wRetry, a.wRetryN));
            o.put("statDue", a.wStatDue);
            o.put("statFresh", a.wStatFresh);
            o.put("statNewDone", a.wStatNewDone);
            o.put("statReviewDone", a.wStatReviewDone);
            o.put("statHard", a.wStatHard);
            // 已评词/忘记词也要带：换设备接续后，重来轮不会把评过的词当新词再计一次
            o.put("counted", RoundState.toArray(a.wCounted));
            o.put("missed", RoundState.toArray(a.wMissed));
            // 没背到一半时 ts=0：云端有进行中的会话才拉得下来；serialize 时间不能当修改时间用
            boolean activeSession = WordSession.active(a.wQueue, a.wQueuePos,
                    !a.wCounted.isEmpty() || a.wStatNewDone + a.wStatReviewDone > 0);
            o.put("ts", activeSession ? (a.wSessionTs > 0 ? a.wSessionTs : System.currentTimeMillis()) : 0);
            o.put("active", activeSession);
            o.put("mode", a.wMode);
            return o.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    void applySession(String json) {
        if (json == null || a.curBook == null) return;
        // 正在背（或刷词）时绝不覆盖：同步是网络往返，回来时用户可能已经进了学习页，
        // 这时候换掉 wQueue 会让卡片和状态错位，接着评分还会把混合队列写进本地。
        if (a.screen == MainActivity.S_WORD_STUDY) return;
        try {
            JSONObject o = new JSONObject(json);
            if (!a.curBook.id.equals(o.optString("book"))) return;
            // 会话超过两天就过期：旧设备残留的会话不该把现在正在背的盖掉
            long ts = WordSession.ts(o);
            if (WordSession.expired(ts)) return;
            // 跨天不续背：昨天的会话今天不接，从头开新的一轮
            if (!WordSession.sameDay(o, a.todayDay())) return;
            int[] main = toIntArray(o.optJSONArray("main"));
            int[] queue = toIntArray(o.optJSONArray("queue"));
            int[] retry = toIntArray(o.optJSONArray("retry"));
            if (!inRange(main) || !inRange(queue) || !inRange(retry)) return;

            a.wSessionMode = WordSession.mode(o);
            a.wCounted.clear();
            a.wMissed.clear();
            RoundState.toSet(o.optJSONArray("counted"), a.wCounted);
            RoundState.toSet(o.optJSONArray("missed"), a.wMissed);
            a.wStage = (o.optInt("stage", 1) == 0) ? 0 : 1;
            a.wRound = Math.max(1, o.optInt("round", 1));
            a.wDueCount = o.optInt("dueCount", 0);
            a.wMainQueue = main;
            a.wQueue = queue;
            int pos = o.optInt("pos", 0);
            if (pos < 0 || pos > queue.length) return;   // 云端 JSON 被改坏时不接
            a.wQueuePos = pos;

            a.wRetryN = retry == null ? 0 : retry.length;
            a.wRetry = new int[Math.max(8, a.wRetryN + 8)];
            if (retry != null) System.arraycopy(retry, 0, a.wRetry, 0, retry.length);

            a.wStatDue = o.optInt("statDue", 0);
            a.wStatFresh = o.optInt("statFresh", 0);
            a.wStatNewDone = o.optInt("statNewDone", 0);
            a.wStatReviewDone = o.optInt("statReviewDone", 0);
            a.wStatHard = o.optInt("statHard", 0);
            a.wSessionTs = ts > 0 ? ts : System.currentTimeMillis();
            a.wSessionDay = a.todayDay();

            boolean active = o.optBoolean("active", true);
            a.wSessionRestored = active && a.wQueue != null && a.wQueuePos < a.wQueue.length;
        } catch (Throwable ignored) { }
    }

    // ---------------- 自动同步 ----------------

    void autoSyncHome() {
        if (!WordCloud.bound(a)) return;
        long now = System.currentTimeMillis();
        if (now - a.lastAutoSyncAt < 20000) return;   // 来回切页不重复打网络
        a.lastAutoSyncAt = now;

        final String session = buildSessionJson();
        a.runBg("autosynchome", new Runnable() {
            public void run() {
                String err = WordCloud.sync(a, a.dictDir(), session);
                if (err != null) a.noteFailure("word-sync", "pull", new Exception(err));
                final String pulled = WordCloud.takePulled();
                final int pulledBooks = WordCloud.takePulledCount();
                final boolean pulledToday = WordCloud.takeTodayChanged();
                final boolean pulledRhythm = WordCloud.takeRhythmChanged();
                if (err != null) {
                    if (pulledBooks > 0) a.postUi(new Runnable() {
                        public void run() {
                            a.reloadCurBookProgress();
                            a.wordIdxReady = false;
                            if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                        }
                    });
                    return;
                }
                if (pulled == null && pulledBooks == 0 && !pulledToday && !pulledRhythm) return;
                a.postUi(new Runnable() {
                    public void run() {
                        a.reloadCurBookProgress();
                        if (pulled != null) applySession(pulled);
                        a.wordDailyNew = Rhythm.dailyNew(a);
                        a.wordDailyReview = Rhythm.dailyReview(a);
                        a.toast("已同步云端的进度");
                        if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                        else if (a.screen == MainActivity.S_WORD_VOCAB) a.renderWordVocab();
                        else if (a.screen == MainActivity.S_WORD_SETTINGS) a.renderWordSettings();
                    }
                });
            }
        });
    }

    void autoSyncResume() {
        if (!WordCloud.bound(a)) return;
        long now = System.currentTimeMillis();
        if (now - a.lastResumeSyncAt < 30000) return;   // 频繁切前后台不重复打网络
        a.lastResumeSyncAt = now;
        final String session = buildSessionJson();
        final int atScreen = a.screen;
        a.runBg("autosyncresume", new Runnable() {
            public void run() {
                String err = WordCloud.sync(a, a.dictDir(), session);
                if (err != null) a.noteFailure("word-sync", "pull", new Exception(err));
                final String pulled = WordCloud.takePulled();
                final int pulledBooks = WordCloud.takePulledCount();
                final boolean pulledToday = WordCloud.takeTodayChanged();
                final boolean pulledRhythm = WordCloud.takeRhythmChanged();
                if (err != null) {
                    if (pulledBooks > 0) a.postUi(new Runnable() {
                        public void run() {
                            if (!a.alive()) return;
                            a.reloadCurBookProgress();
                            a.wordIdxReady = false;
                            if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                        }
                    });
                    return;
                }
                if (pulled == null && pulledBooks == 0 && !pulledToday && !pulledRhythm) return;
                a.postUi(new Runnable() {
                    public void run() {
                        if (!a.alive()) return;
                        a.reloadCurBookProgress();
                        if (atScreen != MainActivity.S_WORD_STUDY && pulled != null) applySession(pulled);
                        a.wordDailyNew = Rhythm.dailyNew(a);
                        a.wordDailyReview = Rhythm.dailyReview(a);
                        if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                        else if (a.screen == MainActivity.S_WORD_SYNC) a.renderWordSync();
                        else if (a.screen == MainActivity.S_WORD_VOCAB) a.renderWordVocab();
                        else if (a.screen == MainActivity.S_WORD_SETTINGS) a.renderWordSettings();
                    }
                });
            }
        });
    }

    void autoPush() {
        if (!WordCloud.bound(a)) return;
        long now = System.currentTimeMillis();
        if (now - a.lastPushAt < 8000) return;    // 来回切页、进出前后台别重复打网络
        a.lastPushAt = now;
        final String session = buildSessionJson();
        a.runBg("autopush", new Runnable() {
            public void run() {
                String err = WordCloud.push(a, a.dictDir(), session);
                if (err != null) a.noteFailure("word-sync", "push", new Exception(err));
                if (err != null) {
                    // 推失败（网络/坚果云 5xx）：下一轮自动同步立刻重试，别被 8 秒节流吞掉
                    a.lastPushAt = 0;
                }
            }
        });
    }

    /**
     * 退出学习页时用：和 autoPush 一样推一次，但把结果提示出来。
     * 提示复用自动同步那句「已同步云端的进度」；8 秒内刚推过（背完那一刻 finishSession 已经推了）
     * 就直接报成功，不重复打网络。没绑定坚果云不提示——没开同步的人不需要每次退出都被弹一句。
     */
    void autoPushFromStudy() {
        if (!WordCloud.bound(a)) return;
        long now = System.currentTimeMillis();
        if (now - a.lastPushAt < 8000) {
            a.toast("已同步云端的进度");
            return;
        }
        a.lastPushAt = now;
        final String session = buildSessionJson();
        a.runBg("autopushfromstudy", new Runnable() {
            public void run() {
                final String err = WordCloud.push(a, a.dictDir(), session);
                if (err != null) a.noteFailure("word-sync", "push", new Exception(err));
                a.postUi(new Runnable() {
                    public void run() {
                        if (!a.alive()) return;
                        if (err == null) {
                            a.toast("已同步云端的进度");
                        } else {
                            a.lastPushAt = 0;   // 失败别吃 8 秒节流，下次立刻重试
                            a.toast("同步失败：" + err);
                        }
                    }
                });
            }
        });
    }

    // ---------------- 小工具 ----------------

    private static JSONArray intArrayJson(int[] x) {
        return intArrayJson(x, x == null ? 0 : x.length);
    }

    private static JSONArray intArrayJson(int[] x, int n) {
        JSONArray arr = new JSONArray();
        if (x != null) {
            for (int i = 0; i < n && i < x.length; i++) arr.put(x[i]);
        }
        return arr;
    }

    private boolean inRange(int[] x) {
        if (x == null || a.wWords == null || a.wWords.isEmpty()) return true;
        for (int v : x) if (v < 0 || v >= a.wWords.size()) return false;
        return true;
    }

    private static int[] toIntArray(JSONArray arr) {
        if (arr == null) return null;
        int[] r = new int[arr.length()];
        for (int i = 0; i < r.length; i++) r[i] = arr.optInt(i, 0);
        return r;
    }
}
