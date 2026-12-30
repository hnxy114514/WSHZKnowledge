package com.lizard.hsknowledge;

import android.view.View;

/** W4b：设置页（设置 → 设置主页）。只负责这一页的控件与入口，业务动作仍回 MainActivity。 */
final class SettingsScreen {
    private final MainActivity a;

    SettingsScreen(MainActivity activity) {
        this.a = activity;
    }

    void render() {
        // 原地重绘（切开关、清缓存）时保住滚动位置：以前末尾无条件 a.scrollToTop，
        // 点一次开关就被弹回最上面，得重新往下滑回原来那块。
        int keepY = (a.settingsInner.getChildCount() > 0) ? a.settingsScroll.getScrollY() : -1;
        a.settingsInner.removeAllViews();
        if (a.overDist() > 0) a.settingsInner.addView(a.makeScrollSpacer());
        a.settingsInner.addView(a.settingsBackBtn, a.wrapM());

        // 分组按「用户在找什么」来分。以前「背单词设置」挂到「问 AI」标题下面、
        // 「个人主页」和「首页科目排序」混在「其他」里，找东西只能靠记位置。
        a.settingsInner.addView(a.sectionHeader("显示"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("显示调节", "ic_settings", MainActivity.C_PRIMARY, true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.tuningFirstRun = false;
                        a.showScreen(MainActivity.S_DISPLAY);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("调整字号和整体缩放。", false), a.wrap());
        a.settingsInner.addView(a.toggleRow("震动反馈", a.haptic, new View.OnClickListener() {
            public void onClick(View v) {
                a.haptic = !a.haptic;
                a.prefs.edit().putBoolean("a.haptic", a.haptic).apply();
                // 打开的那一刻震一下（说明已经生效）；关掉时不震
                if (a.haptic) a.vibrate();
                render();
            }
        }, false), a.wrap());
        a.settingsInner.addView(a.settingsHint("点击时轻微震动。", true), a.wrap());
        a.settingsInner.addView(a.toggleRow("右滑返回", a.swipeBack, new View.OnClickListener() {
            public void onClick(View v) {
                a.swipeBack = !a.swipeBack;
                a.prefs.edit().putBoolean("swipe_back", a.swipeBack).apply();
                render();
            }
        }), a.wrap());
        a.settingsInner.addView(a.settingsHint("从左边缘向右滑，返回上一页。", true), a.wrap());
        a.settingsInner.addView(a.settingsEntry("表冠调整", "ic_settings", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_CROWN);
                    }
                }), a.topGap(6));
        a.settingsInner.addView(a.settingsHint("表冠开关、方向和速度。", false), a.wrap());

        a.settingsInner.addView(a.sectionHeader("学习"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("背单词设置", "ic_assignment", MainActivity.C_PRIMARY, true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.wordSettingBack = MainActivity.S_SETTINGS;
                        a.showScreen(MainActivity.S_WORD_SETTINGS);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("词书、每天新词数、发音与助记图。", false), a.wrap());
        a.settingsInner.addView(a.settingsEntry("科目管理", "ic_sort", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_ORDER);
                    }
                }), a.topGap(6));
        a.settingsInner.addView(a.settingsHint("下载科目、调整主页科目的先后顺序。", false), a.wrap());

        a.settingsInner.addView(a.settingsEntry("我的内容", "ic_assignment", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_MYCONTENT);
                    }
                }), a.topGap(6));
        a.settingsInner.addView(a.settingsHint("导入拓展包或自定义科目，管理已导入内容。", false), a.wrap());

        a.settingsInner.addView(a.sectionHeader("问 AI"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("问 AI", "ic_ai", MainActivity.C_PRIMARY, true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_AI_HUB);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("模型、接口与网页版入口。", false), a.wrap());

        a.settingsInner.addView(a.sectionHeader("账号与反馈"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("个人主页", "ic_person", MainActivity.C_PRIMARY, true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_PROFILE);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("昵称、头像与我的反馈。", false), a.wrap());
        a.settingsInner.addView(a.settingsEntry("反馈与建议", "ic_feedback", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.goBack(MainActivity.S_FEEDBACK);
                    }
                }), a.topGap(6));
        a.settingsInner.addView(a.settingsHint("提交问题或建议，需要 GitHub 账号。", false), a.wrap());

        a.settingsInner.addView(a.sectionHeader("更新与维护"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("检查更新", "ic_update", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.checkUpdate(false);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("下载并安装新版本。", false), a.wrap());
        // 测试通道：默认关。关着时查 /releases/latest，服务端就不返回预发布，
        // 普通用户永远看不到测试包；只有自己开这一项，才把列表里的预发布也算进更新。
        a.settingsInner.addView(a.toggleRow("接收测试版", a.betaChannel, new View.OnClickListener() {
            public void onClick(View v) {
                a.betaChannel = !a.betaChannel;
                a.prefs.edit().putBoolean("beta_channel", a.betaChannel).apply();
                render();
            }
        }), a.wrap());
        a.settingsInner.addView(a.settingsHint("收到预发布版本，自测用。", true), a.wrap());
        a.settingsInner.addView(a.settingsEntry("清理缓存", "ic_clean", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.confirmClearCache();
                    }
                }), a.topGap(8));
        a.settingsInner.addView(a.settingsHint(a.cacheSizeHint(), false), a.wrap());
        // 记录日志开关：点击后由 a.toggleRow 自己震动，这里只处理状态切换。
        a.settingsInner.addView(a.toggleRow("记录日志", a.logEnabled, new View.OnClickListener() {
            public void onClick(View v) {
                if (a.logEnabled) {
                    a.stopLogging();
                    a.toast("已停止记录日志");
                    render();
                } else {
                    a.showLogEnableDialog();
                }
            }
        }), a.topGap(8));
        a.settingsInner.addView(a.settingsHint("开启后在本机记录运行日志，方便排查问题。", true), a.wrap());
        a.settingsInner.addView(a.settingsEntry("重新连接服务器", "ic_route", MainActivity.C_PRIMARY, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        if (a.routeHint != null) {
                            a.routeHint.setTextColor(MainActivity.C_SUB);
                            a.routeHint.setText("正在检测各条线路…");
                        }
                        a.startRouteProbe(true);
                    }
                }), a.topGap(8));
        a.routeHint = a.settingsHint("", false);
        a.settingsInner.addView(a.routeHint, a.wrap());
        a.refreshRouteHint();
        // 测试版专用：自检入口（正式版不显示）。测试是通用的，不放背单词设置里。
        if (a.appVersion().indexOf("pre") >= 0) {
            a.settingsInner.addView(a.settingsEntry("快速测试", "ic_settings", MainActivity.C_PRIMARY, false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            a.vibrate();
                            a.showScreen(MainActivity.S_TEST);
                        }
                    }), a.topGap(8));
            a.settingsInner.addView(a.settingsHint("逐项检查各页面，失败会给错误代码（如 E001）。", true), a.wrap());
            a.settingsInner.addView(a.settingsEntry("开发者工具", "ic_settings", MainActivity.C_PRIMARY, false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            a.vibrate();
                            a.showScreen(MainActivity.S_DEV_TOOLS);
                        }
                    }), a.topGap(8));
            a.settingsInner.addView(a.settingsHint("导出诊断包、看同步状态、清日志。仅测试版。", true), a.wrap());
        }

        a.settingsInner.addView(a.sectionHeader("关于"), a.wrap());
        a.settingsInner.addView(a.settingsEntry("关于本应用", "ic_info", MainActivity.C_PRIMARY, true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.showScreen(MainActivity.S_ABOUT);
                    }
                }), a.wrap());
        a.settingsInner.addView(a.settingsHint("版本、更新日志与感谢名单。", false), a.wrap());
        // 会清东西的操作单独放最后，不和「关于」挤在一起
        a.settingsInner.addView(a.settingsEntry("恢复默认设置", null, 0xFFFFB74D, false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        // 误触代价太大（以前一点就直接执行，还连收藏一起清掉），先确认
                        a.confirmAction("恢复默认设置？",
                                "字号、缩放、震动、右滑返回和科目顺序回到默认。收藏、浏览记录、每日一句和登录都保留。",
                                "确认恢复", 0xFFE57373, new Runnable() {
                                    public void run() { a.resetSettingsToDefault(); }
                                });
                    }
                }), a.topGap(12));

        if (a.overDist() > 0) a.settingsInner.addView(a.makeScrollSpacer());
        if (keepY >= 0) a.scrollToY(a.settingsScroll, keepY);   // 重绘：回到原来的位置
        else a.scrollToTop(a.settingsScroll);                   // 首次进入：贴顶
    
    }
}
