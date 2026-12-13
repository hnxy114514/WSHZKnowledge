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

    void startWordSession(int mode) {
        if (!a.ensureWordIndex()) { a.toast("词书还没准备好"); return; }
        boolean stale = a.hasStaleRound();
        // 本地保存的未完成轮：接着背，不重新组队列（长按追加轮也先走这里）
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
                && (a.wSessionMode < 0 || mode == 3 || a.wSessionMode == mode)) {
            a.wSessionRestored = false;
            a.wMode = mode;
            a.showScreen(MainActivity.S_WORD_STUDY);
            nextCard();
            return;
        }
        buildWordQueue(mode);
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
        if (restoreLocalRound(src)) {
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
        a.wCounted.clear();
        a.wMissed.clear();
    }

    // ---- 本地轮状态：退出再进接着这一轮，不重新抽词 ----

    void saveLocalRound() {
        // 刷词轮本地也存一份（只作备份），但云端不推；重进时不接这份状态，从第一个开始
        // 一个词都没背就退出（刚点进来 / 长按开轮后误触）：不算开启这一轮，别留轮状态，
        // 否则主页会以为有进行中的轮、按钮一直蓝（v5.1.6）
        if (a.wQueue == null || a.wQueue.length == 0 || a.wQueuePos <= 0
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
            // 已评词/忘记词必须整份存：只按队列位置推会丢之前轮次的词，重来词会被当成新词（重复计数、变四选一）
            o.put("counted", RoundState.toArray(a.wCounted));
            o.put("missed", RoundState.toArray(a.wMissed));
            a.prefs.edit().putString("word_round_state", o.toString()).apply();
        } catch (Throwable ignored) { }
    }

    private boolean restoreLocalRound(String brushReq) {
        String raw = a.prefs.getString("word_round_state", "");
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
            if (queue.length == 0 || pos >= queue.length) { clearLocalRound(); return false; }
            int[] savedMain = toIntArray(o.optJSONArray("main"));
            int[] savedRetry = toIntArray(o.optJSONArray("retry"));
            if (!inRange(queue) || !inRange(savedMain) || !inRange(savedRetry)) {
                clearLocalRound();
                return false;
            }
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
            // 刷词轮只在刷同一来源时接着刷；普通轮不接刷词轮（反之亦然）。
            // 旧版本没有 brush 字段、用 mode 2/4/5/6 记刷词：这类状态直接丢弃。
            if (savedBrush.length() == 0 && (saved == 2 || saved == 4 || saved == 5 || saved == 6)) {
                clearLocalRound();
                return false;
            }
            if (brushReq != null) {
                if (!brushReq.equals(savedBrush)) return false;
            } else if (savedBrush.length() > 0) {
                return false;
            }
            a.wMode = saved;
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
        a.prefs.edit().remove("word_round_state").apply();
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
    private void buildWordQueue(int mode) {
        int n = a.wWords.size(), today = a.todayDay();
        ReviewQueue.Plan plan = ReviewQueue.build(a.wProg, n, today, mode,
                a.wordDailyReview, a.wordDailyNew, a.reviewDoneToday(), a.wordNewToday());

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

    /** 下一张卡。一轮走完还有「不认识」的，本阶段内再走一轮（最多 3 轮）；本阶段走完就切下一阶段。 */
    void nextCard() {
        if (a.wQueue == null) {
            finishSession();
            return;
        }
        if (a.wQueuePos >= a.wQueue.length) {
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
                finishSession();
                return;
            }
        }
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
        // 这一轮背完了：清掉本地轮状态，轮次 +1（第一轮/追加轮都算，每天最多 3 轮）
        int mode = a.wMode;
        clearLocalRound();
        if (!a.isBrush() && (mode == 0 || mode == 3)) {
            WordDayStats.bumpRound(a);
            WordDayStats.setPlanDone(a);
        }
        if (a.wMainQueue != null) {
            int today = a.todayDay();
            for (int k = 0; k < a.wMainQueue.length; k++) {
                int i = a.wMainQueue[k];
                if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) continue;
                if (a.progShort(i, 3) <= today) {
                    a.setProgShort(i, 3, Math.min(65535, today + 1));
                }
            }
            a.saveWordProgress();
        }
        // 背完自动推一次云端，换设备能接着背（没绑定就什么都不做）。
        // 必须走后台线程：原来直接调 WordCloud.push，主线程发网络会抛
        // NetworkOnMainThreadException，异常被 req() 吞掉就永远传不上去。
        a.autoPush();
        if (!a.isBrush()) a.clearCloudSession();   // 这轮已背完，云端别再留着「进行中」
        renderWordStudy(true);
    }

    void renderWordStudy(boolean finished) {
        a.wordStudyInner.removeAllViews();
        a.wordStudyInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.backTarget()); }
        }), a.wrapM());

        int total = (a.wQueue == null) ? 0 : a.wQueue.length;
        // 今天这一轮「进行中」标记：至少背过一个词、且还有词没走完才算。
        // 误触长按开轮后一个词没背就退出，不算开启这一轮（v5.1.6）。
        if (!a.isBrush()) {
            boolean shouldActive = !finished && total > 0 && a.wQueuePos > 0;
            if (WordDayStats.isRoundActive(a) != shouldActive) WordDayStats.setRoundActive(a, shouldActive);
        }
        if (finished || total == 0) {
            // 错词本是单独刷词，不算当天任务完成，也不计打卡
            if (total > 0 && !a.isBrush()) doCheckin();   // 刷词不计打卡
            TextView done = new TextView(a);
            done.setText(total == 0 ? "今天没有要背的词" : "今天的都背完了");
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
                if (a.wStatHard > 0) sb.append(" · ").append(a.wStatHard).append(" 次没记住");
                int tomorrowDue = a.countDueAt(a.todayDay() + 1);
                sb.append("\n明天要复习 ").append(tomorrowDue).append(" 个");
                if (a.wordDailyReview > 0 && tomorrowDue > a.wordDailyReview) {
                    sb.append("（先做 ").append(a.wordDailyReview).append(" 个）");
                }
                if (a.wStatHard > 0) sb.append("\n没记住的已经记进错词本");
                tip.setText(sb.toString());
                tip.setLineSpacing(a.dp(2), 1.2f);
            }
            tip.setTextSize(a.m.subtitleSize - 1f);
            tip.setTextColor(MainActivity.C_SUB);
            tip.setGravity(Gravity.CENTER);
            tip.setPadding(a.dp(12), 0, a.dp(12), a.dp(16));
            a.wordStudyInner.addView(tip, a.wrap());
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

        if (a.autoSpeakOn()) a.speakWord(head);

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
                    if (a.wQuizAnswered) return;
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
                    final boolean good = ok;
                    a.wQuizNext = new Runnable() {
                        public void run() {
                            if (a.screen != MainActivity.S_WORD_STUDY) return;
                            rateWord(good ? 5 : 1);
                        }
                    };
                    a.wQuizHandler.postDelayed(a.wQuizNext, ok ? 650 : 1700);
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
        a.wCardBox.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                // 只能展开，不能收回：收回去只会让人以为「还得再看一遍」
                if (a.wFlipped) return;
                a.wFlipped = true;
                renderWordCard();
                // 展开时再读一遍（自动发音开着才做）
                if (a.autoSpeakOn()) a.speakWord(a.wCurHead);
            }
        });
        a.wordStudyInner.addView(a.wCardBox, a.wrapGap(10));
        renderWordCard();

        // 三档评分：翻面前只给「看释义」，避免瞎点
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
                    if (!a.wFlipped) { a.wFlipped = true; renderWordCard(); return; }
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
            a.speakWord(headWord);
        }

        if (!a.wFlipped) {
            TextView hint = new TextView(a);
            hint.setText("轻点卡片看释义");
            hint.setTextSize(a.m.subtitleSize - 2f);
            hint.setTextColor(0xFF666666);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, a.dp(12), 0, a.dp(2));
            a.wCardBox.addView(hint, a.wrap());
            return;
        }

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
                tv.setTextSize(a.m.backSize - 1f);
                tv.setTextColor(MainActivity.C_TEXT);
                tv.setPadding(0, a.dp(6), 0, 0);
                a.wCardBox.addView(tv, a.wrap());
            }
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
    void rateWord(int q) {
        int i = a.wCurIdx;
        int interval = a.progShort(i, 1);
        int reps = a.progByte(i, 5);
        int today = a.todayDay();
        boolean wasNew = (interval == 0 && reps == 0);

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
        saveLocalRound();
        nextCard();
    }
}
