package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 背单词 · 主页（今日任务 / 打卡 / 入口）。持有 MainActivity，走 a.* 访问宿主。 */
final class WordHomeScreen {
    final MainActivity a;

    WordHomeScreen(MainActivity a) {
        this.a = a;
    }

    void build() {
        a.wordHomeScroll = new OverScrollScrollView(a);
        a.wordHomeScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordHomeScroll);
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

    private void browsePage(PersonalLibrary panel, String source, int start) {
        if (a.curBook == null || !source.equals(a.curBook.id) || start >= a.wWords.size()) { panel.dialog.dismiss(); return; }
        panel.box.removeAllViews();
        int end = Math.min(start + 15, a.wWords.size());
        TextView back = a.wordBtn("‹ 返回 · " + (start+1) + "–" + end + " / " + a.wWords.size(), false);
        back.setOnClickListener(v -> panel.dialog.dismiss()); panel.box.addView(back,a.wrap());
        if (start > 0) {
            TextView prev = a.wordBtn("上一页",false);
            prev.setOnClickListener(v -> browsePage(panel,source,start-15)); panel.box.addView(prev,a.wrapGap(5));
        }
        for (int i=start;i<end;i++) {
            final int index=i; TextView row=a.wordBtn(a.wWords.get(i),false); row.setSingleLine(false);
            row.setOnClickListener(v -> {
                if (a.curBook != null && source.equals(a.curBook.id) && index<a.wWords.size()) a.showWordDetail(index);
            }); panel.box.addView(row,a.wrapGap(5));
        }
        if (end<a.wWords.size()) {
            TextView next=a.wordBtn("下一页",false);
            next.setOnClickListener(v -> browsePage(panel,source,end)); panel.box.addView(next,a.wrapGap(5));
        }
        a.padInner(panel.box); panel.scroll.post(() -> panel.scroll.scrollTo(0,0));
    }
    void render() {
        a.wordHomeDayTag = a.todayTag();     // 记下这次是按哪个本地日历日算的配额 / 到期数
        a.loadWordBooks();
        a.wordHomeInner.removeAllViews();
        a.wordHomeInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { wordGoBack(); }
        }), a.wrapM());
        a.wordHomeInner.addView(a.pageTitle("背单词"), a.wrap());

        boolean hasBook = (a.curBook != null && a.bookDownloaded(a.curBook));
        // 首页那几个数字都要读索引和进度，没加载就全是 0
        boolean ready = hasBook && a.ensureWordStats();
        // 进度卡
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(MainActivity.C_PILL);
        cbg.setCornerRadius(a.dp(14));
        card.setBackgroundDrawable(cbg);
        TextView big = new TextView(a);
        big.setText(hasBook ? a.curBook.name : "还没选单词书");
        big.setTextSize(a.m.backSize);
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setTextColor(hasBook ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
        card.addView(big);
        final int[] st = ready ? a.wordStats() : new int[]{0, 0, 0};
        java.util.BitSet known = ready ? PersonalWords.skipped(a) : new java.util.BitSet();
        int skippedNew = 0;
        for (int i = known.nextSetBit(0); i >= 0; i = known.nextSetBit(i + 1)) {
            if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) skippedNew++;
        }
        int available = Math.max(0, st[2] - skippedNew);
        boolean reviewOnly = false;
        TextView sub = new TextView(a);
        if (ready) {
            sub.setText("已掌握 " + st[0] + " · 学习中 " + st[1] + " · 剩余新词 " + available
                    + (known.isEmpty() ? "" : "\n手动跳过 " + known.cardinality() + " · 其中未学 " + skippedNew));
        } else {
            sub.setText("先从下面选一本，再开始背");
        }
        sub.setTextSize(a.m.subtitleSize - 2f);
        sub.setTextColor(MainActivity.C_SUB);
        sub.setPadding(0, a.dp(4), 0, 0);
        card.addView(sub);

        if (ready) {
            // 今日任务：新词 / 复习都写成「已做 / 今天计划」，记住了按今天新学的词算
            int dueNow = a.countDue();
            int doneToday = a.wordNewToday();
            int doneRev = a.reviewDoneToday();
            int planRev = Math.max(a.wordReviewTotalToday(), doneRev);
            int freshLeft = Math.min(available, Math.max(0, a.wordDailyNew - doneToday));
            int reviewLeft = Math.min(dueNow, Math.max(0, planRev - doneRev));
            reviewOnly = freshLeft == 0 && reviewLeft > 0;
            int newToday = a.todayNewIds().size();
            int knownToday = a.knownTodayCount();
            TextView tl = new TextView(a);
            tl.setText("今日还剩新词 " + freshLeft + " · 复习 " + reviewLeft
                    + "\n已学新词 " + doneToday + " · 已复习 " + doneRev
                    + "\n记住 " + knownToday + "/" + newToday + "（今天新学的）");
            tl.setTextSize(a.m.subtitleSize - 1f);
            tl.setTextColor(dueNow > 0 ? MainActivity.C_PRIMARY : MainActivity.C_TEXT);
            tl.setPadding(0, a.dp(6), 0, 0);
            card.addView(tl);
            card.addView(a.grayTip("到期 "+dueNow+" · 每日上限 "+a.wordDailyReview+" · 超出今日额度 "+Math.max(0,dueNow-Math.max(0,a.wordDailyReview-doneRev))),a.wrap());

            String progress = bookProgress(a.wWords.size(), available, a.wordDailyNew, doneToday, java.util.Calendar.getInstance());
            if (skippedNew > 0) progress = "已学 " + (st[0] + st[1]) + " · " + progress.replaceFirst("^已学", "覆盖").replace("新词已学完", "暂无待学新词");
            sub.setText(progress + "\n" + sub.getText());
            int learned = a.wWords.size() - available;
            float frac = a.wWords.size() > 0 ? (float) learned / a.wWords.size() : 0f;
            frac = Math.max(0f, Math.min(1f, frac));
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
            card.addView(bar, blp);

            if (st[0] == 0 && st[1] > 0) {
                // 刚背的词间隔只有 1 天，全算「学习中」，这里说清口径，免得以为坏了
                TextView note = new TextView(a);
                note.setText("复习间隔达到 21 天才算已掌握");
                note.setTextSize(a.m.subtitleSize - 2.5f);
                note.setTextColor(0xFF6A6A6A);
                note.setPadding(0, a.dp(6), 0, 0);
                card.addView(note);
            }
        }
        a.wordHomeInner.addView(card, a.wrapGap(8));

        // 打卡：连续天数 + 最近 30 天的格子（一行 10 个，三行）
        LinearLayout ciCard = new LinearLayout(a);
        ciCard.setOrientation(LinearLayout.VERTICAL);
        ciCard.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
        GradientDrawable cibg = new GradientDrawable();
        cibg.setColor(MainActivity.C_PILL);
        cibg.setCornerRadius(a.dp(14));
        ciCard.setBackgroundDrawable(cibg);

        final int streak = a.checkinStreak();
        TextView ciTitle = new TextView(a);
        ciTitle.setText(streak > 0 ? ("连续打卡 " + streak + " 天") : "还没打卡 · 背完一次记一天");
        ciTitle.setTextSize(a.m.subtitleSize);
        ciTitle.setTextColor(streak > 0 ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
        ciTitle.setTypeface(Typeface.DEFAULT_BOLD);
        ciCard.addView(ciTitle);

        // 格子只表示「打过多少天」：每打一天多亮一格，从左上角往右、再往下排
        int lit = Math.min(30, a.checkinHistory().size());
        for (int row = 0; row < 3; row++) {
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER);
            for (int col = 0; col < 10; col++) {
                int n = row * 10 + col;
                View cell = new View(a);
                GradientDrawable cd = new GradientDrawable();
                cd.setCornerRadius(a.dp(2));
                cd.setColor(n < lit ? MainActivity.C_PRIMARY : 0xFF2A2A2A);
                cell.setBackgroundDrawable(cd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(10), a.dp(10));
                lp.setMargins(a.dp(2), a.dp(2), a.dp(2), a.dp(2));
                line.addView(cell, lp);
            }
            ciCard.addView(line);
        }
        // 未完成的轮优先续背，完成后才允许追加。
        final int rounds = WordDayStats.rounds(a);
        int[] local = ready ? WordSession.pending(WordSession.local(a), a.curBook.id, a.todayDay()) : null;
        int cloud = ready && a.wSessionRestored && a.wSessionDay == a.todayDay() && a.wQueue != null
                && WordSession.matches(a.wSessionMode, Math.max(0, a.wSessionMode))
                ? WordSession.remaining(a.wQueue.length, a.wQueuePos, a.wStage, a.wMainQueue == null ? 0 : a.wMainQueue.length,
                    a.wDueCount, a.wRetryN, a.wRound) : 0;
        int left = local == null ? cloud : local[1];
        final int resumeMode = local == null ? Math.max(0, a.wSessionMode) : local[0];
        final boolean active = left > 0;
        final boolean allDone = !active && rounds >= 1;
        final boolean noMore = allDone && rounds >= 3;
        String label = !ready ? "选择单词书" : active ? (resumeMode == 1 ? "继续复习" : "继续学习") + " · 剩余 " + left + " 个" : noMore ? "今日三轮已完成"
                : allDone ? "再学一轮 · 第 " + (rounds + 1) + " 轮" : reviewOnly ? "开始复习" : "开始背单词";
        TextView start = a.wordBtn(label, true);
        if (ready && noMore) {
            start.setTextColor(0xFF4A4A4A);
            start.setTypeface(Typeface.DEFAULT);
            start.setBackground(a.pill(0xFF141414));
        }
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) {
                    showBookPicker();
                    return;
                }
                if (noMore) { a.toast("今天 3 轮背完了，明天继续"); return; }
                a.openWordStudy(active ? resumeMode : allDone ? 3 : 0);
            }
        });
        a.wordHomeInner.addView(start, a.wrapGap(6));
        if (ready && allDone && !noMore && available + a.countDue() > 0) {
            String bookId = a.curBook.id;
            int day = a.todayDay(), limit = Math.min(200, available + a.countDue());
            TextView extra = a.wordBtn("自选追加数量 · 到期优先", false);
            extra.setOnClickListener(v -> WordPopup.quantity(a, limit, "本轮追加数量", n -> {
                if (a.curBook == null || !bookId.equals(a.curBook.id) || day != a.todayDay()
                        || WordDayStats.rounds(a) != rounds || a.hasPendingRound() || a.wSessionRestored) {
                    a.toast("学习任务已变化，请重新选择"); render(); return;
                }
                a.openWordStudy(3, n);
            }));
            a.wordHomeInner.addView(extra, a.wrapGap(5));
        }
        TextView library = a.wordBtn("个人词库", false);
        library.setOnClickListener(v -> {
            PersonalLibrary panel = new PersonalLibrary(a);
            panel.dialog.setOnDismissListener(d -> { if (a.screen == MainActivity.S_WORD_HOME) render(); });
            panel.show();
        });
        a.wordHomeInner.addView(library, a.wrapGap(6));
        if (ready) {
            TextView history = a.wordBtn("学习统计与日历", false);
            TextView browse = a.wordBtn("浏览当前词书", false);
            browse.setOnClickListener(v -> {
                if (!a.ensureWordIndex() || a.wWords.isEmpty()) { a.toast("暂无词条"); return; }
                PersonalLibrary panel = new PersonalLibrary(a);
                browsePage(panel, a.curBook.id, 0); panel.display();
            });
            a.wordHomeInner.addView(browse, a.wrapGap(5));
            TextView exam = a.wordBtn("单词测试", false);
            exam.setOnClickListener(v -> new WordExam(a).show());
            a.wordHomeInner.addView(exam, a.wrapGap(6));
            history.setOnClickListener(v -> WordStudyScreen.showHistory(a));
            a.wordHomeInner.addView(history, a.wrapGap(6));
        }
        if (ready && WordStudyScreen.hasSummary(a)) {
            TextView recent = a.wordBtn("查看上轮总结", false);
            recent.setOnClickListener(v -> WordStudyScreen.showSummary(a));
            a.wordHomeInner.addView(recent, a.wrapGap(6));
        }

        // 今天背了的词：今天新学的 / 今天复习的，两段都能刷，第二天自动清空
        final int learnedNow = ready ? a.reviewNewIds().size() : 0;
        final int reviewedNow = ready ? a.reviewReviewedIds().size() : 0;
        TextView done = a.wordBtn("今天背了的词（新学 " + learnedNow + " · 复习 " + reviewedNow + "）", false);
        if (learnedNow == 0 && reviewedNow == 0) {
            done.setTextColor(0xFF4A4A4A);
            done.setBackground(a.pill(0xFF141414));
        }
        done.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) { a.toast("先选一本单词书"); return; }
                a.showScreen(MainActivity.S_WORD_DONE);
            }
        });
        a.wordHomeInner.addView(done, a.wrapGap(6));

        if (ready && allDone) a.wordHomeInner.addView(a.grayTip(noMore
                ? "明天再来" : "今天已完成 " + rounds + "/3 轮 · 优先复习到期词"), a.wrap());

        // 只复习：独立入口，只做到期的词，不掺新词；最多做到「每天复习」上限
        final int dueNow = ready ? a.countDue() : 0;
        final int dueShow = Math.min(dueNow, Math.max(0, a.wordDailyReview - a.reviewDoneToday()));
        TextView review = a.wordBtn(dueNow > 0 ? "只复习 " + dueShow + " 个" : "今天没有要复习的", false);
        if (dueShow == 0) {
            review.setTextColor(0xFF4A4A4A);
            review.setBackground(a.pill(0xFF141414));
        }
        review.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) { a.toast("先选一本单词书"); return; }
                if (dueShow == 0) { a.toast("今天的复习量已经做完了，剩下的明天继续"); return; }
                if (a.countDue() == 0) { a.toast("今天没有到期的词"); return; }
                a.openWordStudy(1);
            }
        });
        a.wordHomeInner.addView(review, a.wrapGap(6));

        // 错词本：今天不认识的 + 累计忘过两次的，两段都能刷
        final int missNow = ready ? a.reviewMissList().size() : 0;
        final int vocabN = ready ? a.vocabIndexes().size() : 0;
        TextView vocab = a.wordBtn("错词本（今天 " + missNow + " · 反复 " + vocabN + "）", false);
        if (missNow == 0 && vocabN == 0) {
            vocab.setTextColor(0xFF4A4A4A);
            vocab.setBackground(a.pill(0xFF141414));
        }
        vocab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) { a.toast("先选一本单词书"); return; }
                a.showScreen(MainActivity.S_WORD_VOCAB);
            }
        });
        a.wordHomeInner.addView(vocab, a.wrapGap(6));
        a.wordHomeInner.addView(ciCard, a.wrapGap(8));

        // 选择 / 更换单词书
        TextView pick = a.wordBtn(ready ? "更换单词书" : "选择单词书", false);
        pick.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                showBookPicker();
            }
        });
        if (ready) a.wordHomeInner.addView(pick, a.wrapGap(6));

        // 设置（与设置页里那个入口同一个界面）
        TextView cfg = a.wordBtn("背单词设置", false);
        cfg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.wordSettingBack = MainActivity.S_WORD_HOME;
                a.showScreen(MainActivity.S_WORD_SETTINGS);
            }
        });
        a.wordHomeInner.addView(cfg, a.wrapGap(6));

        // 搜索单词
        TextView find = a.wordBtn("搜索单词", false);
        find.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                // 必须重置：别处（知识点页）进搜索会把它改成 S_NODE，不重置就会退错地方
                a.wordSearchBack = MainActivity.S_WORD_HOME;
                a.showScreen(MainActivity.S_WORD_SEARCH);
            }
        });
        a.wordHomeInner.addView(find, a.wrapGap(6));
        if (!a.online()) {
            a.wordHomeInner.addView(a.grayTip("离线模式：无法查看助记图片和收听单词发音"), a.wrap());
        }
        a.padInner(a.wordHomeInner);
    }

    /** 主页返回：从英语科目点进来的回节点页，否则回主页。 */
    private void wordGoBack() {
        String key = a.curSubject == null ? "" : a.curSubject.key;
        if ("english".equals(key)) a.goBack(MainActivity.S_NODE);
        else a.goBack(MainActivity.S_SUBJECT);
    }

    /** 选单词书：只列已经下载的，样式与「选模型」完全一致。
     *  一本都没下载就直接跳到背单词设置的下载区，免得弹一个空列表。 */
    private void showBookPicker() {
        a.loadWordBooks();
        final List<MainActivity.WordBook> ready = new ArrayList<MainActivity.WordBook>();
        for (MainActivity.WordBook b : a.wordBooks) if (a.bookDownloaded(b)) ready.add(b);
        if (ready.isEmpty()) {
            a.toast("还没有下载词书，先下载一本");
            a.wordSettingBack = MainActivity.S_WORD_HOME;
            a.wordShowDownload = true;
            a.showScreen(MainActivity.S_WORD_SETTINGS);
            return;
        }

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF151515);
        bg.setCornerRadius(a.dp(16));
        box.setBackgroundDrawable(bg);

        final AlertDialog[] dh = new AlertDialog[1];

        TextView t = new TextView(a);
        t.setText("选单词书（" + ready.size() + " 本）");
        t.setTextSize(a.m.subtitleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < ready.size(); i++) {
            final MainActivity.WordBook b = ready.get(i);
            boolean on = (a.curBook != null && a.curBook.id.equals(b.id));
            TextView row = new TextView(a);
            row.setText(b.name + "　" + b.words + " 词");
            row.setTextSize(a.m.subtitleSize - 1f);
            row.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            row.setTextColor(on ? MainActivity.C_PRIMARY : MainActivity.C_TEXT);
            row.setGravity(Gravity.CENTER);
            row.setSingleLine(true);
            row.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            row.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(9));
            row.setBackgroundDrawable(a.pill(MainActivity.C_PILL));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    if (dh[0] != null) { try { dh[0].dismiss(); } catch (Throwable ignored) { } }
                    a.curBook = b;
                    a.prefs.edit().putString("word_book", b.id).apply();
                    a.wordIdxReady = false;
                    render();
                }
            });
            LinearLayout.LayoutParams lp = a.wrap();
            lp.bottomMargin = a.dp(4);
            list.addView(row, lp);
        }

        box.addView(list, a.wrap());

        TextView no = new TextView(a);
        no.setText("取消");
        no.setTextSize(a.m.subtitleSize - 1f);
        no.setGravity(Gravity.CENTER);
        no.setTextColor(MainActivity.C_SUB);
        no.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(4));
        no.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (dh[0] != null) { try { dh[0].dismiss(); } catch (Throwable ignored) { } }
            }
        });
        box.addView(no, a.wrap());

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box);

        AlertDialog d = new AlertDialog.Builder(a).setView(sc).create();
        dh[0] = d;
        a.tuneDialogWindow(d);   // 必须 show() 之前：否则窗口按不透明格式建，滚动会留残影
        a.showDialog(d);
        a.sizeDialog(d, 0.9f);
    }
}
