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
 * 化学方程式页（P4）：从化学科目页顶部「化学方程式」入口进入，只显示化学的方程式。
 *
 * 结构照搬公式页（FormulaScreen）：
 *  - 同一屏两层：第 1 层分组（章名后带条数），第 2 层该组的方程式；
 *  - 第 1 层有搜索框（跨全部组搜，结果按组直接显示完整卡片），第 2 层不保留搜索框；
 *  - 返回：组内 → 分组列表（清空搜索），分组列表 → 化学科目页；右滑同理；
 *  - 两层都用 SvList 分页，首屏同步铺好（syncFirstRender）再定位；
 *  - 字号全部走 fsSp() / lsSp() / m.subtitleSize，跟随「显示调节」。
 */
final class ChemEqScreen {
    private final MainActivity a;

    ChemEqScreen(MainActivity activity) {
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
    private List<ChemEqData.Group> all = new ArrayList<ChemEqData.Group>();
    private List<ChemEqData.Group> shown = new ArrayList<ChemEqData.Group>();
    private String query = "";
    private boolean suppressSearch = false;      // clearSearch 期间屏蔽 watcher，避免重复 bind
    private int level = 0;                   // 0 = 分组列表层，1 = 组内方程式层
    private ChemEqData.Group chapter;        // 第 2 层当前分组（null = 第 1 层）
    private final List<Row> rows = new ArrayList<Row>();

    void build() {
        if (svList != null) return;          // 只搭一次
        svList = a.new SvList();
        svList.addHead(a.makeBack("\u2039 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.equationsBackTarget()); }
        }));
        title = a.pageTitle("化学方程式");
        svList.addHead(title);

        searchBox = new EditText(a);
        searchBox.setHint("搜反应名 / 方程式 / 类型（如 钠、氧化、取代）…");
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
        a.equationsScreen.addView(svList.sc, a.lw());
    }

    /** 进入页面时调用（从科目页点「化学方程式」进来 → 永远回到分组列表层）。 */
    void render() {
        build();
        String key = a.curSubject == null ? "" : a.curSubject.key;
        String subjName = a.curSubject == null ? "" : a.curSubject.name;
        title.setText(subjName.length() > 0 ? ("化学方程式 · " + subjName) : "化学方程式");
        if (!key.equals(curKey)) {
            curKey = key;
            all = ChemEqData.get(key, loadJson(key));
        }
        level = 0;
        chapter = null;
        clearSearch();
        rebuildRows();
    }

    // ---- 层级状态：给 MainActivity 的返回 / 右滑用 ----

    /** 当前是否在组内层。 */
    boolean inChapter() { return level == 1 && chapter != null; }

    /** 给 MainActivity.svOf 用：方程式页的 SvList。 */
    MainActivity.SvList svList() { return svList; }

    /** 在组内层时返回上一级（分组列表）；返回 true 表示消费了这次返回。 */
    boolean backToChapters() {
        if (level != 1) return false;
        level = 0;
        chapter = null;
        clearSearch();
        rebuildRows();
        return true;
    }

    /** 进入某组。 */
    void openChapter(ChemEqData.Group g) {
        if (g == null) return;
        chapter = g;
        level = 1;
        clearSearch();
        rebuildRows();
    }

    /** 右滑预览回滚用：当前组（null = 不在组内）。 */
    ChemEqData.Group chapter() { return level == 1 ? chapter : null; }

    /** 右滑预览回滚：把层恢复成组内（重新 bind，行由缓存命中复用）。 */
    void restoreChapter(ChemEqData.Group g) {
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
            // 组内层：只列这一组的方程式（不再按查询过滤）
            shown = new ArrayList<ChemEqData.Group>();
            shown.add(chapter);
            for (ChemEqData.Item it : chapter.items) {
                rows.add(new Row(Row.ITEM, it));
            }
        } else if (query.length() > 0) {
            // 分组列表层 + 搜索：跨全部组，按组分组显示命中的方程式
            shown = ChemEqData.search(all, query);
            int total = ChemEqData.countItems(shown);
            rows.add(new Row(Row.TIP, total == 0 ? ("没有找到「" + query + "」") : (total + " 条方程式")));
            for (ChemEqData.Group g : shown) {
                rows.add(new Row(Row.GROUP, g));
                for (ChemEqData.Item it : g.items) {
                    rows.add(new Row(Row.ITEM, it));
                }
            }
        } else {
            // 分组列表层：先列分组，组名后带条数
            shown = all;
            if (all.isEmpty()) {
                rows.add(new Row(Row.TIP, "化学还没有整理方程式"));
            } else {
                for (ChemEqData.Group g : all) {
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
        // 首屏同步铺好再定位：与公式页一致（否则先露空列表再跳）
        svList.syncFirstRender = true;
        svList.bind(k, new MainActivity.RowSource() {
            public int size() { return rows.size(); }
            public View make(int i) {
                Row r = rows.get(i);
                if (r.kind == Row.TIP) return tipRow((String) r.data);
                if (r.kind == Row.GROUP) return groupRow((ChemEqData.Group) r.data);
                return card((ChemEqData.Item) r.data);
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
     * 分组行：第 1 层未搜索时点它进该组；搜索时（level==0 但 query 非空）它只是分组小标题，不可点。
     */
    private View groupRow(final ChemEqData.Group g) {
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

    /** 一条方程式卡片：名称（粗体）/ 类型 / 方程式（正文大字）/ 说明 / 补充标签。 */
    private View card(ChemEqData.Item it) {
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

        if (it.type != null && it.type.length() > 0) {
            TextView type = new TextView(a);
            type.setTextSize(a.m.subtitleSize - 1f);
            type.setTextColor(a.C_SUB);
            type.setGravity(Gravity.CENTER);
            type.setPadding(0, a.dp(2), 0, 0);
            type.setText(a.applyMarkup(it.type));
            box.addView(type, a.wrap());
        }

        TextView f = new TextView(a);
        f.setTextSize(a.fsSp());
        f.setTextColor(a.C_TEXT);
        f.setGravity(Gravity.CENTER);
        f.setLineSpacing(a.dp(3), 1.25f);
        f.setPadding(0, a.dp(6), 0, 0);
        f.setText(a.applyMarkup(breakableEq(it.eq)));
        box.addView(f, a.wrap());

        if (it.note != null && it.note.length() > 0) {
            TextView note = new TextView(a);
            note.setTextSize(a.m.subtitleSize);
            note.setTextColor(a.C_SUB);
            note.setGravity(Gravity.CENTER);
            note.setLineSpacing(a.dp(2), 1.2f);
            note.setPadding(0, a.dp(5), 0, 0);
            note.setText(a.applyMarkup(it.note));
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
        // 卡片右下角的「问 AI」：复用详情页同一套 addAiRow
        String subj = a.curSubject == null ? "" : a.curSubject.name;
        java.util.Map<String, String> vars = AiScene.vars(AiScene.EQUATION,
                it.name, subj, null, eqBody(it), null, null, null, null,
                null, null, null, null);
        a.addAiRow(box, AiScene.EQUATION, subj + " 方程式：" + it.name, vars,
                a.curSubject == null ? null : a.curSubject.aiTemplate);
        return box;
    }

    /**
     * 让换行只发生在运算符处，且运算符两侧留白一致。
     * 做法：把运算符（+ / \xequal{} / \to / \rightleftharpoons）前后**原有的空白先吃掉**，
     * 再统一补成「左一个不换行空格 + 运算符 + 右一个普通空格」；其余普通空格换成不换行空格。
     * 这样各条方程式的间距一致，也不会出现一边紧一边松（真机反馈「左窄右宽」的原因）。
     * 只处理顶层运算符：花括号里的 +（Cu^{2+}、H^{+}、Na^{+}）是电荷，跳过不动。
     */
    private static String breakableEq(String eq) {
        if (eq == null || eq.length() == 0) return "";
        StringBuilder sb = new StringBuilder(eq.length() + 16);
        int i = 0;
        int depth = 0;                    // 花括号深度：>0 表示在上下标 / 条件 / 括号组里
        while (i < eq.length()) {
            char c = eq.charAt(i);
            if (c == '{') { depth++; sb.append(c); i++; continue; }
            if (c == '}') { if (depth > 0) depth--; sb.append(c); i++; continue; }
            if (c == '\\') {
                int j = i + 1;
                while (j < eq.length() && Character.isLetter(eq.charAt(j))) j++;
                String cmd = eq.substring(i, j);
                boolean isOp = depth == 0 && ("\\xequal".equals(cmd) || "\\xlongequal".equals(cmd)
                        || "\\to".equals(cmd) || "\\rightarrow".equals(cmd)
                        || "\\rightleftharpoons".equals(cmd));
                // 命令若带参数（\xequal{点燃}、\text{浓}），整体复制
                if (j < eq.length() && eq.charAt(j) == '{') {
                    int d2 = 0;
                    while (j < eq.length()) {
                        char cc = eq.charAt(j);
                        if (cc == '{') d2++;
                        else if (cc == '}') { d2--; if (d2 == 0) { j++; break; } }
                        j++;
                    }
                }
                cmd = eq.substring(i, j);
                if (isOp) {
                    stripTrailingSpace(sb);
                    if (sb.length() > 0) sb.append('\u00A0');   // 左侧留白
                    sb.append(cmd);
                    sb.append(' ');                              // 右侧留白 + 断行点
                } else {
                    sb.append(cmd);
                }
                i = j;
                continue;
            }
            // 顶层加号才是运算符；花括号里的 + 是电荷（Cu^{2+}、Na^{+}），不动
            if (c == '+' && depth == 0) {
                stripTrailingSpace(sb);
                if (sb.length() > 0) sb.append('\u00A0');
                sb.append('+').append(' ');
                i++;
                continue;
            }
            if (c == ' ') {
                sb.append('\u00A0');
                i++;
                continue;
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    /** 去掉末尾空白（普通空格 / NBSP），运算符两侧留白由 breakableEq 重新统一补。 */
    private static void stripTrailingSpace(StringBuilder sb) {
        while (sb.length() > 0) {
            char last = sb.charAt(sb.length() - 1);
            if (last == ' ' || last == '\u00A0') sb.setLength(sb.length() - 1);
            else break;
        }
    }

    /** 给 AI 的正文：方程式 + 类型 + 条件说明。 */
    private static String eqBody(ChemEqData.Item it) {
        StringBuilder sb = new StringBuilder();
        if (it.eq != null && it.eq.length() > 0) sb.append(it.eq);
        if (it.type != null && it.type.length() > 0) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(it.type);
        }
        if (it.note != null && it.note.length() > 0) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(it.note);
        }
        return AiScene.shorten(sb.toString(), AiScene.BODY_LIMIT);
    }

    /** 懒加载本科 equations.json；没有文件就返回 null（页面显示空态）。 */
    private String loadJson(String key) {
        if (key == null || key.length() == 0) return null;
        try {
            InputStream is = a.getAssets().open("data/" + key + "/equations.json");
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
