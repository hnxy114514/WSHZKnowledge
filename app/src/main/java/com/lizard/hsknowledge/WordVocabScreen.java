package com.lizard.hsknowledge;

import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/**
 * 错词本页。
 *
 * 两段，各自独立：
 *  -「今天不认识的」：今天点过「不认识/模糊」的词（WordDayStats 的今日清单，带日期、跨天作废）。
 *    可以刷；刷完仍留在这里，第二天自动清空。
 *  -「反复错的词」：累计忘过 2 次以上的词（.prog 第 6 字节 lapse ≥ 2）。
 *    可以刷；刷完仍留在这里，只有点行右侧「移出」才会消失。
 *
 * 两段允许重叠：今天忘到两次的词，两边都会出现。
 * 数据只从 WordProgress / WordDayStats 读，不另存列表。
 * 页面只负责产出内容，屏幕容器和「五处数组」仍由 MainActivity 注册。
 */
final class WordVocabScreen {
    private final MainActivity a;

    WordVocabScreen(MainActivity a) { this.a = a; }

    void build() {
        a.wordVocabScroll = new OverScrollScrollView(a);
        a.wordVocabScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordVocabScroll);
        a.wordVocabInner = new LinearLayout(a);
        a.wordVocabInner.setOrientation(LinearLayout.VERTICAL);
        a.wordVocabScroll.addView(a.wordVocabInner);
        a.wordVocabScreen.addView(a.wordVocabScroll, a.lw());
    }

    void render() {
        a.wordVocabInner.removeAllViews();
        a.wordVocabInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.backTarget()); }
        }), a.wrapM());
        a.wordVocabInner.addView(a.pageTitle("错词本"), a.wrap());

        if (!a.ensureWordIndex()) {
            a.wordVocabInner.addView(a.grayTip("词书还没准备好，先去设置里下载一本。"), a.wrap());
            return;
        }

        WeakHistory.Groups g = new WeakHistory.Groups();
        java.util.Set<Integer> today = new java.util.HashSet<>(missToday());
        java.util.Set<Integer> repeated = new java.util.HashSet<>(a.vocabIndexes());
        int day = a.todayDay();
        for (int i = 0; i < a.wWords.size(); i++) {
            if (a.progShort(i, 1) == 0 && a.progByte(i, 6) == 0) continue;
            String raw = a.prefs.getString(WeakHistory.key(a.curBook.id, i), null);
            g.add(i, raw == null ? null : WeakHistory.decode(raw), day, today.contains(i), repeated.contains(i));
        }
        a.wordVocabInner.addView(a.grayTip(g.all.isEmpty() ? "暂无错词" : "共 " + g.all.size() + " 个 · 分类可重叠，合计已去重。连续三个学习日答对后列为已巩固。跨日记录仅保存在本机。"), a.wrap());
        group("全部错词", g.all, false);
        group("今天不认识", g.missed, false);
        group("今天仅模糊", g.fuzzy, false);
        group("今日未分类", g.legacy, false);
        group("累计遗忘至少两次", g.repeated, true);
        group("跨日薄弱", g.across, false);
        group("已巩固", g.stable, false);
        a.padInner(a.wordVocabInner);
    }

    private void group(String title, java.util.Set<Integer> ids, boolean removable) {
        if (ids.isEmpty()) return;
        TextView toggle = a.wordBtn(title + " · " + ids.size(), false);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setVisibility(View.GONE);
        a.wordVocabInner.addView(toggle, a.wrapGap(6));
        a.wordVocabInner.addView(box, a.wrap());
        toggle.setOnClickListener(v -> {
            box.setVisibility(box.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            if (box.getChildCount() > 0) return;
            ArrayList<Integer> words = new ArrayList<>(ids);
            for (int n : new int[]{0, 10, 20}) {
                if (n > words.size()) continue;
                TextView b = a.wordBtn(n == 0 ? "练习全部" : "随机 " + n + " 个", n == 0);
                b.setOnClickListener(x -> train(n == 0 ? words : WeakHistory.sample(words, n)));
                box.addView(b, a.wrapGap(5));
            }
            android.widget.EditText count = new android.widget.EditText(a);
            count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            count.setHint("数量 1–" + words.size());
            count.setTextSize(a.m.subtitleSize);
            count.setTextColor(MainActivity.C_TEXT);
            count.setHintTextColor(MainActivity.C_SUB);
            box.addView(count, a.wrap());
            TextView custom = a.wordBtn("按数量随机练习", false);
            custom.setOnClickListener(x -> {
                int n;
                try { n = Integer.parseInt(count.getText().toString()); }
                catch (NumberFormatException invalid) { n = 0; }
                if (n < 1 || n > words.size()) { a.toast("请输入 1 到 " + words.size()); return; }
                train(WeakHistory.sample(words, n));
            });
            box.addView(custom, a.wrapGap(5));
            more(box, words, removable, 0);
        });
    }
    private void more(LinearLayout box, ArrayList<Integer> words, boolean removable, int start) {
        int end = Math.min(start + 15, words.size());
        for (int i = start; i < end; i++) box.addView(vocabRow(words.get(i), removable), a.wrapGap(6));
        if (end >= words.size()) return;
        TextView next = a.wordBtn("加载更多", false);
        next.setOnClickListener(v -> { box.removeView(next); more(box, words, removable, end); });
        box.addView(next, a.wrapGap(6));
    }
    private void train(ArrayList<Integer> ids) {
        a.openWordStudyBrush("vocab:selection", MainActivity.toInts(ids));
    }

    /** 今天没记住的词。进度已被手动移除（整词归零）的词要滤掉：
     *  云端 today 清单是并集，可能把刚移出的词又并回来。 */
    private ArrayList<Integer> missToday() {
        ArrayList<Integer> out = new ArrayList<Integer>();
        ArrayList<Integer> raw = a.reviewMissList();
        for (int k = 0; k < raw.size(); k++) {
            int idx = raw.get(k);
            if (idx < 0 || idx >= a.wWords.size()) continue;
            if (a.progByte(idx, 6) > 0 || a.progShort(idx, 1) > 0) out.add(idx);
        }
        return out;
    }

    /** 错词一行：左边词 + 第一条释义，右边忘了几次。点开看完整词条；
     *  removable 的行长按可移出错词本。 */
    private View vocabRow(final int idx, boolean removable) {
        JSONObject o = a.readWordLine(idx);
        JSONObject w = (o == null) ? null : o.optJSONObject("content");
        if (w != null) w = w.optJSONObject("word");
        JSONObject cc = (w == null) ? null : w.optJSONObject("content");
        final String head = (w == null) ? ("#" + idx) : w.optString("wordHead", "#" + idx);

        String mean = "";
        JSONArray tr = (cc == null) ? null : cc.optJSONArray("trans");
        if (tr != null && tr.length() > 0) {
            JSONObject t = tr.optJSONObject(0);
            if (t != null) mean = (t.optString("pos", "") + " " + t.optString("tranCn", "")).trim();
        }

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(12), a.dp(9), a.dp(12), a.dp(9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MainActivity.C_PILL);
        bg.setCornerRadius(a.dp(12));
        row.setBackgroundDrawable(bg);

        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);

        TextView t1 = new TextView(a);
        t1.setText(head);
        t1.setTextSize(a.m.backSize - 1f);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setTextColor(MainActivity.C_TEXT);
        left.addView(t1);

        if (mean.length() > 0) {
            TextView t2 = new TextView(a);
            t2.setText(mean);
            t2.setTextSize(a.m.subtitleSize - 2f);
            t2.setTextColor(MainActivity.C_SUB);
            t2.setSingleLine(true);
            t2.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(t2);
        }
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = new LinearLayout(a);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER_VERTICAL);

        TextView cnt = new TextView(a);
        cnt.setText("忘 " + a.progByte(idx, 6) + " 次");
        cnt.setTextSize(a.m.subtitleSize - 2.5f);
        cnt.setTextColor(0xFFFF8A80);
        cnt.setGravity(Gravity.END);
        right.addView(cnt);

        if (removable) {
            TextView rm = new TextView(a);
            rm.setText("移出");
            rm.setTextSize(a.m.subtitleSize - 2.5f);
            rm.setTextColor(MainActivity.C_PRIMARY);
            rm.setGravity(Gravity.END);
            rm.setPadding(0, a.dp(2), 0, 0);
            rm.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    askRemove(idx, head);
                }
            });
            right.addView(rm);
        }
        row.addView(right);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.showWordDetail(idx);
            }
        });
        return row;
    }

    /** 移出确认：整词归零 + 立刻上传云端清理清单（见 MainActivity.removeFromVocab）。 */
    private void askRemove(final int idx, String head) {
        a.confirmAction("移出错词本？",
                "「" + head + "」会从错词本消失，这个词的学习进度也会清零（当作没学过）。",
                "确认移出", 0xFFFF8A80, new Runnable() {
                    public void run() {
                        a.prefs.edit().remove(WeakHistory.key(a.curBook.id, idx)).apply();
                        a.removeFromVocab(idx);
                        render();
                    }
                });
    }
}
