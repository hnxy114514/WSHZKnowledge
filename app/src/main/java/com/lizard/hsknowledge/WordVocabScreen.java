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

        final ArrayList<Integer> missToday = missToday();
        final ArrayList<Integer> list = a.vocabIndexes();

        if (missToday.isEmpty() && list.isEmpty()) {
            a.wordVocabInner.addView(a.grayTip("错词本还是空的。今天点过「不认识 / 模糊」的词会进「今天不认识的」；"
                    + "累计忘过两次以上的词会进「反复错的词」。"), a.wrap());
            a.padInner(a.wordVocabInner);
            return;
        }

        // 两段各用一个卡片框，标题前有彩色竖条：蓝=今天的，红=反复错的，一眼分得开
        if (!missToday.isEmpty()) {
            LinearLayout day = sectionBox("今天不认识的", missToday.size(), MainActivity.C_PRIMARY);
            day.addView(a.grayTip("当天点过「不认识 / 模糊」的词。可以刷，刷完仍留在这里，明天自动清空。"),
                    a.wrapGap(6));
            day.addView(brushBtn("刷这些词（" + missToday.size() + " 个）", 4), a.wrapGap(8));
            for (int i = 0; i < missToday.size(); i++) {
                day.addView(vocabRow(missToday.get(i), false), a.wrapGap(6));
            }
            a.wordVocabInner.addView(day, a.wrapGap(14));
        } else {
            a.wordVocabInner.addView(a.grayTip("今天还没有点「不认识 / 模糊」的词。"), a.wrap());
        }

        if (!list.isEmpty()) {
            LinearLayout again = sectionBox("反复错的词", list.size(), 0xFFFF8A80);
            again.addView(a.grayTip("累计忘过两次以上的词。可以刷，刷完仍留在这里；"
                    + "点右侧「移出」可以把它拿掉，该词进度会清零。"), a.wrapGap(6));
            again.addView(brushBtn("刷反复错的词（" + list.size() + " 个）", 2), a.wrapGap(8));
            for (int i = 0; i < list.size(); i++) {
                again.addView(vocabRow(list.get(i), true), a.wrapGap(6));
            }
            a.wordVocabInner.addView(again, a.wrapGap(14));
        } else {
            a.wordVocabInner.addView(a.grayTip("反复错的词还没有。累计忘过两次以上才会收进这里。"), a.wrap());
        }
        a.padInner(a.wordVocabInner);
    }

    /** 一段的外框：深色卡片 + 左侧彩色竖条 + 段名和数量。两段靠这个分界。 */
    private LinearLayout sectionBox(String title, int count, int accent) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MainActivity.C_CARD);
        bg.setCornerRadius(a.dp(16));
        bg.setStroke(a.dp(1), (accent & 0x00FFFFFF) | 0x33000000);
        box.setBackgroundDrawable(bg);
        box.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        View bar = new View(a);
        GradientDrawable barBg = new GradientDrawable();
        barBg.setColor(accent);
        barBg.setCornerRadius(a.dp(2));
        bar.setBackgroundDrawable(barBg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(a.dp(4), a.dp(16));
        blp.rightMargin = a.dp(7);
        head.addView(bar, blp);

        TextView name = new TextView(a);
        name.setText(title);
        name.setTextSize(a.m.subtitleSize + 1f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(accent);
        head.addView(name);

        TextView cnt = new TextView(a);
        cnt.setText(count + " 个");
        cnt.setTextSize(a.m.subtitleSize - 2f);
        cnt.setTextColor(MainActivity.C_SUB);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = a.dp(6);
        head.addView(cnt, clp);

        box.addView(head, a.wrap());
        return box;
    }

    /** 一键刷词按钮：mode 2 = 错词本，mode 4 = 今天不认识的。 */
    private TextView brushBtn(String text, final int mode) {
        TextView b = a.wordBtn(text, true);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.openWordStudy(mode);
            }
        });
        return b;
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
                        a.removeFromVocab(idx);
                        render();
                    }
                });
    }
}
