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
 * 今天背了的词页。
 *
 * 两段，样式与错词本一致（各自一个卡片框 + 彩色竖条）：
 *  -「今天新学的」：今天第一次学到的词（WordDayStats 的新学词号清单）；
 *  -「今天复习的」：今天评到的旧词（不是今天新学的）。
 * 两段都能刷（mode 5 / 6），刷完仍留在这里，第二天清单自动作废。
 * 数据只从 WordDayStats 读，不另存列表。
 */
final class WordDoneScreen {
    private final MainActivity a;

    WordDoneScreen(MainActivity a) { this.a = a; }

    void build() {
        a.wordDoneScroll = new OverScrollScrollView(a);
        a.wordDoneScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordDoneScroll);
        a.wordDoneInner = new LinearLayout(a);
        a.wordDoneInner.setOrientation(LinearLayout.VERTICAL);
        a.wordDoneScroll.addView(a.wordDoneInner);
        a.wordDoneScreen.addView(a.wordDoneScroll, a.lw());
    }

    void render() {
        a.wordDoneInner.removeAllViews();
        a.wordDoneInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.backTarget()); }
        }), a.wrapM());
        a.wordDoneInner.addView(a.pageTitle("今天背了的词"), a.wrap());

        if (!a.ensureWordIndex()) {
            a.wordDoneInner.addView(a.grayTip("词书还没准备好，先去设置里下载一本。"), a.wrap());
            return;
        }

        final ArrayList<Integer> learned = a.reviewNewIds();
        final ArrayList<Integer> reviewed = a.reviewReviewedIds();

        if (learned.isEmpty() && reviewed.isEmpty()) {
            a.wordDoneInner.addView(a.grayTip("今天还没背词。背过的词会按「今天新学的 / 今天复习的」"
                    + "分两类放在这里，明天自动清空。"), a.wrap());
            a.padInner(a.wordDoneInner);
            return;
        }

        if (!learned.isEmpty()) {
            LinearLayout box = a.sectionBox("今天新学的", learned.size(), 0xFF81C784);
            box.addView(a.grayTip("今天第一次学到的词。可以刷，刷完仍留在这里，明天自动清空。"),
                    a.wrapGap(6));
            box.addView(brushBtn("刷这些词（" + learned.size() + " 个）", "learned",
                    MainActivity.toInts(learned)), a.wrapGap(8));
            for (int i = 0; i < learned.size(); i++) {
                box.addView(wordRow(learned.get(i), "新学", 0xFF81C784), a.wrapGap(6));
            }
            a.wordDoneInner.addView(box, a.wrapGap(14));
        } else {
            a.wordDoneInner.addView(a.grayTip("今天还没有新学的词。"), a.wrap());
        }

        if (!reviewed.isEmpty()) {
            LinearLayout box = a.sectionBox("今天复习的", reviewed.size(), 0xFF4DD0E1);
            box.addView(a.grayTip("今天复习到的旧词。可以刷，刷完仍留在这里，明天自动清空。"),
                    a.wrapGap(6));
            box.addView(brushBtn("刷这些词（" + reviewed.size() + " 个）", "reviewed",
                    MainActivity.toInts(reviewed)), a.wrapGap(8));
            for (int i = 0; i < reviewed.size(); i++) {
                box.addView(wordRow(reviewed.get(i), "复习", 0xFF4DD0E1), a.wrapGap(6));
            }
            a.wordDoneInner.addView(box, a.wrapGap(14));
        } else {
            a.wordDoneInner.addView(a.grayTip("今天还没有复习的词。"), a.wrap());
        }
        a.padInner(a.wordDoneInner);
    }

    /** 一键刷词按钮：src = learned（今天新学的）/ reviewed（今天复习的）。 */
    private TextView brushBtn(String text, final String src, final int[] ids) {
        TextView b = a.wordBtn(text, true);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.openWordStudyBrush(src, ids);
            }
        });
        return b;
    }

    /** 一行：左边词 + 第一条释义，右边「新学 / 复习」小标记。点开看完整词条。 */
    private View wordRow(final int idx, String mark, int markColor) {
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

        TextView tag = new TextView(a);
        tag.setText(mark);
        tag.setTextSize(a.m.subtitleSize - 2.5f);
        tag.setTextColor(markColor);
        row.addView(tag);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.showWordDetail(idx);
            }
        });
        return row;
    }
}
