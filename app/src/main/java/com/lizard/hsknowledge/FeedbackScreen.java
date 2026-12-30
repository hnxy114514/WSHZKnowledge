package com.lizard.hsknowledge;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * W4b：反馈页（反馈与建议）。
 *
 * 本类只负责页面构建、类型按钮/登录状态刷新；提交、Issue 列表、GitHub 登录仍由
 * MainActivity 的反馈业务方法处理，避免把网络链路一起搬进 UI 类。
 */
final class FeedbackScreen {
    private final MainActivity a;

    FeedbackScreen(MainActivity activity) { this.a = activity; }

    void build() {
        a.feedbackScroll = new OverScrollScrollView(a);
        a.feedbackScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.feedbackScroll);
        a.feedbackInner = new LinearLayout(a);
        a.feedbackInner.setOrientation(LinearLayout.VERTICAL);
        a.feedbackScroll.addView(a.feedbackInner);
        a.feedbackScreen.addView(a.feedbackScroll, a.lw());

        a.feedbackInner.addView(a.makeBack("‹ 返回设置", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.S_SETTINGS); }
        }), a.wrapM());

        TextView title = new TextView(a);
        title.setText("反馈与建议");
        title.setTextSize(a.m.titleSize);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(a.C_PRIMARY);
        title.setGravity(Gravity.CENTER);
        a.feedbackInner.addView(title, a.wrap());

        a.fbStatusTxt = new TextView(a);
        a.fbStatusTxt.setTextSize(a.m.subtitleSize - 1f);
        a.fbStatusTxt.setTextColor(a.C_PRIMARY);
        a.fbStatusTxt.setGravity(Gravity.CENTER);
        a.fbStatusTxt.setPadding(a.dp(6), a.dp(8), a.dp(6), a.dp(8));
        a.fbStatusTxt.setBackgroundDrawable(a.pill(a.C_PILL));
        a.fbStatusTxt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.ghToken == null) a.showScreen(a.S_PROFILE);
            }
        });
        LinearLayout.LayoutParams stLp = a.wrap();
        stLp.topMargin = a.dp(4);
        a.feedbackInner.addView(a.fbStatusTxt, stLp);

        a.feedbackInner.addView(a.sectionHeader("类型"), a.wrap());
        // 3 列排 2 行：2 列排 3 行的话最后一行会被屏幕下缘/圆弧裁掉，点不到
        final int fbCols = 3;
        for (int row = 0; row * fbCols < a.FB_TYPES.length; row++) {
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            int cols = Math.min(fbCols, a.FB_TYPES.length - row * fbCols);
            for (int col = 0; col < cols; col++) {
                final int idx = row * fbCols + col;
                TextView b = new TextView(a);
                b.setText(a.FB_TYPES[idx]);
                b.setTextSize(Math.max(9f, a.m.subtitleSize - 2f));
                b.setGravity(Gravity.CENTER);
                b.setPadding(a.dp(3), a.dp(9), a.dp(3), a.dp(9));
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.fbType = idx;
                        updateTypeButtons();
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (col > 0) lp.leftMargin = a.dp(3);
                if (col < cols - 1) lp.rightMargin = a.dp(3);
                line.addView(b, lp);
                a.fbTypeBtns[idx] = b;
            }
            LinearLayout.LayoutParams llp = a.wrap();
            llp.bottomMargin = a.dp(4);
            a.feedbackInner.addView(line, llp);
        }

        // 类型说明：跟着当前选中的类型变，用户不用猜哪个合适
        a.fbTypeHint = new TextView(a);
        a.fbTypeHint.setTextSize(Math.max(9f, a.m.subtitleSize - 2f));
        a.fbTypeHint.setTextColor(a.C_SUB);
        a.fbTypeHint.setGravity(Gravity.CENTER);
        a.fbTypeHint.setPadding(a.dp(6), a.dp(4), a.dp(6), a.dp(6));
        LinearLayout.LayoutParams thp = a.wrap();
        thp.bottomMargin = a.dp(2);
        a.feedbackInner.addView(a.fbTypeHint, thp);

        a.feedbackInner.addView(a.sectionHeader("描述"), a.wrap());
        a.fbDesc = new EditText(a);
        a.fbDesc.setHint("哪一节、哪句话有问题，或想要什么功能…");
        a.fbDesc.setTextSize(a.m.subtitleSize - 1f);
        a.fbDesc.setTextColor(Color.WHITE);
        a.fbDesc.setHintTextColor(a.C_SUB);
        a.fbDesc.setBackgroundDrawable(a.pill(a.C_PILL));
        a.fbDesc.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        a.fbDesc.setMinLines(3);
        a.fbDesc.setGravity(Gravity.TOP | Gravity.START);
        a.fbDesc.setText(a.fbDraft);
        a.fbDesc.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { a.fbDraft = s.toString(); }
        });
        a.feedbackInner.addView(a.fbDesc, a.wrap());

        // 附带日志开关：只在日志开启时可开，方便排查闪退类问题
        final TextView attachBtn = new TextView(a);
        attachBtn.setText("附带日志（当前：关）");
        attachBtn.setTextSize(a.m.backSize);
        attachBtn.setTextColor(a.logEnabled ? a.C_PRIMARY : a.C_SUB);
        attachBtn.setGravity(Gravity.CENTER);
        attachBtn.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
        attachBtn.setBackgroundDrawable(a.pill(a.logEnabled && a.fbAttachLog ? 0xFF14384A : a.C_PILL));
        attachBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (!a.logEnabled) {
                    a.toast("请先在「设置 → 记录日志」里开启日志");
                    return;
                }
                a.fbAttachLog = !a.fbAttachLog;
                attachBtn.setText("附带日志（当前：" + (a.fbAttachLog ? "开" : "关") + "）");
                attachBtn.setBackgroundDrawable(a.pill(a.fbAttachLog ? 0xFF14384A : a.C_PILL));
            }
        });
        LinearLayout.LayoutParams atLp = a.wrap();
        atLp.topMargin = a.dp(8);
        atLp.bottomMargin = a.dp(6);
        a.feedbackInner.addView(attachBtn, atLp);

        TextView diag = new TextView(a);
        diag.setText("自动附带：版本 " + a.appVersion() + "（" + a.appVersionCode() + "）· " + Build.MODEL
                + " · Android " + Build.VERSION.RELEASE + " · " + (a.m.round ? "圆屏" : "方屏"));
        diag.setTextSize(a.m.subtitleSize - 2.5f);
        diag.setTextColor(a.C_SUB);
        diag.setGravity(Gravity.CENTER);
        diag.setPadding(a.dp(4), a.dp(5), a.dp(4), a.dp(8));
        a.feedbackInner.addView(diag, a.wrap());

        TextView note = new TextView(a);
        note.setText("提交后会以你的 GitHub 账号在该仓库公开建一条 Issue，别人也能看到。");
        note.setGravity(Gravity.CENTER);
        note.setTextSize(a.m.subtitleSize - 2.5f);
        note.setTextColor(a.C_SUB);
        note.setPadding(a.dp(4), 0, a.dp(4), a.dp(8));
        a.feedbackInner.addView(note, a.wrap());

        a.fbSubmitBtn = a.fbActionBtn("提交反馈", "ic_feedback", a.C_PRIMARY, 0xFF14384A);
        a.fbSubmitBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.submitFeedback();
            }
        });
        a.feedbackInner.addView(a.fbSubmitBtn, a.wrap());

        TextView mineBtn = a.fbActionBtn("我的反馈记录", "ic_assignment", a.C_PRIMARY, a.C_PILL);
        mineBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.ghToken == null) {
                    a.toast("请先在个人主页登录 GitHub");
                    a.showScreen(a.S_PROFILE);
                    return;
                }
                a.mineAllMode = false;
                if (a.mineHeader != null) a.mineHeader.setText("‹ 返回反馈");
                a.showScreen(a.S_MYFEEDBACK);
                a.loadMyIssues();
            }
        });
        LinearLayout.LayoutParams mlp = a.wrap();
        mlp.topMargin = a.dp(8);
        a.feedbackInner.addView(mineBtn, mlp);

        // 仅项目所有者（@hnxy114514）可见：查看仓库里所有人的反馈（含已/未处理）
        a.fbAllBtn = a.fbActionBtn("查看全部反馈", "ic_person", 0xFF4FC3F7, 0xFF10222B);
        a.fbAllBtn.setVisibility(View.GONE);
        a.fbAllBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (a.ghToken == null) {
                    a.toast("请先在个人主页登录 GitHub");
                    a.showScreen(a.S_PROFILE);
                    return;
                }
                a.mineAllMode = true;
                if (a.mineHeader != null) a.mineHeader.setText("‹ 全部反馈");
                a.showScreen(a.S_MYFEEDBACK);
                a.loadMyIssues();
            }
        });
        LinearLayout.LayoutParams allLp = a.wrap();
        allLp.topMargin = a.dp(6);
        a.feedbackInner.addView(a.fbAllBtn, allLp);
        a.padInner(a.feedbackInner);
    }

    void updateUi() {
        if (a.fbStatusTxt == null) return;
        if (a.ghToken == null) {
            a.fbStatusTxt.setText("未登录 GitHub · 点这里去登录");
            a.fbStatusTxt.setTextColor(a.C_PRIMARY);
        } else {
            a.fbStatusTxt.setText("已登录 " + (a.ghLogin != null ? "@" + a.ghLogin : "GitHub"));
            a.fbStatusTxt.setTextColor(a.C_SUB);
        }
        if (a.fbAllBtn != null) a.fbAllBtn.setVisibility(isAdmin() ? View.VISIBLE : View.GONE);
        updateTypeButtons();
    }

    void updateTypeButtons() {
        for (int i = 0; i < a.fbTypeBtns.length; i++) {
            TextView b = a.fbTypeBtns[i];
            if (b == null) continue;
            boolean on = (i == a.fbType);
            b.setTextColor(on ? a.C_PRIMARY : a.C_SUB);
            b.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            b.setBackgroundDrawable(a.pill(on ? 0xFF14384A : a.C_PILL));
        }
        // 说明行跟着当前选中的类型变，用户不用猜哪个合适
        if (a.fbTypeHint != null && a.fbType >= 0 && a.fbType < a.FB_TYPE_HINTS.length) {
            a.fbTypeHint.setText(a.FB_TYPE_HINTS[a.fbType]);
        }
    }

    boolean isAdmin() {
        return "hnxy114514".equalsIgnoreCase(a.ghLogin);
    }
}
