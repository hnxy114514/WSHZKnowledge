package com.lizard.hsknowledge;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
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

    private FrameLayout root;
    private PtableGrid grid;
    private TextView back;
    private Handler chromeHandler;
    private Runnable chromeHide;
    private List<PtableData.Element> all = new ArrayList<PtableData.Element>();
    private boolean loaded = false;

    void build() {
        if (root != null) return;
        root = new FrameLayout(a);
        root.setBackgroundColor(0xFF000000);
        a.ptableScreen.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    void render() {
        build();
        if (!loaded) {
            loaded = true;
            all = PtableData.get(loadJson());
        }
        root.removeAllViews();
        if (chromeHandler != null && chromeHide != null) chromeHandler.removeCallbacks(chromeHide);

        if (grid == null) grid = new PtableGrid(a, all);
        else grid.setElements(all);
        grid.resetPan();                     // 每次进入都从左上角开始（H 在左上）
        root.addView(grid, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // 浮现式返回键：与看图页同一套观感，手指一碰才出来，停手 2 秒淡出
        back = new TextView(a);
        back.setText("\u2039 返回");
        back.setTextSize(a.m.backSize);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setTextColor(a.C_PRIMARY);
        back.setGravity(Gravity.CENTER);
        back.setPadding(a.dp(12), a.dp(9), a.dp(12), a.dp(9));
        back.setBackgroundDrawable(a.pill(0xCC1C1C1C));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.goBack(a.ptableBackTarget());
            }
        });
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        // 直接贴屏幕最顶上，只留一点边距：圆屏顶部正中本身没有遮挡，
        // 不能按「圆屏安全区」往下推（否则按钮会落到屏幕 1/3 处）
        clp.topMargin = a.dp(4);
        root.addView(back, clp);
        back.setAlpha(0f);
        back.setVisibility(View.INVISIBLE);

        chromeHandler = new Handler(Looper.getMainLooper());
        chromeHide = new Runnable() {
            public void run() {
                if (back != null) fadeChrome(back);
            }
        };
        grid.setChrome(back, chromeHandler, chromeHide);
        chromeHandler.postDelayed(chromeHide, 2000);
    }

    /** 淡出浮动层（看图页 fadeOutChrome 同款，本地实现避免动 MainActivity 的私有方法）。 */
    private void fadeChrome(final View v) {
        v.animate().alpha(0f).setDuration(250).withEndAction(new Runnable() {
            public void run() { v.setVisibility(View.INVISIBLE); }
        }).start();
    }

    private String loadJson() {
        try {
        InputStream is = SubjectStore.openPath(a, "data/chem/modules/ptable.json");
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
        /** 缩放范围：1 = 默认大小（整张表基本放得下）；放大到 3 倍看单个元素，缩小到 0.5 看全表。 */
        private static final float MIN_SCALE = 0.5f;
        private static final float MAX_SCALE = 3f;
        private final MainActivity a;
        private List<PtableData.Element> els;
        private final Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint placeholder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private float cw, ch;
        private int tableW, tableH;
        private float gutterW, labelH;      // 左侧周期号列宽、顶部族号行高
        private float legendH = 0;          // 图例占的高度（放在镧系 / 锕系下面，不压元素）
        private final boolean[][] occupied = new boolean[10][PtableData.COLS];
        private String[] groupLabels;       // 顶部 18 个族号
        private float panX, panY;            // 表格左上角相对视口的偏移（≤0）
        // 双指缩放（2026-12-22 用户要）：scale 是倍率，1 = 默认大小。
        // 缩放时以两指中点为锚，该点下面的内容不动。
        private float scale = 1f;
        private boolean scaledThisGesture;   // 本次手势里发生过缩放：抬手时不能再当点击
        private boolean multiTouch;          // 双指手势还没结束（一根手指抬早了另一根还在）
        // 自己按两指距离判断缩放（不用 ScaleGestureDetector：它的 config_minScalingSpan 默认 27mm，
        // 手表屏才 ~40mm 够不到，反馈 #76）。但门槛还是要的——按屏幕短边算：
        // 手机 ~400dp → 108dp、手表 ~180dp → 49dp，大小屏都够得到又防抖。
        private float minSpan = 0f;          // 进入缩放需要两指距离达到多少（屏幕短边 × 0.27）
        private float spanStart = 0f;        // 本次缩放开始时的两指距离
        private float scaleStart = 1f;       // 本次缩放开始时的倍率
        private boolean zooming = false;     // 已过门槛、进入缩放中
        private float downX, downY;          // 按下位置（屏幕坐标，用于判断点击）
        private float lastX, lastY;          // 上一次移动位置
        private boolean dragging;
        private final int touchSlop;
        private View chrome;
        private Handler chromeHandler;
        private Runnable chromeHide;

        PtableGrid(MainActivity activity, List<PtableData.Element> elements) {
            super(activity);
            this.a = activity;
            touchSlop = ViewConfiguration.get(activity).getScaledTouchSlop();
            // 缩放门槛按屏幕短边算（27mm ≈ 短边 0.27）：手机和手表都够得到、都防抖
            android.util.DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            minSpan = Math.min(dm.widthPixels, dm.heightPixels) * 0.27f;
            txt.setColor(a.C_TEXT);
            txt.setTextAlign(Paint.Align.CENTER);
            small.setColor(a.C_SUB);
            placeholder.setColor(a.C_SUB);
            placeholder.setTextAlign(Paint.Align.CENTER);
            box.setStyle(Paint.Style.FILL);
            setBackgroundColor(0x00000000);
            setElements(elements);
        }

        /** 两指之间的直线距离（屏幕坐标）。 */
        private static float spanOf(MotionEvent ev) {
            if (ev.getPointerCount() < 2) return 0f;
            float dx = ev.getX(0) - ev.getX(1);
            float dy = ev.getY(0) - ev.getY(1);
            return (float) Math.sqrt(dx * dx + dy * dy);
        }

        /** 两指中点的屏幕坐标（focus）。 */
        private static float focusXOf(MotionEvent ev) {
            return (ev.getX(0) + ev.getX(1)) / 2f;
        }

        private static float focusYOf(MotionEvent ev) {
            return (ev.getY(0) + ev.getY(1)) / 2f;
        }

        /**
         * 双指缩放：两指距离要先达到 minSpan 才「进入缩放」（门槛按屏幕短边算，
         * 大屏小屏都够得到）；进入后倍率按「相对起点」算——
         * scale = scaleStart × (span / spanStart)，不逐帧累乘（累乘在手机上会被放大成跳变）。
         * 锚点是两指中点，该点下面的内容不动。
         */
        private void zoomBy(MotionEvent ev) {
            float span = spanOf(ev);
            if (span <= 0f) return;
            if (!zooming) {
                if (span < minSpan) return;     // 没到门槛：只算按住，不缩放
                zooming = true;
                spanStart = span;
                scaleStart = scale;
                return;
            }
            if (spanStart <= 0f) return;
            float ns = scaleStart * (span / spanStart);
            if (ns < MIN_SCALE || ns > MAX_SCALE) {
                ns = Math.max(MIN_SCALE, Math.min(MAX_SCALE, ns));
            }
            if (ns != scale) {
                float fx = focusXOf(ev), fy = focusYOf(ev);
                float cx = (fx - panX) / scale;
                float cy = (fy - panY) / scale;
                scale = ns;
                panX = fx - cx * scale;
                panY = fy - cy * scale;
                clampPan();
                invalidate();
                scaledThisGesture = true;
            }
        }

        /** 清掉本次缩放的起点状态（新双指手势开始 / 手势结束时都要清）。 */
        private void resetZoom() {
            zooming = false;
            spanStart = 0f;
            scaleStart = 1f;
        }

        void setChrome(View v, Handler h, Runnable hide) {
            chrome = v;
            chromeHandler = h;
            chromeHide = hide;
        }

        /** 回到左上角（每次进页面都从 H 开始）。 */
        void resetPan() {
            // 初始位置：左上角，但把表格左边 / 上边放进圆屏安全区（否则第一列 / 第一行被圆弧裁掉）。
            // 用 clampPan 统一收敛，方屏 safe=0 时等于 0,0。
            scale = 1f;                       // 每次进来都回到默认大小
            resetZoom();                      // 连缩放起点状态一起清：不然上次没抬手就切页，
                                              // zooming/spanStart 还是旧值，回来一次双指会拿旧起点算
                                              // scaleStart×(span/spanStart) → 一次跳变
            int safe = a.m == null ? 0 : a.m.roundSafe;
            panX = Math.max(0, safe);
            panY = Math.max(0, safe);
            clampPan();
            invalidate();
        }

        void setElements(List<PtableData.Element> elements) {
            els = elements == null ? new ArrayList<PtableData.Element>() : elements;
            cw = a.dp(52);
            ch = a.dp(60);
            gutterW = a.dp(22);
            labelH = a.dp(26);
            tableW = Math.round(gutterW + cw * PtableData.COLS) + a.dp(2);
            // 表格高度 = 族号行 + 10 行格子 + 图例高度（图例排在镧系 / 锕系下面，不压住末尾元素）
            // 图例与锕系行之间再留 10dp，避免圆角卡片贴住 103 号 Lr 的底边
            legendH = legendBoxHeight() + a.dp(10);
            tableH = Math.round(labelH + ch * 10 + legendH) + a.dp(2);
            for (boolean[] row : occupied) java.util.Arrays.fill(row, false);
            for (PtableData.Element e : els) {
                int col = PtableData.colOf(e);
                int row = PtableData.rowOf(e);
                if (col >= 0 && col < PtableData.COLS && row >= 0 && row < 10) occupied[row][col] = true;
            }
            groupLabels = buildGroupLabels();
            requestLayout();
            invalidate();
        }

        /** 图例框高度：3 列 × 3 行，与 drawLegend 的排版保持一致。 */
        private float legendBoxHeight() {
            float pad = a.dp(6);
            float sw = ch * 0.26f;
            float lineH = sw + a.dp(4);
            final int perRow = 3;
            int rows = (LEGEND_NAMES.length + perRow - 1) / perRow;
            return pad + lineH * rows + pad;
        }

        /** 顶部 18 个族号；设备没有罗马数字字形时退回 I/II 写法。 */
        private String[] buildGroupLabels() {
            boolean roman = small.hasGlyph("Ⅰ");
            if (roman) {
                return new String[]{"ⅠA", "ⅡA", "ⅢB", "ⅣB", "ⅤB", "ⅥB", "ⅦB", "Ⅷ", "Ⅷ", "Ⅷ",
                        "ⅠB", "ⅡB", "ⅢA", "ⅣA", "ⅤA", "ⅥA", "ⅦA", "0"};
            }
            return new String[]{"IA", "IIA", "IIIB", "IVB", "VB", "VIB", "VIIB", "VIII", "VIII", "VIII",
                    "IB", "IIB", "IIIA", "IVA", "VA", "VIA", "VIIA", "0"};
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
            // 圆屏安全区（不是页面边距）：允许表格边缘拖进圆屏的圆弧安全区，
            // 这样最左 / 最右 / 最上 / 最下的元素都能滑到不被裁的位置。
            // 数值复用 Metrics.roundSafe（短边 × 0.146），方屏为 0，与看图页同一套。
            int safe = a.m == null ? 0 : a.m.roundSafe;
            // 边界按「缩放后的尺寸」算：放大后表格更大，能拖的范围也跟着变。
            float tw = tableW * scale;
            float th = tableH * scale;
            // 右 / 下界的极限：表格右（下）边最多退到「视口 - safe」；
            // 左 / 上界：表格左边最多进到 safe。仍保证表格比视口大时不会被拖出太多。
            float maxX = Math.min(0, vw - tw - safe);
            float maxY = Math.min(0, vh - th - safe);
            float minX = Math.max(0, safe);
            float minY = Math.max(0, safe);
            // 若表格比「视口 - 2*safe」还小（极端情况），就居中处理，避免来回跳
            if (tw <= vw - 2 * safe) { minX = 0; maxX = vw - tw; }
            if (th <= vh - 2 * safe) { minY = 0; maxY = vh - th; }
            if (panX > minX) panX = minX;
            if (panX < maxX) panX = maxX;
            if (panY > minY) panY = minY;
            if (panY < maxY) panY = maxY;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (els == null) return;
            // 字号按格子高度取比例（px 基准）：格子多大，字就多大。
            // 之前用 fsSp()（正文字号 ≈13sp）再 +3，格子放大后字没跟上，真机上显得非常小。
            float symSize = ch * 0.36f;
            float numSize = ch * 0.19f;
            float phSize = ch * 0.17f;
            txt.setTextSize(symSize);
            small.setTextSize(numSize);
            placeholder.setTextSize(phSize);
            txt.setTypeface(Typeface.DEFAULT_BOLD);
            c.save();
            // 先平移到表格左上角，再按 scale 缩放：屏幕坐标 = pan + scale × 内容坐标。
            // 字号 / 格子 / 圆角 / 图例全都用内容坐标画，所以放大后自动跟着变大。
            c.translate(panX, panY);
            c.scale(scale, scale);
            // 先画空白格的极淡底 + 中间小点：滑到 H 和 He 之间那段时，
            // 能看到一排淡淡的格子和小点在移动，不会觉得「滑了没反应」
            drawEmptyCells(c);
            // 顶部族号行 + 左侧周期号列（属于表格内容，跟着一起平移）
            drawAxisLabels(c);
            // 先画第 6、7 周期第 3 族的占位（col=2 是第 3 族），再画元素，
            // 万一重叠也是元素盖住占位，不会把 Hf / Rf 吃掉
            drawPlaceholder(c, 2, 5, "镧系", "57–71", 0xFF2B2318);
            drawPlaceholder(c, 2, 6, "锕系", "89–103", 0xFF2B1E1E);
            for (PtableData.Element e : els) {
                int col = PtableData.colOf(e);
                int row = PtableData.rowOf(e);
                if (col < 0 || col >= PtableData.COLS) continue;
                float l = a.dp(1) + gutterW + col * cw;
                float t = a.dp(1) + labelH + row * ch;
                rf.set(l + a.dp(0.6f), t + a.dp(0.6f), l + cw - a.dp(0.6f), t + ch - a.dp(0.6f));
                box.setColor(categoryColor(e));
                c.drawRoundRect(rf, a.dp(3), a.dp(3), box);
                small.setTextAlign(Paint.Align.LEFT);
                c.drawText(String.valueOf(e.z), l + a.dp(3), t + ch * 0.3f, small);
                txt.setTextAlign(Paint.Align.CENTER);
                c.drawText(e.sym, l + cw / 2f, t + ch * 0.72f, txt);
            }
            // 图例画在表格内容的右下角（跟着表格一起平移），不是屏幕右下角
            drawLegend(c);
            c.restore();
        }

        /** 图例：类别 → 颜色。画在整张表格的右下角，随表格一起平移。 */
        private static final String[] LEGEND_NAMES = {
                "碱金属", "碱土金属", "过渡金属", "主族金属", "准金属", "非金属", "稀有气体", "镧系", "锕系"
        };
        private static final int[] LEGEND_COLORS = {
                0xFF3A2E1A, 0xFF2E2A16, 0xFF1B2A33, 0xFF1E2B22, 0xFF2A2430,
                0xFF162E2A, 0xFF2A1E2A, 0xFF2B2318, 0xFF2B1E1E
        };

        /** 空白格：极淡底 + 中间小点，滑过时能看出表格在动，但不抢元素格的视觉。 */
        private void drawEmptyCells(Canvas c) {
            float dotR = Math.max(1.2f, ch * 0.035f);
            for (int row = 0; row < 10; row++) {
                for (int col = 0; col < PtableData.COLS; col++) {
                    if (occupied[row][col]) continue;
                    // 镧系 / 锕系两行只占前 15 列，右侧不画，保持那两行短
                    if ((row == 8 || row == 9) && col >= 15) continue;
                    float l = a.dp(1) + gutterW + col * cw;
                    float t = a.dp(1) + labelH + row * ch;
                    rf.set(l + a.dp(1.5f), t + a.dp(1.5f), l + cw - a.dp(1.5f), t + ch - a.dp(1.5f));
                    box.setColor(0xFF0A0A0A);
                    c.drawRoundRect(rf, a.dp(3), a.dp(3), box);
                    box.setColor(0xFF2A2A2A);
                    c.drawCircle(l + cw / 2f, t + ch / 2f, dotR, box);
                }
            }
        }

        /** 顶部族号（18 列）+ 左侧周期号（1–7，镧系 / 锕系标字）。 */
        private void drawAxisLabels(Canvas c) {
            float gx = Math.max(6f, Math.min(gutterW * 0.62f, cw * 0.42f));
            placeholder.setTextSize(gx * 0.86f);
            placeholder.setTextAlign(Paint.Align.CENTER);
            placeholder.setColor(0xFF8A8A8A);
            // 顶部族号
            for (int col = 0; col < PtableData.COLS; col++) {
                if (groupLabels == null || col >= groupLabels.length) break;
                float cx = a.dp(1) + gutterW + col * cw + cw / 2f;
                c.drawText(groupLabels[col], cx, a.dp(1) + labelH * 0.72f, placeholder);
            }
            // 左侧周期号
            placeholder.setTextSize(gutterW * 0.5f);
            for (int row = 0; row < 7; row++) {
                float cy = a.dp(1) + labelH + row * ch + ch * 0.62f;
                c.drawText(String.valueOf(row + 1), a.dp(1) + gutterW * 0.42f, cy, placeholder);
            }
            // 镧系 / 锕系两行左侧写文字（横排，字号小一点）
            placeholder.setTextSize(gutterW * 0.42f);
            float ly = a.dp(1) + labelH + 8 * ch + ch * 0.62f;
            float ay = a.dp(1) + labelH + 9 * ch + ch * 0.62f;
            c.drawText("镧", gutterW * 0.5f, ly - gutterW * 0.2f, placeholder);
            c.drawText("系", gutterW * 0.5f, ly + gutterW * 0.24f, placeholder);
            c.drawText("锕", gutterW * 0.5f, ay - gutterW * 0.2f, placeholder);
            c.drawText("系", gutterW * 0.5f, ay + gutterW * 0.24f, placeholder);
        }

        private void drawLegend(Canvas c) {
            float pad = a.dp(6);
            float sw = ch * 0.26f;                 // 色块边长（比元素格子小）
            float lineH = sw + a.dp(4);            // 每行高
            float textPx = ch * 0.15f;             // 图例字号
            placeholder.setTextSize(textPx);
            placeholder.setTextAlign(Paint.Align.LEFT);
            float textW = 0;
            for (String n : LEGEND_NAMES) textW = Math.max(textW, placeholder.measureText(n));
            // 一行放 3 个图例，3 行放下 9 类；比一行一个省一半高度
            final int perRow = 3;
            int rows = (LEGEND_NAMES.length + perRow - 1) / perRow;
            float itemW = sw + a.dp(4) + textW + a.dp(8);
            float boxW = pad + itemW * perRow + pad;
            float boxH = pad + lineH * rows + pad;
            // 图例放在镧系 / 锕系两行下面（表格最底部），不再压住 103 Lr 这些末尾元素；
            // 仍用表格内容的坐标，跟着表格一起平移。
            float right = tableW - a.dp(2);
            float bottom = tableH - a.dp(2);
            float left = right - boxW;
            float top = bottom - boxH;
            rf.set(left, top, right, bottom);
            box.setColor(0xCC000000);
            c.drawRoundRect(rf, a.dp(6), a.dp(6), box);
            for (int i = 0; i < LEGEND_NAMES.length; i++) {
                int col = i % perRow;
                int row = i / perRow;
                float x = left + pad + col * itemW;
                float y = top + pad + row * lineH;
                rf.set(x, y, x + sw, y + sw);
                box.setColor(LEGEND_COLORS[i]);
                c.drawRoundRect(rf, a.dp(2), a.dp(2), box);
                placeholder.setColor(a.C_TEXT);
                c.drawText(LEGEND_NAMES[i], x + sw + a.dp(4), y + sw * 0.82f, placeholder);
            }
        }

        private void drawPlaceholder(Canvas c, int col, int row, String name, String range, int color) {
            float l = a.dp(1) + gutterW + col * cw;
            float t = a.dp(1) + labelH + row * ch;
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
            int action = ev.getActionMasked();
            // **先**处理 ACTION_POINTER_UP：安卓在这个事件里 getPointerCount() 仍然是 2
            // （事件还带着正在离开的那根手指），所以如果先判「pointerCount > 1」会把它当双指，
            // 下一帧 ACTION_MOVE 用「离开的手指」算 span → 距离突变 → 画面猛跳一下
            // （用户 2026-12-22 报的「抬一只手指会突然位移」就是这里没修对）。
            if (action == MotionEvent.ACTION_POINTER_UP) {
                multiTouch = true;
                dragging = false;
                zooming = false;
                spanStart = 0f;
                int idx = ev.getActionIndex();
                int keep = (idx == 0) ? 1 : 0;      // 剩下的那根手指
                if (keep < ev.getPointerCount()) {
                    lastX = ev.getX(keep);
                    lastY = ev.getY(keep);
                }
                scheduleChromeHide();
                return true;
            }
            // 双指：自己按两指距离缩放（门槛 minSpan 按屏幕短边算，见反馈 #76）
            if (ev.getPointerCount() > 1) {
                if (action == MotionEvent.ACTION_POINTER_DOWN) {
                    resetZoom();             // 第二根手指按下：清掉上一次缩放的状态
                    dragging = false;
                } else if (action == MotionEvent.ACTION_MOVE) {
                    zoomBy(ev);
                }
                return true;
            }
            // 双指手势的尾巴：抬起一根、另一根还在——等最后一根手指抬起前不算拖动/点击
            if (multiTouch) {
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    multiTouch = false;
                    scaledThisGesture = false;
                    resetZoom();
                    scheduleChromeHide();
                }
                return true;
            }
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX();
                    downY = ev.getY();
                    lastX = downX;
                    lastY = downY;
                    dragging = false;
                    scaledThisGesture = false;
                    multiTouch = false;
                    resetZoom();
                    showChrome();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    // 手指滑多少屏幕像素，表格就移动多少（pan 是屏幕量，在 scale 之前平移，
                    // 不能除以 scale——除的话缩小后轻轻一滑跑很远、放大后又慢得推不动，
                    // 用户 2026-12-22 反馈的正是这个）。
                    float dx = ev.getX() - lastX;
                    float dy = ev.getY() - lastY;
                    if (!dragging) {
                        float tx = ev.getX() - downX;
                        float ty = ev.getY() - downY;
                        if (tx * tx + ty * ty > (float) touchSlop * touchSlop) dragging = true;
                    }
                    if (dragging) {
                        showChrome();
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
                    if (!dragging && !scaledThisGesture) {
                        float tx = ev.getX() - downX;
                        float ty = ev.getY() - downY;
                        if (tx * tx + ty * ty <= (float) touchSlop * touchSlop) {
                            hitTest(ev.getX(), ev.getY());
                        }
                    }
                    dragging = false;
                    scaledThisGesture = false;
                    multiTouch = false;
                    scheduleChromeHide();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    scaledThisGesture = false;
                    multiTouch = false;
                    scheduleChromeHide();
                    return true;
                default:
                    return true;
            }
        }

        /** 手指一碰就浮出返回键，并重新计时 2 秒后淡出。 */
        private void showChrome() {
            if (chrome == null) return;
            chrome.setVisibility(View.VISIBLE);
            chrome.animate().alpha(1f).setDuration(150).start();
            if (chromeHandler != null && chromeHide != null) {
                chromeHandler.removeCallbacks(chromeHide);
                chromeHandler.postDelayed(chromeHide, 2000);
            }
        }

        private void scheduleChromeHide() {
            if (chromeHandler != null && chromeHide != null) {
                chromeHandler.removeCallbacks(chromeHide);
                chromeHandler.postDelayed(chromeHide, 2000);
            }
        }

        /** 点中格子就弹详情；只用按下时的表格位置换算。 */
        private void hitTest(float sx, float sy) {
            if (els == null) return;
            // 屏幕坐标 → 表格内容坐标：先减 pan、再除以 scale（缩放后要一起换算），
            // 最后去掉左侧周期号列 / 顶部族号行。
            float x = (sx - panX) / scale - a.dp(1) - gutterW;
            float y = (sy - panY) / scale - a.dp(1) - labelH;
            if (x < 0 || y < 0) return;
            int col = (int) (x / cw);
            int row = (int) (y / ch);
            if (col < 0 || col >= PtableData.COLS || row < 0 || row >= 10) return;
            // 点第 3 族的镧系 / 锕系占位：滚到下面那两行
            if (col == 2 && (row == 5 || row == 6)) {
                a.vibrate();
                panY = -(a.dp(1) + labelH + (row == 5 ? 8 : 9) * ch - a.dp(20));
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
                // 电子排布这类内容带空格，弹窗很窄，按整条公式保护
                line.setText(a.applyMarkup(FormulaWrap.normalize(r[0] + "：" + r[1],
                        FormulaWrap.MODE_INLINE)));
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
        a.showDialog(d);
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
