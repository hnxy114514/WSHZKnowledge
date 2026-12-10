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
        boolean ready = hasBook && a.ensureWordIndex();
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
        TextView sub = new TextView(a);
        if (ready) {
            sub.setText("已掌握 " + st[0] + " · 学习中 " + st[1] + " · 未学 " + st[2]);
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
            int newToday = a.todayNewIds().size();
            int knownToday = a.knownTodayCount();
            TextView tl = new TextView(a);
            tl.setText("今日　新词 " + doneToday + "/" + a.wordDailyNew
                    + " · 复习 " + doneRev + "/" + planRev
                    + "\n记住 " + knownToday + "/" + newToday + "（今天新学的）");
            tl.setTextSize(a.m.subtitleSize - 1f);
            tl.setTextColor(dueNow > 0 ? MainActivity.C_PRIMARY : MainActivity.C_TEXT);
            tl.setPadding(0, a.dp(6), 0, 0);
            card.addView(tl);

            // 已学进度条：不写百分比文字，条本身就能看出大概
            int learned = a.wWords.size() - st[2];
            float frac = a.wWords.size() > 0 ? (float) learned / a.wWords.size() : 0f;
            if (frac < 0.002f) frac = 0.002f;
            if (frac > 0.998f) frac = 0.998f;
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
                note.setText("连着记住 6 次才算「已掌握」；新背时一次都没点「模糊/不认识」的词算「记住了」");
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
        a.wordHomeInner.addView(ciCard, a.wrapGap(8));

        // 按当前学习节奏估算还要几天背完（回头改节奏时弹窗里也有实时提示）
        if (ready && st[2] > 0) {
            int days = Eta.daysLeft(st[2], a.wordDailyNew);
            if (days > 0) {
                a.wordHomeInner.addView(a.grayTip("按每天 " + a.wordDailyNew + " 个新词，预计还要 " + days + " 天背完"), a.wrap());
            }
        }

        // 开始背单词（没选词书时禁用态）
        // 一轮背完按钮转灰：长按开下一轮（每天最多 3 轮，含默认第一轮；只复习/错词本不算轮）
        final int rounds = WordDayStats.rounds(a);
        final boolean planDone = a.prefs.getInt("word_plan_done_day", 0) == a.todayDay();
        final boolean pending = a.prefs.getString("word_round_state", "").length() > 0;
        final boolean allDone = planDone && !pending;
        final boolean noMore = allDone && rounds >= 3;
        TextView start = a.wordBtn("开始背单词", true);
        if (!ready || allDone) {
            start.setTextColor(0xFF4A4A4A);
            start.setTypeface(Typeface.DEFAULT);
            start.setBackground(a.pill(0xFF141414));
        }
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) {
                    a.toast("先选一本单词书");
                    return;
                }
                if (pending) { a.openWordStudy(0); return; }   // 接着没背完的这一轮
                if (allDone) {
                    a.toast(noMore ? "今天 3 轮背完了，明天继续" : "长按按钮继续背下一轮");
                    return;
                }
                a.openWordStudy(0);
            }
        });
        start.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                if (a.curBook == null || !a.bookDownloaded(a.curBook)) return false;
                a.vibrate();
                if (pending) { a.openWordStudy(0); return true; }   // 先接着背完这一轮
                if (!allDone) { a.toast("先背完这一轮"); return true; }
                if (noMore) { a.toast("今天 3 轮背完了，明天继续"); return true; }
                a.toast("继续背 " + a.wordDailyNew + " 个（先轮到期的）");
                a.openWordStudy(3);
                return true;
            }
        });
        a.wordHomeInner.addView(start, a.wrapGap(6));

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

        // 第一轮背完后才出现的小字：长按能再来一轮（放按钮下面，不塞进按钮里）
        if (allDone) {
            String tip = noMore
                    ? "今天 3 轮背完了 · 明天再来"
                    : "长按「开始背单词」可再来一轮（今天已 " + rounds + "/3 轮）";
            a.wordHomeInner.addView(a.grayTip(tip), a.wrap());
        }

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

        // 选择 / 更换单词书
        TextView pick = a.wordBtn(ready ? "更换单词书" : "选择单词书", false);
        pick.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                showBookPicker();
            }
        });
        a.wordHomeInner.addView(pick, a.wrapGap(6));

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
        d.show();
        a.sizeDialog(d, 0.9f);
    }
}
