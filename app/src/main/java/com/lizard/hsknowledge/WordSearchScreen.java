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

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/** 搜词页：有网走有道，没网在所有已下载词书里按前缀/中文找。 */
final class WordSearchScreen {
    private final MainActivity a;

    private static final int WORD_SEARCH_LIMIT = 20;
    private static final int WORD_SEARCH_HIST_MAX = 20;   // 最近搜索最多留 20 条
    private static final String WORD_SEARCH_HIST_KEY = "word_search_hist";
    private static final String SEARCH_SUGGEST = "https://dict.youdao.com/suggest?doctype=json&num=8&q=";
    private static final String SEARCH_DICT = "https://dict.youdao.com/jsonapi?q=";
    private static final int SEARCH_PER_BOOK = 40;      // 每本书最多取这么多前缀命中，再一起排序取前 20

    WordSearchScreen(MainActivity a) { this.a = a; }

    void build() {
        a.wordSearchScroll = new OverScrollScrollView(a);
        a.wordSearchScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordSearchScroll);
        a.wordSearchInner = new LinearLayout(a);
        a.wordSearchInner.setOrientation(LinearLayout.VERTICAL);
        a.wordSearchScroll.addView(a.wordSearchInner);
        a.wordSearchScreen.addView(a.wordSearchScroll, a.lw());
    }

    private void loadWordSearchHist() {
        a.wSearchHist.clear();
        String raw = a.prefs.getString(WORD_SEARCH_HIST_KEY, "");
        if (raw.length() == 0) return;
        try {
            org.json.JSONArray ja = new org.json.JSONArray(raw);
            for (int i = 0; i < ja.length() && a.wSearchHist.size() < WORD_SEARCH_HIST_MAX; i++) {
                String w = ja.optString(i, "").trim();
                if (w.length() == 0 || w.length() > 40 || hasWordSearchHist(w)) continue;
                a.wSearchHist.add(w);
            }
        } catch (Throwable ignored) { }
    }

    private boolean hasWordSearchHist(String w) {
        for (String s : a.wSearchHist) if (s.equalsIgnoreCase(w)) return true;
        return false;
    }

    private void saveWordSearchHist() {
        org.json.JSONArray ja = new org.json.JSONArray();
        for (String w : a.wSearchHist) ja.put(w);
        a.prefs.edit().putString(WORD_SEARCH_HIST_KEY, ja.toString()).apply();
    }

    /** 同一个词先去掉再放最前，超出上限丢最旧的。 */
    private void pushWordSearchHist(String word) {
        if (word == null) return;
        String w = word.trim();
        if (w.length() == 0 || w.length() > 40) return;
        for (int i = 0; i < a.wSearchHist.size(); i++) {
            if (a.wSearchHist.get(i).equalsIgnoreCase(w)) { a.wSearchHist.remove(i); break; }
        }
        a.wSearchHist.add(0, w);
        while (a.wSearchHist.size() > WORD_SEARCH_HIST_MAX) a.wSearchHist.remove(a.wSearchHist.size() - 1);
        saveWordSearchHist();
        if (a.screen == MainActivity.S_WORD_SEARCH) renderWordSearchHist();
    }

    private void clearWordSearchHist() {
        a.wSearchHist.clear();
        a.prefs.edit().remove(WORD_SEARCH_HIST_KEY).apply();
        renderWordSearchHist();
        a.toast("搜索记录已清空");
    }

    /** 只有输入框是空的时候才显示历史；整个区块随搜词页一起滚，不另做内层滚动。 */
    void renderWordSearchHist() {
        if (a.wSearchHistBox == null) return;
        boolean emptyInput = a.wSearchBox == null || a.wSearchBox.getText().toString().trim().length() == 0;
        if (!emptyInput || a.wSearchHist.isEmpty()) {
            a.wSearchHistBox.setVisibility(View.GONE);
            a.wSearchHistBox.removeAllViews();
            return;
        }
        a.wSearchHistBox.setVisibility(View.VISIBLE);
        a.wSearchHistBox.removeAllViews();

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(a);
        t.setText("最近搜索");
        t.setTextSize(a.m.subtitleSize - 2f);
        t.setTextColor(MainActivity.C_SUB);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView clear = new TextView(a);
        clear.setText("清空");
        clear.setTextSize(a.m.subtitleSize - 2f);
        clear.setTextColor(MainActivity.C_PRIMARY);
        clear.setPadding(a.dp(10), a.dp(6), a.dp(4), a.dp(6));
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.confirmAction("清空搜索记录？",
                        "最近点开过的词会被清掉，词书、背诵记录和其他收藏都不受影响。",
                        "确认清空", 0xFFFFB74D, new Runnable() {
                            public void run() { clearWordSearchHist(); }
                        });
            }
        });
        head.addView(clear, a.wrap());
        a.wSearchHistBox.addView(head, a.wrap());

        for (int i = 0; i < a.wSearchHist.size(); i++) {
            final String w = a.wSearchHist.get(i);
            TextView row = new TextView(a);
            row.setText(w);
            row.setTextSize(a.m.backSize - 1f);
            row.setTextColor(MainActivity.C_PRIMARY);
            row.setSingleLine(true);
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
            a.applyClickBg(row, MainActivity.C_PILL);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    if (a.wSearchBox == null) return;
                    a.wSearchBox.setText(w);
                    a.wSearchBox.setSelection(w.length());
                    if (a.wSearchDebounce != null) a.wSearchHandler.removeCallbacks(a.wSearchDebounce);
                    fillWordResultsNow(w);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    a.vibrate();
                    a.wSearchHist.remove(w);
                    saveWordSearchHist();
                    renderWordSearchHist();
                    a.toast("已删除「" + w + "」");
                    return true;
                }
            });
            a.wSearchHistBox.addView(row, a.wrapGap(3));
        }
    }

    void renderWordSearch() {
        a.loadWordBooks();
        a.wSearchKey = "";
        a.wSearchSeq++;
        a.wordSearchInner.removeAllViews();
        a.wordSearchInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            // 跟着入口走：从英语科目进来就回科目页，从背单词主页进来才主页
            public void onClick(View v) { a.goBack(a.backTarget()); }
        }), a.wrapM());
        a.wordSearchInner.addView(a.pageTitle("搜索单词"), a.wrap());

        boolean anyBook = !downloadedBooks().isEmpty();
        if (!anyBook && !a.online()) {
            a.wSearchHistBox = null;
            a.wordSearchInner.addView(a.grayTip("没有已下载的词书，也没有网络。先去「背单词设置」下载一本，或连上网再搜。"), a.wrap());
            return;
        }

        a.wSearchBox = new android.widget.EditText(a);
        a.wSearchBox.setHint("输入英文或中文");
        a.wSearchBox.setSingleLine(true);
        a.wSearchBox.setTextSize(a.m.subtitleSize);
        a.wSearchBox.setTextColor(MainActivity.C_TEXT);
        a.wSearchBox.setHintTextColor(0xFF666666);
        a.wSearchBox.setBackground(a.pill(MainActivity.C_PILL));
        a.wSearchBox.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        a.wSearchBox.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        a.wSearchBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable e) {
                onSearchInput(e.toString().trim());
            }
        });
        a.wordSearchInner.addView(a.wSearchBox, a.wrapGap(6));   // 搜索框和第一条结果不能贴在一起

        a.wSearchStatus = new TextView(a);
        a.wSearchStatus.setTextSize(a.m.subtitleSize - 2f);
        a.wSearchStatus.setTextColor(MainActivity.C_SUB);
        a.wSearchStatus.setGravity(Gravity.CENTER);
        a.wSearchStatus.setPadding(a.dp(4), a.dp(2), a.dp(4), a.dp(2));
        a.wordSearchInner.addView(a.wSearchStatus, a.wrap());

        a.wSearchHistBox = new LinearLayout(a);
        a.wSearchHistBox.setOrientation(LinearLayout.VERTICAL);
        a.wordSearchInner.addView(a.wSearchHistBox, a.wrapGap(6));

        a.wSearchResults = new LinearLayout(a);
        a.wSearchResults.setOrientation(LinearLayout.VERTICAL);
        a.wordSearchInner.addView(a.wSearchResults, a.wrapGap(4));
        a.wordSearchInner.addView(a.grayTip("英文按开头几个字母匹配，中文按释义找；点结果看完整释义。"), a.wrap());
        a.padInner(a.wordSearchInner);

        updateSearchStatus();
        loadWordSearchHist();
        renderWordSearchHist();
        ensureSearchIndexAsync();     // 还没输就先在后台把词库整理好，别等第一下按键
    }

    /** 输入变化：350ms 防抖，打字过程中不每敲一个字母就发一次请求。 */
    private void onSearchInput(String q) {
        a.wSearchKey = q;
        a.wSearchSeq++;
        if (a.wSearchDebounce != null) a.wSearchHandler.removeCallbacks(a.wSearchDebounce);
        if (q.length() == 0) {
            if (a.wSearchResults != null) a.wSearchResults.removeAllViews();
            renderWordSearchHist();
            updateSearchStatus();
            return;
        }
        if (a.wSearchHistBox != null) a.wSearchHistBox.setVisibility(View.GONE);
        final String key = q;
        a.wSearchDebounce = new Runnable() {
            public void run() {
                if (!key.equals(a.wSearchKey)) return;
                fillWordResultsNow(key);
            }
        };
        a.wSearchHandler.postDelayed(a.wSearchDebounce, 350);
    }

    private void fillWordResultsNow(String key) {
        if (a.wSearchResults == null || a.screen != MainActivity.S_WORD_SEARCH) return;
        a.wSearchResults.removeAllViews();
        if (netSearchUsable()) searchOnline(key);
        else searchLocal(key);
    }

    /** 有网 → 有道；请求失败过一次就静默 60 秒，期间直接搜本地。 */
    private boolean netSearchUsable() {
        if (!a.online()) return false;
        return System.currentTimeMillis() >= a.wNetSearchDead;
    }

    // ---- 本地：所有已下载词书一起搜 ----

    /** 书单指纹：书 id + 词书大小 + 索引大小。下载/删除一本书，指纹就变了。 */
    private String searchIxSignature() {
        StringBuilder sb = new StringBuilder();
        for (MainActivity.WordBook b : a.wordBooks) {
            if (!a.bookDownloaded(b)) continue;
            sb.append(b.id).append(':')
                    .append(a.bookJson(b.id).length()).append('/')
                    .append(a.bookIdx(b.id).length()).append(';');
        }
        return sb.toString();
    }

    private ArrayList<MainActivity.WordBook> downloadedBooks() {
        ArrayList<MainActivity.WordBook> out = new ArrayList<MainActivity.WordBook>();
        for (MainActivity.WordBook b : a.wordBooks) if (a.bookDownloaded(b) && a.bookIdx(b.id).exists()) out.add(b);
        return out;
    }

    /** 后台整理多书索引；已经是最新就直接返回。 */
    private void ensureSearchIndexAsync() {
        if (a.searchIxBuilding) return;
        final String sig = searchIxSignature();
        if (sig.equals(a.searchIxSig) && (!a.searchIx.isEmpty() || sig.length() == 0)) return;
        if (sig.length() == 0) {
            a.searchIx.clear();
            a.searchIxSig = "";
            a.searchIxWords = 0;
            updateSearchStatus();
            return;
        }
        a.searchIxBuilding = true;
        updateSearchStatus();
        a.runBg("wordsearch-index", new Runnable() {
            public void run() {
                final ArrayList<MainActivity.BookIx> built = buildSearchIndex();
                int total = 0;
                if (built != null) for (MainActivity.BookIx b : built) total += b.words.size();
                final int tot = total;
                a.postUi(new Runnable() {
                    public void run() {
                        a.searchIxBuilding = false;
                        if (built != null) {
                            a.searchIx.clear();
                            a.searchIx.addAll(built);
                            a.searchIxSig = sig;
                            a.searchIxWords = tot;
                        }
                        updateSearchStatus();
                        if (a.screen == MainActivity.S_WORD_SEARCH && a.wSearchKey.length() > 0) fillWordResultsNow(a.wSearchKey);
                    }
                });
            }
        });
    }

     ArrayList<MainActivity.BookIx> buildSearchIndex() {
        ArrayList<MainActivity.BookIx> out = new ArrayList<MainActivity.BookIx>();
        for (MainActivity.WordBook b : downloadedBooks()) {
            try {
                MainActivity.BookIx ix = new MainActivity.BookIx();
                ix.id = b.id;
                ix.name = b.name;
                java.io.DataInputStream in = new java.io.DataInputStream(
                        new java.io.BufferedInputStream(new java.io.FileInputStream(a.bookIdx(b.id))));
                try {
                    if (in.readInt() != 0x48575A31) continue;
                    int n = in.readInt();
                    ix.words.ensureCapacity(n);
                    ix.off = new int[n];
                    ix.len = new int[n];
                    for (int i = 0; i < n; i++) {
                        ix.words.add(a.rStr(in));
                        ix.off[i] = in.readInt();
                        ix.len[i] = in.readInt();
                    }
                } finally {
                    try { in.close(); } catch (Exception ignored) { }
                }
                ix.sortWords();
                if (!ix.words.isEmpty()) out.add(ix);
            } catch (Throwable ignored) {
                // 单本坏了就跳过，别让整个搜索页打不开
            }
        }
        return out;
    }

    private void searchLocal(String key) {
        if (isChinese(key)) { searchLocalChinese(key); return; }   // 中文按释义反查
        if (a.searchIxBuilding) { showSearchNote("正在整理词库…"); return; }
        if (!a.searchIxSig.equals(searchIxSignature())) {
            ensureSearchIndexAsync();
            showSearchNote("正在整理词库…");
            return;
        }
        if (a.searchIx.isEmpty()) { showSearchNote("还没有已下载的词书"); return; }

        final String low = key.toLowerCase();
        ArrayList<MainActivity.Hit> hits = new ArrayList<MainActivity.Hit>();
        for (int bi = 0; bi < a.searchIx.size(); bi++) {
            MainActivity.BookIx bk = a.searchIx.get(bi);
            int[] srt = bk.sorted;
            if (srt == null) continue;
            int lo = 0, hi = srt.length;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (bk.words.get(srt[mid]).compareToIgnoreCase(low) < 0) lo = mid + 1;
                else hi = mid;
            }
            int take = 0;
            for (int i = lo; i < srt.length && take < SEARCH_PER_BOOK; i++) {
                String w = bk.words.get(srt[i]);
                if (!startsWithIgnoreCase(w, low)) break;
                hits.add(new MainActivity.Hit(w, bk, srt[i]));
                take++;
            }
        }
        if (hits.isEmpty()) { showSearchNote("没找到以「" + key + "」开头的词"); return; }

        java.util.Collections.sort(hits, new java.util.Comparator<MainActivity.Hit>() {
            public int compare(MainActivity.Hit a, MainActivity.Hit b) { return a.word.compareToIgnoreCase(b.word); }
        });
        ArrayList<MainActivity.Hit> top = new ArrayList<MainActivity.Hit>();
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        for (int i = 0; i < hits.size() && top.size() < WORD_SEARCH_LIMIT; i++) {
            MainActivity.Hit h = hits.get(i);
            if (seen.add(h.word.toLowerCase())) top.add(h);      // 同一词在多本书里只留一条
        }
        renderLocalHits(top);
    }

    /** 输入里只要有一个非 ASCII 字符就当中文：英文前缀搜不到中文，得按释义反查。 */
    private static boolean isChinese(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) > 0x7F) return true;
        return false;
    }

    /** 离线中文搜索：把已下载的词书逐本扫一遍，找释义里含这个中文的词。
     *  不建额外索引（建索引要读全部正文，一样慢），扫的时候字节级预筛，
     *  只有「这一行含关键词」才解析 JSON 确认，命中的行直接用 .idx 的词头。 */
    private void searchLocalChinese(final String key) {
        if (a.searchIxBuilding || !a.searchIxSig.equals(searchIxSignature())) {
            ensureSearchIndexAsync();
            showSearchNote("正在整理词库…");
            return;
        }
        if (a.searchIx.isEmpty()) { showSearchNote("还没有已下载的词书"); return; }

        final ArrayList<MainActivity.BookIx> books = new ArrayList<MainActivity.BookIx>(a.searchIx);
        if (a.curBook != null) {          // 正在背的那本排最前，通常就是用户想找的
            for (int i = 0; i < books.size(); i++) {
                if (books.get(i).id.equals(a.curBook.id)) {
                    books.add(0, books.remove(i));
                    break;
                }
            }
        }
        final int seq = a.wSearchSeq;
        showSearchNote("正在词书里找「" + key + "」…");
        a.runBg("wordsearch-local", new Runnable() {
            public void run() {
                final byte[] kb = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                final ArrayList<MainActivity.Hit> hits = new ArrayList<MainActivity.Hit>();
                final ArrayList<String> means = new ArrayList<String>();
                long deadline = System.currentTimeMillis() + 8000L;    // 书多的时候别无限扫
                for (int i = 0; i < books.size(); i++) {
                    scanBookChinese(books.get(i), kb, key, seq, hits, means, WORD_SEARCH_LIMIT, deadline);
                    if (seq != a.wSearchSeq) return;
                    if (hits.size() >= WORD_SEARCH_LIMIT) break;
                    if (System.currentTimeMillis() > deadline) break;
                }
                a.postUi(new Runnable() {
                    public void run() {
                        if (seq != a.wSearchSeq || a.screen != MainActivity.S_WORD_SEARCH || a.wSearchResults == null) return;
                        renderChineseHits(key, hits, means);
                    }
                });
            }
        });
    }

    /** 扫一本书的正文；行号只在「有词头的行」上递增，必须和 .idx 的计数规则一致。 */
     void scanBookChinese(MainActivity.BookIx bk, byte[] kb, String key, int seq,
                                 ArrayList<MainActivity.Hit> hits, ArrayList<String> means,
                                 int max, long deadline) {
        java.io.BufferedInputStream in = null;
        try {
            in = new java.io.BufferedInputStream(new java.io.FileInputStream(a.bookJson(bk.id)), 64 * 1024);
            byte[] buf = new byte[64 * 1024];
            byte[] line = new byte[96 * 1024];
            int lineLen = 0, lineNo = 0, n;
            while ((n = in.read(buf)) > 0) {
                for (int i = 0; i < n; i++) {
                    byte c = buf[i];
                    if (c == '\n') {
                        if (lineLen > 0) {
                            String head = a.headOf(line, lineLen);
                            if (head != null) {
                                if (containsBytes(line, lineLen, kb)) {
                                    String mean = meaningOfLine(line, lineLen);
                                    if (mean != null && mean.indexOf(key) >= 0) {
                                        hits.add(new MainActivity.Hit(head, bk, lineNo));
                                        means.add(mean);
                                        if (hits.size() >= max) return;
                                    }
                                }
                                lineNo++;
                            }
                        }
                        lineLen = 0;
                    } else if (lineLen < line.length) {
                        line[lineLen++] = c;
                    }
                }
                if (seq != a.wSearchSeq || System.currentTimeMillis() > deadline) return;
            }
            if (lineLen > 0) {
                String head = a.headOf(line, lineLen);
                if (head != null && containsBytes(line, lineLen, kb)) {
                    String mean = meaningOfLine(line, lineLen);
                    if (mean != null && mean.indexOf(key) >= 0) {
                        hits.add(new MainActivity.Hit(head, bk, lineNo));
                        means.add(mean);
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) { }
        }
    }

    /** 字节里找一段字节（中文按 UTF-8 直接比，不用先解码整行）。 */
    private static boolean containsBytes(byte[] hay, int len, byte[] key) {
        if (key.length == 0 || len < key.length) return false;
        int last = len - key.length;
        outer:
        for (int i = 0; i <= last; i++) {
            if (hay[i] != key[0]) continue;
            for (int k = 1; k < key.length; k++) if (hay[i + k] != key[k]) continue outer;
            return true;
        }
        return false;
    }

    private String meaningOfLine(byte[] line, int len) {
        try { return a.meaningOf(new JSONObject(new String(line, 0, len, "UTF-8"))); }
        catch (Throwable e) { return null; }
    }

     void renderChineseHits(String key, ArrayList<MainActivity.Hit> hits, ArrayList<String> means) {
        if (a.wSearchResults == null) return;
        a.wSearchResults.removeAllViews();
        if (hits.isEmpty()) { showSearchNote("本地词书里没有含「" + key + "」的词"); return; }
        for (int i = 0; i < hits.size(); i++) {
            MainActivity.Hit h = hits.get(i);
            a.wSearchResults.addView(wordResultRow(h.word, means.get(i), h.bk.name, h.bk, h.line, null), a.wrapGap(4));
        }
    }

    /** 大小写不敏感的前缀判断；low 已经是小写，逐字符比，别用正则。 */
    private static boolean startsWithIgnoreCase(String w, String low) {
        if (w == null || w.length() < low.length()) return false;
        for (int i = 0; i < low.length(); i++) {
            char a = w.charAt(i);
            if (a >= 'A' && a <= 'Z') a = (char) (a + 32);
            if (a != low.charAt(i)) return false;
        }
        return true;
    }

    /** 同一本书只开一次文件，20 条释义一次读完——每条都开关文件在手表上能感觉出来。 */
     void renderLocalHits(ArrayList<MainActivity.Hit> hits) {
        if (a.wSearchResults == null) return;
        a.wSearchResults.removeAllViews();
        java.util.HashMap<String, java.io.RandomAccessFile> rafs =
                new java.util.HashMap<String, java.io.RandomAccessFile>();
        try {
            for (int i = 0; i < hits.size(); i++) {
                final MainActivity.Hit h = hits.get(i);
                String mean = "";
                try {
                    java.io.RandomAccessFile rf = rafs.get(h.bk.id);
                    if (rf == null) {
                        rf = new java.io.RandomAccessFile(a.bookJson(h.bk.id), "r");
                        rafs.put(h.bk.id, rf);
                    }
                    mean = a.meaningAt(rf, h.bk, h.line);
                } catch (Throwable ignored) { }
                a.wSearchResults.addView(wordResultRow(h.word, mean, h.bk.name, h.bk, h.line, null), a.wrapGap(4));
            }
        } finally {
            for (java.io.RandomAccessFile rf : rafs.values()) {
                try { rf.close(); } catch (Exception ignored) { }
            }
        }
    }

    private void showSearchNote(String text) {
        if (a.wSearchResults == null) return;
        a.wSearchResults.removeAllViews();
        TextView none = new TextView(a);
        none.setText(text);
        none.setTextSize(a.m.subtitleSize - 1f);
        none.setTextColor(MainActivity.C_SUB);
        none.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(10));
        none.setGravity(Gravity.CENTER);
        a.wSearchResults.addView(none, a.wrap());
    }

    private void updateSearchStatus() {
        if (a.wSearchStatus == null) return;
        if (a.searchIxBuilding) { a.wSearchStatus.setText("正在整理词库…"); return; }
        int books = downloadedBooks().size();
        if (netSearchUsable()) {
            a.wSearchStatus.setText(books > 0
                    ? "在线 · 有道词典（没网时搜本地 " + books + " 本词书）"
                    : "在线 · 有道词典");
        } else if (books > 0) {
            a.wSearchStatus.setText("离线 · 本地 " + books + " 本词书，共 " + a.searchIxWords + " 词");
        } else {
            a.wSearchStatus.setText("离线，也没有已下载的词书");
        }
    }

    // ---- 在线：有道词典（免 key、免登录） ----

    private void searchOnline(final String key) {
        ArrayList<String[]> cached = a.suggestCache.get(key.toLowerCase());
        if (cached != null) { renderOnlineRows(cached); return; }

        final int seq = a.wSearchSeq;
        a.runBg("wordsearch-online", new Runnable() {
            public void run() {
                String body = null;
                try { body = a.httpGetTextDict(SEARCH_SUGGEST + urlEnc(key), 4000, 6000); }
                catch (Exception e) {
                    a.noteFailure("word-search", "online-suggest", e);
                    body = null;
                }
                final String b = body;
                a.postUi(new Runnable() {
                    public void run() {
                        if (seq != a.wSearchSeq || a.screen != MainActivity.S_WORD_SEARCH || a.wSearchResults == null) return;
                        if (b == null) {
                            // 连了网但没有外网（或接口不通）：退回本地，并把网络静默一分钟
                            a.wNetSearchDead = System.currentTimeMillis() + 60000L;
                            updateSearchStatus();
                            a.toast("网络没响应，改搜本地词书");
                            searchLocal(key);
                            return;
                        }
                        ArrayList<String[]> entries = parseSuggest(b);
                        if (entries.isEmpty()) { searchLocal(key); return; }
                        if (a.suggestCache.size() > 40) a.suggestCache.clear();
                        a.suggestCache.put(key.toLowerCase(), entries);
                        renderOnlineRows(entries);
                    }
                });
            }
        });
    }

    private ArrayList<String[]> parseSuggest(String body) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            JSONObject o = new JSONObject(body);
            JSONObject data = o.optJSONObject("data");
            JSONArray arr = (data == null) ? null : data.optJSONArray("entries");
            if (arr == null) return out;
            for (int i = 0; i < arr.length() && out.size() < 8; i++) {
                JSONObject e = arr.optJSONObject(i);
                if (e == null) continue;
                String w = e.optString("entry", "").trim();
                if (w.length() == 0) continue;
                String explain = stripHtml(e.optString("explain", ""));
                out.add(new String[]{w, explain, englishFrom(explain, w)});
            }
        } catch (Throwable ignored) { }
        return out;
    }

    private void renderOnlineRows(ArrayList<String[]> entries) {
        if (a.wSearchResults == null) return;
        a.wSearchResults.removeAllViews();
        for (int i = 0; i < entries.size(); i++) {
            String[] e = entries.get(i);
            String query = (e.length > 2 && e[2] != null && e[2].length() > 0) ? e[2] : e[0];
            a.wSearchResults.addView(wordResultRow(e[0], e[1], "有道", null, -1, query), a.wrapGap(4));
        }
    }

    /** 中文词条点开要查对应的英文：explain 是「abandon; give up; waive」，取第一段。 */
    private static String englishFrom(String explain, String word) {
        if (!isChinese(word)) return word;
        String s = explain == null ? "" : explain;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ';' || c == '；' || c == ',') { s = s.substring(0, i); break; }
        }
        s = s.replace(" sth", "").replace(" sb", "").trim();
        return s.length() > 0 ? s : word;
    }

    /** 点一条网络结果：本地词书里正好有这个词就直接开本地词条（释义、例句都更全），
     *  没有再去查有道。搜索本身是联网的，点开走哪条路只看谁的信息更全。 */
    private void openOnlineWord(final String word) {
        MainActivity.Hit local = findLocalExact(word);
        if (local != null) { pushWordSearchHist(word); a.showWordDetail(local.bk, local.line); return; }
        a.toast("正在查 " + word + "…");
        a.runBg("wordsearch-word", new Runnable() {
            public void run() {
                JSONObject o = null;
                try { o = new JSONObject(a.httpGetTextDict(SEARCH_DICT + urlEnc(word), 4000, 8000)); }
                catch (Exception e) {
                    a.noteFailure("word-search", "online-word", e);
                    o = null;
                }
                final JSONObject r = o;
                a.postUi(new Runnable() {
                    public void run() {
                        if (r == null) { a.toast("查询失败，检查网络"); return; }
                        // 查到了才记进最近搜索，失败或空结果不留死词
                        if (showOnlineCard(r, word)) pushWordSearchHist(word);
                        else a.toast("有道也没查到这个词");
                    }
                });
            }
        });
    }

    /** 在已建好的多书索引里找完全一样的词（大小写不敏感）。 */
     MainActivity.Hit findLocalExact(String word) {
        String low = word.toLowerCase();
        for (int bi = 0; bi < a.searchIx.size(); bi++) {
            MainActivity.BookIx bk = a.searchIx.get(bi);
            int[] srt = bk.sorted;
            if (srt == null) continue;
            int lo = 0, hi = srt.length;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (bk.words.get(srt[mid]).compareToIgnoreCase(low) < 0) lo = mid + 1;
                else hi = mid;
            }
            if (lo < srt.length && bk.words.get(srt[lo]).equalsIgnoreCase(word))
                return new MainActivity.Hit(bk.words.get(srt[lo]), bk, srt[lo]);
        }
        return null;
    }

    /** 有道 jsonapi → 弹窗要的 词 / 音标 / 释义 / 例句。查不到返回 false。 */
    private boolean showOnlineCard(JSONObject o, String word) {
        String head = word;
        String phone = "";
        ArrayList<String> lines = new ArrayList<String>();
        ArrayList<String[]> sents = new ArrayList<String[]>();

        JSONObject simple = o.optJSONObject("simple");
        JSONArray sw = (simple == null) ? null : simple.optJSONArray("word");
        if (sw != null && sw.length() > 0) {
            JSONObject w0 = sw.optJSONObject(0);
            if (w0 != null) {
                phone = w0.optString("usphone", "");
                if (phone.length() == 0) phone = w0.optString("ukphone", "");
                String h = w0.optString("return-phrase", "");
                if (h.length() > 0) head = h;
            }
        }

        JSONObject ec = o.optJSONObject("ec");
        JSONArray ew = (ec == null) ? null : ec.optJSONArray("word");
        if (ew != null && ew.length() > 0) {
            JSONObject w0 = ew.optJSONObject(0);
            if (w0 != null) {
                if (phone.length() == 0) {
                    phone = w0.optString("usphone", "");
                    if (phone.length() == 0) phone = w0.optString("ukphone", "");
                }
                JSONArray trs = w0.optJSONArray("trs");
                if (trs != null) {
                    for (int i = 0; i < trs.length(); i++) {
                        JSONObject t = trs.optJSONObject(i);
                        if (t == null) continue;
                        JSONArray tr = t.optJSONArray("tr");
                        if (tr == null) continue;
                        for (int k = 0; k < tr.length(); k++) {
                            JSONObject trk = tr.optJSONObject(k);
                            if (trk == null) continue;
                            JSONObject l = trk.optJSONObject("l");
                            JSONArray li = (l == null) ? null : l.optJSONArray("i");
                            if (li == null) continue;
                            for (int m = 0; m < li.length(); m++) {
                                String line = li.optString(m, "");
                                if (line != null && line.length() > 0) lines.add(line);
                            }
                        }
                    }
                }
            }
        }

        JSONObject sp = o.optJSONObject("blng_sents_part");
        JSONArray pair = (sp == null) ? null : sp.optJSONArray("sentence-pair");
        if (pair != null) {
            for (int i = 0; i < pair.length() && sents.size() < 2; i++) {
                JSONObject p = pair.optJSONObject(i);
                if (p == null) continue;
                String en = stripHtml(p.optString("sentence", ""));
                String cn = stripHtml(p.optString("sentence-translation", ""));
                if (en.length() == 0) continue;
                sents.add(new String[]{en, cn});
            }
        }

        if (lines.isEmpty()) {
            // 中文词条：有道只给 fanyi（对应英文），没有 ec
            JSONObject fanyi = o.optJSONObject("fanyi");
            String tran = (fanyi == null) ? "" : fanyi.optString("tran", "");
            if (tran.length() > 0) lines.add(tran.replace("\n", "；"));
        }
        if (lines.isEmpty()) return false;
        a.showDictCard(head, phone, lines, sents);
        return true;
    }

    /** 联想的 explain 和例句里带 <b> 高亮，弹窗里不认标签，先去掉。 */
    private static String stripHtml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        boolean tag = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '<') tag = true;
            else if (ch == '>') tag = false;
            else if (!tag) sb.append(ch);
        }
        return sb.toString().replace("&quot;", "\"").replace("&amp;", "&")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ");
    }

    private static String urlEnc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    /** 一条结果行：词 + 来源（右侧小字）+ 释义。open 为空时点开走「联网查词」。 */
    private View wordResultRow(final String word, String mean, String from,
                               final MainActivity.BookIx bk, final int line, final String query) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MainActivity.C_PILL);
        bg.setCornerRadius(a.dp(10));
        row.setBackgroundDrawable(bg);

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView t1 = new TextView(a);
        t1.setText(word);
        t1.setTextSize(a.m.backSize - 1f);
        t1.setTextColor(MainActivity.C_PRIMARY);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams t1lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(t1, t1lp);

        if (from != null && from.length() > 0) {
            TextView t3 = new TextView(a);
            t3.setText(from);
            t3.setTextSize(a.m.subtitleSize - 3f);
            t3.setTextColor(MainActivity.C_SUB);
            t3.setSingleLine(true);
            t3.setEllipsize(TextUtils.TruncateAt.END);
            t3.setMaxWidth(a.dp(96));      // 书名字长，别把词头挤没了
            t3.setPadding(a.dp(6), 0, 0, 0);
            top.addView(t3);
        }
        row.addView(top, a.wrap());

        if (mean != null && mean.length() > 0) {
            TextView t2 = new TextView(a);
            t2.setText(mean);
            t2.setTextSize(a.m.subtitleSize - 2f);
            t2.setTextColor(MainActivity.C_SUB);
            t2.setSingleLine(true);
            t2.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(t2);
        }

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (bk != null) { pushWordSearchHist(word); a.showWordDetail(bk, line); return; }
                if (isChinese(word)) {
                    // 中文词条：一个中文往往对应好几个英文，先让用户挑，再查那个词
                    ArrayList<String> cands = parseCandidates(mean, word);
                    if (cands.size() <= 1) {
                        openOnlineWord(cands.isEmpty() ? word : cands.get(0));
                    } else {
                        showWordPickDialog(cands);
                    }
                } else {
                    openOnlineWord(query == null || query.length() == 0 ? word : query);
                }
            }
        });
        return row;
    }

    /** 中文词条的 explain 是一串英文对应（abandon; give up; waive），拆成候选；只留英文。 */
    private static ArrayList<String> parseCandidates(String explain, String word) {
        ArrayList<String> out = new ArrayList<String>();
        String s = explain == null ? "" : explain;
        for (String part : s.split("[;；,，]")) {
            String c = part.trim();
            if (c.length() == 0 || isChinese(c)) continue;
            c = c.replace(" sth", "").replace(" sb", "").trim();
            if (c.length() > 0 && !out.contains(c)) out.add(c);
        }
        if (out.isEmpty() && word != null && word.length() > 0 && !isChinese(word)) out.add(word);
        return out;
    }

    /** 中文搜词命中多个英文：先弹这个让用户挑一个，点完再查那个词。
     *  内容全部展开，超屏就整个弹窗上下滚——不嵌内层滚动容器。 */
    private void showWordPickDialog(final List<String> cands) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF151515);
        bg.setCornerRadius(a.dp(16));
        box.setBackgroundDrawable(bg);

        final AlertDialog[] dh = new AlertDialog[1];

        TextView t = new TextView(a);
        t.setText("选一个单词看释义");
        t.setTextSize(a.m.subtitleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        for (int i = 0; i < cands.size(); i++) {
            final String w = cands.get(i);
            TextView row = new TextView(a);
            row.setText(w);
            row.setTextSize(a.m.subtitleSize - 1f);
            row.setTextColor(MainActivity.C_TEXT);
            row.setGravity(Gravity.CENTER);
            row.setSingleLine(true);
            row.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            row.setPadding(a.dp(8), a.dp(7), a.dp(8), a.dp(7));
            row.setBackgroundDrawable(a.pill(MainActivity.C_PILL));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    if (dh[0] != null) { try { dh[0].dismiss(); } catch (Throwable ignored) { } }
                    openOnlineWord(w);
                }
            });
            LinearLayout.LayoutParams lp = a.wrap();
            lp.bottomMargin = a.dp(3);
            box.addView(row, lp);
        }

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

        // 内容全部展开，外面套一层滚动容器：超屏就整个弹窗上下滑
        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box);

        AlertDialog d = new AlertDialog.Builder(a).setView(sc).create();
        dh[0] = d;
        a.tuneDialogWindow(d);   // 必须 show() 之前：否则窗口按不透明格式建，滚动会留残影
        a.sizeDialog(d, 0.9f);
        a.showDialog(d);
    }
}
