package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * W4b：在线更新里“更新说明弹窗 + 下载进度卡片”的 UI。
 *
 * 网络、版本判断、下载、安装器仍留在 MainActivity；本类只负责弹窗与进度显示，
 * 方便后续把更新控制器继续拆小而不碰业务链路。
 */
final class UpdateUi {
    private final MainActivity a;
    private AlertDialog dialog;
    private FrameLayout progBox;
    private View progFill;
    private TextView progTitle, progDetail;
    private int progBarW;

    UpdateUi(MainActivity activity) { this.a = activity; }

    boolean isShowing() { return dialog != null && dialog.isShowing(); }

    void bringToFront() {
        if (progBox != null && progBox.getVisibility() == View.VISIBLE) progBox.bringToFront();
    }

void show(final String tag, final String notes, final String url, boolean silent) {
        final String ver = a.tagWithV(tag);
        // 选过「稍后」的版本，开机自动检查时不再打扰；手动检查仍然提示
        if (silent && ver.equals(a.prefs.getString("skip_version", ""))) return;
        if (a.updating) return;                                            // 正在下载就别再弹
        if (dialog != null && dialog.isShowing()) return;    // 已经弹着一个，不叠第二个
        dismiss();

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(13), a.dp(11), a.dp(13), a.dp(11));
        box.setBackgroundDrawable(a.pill(a.C_CARD));
        // 这里不能再给整块开软件层：层里的内容不会跟着内层 ScrollView 的滚动及时重画，
        // 滑起来就会留下上一帧的文字（残影）。改成滚动时整块重绘，见下面 sc 的监听。

        TextView t = new TextView(a);
        t.setText("发现新版本 " + ver);
        t.setTextSize(a.m.subtitleSize + 1f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(a.C_PRIMARY);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        TextView cur = new TextView(a);
        cur.setText("当前 v" + a.appVersion() + "（build " + a.appVersionCode() + "）");
        cur.setTextSize(a.m.subtitleSize - 2f);
        cur.setTextColor(a.C_SUB);
        cur.setGravity(Gravity.CENTER);
        cur.setPadding(0, a.dp(2), 0, a.dp(6));
        box.addView(cur, a.wrap());

        String desc = trimNotes(notes);
        if (desc.length() == 0) desc = "这次没有单独写说明，安装后可在「设置 → 关于 → 更新日志」里查看全部记录。";

        TextView head = new TextView(a);
        head.setText("更新内容");
        head.setGravity(Gravity.CENTER);
        head.setTextSize(a.m.subtitleSize - 1.5f);
        head.setTextColor(a.C_SUB);
        head.setPadding(a.dp(2), 0, a.dp(2), a.dp(2));
        box.addView(head, a.wrap());

        // 正文直接放进 box，整个弹窗一起滚——不再嵌内层滚动容器
        TextView body = new TextView(a);
        body.setText(desc);
        body.setTextSize(a.m.subtitleSize - 1f);
        body.setTextColor(a.C_TEXT);
        body.setLineSpacing(a.dp(2), 1.16f);
        body.setPadding(a.dp(2), 0, a.dp(2), a.dp(1));
        box.addView(body, a.wrap());

        TextView go = new TextView(a);
        go.setText("立即更新");
        go.setTextSize(a.m.backSize);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setTextColor(a.C_PRIMARY);
        go.setGravity(Gravity.CENTER);
        go.setPadding(a.dp(8), a.dp(10), a.dp(8), a.dp(10));
        go.setBackground(a.clickBg(0xFF14384A));
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                dismiss();
                a.prefs.edit().remove("skip_version").apply();
                a.startUpdate(url, tag);
            }
        });
        LinearLayout.LayoutParams glp = a.wrap();
        glp.topMargin = a.dp(9);
        box.addView(go, glp);

        TextView later = new TextView(a);
        later.setText("稍后");
        later.setTextSize(a.m.subtitleSize - 1f);
        later.setTextColor(a.C_SUB);
        later.setGravity(Gravity.CENTER);
        later.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(2));
        later.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                dismiss();
                a.prefs.edit().putString("skip_version", ver).apply();
            }
        });
        box.addView(later, a.wrap());

        TextView more = new TextView(a);
        more.setText("查看历次更新日志");
        more.setTextSize(a.m.subtitleSize - 2.5f);
        more.setTextColor(a.C_PRIMARY);
        more.setGravity(Gravity.CENTER);
        more.setPadding(a.dp(8), a.dp(2), a.dp(8), 0);
        more.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                dismiss();
                a.changelogBack = (a.screen == a.S_CHANGELOG) ? a.S_SETTINGS : a.screen;
                a.showScreen(a.S_CHANGELOG);
            }
        });
        box.addView(more, a.wrap());

        // 整个弹窗包进滚动容器：内容全显示，超屏就上下滑
        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box);

        dialog = new AlertDialog.Builder(a).setView(sc).create();
        dialog.setCancelable(true);
        // 窗口背景透明：弹窗以外完全不遮内容；像素格式也要带透明，否则滚动会留残影。
        a.tuneDialogWindow(dialog);
        a.sizeDialog(dialog, 0.9f);
        a.showDialog(dialog);
    }

void dismiss() {
        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
        } catch (Exception ignored) { }
        dialog = null;
    }

String trimNotes(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String raw : s.replace("\r\n", "\n").split("\n")) {
            String l = raw.trim();
            if (l.length() == 0) continue;
            if (l.startsWith("#")) l = l.replace("#", "").trim();
            if (l.startsWith("- ") || l.startsWith("* ") || l.startsWith("• ")) l = "· " + l.substring(2).trim();
            int cut = l.indexOf(" - ");
            if (cut > 0 && cut < 12 && l.charAt(0) == 'v') l = l.substring(cut + 3).trim();
            if (l.length() == 0) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(l);
        }
        return sb.toString();
    }

void progressShow(final String title, final String detail, final int percent) {
        a.postUi(new Runnable() {
            public void run() {
                if (a.root == null) return;
                if (progBox == null) buildProgressBox();
                progTitle.setText(title);
                progDetail.setText(detail);
                setProgFill(percent);
                progBox.setVisibility(View.VISIBLE);
            }
        });
    }

void progressHide() {
        a.postUi(new Runnable() {
            public void run() {
                if (progBox != null) progBox.setVisibility(View.GONE);
            }
        });
    }

void buildProgressBox() {
        progBarW = a.dp(140);
        progBox = new FrameLayout(a);
        progBox.setVisibility(View.GONE);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(14), a.dp(11), a.dp(14), a.dp(13));
        card.setBackgroundDrawable(a.pill(a.C_CARD));
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { }
        });

        progTitle = new TextView(a);
        progTitle.setTextSize(a.m.subtitleSize);
        progTitle.setTypeface(Typeface.DEFAULT_BOLD);
        progTitle.setTextColor(a.C_TEXT);
        progTitle.setGravity(Gravity.CENTER);
        card.addView(progTitle, a.wrap());

        progDetail = new TextView(a);
        progDetail.setTextSize(a.m.subtitleSize - 1.5f);
        progDetail.setTextColor(a.C_SUB);
        progDetail.setGravity(Gravity.CENTER);
        progDetail.setPadding(0, a.dp(3), 0, 0);
        card.addView(progDetail, a.wrap());

        FrameLayout bar = new FrameLayout(a);
        bar.setBackgroundDrawable(a.pill(a.C_PILL));
        progFill = new View(a);
        progFill.setBackgroundDrawable(a.pill(a.C_PRIMARY));
        bar.addView(progFill, new FrameLayout.LayoutParams(0, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(progBarW, a.dp(5));
        blp.topMargin = a.dp(9);
        card.addView(bar, blp);

        TextView cancelBtn = new TextView(a);
        cancelBtn.setText("取消");
        cancelBtn.setTextSize(a.m.subtitleSize - 1f);
        cancelBtn.setTextColor(a.C_SUB);
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding(a.dp(8), a.dp(7), a.dp(8), a.dp(2));
        cancelBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.downloadCancel = true;
                // 立即断开当前下载连接，让阻塞的读取马上抛异常退出，别再等超时
                if (a.activeCn != null) { try { a.activeCn.disconnect(); } catch (Exception ignored) { } }
                progressHide();
                a.toast("已取消更新");
            }
        });
        LinearLayout.LayoutParams cancelLp = a.wrap();
        cancelLp.topMargin = a.dp(5);
        card.addView(cancelBtn, cancelLp);

        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        progBox.addView(card, clp);
        a.root.addView(progBox, a.fp());
    }

void setProgFill(int percent) {
        if (progFill == null) return;
        int p = percent < 0 ? 0 : (percent > 100 ? 100 : percent);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) progFill.getLayoutParams();
        lp.width = progBarW * p / 100;
        progFill.setLayoutParams(lp);
    }
}
