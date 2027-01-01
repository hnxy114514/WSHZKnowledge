package com.lizard.hsknowledge;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 独立的词书页：当前词书进度、浏览、搜索、筛选和切换词书。 */
final class WordBooksScreen {
    private final MainActivity a;
    private String query = "";
    private int filter = 0;
    private int shown = 0;
    private List<Integer> ids = new ArrayList<Integer>();
    private LinearLayout listBox;
    private TextView moreBtn;
    private static final String[] FILTERS = {"全部", "未学", "学习中", "已掌握", "熟词"};

    WordBooksScreen(MainActivity a) { this.a = a; }

    void build() {
        a.wordBooksScroll = new OverScrollScrollView(a);
        a.wordBooksScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordBooksScroll);
        a.wordBooksScroll.setBackgroundColor(0xFF000000);
        a.wordBooksInner = new LinearLayout(a);
        a.wordBooksInner.setOrientation(LinearLayout.VERTICAL);
        a.wordBooksScroll.addView(a.wordBooksInner);
        a.wordBooksScreen.addView(a.wordBooksScroll, a.lw());
    }

    private void addButton(String text, boolean primary, Runnable click) {
        TextView b = a.wordBtn(text, primary);
        b.setOnClickListener(v -> { a.vibrate(); click.run(); });
        a.wordBooksInner.addView(b, a.wrapGap(8));
    }

    private void renderBookCard() {
        if (a.curBook == null || !a.bookDownloaded(a.curBook) || !a.ensureWordIndex()) {
            LinearLayout empty = card();
            TextView title = new TextView(a);
            title.setText("还没有选择词书");
            title.setTextSize(a.m.backSize);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(MainActivity.C_SUB);
            empty.addView(title, a.wrap());
            empty.addView(a.grayTip("先在词书库下载并选择一本词书"), a.wrapGap(4));
            a.wordBooksInner.addView(empty, a.wrapGap(10));
            addButton("选择单词书", true, () -> {
                a.wordSettingBack = MainActivity.S_WORD_BOOKS;
                a.showScreen(MainActivity.S_WORD_SETTINGS);
            });
            return;
        }
        int[] st = a.wordStats();
        java.util.BitSet known = PersonalWords.skipped(a);
        int skippedNew = 0;
        for (int i = known.nextSetBit(0); i >= 0; i = known.nextSetBit(i + 1)) {
            if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) skippedNew++;
        }
        int available = Math.max(0, st[2] - skippedNew);
        LinearLayout card = card();
        TextView name = new TextView(a);
        name.setText(a.curBook.name);
        name.setTextSize(a.m.backSize);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(MainActivity.C_PRIMARY);
        card.addView(name, a.wrap());
        int total = a.wWords.size();
        int learned = total - available;
        String line = "已学 " + learned + " / " + total
                + (total > 0 ? " · " + (100L * learned / total) + "%" : "")
                + "\n已掌握 " + st[0] + " · 学习中 " + st[1] + " · 剩余新词 " + available;
        if (!known.isEmpty()) line += "\n手动跳过 " + known.cardinality() + " · 其中未学 " + skippedNew;
        card.addView(a.grayTip(line), a.wrapGap(4));
        float frac = total > 0 ? Math.max(0f, Math.min(1f, (float) learned / total)) : 0f;
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF262626);
        bg.setCornerRadius(a.dp(3));
        bar.setBackgroundDrawable(bg);
        View fill = new View(a);
        GradientDrawable fg = new GradientDrawable();
        fg.setColor(MainActivity.C_PRIMARY);
        fg.setCornerRadius(a.dp(3));
        fill.setBackgroundDrawable(fg);
        bar.addView(fill, new LinearLayout.LayoutParams(0, a.dp(6), frac));
        bar.addView(new View(a), new LinearLayout.LayoutParams(0, a.dp(6), 1f - frac));
        LinearLayout.LayoutParams lp = a.wrap();
        lp.topMargin = a.dp(8);
        card.addView(bar, lp);
        a.wordBooksInner.addView(card, a.wrapGap(10));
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

    void render() {
        a.loadWordBooks();
        a.wordBooksInner.removeAllViews();
        TextView back = a.makeBack("‹ 返回", v -> a.showScreen(MainActivity.S_WORD_HOME));
        a.wordBooksInner.addView(back, a.wrapM());
        a.wordBooksInner.addView(a.pageTitle("词书"), a.wrap());
        if (a.curBook != null && a.bookDownloaded(a.curBook) && !a.ensureWordIndex()) {
            a.wordBooksInner.addView(a.grayTip("词书加载失败，请重新选择词书"), a.wrap());
            a.padInner(a.wordBooksInner);
            return;
        }
        boolean ready = a.curBook != null && a.bookDownloaded(a.curBook) && a.ensureWordIndex();
        if (!ready) {
            renderBookCard();
            a.padInner(a.wordBooksInner);
            return;
        }
        a.ensureWordStats();
        renderBookCard();
        addButton("搜索本书", false, () -> a.apiInputDialog("搜索本书", "英文词头（中文释义请用搜索单词）", query,
                false, false, false, null, value -> {
                    query = value == null ? "" : value.trim();
                    shown = 0;
                    render();
                }));
        addButton("筛选：" + FILTERS[filter], false, () -> {
            PersonalLibrary menu = new PersonalLibrary(a);
            menu.box.addView(a.pageTitle("筛选单词"), a.wrap());
            for (int i = 0; i < FILTERS.length; i++) {
                final int choice = i;
                menu.button(FILTERS[i], () -> {
                    filter = choice;
                    shown = 0;
                    menu.dialog.dismiss();
                    render();
                });
            }
            a.padInner(menu.box);
            menu.display();
        });
        addButton("切换词书", false, () -> showBookPicker());
        addButton("词书库与下载", false, () -> {
            a.wordSettingBack = MainActivity.S_WORD_BOOKS;
            a.showScreen(MainActivity.S_WORD_SETTINGS);
        });
        addButton("搜索单词", false, () -> {
            a.wordSearchBack = MainActivity.S_WORD_BOOKS;
            a.showScreen(MainActivity.S_WORD_SEARCH);
        });
        ids = collectIds();
        shown = 0;
        listBox = new LinearLayout(a);
        listBox.setOrientation(LinearLayout.VERTICAL);
        a.wordBooksInner.addView(listBox, a.wrap());
        moreBtn = a.wordBtn("加载更多", false);
        moreBtn.setOnClickListener(v -> appendPage());
        a.wordBooksInner.addView(moreBtn, a.wrapGap(8));
        if (ids.isEmpty()) {
            a.wordBooksInner.addView(a.grayTip(query.isEmpty() && filter == 0
                    ? "本书暂无单词" : "没有匹配的单词"), a.wrap());
            moreBtn.setVisibility(View.GONE);
        } else {
            appendPage();
        }
        a.padInner(a.wordBooksInner);
    }

    private List<Integer> collectIds() {
        List<Integer> result = new ArrayList<Integer>();
        if (a.curBook == null || !a.ensureWordIndex()) return result;
        java.util.BitSet known = PersonalWords.skipped(a);
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < a.wWords.size(); i++) {
            int state = stateOf(i, known);
            if (!matchesFilter(filter, state)) continue;
            // 只用内存里的词头筛选，避免逐词打开词书文件导致手表卡顿；中文释义搜索走「搜索单词」。
            if (q.isEmpty() || a.wWords.get(i).toLowerCase(Locale.ROOT).contains(q)) result.add(i);
        }
        return result;
    }

    private int stateOf(int i, java.util.BitSet known) {
        if (known.get(i)) return 4;
        if (a.progShort(i, 1) == 0 && a.progByte(i, 5) == 0) return 0;
        return a.progShort(i, 1) >= 21 ? 2 : 1;
    }

    static boolean matchesFilter(int filter, int state) {
        if (filter == 0) return true;
        if (filter == 1) return state == 0;
        if (filter == 2) return state == 1;
        if (filter == 3) return state == 2;
        return state == 4;
    }

    private String meaningOf(int idx) {
        JSONObject o = a.readWordLine(idx);
        if (o == null) return "";
        JSONObject c = o.optJSONObject("content");
        JSONObject w = c == null ? null : c.optJSONObject("word");
        JSONObject body = w == null ? null : w.optJSONObject("content");
        JSONArray tr = body == null ? null : body.optJSONArray("trans");
        if (tr == null) return "";
        for (int k = 0; k < tr.length(); k++) {
            JSONObject t = tr.optJSONObject(k);
            if (t != null) {
                String s = (t.optString("pos", "") + " " + t.optString("tranCn", "")).trim();
                if (!s.isEmpty()) return s;
            }
        }
        return "";
    }

    private void appendPage() {
        int end = Math.min(shown + 12, ids.size());
        java.util.BitSet known = PersonalWords.skipped(a);
        for (int k = shown; k < end; k++) {
            final int idx = ids.get(k);
            String head = a.wWords.get(idx);
            String meaning = meaningOf(idx);
            int state = stateOf(idx, known);
            String text = head + (meaning.isEmpty() ? "" : "\n" + meaning) + "\n" + stateLabel(state);
            TextView row = a.wordBtn(text, false);
            row.setSingleLine(false);
            row.setMaxLines(5);
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setGravity(Gravity.CENTER);
            row.setOnClickListener(v -> a.showWordDetail(idx));
            listBox.addView(row, a.wrapGap(6));
        }
        shown = end;
        moreBtn.setVisibility(shown >= ids.size() ? View.GONE : View.VISIBLE);
    }

    private void showBookPicker() {
        final List<MainActivity.WordBook> ready = new ArrayList<MainActivity.WordBook>();
        for (MainActivity.WordBook b : a.wordBooks) if (a.bookDownloaded(b)) ready.add(b);
        PersonalLibrary menu = new PersonalLibrary(a);
        menu.box.addView(a.pageTitle("切换词书"), a.wrap());
        if (ready.isEmpty()) menu.box.addView(a.grayTip("还没有下载词书"), a.wrap());
        for (MainActivity.WordBook b : ready) {
            boolean on = a.curBook != null && a.curBook.id.equals(b.id);
            menu.button((on ? "● " : "") + b.name + " · " + b.words + " 词", () -> {
                a.curBook = b;
                a.prefs.edit().putString("word_book", b.id).apply();
                a.wordIdxReady = false;
                menu.dialog.dismiss();
                render();
            });
        }
        a.padInner(menu.box);
        menu.display();
    }

    private static String stateLabel(int state) {
        return state == 4 ? "熟词" : state == 0 ? "未学" : state == 1 ? "学习中" : "已掌握";
    }
}
