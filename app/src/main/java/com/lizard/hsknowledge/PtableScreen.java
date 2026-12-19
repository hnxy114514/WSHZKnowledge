package com.lizard.hsknowledge;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 化学元素周期表页（P5）：18 列 × 7 周期 + 镧系 / 锕系两行，点元素看详情。
 *
 * 用户 2026-12-16 定：网格版先做，只用触摸操作（拖动滚动 / 点击看详情），**不使用表冠**。
 * 2026-12-19 真机反馈后改：
 *  - 元素符号、原子序数都放大（格子 50×58dp，符号约 16sp、序数约 10sp）；
 *  - 第 6、7 周期第 3 族那两格空位写「镧系 57–71」「锕系 89–103」；
 *  - 触摸改由表格自己接管：斜着 / 横着 / 竖着都能拖（不再靠嵌套的两个 ScrollView，
 *    原来那种一次只能一个方向）；只有原地轻点（位移不超阈值）才弹详情，拖动不弹；
 *  - 周期表页关掉右滑返回（拖动全给表格，返回用左上角「‹ 返回」）。
 */
final class PtableScreen {
    private final MainActivity a;

    PtableScreen(MainActivity activity) {
        this.a = activity;
    }

    private LinearLayout root;
    private PtableGrid grid;
    private List<PtableData.Element> all = new ArrayList<PtableData.Element>();
    private boolean loaded = false;

    void build() {
        if (root != null) return;
        root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        root.setPadding(a.m.sidePad, 0, a.m.sidePad, 0);
        a.ptableScreen.addView(root, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
    }

    void render() {
        build();
        if (!loaded) {
            loaded = true;
            all = PtableData.get(loadJson());
        }
        root.removeAllViews();
        TextView back = a.makeBack("\u2039 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.ptableBackTarget()); }
        });
        root.addView(back, a.wrapM());
        root.addView(a.pageTitle("元素周期表 · 化学"), a.wrap());
        TextView tip = new TextView(a);
        tip.setText(all.isEmpty() ? "周期表数据还没有加载出来"
                : "共 " + all.size() + " 种元素。拖动表格看全表（斜着也能拖），点元素看详情");
        tip.setTextSize(a.m.subtitleSize);
        tip.setTextColor(a.C_SUB);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(a.dp(6), a.dp(4), a.dp(6), a.dp(6));
        root.addView(tip, a.wrap());
        if (!all.isEmpty()) {
            if (grid == null) grid = new PtableGrid(a, all);
            else grid.setElements(all);
            root.addView(grid, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }
    }

    private String loadJson() {
        try {
            InputStream is = a.getAssets().open("data/chem/ptable.json");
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

    /**
     * 自绘周期表 + 二维拖动：18 列 × 10 行（7 周期 + 镧系 / 锕系两行），
     * 手指怎么拖表格就怎么动（x、y 同时算），手指就是移动的窗口。
     */
    private static final class PtableGrid extends View {
        private final MainActivity a;
        private List<PtableData.Element> els;
        private final Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint placeholder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private float cw, ch;
        private int tableW, tableH;
        private float panX, panY;            // 表格左上角相对视口的偏移（≤0）
        private float downX, downY;          // 按下位置（屏幕坐标，用于判断点击）
        private float lastX, lastY;          // 上一次移动位置
        private boolean dragging;
        private final int touchSlop;

        PtableGrid(MainActivity activity, List<PtableData.Element> elements) {
            super(activity);
            this.a = activity;
            touchSlop = ViewConfiguration.get(activity).getScaledTouchSlop();
            txt.setColor(a.C_TEXT);
            txt.setTextAlign(Paint.Align.CENTER);
            small.setColor(a.C_SUB);
            placeholder.setColor(a.C_SUB);
            placeholder.setTextAlign(Paint.Align.CENTER);
            box.setStyle(Paint.Style.FILL);
            setBackgroundColor(0x00000000);
            setElements(elements);
        }

        void setElements(List<PtableData.Element> elements) {
            els = elements == null ? new ArrayList<PtableData.Element>() : elements;
            cw = a.dp(50);
            ch = a.dp(58);
            tableW = Math.round(cw * PtableData.COLS) + a.dp(2);
            tableH = Math.round(ch * 10) + a.dp(2);
            requestLayout();
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), MeasureSpec.getSize(hSpec));
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            clampPan();
        }

        private void clampPan() {
            int vw = getWidth(), vh = getHeight();
            if (vw == 0 || vh == 0) return;
            float maxX = Math.min(0, vw - tableW);
            float maxY = Math.min(0, vh - tableH);
            if (panX > 0) panX = 0;
            if (panX < maxX) panX = maxX;
            if (panY > 0) panY = 0;
            if (panY < maxY) panY = maxY;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (els == null) return;
            txt.setTextSize(a.fsSp() + 3f);              // 元素符号 ≈16sp，跟随显示调节
            small.setTextSize(a.m.subtitleSize - 1f);    // 原子序数 ≈10sp
            placeholder.setTextSize(a.m.subtitleSize - 1f);
            txt.setTypeface(Typeface.DEFAULT_BOLD);
            c.save();
            c.translate(panX, panY);
            // 先画第 6、7 周期第 3 族的占位（col=2 是第 3 族），再画元素，
            // 万一重叠也是元素盖住占位，不会把 Hf / Rf 吃掉
            drawPlaceholder(c, 2, 5, "镧系", "57–71", 0xFF2B2318);
            drawPlaceholder(c, 2, 6, "锕系", "89–103", 0xFF2B1E1E);
            for (PtableData.Element e : els) {
                int col = PtableData.colOf(e);
                int row = PtableData.rowOf(e);
                if (col < 0 || col >= PtableData.COLS) continue;
                float l = a.dp(1) + col * cw;
                float t = a.dp(1) + row * ch;
                rf.set(l + a.dp(0.6f), t + a.dp(0.6f), l + cw - a.dp(0.6f), t + ch - a.dp(0.6f));
                box.setColor(categoryColor(e));
                c.drawRoundRect(rf, a.dp(3), a.dp(3), box);
                small.setTextAlign(Paint.Align.LEFT);
                c.drawText(String.valueOf(e.z), l + a.dp(3), t + ch * 0.3f, small);
                txt.setTextAlign(Paint.Align.CENTER);
                c.drawText(e.sym, l + cw / 2f, t + ch * 0.72f, txt);
            }
            c.restore();
        }

        private void drawPlaceholder(Canvas c, int col, int row, String name, String range, int color) {
            float l = a.dp(1) + col * cw;
            float t = a.dp(1) + row * ch;
            rf.set(l + a.dp(0.6f), t + a.dp(0.6f), l + cw - a.dp(0.6f), t + ch - a.dp(0.6f));
            box.setColor(color);
            c.drawRoundRect(rf, a.dp(3), a.dp(3), box);
            placeholder.setTextAlign(Paint.Align.CENTER);
            c.drawText(name, l + cw / 2f, t + ch * 0.48f, placeholder);
            c.drawText(range, l + cw / 2f, t + ch * 0.78f, placeholder);
        }

        private int categoryColor(PtableData.Element e) {
            String c = e.category;
            if (c.startsWith("碱金属")) return 0xFF3A2E1A;
            if (c.startsWith("碱土金属")) return 0xFF2E2A16;
            if (c.startsWith("过渡金属")) return 0xFF1B2A33;
            if (c.startsWith("主族金属")) return 0xFF1E2B22;
            if (c.startsWith("准金属")) return 0xFF2A2430;
            if (c.startsWith("非金属")) return 0xFF162E2A;
            if (c.startsWith("稀有气体")) return 0xFF2A1E2A;
            if (c.startsWith("镧系")) return 0xFF2B2318;
            if (c.startsWith("锕系")) return 0xFF2B1E1E;
            return 0xFF1C1C1C;
        }

        /**
         * 表格自己接管触摸：按下记位置，移动就平移表格（x/y 同时算，所以能斜着拖），
         * 只有「按下到抬起、位移不超过 touchSlop」才算点中元素。
         */
        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX();
                    downY = ev.getY();
                    lastX = downX;
                    lastY = downY;
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = ev.getX() - lastX;
                    float dy = ev.getY() - lastY;
                    if (!dragging) {
                        float tx = ev.getX() - downX;
                        float ty = ev.getY() - downY;
                        if (tx * tx + ty * ty > (float) touchSlop * touchSlop) dragging = true;
                    }
                    if (dragging) {
                        panX += dx;
                        panY += dy;
                        clampPan();
                        invalidate();
                        lastX = ev.getX();
                        lastY = ev.getY();
                        return true;
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    if (!dragging) {
                        float tx = ev.getX() - downX;
                        float ty = ev.getY() - downY;
                        if (tx * tx + ty * ty <= (float) touchSlop * touchSlop) {
                            hitTest(ev.getX(), ev.getY());
                        }
                    } else {
                        snapPan();       // 松手吸附到格子边界，避免停在半列 / 半行
                    }
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return true;
                default:
                    return true;
            }
        }

        /** 松手把表格吸到最近的格子边界，避免露出半列 / 半行像显示残缺。 */
        private void snapPan() {
            panX = Math.round(panX / cw) * cw;
            panY = Math.round(panY / ch) * ch;
            clampPan();
            invalidate();
        }

        /** 点中格子就弹详情；只用按下时的表格位置换算。 */
        private void hitTest(float sx, float sy) {
            if (els == null) return;
            // 屏幕坐标 → 表格内容坐标
            float x = sx - panX - a.dp(1);
            float y = sy - panY - a.dp(1);
            if (x < 0 || y < 0) return;
            int col = (int) (x / cw);
            int row = (int) (y / ch);
            if (col < 0 || col >= PtableData.COLS || row < 0 || row >= 10) return;
            // 点第 3 族的镧系 / 锕系占位：滚到下面那两行
            if (col == 2 && (row == 5 || row == 6)) {
                a.vibrate();
                panY = -(a.dp(1) + (row == 5 ? 8 : 9) * ch - a.dp(20));
                clampPan();
                invalidate();
                return;
            }
            for (PtableData.Element e : els) {
                if (PtableData.colOf(e) == col && PtableData.rowOf(e) == row) {
                    a.vibrate();
                    showDetail(e);
                    return;
                }
            }
        }

        private void showDetail(final PtableData.Element e) {
            LinearLayout boxV = new LinearLayout(a);
            boxV.setOrientation(LinearLayout.VERTICAL);
            boxV.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(12));
            GradientDrawable bg = a.pill(a.C_CARD);
            bg.setCornerRadius(a.dp(16));
            boxV.setBackgroundDrawable(bg);

            TextView head = new TextView(a);
            head.setText(e.zh + "  " + e.sym + "  （" + e.z + " 号）");
            head.setTextSize(a.m.subtitleSize + 2f);
            head.setTextColor(a.C_PRIMARY);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setGravity(Gravity.CENTER);
            boxV.addView(head, a.wrap());

            String[][] rows = {
                    {"相对原子质量", e.mass},
                    {"周期 / 族", "第 " + e.period + " 周期，第 " + e.group + " 族"},
                    {"类别", e.category},
                    {"电子排布", e.config},
                    {"常见化合价", e.valences},
            };
            for (String[] r : rows) {
                TextView line = new TextView(a);
                line.setText(a.applyMarkup(r[0] + "：" + r[1]));
                line.setTextSize(a.m.subtitleSize);
                line.setTextColor(a.C_TEXT);
                line.setGravity(Gravity.CENTER);
                line.setPadding(a.dp(2), a.dp(5), a.dp(2), 0);
                boxV.addView(line, a.wrap());
            }
            if (e.note != null && e.note.length() > 0) {
                TextView n = new TextView(a);
                n.setText(e.note);
                n.setTextSize(a.m.subtitleSize);
                n.setTextColor(a.C_SUB);
                n.setGravity(Gravity.CENTER);
                n.setPadding(0, a.dp(5), 0, 0);
                boxV.addView(n, a.wrap());
            }
            TextView close = new TextView(a);
            close.setText("关闭");
            close.setTextSize(a.m.subtitleSize);
            close.setTypeface(Typeface.DEFAULT_BOLD);
            close.setTextColor(a.C_PRIMARY);
            close.setGravity(Gravity.CENTER);
            close.setPadding(a.dp(14), a.dp(9), a.dp(14), a.dp(9));
            close.setBackgroundDrawable(a.pill(a.C_PILL));
            LinearLayout.LayoutParams clp = a.wrap();
            clp.topMargin = a.dp(10);
            boxV.addView(close, clp);

            final android.app.AlertDialog d = new android.app.AlertDialog.Builder(a).setView(boxV).create();
            d.setCancelable(true);
            a.tuneDialogWindow(d);
            d.show();
            a.sizeDialog(d, 0.9f);
            close.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    try { d.dismiss(); } catch (Exception ignored) { }
                }
            });
        }
    }
}
