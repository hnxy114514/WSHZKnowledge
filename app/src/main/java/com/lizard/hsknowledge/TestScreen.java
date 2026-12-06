package com.lizard.hsknowledge;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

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
 *   E020 版本比较 / E021 今日队列 / E022 学习节奏 / E023 更新选版
 *
 * 约定：以后新加的「纯逻辑」都要进这里（E02x 起编号），让用户点一次就能测到，不用装两遍。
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
        items.add(new Item("E020", "版本比较", -1));
        items.add(new Item("E021", "今日队列", -1));
        items.add(new Item("E022", "学习节奏", -1));
        items.add(new Item("E023", "更新选版", -1));
        items.add(new Item("E030", "科目按钮", -1));
        items.add(new Item("E031", "每日一句入口", -1));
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
                + "E005 搜索 / E006 云同步 / E007 学习页 / E010 今日统计 / E011 进度 / E012 词书文件 / E013 云配置 / "
                + "E020 版本比较 / E021 今日队列 / E022 学习节奏 / E023 更新选版 / "
                + "E030 科目按钮 / E031 每日一句入口"), a.wrap());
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

    private JSONObject readAssetJson(String path) throws Exception {
        java.io.InputStream is = a.getAssets().open(path);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        return new JSONObject(bos.toString("UTF-8"));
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
            } else if ("E020".equals(code)) {
                if (Semver.compare("4.3.4pre6", "4.3.4") >= 0) return "失败：测试版应小于同号正式版";
                if (Semver.compare("4.3.4", "4.3.4pre6") <= 0) return "失败：正式版应大于同号测试版";
                if (Semver.compare("4.3.4pre5", "4.3.4pre6") >= 0) return "失败：pre5 应小于 pre6";
                if (Semver.compare("4.3.4", "4.3.4") != 0) return "失败：同版本应相等";
                return "通过：版本比较 4 条规则正确";
            } else if ("E021".equals(code)) {
                byte[] p = WordProgress.alloc(12);
                for (int i = 0; i < 12; i++) {
                    WordProgress.setInterval(p, i, 3);
                    WordProgress.setDue(p, i, 101);
                    WordProgress.setReps(p, i, 2);
                    WordProgress.setLapse(p, i, 1);
                }
                ReviewQueue.Plan plan = ReviewQueue.build(p, 12, 110, 0, 5, 10, 3, 0);
                if (plan.due.length != 2) return "失败：复习剩余额度应为 2，实际 " + plan.due.length;
                if (plan.reviewTotal != 5) return "失败：复习计划应为 5，实际 " + plan.reviewTotal;
                ReviewQueue.Plan q = ReviewQueue.build(WordProgress.alloc(12), 12, 110, 0, 50, 10, 0, 0);
                if (q.fresh.length != 10) return "失败：新词应取 10，实际 " + q.fresh.length;
                return "通过：复习剩余 2、计划 5、新词 10";
            } else if ("E022".equals(code)) {
                int[] x = Rhythm.accept(2000, 1000, 20, 60);
                if (x[0] != 20 || x[1] != 60) return "失败：云端更新时应应用";
                int[] y = Rhythm.accept(1000, 2000, 20, 60);
                if (y[0] != -1 || y[1] != -1) return "失败：云端旧时不应覆盖";
                return "通过：节奏校验正确";
            } else if ("E023".equals(code)) {
                if (!"v4.3.4pre6".equals(UpdatePolicy.chooseTag(true, "v4.3.4pre6", "v4.3.4")))
                    return "失败：测试通道应优先 beta";
                if (!"v4.3.4".equals(UpdatePolicy.chooseTag(false, "v4.3.3", "v4.3.4")))
                    return "失败：正式通道应取新版";
                return "通过：更新选版正确";
            } else if ("E030".equals(code)) {
                JSONObject en = readAssetJson("data/english.json");
                JSONObject subj = en.optJSONObject("subject");
                JSONArray feats = subj == null ? null : subj.optJSONArray("features");
                boolean ok = false;
                if (feats != null) {
                    for (int i = 0; i < feats.length(); i++) {
                        if ("wordbook".equals(feats.optString(i))) ok = true;
                    }
                }
                if (!ok) return "失败：english.json 没声明 wordbook 按钮";
                return "通过：英语按钮已声明";
            } else if ("E031".equals(code)) {
                JSONObject d = readAssetJson("data/chinese.json");
                JSONObject subj = d.optJSONObject("subject");
                JSONArray roots = subj == null ? null : subj.optJSONArray("nodes");
                JSONObject found = findNode(roots, "CH-04-03-03");
                if (found == null) return "失败：语文树里没有每日一句节点";
                JSONArray kids = found.optJSONArray("children");
                if (kids == null || kids.length() == 0) return "失败：每日一句节点没有入口";
                for (int i = 0; i < kids.length(); i++) {
                    JSONObject e = kids.optJSONObject(i);
                    if (e == null || e.optString("name").length() == 0
                            || e.optString("daily").length() == 0
                            || e.optString("action").length() == 0) {
                        return "失败：第 " + (i + 1) + " 个入口字段不全";
                    }
                }
                return "通过：每日一句入口 " + kids.length() + " 个（原位）";
            }
        } catch (Throwable e) {
            return "失败：" + e.getClass().getSimpleName();
        }
        return "通过";
    }

    private static JSONObject findNode(JSONArray nodes, String id) {
        if (nodes == null) return null;
        for (int i = 0; i < nodes.length(); i++) {
            JSONObject n = nodes.optJSONObject(i);
            if (n == null) continue;
            if (id.equals(n.optString("id"))) return n;
            JSONObject hit = findNode(n.optJSONArray("children"), id);
            if (hit != null) return hit;
        }
        return null;
    }
}
