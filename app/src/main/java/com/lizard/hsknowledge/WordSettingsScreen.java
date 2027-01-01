package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 背单词设置页。
 *
 * 内容：我的词书（下载 / 选用 / 删除 / 清空记录）、学习辅助（发音 / 口音 / 助记图 / 选择题）、
 * 学习节奏（每天新词、每天复习上限、背单词提醒）、云端同步入口。
 *
 * 页面只负责产出内容，屏幕容器和「五处数组」仍由 MainActivity 注册；
 * 下载进度、词书文件、每日额度、同步等数据仍由 MainActivity 持有，这里通过 a. 访问。
 */
final class WordSettingsScreen {
    private final MainActivity a;

    WordSettingsScreen(MainActivity a) { this.a = a; }

    void build() {
        a.wordSettingScroll = new OverScrollScrollView(a);
        a.wordSettingScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.wordSettingScroll);
        a.wordSettingInner = new LinearLayout(a);
        a.wordSettingInner.setOrientation(LinearLayout.VERTICAL);
        a.wordSettingScroll.addView(a.wordSettingInner);
        a.wordSettingsScreen.addView(a.wordSettingScroll, a.lw());
    }

    /** 组内分隔线：1px，左右留出圆角的内边距。 */
    private View rowDivider() {
        View v = new View(a);
        v.setBackgroundColor(0x1FFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, a.dp(0.5f)));
        lp.leftMargin = a.dp(12);
        lp.rightMargin = a.dp(12);
        v.setLayoutParams(lp);
        return v;
    }

    /** 组内开关行：外层已经有圆角底了，这里不画行背景，其余与主设置页一致。 */
    private View toggleRowFlat(String label, final String key, final boolean def, final Runnable after) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));

        TextView left = new TextView(a);
        left.setText(label);
        left.setTextSize(a.m.backSize);
        left.setTextColor(MainActivity.C_TEXT);
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView right = new TextView(a);
        final boolean on = a.prefs.getBoolean(key, def);
        right.setText(on ? "开" : "关");
        right.setTextSize(a.m.backSize);
        right.setTypeface(Typeface.DEFAULT_BOLD);
        right.setTextColor(on ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
        right.setGravity(Gravity.CENTER);
        right.setPadding(a.dp(14), a.dp(3), a.dp(14), a.dp(3));
        right.setBackgroundDrawable(a.pill(on ? 0xFF14384A : MainActivity.C_PILL));
        row.addView(right);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                boolean now = !a.prefs.getBoolean(key, def);
                a.prefs.edit().putBoolean(key, now).apply();
                right.setText(now ? "开" : "关");
                right.setTextColor(now ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
                right.setBackgroundDrawable(a.pill(now ? 0xFF14384A : MainActivity.C_PILL));
                if (after != null) after.run();
            }
        });
        return row;
    }

    /** 发音口音：右侧两个胶囊「美音 / 英音」，选中的高亮，直接点选，不用轮着切换。 */
    private View accentRow() {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));

        TextView left = new TextView(a);
        left.setText("发音口音");
        left.setTextSize(a.m.backSize);
        left.setTextColor(MainActivity.C_TEXT);
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout seg = new LinearLayout(a);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        final String[] codes = {"us", "uk"};
        final String[] labels = {"美音", "英音"};
        for (int i = 0; i < codes.length; i++) {
            final String code = codes[i];
            boolean on = code.equals(a.accent());
            TextView c = new TextView(a);
            c.setText(labels[i]);
            c.setTextSize(a.m.backSize);
            c.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            c.setTextColor(on ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
            c.setGravity(Gravity.CENTER);
            c.setPadding(a.dp(10), a.dp(3), a.dp(10), a.dp(3));
            c.setBackgroundDrawable(a.pill(on ? 0xFF14384A : MainActivity.C_PILL));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    if (code.equals(a.accent())) return;      // 点的就是当前这项
                    a.prefs.edit().putString("word_accent", code).apply();
                    render();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = a.dp(4);
            seg.addView(c, lp);
        }
        row.addView(seg);
        return row;
    }

    /** 组内的左标签 + 右值行（右值也是胶囊，和开关的「开/关」对齐）。 */
    private View valueRowFlat(String label, String value, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));

        TextView left = new TextView(a);
        left.setText(label);
        left.setTextSize(a.m.backSize);
        left.setTextColor(MainActivity.C_TEXT);
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView right = new TextView(a);
        right.setText(value);
        right.setTextSize(a.m.backSize);
        right.setTypeface(Typeface.DEFAULT_BOLD);
        right.setTextColor(MainActivity.C_PRIMARY);
        right.setGravity(Gravity.CENTER);
        right.setPadding(a.dp(14), a.dp(3), a.dp(14), a.dp(3));
        right.setBackgroundDrawable(a.pill(MainActivity.C_PILL));
        row.addView(right);

        if (click != null) row.setOnClickListener(click);
        return row;
    }

    /** 设置页开关行：左标签右「开/关」，点了就地切，不重画整页。 */
    private View toggleRow(String label, final String key, final boolean def) {
        return toggleRow(label, key, def, null);
    }

    /** after 在切换完成后执行（用于互斥联动、重画等）。
     *  样式与主设置页的开关完全一致：卡片底 + 右侧胶囊标签 + backSize 字号。 */
    private View toggleRow(String label, final String key, final boolean def, final Runnable after) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        row.setBackgroundDrawable(a.pill(MainActivity.C_CARD));

        TextView left = new TextView(a);
        left.setText(label);
        left.setTextSize(a.m.backSize);
        left.setTextColor(MainActivity.C_TEXT);
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView right = new TextView(a);
        final boolean on = a.prefs.getBoolean(key, def);
        right.setText(on ? "开" : "关");
        right.setTextSize(a.m.backSize);
        right.setTypeface(Typeface.DEFAULT_BOLD);
        right.setTextColor(on ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
        right.setGravity(Gravity.CENTER);
        right.setPadding(a.dp(14), a.dp(3), a.dp(14), a.dp(3));
        right.setBackgroundDrawable(a.pill(on ? 0xFF14384A : MainActivity.C_PILL));
        row.addView(right);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                boolean now = !a.prefs.getBoolean(key, def);
                a.prefs.edit().putBoolean(key, now).apply();
                right.setText(now ? "开" : "关");
                right.setTextColor(now ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
                right.setBackgroundDrawable(a.pill(now ? 0xFF14384A : MainActivity.C_PILL));
                if (after != null) after.run();
            }
        });
        return row;
    }

    void render() {
        a.dlActView = null;         // 整页重画了，旧引用作废；wordBookRow 里会重新挂上
        a.loadWordBooks();
        a.wordSettingInner.removeAllViews();
        a.wordSettingInner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(a.wordSettingBack); }
        }), a.wrapM());
        a.wordSettingInner.addView(a.pageTitle("背单词设置"), a.wrap());

        // 我的词书：已下载的都在这里，包括正在用的那本（也能删）
        a.wordSettingInner.addView(a.sectionHeader("我的词书"), a.wrap());
        TextView search = a.wordBtn(keyword.isEmpty() ? "搜索词书" : "搜索：" + keyword, false);
        search.setOnClickListener(v -> a.apiInputDialog("搜索词书", "书名或编号", keyword, false, false, false,
                null, value -> { keyword = value == null ? "" : value.trim(); render(); }));
        a.wordSettingInner.addView(search, a.wrapGap(4));
        TextView category = a.wordBtn("分类：" + categories[group], false);
        category.setOnClickListener(v -> {
            PersonalLibrary menu = new PersonalLibrary(a);
            for (int i=0;i<categories.length;i++) {
                final int choice=i;
                TextView option=a.wordBtn(categories[i], false);
                option.setOnClickListener(x -> { group=choice; menu.dialog.dismiss(); render(); });
                menu.box.addView(option,a.wrapGap(4));
            }
            a.padInner(menu.box); menu.display();
        });
        a.wordSettingInner.addView(category,a.wrapGap(4));
        boolean filtering = group != 0 || !keyword.isEmpty();
        if (filtering) {
            TextView clear=a.wordBtn("清除筛选",false);
            clear.setOnClickListener(v -> { keyword=""; group=0; render(); });
            a.wordSettingInner.addView(clear,a.wrapGap(4));
        }
        int readyN = 0;
        for (MainActivity.WordBook b : a.wordBooks) {
            if (!matchesBook(b.name,b.id,keyword,group) || !a.bookDownloaded(b)) continue;
            a.wordSettingInner.addView(wordBookRow(b), a.wrapGap(4));
            readyN++;
        }
        if (readyN == 0) {
            a.wordSettingInner.addView(a.grayTip(filtering ? "已下载中没有匹配项" : "还没有下载词书。点下面的「下载词书」挑一本开始。"), a.wrap());
        }

        // 下载词书：单独一个按钮，点开才列可下载的，不占版面
        TextView dlBtn = a.wordBtn(filtering ? "可下载的匹配词书" : a.wordShowDownload ? "收起可下载词书" : "下载词书", true);
        dlBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                a.wordShowDownload = !a.wordShowDownload;
                render();
            }
        });
        if (filtering) a.wordSettingInner.addView(a.sectionHeader("可下载的匹配词书"),a.wrap());
        else a.wordSettingInner.addView(dlBtn, a.wrapGap(4));

        if (filtering || a.wordShowDownload) {
            int free = 0;
            for (MainActivity.WordBook b : a.wordBooks) {
                if (!matchesBook(b.name,b.id,keyword,group) || a.bookDownloaded(b)) continue;
                a.wordSettingInner.addView(wordBookRow(b), a.wrapGap(4));
                free++;
            }
            if (free == 0) {
                a.wordSettingInner.addView(a.grayTip(filtering ? "未下载中没有匹配项" : "全部词书都已经下载了。"), a.wrap());
            }
        }
        a.wordSettingInner.addView(a.grayTip("词库来自公开词表，仅供个人学习使用。"), a.wrap());

        // 学习辅助：发音与助记图
        a.wordSettingInner.addView(a.sectionHeader("学习辅助"), a.wrap());

        // 自动发音 / 静音模式 / 发音口音 是一组：共用一个圆角底、中间插分隔线，
        // 而不是三张各自独立的胶囊（那样看着像三件不相干的事）。
        LinearLayout voiceGroup = new LinearLayout(a);
        voiceGroup.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable vbg = new GradientDrawable();
        vbg.setColor(MainActivity.C_CARD);
        vbg.setCornerRadius(a.dp(12));
        voiceGroup.setBackgroundDrawable(vbg);

        voiceGroup.addView(toggleRowFlat("自动发音", "word_auto_speak", false, new Runnable() {
            public void run() {
                // 和静音互斥：开了自动发音就把静音关掉
                if (a.prefs.getBoolean("word_auto_speak", false)) {
                    a.prefs.edit().putBoolean("word_mute", false).apply();
                }
                render();
            }
        }));
        voiceGroup.addView(rowDivider());
        voiceGroup.addView(toggleRowFlat("静音模式", "word_mute", false, new Runnable() {
            public void run() {
                if (a.prefs.getBoolean("word_mute", false)) {
                    a.prefs.edit().putBoolean("word_auto_speak", false).apply();
                    a.stopVoice();          // 正在念的立刻停
                }
                render();
            }
        }));
        voiceGroup.addView(rowDivider());
        voiceGroup.addView(accentRow());
        voiceGroup.addView(rowDivider());
        voiceGroup.addView(toggleRowFlat("仅耳机自动播放", WordVoice.ONLY, false, () -> a.stopVoice()));
        a.wordSettingInner.addView(voiceGroup, a.wrapGap(5));
        if (a.prefs.getBoolean(WordVoice.ONLY,false)) a.wordSettingInner.addView(a.grayTip("仅自动发音受限。无法确认耳机类型时不自动播放，包括普通蓝牙音频设备。"),a.wrap());
        int repeats=WordVoice.times(a.prefs.getInt(WordVoice.TIMES,1));
        int speed=WordVoice.speed(a.prefs.getInt(WordVoice.SPEED,100));
        TextView repeatBtn=a.wordBtn("每词播放 · "+repeats+" 次",false);
        repeatBtn.setOnClickListener(v->{ a.prefs.edit().putInt(WordVoice.TIMES,repeats%3+1).apply(); render(); });
        a.wordSettingInner.addView(repeatBtn,a.wrapGap(4));
        TextView speedBtn=a.wordBtn("发音语速 · "+speed+"%",false);
        speedBtn.setOnClickListener(v->{ a.prefs.edit().putInt(WordVoice.SPEED,speed==125?75:speed+25).apply(); render(); });
        a.wordSettingInner.addView(speedBtn,a.wrapGap(4));
        a.wordSettingInner.addView(toggleRow("显示助记图", "word_show_pic", true), a.wrapGap(5));
        a.wordSettingInner.addView(toggleRow("复习出选择题", "word_quiz", true), a.wrapGap(5));
        a.wordSettingInner.addView(a.grayTip("助记图来自词库自带的图片索引，约 1160 个常用词有；"
                + "换哪本词书都能用，命中就显示。"), a.wrap());

        a.wordSettingInner.addView(a.sectionHeader("学习节奏"), a.wrap());
        TextView plans = a.wordBtn("计划预设与目标日期", false);
        plans.setOnClickListener(v -> plans());
        a.wordSettingInner.addView(plans, a.wrapGap(5));
        a.wordSettingInner.addView(a.valueRow("每天新词", a.wordDailyNew + " 个",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        askDailyNew();
                    }
                }), a.wrapGap(5));
        a.wordSettingInner.addView(a.valueRow("每天复习", "最多 " + a.wordDailyReview + " 个",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        askDailyReview();
                    }
                }), a.wrapGap(5));

        // 打开软件时如果今天还没背，弹一次提醒（一天只弹一次）
        a.wordSettingInner.addView(toggleRow("背单词提醒", "word_remind_on", false), a.wrapGap(5));

        a.wordSettingInner.addView(a.grayTip("点上面两行改数量（新词 1～200，复习 0～300）。到期复习优先，"
                + "复习按上限先来、超出顺延到明天；一天没背不会惩罚。"), a.wrap());

        // 云端同步：背完自动推，不做手动导出导入
        a.wordSettingInner.addView(a.sectionHeader("云端同步"), a.wrap());
        a.wordSettingInner.addView(a.valueRow("云端同步", WordCloud.accountLabel(a),
                new View.OnClickListener() {
                    public void onClick(View v) {
                        a.vibrate();
                        a.wordSyncBack = MainActivity.S_WORD_SETTINGS;
                        a.showScreen(MainActivity.S_WORD_SYNC);
                    }
                }), a.wrapGap(5));
        a.wordSettingInner.addView(a.grayTip(WordCloud.bound(a)
                ? "背完自动把进度和「背到第几轮、第几个」推到云端，换设备接着背。"
                : "还没绑定。点上面那行进去绑定，之后换设备才能接着背。"), a.wrap());

        a.padInner(a.wordSettingInner);
    }

    /** 改每天新词数。复用 apiInputDialog：它已经处理了残影（窗口透明 + 滚动重绘）和数字键盘。
     *  输入框下面实时提示「按这个速度还要几天背完」。 */
    private void askDailyNew() {
        // 弹窗打开前先把索引和进度准备好：设置页以前从不调 ensureWordIndex，
        // 刚下载完书没进过背单词页时 wProg 是 null，未学数被算成 0，提示语就成了「已经背完了」。
        final boolean ready = a.ensureWordStats();
        a.apiInputDialog("每天背多少新词", "1～200", String.valueOf(a.wordDailyNew), false, true, false,
                new MainActivity.InputTip() {
                    public String tip(String text) {
                        int n;
                        try {
                            n = Integer.parseInt((text == null ? "" : text.trim()));
                        } catch (Exception e) {
                            return "输入 1～200 之间的数字";
                        }
                        if (n < 1 || n > 200) return "输入 1～200 之间的数字";
                        if (!ready) return "词书还没准备好，先去「背单词」页选一本";
                        int left = WordProgress.freshCount(a.wProg,a.wWords.size(),PersonalWords.skipped(a));
                        if (left <= 0) return "这本书已经背完了";
                        return "还有 " + left + " 个没背，按每天 " + n + " 个算，预计 " + Eta.daysLeft(left, n) + " 天背完";
                    }
                },
                new MainActivity.ApiTextSink() {
                    public void onText(String v) {
                        String t = (v == null ? "" : v.trim());
                        int n;
                        try {
                            n = Integer.parseInt(t);
                        } catch (Exception e) {
                            a.toast("请填数字");
                            return;
                        }
                        if (n < 1 || n > 200) { a.toast("请填 1～200 之间"); return; }
                        a.wordDailyNew = n;
                        Rhythm.set(a, a.wordDailyNew, a.wordDailyReview);
                        render();
                    }
                });
    }

    /** 改每天复习上限。超出的到期词不丢，保持原到期日顺延到明天以后。 */
    private void askDailyReview() {
        a.apiInputDialog("每天最多复习多少", "0～300", String.valueOf(a.wordDailyReview), false, true, false,
                new MainActivity.ApiTextSink() {
                    public void onText(String v) {
                        String t = (v == null ? "" : v.trim());
                        int n;
                        try {
                            n = Integer.parseInt(t);
                        } catch (Exception e) {
                            a.toast("请填数字");
                            return;
                        }
                        if (n < 0 || n > 300) { a.toast("请填 0～300 之间"); return; }
                        a.wordDailyReview = n;
                        Rhythm.set(a, a.wordDailyNew, a.wordDailyReview);
                        render();
                    }
                });
    }

    /** 列表右侧的小按钮：字号、内边距统一，只有主/次两种配色（之前大小不一就是这里各写各的）。 */
    private TextView wordSmallBtn(String text, boolean primary) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(a.m.subtitleSize - 1f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(10), a.dp(7), a.dp(10), a.dp(7));
        t.setTextColor(primary ? MainActivity.C_PRIMARY : 0xFFE8E8E8);
        t.setBackground(primary ? a.pill(0xFF14384A) : a.clickBg(MainActivity.C_PILL));
        return t;
    }

    private String keyword="";
    private int group;
    private static final String[] categories={"全部","中小学","大学与考研","出国考试","其他"};
    static boolean matchesBook(String name,String id,String query,int group) {
        String text=(name+" "+id).toLowerCase(java.util.Locale.ROOT);
        if (!text.contains(query.trim().toLowerCase(java.util.Locale.ROOT))) return false;
        if (group==0) return true;
        int kind=text.matches(".*(小学|初中|中考|高中|高考|中学|高一|高二|高三|人教).*") ? 1
                : text.matches(".*(大学|四级|六级|考研|专四|专八|cet|tem4|tem8).*") ? 2
                : text.matches(".*(雅思|托福|留学|ielts|toefl|gre|gmat|sat).*") ? 3 : 4;
        return kind==group;
    }
    static int quota(int left, int done, int days) {
        if (left <= 0 || days <= 0) return 0;
        for (int n=1;n<=200;n++) if ((long)(days-1)*n + Math.max(0,n-done) >= left) return n;
        return -1;
    }
    private void applyPlan(int fresh,int review) {
        a.confirmAction("调整每日计划？","每天新词 "+fresh+" 个，复习上限 "+review+" 个。适用于所有词书，不重排进行中的轮次。","应用",MainActivity.C_PRIMARY,()->{
            a.wordDailyNew=fresh; a.wordDailyReview=review; Rhythm.set(a,fresh,review); render();
        });
    }
    private void plans() {
        PersonalLibrary panel=new PersonalLibrary(a);
        String[] labels={"轻松","标准","加强","冲刺"};
        int[] values={10,20,30,50};
        for(int i=0;i<4;i++) {
            int n=values[i]; TextView b=a.wordBtn(labels[i]+" · 新词 "+n+" / 复习 "+(3*n),false);
            b.setOnClickListener(v->{panel.dialog.dismiss();applyPlan(n,3*n);}); panel.box.addView(b,a.wrapGap(5));
        }
        TextView date=a.wordBtn("按学完新词日期计算",false);
        date.setOnClickListener(v->{
            if(!a.ensureWordStats()){a.toast("请先选用词书");return;}
            panel.dialog.dismiss(); java.util.Calendar now=java.util.Calendar.getInstance();
            android.app.DatePickerDialog picker=new android.app.DatePickerDialog(a,(view,y,m,d)->{
                java.util.Calendar end=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"),java.util.Locale.ROOT);
                end.clear(); end.set(y,m,d);
                int days=(int)(end.getTimeInMillis()/86400000L)-a.todayDay()+1;
                if(days<1 || !a.ensureWordStats()){a.toast("请重新选择日期和词书");return;}
                int n=quota(WordProgress.freshCount(a.wProg,a.wWords.size(),PersonalWords.skipped(a)),a.wordNewToday(),days);
                if(n<=0){a.toast(n==0?"没有待学新词":"每天超过 200 个，请延后目标日期");return;}
                applyPlan(n,a.wordDailyReview);
            },now.get(1),now.get(2),now.get(5));
            picker.getDatePicker().setMinDate(now.getTimeInMillis()); picker.show();
        });
        panel.box.addView(date,a.wrapGap(5)); a.padInner(panel.box); panel.display();
    }

    /** 一本词书一行：左边名称与规模，右边动作（下载 / 使用中 / 选用 / 删）。
     *  已下载的都能删，包括正在用的那本——删掉后当前词书清空，主页会提示重新选。 */
    private View wordBookRow(final MainActivity.WordBook b) {
        boolean has = a.bookDownloaded(b);
        final boolean isCur = (a.curBook != null && a.curBook.id.equals(b.id));
        final boolean dl = (a.downloadingBook != null && a.downloadingBook.id.equals(b.id));

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(12), a.dp(9), a.dp(8), a.dp(9));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(isCur ? 0xFF12222A : MainActivity.C_PILL);
        bg.setCornerRadius(a.dp(12));
        row.setBackgroundDrawable(bg);

        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);

        TextView t1 = new TextView(a);
        t1.setText(b.name);
        t1.setTextSize(a.m.backSize - 1f);
        t1.setTextColor(isCur ? MainActivity.C_PRIMARY : MainActivity.C_TEXT);
        t1.setTypeface(isCur ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        left.addView(t1);

        TextView t2 = new TextView(a);
        String state;
        if (dl) state = a.dlLabel();
        else if (isCur) state = "使用中 · " + b.words + " 词";
        else if (has) state = "已下载 · " + b.words + " 词";
        else state = b.words + " 词 · " + String.format("%.1f", b.size / 1048576.0) + " MB";
        t2.setText(state);
        t2.setTextSize(a.m.subtitleSize - 2f);
        t2.setTextColor(dl ? MainActivity.C_PRIMARY : MainActivity.C_SUB);
        left.addView(t2);

        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView act = wordSmallBtn(dl ? a.dlLabel() : (isCur ? "使用中" : (has ? "选用" : "下载")),
                !dl && (isCur || !has));
        if (dl) {
            act.setTextColor(MainActivity.C_SUB);
            a.dlActView = act;      // 进度刷新只改这一个按钮，见 showDlProgress
        }
        row.addView(act);

        if (has && !dl) {
            // 圆的三点按钮：删除、清空记录、换用都收进一个弹窗，行上只留一个入口
            TextView more = new TextView(a);
            more.setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9));
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(0xFF2E2E2E);
            more.setBackgroundDrawable(circle);
            a.applyIconOnly(more, "ic_more", 0xFFCFCFCF, 16);
            more.setContentDescription("更多操作");
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.leftMargin = a.dp(6);
            row.addView(more, mlp);
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    a.vibrate();
                    showBookActions(b);
                }
            });
        }

        View.OnClickListener pick = new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                if (dl) return;
                if (!a.bookDownloaded(b)) {
                    a.downloadWordBook(b);
                } else if (!isCur) {
                    a.curBook = b;
                    a.prefs.edit().putString("word_book", b.id).apply();
                    a.dropWordIndex();       // 旧书的索引与进度都不能留到新书上
                    a.resetWordSession();
                    a.ensureWordIndex();     // 立刻按新书重载，别等下一个页面
                    a.toast("已切换到「" + b.name + "」");
                    render();
                }
            }
        };
        row.setOnClickListener(pick);
        act.setOnClickListener(pick);
        return row;
    }

    /** 词书的更多操作：选它 / 清空背诵记录 / 删除。样式与「选单词书」完全一套。 */
    private void showBookActions(final MainActivity.WordBook b) {
        final boolean isCur = (a.curBook != null && a.curBook.id.equals(b.id));

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF151515);
        bg.setCornerRadius(a.dp(16));
        box.setBackgroundDrawable(bg);

        final AlertDialog d = new AlertDialog.Builder(a).setView(box).create();

        TextView t = new TextView(a);
        t.setText(b.name);
        t.setTextSize(a.m.subtitleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        box.addView(t, a.wrap());

        TextView st = new TextView(a);
        st.setText(isCur ? ("使用中 · " + b.words + " 词") : ("已下载 · " + b.words + " 词"));
        st.setTextSize(a.m.subtitleSize - 2.5f);
        st.setTextColor(MainActivity.C_SUB);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, 0, 0, a.dp(6));
        box.addView(st, a.wrap());

        if (!isCur) {
            box.addView(a.sheetRow("选择这本", 0xFFE8E8E8, new Runnable() {
                public void run() {
                    a.curBook = b;
                    a.prefs.edit().putString("word_book", b.id).apply();
                    a.dropWordIndex();       // 旧书的索引与进度都不能留到新书上
                    a.resetWordSession();
                    a.ensureWordIndex();     // 立刻按新书重载
                    a.toast("已切换到「" + b.name + "」");
                    render();
                }
            }, d), a.wrapGap(4));
        }

        box.addView(a.sheetRow("清空背诵记录", 0xFFE8E8E8, new Runnable() {
            public void run() {
                a.confirmAction("清空「" + b.name + "」的背诵记录？",
                        "这本词书的进度会全部归零，词书文件保留，可以重新开始背。",
                        "清空", 0xFFFFB74D, new Runnable() {
                            public void run() {
                                clearBookProgress(b);
                            }
                        });
            }
        }, d), a.wrapGap(4));

        box.addView(a.sheetRow("删除单词书", 0xFFFF8A80, new Runnable() {
            public void run() {
                a.confirmAction("删除「" + b.name + "」？",
                        "只删本机文件，重新下载即可恢复；背诵记录会保留，重新下载后接着背。",
                        "删除", 0xFFFF8A80, new Runnable() {
                            public void run() {
                                a.bookJson(b.id).delete();
                                WordSession.clear(a.prefs, b.id);
                                a.bookIdx(b.id).delete();
                                if (a.curBook != null && a.curBook.id.equals(b.id)) {
                                    a.curBook = null;
                                    a.prefs.edit().remove("word_book").apply();
                                    a.dropWordIndex();
                                    a.resetWordSession();
                                }
                                if (a.screen == MainActivity.S_WORD_STUDY || a.screen == MainActivity.S_WORD_VOCAB) {
                                    a.goBack(MainActivity.S_WORD_HOME);
                                }
                                a.toast("已删除「" + b.name + "」");
                                render();
                            }
                        });
            }
        }, d), a.wrapGap(4));

        TextView no = new TextView(a);
        no.setText("取消");
        no.setTextSize(a.m.subtitleSize - 1f);
        no.setGravity(Gravity.CENTER);
        no.setTextColor(MainActivity.C_SUB);
        no.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(4));
        no.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.vibrate();
                try { d.dismiss(); } catch (Throwable ignored) { }
            }
        });
        box.addView(no, a.wrap());

        a.tuneDialogWindow(d);   // 必须 show() 之前：否则窗口按不透明格式建，滚动会留残影
        a.showDialog(d);
        a.sizeDialog(d, 0.9f);
    }

    /** 清空一本词书的进度：删文件 + 内存里立刻按空进度重建，避免还停在学习页时空指针。 */
    private void clearBookProgress(MainActivity.WordBook b) {
        WordSession.clear(a.prefs, b.id);
        a.bookProg(b.id).delete();
        // 这本今天的所有记录一起清（新词数、复习数、错词清单），今日计数要跟着减回去，
        // 否则清掉一本后主页还显示「今天记住 3 个」，那 3 个已经不存在了
        WordDayStats.removeBook(a, b.id);
        // 记下「这本书什么时候清的」：下一次同步会把云端这本归零，
        // 另一台设备读到这个时间戳也会跟着清，不会再把旧进度拉回来
        try {
            org.json.JSONObject cl = new org.json.JSONObject(a.prefs.getString("word_cleared", "{}"));
            cl.put(b.id, System.currentTimeMillis());
            a.prefs.edit().putString("word_cleared", cl.toString()).apply();
        } catch (Throwable ignored) {
        }
        if (a.curBook != null && a.curBook.id.equals(b.id)) {
            a.dropWordIndex();
            // 会话也一起清掉：否则下次推送又把「背到一半」的旧队列传上云
            a.resetWordSession();
            // 今日新词额度也一起归零，否则清空后今天一个都背不了
            a.prefs.edit().remove(WordDayStats.K_NEW_DAY).remove(WordDayStats.K_NEW_CNT).apply();
            if (a.screen == MainActivity.S_WORD_STUDY) a.goBack(MainActivity.S_WORD_HOME);
            a.ensureWordIndex();       // 重新读索引 + 建全 0 的进度
        }
        a.toast("已清空「" + b.name + "」的背诵记录");
        render();
        // 立刻把这次清空写进云端；失败也没关系，下次同步会补
        a.autoPush();
    }
}
