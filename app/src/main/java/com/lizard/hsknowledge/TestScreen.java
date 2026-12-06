package com.lizard.hsknowledge;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 测试版专用的「快速测试」页（S_TEST）。
 *
 * 点一次「开始自动测试」，依次打开各界面（每项停 0.7 秒）检查是否正常，再跑数据检查，
 * 最后回到本页给汇总。用户只需要点一次，哪项失败点哪一行。
 *
 * 错误代码 = 出问题的位置，文案说明具体原因（改代码时同步维护这里和 render() 末尾的表）：
 *   E001 学科主页 / E002 背单词主页 / E003 错词本 / E004 背单词设置 /
 *   E005 单词搜索 / E006 云端同步页 / E007 学习页
 *   E010 今日统计 / E011 词书进度 / E012 词书文件 / E013 坚果云配置
 */
final class TestScreen {
    private final MainActivity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout inner;
    private boolean running;
    private long startedAt;
    private final List<Item> items = new ArrayList<Item>();

    private static final int C_OK = 0xFF7ED47E, C_FAIL = 0xFFFF7A7A;

    private static class Item {
        final String code;
        final String name;
        final int screen;      // -1 = 数据检查
        String text = "未测";
        int color = MainActivity.C_SUB;
        Item(String code, String name, int screen) {
            this.code = code;
            this.name = name;
            this.screen = screen;
        }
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

    private void initItems() {
        if (!items.isEmpty()) return;
        items.add(new Item("E001", "学科主页", MainActivity.S_SUBJECT));
        items.add(new Item("E002", "背单词主页", MainActivity.S_WORD_HOME));
        items.add(new Item("E003", "错词本", MainActivity.S_WORD_VOCAB));
        items.add(new Item("E004", "背单词设置", MainActivity.S_WORD_SETTINGS));
        items.add(new Item("E005", "单词搜索", MainActivity.S_WORD_SEARCH));
        items.add(new Item("E006", "云端同步页", MainActivity.S_WORD_SYNC));
        items.add(new Item("E007", "学习页", MainActivity.S_WORD_STUDY));
        items.add(new Item("E010", "今日统计", -1));
        items.add(new Item("E011", "词书进度", -1));
        items.add(new Item("E012", "词书文件", -1));
        items.add(new Item("E013", "坚果云配置", -1));
    }

    void render() {
        if (inner == null) build();
        initItems();
        inner.removeAllViews();
        inner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(MainActivity.S_SETTINGS); }
        }), a.wrapM());
        inner.addView(a.pageTitle("快速测试"), a.wrap());
        inner.addView(a.grayTip("点一次，程序自动测完所有项（约 6 秒）。"
                + "失败的那行会写清楚哪里出了什么问题，把那行的错误代码告诉我即可。"), a.wrap());

        int fail = 0;
        for (Item it : items) if (it.color == C_FAIL) fail++;
        if (startedAt > 0 && !running) {
            inner.addView(a.sectionHeader("上次结果"), a.wrap());
            inner.addView(a.grayTip("共 " + items.size() + " 项，失败 " + fail + " 项，用时 "
                    + String.format(java.util.Locale.US, "%.1f", (System.currentTimeMillis() - startedAt) / 1000.0)
                    + " 秒"), a.wrap());
            for (Item it : items) addResultRow(it);
        }

        TextView run = a.wordBtn(running ? "正在测试…" : "开始自动测试", true);
        run.setEnabled(!running);
        run.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (running) { a.toast("正在测试，等它跑完"); return; }
                runAll();
            }
        });
        inner.addView(run, a.wrapGap(6));

        inner.addView(a.grayTip("错误代码：E001 学科主页 / E002 背单词主页 / E003 错词本 / E004 设置 / "
                + "E005 搜索 / E006 云同步 / E007 学习页 / E010 今日统计 / E011 进度 / E012 词书文件 / E013 云配置"), a.wrap());
        a.padInner(inner);
    }

    private void addResultRow(Item it) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, a.dp(3), 0, a.dp(3));
        TextView t = new TextView(a);
        t.setText(it.code + "  " + it.name + "  ·  " + it.text);
        t.setTextColor(it.color);
        t.setTextSize(a.m.subtitleSize);
        row.addView(t);
        inner.addView(row, a.wrap());
    }

    private void runAll() {
        running = true;
        startedAt = System.currentTimeMillis();
        for (Item it : items) { it.text = "排队中…"; it.color = MainActivity.C_SUB; }
        render();
        runNext(0);
    }

    private void runNext(final int idx) {
        if (idx >= items.size()) { finish(); return; }
        final Item it = items.get(idx);
        if (it.screen >= 0) {
            it.text = "测试中…";
            a.showScreen(it.screen);
            h.postDelayed(new Runnable() {
                public void run() {
                    String err = checkUi(it.screen);
                    it.text = err == null ? "通过" : "失败：" + err;
                    it.color = err == null ? C_OK : C_FAIL;
                    runNext(idx + 1);
                }
            }, 700);
        } else {
            String r = runData(it.code);
            it.text = r;
            it.color = r.startsWith("通过") || r.startsWith("跳过") ? C_OK : C_FAIL;
            runNext(idx + 1);
        }
    }

    private void finish() {
        running = false;
        a.showScreen(MainActivity.S_TEST);
        render();
    }

    /** 返回 null = 通过；否则是具体原因。 */
    private String checkUi(int s) {
        View v = a.screenView(s);
        if (v == null) return "屏幕不存在";
        if (v.getVisibility() != View.VISIBLE) return "界面不可见";
        if (v.getWidth() <= 0 || v.getHeight() <= 0) return "界面尺寸为 0";
        if (s == MainActivity.S_SUBJECT && a.subjectList.sc.getChildCount() == 0) return "学科列表为空";
        if (s == MainActivity.S_WORD_HOME && a.wordHomeInner.getChildCount() == 0) return "主页内容为空";
        return null;
    }

    private String runData(String code) {
        try {
            if ("E010".equals(code)) {
                int n = WordDayStats.newCount(a), r = WordDayStats.reviewDone(a);
                if (n < 0 || r < 0) return "失败：读到的数是负数";
                return "通过：今日新学 " + n + "，复习 " + r;
            } else if ("E011".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                if (a.wProg == null) return "失败：进度没加载";
                if (a.wProg.length % 8 != 0) return "失败：进度长度 " + a.wProg.length + " 不是 8 的倍数";
                return "通过：已学 " + WordProgress.learnedCount(a.wProg, a.wWords.size())
                        + " / " + a.wWords.size();
            } else if ("E012".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                boolean json = a.bookJson(a.curBook.id).exists(), idx = a.bookIdx(a.curBook.id).exists();
                if (!json || !idx) return "失败：" + (json ? "" : "json 缺 ") + (idx ? "" : "idx 缺");
                return "通过：词书文件齐全";
            } else if ("E013".equals(code)) {
                if (!WordCloud.bound(a)) return "失败：没绑定坚果云";
                return "通过：" + WordCloud.accountLabel(a);
            }
        } catch (Throwable e) {
            return "失败：" + e.getClass().getSimpleName();
        }
        return "通过";
    }
}
