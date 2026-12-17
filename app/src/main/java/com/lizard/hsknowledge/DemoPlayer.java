package com.lizard.hsknowledge;

import android.animation.ValueAnimator;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ScrollView;
import android.widget.TextView;

/** 测试版专用：设置页「录屏演示」按钮 → 约 60 秒自动走完宣传脚本（自动切页 + 模拟点击）。
 *  入口只在 versionName 含 pre 时显示。问 AI 那段用内置示例问答（不联网、不写历史），
 *  背单词会真的点一次「认识」（会记进该词复习进度）。用户触摸屏幕 / 按返回键随时停止。 */
final class DemoPlayer {
    private static final String AI_Q = "这个公式怎么用？";
    private static final String AI_A = "口诀：**奇变偶不变，符号看象限**。\n"
            + "把 $\\frac{k\\pi}{2}\\pm\\alpha$ 中的 $\\alpha$ 看成锐角：\n"
            + "• $k$ 为奇数：$\\sin$ 与 $\\cos$ 互换；为偶数：不变；\n"
            + "• 符号看原函数在对应象限的正负。\n"
            + "例如：$\\sin(\\frac{\\pi}{2}-\\alpha)=\\cos\\alpha$。";

    private final MainActivity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean running;
    private ValueAnimator anim;

    DemoPlayer(MainActivity act) { a = act; }

    boolean isRunning() { return running; }

    void start() {
        stopInternal();
        running = true;
        a.demoSetSearchText("");
        a.demoPrefetchDaily();
        a.showScreen(MainActivity.S_SUBJECT);

        at(800, new Runnable() { public void run() { homeScroll(false); } });
        at(2500, new Runnable() { public void run() { homeScroll(true); } });
        at(3400, new Runnable() { public void run() { a.demoOpenSubjectByKey("math"); } });
        at(5000, new Runnable() { public void run() { a.demoOpenChild("第五章 三角函数"); } });
        at(6400, new Runnable() { public void run() { a.demoOpenChild("5.2 同角关系与诱导公式"); } });
        at(7800, new Runnable() { public void run() { a.demoOpenChild("诱导公式"); } });
        at(9000, new Runnable() { public void run() { detailScroll(); } });
        at(15000, new Runnable() { public void run() { aiOpen(); } });
        at(16300, new Runnable() { public void run() { aiQuestion(); } });
        at(17400, new Runnable() { public void run() { aiReply(); } });
        at(19500, new Runnable() { public void run() { aiScroll(); } });
        at(27000, new Runnable() { public void run() { a.showScreen(MainActivity.S_WORD_HOME); } });
        at(29000, new Runnable() { public void run() { wordStart(); } });
        at(31500, new Runnable() { public void run() { wordTap(0); } });
        at(34000, new Runnable() { public void run() { wordTap(1); } });
        at(38000, new Runnable() { public void run() { a.demoOpenDailyKind("phil", "哲思美句"); } });
        at(40500, new Runnable() { public void run() { dailyNext(); } });
        at(42500, new Runnable() { public void run() { a.demoOpenDailyKind("poem", "古诗文"); } });
        at(44500, new Runnable() { public void run() { dailyNext(); } });
        at(48000, new Runnable() { public void run() { a.showScreen(MainActivity.S_SEARCH); } });
        at(48500, new Runnable() { public void run() { a.demoSetSearchText("三"); } });
        at(49100, new Runnable() { public void run() { a.demoSetSearchText("三角"); } });
        at(52000, new Runnable() { public void run() { searchScroll(); } });
        at(54000, new Runnable() { public void run() { a.showScreen(MainActivity.S_SUBJECT); } });
        at(60000, new Runnable() { public void run() { finishNormal(); } });
    }

    /** 用户打断（按返回键 / 碰屏幕）：停下、回首页、清掉演示临时状态。 */
    void stopByUser() {
        boolean was = running;
        stopInternal();
        if (a.screen != MainActivity.S_SUBJECT) a.showScreen(MainActivity.S_SUBJECT);
        a.demoCleanupState();
        if (was) a.toast("演示已停止");
    }

    /** 页面销毁时只停定时器，不碰界面。 */
    void stopSilently() {
        if (!running && anim == null) return;
        stopInternal();
    }

    private void finishNormal() {
        stopInternal();
        a.demoCleanupState();
    }

    private void stopInternal() {
        running = false;
        h.removeCallbacksAndMessages(null);
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
    }

    private void at(long ms, final Runnable r) {
        h.postDelayed(new Runnable() {
            public void run() {
                if (!running) return;
                try {
                    r.run();
                } catch (Throwable t) {
                    a.log("DEMO", "step failed: " + t);
                }
            }
        }, ms);
    }

    // ---------- 时间线动作 ----------

    private void homeScroll(boolean toTop) {
        ScrollView sc = listScroll();
        if (sc == null) return;
        int target = toTop ? a.overDist()
                : sc.getScrollY() + Math.round(sc.getHeight() * 0.35f);
        animScroll(sc, target, toTop ? 600 : 1300);
    }

    private void detailScroll() {
        if (a.screen != MainActivity.S_DETAIL) return;
        ScrollView sc = a.scrollOf(MainActivity.S_DETAIL);
        if (sc == null) return;
        animScroll(sc, sc.getScrollY() + Math.round(sc.getHeight() * 0.85f), 2500);
    }

    private void aiOpen() {
        if (a.screen != MainActivity.S_DETAIL) return;
        a.openAiRef(AiScene.KNOWLEDGE, "诱导公式", null, null);
    }

    private void aiQuestion() {
        if (a.screen != MainActivity.S_AI_CHAT) return;
        a.aiChatScreenObj().demoInjectQuestion(AI_Q);
    }

    private void aiReply() {
        if (a.screen != MainActivity.S_AI_CHAT) return;
        a.aiChatScreenObj().demoInjectReply(AI_A);
    }

    private void aiScroll() {
        if (a.screen != MainActivity.S_AI_CHAT) return;
        ScrollView sc = a.aiChatScreenObj().aiChatScroll;
        if (sc == null) return;
        animScroll(sc, sc.getScrollY() + Math.round(sc.getHeight() * 0.8f), 2200);
    }

    private void wordStart() {
        if (a.screen != MainActivity.S_WORD_HOME) return;
        if (a.curBook == null || !a.bookDownloaded(a.curBook)) return;
        a.openWordStudy(0);
    }

    /** 背单词：自评卡点「认识」（第一次翻面、第二次评分）；四选一点正确选项。 */
    private void wordTap(int n) {
        if (a.screen != MainActivity.S_WORD_STUDY) return;
        if (a.wCardBox != null) {
            clickText(a.wordStudyInner, "认识", false);
            return;
        }
        if (n == 0) {
            clickText(a.wordStudyInner,
                    String.valueOf((char) ('A' + a.wQuizAnswer)) + ". ", true);
        }
    }

    private void dailyNext() {
        if (a.screen != MainActivity.S_DAILY) return;
        clickText(a.currentScreenView(), "下一句 ›", false);
    }

    private void searchScroll() {
        if (a.screen != MainActivity.S_SEARCH) return;
        MainActivity.SvList l = a.svOf(MainActivity.S_SEARCH);
        if (l == null) return;
        animScroll(l.sc, l.sc.getScrollY() + Math.round(l.sc.getHeight() * 0.55f), 1100);
    }

    // ---------- 工具 ----------

    private ScrollView listScroll() {
        ScrollView sc = a.scrollOf(a.screen);
        if (sc != null) return sc;
        MainActivity.SvList sl = a.svOf(a.screen);
        return sl == null ? null : sl.sc;
    }

    /** 带减速的平滑滚动（滚动内容用，不涉及表冠那套逻辑）。 */
    private void animScroll(final ScrollView sc, int targetY, long durationMs) {
        if (sc == null) return;
        View child = sc.getChildAt(0);
        int viewH = sc.getHeight() - sc.getPaddingTop() - sc.getPaddingBottom();
        int max = child == null ? 0 : Math.max(0, child.getHeight() - viewH);
        if (targetY < 0) targetY = 0;
        if (targetY > max) targetY = max;
        final int from = sc.getScrollY();
        if (from == targetY) return;
        if (anim != null) anim.cancel();
        ValueAnimator va = ValueAnimator.ofInt(from, targetY);
        va.setDuration(durationMs);
        va.setInterpolator(new DecelerateInterpolator(1.2f));
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator animation) {
                if (!running) return;
                sc.scrollTo(0, (Integer) animation.getAnimatedValue());
            }
        });
        anim = va;
        va.start();
    }

    /** 在当前可见界面里找一个文字按钮并真正点击它（performClick）。 */
    private static boolean clickText(View root, String text, boolean prefix) {
        return clickText(root, text, prefix, 0);
    }

    private static boolean clickText(View v, String text, boolean prefix, int depth) {
        if (v == null || depth > 18 || v.getVisibility() != View.VISIBLE) return false;
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            if (cs != null) {
                String s = cs.toString();
                boolean ok = prefix ? s.startsWith(text) : s.equals(text);
                if (ok && v.isEnabled()) {
                    v.performClick();
                    return true;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (clickText(g.getChildAt(i), text, prefix, depth + 1)) return true;
            }
        }
        return false;
    }
}
