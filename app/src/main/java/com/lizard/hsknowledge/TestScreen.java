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
 * 测试版专用的「快速测试」页（S_TEST）。规范见 docs/测试页规范与计划.md。
 *
 * 检查组（只读）：E001 学科数据 / E002 背单词主页 / E003 错词本 / E004 设置 /
 * E005 搜索 / E006 云同步 / E007 学习页 / E008 今日统计 / E009 词书进度 /
 * E010 词书文件 / E012 版本比较 / E013 今日队列 / E014 学习节奏 /
 * E015 更新选版 / E016 科目按钮 / E017 每日一句 / E018 缓存 / E019 行内公式 /
 * E020 AI 请求体 / E021 AI 关键词 / E022 AI 聊天页。
 *
 * 流程组（手动，只打勾）：E101 背单词 / E102 查词搜索 / E103 收藏+同步。
 *
 * 约定：纯逻辑都进检查组，用户点一次就能测到；失败行写清错误代码和原因。
 */
final class TestScreen {
    private final MainActivity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout inner;
    private boolean running;
    private boolean history;        // true = 正在看历史页
    private long startedAt;

    private final List<Check> checks = new ArrayList<Check>();
    private final List<Flow> flows = new ArrayList<Flow>();
    private final List<String> results = new ArrayList<String>();
    // 一次性测试：通过后关闭，直到下一版 scope 变化才重新出现
    private final java.util.Set<String> closed = new java.util.LinkedHashSet<String>();
    private java.util.Set<String> scope;      // null = 不限制（全部可测）
    private String scopeSince = "";

    private static final int C_OK = 0xFF7ED47E, C_FAIL = 0xFFFF7A7A;

    private static class Check {
        final String code, name;
        Check(String code, String name) { this.code = code; this.name = name; }
    }

    private static class Flow {
        final String code, name, steps;
        final int screen;       // 跳转屏幕，-1 = 无入口
        Flow(String code, String name, String steps, int screen) {
            this.code = code; this.name = name; this.steps = steps; this.screen = screen;
        }
    }

    TestScreen(MainActivity a) { this.a = a; }

    void build() {
        if (inner != null) return;      // 幂等：懒建和入口 render 不能建两次
        OverScrollScrollView sc = new OverScrollScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(sc);
        inner = new LinearLayout(a);
        inner.setOrientation(LinearLayout.VERTICAL);
        sc.addView(inner);
        a.testScreen.addView(sc, a.lw());
        render();
    }

    private void init() {
        if (!checks.isEmpty()) return;
        checks.add(new Check("E001", "学科数据"));
        checks.add(new Check("E002", "背单词主页"));
        checks.add(new Check("E003", "错词本"));
        checks.add(new Check("E004", "背单词设置"));
        checks.add(new Check("E005", "单词搜索"));
        checks.add(new Check("E006", "云同步"));
        checks.add(new Check("E007", "学习页"));
        checks.add(new Check("E008", "今日统计"));
        checks.add(new Check("E009", "词书进度"));
        checks.add(new Check("E010", "词书文件"));
        checks.add(new Check("E012", "版本比较"));
        checks.add(new Check("E013", "今日队列"));
        checks.add(new Check("E014", "学习节奏"));
        checks.add(new Check("E015", "更新选版"));
        checks.add(new Check("E016", "科目按钮"));
        checks.add(new Check("E017", "每日一句"));
        checks.add(new Check("E018", "缓存"));
        checks.add(new Check("E019", "行内公式"));
        checks.add(new Check("E020", "AI 请求体"));
        checks.add(new Check("E021", "AI 关键词"));
        checks.add(new Check("E022", "AI 聊天页"));
        checks.add(new Check("E023", "问 AI 场景"));
        checks.add(new Check("E024", "今天背了的词"));

        flows.add(new Flow("E101", "背单词",
                "打开学习页 → 翻面 → 点「认识/模糊/不认识」→ 返回；主页进度应 +1。",
                MainActivity.S_WORD_HOME));
        flows.add(new Flow("E102", "查词搜索",
                "搜索页输入 apple → 结果可点 → 详情能打开。",
                MainActivity.S_WORD_SEARCH));
        flows.add(new Flow("E103", "收藏+同步",
                "收藏一个节点 → 再取消 → 云同步页点一次同步（无报错）。",
                MainActivity.S_WORD_SYNC));
    }

    void render() {
        if (inner == null) build();
        init();
        loadScope();
        inner.removeAllViews();
        if (history) { renderHistory(); return; }

        inner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(MainActivity.S_SETTINGS); }
        }), a.wrapM());
        inner.addView(a.pageTitle("快速测试"), a.wrap());

        TestHistory.Record last = TestHistory.get().last();
        if (last != null && !running) {
            inner.addView(a.sectionHeader("上次结果"), a.wrap());
            inner.addView(a.grayTip("共 " + last.total + " 项，失败 " + last.failed + " 项，用时 "
                    + String.format(java.util.Locale.US, "%.1f", last.costMs / 1000.0) + " 秒"), a.wrap());
        }

        TextView run = a.wordBtn(running ? "正在检查…" : "开始自动检查", true);
        run.setEnabled(!running);
        run.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (running) { a.toast("正在检查，等它跑完"); return; }
                runAll();
            }
        });
        inner.addView(run, a.wrapGap(6));

        TextView hist = a.wordBtn("查看历史（" + TestHistory.get().all().size() + " 次）", false);
        hist.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { history = true; render(); }
        });
        inner.addView(hist, a.wrapGap(6));

        java.util.List<Integer> act = activeIndexes();
        inner.addView(a.sectionHeader("本次需复测（" + act.size() + " 项）"), a.wrap());
        if (act.isEmpty())
            inner.addView(a.grayTip("本次没有需要复测的项。相关代码下次改动时，会在新的预览版里重新出现。"), a.wrap());
        for (int idx : act) addCheckRow(checks.get(idx), idx < results.size() ? results.get(idx) : "未测");
        if (!closed.isEmpty()) {
            inner.addView(a.sectionHeader("已关闭（已验证）"), a.wrap());
            inner.addView(a.grayTip("点一行可以重新打开重测。"), a.wrap());
            for (int i = 0; i < checks.size(); i++)
                if (closed.contains(checks.get(i).code)) addClosedRow(i);
        }

        inner.addView(a.sectionHeader("流程（手动）"), a.wrap());
        for (Flow f : flows) addFlowRow(f);

        inner.addView(a.grayTip("失败行会写清错误代码和原因，把那行发我即可。"), a.wrap());
        a.padInner(inner);
    }

    /** 读 assets/test_scope.json：scope 缺省 = 全部可测；since 与当前版本不同则清空关闭记录。 */
    private void loadScope() {
        if (scope != null) return;
        JSONObject o = null;
        try { o = readAssetJson("test_scope.json"); } catch (Throwable ignored) { }
        if (o == null) { scope = null; return; }
        JSONArray arr = o.optJSONArray("scope");
        if (arr == null) { scope = null; return; }
        scope = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < arr.length(); i++) scope.add(arr.optString(i));
        scopeSince = o.optString("since", "");
        String closedSince = a.prefs.getString("test_closed_since", "");
        if (!scopeSince.equals(closedSince)) {
            closed.clear();      // 换了预览版或范围变了：旧的「已验证」作废，重新出现
            persistClosed();     // 同时把版本号写回，避免下次又读到旧集合
        } else {
            String raw = a.prefs.getString("test_closed", "");
            for (String s : raw.split(",")) if (s.trim().length() > 0) closed.add(s.trim());
        }
    }

    private void persistClosed() {
        StringBuilder sb = new StringBuilder();
        for (String c : closed) { if (sb.length() > 0) sb.append(','); sb.append(c); }
        a.prefs.edit().putString("test_closed", sb.toString())
                .putString("test_closed_since", scopeSince == null ? "" : scopeSince).apply();
    }

    private java.util.List<Integer> activeIndexes() {
        java.util.List<Integer> out = new ArrayList<Integer>();
        for (int i = 0; i < checks.size(); i++) {
            String code = checks.get(i).code;
            if (scope != null && !scope.contains(code)) continue;
            if (closed.contains(code)) continue;
            out.add(i);
        }
        return out;
    }

    private void addClosedRow(final int idx) {
        Check c = checks.get(idx);
        TextView t = new TextView(a);
        t.setText(c.code + "  " + c.name + "  · 已验证（点一下重新打开）");
        t.setTextColor(MainActivity.C_SUB);
        t.setTextSize(a.m.subtitleSize);
        t.setPadding(0, a.dp(3), 0, a.dp(3));
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closed.remove(checks.get(idx).code);
                persistClosed();
                render();
            }
        });
        inner.addView(t, a.wrap());
    }

    private void addCheckRow(Check c, String result) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, a.dp(3), 0, a.dp(3));
        TextView t = new TextView(a);
        t.setText(c.code + "  " + c.name + "  ·  " + result);
        t.setTextColor(isPass(result) ? C_OK : (result.startsWith("失败") ? C_FAIL : MainActivity.C_SUB));
        t.setTextSize(a.m.subtitleSize);
        row.addView(t);
        inner.addView(row, a.wrap());
    }

    private void addFlowRow(final Flow f) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, a.dp(4), 0, a.dp(4));
        final boolean done = a.prefs.getBoolean("test_manual_done_" + f.code, false);
        TextView t = new TextView(a);
        t.setText(f.code + "  " + f.name + (done ? "  · 已完成" : ""));
        t.setTextColor(done ? C_OK : MainActivity.C_TEXT);
        t.setTextSize(a.m.subtitleSize);
        box.addView(t);
        TextView tip = new TextView(a);
        tip.setText(f.steps);
        tip.setTextColor(MainActivity.C_SUB);
        tip.setTextSize(a.m.subtitleSize);
        box.addView(tip);
        TextView btn = a.wordBtn(done ? "标记为未完成" : "标记完成", false);
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.prefs.edit().putBoolean("test_manual_done_" + f.code, !done).apply();
                render();
            }
        });
        box.addView(btn, a.wrapGap(4));
        if (f.screen >= 0) {
            TextView go = a.wordBtn("去操作", false);
            go.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { a.showScreen(f.screen); }
            });
            box.addView(go, a.wrapGap(4));
        }
        inner.addView(box, a.wrapGap(4));
    }

    private void runAll() {
        init();
        loadScope();
        final java.util.List<Integer> act = activeIndexes();
        if (act.isEmpty()) {
            a.toast("本次没有需要复测的项");
            return;
        }
        running = true;
        history = false;
        startedAt = System.currentTimeMillis();
        boolean[] in = new boolean[checks.size()];
        for (int idx : act) in[idx] = true;
        results.clear();
        for (int i = 0; i < checks.size(); i++)
            results.add(in[i] ? "等待中…" : (closed.contains(checks.get(i).code) ? "已关闭" : "未测"));
        render();
        h.postDelayed(new Runnable() {
            public void run() {
                for (int idx : act) {
                    String r = runCheck(checks.get(idx).code);
                    results.set(idx, r);
                    if (isPass(r) && !r.startsWith("跳过")) {
                        closed.add(checks.get(idx).code);
                        persistClosed();
                    }
                }
                finish(act);
            }
        }, 60);
    }

    private void finish(java.util.List<Integer> act) {
        running = false;
        long cost = System.currentTimeMillis() - startedAt;
        int fail = 0;
        List<String> lines = new ArrayList<String>();
        for (int idx : act) {
            String r = results.get(idx);
            if (!isPass(r)) fail++;
            lines.add(checks.get(idx).code + " " + checks.get(idx).name + "  " + r);
        }
        TestHistory.get().add(new TestHistory.Record(
                new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date()),
                act.size(), fail, cost, lines));
        a.showScreen(MainActivity.S_TEST);
        render();
    }

    private static boolean isPass(String r) {
        return r != null && (r.startsWith("通过") || r.startsWith("跳过"));
    }

    private void renderHistory() {
        inner.addView(a.makeBack("‹ 返回测试", new View.OnClickListener() {
            public void onClick(View v) { history = false; render(); }
        }), a.wrapM());
        inner.addView(a.pageTitle("测试历史"), a.wrap());
        List<TestHistory.Record> all = TestHistory.get().all();
        if (all.isEmpty()) {
            inner.addView(a.grayTip("还没有记录，先跑一次自动检查。"), a.wrap());
            a.padInner(inner);
            return;
        }
        for (int i = 0; i < all.size(); i++) {
            TestHistory.Record rec = all.get(i);
            inner.addView(a.sectionHeader((i + 1) + ". " + rec.time + " · 通过 "
                    + (rec.total - rec.failed) + "/" + rec.total + " · "
                    + String.format(java.util.Locale.US, "%.1f", rec.costMs / 1000.0) + " 秒"), a.wrap());
            for (String line : rec.lines) {
                TextView t = new TextView(a);
                t.setText(line);
                boolean okLine = line.contains(" 通过") || line.contains(" 跳过");
                t.setTextColor(okLine ? MainActivity.C_SUB : C_FAIL);
                t.setTextSize(a.m.subtitleSize);
                t.setPadding(0, a.dp(1), 0, a.dp(1));
                inner.addView(t, a.wrap());
            }
        }
        a.padInner(inner);
    }

    /** 返回 null 才算通过；失败/跳过都要写明原因。 */
    private String runCheck(String code) {
        try {
            // 只读检查不应假设用户先打开过背单词页：先确保词书/索引/进度已加载
            if (a.wordBooks.isEmpty()) a.loadWordBooks();
            if (a.curBook != null && (a.wProg == null || a.wWords.isEmpty())) a.ensureWordIndex();
            if ("E001".equals(code)) {
                String[] list = a.getAssets().list("data");
                int ok = 0, total = 0;
                for (String f : list) {
                    if (!f.endsWith(".json") || "order.json".equals(f) || "daily.json".equals(f)) continue;
                    total++;
                    try {
                        JSONObject d = readAssetJson("data/" + f);
                        JSONObject subj = d.optJSONObject("subject");
                        if (subj != null && subj.optJSONArray("nodes") != null
                                && subj.optJSONArray("nodes").length() > 0) ok++;
                    } catch (Throwable ignored) { }
                }
                if (total == 0) return "失败：assets/data 下没有科目 JSON";
                if (ok < total) return "失败：只有 " + ok + "/" + total + " 个科目有节点";
                return "通过：" + ok + " 个科目";
            } else if ("E002".equals(code)) {
                if (a.wordBooks.isEmpty()) a.loadWordBooks();   // 首次进快速测试时可能还没加载
                if (a.wordBooks.isEmpty()) return "失败：词书列表为空";
                if (a.curBook == null) return "失败：还没选词书";
                return "通过：" + a.curBook.name + "（" + a.curBook.words + " 词）";
            } else if ("E003".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                if (a.wProg == null) return "失败：进度没加载";
                if (a.wProg.length != a.wWords.size() * 8)
                    return "失败：进度长度 " + a.wProg.length + " ≠ 词数×8 " + (a.wWords.size() * 8);
                int n = 0;
                for (int i = 0; i < a.wWords.size(); i++)
                    if (WordProgress.lapse(a.wProg, i) >= 2) n++;
                return "通过：反复错的词 " + n + " 个 · 今天没记住 " + a.reviewMissList().size() + " 个";
            } else if ("E004".equals(code)) {
                if (a.wordDailyNew < 0 || a.wordDailyNew > 200) return "失败：新词 " + a.wordDailyNew + " 超范围";
                if (a.wordDailyReview < 0 || a.wordDailyReview > 300) return "失败：复习 " + a.wordDailyReview + " 超范围";
                return "通过：新词 " + a.wordDailyNew + "、复习 " + a.wordDailyReview;
            } else if ("E005".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                if (!a.bookIdx(a.curBook.id).exists()) return "失败：搜索索引缺失";
                return "通过：索引存在";
            } else if ("E006".equals(code)) {
                if (!WordCloud.bound(a)) return "跳过：未绑定坚果云";
                return "通过：" + WordCloud.accountLabel(a);
            } else if ("E007".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                if (a.wWords.size() == 0) return "失败：词表为空（先下载词书）";
                return "通过：" + a.wWords.size() + " 个词头";
            } else if ("E008".equals(code)) {
                int n = WordDayStats.newCount(a), r = WordDayStats.reviewDone(a);
                if (n < 0 || r < 0) return "失败：读到的数是负数";
                return "通过：今日新学 " + n + "，复习 " + r;
            } else if ("E009".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                if (a.wProg == null) return "失败：进度没加载";
                if (a.wProg.length % 8 != 0) return "失败：进度长度 " + a.wProg.length + " 不是 8 的倍数";
                return "通过：已学 " + WordProgress.learnedCount(a.wProg, a.wWords.size())
                        + " / " + a.wWords.size();
            } else if ("E010".equals(code)) {
                int n = 0;
                for (MainActivity.WordBook b : a.wordBooks) {
                    if (!a.bookDownloaded(b)) continue;
                    n++;
                    if (!a.bookJson(b.id).exists() || !a.bookIdx(b.id).exists())
                        return "失败：" + b.id + " 缺 json/idx";
                    if (a.bookJson(b.id).length() <= 0) return "失败：" + b.id + " 的 json 是空文件";
                }
                if (n == 0) return "跳过：还没有下载词书";
                return "通过：" + n + " 本词书文件齐全";
            } else if ("E012".equals(code)) {
                if (Semver.compare("4.3.4pre6", "4.3.4") >= 0) return "失败：测试版应小于同号正式版";
                if (Semver.compare("4.3.4", "4.3.4pre6") <= 0) return "失败：正式版应大于同号测试版";
                if (Semver.compare("4.3.4pre5", "4.3.4pre6") >= 0) return "失败：pre5 应小于 pre6";
                if (Semver.compare("4.3.4", "4.3.4") != 0) return "失败：同版本应相等";
                return "通过：版本比较 4 条规则正确";
            } else if ("E013".equals(code)) {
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
            } else if ("E014".equals(code)) {
                int[] x = Rhythm.accept(2000, 1000, 20, 60);
                if (x[0] != 20 || x[1] != 60) return "失败：云端更新时应应用";
                int[] y = Rhythm.accept(1000, 2000, 20, 60);
                if (y[0] != -1 || y[1] != -1) return "失败：云端旧时不应覆盖";
                return "通过：节奏校验正确";
            } else if ("E015".equals(code)) {
                if (!"v4.3.4pre6".equals(UpdatePolicy.chooseTag(true, "v4.3.4pre6", "v4.3.4")))
                    return "失败：测试通道应优先 beta";
                if (!"v4.3.4".equals(UpdatePolicy.chooseTag(false, "v4.3.3", "v4.3.4")))
                    return "失败：正式通道应取新版";
                return "通过：更新选版正确";
            } else if ("E016".equals(code)) {
                JSONObject en = readAssetJson("data/english.json");
                JSONObject subj = en.optJSONObject("subject");
                JSONArray feats = subj == null ? null : subj.optJSONArray("features");
                boolean ok = false;
                if (feats != null) {
                    for (int i = 0; i < feats.length(); i++)
                        if ("wordbook".equals(feats.optString(i))) ok = true;
                }
                if (!ok) return "失败：english.json 没声明 wordbook 按钮";
                return "通过：英语按钮已声明";
            } else if ("E017".equals(code)) {
                JSONObject d = readAssetJson("data/chinese.json");
                JSONObject subj = d.optJSONObject("subject");
                JSONObject found = findNode(subj == null ? null : subj.optJSONArray("nodes"), "CH-04-03-03");
                if (found == null) return "失败：语文树里没有每日一句节点";
                JSONArray kids = found.optJSONArray("children");
                if (kids == null || kids.length() == 0) return "失败：每日一句节点没有入口";
                for (int i = 0; i < kids.length(); i++) {
                    JSONObject e = kids.optJSONObject(i);
                    if (e == null || e.optString("name").length() == 0
                            || e.optString("daily").length() == 0
                            || e.optString("action").length() == 0)
                        return "失败：第 " + (i + 1) + " 个入口字段不全";
                }
                return "通过：每日一句入口 " + kids.length() + " 个（原位）";
            } else if ("E018".equals(code)) {
                java.io.InputStream is = a.getAssets().open("kb_cache.bin");
                int n = is.available();
                is.close();
                if (n <= 0) return "跳过：没有缓存文件";
                return "通过：" + n + " 字节";
            } else if ("E019".equals(code)) {
                List<EquationParser.Tok> t = EquationParser.parse("x^2");
                if (t.size() != 2 || t.get(1).kind != EquationParser.SUP) return "失败：上标 x^2 解析错";
                t = EquationParser.parse("H_2O");
                if (t.size() != 3 || t.get(1).kind != EquationParser.SUB) return "失败：下标 H_2O 解析错";
                t = EquationParser.parse("**重点**");
                if (t.size() != 1 || t.get(0).kind != EquationParser.BOLD) return "失败：重点解析错";
                String blk = "" + EquationParser.F_BEG + "a" + EquationParser.F_MID + "b" + EquationParser.F_END;
                t = EquationParser.parse(blk);
                if (t.size() != 1 || t.get(0).kind != EquationParser.BLOCK) return "失败：分式块解析错";
                return "通过：公式解析 4 项规则正确";
            } else if ("E020".equals(code)) {
                JSONObject b = AiClient.buildBody("m", new JSONArray(), 0.7f, 100, 1, 0);
                if (!"m".equals(b.optString("model"))) return "失败：model 没写进请求体";
                if (!b.optBoolean("stream")) return "失败：stream 应为 true";
                if (b.optInt("max_tokens") != 100) return "失败：max_tokens 不对";
                if (!"medium".equals(b.optString("reasoning_effort"))) return "失败：思考强度不对";
                JSONObject b2 = AiClient.buildBody("m", new JSONArray(), 0.7f, 100, 1, 2);
                if (b2.has("max_tokens") || b2.has("temperature")) return "失败：降级请求不该带参数";
                return "通过：请求体字段正确";
            } else if ("E021".equals(code)) {
                if (AiContext.parseRelatedKeys("【相关:等比数列|公式】").size() != 1) return "失败：关键词解析/过滤不对";
                if (AiContext.score("等比数列", "2.1 等比数列", false) != 910) return "失败：标题打分不对";
                if (!"正文".equals(AiContext.stripRelatedTag("正文【相关:a|b】"))) return "失败：标签剔除不对";
                java.util.Map<String, String> v = new java.util.HashMap<String, String>();
                v.put("name", "等比数列");
                if (!"知识点：等比数列".equals(AiContext.expand("知识点：{name}", v))) return "失败：模板展开不对";
                return "通过：关键词/打分/模板 4 项正确";
            } else if ("E022".equals(code)) {
                if (a.aiChatScreen == null) return "失败：AI 聊天页没构建";
                if (AiClient.parseSseLine("data: [DONE]") == null
                        || !AiClient.parseSseLine("data: [DONE]").done) return "失败：SSE 解析不对";
                if (!"auth".equals(AiClient.classifyHttp(401))) return "失败：错误分类不对";
                return "通过：聊天页/SSE/错误分类正确";
            } else if ("E023".equals(code)) {
                String[] scenes = {AiScene.KNOWLEDGE, AiScene.TRANSLATION, AiScene.EXAMPLE, AiScene.WORD, AiScene.SENTENCE};
                int ok = 0;
                for (String s : scenes) if (AiScene.defaultTemplate(s).length() > 0) ok++;
                if (ok != scenes.length) return "失败：场景模板不全（" + ok + "/" + scenes.length + "）";
                java.util.Map<String, String> v = AiScene.vars(AiScene.KNOWLEDGE, "1.3 等比数列", "数学", "数列", "正文",
                        null, null, null, null, null, null, null, null);
                String ref = AiScene.render(AiScene.defaultTemplate(AiScene.KNOWLEDGE), v);
                if (!ref.contains("1.3 等比数列") || !ref.contains("正文")) return "失败：引用没有展开";
                if (a.curSubject == null) return "失败：当前科目为空";
                return "通过：" + ok + " 个场景模板可用，引用展开正常";
            } else if ("E024".equals(code)) {
                if (a.curBook == null) return "跳过：没有选词书";
                java.util.ArrayList<Integer> learned = a.reviewNewIds();
                java.util.ArrayList<Integer> reviewed = a.reviewReviewedIds();
                for (int i = 0; i < learned.size(); i++) {
                    int idx = learned.get(i);
                    if (idx < 0 || idx >= a.wWords.size()) return "失败：新学清单越界 " + idx;
                }
                for (int i = 0; i < reviewed.size(); i++) {
                    int idx = reviewed.get(i);
                    if (idx < 0 || idx >= a.wWords.size()) return "失败：复习清单越界 " + idx;
                    if (learned.contains(Integer.valueOf(idx))) {
                        return "失败：词 " + idx + " 同时出现在新学和复习清单";
                    }
                }
                return "通过：新学 " + learned.size() + " 个 · 复习 " + reviewed.size() + " 个";
            }
        } catch (Throwable e) {
            return "失败：" + e.getClass().getSimpleName() + "：" + e.getMessage();
        }
        return "失败：未知检查项 " + code;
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
