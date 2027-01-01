package com.lizard.hsknowledge;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 背单词主页：当前词书、今日任务、主按钮、常用入口和更多。 */
final class WordHomeScreen {
    final MainActivity a;

    WordHomeScreen(MainActivity a) {
        this.a = a;
    }

    void build() {
        a.wordHomeScroll = new OverScrollScrollView(a);
        a.wordHomeScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordHomeScroll);
        a.wordHomeScroll.setBackgroundColor(0xFF000000);
        a.wordHomeInner = new LinearLayout(a);
        a.wordHomeInner.setOrientation(LinearLayout.VERTICAL);
        a.wordHomeScroll.addView(a.wordHomeInner);
        a.wordHomeScreen.addView(a.wordHomeScroll, a.lw());
    }

    static String bookProgress(int total, int left, int daily, int done, java.util.Calendar today) {
        if (total <= 0) return "词书暂无单词";
        left = Math.max(0, Math.min(total, left));
        int learned = total - left;
        String text = "已学 " + learned + "/" + total + " · " + (100L * learned / total) + "%";
        if (left == 0) return text + "\n新词已学完";
        if (daily <= 0) return text;
        int remaining = left - Math.max(0, daily - Math.max(0, done));
        java.util.Calendar end = (java.util.Calendar) today.clone();
        if (remaining > 0) end.add(java.util.Calendar.DAY_OF_YEAR, 1 + (remaining - 1) / daily);
        return text + String.format(java.util.Locale.ROOT, "%n预计 %tF 学完新词（不含复习）", end);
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

    private void addButton(String text, boolean primary, Runnable click) {
        TextView b = a.wordBtn(text, primary);
        b.setOnClickListener(v -> {
            a.vibrate();
            click.run();
        });
        a.wordHomeInner.addView(b, a.wrapGap(8));
    }

    private void moreMenu() {
        PersonalLibrary menu = new PersonalLibrary(a);
        menu.box.addView(a.pageTitle("更多"), a.wrap());
        menu.button("学习统计", () -> {
            menu.dialog.dismiss();
            a.showScreen(MainActivity.S_WORD_STATS);
        });
        menu.button("今天背过的词", () -> {
            menu.dialog.dismiss();
            a.showScreen(MainActivity.S_WORD_DONE);
        });
        menu.button("搜索单词", () -> {
            menu.dialog.dismiss();
            a.wordSearchBack = MainActivity.S_WORD_HOME;
            a.showScreen(MainActivity.S_WORD_SEARCH);
        });
        menu.button("只复习", () -> {
            menu.dialog.dismiss();
            if (a.countDue() <= 0) { a.toast("今天没有到期的词"); return; }
            a.openWordStudy(1);
        });
        if (WordStudyScreen.hasSummary(a)) {
            menu.button("查看上轮总结", () -> {
                menu.dialog.dismiss();
                WordStudyScreen.showSummary(a);
            });
        }
        menu.button("背单词设置", () -> {
            menu.dialog.dismiss();
            a.wordSettingBack = MainActivity.S_WORD_HOME;
            a.showScreen(MainActivity.S_WORD_SETTINGS);
        });
        a.padInner(menu.box);
        menu.display();
    }

    void render() {
        a.wordHomeDayTag = a.todayTag();
        a.loadWordBooks();
        a.wordHomeInner.removeAllViews();
        a.wordHomeInner.addView(a.makeBack("‹ 返回", v -> wordGoBack()), a.wrapM());
        a.wordHomeInner.addView(a.pageTitle("背单词"), a.wrapGap(8));

        boolean hasBook = a.curBook != null && a.bookDownloaded(a.curBook);
        boolean ready = hasBook && a.ensureWordStats();
        if (!hasBook) {
            LinearLayout empty = card();
            TextView title = new TextView(a);
            title.setText("还没选单词书");
            title.setTextSize(a.m.backSize);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(MainActivity.C_SUB);
            empty.addView(title, a.wrap());
            empty.addView(a.grayTip("先下载并选择一本词书，再开始背单词"), a.wrapGap(4));
            a.wordHomeInner.addView(empty, a.wrapGap(10));
            addButton("选择单词书", true, () -> {
                a.wordSettingBack = MainActivity.S_WORD_HOME;
                a.wordShowDownload = true;
                a.showScreen(MainActivity.S_WORD_SETTINGS);
            });
            addButton("个人词库", false, () -> {
                PersonalLibrary panel = new PersonalLibrary(a);
                panel.dialog.setOnDismissListener(d -> { if (a.screen == MainActivity.S_WORD_HOME) render(); });
                panel.show();
            });
            addButton("背单词设置", false, () -> {
                a.wordSettingBack = MainActivity.S_WORD_HOME;
                a.showScreen(MainActivity.S_WORD_SETTINGS);
            });
            a.padInner(a.wordHomeInner);
            return;
        }

        int[] st = a.wordStats();
        java.util.BitSet known = PersonalWords.skipped(a);
        int skippedNew = 0;
        for (int i = known.nextSetBit(0); i >= 0; i = known.nextSetBit(i + 1)) {
            if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) skippedNew++;
        }
        int available = Math.max(0, st[2] - skippedNew);
        int dueNow = a.countDue();
        int doneToday = a.wordNewToday();
        int doneRev = a.reviewDoneToday();
        int planRev = Math.max(a.wordReviewTotalToday(), doneRev);
        int freshLeft = Math.min(available, Math.max(0, a.wordDailyNew - doneToday));
        int reviewLeft = Math.min(dueNow, Math.max(0, planRev - doneRev));
        boolean reviewOnly = freshLeft == 0 && reviewLeft > 0;

        LinearLayout bookCard = card();
        TextView name = new TextView(a);
        name.setText(a.curBook.name);
        name.setTextSize(a.m.backSize);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(MainActivity.C_PRIMARY);
        bookCard.addView(name, a.wrap());
        String progress = bookProgress(a.wWords.size(), available, a.wordDailyNew, doneToday, java.util.Calendar.getInstance());
        bookCard.addView(a.grayTip(progress), a.wrapGap(4));
        String stats = "已掌握 " + st[0] + " · 学习中 " + st[1] + " · 剩余新词 " + available;
        if (!known.isEmpty()) stats += "\n手动跳过 " + known.cardinality() + " · 其中未学 " + skippedNew;
        bookCard.addView(a.grayTip(stats), a.wrapGap(4));
        float frac = a.wWords.size() > 0 ? Math.max(0f, Math.min(1f, (float) (a.wWords.size() - available) / a.wWords.size())) : 0f;
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bgbg = new GradientDrawable();
        bgbg.setColor(0xFF262626);
        bgbg.setCornerRadius(a.dp(3));
        bar.setBackgroundDrawable(bgbg);
        View fill = new View(a);
        GradientDrawable fg = new GradientDrawable();
        fg.setColor(MainActivity.C_PRIMARY);
        fg.setCornerRadius(a.dp(3));
        fill.setBackgroundDrawable(fg);
        bar.addView(fill, new LinearLayout.LayoutParams(0, a.dp(6), frac));
        bar.addView(new View(a), new LinearLayout.LayoutParams(0, a.dp(6), 1f - frac));
        LinearLayout.LayoutParams blp = a.wrap();
        blp.topMargin = a.dp(8);
        bookCard.addView(bar, blp);
        a.wordHomeInner.addView(bookCard, a.wrapGap(10));

        final int rounds = WordDayStats.rounds(a);
        int[] local = WordSession.pending(WordSession.local(a), a.curBook.id, a.todayDay());
        int cloud = a.wSessionRestored && a.wSessionDay == a.todayDay() && a.wQueue != null
                && WordSession.matches(a.wSessionMode, Math.max(0, a.wSessionMode))
                ? WordSession.remaining(a.wQueue.length, a.wQueuePos, a.wStage,
                    a.wMainQueue == null ? 0 : a.wMainQueue.length, a.wDueCount, a.wRetryN, a.wRound) : 0;
        int left = local == null ? cloud : local[1];
        final int resumeMode = local == null ? Math.max(0, a.wSessionMode) : local[0];
        final boolean active = left > 0;
        final boolean allDone = !active && rounds >= 1;
        final boolean noMore = allDone && rounds >= 3;

        LinearLayout taskCard = card();
        TextView taskTitle = new TextView(a);
        taskTitle.setText("今日任务");
        taskTitle.setTextSize(a.m.subtitleSize);
        taskTitle.setTypeface(Typeface.DEFAULT_BOLD);
        taskTitle.setTextColor(MainActivity.C_TEXT);
        taskCard.addView(taskTitle, a.wrap());
        String task = "新词还剩 " + freshLeft + " 个 · 复习还剩 " + reviewLeft + " 个\n已学新词 " + doneToday + " · 已复习 " + doneRev;
        if (dueNow > a.wordDailyReview) task += "\n到期 " + dueNow + " 个 · 超出今日额度 " + Math.max(0, dueNow - Math.max(0, a.wordDailyReview - doneRev));
        taskCard.addView(a.grayTip(task), a.wrapGap(4));
        String label = active ? (resumeMode == 1 ? "继续复习" : "继续学习") + " · 剩余 " + left + " 个"
                : noMore ? "今日三轮已完成" : allDone ? "再学一轮 · 第 " + (rounds + 1) + " 轮"
                : reviewOnly ? "开始复习" : "开始背单词";
        TextView start = a.wordBtn(label, true);
        if (noMore) {
            start.setTextColor(0xFF4A4A4A);
            start.setTypeface(Typeface.DEFAULT);
            start.setBackground(a.pill(0xFF141414));
        }
        start.setOnClickListener(v -> {
            a.vibrate();
            if (a.curBook == null || !a.bookDownloaded(a.curBook)) {
                a.toast("请先选择词书");
                return;
            }
            if (noMore) { a.toast("今天 3 轮背完了，明天继续"); return; }
            if (allDone) {
                int limit = Math.min(200, available + dueNow);
                if (limit <= 0) { a.toast("今天没有可追加的单词"); return; }
                final String bookId = a.curBook.id;
                final int day = a.todayDay();
                WordPopup.quantity(a, limit, "本轮追加数量", n -> {
                    if (a.curBook == null || !bookId.equals(a.curBook.id) || day != a.todayDay()
                            || WordDayStats.rounds(a) != rounds || a.hasPendingRound() || a.wSessionRestored) {
                        a.toast("学习任务已变化，请重新选择");
                        render();
                        return;
                    }
                    a.openWordStudy(3, n);
                });
                return;
            }
            a.openWordStudy(active ? resumeMode : reviewOnly ? 1 : 0);
        });
        taskCard.addView(start, a.wrapGap(8));
        if (ready && WordStudyScreen.hasSummary(a) && allDone) {
            TextView recent = a.wordBtn("查看上轮总结", false);
            recent.setOnClickListener(v -> WordStudyScreen.showSummary(a));
            taskCard.addView(recent, a.wrapGap(8));
        }
        a.wordHomeInner.addView(taskCard, a.wrapGap(10));

        addButton("词书", false, () -> a.showScreen(MainActivity.S_WORD_BOOKS));
        addButton("错词本", false, () -> a.showScreen(MainActivity.S_WORD_VOCAB));
        addButton("单词测试", false, () -> new WordExam(a).show());
        addButton("个人词库", false, () -> {
            PersonalLibrary panel = new PersonalLibrary(a);
            panel.dialog.setOnDismissListener(d -> { if (a.screen == MainActivity.S_WORD_HOME) render(); });
            panel.show();
        });
        addButton("更多", false, this::moreMenu);
        a.padInner(a.wordHomeInner);
    }

    private void wordGoBack() {
        String key = a.curSubject == null ? "" : a.curSubject.key;
        if ("english".equals(key)) a.goBack(MainActivity.S_NODE);
        else a.goBack(MainActivity.S_SUBJECT);
    }
}
