package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 背单词 · 云端同步页。持有 MainActivity，UI 与同步动作都走 a.* 访问宿主。 */
final class WordSyncScreen {
    final MainActivity a;

    WordSyncScreen(MainActivity a) {
        this.a = a;
    }

    void build() {
        a.wordSyncScroll = new OverScrollScrollView(a);
        a.wordSyncScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordSyncScroll);

        a.wordSyncInner = new LinearLayout(a);
        a.wordSyncInner.setOrientation(LinearLayout.VERTICAL);
        a.wordSyncScroll.addView(a.wordSyncInner, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        a.wordSyncScreen.addView(a.wordSyncScroll, a.lw());
        render();
    }

    void render() {
        a.wordSyncInner.removeAllViews();
        a.wordSyncInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.wordSyncBack); }
        }), a.wrapM());

        a.wordSyncInner.addView(a.sectionHeader("云端同步"), a.wrap());

        final boolean bound = WordCloud.bound(a);
        a.wordSyncInner.addView(a.valueRow("账号", WordCloud.accountLabel(a),
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        showCloudBindDialog();
                    }
                }), a.wrapGap(5));

        a.wordSyncInner.addView(a.grayTip("已学 " + WordCloud.progressTotal(a, a.dictDir())
                + " 词 · 打卡 " + a.checkinStreak() + " 天；同步按每本词书各自比较，多的那本为准。"), a.wrap());

        if (!bound) {
            TextView bind = a.wordBtn("绑定坚果云账号", true);
            bind.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    showCloudBindDialog();
                }
            });
            a.wordSyncInner.addView(bind, a.wrapGap(6));

            // 只有没绑定的人需要看这个；绑定后整段不出现
            a.wordSyncInner.addView(a.sectionHeader("怎么拿应用密码"), a.wrap());
            a.wordSyncInner.addView(a.grayTip(
                    "1. 登录或注册坚果云账号\n"
                    + "2. 用浏览器打开网页，切到「电脑版」\n"
                    + "3. 点右上角头像 → 账户信息\n"
                    + "4. 点「安全选项」\n"
                    + "5. 往下滑，找到「第三方应用管理」\n"
                    + "6. 创建一个应用密码，复制那串密码"), a.wrap());
        } else {
            TextView unbind = a.wordBtn("解除绑定", false);
            unbind.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    WordCloud.unbind(a);
                    a.toast("已解除绑定");
                    render();
                }
            });
            a.wordSyncInner.addView(unbind, a.wrapGap(6));
        }

        a.wordSyncInner.addView(a.grayTip("同步内容：每本词书的进度，加上「背到第几轮、第几个、"
                + "重来池里有哪些词」，换设备才能接着背。"), a.wrap());

        TextView sync = a.wordBtn("立即同步", true);
        if (!bound) {
            // 没绑定时置灰，且不挂点击
            sync.setTextColor(0xFF4A4A4A);
            sync.setTypeface(Typeface.DEFAULT);
            sync.setBackground(a.pill(0xFF141414));
        } else {
            sync.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    doCloudSync();
                }
            });
        }
        a.wordSyncInner.addView(sync, a.wrapGap(6));

        String last = WordCloud.lastSync(a);
        String res = WordCloud.lastResult(a);
        a.wordSyncInner.addView(a.grayTip("上次同步：" + (last.length() == 0 ? "还没有" : last)
                + (res.length() == 0 ? "" : " · " + res)), a.wrap());

        a.padInner(a.wordSyncInner);

        // 进页面就自动同步一次，用户基本不用点「立即同步」
        if (bound && !a.syncAutoDone && !a.cloudSyncing) {
            a.syncAutoDone = true;
            doCloudSync(true);
        }
    }

    void doCloudSync() { doCloudSync(false); }

    /** silent=true 是进页面时自动跑的那次：不弹进度框、不弹提示，只刷新状态。 */
    void doCloudSync(final boolean silent) {
        if (!WordCloud.bound(a)) {
            if (!silent) a.toast("先绑定坚果云");
            return;
        }
        if (a.cloudSyncing) return;
        a.cloudSyncing = true;
        if (!silent) a.progressShow("正在同步…", "连接坚果云", -1);
        final String session = a.buildSessionJson();
        new Thread(new Runnable() {
            public void run() {
                final String err = WordCloud.sync(a, a.dictDir(), session);
                final String pulled = WordCloud.takePulled();
                final int pulledBooks = WordCloud.takePulledCount();
                final boolean pulledToday = WordCloud.takeTodayChanged();
                final boolean pulledRhythm = WordCloud.takeRhythmChanged();
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        a.cloudSyncing = false;
                        if (!silent) a.progressHide();
                        if (err != null) {
                            // 拉了一半失败：已经落盘的部分也要生效，否则用户接着背会用旧内存整本覆盖
                            if (pulledBooks > 0) {
                                a.reloadCurBookProgress();
                                a.wordIdxReady = false;
                                if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                            }
                            if (!silent) a.toast(err);
                        } else if (pulled != null || pulledBooks > 0 || pulledToday || pulledRhythm) {
                            a.reloadCurBookProgress();
                            if (pulled != null) a.applySession(pulled);
                            a.wordDailyNew = a.prefs.getInt("word_daily_new", 10);
                            a.wordDailyReview = a.prefs.getInt("word_daily_review", 50);
                            if (!silent) a.toast(pulled != null || pulledBooks > 0
                                    ? "已从云端拉取，点「开始背单词」接着背"
                                    : "已同步云端的今日记录");
                            if (a.screen == MainActivity.S_WORD_HOME) a.renderWordHome();
                            else if (a.screen == MainActivity.S_WORD_VOCAB) a.renderWordVocab();
                            else if (a.screen == MainActivity.S_WORD_SETTINGS) a.renderWordSettings();
                        } else if (!silent) {
                            a.toast("已同步");
                        }
                        render();
                    }
                });
            }
        }).start();
    }

    /** 绑定：先在后台验证账号（建目录），通过才保存。 */
    void doBind(final String email, final String pass, final String folder) {
        a.progressShow("正在连接坚果云…", "验证账号", -1);
        new Thread(new Runnable() {
            public void run() {
                final String err = WordCloud.bind(a, email, pass, folder);
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        a.progressHide();
                        if (err != null) {
                            a.toast(err);
                            return;
                        }
                        a.toast("绑定成功");
                        render();
                    }
                });
            }
        }).start();
    }

    /** 绑定对话框：两个输入框 + 一行说明，样式跟更新弹窗一致。 */
    void showCloudBindDialog() {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(13), a.dp(11), a.dp(13), a.dp(11));
        box.setBackgroundDrawable(a.pill(MainActivity.C_CARD));

        TextView t = new TextView(a);
        t.setText("绑定坚果云");
        t.setTextSize(a.m.subtitleSize + 1f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(MainActivity.C_PRIMARY);
        t.setGravity(Gravity.CENTER);
        box.addView(t, a.wrap());

        TextView tip = new TextView(a);
        tip.setText("应用密码要在坚果云那边生成——这是它的安全限制，第三方应用没法代你创建。"
                + "手机端最快：坚果云 App → 设置 → 第三方应用管理 → 添加应用密码。"
                + "文件夹填你在坚果云里已有的一个，默认「" + WordCloud.DEFAULT_FOLDER + "」。");
        tip.setTextSize(a.m.subtitleSize - 2.5f);
        tip.setTextColor(MainActivity.C_SUB);
        tip.setPadding(a.dp(2), a.dp(4), a.dp(2), a.dp(6));
        box.addView(tip, a.wrap());

        TextView open = new TextView(a);
        open.setText("打开坚果云生成密码");
        open.setTextSize(a.m.subtitleSize - 1f);
        open.setTextColor(MainActivity.C_PRIMARY);
        open.setGravity(Gravity.CENTER);
        open.setPadding(a.dp(8), a.dp(7), a.dp(8), a.dp(7));
        open.setBackground(a.clickBg(MainActivity.C_PILL));
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                try {
                    a.startActivity(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://www.jianguoyun.com/d/account")));
                } catch (Exception e) {
                    a.toast("这台设备没有可用的浏览器");
                }
            }
        });
        box.addView(open, a.wrapGap(5));

        final EditText email = makeCloudInput("坚果云邮箱", false);
        email.setText(WordCloud.account(a));
        box.addView(email, a.wrapGap(5));

        final EditText pass = makeCloudInput("应用密码", true);
        box.addView(pass, a.wrapGap(5));

        // 坚果云根目录不能直接放文件，必须指定一个已存在的文件夹
        final EditText folder = makeCloudInput("云端文件夹", false);
        folder.setText(WordCloud.folder(a));
        box.addView(folder, a.wrapGap(5));

        final AlertDialog[] holder = new AlertDialog[1];

        TextView ok = new TextView(a);
        ok.setText("绑定");
        ok.setTextSize(a.m.backSize);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        ok.setTextColor(MainActivity.C_PRIMARY);
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(a.dp(8), a.dp(10), a.dp(8), a.dp(10));
        ok.setBackground(a.clickBg(0xFF14384A));
        ok.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                String e = email.getText().toString().trim();
                String p = pass.getText().toString().trim();
                if (e.length() == 0 || p.length() == 0) {
                    a.toast("邮箱和应用密码都要填");
                    return;
                }
                if (holder[0] != null) holder[0].dismiss();
                doBind(e, p, folder.getText().toString().trim());
            }
        });
        box.addView(ok, a.wrapGap(7));

        TextView cancel = new TextView(a);
        cancel.setText("取消");
        cancel.setTextSize(a.m.subtitleSize - 1f);
        cancel.setTextColor(MainActivity.C_SUB);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(2));
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (holder[0] != null) holder[0].dismiss();
            }
        });
        box.addView(cancel, a.wrap());

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box);

        AlertDialog d = new AlertDialog.Builder(a).setView(sc).create();
        d.setCancelable(true);
        a.tuneDialogWindow(d);
        a.sizeDialog(d, 0.9f);
        holder[0] = d;
        d.show();
    }

    private EditText makeCloudInput(String hint, boolean password) {
        EditText et = new EditText(a);
        et.setHint(hint);
        et.setTextSize(a.m.subtitleSize - 1f);
        et.setTextColor(MainActivity.C_TEXT);
        et.setHintTextColor(0xFF666666);
        et.setSingleLine(true);
        et.setPadding(a.dp(9), a.dp(7), a.dp(9), a.dp(7));
        et.setBackground(a.pill(0xFF1A1A1A));
        if (password) {
            et.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        }
        return et;
    }
}
