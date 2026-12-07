package com.lizard.hsknowledge;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;

/**
 * 「关于」页：版本卡、作者卡（头像/简介/链接）、分享卡（链接 + 二维码）、
 * 用户协议/隐私政策入口、更新日志、感谢名单。
 *
 * 感谢名单的加载仍在 MainActivity.loadThanks()（网络 + 缓存兜底），这里只负责建容器。
 */
final class AboutScreen {
    private final MainActivity a;

    AboutScreen(MainActivity a) { this.a = a; }

    void build() {
        final MainActivity A = a;
        A.aboutScroll = new OverScrollScrollView(A);
        A.aboutScroll.setVerticalScrollBarEnabled(false);
        A.roundPadScroll(A.aboutScroll);
        A.aboutInner = new LinearLayout(A);
        A.aboutInner.setOrientation(LinearLayout.VERTICAL);
        A.aboutScroll.addView(A.aboutInner);
        A.aboutScreen.addView(A.aboutScroll, A.lw());

        A.aboutInner.addView(A.makeBack("‹ 返回设置", new View.OnClickListener() {
            public void onClick(View v) { A.goBack(MainActivity.S_SETTINGS); }
        }), A.wrapM());

        A.aboutInner.addView(title("关于"), A.wrap());
        A.aboutInner.addView(sub(AboutInfo.intro()), A.wrap());

        // 版本卡
        A.aboutInfo = new TextView(A);
        A.aboutInfo.setTextSize(A.m.subtitleSize - 1f);
        A.aboutInfo.setTextColor(MainActivity.C_SUB);
        A.aboutInfo.setGravity(Gravity.CENTER);
        A.aboutInfo.setPadding(A.dp(8), A.dp(9), A.dp(8), A.dp(9));
        A.aboutInfo.setBackgroundDrawable(A.pill(MainActivity.C_PILL));
        LinearLayout.LayoutParams ilp = A.wrap();
        ilp.topMargin = A.dp(6);
        A.aboutInner.addView(A.aboutInfo, ilp);
        A.refreshAboutInfo();

        // 作者卡
        A.aboutInner.addView(section("作者"), A.wrap());
        LinearLayout author = card();
        LinearLayout top = new LinearLayout(A);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        final ImageView avatar = new ImageView(A);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setVisibility(View.GONE);
        final TextView letter = new TextView(A);
        letter.setText("蜥");
        letter.setTextSize(A.m.titleSize);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setTextColor(MainActivity.C_TEXT);
        letter.setGravity(Gravity.CENTER);
        letter.setBackgroundDrawable(circle(MainActivity.C_PILL));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(A.dp(52), A.dp(52));
        top.addView(letter, alp);
        top.addView(avatar, new LinearLayout.LayoutParams(A.dp(52), A.dp(52)));
        // 头像盖在「蜥」上：加载成功才显示，失败就保留字。
        avatar.setVisibility(View.GONE);

        LinearLayout nameBox = new LinearLayout(A);
        nameBox.setOrientation(LinearLayout.VERTICAL);
        nameBox.setPadding(A.dp(9), 0, 0, 0);
        TextView nm = new TextView(A);
        nm.setText(AboutInfo.AUTHOR);
        nm.setTextSize(A.m.subtitleSize);
        nm.setTypeface(Typeface.DEFAULT_BOLD);
        nm.setTextColor(MainActivity.C_TEXT);
        nameBox.addView(nm, A.wrap());
        TextView ds = new TextView(A);
        ds.setText(AboutInfo.DESC);
        ds.setTextSize(A.m.subtitleSize - 2f);
        ds.setTextColor(MainActivity.C_SUB);
        ds.setLineSpacing(A.dp(1), 1.1f);
        nameBox.addView(ds, A.wrap());
        top.addView(nameBox, A.wrap());
        author.addView(top, A.wrap());

        for (String[] lk : AboutInfo.links()) {
            final String url = lk[1];
            TextView row = new TextView(A);
            row.setText(lk[0] + "  " + lk[1]);
            row.setTextSize(A.m.subtitleSize - 2f);
            row.setTextColor(MainActivity.C_PRIMARY);
            row.setPadding(0, A.dp(6), 0, A.dp(2));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openLink(url); }
            });
            author.addView(row, A.wrap());
        }
        A.aboutInner.addView(author, margin(A.dp(6)));
        loadAvatar(avatar, letter);

        // 分享卡
        A.aboutInner.addView(section("分享给同学"), A.wrap());
        LinearLayout share = card();
        TextView link = new TextView(A);
        link.setText(AboutInfo.RELEASE_URL);
        link.setTextSize(A.m.subtitleSize - 3f);
        link.setTextColor(MainActivity.C_SUB);
        link.setSingleLine(true);
        link.setEllipsize(TextUtils.TruncateAt.END);
        share.addView(link, A.wrap());
        TextView copy = btn("复制链接", MainActivity.C_PRIMARY);
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                A.vibrate();
                ClipboardManager cm = (ClipboardManager) A.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("link", AboutInfo.RELEASE_URL));
                A.toast("链接已复制，发给同学就能打开");
            }
        });
        LinearLayout.LayoutParams clp = A.wrap();
        clp.topMargin = A.dp(7);
        share.addView(copy, clp);

        final ImageView qr = new ImageView(A);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(A.dp(150), A.dp(150));
        qlp.gravity = Gravity.CENTER;
        qlp.topMargin = A.dp(9);
        share.addView(qr, qlp);
        final TextView qrHint = sub("二维码需要联网生成，可以先复制链接");
        qrHint.setVisibility(View.GONE);
        share.addView(qrHint, A.wrap());
        loadQr(qr, qrHint);
        A.aboutInner.addView(share, margin(A.dp(6)));

        // 协议入口
        A.aboutInner.addView(section("协议"), A.wrap());
        LinearLayout legal = new LinearLayout(A);
        legal.setOrientation(LinearLayout.HORIZONTAL);
        TextView ua = btn("用户协议", MainActivity.C_PILL);
        ua.setTextColor(MainActivity.C_TEXT);
        ua.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { A.showLegalTextDialog("用户协议", "user"); }
        });
        TextView pp = btn("隐私政策", MainActivity.C_PILL);
        pp.setTextColor(MainActivity.C_TEXT);
        pp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { A.showLegalTextDialog("隐私政策", "privacy"); }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = A.dp(6);
        legal.addView(ua, lp1);
        legal.addView(pp, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        A.aboutInner.addView(legal, margin(A.dp(6)));

        // 更新日志
        TextView logEntry = new TextView(A);
        logEntry.setText("更新日志");
        logEntry.setTextSize(A.m.backSize);
        logEntry.setTextColor(MainActivity.C_PRIMARY);
        logEntry.setGravity(Gravity.CENTER);
        logEntry.setPadding(A.dp(10), A.dp(10), A.dp(10), A.dp(10));
        logEntry.setBackground(A.clickBg(MainActivity.C_PILL));
        A.applyIcon(logEntry, "ic_history", MainActivity.C_PRIMARY, 15);
        logEntry.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                A.vibrate();
                A.changelogBack = MainActivity.S_ABOUT;
                A.showScreen(MainActivity.S_CHANGELOG);
            }
        });
        LinearLayout.LayoutParams llp = A.wrap();
        llp.topMargin = A.dp(6);
        A.aboutInner.addView(logEntry, llp);

        // 感谢名单（容器 + 旧逻辑 loadThanks 回填）
        A.aboutInner.addView(section("感谢名单"), A.wrap());
        TextView dictNote = new TextView(A);
        dictNote.setText("单词词库来自公开英语词表项目（有道背单词整理版），仅供个人学习使用。"
                + "若相关词条侵犯了您的权益，请联系 " + AboutInfo.EMAIL + "，核实后会立即移除。");
        dictNote.setTextSize(A.m.subtitleSize - 3f);
        dictNote.setTextColor(0xFF6A6A6A);
        dictNote.setPadding(A.dp(6), 0, A.dp(6), A.dp(6));
        dictNote.setLineSpacing(A.dp(1), 1.15f);
        A.aboutInner.addView(dictNote, A.wrap());
        TextView tip = new TextView(A);
        tip.setText("以下朋友提交的反馈被采纳，特此致谢（按采纳数量排序）");
        tip.setGravity(Gravity.CENTER);
        tip.setTextSize(A.m.subtitleSize - 2f);
        tip.setTextColor(MainActivity.C_SUB);
        tip.setPadding(A.dp(4), A.dp(2), A.dp(4), A.dp(4));
        A.aboutInner.addView(tip, A.wrap());

        A.thanksLoading = new LinearLayout(A);
        A.thanksLoading.setOrientation(LinearLayout.HORIZONTAL);
        A.thanksLoading.setGravity(Gravity.CENTER);
        A.thanksLoading.setPadding(A.dp(4), A.dp(10), A.dp(4), A.dp(10));
        android.widget.ProgressBar spin = new android.widget.ProgressBar(A);
        try {
            spin.getIndeterminateDrawable().setColorFilter(MainActivity.C_PRIMARY,
                    android.graphics.PorterDuff.Mode.SRC_IN);
        } catch (Exception ignored) { }
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(A.dp(18), A.dp(18));
        slp.rightMargin = A.dp(8);
        A.thanksLoading.addView(spin, slp);
        A.thanksLoadTxt = new TextView(A);
        A.thanksLoadTxt.setText("正在加载名单…");
        A.thanksLoadTxt.setTextSize(A.m.subtitleSize - 1f);
        A.thanksLoadTxt.setTextColor(MainActivity.C_SUB);
        A.thanksLoadTxt.setSingleLine(true);
        A.thanksLoadTxt.setEllipsize(TextUtils.TruncateAt.END);
        A.thanksLoading.addView(A.thanksLoadTxt, A.wrap());
        A.thanksLoading.setVisibility(View.GONE);
        A.aboutInner.addView(A.thanksLoading, A.wrap());

        A.thanksState = new TextView(A);
        A.thanksState.setTextSize(A.m.subtitleSize - 1f);
        A.thanksState.setTextColor(MainActivity.C_SUB);
        A.thanksState.setGravity(Gravity.CENTER);
        A.thanksState.setPadding(A.dp(6), A.dp(9), A.dp(6), A.dp(9));
        A.thanksState.setVisibility(View.GONE);
        A.thanksState.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                A.vibrate();
                A.loadThanks();
            }
        });
        A.aboutInner.addView(A.thanksState, A.wrap());

        A.thanksBox = new LinearLayout(A);
        A.thanksBox.setOrientation(LinearLayout.VERTICAL);
        A.aboutInner.addView(A.thanksBox, A.wrap());
        A.padInner(A.aboutInner);
    }

    // ---------- 头像 ----------

    private void loadAvatar(final ImageView iv, final TextView letter) {
        File cache = new File(a.getFilesDir(), "author_avatar.png");
        Bitmap bm = null;
        if (cache.exists() && cache.length() > 1000) {
            bm = BitmapFactory.decodeFile(cache.getAbsolutePath());
        }
        if (bm != null) {
            iv.setImageBitmap(round(bm, a.dp(52)));
            iv.setVisibility(View.VISIBLE);
            letter.setVisibility(View.GONE);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] b = a.httpGetBytesQuiet(AboutInfo.AVATAR_URL);
                    if (b == null || b.length < 500) return;
                    final Bitmap src = BitmapFactory.decodeByteArray(b, 0, b.length);
                    if (src == null) return;
                    File cache = new File(a.getFilesDir(), "author_avatar.png");
                    try {
                        FileOutputStream fos = new FileOutputStream(cache);
                        src.compress(Bitmap.CompressFormat.PNG, 100, fos);
                        fos.close();
                    } catch (Exception ignored) { }
                    final Bitmap r = round(src, a.dp(52));
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            iv.setImageBitmap(r);
                            iv.setVisibility(View.VISIBLE);
                            letter.setVisibility(View.GONE);
                        }
                    });
                } catch (Throwable ignored) { }
            }
        }).start();
    }

    private static Bitmap round(Bitmap src, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        return out;
    }

    // ---------- 二维码 ----------

    private void loadQr(final ImageView iv, final TextView hint) {
        File cache = new File(a.getFilesDir(), "share_qr.png");
        if (cache.exists() && cache.length() > 1000) {
            Bitmap bm = BitmapFactory.decodeFile(cache.getAbsolutePath());
            if (bm != null) { iv.setImageBitmap(bm); return; }
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] b = a.httpGetBytesQuiet(AboutInfo.QR_URL);
                    if (b == null || b.length < 200) {
                        a.runOnUiThread(new Runnable() {
                            public void run() {
                                hint.setText("二维码需要联网生成，可以先复制链接");
                                hint.setVisibility(View.VISIBLE);
                            }
                        });
                        return;
                    }
                    final Bitmap src = BitmapFactory.decodeByteArray(b, 0, b.length);
                    if (src == null) return;
                    File cache = new File(a.getFilesDir(), "share_qr.png");
                    try {
                        FileOutputStream fos = new FileOutputStream(cache);
                        src.compress(Bitmap.CompressFormat.PNG, 100, fos);
                        fos.close();
                    } catch (Exception ignored) { }
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            iv.setImageBitmap(src);
                            hint.setVisibility(View.GONE);
                        }
                    });
                } catch (Throwable t) {
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            hint.setText("二维码需要联网生成，可以先复制链接");
                            hint.setVisibility(View.VISIBLE);
                        }
                    });
                }
            }
        }).start();
    }

    // ---------- 链接 ----------

    private void openLink(String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            a.toast("打不开链接：" + url);
        }
    }

    // ---------- 小工具 ----------

    private TextView title(String s) {
        TextView tv = new TextView(a);
        tv.setText(s);
        tv.setTextSize(a.m.titleSize);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(MainActivity.C_PRIMARY);
        tv.setGravity(Gravity.CENTER);
        return tv;
    }

    private TextView sub(String s) {
        TextView tv = new TextView(a);
        tv.setText(s);
        tv.setTextSize(a.m.subtitleSize - 2f);
        tv.setTextColor(MainActivity.C_SUB);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(a.dp(4), a.dp(2), a.dp(4), a.dp(2));
        return tv;
    }

    private TextView section(String s) {
        TextView tv = new TextView(a);
        tv.setText(s);
        tv.setTextSize(a.m.subtitleSize - 1f);
        tv.setTextColor(MainActivity.C_SUB);
        tv.setPadding(a.dp(6), a.dp(10), a.dp(6), a.dp(3));
        return tv;
    }

    private TextView btn(String s, int color) {
        TextView tv = new TextView(a);
        tv.setText(s);
        tv.setTextSize(a.m.subtitleSize - 1f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(color == MainActivity.C_PILL ? MainActivity.C_TEXT : 0xFF0B1A14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
        tv.setBackgroundDrawable(a.pill(color));
        return tv;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9));
        box.setBackgroundDrawable(a.pill(MainActivity.C_CARD));
        return box;
    }

    private LinearLayout.LayoutParams margin(int top) {
        LinearLayout.LayoutParams p = a.wrap();
        p.topMargin = top;
        return p;
    }

    private android.graphics.drawable.Drawable circle(int color) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }
}
