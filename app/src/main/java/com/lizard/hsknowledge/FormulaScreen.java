package com.lizard.hsknowledge;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 公式汇总页（P3-5）：从科目页顶部「公式汇总」入口进入，只显示当前科目的公式。
 *
 * 2026-12-18 按用户反馈重做：
 *  - 同一屏两层：第 1 层章节列表（13 章一屏看全，章名后带条数），第 2 层该章公式；
 *  - 章节列表层有搜索框（跨全部章节搜，结果按章分组直接显示完整卡片）；章内层不保留搜索框；
 *  - 返回：章内 → 章节列表（清空搜索），章节列表 → 数学科目页；右滑同理；
 *  - 两层都用 SvList 分页（首屏 12 行、滚动续载），**不能一次把 148 张卡片全建出来**；
 *  - 字号全部走 fsSp() / lsSp() / m.subtitleSize，跟随设置里的「显示调节」。
 */
final class FormulaScreen {
    private final MainActivity a;

    FormulaScreen(MainActivity activity) {
        this.a = activity;
    }

    /** 一行：kind 决定怎么造 View，data 是对应的数据（String / Group / Item）。 */
    private static final class Row {
        static final int GROUP = 0, ITEM = 1, TIP = 2;
        final int kind;
        final Object data;
        Row(int kind, Object data) { this.kind = kind; this.data = data; }
    }

    private MainActivity.SvList svList;
    private TextView title;
    private EditText searchBox;

    private String curKey = "";
    private List<FormulaData.Group> all = new ArrayList<FormulaData.Group>();
    private List<FormulaData.Group> shown = new ArrayList<FormulaData.Group>();
    private String query = "";
    private boolean suppressSearch = false;      // clearSearch 期间屏蔽 watcher，避免重复 bind
    private int level = 0;                   // 0 = 章节列表层，1 = 章内公式层
    private FormulaData.Group chapter;       // 第 2 层当前章节（null = 第 1 层）
    private final List<Row> rows = new ArrayList<Row>();

    void build() {
        if (svList != null) return;          // 只搭一次
        svList = a.new SvList();
        svList.addHead(a.makeBack("\u2039 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.formulaBackTarget()); }
        }));
        title = a.pageTitle("公式汇总");
        svList.addHead(title);

        searchBox = new EditText(a);
        searchBox.setHint("搜公式名称 / 说明 / 公式（如 求根、诱导公式）…");
        searchBox.setTextSize(a.m.subtitleSize);
        searchBox.setTextColor(a.C_TEXT);
        searchBox.setHintTextColor(a.C_SUB);
        searchBox.setSingleLine(true);
        searchBox.setBackgroundDrawable(a.pill(a.C_PILL));
        searchBox.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { }
            public void afterTextChanged(Editable s) {
                if (suppressSearch) return;
                query = s == null ? "" : s.toString();
                rebuildRows();
            }
        });
        svList.addHead(searchBox);
        a.formulaScreen.addView(svList.sc, a.lw());
    }

    /** 进入页面时调用（从科目页点「公式汇总」进来 → 永远回到章节列表层）。 */
    void render() {
        build();
        String key = a.curSubject == null ? "" : a.curSubject.key;
        String subjName = a.curSubject == null ? "" : a.curSubject.name;
        title.setText(subjName.length() > 0 ? ("公式汇总 · " + subjName) : "公式汇总");
        if (!key.equals(curKey)) {
            curKey = key;
            all = FormulaData.get(key, loadJson(key));
        }
        level = 0;
        chapter = null;
        clearSearch();
        rebuildRows();
    }

    // ---- 层级状态：给 MainActivity 的返回 / 右滑用 ----

    /** 当前是否在章内层。 */
    boolean inChapter() { return level == 1 && chapter != null; }

    /** 给 MainActivity.svOf 用：公式页的 SvList。 */
    MainActivity.SvList svList() { return svList; }

    /** 在章内层时返回上一级（章节列表）；返回 true 表示消费了这次返回。 */
    boolean backToChapters() {
        if (level != 1) return false;
        level = 0;
        chapter = null;
        clearSearch();
        rebuildRows();
        return true;
    }

    /** 进入某章。 */
    void openChapter(FormulaData.Group g) {
        if (g == null) return;
        chapter = g;
        level = 1;
        clearSearch();
        rebuildRows();
    }

    /** 右滑预览回滚用：当前章（null = 不在章内）。 */
    FormulaData.Group chapter() { return level == 1 ? chapter : null; }

    /** 右滑预览回滚：把层恢复成章内（重新 bind，行由缓存命中复用）。 */
    void restoreChapter(FormulaData.Group g) {
        if (g == null) return;
        chapter = g;
        level = 1;
        clearSearch();
        rebuildRows();
    }

    private void clearSearch() {
        query = "";
        if (searchBox != null && searchBox.getText().length() > 0) {
            suppressSearch = true;
            searchBox.setText("");
            suppressSearch = false;
        }
        showSearchBox(level == 0);
    }

    private void showSearchBox(boolean show) {
        if (searchBox != null) searchBox.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    // ---- 行重建 ----

    private void rebuildRows() {
        if (svList == null) return;
        rows.clear();
        if (level == 1 && chapter != null) {
            // 章内层：只列这一章的公式（不再按查询过滤）
            shown = new ArrayList<FormulaData.Group>();
            shown.add(chapter);
            for (FormulaData.Item it : chapter.items) {
                rows.add(new Row(Row.ITEM, it));
            }
        } else if (query.length() > 0) {
            // 章节列表层 + 搜索：跨全部章节，按章分组显示命中公式
            shown = FormulaData.search(all, query);
            int total = FormulaData.countItems(shown);
            rows.add(new Row(Row.TIP, total == 0 ? ("没有找到「" + query + "」") : (total + " 条公式")));
            for (FormulaData.Group g : shown) {
                rows.add(new Row(Row.GROUP, g));
                for (FormulaData.Item it : g.items) {
                    rows.add(new Row(Row.ITEM, it));
                }
            }
        } else {
            // 章节列表层：先列章节，章名后带条数
            shown = all;
            if (all.isEmpty()) {
                rows.add(new Row(Row.TIP, "这一科还没有整理公式"));
            } else {
                for (FormulaData.Group g : all) {
                    rows.add(new Row(Row.GROUP, g));
                }
            }
        }
        // 缓存 key 必须含 query：SvList 的 rowCache 命中只看 key，key 相同会复用上一次的渲染结果
        String k;
        if (level == 1 && chapter != null) {
            k = (a.curSubject == null ? "" : a.curSubject.key) + "|c|" + chapter.name;
        } else if (query.length() > 0) {
            k = (a.curSubject == null ? "" : a.curSubject.key) + "|s|" + query;
        } else {
            k = (a.curSubject == null ? "" : a.curSubject.key) + "|0";
        }
        // 首屏同步铺好再定位：否则分帧加载时页面先露出空列表，返回键/标题在中间，
        // 等行铺完才跳到顶部（真机反馈）。syncFirstRender 是 SvList 现成的机制（右滑预览同款）。
        svList.syncFirstRender = true;
        svList.bind(k, new MainActivity.RowSource() {
            public int size() { return rows.size(); }
            public View make(int i) {
                Row r = rows.get(i);
                if (r.kind == Row.TIP) return tipRow((String) r.data);
                if (r.kind == Row.GROUP) return groupRow((FormulaData.Group) r.data);
                return card((FormulaData.Item) r.data);
            }
        });
        // 命中缓存（同一层之前看过）→ 回到离开时的位置；新层才贴顶
        if (svList.savedY >= 0) svList.restore(); else svList.enter();
    }

    private View tipRow(String text) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(a.m.subtitleSize);
        t.setTextColor(a.C_SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(10), a.dp(9), a.dp(10), a.dp(9));
        return t;
    }

    /**
     * 章节行：第 1 层未搜索时点它进该章；搜索时（level==0 但 query 非空）它只是分组小标题，不可点。
     */
    private View groupRow(final FormulaData.Group g) {
        TextView head = new TextView(a);
        head.setText(g.name + " (" + g.items.size() + ")");
        head.setTextSize(a.lsSp());
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(a.C_PRIMARY);
        head.setGravity(Gravity.CENTER);
        head.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
        if (level == 0 && query.length() == 0) {
            a.applyClickBg(head, a.C_PILL);
            head.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    openChapter(g);
                }
            });
        }
        return head;
    }

    /** 一条公式卡片：名称（稍小粗体）/ 公式（正文大字）/ 说明（正常大小）/ 结论标签。 */
    private View card(FormulaData.Item it) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
        GradientDrawable bg = a.pill(a.C_CARD);
        bg.setCornerRadius(a.dp(12));
        box.setBackgroundDrawable(bg);
        LinearLayout.LayoutParams blp = a.wrap();
        blp.bottomMargin = a.dp(6);
        box.setLayoutParams(blp);

        TextView name = new TextView(a);
        name.setTextSize(a.m.subtitleSize + 1f);
        name.setTextColor(a.C_TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(3);
        name.setText(a.applyMarkup(it.name));
        box.addView(name, a.wrap());

        TextView f = new TextView(a);
        f.setTextSize(a.fsSp());
        f.setTextColor(a.C_TEXT);
        f.setGravity(Gravity.CENTER);
        f.setLineSpacing(a.dp(3), 1.25f);
        f.setPadding(0, a.dp(6), 0, 0);
        // 公式整条不许被拆：内部空格粘住，只在运算符处断行
        f.setText(a.applyMarkup(FormulaWrap.normalize(it.f, FormulaWrap.MODE_ATOMIC)));
        box.addView(f, a.wrap());

        if (it.note != null && it.note.length() > 0) {
            TextView note = new TextView(a);
            note.setTextSize(a.m.subtitleSize);
            note.setTextColor(a.C_SUB);
            note.setGravity(Gravity.CENTER);
            note.setLineSpacing(a.dp(2), 1.2f);
            note.setPadding(0, a.dp(5), 0, 0);
            note.setText(a.applyMarkup(FormulaWrap.normalize(it.note, FormulaWrap.MODE_INLINE)));
            box.addView(note, a.wrap());
        }
        String lv = it.levelText();
        if (lv.length() > 0) {
            TextView lvView = new TextView(a);
            lvView.setText(lv);
            lvView.setTextSize(a.m.subtitleSize - 1f);
            lvView.setTextColor(a.C_HI);
            lvView.setGravity(Gravity.CENTER);
            lvView.setPadding(0, a.dp(4), 0, 0);
            box.addView(lvView, a.wrap());
        }
        // 卡片右下角的「问 AI」：直接复用详情页那一套 addAiRow，不另写样式
        String subj = a.curSubject == null ? "" : a.curSubject.name;
        java.util.Map<String, String> vars = AiScene.vars(AiScene.FORMULA,
                it.name, subj, null, formulaBody(it), null, null, null, null,
                null, null, null, null);
        a.addAiRow(box, AiScene.FORMULA, subj + " 公式：" + it.name, vars,
                a.curSubject == null ? null : a.curSubject.aiTemplate);
        return box;
    }

    /** 给 AI 的正文：公式原文 + 说明（截断交给 AiScene.shorten）。 */
    private static String formulaBody(FormulaData.Item it) {
        StringBuilder sb = new StringBuilder();
        if (it.f != null && it.f.length() > 0) sb.append(it.f);
        if (it.note != null && it.note.length() > 0) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(it.note);
        }
        return AiScene.shorten(sb.toString(), AiScene.BODY_LIMIT);
    }

    /** 懒加载本科 formulas.json；没有文件就返回 null（页面显示空态）。 */
    private String loadJson(String key) {
        if (key == null || key.length() == 0) return null;
        try {
        InputStream is = SubjectStore.openPath(a, "data/" + key + "/modules/formulas.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }
}
