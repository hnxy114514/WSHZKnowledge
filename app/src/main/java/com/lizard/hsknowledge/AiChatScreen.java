package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 问 AI 的对话页：消息气泡、流式接收、历史、相关知识点。
 *  从 MainActivity 拆出（2026-12-07），网络与 API 配置仍在 MainActivity。 */
final class AiChatScreen {

    private final MainActivity a;

    LinearLayout aiChatInner, aiChatBar;
    ScrollView aiChatScroll;
    TextView aiChatModelBtn, aiChatInputBtn;

    final List<ChatMsg> chatMsgs = new ArrayList<ChatMsg>();
    /** 当前会话的引用标签（空 = 「问 AI」主对话）。 */
    String chatRefLabel = "";
    volatile boolean chatBusy = false, chatStopFlag = false;
    /** 当前引用会话的上下文（场景/模板/变量）：发送后 aiPendingContext 会清空，这里保留，历史恢复时要用。 */
    private JSONObject refCtx;
    volatile HttpURLConnection chatConn = null;
    long chatUiAt = 0L;
    TextView chatStreamTv = null, chatStreamReasonTv = null, chatThinkingTv = null;
    boolean chatDirty = true;
    boolean chatScrollTopOnRender = false;
    int chatReloadGen = 0;
    TextView chatThinkBtn = null;
    final Map<ChatMsg, TextView> chatBodies = new java.util.LinkedHashMap<ChatMsg, TextView>();
    final Map<ChatMsg, TextView> chatFoldTips = new java.util.LinkedHashMap<ChatMsg, TextView>();
    final Map<ChatMsg, View> chatRelatedBoxes = new java.util.LinkedHashMap<ChatMsg, View>();
    boolean chatShowThink = false;

    static final String CHAT_SYSTEM_PROMPT =
            "你是手表上的知识助手，回答要简短、直接，能分点就分点，不要长篇大论。\n"
            + "凡是数学公式，必须按下面的写法输出，应用会照着画成分式、根号和上下标：\n"
            + "1. 公式用 $ 包起来，例如 $\\sin\\alpha+\\sin\\beta=2\\sin\\frac{\\alpha+\\beta}{2}\\cos\\frac{\\alpha-\\beta}{2}$\n"
            + "2. 分数写成 \\frac{分子}{分母}；根号写成 \\sqrt{被开方数}；n 次根写成 \\sqrt[n]{被开方数}\n"
            + "3. 上下标写成 a^{2}、a_{n}；希腊字母写成 \\alpha \\beta \\gamma \\theta \\pi\n"
            + "4. 一行只写一个公式，不要用 aligned、array、矩阵等环境，也不要贴图片\n"
            + "5. 乘号写 \\times，除号写 \\div，不等号写 \\ne \\le \\ge\n"
            + "回答的最后另起一行，只写一行关键词：形如 【相关:等比数列|数列求和|前n项和】，"
            + "给 2~6 个最能概括本题考点的词，每个 2~6 个字，用竖线分隔，不要编号、不要解释、不要加标题。"
            + "这一行应用会隐藏掉，只用来匹配本软件里的知识点，写错或省略不影响正文。\n"
            + "列表用「•」开头，不要用 - 或 * 做项目符号，公式单独成行时前面也不要加任何符号"
            + "（横杠贴在公式前会被看成负号）；可以用 **文字** 强调重点；"
            + "不要用 Markdown 表格、代码块和标题符号。";

    static class ChatMsg {
        String role;
        String content = "";
        String reasoning = "";
        boolean streaming = false;
        String err = null;
        String finish = "";
        boolean truncated = false;
        boolean folded = false;
        long lastTapAt = 0L;
        int chunks = 0;
        CharSequence bodySpan;
        String bodyKey;
        List<MainActivity.Node> related;
        String refLabel = "";
        String apiText = "";
        ChatMsg(String r) { role = r; }
    }

    AiChatScreen(MainActivity act) { this.a = act; }

    ScrollView scroll() { return aiChatScroll; }

    // ================= API 对话页（自行配置模式） =================

    void buildAiChatScreen() {
        // 消息列表占满剩余高度；顶部的返回 / 模型 / 清空做成「内容头」跟着列表滚，
        // 不钉在最上面——圆屏顶边是圆弧，钉死的按钮会落在圆弧外点不到。
        aiChatScroll = new OverScrollScrollView(a);
        aiChatScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(aiChatScroll);
        aiChatInner = new LinearLayout(a);
        aiChatInner.setOrientation(LinearLayout.VERTICAL);
        aiChatScroll.addView(aiChatInner, a.wrap());
        a.aiChatScreen.addView(aiChatScroll, a.lw());

        // 底部：输入 + 停止（停止只在回复中出现）。它是居中的一条，不会碰到圆弧
        buildChatInputBar();

        // 没有引用上下文：从主入口进来（或引用会话已退出），回到主对话（引用会话已另存，可在「历史」找回）
        if (a.aiPendingContext == null) {
            chatRefLabel = "";
            refCtx = null;
            chatMsgs.clear();
        }
        loadChatHistory();   // 上次的对话（进程被杀后回来的情况）在这一步恢复
        renderAiChat();
    }

    /** 对话页的内容头：返回 / 当前模型（点一下换）/ 清空。每次重绘都新建，状态从字段里取。 */
    private View chatTopBar() {
        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        top.addView(a.makeBack("‹", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.aiChatBack); }
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 其余按钮放进水平滚动列表：窄屏/圆屏也能左右滑，不会被挤掉
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView model = new TextView(a);
        aiChatModelBtn = model;
        aiChatModelBtn.setTextSize(a.chatBarSize());
        aiChatModelBtn.setTextColor(a.C_SUB);
        aiChatModelBtn.setGravity(Gravity.CENTER);
        aiChatModelBtn.setSingleLine(true);
        aiChatModelBtn.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        aiChatModelBtn.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
        aiChatModelBtn.setBackgroundDrawable(a.clickBg(a.C_PILL));
        aiChatModelBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                pickChatModel();
            }
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.leftMargin = a.dp(6);
        mlp.rightMargin = a.dp(4);
        row.addView(aiChatModelBtn, mlp);

        // 「思考」显示开关：只控显示，不影响发给接口的思考强度
        TextView think = new TextView(a);
        chatThinkBtn = think;
        think.setText(chatShowThink ? "思考 开" : "思考 关");
        think.setTextSize(a.chatBarSize());
        think.setTypeface(chatShowThink ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        think.setTextColor(chatShowThink ? a.C_PRIMARY : a.C_SUB);
        think.setGravity(Gravity.CENTER);
        think.setSingleLine(true);
        think.setPadding(a.dp(7), a.dp(6), a.dp(7), a.dp(6));
        think.setBackgroundDrawable(a.clickBg(a.C_PILL));
        think.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                chatShowThink = !chatShowThink;
                a.prefs.edit().putBoolean("chat_show_think", chatShowThink).apply();
                // 按钮本身先跟着变，否则点了看不出状态（反馈 #44）
                if (chatThinkBtn != null) {
                    chatThinkBtn.setText(chatShowThink ? "思考 开" : "思考 关");
                    chatThinkBtn.setTextColor(chatShowThink ? a.C_PRIMARY : a.C_SUB);
                    chatThinkBtn.setTypeface(chatShowThink ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                }
                // 整页重建：历史对话每条的思考块要跟着增删，只翻可见性做不到
                //（关掉时那些块根本没建）。先转个圈再重建，顺便盖住滚动位置的变化。
                reloadChatWithSpinner();
                a.toast(chatShowThink ? "显示思考过程" : "已隐藏思考过程");
            }
        });
        row.addView(think, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView hist = new TextView(a);
        hist.setText("历史");
        hist.setTextSize(a.chatBarSize());
        hist.setTextColor(a.C_SUB);
        hist.setGravity(Gravity.CENTER);
        hist.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
        hist.setBackgroundDrawable(a.clickBg(a.C_PILL));
        hist.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                chatShowHistory();
            }
        });
        row.addView(hist, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView clear = new TextView(a);
        clear.setText("清空");
        clear.setTextSize(a.chatBarSize());
        clear.setTextColor(a.C_SUB);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
        clear.setBackgroundDrawable(a.clickBg(a.C_PILL));
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (chatMsgs.isEmpty()) {
                    a.toast("还没有对话");
                    return;
                }
                a.confirmAction("清空这次对话？", "只清屏上的内容，接口那边不会被动到。",
                        "清空", 0xFFFFB74D, new Runnable() {
                            public void run() { chatReset(); }
                        });
            }
        });
        row.addView(clear, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        hs.addView(row);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        hlp.leftMargin = a.dp(4);
        top.addView(hs, hlp);
        return top;
    }

    private void buildChatInputBar() {
        // 底部就两个按钮：发消息（主，平时独占一行）和取消（只在生成中出现）。
        // 圆屏越靠下越窄，所以底部留出安全距离，并按圆的几何把整条宽度收在圆内，
        // 这样两个按钮都贴着屏幕下沿、完整可见，也不需要滚动。
        aiChatBar = new LinearLayout(a);
        aiChatBar.setOrientation(LinearLayout.HORIZONTAL);
        aiChatBar.setGravity(Gravity.CENTER);   // 按钮改成按内容宽度后必须水平居中，否则贴左边

        // 贴着屏幕最下沿：圆屏只留一点点（4dp 起），宽度由下面的圆几何另算，不会出圆
        int bottomGap = a.m.round ? Math.max(a.dp(5), Math.round(a.m.roundSafe * 0.55f)) : a.dp(4);
        aiChatBar.setPadding(0, a.dp(2), 0, bottomGap);
        // 高度交给内容自己算（字号 + 上下 6dp 内边距），和顶部「思考 / 清空」完全一致。
        // 原来固定 38dp、按 2:1 铺满整行，看着像一条色块，比上面那排按钮大一圈。
        int barH = LinearLayout.LayoutParams.WRAP_CONTENT;

        // 一个按钮就够：平时是「发消息」，生成中就地变成「取消」，点它中断。
        // 以前是两个按钮并排（2:1），既占地方又多一个状态，没必要。
        aiChatInputBtn = new TextView(a);
        aiChatInputBtn.setTextSize(a.chatBarSize());
        aiChatInputBtn.setGravity(Gravity.CENTER);
        aiChatInputBtn.setSingleLine(true);
        aiChatInputBtn.setPadding(a.dp(14), a.dp(6), a.dp(14), a.dp(6));
        aiChatInputBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (chatBusy) chatStop();
                else chatAskInput();
            }
        });
        aiChatBar.addView(aiChatInputBtn,
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, barH));
        updateChatBar();     // 文案 / 配色按当前状态先摆好

        // 按圆几何限制整条宽度：按钮下沿离屏幕底 bottomGap 时，圆在该高度只剩 2*sqrt(2Rd-d^2) 宽
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (a.m.round) {
            double r = Math.min(a.getResources().getDisplayMetrics().widthPixels,
                    a.getResources().getDisplayMetrics().heightPixels) / 2.0;
            double d = bottomGap;                       // 按钮下沿到圆底的距离
            double half = Math.sqrt(Math.max(1.0, 2 * r * d - d * d));
            int cap = (int) Math.floor(half * 2) - a.dp(2);   // 留 2dp 余量
            int avail = a.getResources().getDisplayMetrics().widthPixels - 2 * a.m.sidePad;
            // 贴着下沿时圆只剩这么宽：取 cap，但至少给 76dp，否则两个按钮放不下字
            blp.width = Math.max(Math.min(a.dp(76), avail), Math.min(avail, cap));
            blp.gravity = Gravity.CENTER_HORIZONTAL;
        }
        a.aiChatScreen.addView(aiChatBar, blp);
    }

    /** 进页面时先给个「正在整理」占位，下一帧再真正渲染：
     *  这样切页动画不会被解析公式卡住，用户也不会觉得点了没反应。 */
    void showChatLoadingThenRender() {
        if (aiChatInner == null) return;
        aiChatInner.removeAllViews();
        TextView t = new TextView(a);
        t.setText("正在整理对话…");
        t.setTextSize(a.chatTinySize());
        t.setTextColor(a.C_SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(8), a.dp(20), a.dp(8), a.dp(20));
        aiChatInner.addView(t, a.wrap());
        aiChatInner.post(new Runnable() {
            public void run() {
                if (a.alive() && a.screen == a.S_AI_CHAT) renderAiChat();
            }
        });
    }

    /** 切「思考」开关后重建整页：先只放一个旋转圆圈，让用户看出「在重新整理」，
     *  再整页重画。转圈同时把滚动位置的变化盖住，省得再做一套位置恢复。 */
    private void reloadChatWithSpinner() {
        if (aiChatInner == null) return;
        final int gen = ++chatReloadGen;
        chatDirty = false;
        chatStreamTv = null;
        chatStreamReasonTv = null;
        chatThinkingTv = null;
        chatBodies.clear();
        chatFoldTips.clear();
        chatRelatedBoxes.clear();
        aiChatInner.removeAllViews();
        // 顶栏（返回/模型/思考/清空）保留着，别让它跟着一起消失再出现
        aiChatInner.addView(chatTopBar(), a.wrapM());

        LinearLayout holder = new LinearLayout(a);
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.setGravity(Gravity.CENTER);
        holder.setPadding(0, a.dp(36), 0, a.dp(36));
        ProgressBar spin = new ProgressBar(a);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(a.dp(26), a.dp(26));
        holder.addView(spin, slp);
        aiChatInner.addView(holder, a.wrap());

        aiChatInner.postDelayed(new Runnable() {
            public void run() {
                if (gen != chatReloadGen) return;          // 连点时只认最后一次
                if (!a.alive() || a.screen != a.S_AI_CHAT) return;
                renderAiChat();
            }
        }, 260);
    }

    /** 引用条：进聊天页时显示「来自《X》」，发一条消息后消失。 */
    private View chatRefBar() {
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundDrawable(a.pill(0xFF14384A));
        bar.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
        TextView t = new TextView(a);
        String label = a.aiPendingContext == null ? "" : a.aiPendingContext.optString("label", "");
        t.setText(label.length() > 0
                ? "已引用《" + label + "》，输入问题即可"
                : "已引用当前内容，输入问题即可");
        t.setTextSize(a.chatTinySize());
        t.setTextColor(a.C_PRIMARY);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(a.dp(2), 0, a.dp(4), 0);
        bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView x = new TextView(a);
        x.setText("退出");
        x.setTextSize(a.chatTinySize());
        x.setTextColor(a.C_SUB);
        x.setPadding(a.dp(6), a.dp(2), a.dp(6), a.dp(2));
        x.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.aiPendingContext = null;
                a.goBack(a.aiChatBack);   // 取消引用 = 不问了，直接退回来源页
            }
        });
        bar.addView(x, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return bar;
    }

    /** 重画整页：消息不多，整页重建比局部更新更不容易出错。 */
    void renderAiChat() {
        if (aiChatInner == null) return;
        chatDirty = false;
        updateChatBar();
        chatStreamTv = null;
        chatStreamReasonTv = null;
        chatThinkingTv = null;
        chatBodies.clear();
        chatFoldTips.clear();
        chatRelatedBoxes.clear();
        aiChatInner.removeAllViews();
        aiChatInner.addView(chatTopBar(), a.wrapM());
        if (a.aiPendingContext != null) {
            LinearLayout.LayoutParams rlp = a.wrap();
            rlp.topMargin = a.dp(6);
            rlp.bottomMargin = a.dp(2);
            aiChatInner.addView(chatRefBar(), rlp);
        }
        if (aiChatModelBtn != null) {
            aiChatModelBtn.setText(a.aiApiModel.length() == 0 ? "未选模型" : a.aiApiModel);
        }

        if (chatMsgs.isEmpty()) {
            TextView hint = new TextView(a);
            hint.setText("点下面一行写问题。\n回答里提到的知识点带下划线，点一下就跳过去。\n"
                    + "回答来自你配置的接口，App 只做转发：不存盘、不上传。");
            hint.setTextSize(a.chatTinySize());
            hint.setTextColor(a.C_SUB);
            hint.setGravity(Gravity.CENTER);
            hint.setLineSpacing(a.dp(3), 1.3f);
            hint.setPadding(a.dp(8), a.dp(14), a.dp(8), a.dp(14));
            aiChatInner.addView(hint, a.wrap());
        } else {
            for (int i = 0; i < chatMsgs.size(); i++) {
                ChatMsg msg = chatMsgs.get(i);
                LinearLayout.LayoutParams lp = a.wrap();
                lp.bottomMargin = a.dp(6);
                aiChatInner.addView(chatBubble(msg), lp);
            }
        }
        // 上下各加一段屏高 25% 的占位（圆屏），内容才不会贴在圆弧边上
        a.padInner(aiChatInner);
        if (chatScrollTopOnRender) {
            chatScrollTopOnRender = false;
            scrollChatToTop();
        } else {
            scrollChatToBottom(false);
        }
    }

    /** 停在对话顶部：顶部占位之后就是「返回 / 模型 / 思考 / 清空」那一行。 */
    void scrollChatToTop() {
        if (aiChatScroll == null) return;
        aiChatScroll.post(new Runnable() {
            public void run() {
                if (a.alive() && aiChatScroll != null) aiChatScroll.scrollTo(0, a.overDist());
            }
        });
    }

    /** 带兜底的渲染入口：公式解析或绘制出任何问题（包括嵌套过深导致 StackOverflowError），
     *  都退回纯文本，绝不让一条回复把整个 App 带崩。 */
    private CharSequence safeMarkup(String src) {
        String text = src == null ? "" : src;
        try {
            if (text.length() > 12000) {          // 超长回复不做公式排版，省内存也省时间
                return fixListMarks(text);
            }
            return a.applyMarkup(fixListMarks(a.fontSafe(text)));
        } catch (Throwable t) {
            a.log("CHAT", "公式渲染失败，退回纯文本：" + t);
            return fixListMarks(text);
        }
    }

    /** 行首的「- 」「* 」项目符号换成「• 」：横杠紧贴公式会被读成负号。
     *  只在行首、且后面跟空白时替换（"-1 ≤ x" 这种负数不动）；其它位置的横杠保持原样。 */
    private static String fixListMarks(String s) {
        if (s == null || s.length() == 0) return "";
        StringBuilder out = new StringBuilder(s.length() + 8);
        boolean lineStart = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (lineStart && (c == '-' || c == '*') && i + 1 < s.length()
                    && (s.charAt(i + 1) == ' ' || s.charAt(i + 1) == '\t')) {
                out.append('\u2022');
                lineStart = false;
                continue;              // 后面的空格照常输出，成「• 」
            }
            if (c == '\n') lineStart = true;
            else if (c != ' ' && c != '\t') lineStart = false;
            out.append(c);
        }
        return out.toString();
    }

    /** 气泡上的点击：320ms 内两下算双击，切换折叠。 */
    private void onBubbleTap(ChatMsg msg) {
        long now = SystemClock.uptimeMillis();
        if (now - msg.lastTapAt < 320L) {
            msg.lastTapAt = 0L;
            a.vibrate();
            msg.folded = !msg.folded;
            applyFold(msg);
        } else {
            msg.lastTapAt = now;
        }
    }

    /** 折叠只改这一条的显示：设行数、翻提示可见性，不重建整页（重建要重新解析公式，手表上会卡）。 */
    private void applyFold(ChatMsg msg) {
        TextView body = chatBodies.get(msg);
        if (body != null) {
            if (msg.folded) {
                body.setMaxLines(4);
                body.setEllipsize(TextUtils.TruncateAt.END);
            } else {
                body.setMaxLines(Integer.MAX_VALUE);
                body.setEllipsize(null);
            }
        }
        TextView tip = chatFoldTips.get(msg);
        if (tip != null) tip.setVisibility(msg.folded ? View.VISIBLE : View.GONE);
        View rel = chatRelatedBoxes.get(msg);
        if (rel != null) rel.setVisibility(msg.folded ? View.GONE : View.VISIBLE);
    }

    /** 兼容旧回答：把【知识:xxx】整个外壳去掉，只留 xxx 当普通文字。
     *  v3.4.16 起不再用行内链接（和底部「相关知识点」重复），这条只是兜底，别让标签露出来。 */
    private static String stripKbTags(String text) {
        if (text == null || text.indexOf("【知识") < 0) return text;
        StringBuilder out = new StringBuilder();
        int from = 0;
        while (true) {
            int s0 = text.indexOf("【知识", from);
            if (s0 < 0) { out.append(text, from, text.length()); break; }
            int e0 = text.indexOf('】', s0);
            if (e0 < 0) { out.append(text, from, text.length()); break; }
            out.append(text, from, s0);
            String inner = text.substring(s0 + 3, e0)
                    .replace("：", "").replace(":", "").trim();
            out.append(inner);
            from = e0 + 1;
        }
        return out.toString();
    }

    /** 按关键词重合度挑最相关的知识点：多个词命中同一个节点会累加分数，分组降权，取前 limit 个。 */
    private List<MainActivity.Node> rankKnowledge(List<String> keys, int limit) {
        if (keys == null || keys.isEmpty() || limit <= 0) return new ArrayList<MainActivity.Node>();
        final java.util.HashMap<MainActivity.Node, Integer> score = new java.util.HashMap<MainActivity.Node, Integer>();
        for (String k : keys) {
            for (MainActivity.Node n : a.allHits) {
                int sc = AiContext.score(k, n.name, false);
                if (sc > 0) {
                    Integer old = score.get(n);
                    score.put(n, (old == null ? 0 : old) + sc);
                }
            }
            for (MainActivity.Node n : a.allGroups) {
                int sc = AiContext.score(k, n.name, true);
                if (sc > 0) {
                    Integer old = score.get(n);
                    // 分组是容器，同分时让叶子排在前面
                    score.put(n, (old == null ? 0 : old) + sc - 120);
                }
            }
        }
        List<MainActivity.Node> list = new ArrayList<MainActivity.Node>(score.keySet());
        java.util.Collections.sort(list, new java.util.Comparator<MainActivity.Node>() {
            public int compare(MainActivity.Node a, MainActivity.Node b) {
                int sa = score.get(a), sb = score.get(b);
                if (sa != sb) return sb - sa;
                return a.name == null ? 0 : a.name.compareTo(b.name == null ? "" : b.name);
            }
        });
        if (list.size() > limit) return new ArrayList<MainActivity.Node>(list.subList(0, limit));
        return list;
    }

    /** 没有关键词行时的兜底：直接看哪些知识点标题出现在「提问 + 回答」里，越长的标题越可信。 */
    private List<MainActivity.Node> rankKnowledgeByText(String text, int limit) {
        List<MainActivity.Node> out = new ArrayList<MainActivity.Node>();
        if (text == null || text.length() < 4 || limit <= 0) return out;
        List<MainActivity.Node> found = new ArrayList<MainActivity.Node>();
        for (MainActivity.Node n : a.allHits) {
            String name = n.name == null ? "" : n.name.trim();
            if (name.length() < 3) continue;                 // 两字标题太容易误中（如「集合」）
            if (text.contains(name)) found.add(n);
        }
        if (found.isEmpty()) return out;
        java.util.Collections.sort(found, new java.util.Comparator<MainActivity.Node>() {
            public int compare(MainActivity.Node a, MainActivity.Node b) {
                int la = a.name == null ? 0 : a.name.length();
                int lb = b.name == null ? 0 : b.name.length();
                return lb - la;                              // 长标题优先：更具体
            }
        });
        for (int i = 0; i < found.size() && i < limit; i++) out.add(found.get(i));
        return out;
    }

    /** 一条消息气泡：用户主色底、AI 卡片底；长按复制，出错时给「重试」。 */
    private View chatBubble(final ChatMsg msg) {
        final boolean user = "user".equals(msg.role);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundDrawable(a.pill(user ? 0xFF14384A : a.C_CARD));
        box.setPadding(a.dp(10), a.dp(7), a.dp(10), a.dp(8));

        // 思考过程：只有开关打开才建这个块（关掉时连块都不建，避免流式里被强制显示出来）
        if (!user && chatShowThink
                && (msg.streaming || (msg.reasoning != null && msg.reasoning.length() > 0))) {
            // 推理内容可能比正文晚到：先建一个空行占位，流式时再显形
            TextView rt = new TextView(a);
            rt.setText(msg.reasoning.length() == 0 ? "" : "思考：" + a.prettyReasoning(msg.reasoning));
            rt.setTextSize(a.chatTinySize());
            rt.setTextColor(a.C_SUB);
            rt.setLineSpacing(a.dp(1), 1.2f);
            rt.setVisibility(msg.reasoning.length() > 0 ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams rlp = a.wrap();
            rlp.bottomMargin = a.dp(3);
            box.addView(rt, rlp);
            if (msg.streaming) chatStreamReasonTv = rt;
        } else if (!user && !chatShowThink && msg.streaming && msg.content.length() == 0) {
            // 思考藏起来时，生成期间只说一句「思考中…」，正文一开始就撤掉
            TextView wait = new TextView(a);
            wait.setText("思考中…");
            wait.setTextSize(a.chatTinySize());
            wait.setTextColor(a.C_SUB);
            LinearLayout.LayoutParams wlp = a.wrap();
            wlp.bottomMargin = a.dp(3);
            box.addView(wait, wlp);
            chatThinkingTv = wait;
        }

        if (user && msg.refLabel != null && msg.refLabel.length() > 0) {
            TextView rl = new TextView(a);
            rl.setText("引用了《" + msg.refLabel + "》");
            rl.setTextSize(a.chatTinySize());
            rl.setTextColor(a.C_PRIMARY);
            rl.setPadding(0, 0, 0, a.dp(3));
            box.addView(rl, a.wrap());
        }
        final TextView body = new TextView(a);
        String text;
        if (msg.err != null) text = msg.err;
        else if (msg.content.length() == 0) text = msg.streaming ? "…" : "（空回复）";
        else text = msg.content;
        // 末尾【相关:…】关键词行 + 旧式【知识:…】标签都去掉，只留正文文字
        if (!user) text = stripKbTags(AiContext.stripRelatedTag(text));
        // AI 的回复走知识点同一套渲染：\frac / \sqrt / ^{} / **重点** 都会被画出来；
        // 用户自己打的字保持原样，免得一个下划线就被当成下标。
        if (user) {
            body.setText(text);
        } else {
            // 公式解析很贵：同一条内容只解析一次，进页面/切开关时直接复用
            if (msg.bodySpan == null || !text.equals(msg.bodyKey)) {
                msg.bodySpan = safeMarkup(text);
                msg.bodyKey = text;
            }
            body.setText(msg.bodySpan);
        }
        body.setTextSize(a.chatBodySize());
        body.setTextColor(msg.err != null ? 0xFFFFB74D : a.C_TEXT);
        body.setLineSpacing(a.dp(2), 1.25f);
        box.addView(body, a.wrap());
        if (msg.streaming) chatStreamTv = body;
        chatBodies.put(msg, body);

        // 正文只处理双击折叠（行内知识点链接已取消，统一放到底部「相关知识点」）
        final boolean canFold = !user && !msg.streaming && msg.err == null
                && msg.content.length() > 100;
        if (canFold && msg.folded) {
            body.setMaxLines(4);
            body.setEllipsize(TextUtils.TruncateAt.END);
        }
        if (canFold) {
            body.setOnTouchListener(new View.OnTouchListener() {
                float downX, downY;
                boolean moved;
                public boolean onTouch(View v, MotionEvent ev) {
                    switch (ev.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            downX = ev.getX();
                            downY = ev.getY();
                            moved = false;
                            return true;                 // 先占住，UP 时再决定是链接还是双击
                        case MotionEvent.ACTION_MOVE:
                            if (Math.abs(ev.getX() - downX) > a.dp(8)
                                    || Math.abs(ev.getY() - downY) > a.dp(8)) moved = true;
                            return false;                // 拖动交回给外面的滚动容器
                        case MotionEvent.ACTION_CANCEL:
                            moved = true;
                            return false;
                        case MotionEvent.ACTION_UP:
                            if (moved) return false;
                            if (canFold) onBubbleTap(msg);
                            return true;
                        default:
                            return false;
                    }
                }
            });
        }
        if (canFold) {
            TextView tip = new TextView(a);
            tip.setText("双击展开");
            tip.setTextSize(a.chatTinySize());
            tip.setTextColor(a.C_SUB);
            tip.setGravity(Gravity.CENTER);
            tip.setVisibility(msg.folded ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams tlp = a.wrap();
            tlp.topMargin = a.dp(3);
            box.addView(tip, tlp);
            chatFoldTips.put(msg, tip);
        }

        // 相关知识点：模型标过的 / 末尾关键词匹配到的 / 正文里出现的，最多 3 个，点一下跳过去。
        // 折叠时一起收起，免得折叠了还占着几行。
        if (!user && !msg.streaming && msg.err == null
                && msg.related != null && !msg.related.isEmpty()) {
            LinearLayout relBox = new LinearLayout(a);
            relBox.setOrientation(LinearLayout.VERTICAL);
            relBox.setVisibility(msg.folded ? View.GONE : View.VISIBLE);
            TextView rt = new TextView(a);
            rt.setText("相关知识点");
            rt.setTextSize(a.chatTinySize());
            rt.setTextColor(a.C_SUB);
            relBox.addView(rt, a.wrap());
            for (final MainActivity.Node n : msg.related) {
                TextView row = new TextView(a);
                row.setText("› " + n.name);
                row.setTextSize(a.chatBarSize());
                row.setTextColor(a.C_PRIMARY);
                row.setPadding(a.dp(2), a.dp(3), a.dp(2), a.dp(3));
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.openNodeFrom(n, a.S_AI_CHAT);
                    }
                });
                relBox.addView(row, a.wrap());
            }
            LinearLayout.LayoutParams rlp2 = a.wrap();
            rlp2.topMargin = a.dp(6);
            box.addView(relBox, rlp2);
            chatRelatedBoxes.put(msg, relBox);
        }

        if (msg.truncated && !user && msg.err == null) {
            TextView more = new TextView(a);
            more.setText("继续");
            more.setTextSize(a.chatBarSize());
            more.setTypeface(Typeface.DEFAULT_BOLD);
            more.setTextColor(a.C_PRIMARY);
            more.setGravity(Gravity.CENTER);
            more.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
            more.setBackgroundDrawable(a.clickBg(a.C_PILL));
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    chatContinue();
                }
            });
            LinearLayout.LayoutParams mlp2 = a.wrap();
            mlp2.topMargin = a.dp(5);
            box.addView(more, mlp2);
        }

        if (msg.err != null && !user) {
            TextView retry = new TextView(a);
            retry.setText("重试");
            retry.setTextSize(a.chatBarSize());
            retry.setTypeface(Typeface.DEFAULT_BOLD);
            retry.setTextColor(a.C_PRIMARY);
            retry.setGravity(Gravity.CENTER);
            retry.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
            retry.setBackgroundDrawable(a.clickBg(a.C_PILL));
            retry.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    chatRetry(msg);
                }
            });
            LinearLayout.LayoutParams tlp = a.wrap();
            tlp.topMargin = a.dp(5);
            box.addView(retry, tlp);
        }
        return box;
    }

    private void scrollChatToBottom(boolean smooth) {
        if (aiChatScroll == null) return;
        final boolean s = smooth;
        aiChatScroll.post(new Runnable() {
            public void run() {
                if (!a.alive() || aiChatScroll == null) return;
                // 底部有一段占位，滚到底会空出一截；减掉它，最后一条正好停在输入条上方
                int h = Math.max(0, aiChatInner.getHeight() - a.overDist());
                if (s) aiChatScroll.smoothScrollTo(0, h);
                else aiChatScroll.scrollTo(0, h);
            }
        });
    }

    private void updateChatBar() {
        if (aiChatInputBtn == null) return;
        // 一个按钮两种身份：平时「发消息」（主色实底），生成中「取消」（灰底橙字）
        if (chatBusy) {
            aiChatInputBtn.setText("取消");
            aiChatInputBtn.setTextColor(0xFFFFB74D);
            aiChatInputBtn.setTypeface(Typeface.DEFAULT);
            aiChatInputBtn.setBackgroundDrawable(a.clickBg(a.C_PILL));
        } else {
            aiChatInputBtn.setText("发消息");
            aiChatInputBtn.setTextColor(a.C_PRIMARY);
            aiChatInputBtn.setTypeface(Typeface.DEFAULT_BOLD);
            aiChatInputBtn.setBackgroundDrawable(a.clickBg(0xFF14384A));
        }
    }

    /** 输入弹窗：多行，输入法能换行；写完点「发送」。 */
    private void chatAskInput() {
        if (chatBusy) {
            a.toast("还在回复，先点停止");
            return;
        }
        if (!a.aiApiReady()) {
            a.toast(a.aiApiMissing());
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(13), a.dp(12), a.dp(13), a.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF151515);
        bg.setCornerRadius(a.dp(16));
        box.setBackgroundDrawable(bg);

        TextView t = new TextView(a);
        t.setText("问点什么");
        t.setTextSize(a.chatBarSize());
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        final EditText ed = new EditText(a);
        ed.setHint("输入问题");
        ed.setTextSize(a.chatBodySize());
        ed.setTextColor(Color.WHITE);
        ed.setHintTextColor(a.C_SUB);
        ed.setBackgroundDrawable(a.pill(a.C_PILL));
        ed.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        ed.setGravity(Gravity.TOP | Gravity.START);
        ed.setMinLines(2);
        ed.setMaxLines(4);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, a.dp(a.m.round ? 66 : 84));
        elp.topMargin = a.dp(6);
        box.addView(ed, elp);

        final AlertDialog d = new AlertDialog.Builder(a).setView(box).create();

        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        // 取消在左、发送在右：确认类按钮放右边才顺手
        TextView cancel = new TextView(a);
        cancel.setText("取消");
        cancel.setTextSize(a.m.subtitleSize - 1f);
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextColor(a.C_SUB);
        cancel.setPadding(a.dp(8), a.dp(11), a.dp(8), a.dp(11));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = a.dp(6);
        bar.addView(cancel, clp);

        TextView send = new TextView(a);
        send.setText("发送");
        send.setTextSize(a.m.backSize);
        send.setTypeface(Typeface.DEFAULT_BOLD);
        send.setGravity(Gravity.CENTER);
        send.setTextColor(a.C_PRIMARY);
        send.setPadding(a.dp(10), a.dp(11), a.dp(10), a.dp(11));
        send.setBackgroundDrawable(a.pill(0xFF14384A));
        bar.addView(send, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 2f));

        LinearLayout.LayoutParams blp = a.wrap();
        blp.topMargin = a.dp(6);
        box.addView(bar, blp);

        send.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                String q = ed.getText().toString().trim();
                if (q.length() == 0) {
                    a.toast("还没写内容");
                    return;
                }
                try { d.dismiss(); } catch (Throwable ignored) { }
                chatSend(q);
            }
        });
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                try { d.dismiss(); } catch (Throwable ignored) { }
            }
        });

        a.tuneDialogWindow(d);
        a.tuneDialogInput(d);
        d.show();
        a.sizeDialog(d, 0.86f);
    }

    /** 对话页顶部的模型按钮：只从已保存的列表里切，改名字统一去设置页。 */
    private void pickChatModel() {
        if (!a.aiApiModels.isEmpty()) {
            a.showApiModelPicker(new Runnable() {
                public void run() { renderAiChat(); }
            }, false);
            return;
        }
        a.toast("还没有模型列表，去「问 AI 设置 → API AI 设置」拉取或手填");
    }

    private void chatSend(String q) {
        if (chatBusy) {
            a.toast("还在回复，先点停止");
            return;
        }
        if (!a.aiApiReady()) {
            a.toast(a.aiApiMissing());
            return;
        }
        String content = q;
        String refLabel = "";
        if (a.aiPendingContext != null) {
            try {
                String tpl = a.aiPendingContext.optString("template", "");
                JSONObject vj = a.aiPendingContext.optJSONObject("vars");
                java.util.Map<String, String> vars = new java.util.HashMap<String, String>();
                if (vj != null) {
                    java.util.Iterator<String> it = vj.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        vars.put(k, vj.optString(k, ""));
                    }
                }
                String ref = AiScene.render(tpl, vars);
                if (ref.length() > 0) {
                    content = ref + "\n\n用户的问题：" + q;
                    refLabel = a.aiPendingContext.optString("label", "");
                }
            } catch (Throwable ignored) { }
            a.aiPendingContext = null;
        }
        ChatMsg u = new ChatMsg("user");
        u.content = q;          // 气泡里只显示自己问的话
        u.apiText = content;    // 发给接口的是「引用内容 + 问题」
        u.refLabel = refLabel;
        chatMsgs.add(u);
        ChatMsg a = new ChatMsg("assistant");
        a.streaming = true;
        chatMsgs.add(a);
        renderAiChat();
        startChatStream();
    }

    /** 被长度截断后接着写：上一轮的正文已经在上下文里，让模型从断点往下写。 */
    private void chatContinue() {
        if (chatBusy) {
            a.toast("还在回复，先点停止");
            return;
        }
        for (int i = chatMsgs.size() - 1; i >= 0; i--) {
            if ("assistant".equals(chatMsgs.get(i).role)) {
                chatMsgs.get(i).truncated = false;
                break;
            }
        }
        ChatMsg u = new ChatMsg("user");
        u.content = "继续，接着上面断掉的地方往下写，不要重复已经写过的内容。";
        chatMsgs.add(u);
        ChatMsg a = new ChatMsg("assistant");
        a.streaming = true;
        chatMsgs.add(a);
        chatDirty = true;
        renderAiChat();
        startChatStream();
    }

    private void chatRetry(ChatMsg failed) {
        if (chatBusy) {
            a.toast("还在回复，先点停止");
            return;
        }
        int i = chatMsgs.indexOf(failed);
        if (i >= 0) chatMsgs.remove(i);
        ChatMsg a = new ChatMsg("assistant");
        a.streaming = true;
        chatMsgs.add(a);
        chatDirty = true;
        renderAiChat();
        startChatStream();
    }

    /** 组上下文：一条 system（约束简短）+ 最近 N 轮问答；没说完的空消息不算。 */
    private JSONArray chatContext(int rounds) {
        JSONArray arr = new JSONArray();
        try {
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", CHAT_SYSTEM_PROMPT);
            arr.put(sys);
        } catch (Throwable ignored) { }
        List<ChatMsg> hist = new ArrayList<ChatMsg>();
        for (int i = 0; i < chatMsgs.size(); i++) {
            ChatMsg m = chatMsgs.get(i);
            if (m.content != null && m.content.length() > 0) hist.add(m);
        }
        int max = Math.max(1, rounds) * 2;
        int from = Math.max(0, hist.size() - max);
        for (int i = from; i < hist.size(); i++) {
            ChatMsg m = hist.get(i);
            try {
                JSONObject o = new JSONObject();
                o.put("role", m.role);
                String mc = m.apiText != null && m.apiText.length() > 0 ? m.apiText : m.content;
                o.put("content", mc);
                arr.put(o);
            } catch (Throwable ignored) { }
        }
        return arr;
    }

    private void startChatStream() {
        chatBusy = true;
        chatStopFlag = false;
        updateChatBar();
        final String model = a.aiApiModel;
        final float temp = a.API_TEMPS[a.aiApiTempIdx];
        final int maxTok = a.aiApiMax;
        final int think = a.aiApiThinkIdx;
        final JSONArray ctx = chatContext(a.aiApiCtx);
        final ChatMsg target = chatMsgs.get(chatMsgs.size() - 1);
        Thread t = new Thread(new Runnable() {
            public void run() {
                chatRun(model, temp, maxTok, think, ctx, target);
            }
        });
        t.setDaemon(true);
        t.start();
    }

    /** 请求体分三档：全参数 → 去掉思考强度 → 只留模型和消息。
     *  有些网关见到不认识的参数会直接 400，逐档降级才不会因为一个可选参数把对话卡死。 */
    private void chatRun(String model, float temp, int maxTok, int think,
                         JSONArray ctx, ChatMsg target) {
        for (int level = 0; level < 3; level++) {
            if (chatStopFlag) return;
            JSONObject body = AiClient.buildBody(model, ctx, temp, maxTok, think, level);
            HttpURLConnection c = null;
            int code = 0;
            String errBody = "";
            try {
                c = (HttpURLConnection) new URL(a.apiUrl("/chat/completions")).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(120000);          // 推理模型可能要想很久，读超时给足
                c.setRequestMethod("POST");
                c.setInstanceFollowRedirects(false);   // 不跟跳转，免得密钥被带到别的域
                c.setDoOutput(true);
                c.setRequestProperty("Authorization", "Bearer " + a.aiApiSecret);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setRequestProperty("Accept", "text/event-stream");
                c.setRequestProperty("User-Agent", "HZKnowledge-Android");
                byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
                c.setFixedLengthStreamingMode(data.length);
                OutputStream os = c.getOutputStream();
                os.write(data);
                os.flush();
                os.close();
                chatConn = c;
                code = c.getResponseCode();
                if (code == 200) {
                    // 重试前先清掉上一轮的内容，免得拼出半截重复
                    target.content = "";
                    target.reasoning = "";
                    target.finish = "";
                    target.truncated = false;
                    boolean got = chatPump(c, target);
                    if (chatStopFlag) { chatDone(target); return; }
                    if (target.err != null) { chatFail(target, target.err); return; }
                    if (!got) {
                        // 空回复：记一笔，然后换更保守的参数再试一次（去掉思考强度/温度）
                        a.noteDiag("空回复 level=" + level + " model=" + model
                                + " finish=" + target.finish + " chunks=" + target.chunks);
                        if (level < 2) continue;
                        chatFail(target, "接口这次没返回内容，点「重试」");
                        return;
                    }
                    chatDone(target);
                    return;
                }
                errBody = a.readAllText(c.getErrorStream());
            } catch (java.net.SocketTimeoutException e) {
                if (chatStopFlag) chatDone(target);
                else chatFail(target, "等回复超时了，可以重试或换个模型");
                return;
            } catch (Throwable e) {
                if (chatStopFlag) chatDone(target);
                else chatFail(target, "连不上：" + (e == null ? "未知原因"
                        : e.getClass().getSimpleName()));
                return;
            } finally {
                chatConn = null;
                if (c != null) {
                    try { c.disconnect(); } catch (Throwable ignored) { }
                }
            }
            if (code == 400 && level < 2) continue;   // 参数不被支持：降级重试
            chatFail(target, a.apiErrText(code, errBody));
            return;
        }
        chatFail(target, "没有拿到回复");
    }

    /** 读 SSE 并填充 target，返回**是否拿到了正文**；出错时把原因写进 target.err，
     *  收尾（chatDone/chatFail）交给调用方，好在「空回复」时先重试一次。 */
    private boolean chatPump(HttpURLConnection c, ChatMsg target) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
            String line;
            boolean sawDone = false;
            int chunks = 0;
            while (!chatStopFlag && (line = br.readLine()) != null) {
                AiClient.Ev ev = AiClient.parseSseLine(line);
                if (ev == null) continue;
                if (ev.done) { sawDone = true; break; }
                // 结束原因：length = 被 max_tokens 截断，stop = 正常说完
                if (ev.finish.length() > 0) target.finish = ev.finish;
                // 思考内容留个上限，别把内存堆满
                if (ev.reasoning.length() > 0 && target.reasoning.length() < 4000) {
                    target.reasoning += ev.reasoning;
                }
                if (ev.content.length() > 0) {
                    target.content += ev.content;
                    chunks++;
                    chatPush(target, false);
                }
            }
            target.chunks = chunks;
            if (chatStopFlag && target.content.length() > 0
                    && target.content.indexOf("（已停止）") < 0) {
                target.content += "\n（已停止）";
            } else if (!chatStopFlag && target.content.length() > 0) {
                // 被 max_tokens 截断，或连接没走到 [DONE] 就断了：都标成可继续
                if ("length".equals(target.finish) || !sawDone) target.truncated = true;
            }
            return target.content.length() > 0;
        } catch (Throwable t) {
            if (!chatStopFlag) {
                target.err = "读取回复失败：" + (t == null ? "未知原因"
                        : t.getClass().getSimpleName());
            }
            target.chunks = target.content.length() > 0 ? 1 : 0;
            return target.content.length() > 0;
        } finally {
            try { if (br != null) br.close(); } catch (Throwable ignored) { }
        }
    }

    /** 流式刷新：80ms 一次，主线程只改文本，不重建列表。 */
    private void chatPush(final ChatMsg msg, boolean force) {
        long now = SystemClock.uptimeMillis();
        if (!force && now - chatUiAt < 150L) return;
        chatUiAt = now;
        a.runOnUiThread(new Runnable() {
            public void run() {
                if (!a.alive() || a.screen != a.S_AI_CHAT) return;
                if (chatStreamTv != null) {
                    chatStreamTv.setText(msg.content.length() == 0
                            ? "…" : safeMarkup(msg.content + "▍"));
                }
                if (chatStreamReasonTv != null && chatShowThink && msg.reasoning.length() > 0) {
                    chatStreamReasonTv.setText("思考：" + a.prettyReasoning(msg.reasoning));
                    chatStreamReasonTv.setVisibility(View.VISIBLE);
                }
                if (chatThinkingTv != null) {
                    // 关掉思考时的「思考中…」：正文一出现就撤掉
                    chatThinkingTv.setVisibility(msg.content.length() == 0 ? View.VISIBLE : View.GONE);
                }
                scrollChatToBottom(false);   // 流式跟随时直接跳到底，别每 80ms 起一次平滑动画
            }
        });
    }

    /** 这条回答对应的提问（往前找最近一条带内容的 user 消息），兜底匹配用。 */
    private String lastUserQuestion(ChatMsg msg) {
        int i = chatMsgs.indexOf(msg);
        for (int j = (i < 0 ? chatMsgs.size() : i) - 1; j >= 0; j--) {
            ChatMsg m = chatMsgs.get(j);
            if ("user".equals(m.role) && m.content != null && m.content.length() > 0) return m.content;
        }
        return "";
    }

    /** 答完之后算一次「相关知识点」，存到消息上，渲染时直接用（后台线程，不卡界面）。 */
    private void computeRelated(final ChatMsg msg) {
        if (msg == null || "user".equals(msg.role) || msg.err != null) return;
        final String raw = msg.content == null ? "" : msg.content;
        if (raw.length() < 4) return;
        List<MainActivity.Node> rel = new ArrayList<MainActivity.Node>();

        // ① 末尾【相关:…】关键词，按重合度排
        List<MainActivity.Node> ranked = rankKnowledge(AiContext.parseRelatedKeys(raw), AiContext.REL_LIMIT);
        for (MainActivity.Node n : ranked) {
            if (rel.size() >= AiContext.REL_LIMIT) break;
            if (!rel.contains(n)) rel.add(n);
        }

        // ② 没有关键词时兜底：看「提问 + 回答」里直接出现了哪些标题
        if (rel.size() < AiContext.REL_LIMIT) {
            String text = lastUserQuestion(msg) + "\n" + AiContext.stripRelatedTag(raw);
            for (MainActivity.Node n : rankKnowledgeByText(text, AiContext.REL_LIMIT)) {
                if (rel.size() >= AiContext.REL_LIMIT) break;
                if (!rel.contains(n)) rel.add(n);
            }
        }
        msg.related = rel;
    }

    private void chatDone(final ChatMsg msg) {
        msg.streaming = false;
        chatBusy = false;
        chatStopFlag = false;
        try { computeRelated(msg); } catch (Throwable ignored) { }
        saveCurrentChat();
        a.runOnUiThread(new Runnable() {
            public void run() {
                updateChatBar();
                if (!a.alive()) return;
                if (chatMsgs.indexOf(msg) < 0) return;   // 已被清空
                chatDirty = true;
                if (a.screen == a.S_AI_CHAT) renderAiChat();
                if (msg.truncated) a.toast("回复没写完，点「继续」接着写");
            }
        });
    }

    private void chatFail(final ChatMsg msg, final String text) {
        msg.err = text;
        msg.streaming = false;
        chatBusy = false;
        chatStopFlag = false;
        saveCurrentChat();
        a.runOnUiThread(new Runnable() {
            public void run() {
                updateChatBar();
                if (!a.alive()) return;
                if (chatMsgs.indexOf(msg) < 0) return;   // 已被清空
                chatDirty = true;
                if (a.screen == a.S_AI_CHAT) renderAiChat();
                a.toast(text);
            }
        });
    }

    private void chatStop() {
        if (!chatBusy) return;
        a.vibrate();
        chatStopFlag = true;
        HttpURLConnection c = chatConn;
        if (c != null) {
            try { c.disconnect(); } catch (Throwable ignored) { }
        }
        a.toast("已停止");
    }

    /** 对话落盘的位置。API 模式的对话原来只在内存，手表进程被回收后重进就全空了。 */
    private File chatStoreFile() {
        return new File(a.getFilesDir(), "chat_api.json");
    }

    /** 存最近 100 条（半截的流不存）。切后台被系统杀掉后回来还能看到。 */
    private void saveChatHistory() {
        final JSONArray arr = new JSONArray();
        int from = Math.max(0, chatMsgs.size() - 100);
        for (int i = from; i < chatMsgs.size(); i++) {
            ChatMsg m = chatMsgs.get(i);
            if (m.streaming) continue;
            try {
                JSONObject o = new JSONObject();
                o.put("r", m.role);
                o.put("c", m.content);
                o.put("t", m.reasoning);
                o.put("f", m.folded);
                o.put("x", m.truncated);
                if (m.err != null) o.put("e", m.err);
                arr.put(o);
            } catch (Exception ignored) { }
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    java.io.FileOutputStream fo = new java.io.FileOutputStream(chatStoreFile());
                    fo.write(arr.toString().getBytes("UTF-8"));
                    fo.flush();
                    fo.close();
                } catch (Exception ignored) { }
            }
        }).start();
    }

    /** 进对话页时恢复；内存里已有内容就不覆盖。 */
    private void loadChatHistory() {
        if (!chatRefLabel.isEmpty()) return;   // 引用会话不加载主对话历史
        if (!chatMsgs.isEmpty()) return;
        File f = chatStoreFile();
        if (!f.exists() || f.length() < 2) return;
        try {
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream fi = new java.io.FileInputStream(f);
            try { fi.read(b); } finally { fi.close(); }
            JSONArray arr = new JSONArray(new String(b, "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                ChatMsg m = new ChatMsg(o.optString("r", "user"));
                m.content = o.optString("c", "");
                m.reasoning = o.optString("t", "");
                m.folded = o.optBoolean("f", false);
                m.truncated = o.optBoolean("x", false);
                if (o.has("e")) m.err = o.optString("e", null);
                chatMsgs.add(m);
            }
        } catch (Exception ignored) { }
    }

    private void chatReset() {
        chatStopFlag = true;
        HttpURLConnection c = chatConn;
        if (c != null) {
            try { c.disconnect(); } catch (Throwable ignored) { }
        }
        chatMsgs.clear();
        chatBusy = false;
        chatStopFlag = false;
        chatDirty = true;
        if (chatRefLabel.isEmpty()) saveChatHistory();   // 主对话清空后存空，免得下次冒出来
        renderAiChat();
        a.toast("已清空");
    }

    /** 录屏演示专用：直接显示一条用户提问（不走网络；把未发送的引用条收掉）。 */
    void demoInjectQuestion(String q) {
        if (aiChatInner == null) return;
        ChatMsg u = new ChatMsg("user");
        u.content = q == null ? "" : q;
        u.apiText = u.content;
        chatMsgs.add(u);
        a.aiPendingContext = null;
        chatScrollTopOnRender = true;
        renderAiChat();
    }

    /** 录屏演示专用：直接显示一条完整回答（不联网、不写历史）。 */
    void demoInjectReply(String answer) {
        if (aiChatInner == null) return;
        ChatMsg m = new ChatMsg("assistant");
        m.content = answer == null ? "" : answer;
        chatMsgs.add(m);
        chatScrollTopOnRender = true;
        renderAiChat();
    }

    /** 录屏演示结束：丢掉演示消息，恢复主对话（之前的主对话在 beginRefSession 时已存盘）。 */
    void demoCleanup() {
        chatMsgs.clear();
        chatRefLabel = "";
        refCtx = null;
        a.aiPendingContext = null;
        chatBusy = false;
        chatStopFlag = false;
        chatDirty = false;
        if (aiChatInner != null) {
            loadChatHistory();
            renderAiChat();
        }
    }

    /** 从引用页进来：先把上一段对话存好，再开一段新会话（不与主对话混在一起）。 */
    void beginRefSession(String label) {
        saveCurrentChat();
        chatMsgs.clear();
        refCtx = a.aiPendingContext;   // 保留引用上下文，历史恢复/继续提问要用
        chatRefLabel = label == null ? "" : label;
        chatScrollTopOnRender = true;
        renderAiChat();
    }

    /** 当前会话按 chatRefLabel 存到主历史或引用历史。 */
    private void saveCurrentChat() {
        if (chatRefLabel == null || chatRefLabel.length() == 0) saveChatHistory();
        else saveRefSession(chatRefLabel, chatMsgs);
    }

    private File refStoreFile() {
        return new File(a.getFilesDir(), "chat_ref_sessions.json");
    }

    private JSONArray loadRefSessions() {
        JSONArray out = new JSONArray();
        File f = refStoreFile();
        if (!f.exists() || f.length() < 2) return out;
        try {
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream fi = new java.io.FileInputStream(f);
            try { fi.read(b); } finally { fi.close(); }
            JSONArray arr = new JSONArray(new String(b, "UTF-8"));
            for (int i = 0; i < arr.length() && out.length() < 20; i++)
                if (arr.optJSONObject(i) != null) out.put(arr.optJSONObject(i));
        } catch (Exception ignored) { }
        return out;
    }

    private void saveRefSession(String label, List<ChatMsg> msgs) {
        JSONArray arr = new JSONArray();
        try {
            JSONArray mj = new JSONArray();
            int from = Math.max(0, msgs.size() - 100);
            for (int i = from; i < msgs.size(); i++) {
                ChatMsg m = msgs.get(i);
                if (m.streaming) continue;
                JSONObject o = new JSONObject();
                o.put("r", m.role);
                o.put("c", m.content);
                o.put("t", m.reasoning);
                o.put("f", m.folded);
                o.put("x", m.truncated);
                if (m.err != null) o.put("e", m.err);
                o.put("rl", m.refLabel == null ? "" : m.refLabel);
                o.put("ap", m.apiText == null ? "" : m.apiText);
                mj.put(o);
            }
            JSONObject cur = new JSONObject();
            cur.put("label", label);
            if (refCtx != null) cur.put("ctx", refCtx);
            cur.put("time", new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA)
                    .format(new java.util.Date()));
            cur.put("msgs", mj);
            arr.put(cur);
            JSONArray old = loadRefSessions();
            for (int i = 0; i < old.length() && arr.length() < 20; i++) {
                JSONObject o = old.optJSONObject(i);
                if (o != null && !label.equals(o.optString("label", ""))) arr.put(o);
            }
        } catch (Exception ignored) { }
        final JSONArray out = arr;
        new Thread(new Runnable() {
            public void run() {
                try {
                    java.io.FileOutputStream fo = new java.io.FileOutputStream(refStoreFile());
                    fo.write(out.toString().getBytes("UTF-8"));
                    fo.flush();
                    fo.close();
                } catch (Exception ignored) { }
            }
        }).start();
    }

    /** 对话历史：主对话 + 最近 20 条引用对话。深色列表弹窗，样式与「选模型」一致。 */
    private void chatShowHistory() {
        final JSONArray refs = loadRefSessions();
        if (refs.length() == 0) a.toast("还没有引用对话");
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(8));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFF151515);
        bg.setCornerRadius(a.dp(16));
        box.setBackgroundDrawable(bg);

        final android.app.AlertDialog[] dh = new android.app.AlertDialog[1];

        TextView t = new TextView(a);
        t.setText("对话历史");
        t.setTextSize(a.m.subtitleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i <= refs.length(); i++) {
            final boolean main = i == 0;
            final JSONObject o = main ? null : refs.optJSONObject(i - 1);
            final String wantLabel = main ? "" : (o == null ? "" : o.optString("label", ""));
            String label = main ? "问 AI 主对话"
                    : "引用《" + wantLabel + "》 · " + (o == null ? "" : o.optString("time", ""));
            boolean cur = main ? chatRefLabel.isEmpty() : wantLabel.equals(chatRefLabel);
            TextView b = new TextView(a);
            b.setText(label);
            b.setTextSize(a.m.subtitleSize - 1f);
            b.setTypeface(cur ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            b.setTextColor(cur ? a.C_PRIMARY : a.C_TEXT);
            b.setGravity(Gravity.CENTER);
            b.setSingleLine(true);
            b.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            b.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(9));
            b.setBackgroundDrawable(a.pill(a.C_PILL));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    if (dh[0] != null) { try { dh[0].dismiss(); } catch (Throwable ignored) { } }
                    chatMsgs.clear();
                    if (main) {
                        chatRefLabel = "";
                        refCtx = null;
                        a.aiPendingContext = null;
                        loadChatHistory();
                    } else if (o != null) {
                        chatRefLabel = wantLabel;
                        refCtx = o.optJSONObject("ctx");
                        a.aiPendingContext = refCtx;
                        JSONArray mj = o.optJSONArray("msgs");
                        if (mj != null) for (int k = 0; k < mj.length(); k++) {
                            JSONObject mo = mj.optJSONObject(k);
                            if (mo == null) continue;
                            ChatMsg m = new ChatMsg(mo.optString("r", "user"));
                            m.content = mo.optString("c", "");
                            m.reasoning = mo.optString("t", "");
                            m.folded = mo.optBoolean("f", false);
                            m.truncated = mo.optBoolean("x", false);
                            if (mo.has("e")) m.err = mo.optString("e", null);
                            m.refLabel = mo.optString("rl", "");
                            m.apiText = mo.optString("ap", "");
                            chatMsgs.add(m);
                        }
                    }
                    renderAiChat();
                }
            });
            LinearLayout.LayoutParams lp = a.wrap();
            lp.bottomMargin = a.dp(4);
            list.addView(b, lp);
        }
        box.addView(list, a.wrap());

        TextView no = new TextView(a);
        no.setText("取消");
        no.setTextSize(a.m.subtitleSize - 1f);
        no.setGravity(Gravity.CENTER);
        no.setTextColor(a.C_SUB);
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

        android.app.AlertDialog d = new android.app.AlertDialog.Builder(a).setView(sc).create();
        dh[0] = d;
        a.tuneDialogWindow(d);   // 必须在 show() 之前：show 后窗口已按不透明格式建好，滚动会留影
        d.show();
        a.sizeDialog(d, 0.9f);
    }

}
