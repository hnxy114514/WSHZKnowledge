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
 * 两块内容：
 *  -「今天没记住」：今天背词时点过「不认识/模糊」的词，只读，不再做一键回顾
 *    （背词时的重来轮已经帮用户回顾过一遍）；
 *  -「反复忘的」：进度第 6 字节（累计忘的次数）≥ 2 的词，可一键刷；
 *    刷的时候连续两次点「认识」才移出，中途点「模糊/不认识」会重新计数。
 *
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

        // 今天没记住的：只做查看，不再单独做一键回顾（背词时的重来轮已经回顾过了）
        final ArrayList<Integer> missToday = a.reviewMissList();
        if (!missToday.isEmpty()) {
            a.wordVocabInner.addView(a.sectionHeader("今天没记住（" + missToday.size() + " 个）"), a.wrap());
            a.wordVocabInner.addView(a.grayTip("今天背词时点「不认识/模糊」的词，只做查看；"
                    + "背词时的重来轮已经帮你回顾过。"), a.wrap());
            for (int i = 0; i < missToday.size(); i++) {
                int idx = missToday.get(i);
                if (idx >= 0 && idx < a.wWords.size()) {
                    a.wordVocabInner.addView(vocabRow(idx), a.wrapGap(4));
                }
            }
        }

        final ArrayList<Integer> list = vocabIndexes();
        if (list.isEmpty()) {
            a.wordVocabInner.addView(a.grayTip(missToday.isEmpty()
                    ? "错词本还是空的。今天点「不认识」或「模糊」的词会显示在「今天没记住」里；"
                    + "连着忘两次以上的词会进「反复忘的」，刷会了自动移出。"
                    : "反复忘的词还没有。连着忘两次以上才会收进这里。"), a.wrap());
            a.padInner(a.wordVocabInner);
            return;
        }

        a.wordVocabInner.addView(a.sectionHeader("反复忘的（" + list.size() + " 个）"), a.wrap());
        a.wordVocabInner.addView(a.grayTip("连着忘两次以上的词会收进这里；刷这些词时连续两次点「认识」"
                + "才算刷会、自动移出（中途点「模糊/不认识」会重新计数）。"),
                a.wrap());

        TextView brush = a.wordBtn("刷这些词（" + list.size() + " 个）", true);
        brush.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.openWordStudy(2);
            }
        });
        a.wordVocabInner.addView(brush, a.wrapGap(8));

        for (int i = 0; i < list.size(); i++) {
            a.wordVocabInner.addView(vocabRow(list.get(i)), a.wrapGap(4));
        }
        a.padInner(a.wordVocabInner);
    }

    /** 忘过 2 次以上的词。清一色从进度第 6 字节读，不另存列表。 */
    private ArrayList<Integer> vocabIndexes() {
        ArrayList<Integer> list = new ArrayList<Integer>();
        for (int i = 0; i < a.wWords.size(); i++) if (a.progByte(i, 6) >= 2) list.add(i);
        return list;
    }

    /** 错词一行：左边词 + 第一条释义，右边忘了几次。点开看完整词条。 */
    private View vocabRow(final int idx) {
        JSONObject o = a.readWordLine(idx);
        JSONObject w = (o == null) ? null : o.optJSONObject("content");
        if (w != null) w = w.optJSONObject("word");
        JSONObject cc = (w == null) ? null : w.optJSONObject("content");
        String head = (w == null) ? ("#" + idx) : w.optString("wordHead", "#" + idx);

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

        TextView cnt = new TextView(a);
        cnt.setText("忘 " + a.progByte(idx, 6) + " 次");
        cnt.setTextSize(a.m.subtitleSize - 2.5f);
        cnt.setTextColor(0xFFFF8A80);
        row.addView(cnt);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.showWordDetail(idx);
            }
        });
        return row;
    }
}
