package com.lizard.hsknowledge;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/** 独立的学习统计页：概览、趋势、月历和日期详情。 */
final class WordStatsScreen {
    private final MainActivity a;
    private int span = 7;
    private int year, month;
    private int selectedDay = -1;
    private JSONObject days;
    private static final int[] SPANS = {7, 30, 90, 0};
    private static final String[] SPAN_LABELS = {"7天", "30天", "90天", "全部"};

    WordStatsScreen(MainActivity a) {
        this.a = a;
        Calendar now = Calendar.getInstance();
        year = now.get(Calendar.YEAR);
        month = now.get(Calendar.MONTH);
    }

    void build() {
        a.wordStatsScroll = new OverScrollScrollView(a);
        a.wordStatsScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordStatsScroll);
        a.wordStatsScroll.setBackgroundColor(0xFF000000);
        a.wordStatsInner = new LinearLayout(a);
        a.wordStatsInner.setOrientation(LinearLayout.VERTICAL);
        a.wordStatsScroll.addView(a.wordStatsInner);
        a.wordStatsScreen.addView(a.wordStatsScroll, a.lw());
    }

    private void addButton(String text, boolean primary, Runnable click) {
        TextView b = a.wordBtn(text, primary);
        b.setOnClickListener(v -> { a.vibrate(); click.run(); });
        a.wordStatsInner.addView(b, a.wrapGap(8));
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MainActivity.C_PILL);
        bg.setCornerRadius(a.dp(14));
        card.setBackgroundDrawable(bg);
        return card;
    }

    private LinearLayout card(String title, String body) {
        LinearLayout card = card();
        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(a.m.subtitleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(MainActivity.C_PRIMARY);
        card.addView(t, a.wrap());
        TextView b = a.grayTip(body);
        b.setTextSize(a.m.subtitleSize - 1f);
        b.setTextColor(MainActivity.C_TEXT);
        b.setLineSpacing(a.dp(2), 1.15f);
        card.addView(b, a.wrapGap(2));
        return card;
    }

    private static String duration(long ms) {
        long sec = ms / 1000;
        return (sec / 60) + " 分 " + (sec % 60) + " 秒";
    }

    private static String compact(StudyHistory.Totals t) {
        if (t.tested == 0) return "暂无学习记录";
        return "新学 " + t.fresh + " · 复习 " + t.review + " · 用时 " + duration(t.ms)
                + " · 首次答对 " + Math.round(100.0 * t.correct / t.tested) + "%";
    }

    private static int epochDay(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m, d);
        long t = c.getTimeInMillis();
        return (int) ((t + c.getTimeZone().getOffset(t)) / 86400000L);
    }

    private static String dateLabel(int epoch) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis((long) epoch * 86400000L);
        return String.format(java.util.Locale.ROOT, "%tF", c);
    }

    private int stateFor(int day) {
        if (day > a.todayDay()) return 0;
        StudyHistory.Totals t = StudyHistory.range(days, day, 1, false);
        return t.days == 0 ? 0 : t.state;
    }

    private int colorFor(int state) {
        if (state == 3) return 0xFF6A4C93;
        if (state == 2) return 0xFF2E7D32;
        if (state == 1) return 0xFF1565C0;
        return 0xFF202020;
    }

    void render() {
        a.loadWordBooks();
        a.wordStatsInner.removeAllViews();
        TextView back = a.makeBack("‹ 返回", v -> a.showScreen(MainActivity.S_WORD_HOME));
        a.wordStatsInner.addView(back, a.wrapM());
        a.wordStatsInner.addView(a.pageTitle("学习统计"), a.wrap());
        if (a.curBook == null || !a.ensureWordIndex()) {
            a.wordStatsInner.addView(a.grayTip("请先选择并下载一本词书"), a.wrap());
            a.padInner(a.wordStatsInner);
            return;
        }
        try {
            days = StudyHistory.load(a.prefs, a.curBook.id, a.todayDay());
        } catch (org.json.JSONException bad) {
            a.wordStatsInner.addView(a.grayTip("学习记录无法读取，原数据已保留"), a.wrap());
            a.padInner(a.wordStatsInner);
            return;
        }
        int today = a.todayDay();

        LinearLayout periods = new LinearLayout(a);
        periods.setOrientation(LinearLayout.HORIZONTAL);
        periods.setGravity(Gravity.CENTER);
        for (int i = 0; i < SPANS.length; i++) {
            final int value = SPANS[i];
            TextView b = a.wordBtn(SPAN_LABELS[i], span == value);
            b.setOnClickListener(v -> { span = value; selectedDay = -1; render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(a.dp(2), 0, a.dp(2), a.dp(8));
            periods.addView(b, lp);
        }
        a.wordStatsInner.addView(periods, a.wrap());

        StudyHistory.Totals t = StudyHistory.range(days, today, span, false);
        String rate = t.tested > 0 ? Math.round(100.0 * t.correct / t.tested) + "%（" + t.correct + "/" + t.tested + "）" : "暂无数据";
        String overview = "学习 " + t.days + " 天\n新学 " + t.fresh + " · 复习 " + t.review
                + "\n首次答对率 " + rate + "\n有效用时 " + duration(t.ms);
        a.wordStatsInner.addView(card("概览", overview), a.wrapGap(8));
        if (span > 0) {
            StudyHistory.Totals prev = StudyHistory.range(days, today - span, span, false);
            a.wordStatsInner.addView(a.grayTip("上一周期：" + compact(prev)), a.wrapGap(8));
        }

        a.wordStatsInner.addView(a.pageTitle("趋势"), a.wrap());
        int bars = span == 7 ? 7 : Math.min(30, span == 0 ? 30 : span);
        int[] values = new int[bars];
        for (int i = 0; i < bars; i++) {
            int day = today - (bars - 1 - i);
            StudyHistory.Totals d = StudyHistory.range(days, day, 1, false);
            values[i] = (int) Math.min(Integer.MAX_VALUE, d.fresh + d.review);
        }
        a.wordStatsInner.addView(new TrendView(a, values), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, a.dp(90)));
        a.wordStatsInner.addView(a.grayTip("最近 " + bars + " 天 · 新学 + 复习数量"), a.wrapGap(8));

        a.wordStatsInner.addView(a.pageTitle("学习日历"), a.wrap());
        LinearLayout nav = new LinearLayout(a);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        TextView prev = a.wordBtn("‹", false);
        prev.setOnClickListener(v -> { month--; if (month < 0) { month = 11; year--; } selectedDay = -1; render(); });
        TextView title = new TextView(a);
        title.setText(year + " 年 " + (month + 1) + " 月");
        title.setTextSize(a.m.subtitleSize);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(MainActivity.C_TEXT);
        TextView next = a.wordBtn("›", false);
        next.setOnClickListener(v -> { month++; if (month > 11) { month = 0; year++; } selectedDay = -1; render(); });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp1.setMargins(a.dp(2), 0, a.dp(2), a.dp(6));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp2.setMargins(a.dp(2), 0, a.dp(2), a.dp(6));
        nav.addView(prev, lp1);
        nav.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));
        nav.addView(next, lp2);
        a.wordStatsInner.addView(nav, a.wrapGap(6));
        addCalendar(today);
        if (selectedDay >= 0) addDayDetail(selectedDay);
        addButton("复习间隔表现", false, () -> ReviewEvidence.show(a));
        a.wordStatsInner.addView(a.grayTip("统计从启用后开始，仅保存在本机；逐词明细保留 90 天。"), a.wrapGap(6));
        a.padInner(a.wordStatsInner);
    }

    private void addCalendar(int today) {
        String[] week = {"一", "二", "三", "四", "五", "六", "日"};
        LinearLayout header = new LinearLayout(a);
        header.setOrientation(LinearLayout.HORIZONTAL);
        for (String w : week) {
            TextView h = new TextView(a);
            h.setText(w);
            h.setGravity(Gravity.CENTER);
            h.setTextSize(a.m.subtitleSize - 3f);
            h.setTextColor(MainActivity.C_SUB);
            header.addView(h, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        a.wordStatsInner.addView(header, a.wrapGap(4));
        Calendar first = Calendar.getInstance();
        first.clear();
        first.set(year, month, 1);
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int cells = offset + daysInMonth;
        for (int i = 0; i < ((cells + 6) / 7) * 7; i++) {
            int dayOfMonth = i - offset + 1;
            if (dayOfMonth < 1 || dayOfMonth > daysInMonth) {
                row.addView(new View(a), new LinearLayout.LayoutParams(0, a.dp(36), 1f));
            } else {
                final int epoch = epochDay(year, month, dayOfMonth);
                int state = stateFor(epoch);
                TextView cell = new TextView(a);
                cell.setText(String.valueOf(dayOfMonth));
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(a.m.subtitleSize - 3f);
                cell.setTextColor(state > 0 ? 0xFFFFFFFF : MainActivity.C_SUB);
                cell.setBackground(cellBg(colorFor(state), epoch == today, epoch == selectedDay));
                cell.setOnClickListener(v -> {
                    if (state == 0) { a.toast("当天没有学习记录"); return; }
                    selectedDay = epoch;
                    render();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, a.dp(36), 1f);
                lp.setMargins(a.dp(1), a.dp(1), a.dp(1), a.dp(1));
                row.addView(cell, lp);
            }
            if ((i + 1) % 7 == 0) {
                a.wordStatsInner.addView(row, a.wrapGap(2));
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
    }

    private GradientDrawable cellBg(int color, boolean today, boolean selected) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(a.dp(7));
        if (today || selected) bg.setStroke(a.dp(selected ? 2 : 1), selected ? MainActivity.C_PRIMARY : 0x80FFFFFF);
        return bg;
    }

    private void addDayDetail(int epoch) {
        JSONObject rounds = days.optJSONObject(String.valueOf(epoch));
        StudyHistory.Totals t = StudyHistory.range(days, epoch, 1, false);
        a.wordStatsInner.addView(card(dateLabel(epoch), compact(t)), a.wrapGap(8));
        if (rounds == null) return;
        Set<Integer> ids = new LinkedHashSet<Integer>();
        int n = 0;
        for (Iterator<String> it = rounds.keys(); it.hasNext();) {
            JSONObject item = rounds.optJSONObject(it.next());
            if (item == null) continue;
            WordStudyScreen.RoundScores saved = WordStudyScreen.RoundScores.unpack(
                    item.optJSONArray("rows"), a.wWords.size());
            if (saved.rows.isEmpty()) continue;
            ids.addAll(saved.rows.keySet());
            final int index = ++n;
            addButton("记录 " + index + " · " + saved.rows.size() + " 个词", false,
                    () -> WordStudyScreen.showSavedRound(a, saved));
        }
        if (ids.isEmpty()) {
            a.wordStatsInner.addView(a.grayTip("仅保留汇总，暂无可用明细"), a.wrap());
        } else {
            final ArrayList<Integer> list = new ArrayList<Integer>(ids);
            addButton("重练当天单词 · " + list.size() + " 个", false,
                    () -> WordStudyScreen.practiceIds(a, list));
        }
        addButton("收起当天详情", false, () -> { selectedDay = -1; render(); });
    }

    private static final class TrendView extends View {
        private final MainActivity a;
        private final int[] values;
        TrendView(MainActivity a, int[] values) { super(a); this.a = a; this.values = values; }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (values == null || values.length == 0) return;
            int w = getWidth(), h = getHeight();
            float pad = a.dp(4);
            int max = 1;
            for (int v : values) max = Math.max(max, v);
            float barW = (w - 2 * pad) / values.length;
            Paint p = new Paint();
            p.setAntiAlias(true);
            p.setColor(MainActivity.C_PRIMARY);
            float base = h - pad;
            float usable = Math.max(1f, h - 2 * pad);
            for (int i = 0; i < values.length; i++) {
                float bh = usable * values[i] / max;
                float left = pad + i * barW + barW * 0.15f;
                float right = pad + (i + 1) * barW - barW * 0.15f;
                canvas.drawRoundRect(left, base - bh, right, base, a.dp(2), a.dp(2), p);
            }
        }
    }
}
