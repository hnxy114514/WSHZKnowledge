package com.lizard.hsknowledge;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 测试版专用的「快速测试」页（S_TEST）。
 *
 * 每一项都会自动打开对应界面、等 3 秒检查是否正常显示，再自动回到本页给结果。
 * 失败时给错误代码，用户只报代码就能定位。
 *
 * 错误代码表（改代码时同步维护这里和 render() 末尾的提示）：
 *   E001 学科主页 / E002 背单词主页 / E003 错词本 / E004 背单词设置 /
 *   E005 单词搜索 / E006 云端同步页 / E007 学习页 /
 *   E010 今日统计 / E011 .prog 进度 / E012 词书文件 / E013 坚果云配置
 */
final class TestScreen {
    private final MainActivity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final java.util.ArrayList<Item> items = new java.util.ArrayList<Item>();
    private LinearLayout inner;
    private boolean running;

    private static final int C_OK = 0xFF7ED47E, C_FAIL = 0xFFFF7A7A, C_SKIP = 0xFFB0A080;

    private static class Item {
        final String code;
        TextView status;
        Item(String code) { this.code = code; }
    }

    TestScreen(MainActivity a) { this.a = a; }

    void build() {
        if (inner != null) return;      // 幂等：showScreen 的懒建和入口的 render 不能建两次
        OverScrollScrollView sc = new OverScrollScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(sc);
        inner = new LinearLayout(a);
        inner.setOrientation(LinearLayout.VERTICAL);
        sc.addView(inner);
        a.testScreen.addView(sc, a.lw());
        render();
    }

    void render() {
        if (inner == null) build();
        inner.removeAllViews();
        items.clear();
        inner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(MainActivity.S_SETTINGS); }
        }), a.wrapM());
        inner.addView(a.pageTitle("快速测试"), a.wrap());
        inner.addView(a.grayTip("测试版专用。点一项，程序会自动打开对应界面，3 秒后回来给结果。\n"
                + "出问题时把那行的错误代码（如 E003）告诉我就行，不用截图。"), a.wrap());

        section("界面能否打开");
        uiItem("E001", "学科主页", MainActivity.S_SUBJECT);
        uiItem("E002", "背单词主页", MainActivity.S_WORD_HOME);
        uiItem("E003", "错词本", MainActivity.S_WORD_VOCAB);
        uiItem("E004", "背单词设置", MainActivity.S_WORD_SETTINGS);
        uiItem("E005", "单词搜索", MainActivity.S_WORD_SEARCH);
        uiItem("E006", "云端同步页", MainActivity.S_WORD_SYNC);
        uiItem("E007", "学习页", MainActivity.S_WORD_STUDY);

        section("数据能否读取");
        dataItem("E010", "今日统计", "读今日新学/复习数、累计打卡天数");
        dataItem("E011", "词书进度", "读当前词书 .prog 的已学词数");
        dataItem("E012", "词书文件", "检查当前词书 .json / .idx 是否存在");
        dataItem("E013", "坚果云配置", "检查账号/密码/目录是否已绑定");

        inner.addView(a.grayTip("错误代码：E001 学科主页 / E002 背单词主页 / E003 错词本 / E004 设置 / "
                + "E005 搜索 / E006 云同步 / E007 学习页 / E010 今日统计 / E011 进度 / E012 词书文件 / E013 云配置"), a.wrap());
        a.padInner(inner);
    }

    private void section(String t) { inner.addView(a.sectionHeader(t), a.wrap()); }

    private void uiItem(final String code, final String name, final int target) {
        final Item it = new Item(code);
        items.add(it);
        TextView btn = a.wordBtn("测试 · " + name, false);
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (running) { a.toast("上一个测试还没结束，等一下"); return; }
                running = true;
                setStatus(it, "测试中，3 秒后回来…", MainActivity.C_SUB);
                a.showScreen(target);
                h.postDelayed(new Runnable() {
                    public void run() {
                        running = false;
                        if (target == MainActivity.S_WORD_STUDY && a.wQueue == null) {
                            setStatus(it, "跳过：今天没有要背的词（不算故障）", C_SKIP);
                        } else {
                            View v = a.screenView(target);
                            boolean ok = v != null && v.getVisibility() == View.VISIBLE
                                    && v.getWidth() > 0 && v.getHeight() > 0;
                            setStatus(it, ok ? "通过：界面正常" : "失败：界面为空或布局未完成", ok ? C_OK : C_FAIL);
                        }
                        a.showScreen(MainActivity.S_TEST);
                    }
                }, 3000);
            }
        });
        inner.addView(btn, a.wrapGap(4));
        it.status = a.grayTip("等待测试");
        inner.addView(it.status, a.wrap());
    }

    private void dataItem(final String code, final String name, final String what) {
        final Item it = new Item(code);
        items.add(it);
        TextView btn = a.wordBtn("检查 · " + name, false);
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runData(it); }
        });
        inner.addView(btn, a.wrapGap(4));
        it.status = a.grayTip(what);
        inner.addView(it.status, a.wrap());
    }

    private void runData(Item it) {
        try {
            String r;
            if ("E010".equals(it.code)) {
                r = "今日新学 " + WordDayStats.newCount(a) + " 个，复习 " + WordDayStats.reviewDone(a)
                        + " 个，累计打卡 " + a.checkinHistory().size() + " 天";
            } else if ("E011".equals(it.code)) {
                if (a.curBook == null) r = "当前没有选词书";
                else if (a.wProg == null || a.wProg.length == 0) r = "词书未加载，先去背单词主页";
                else r = "「" + a.curBook.name + "」已学 " + WordProgress.learnedCount(a.wProg, a.wWords.size())
                        + " / " + a.wWords.size() + " 词";
            } else if ("E012".equals(it.code)) {
                if (a.curBook == null) {
                    r = "当前没有选词书";
                } else {
                    boolean json = a.bookJson(a.curBook.id).exists(), idx = a.bookIdx(a.curBook.id).exists();
                    r = "json=" + (json ? "有" : "缺") + "，idx=" + (idx ? "有" : "缺");
                    if (!json || !idx) {
                        setStatus(it, "失败：" + r, C_FAIL);
                        return;
                    }
                }
            } else {
                if (!WordCloud.bound(a)) {
                    setStatus(it, "警告：坚果云未绑定（去「云端同步」绑定）", C_SKIP);
                    return;
                }
                r = "已绑定：" + WordCloud.accountLabel(a);
            }
            setStatus(it, "通过：" + r, C_OK);
        } catch (Throwable e) {
            setStatus(it, "失败：" + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " " + e.getMessage()), C_FAIL);
        }
    }

    private void setStatus(Item it, String text, int color) {
        if (it.status == null) return;
        it.status.setText(text);
        it.status.setTextColor(color);
    }
}
