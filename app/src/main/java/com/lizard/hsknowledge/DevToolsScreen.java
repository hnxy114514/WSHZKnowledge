package com.lizard.hsknowledge;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 测试版专用「开发者工具」（S_DEV_TOOLS）：导出诊断包、看同步状态、清日志、强制检查更新。 */
final class DevToolsScreen {
    private final MainActivity a;
    private LinearLayout inner;

    DevToolsScreen(MainActivity a) { this.a = a; }

    void build() {
        if (inner != null) return;
        OverScrollScrollView sc = new OverScrollScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(sc);
        inner = new LinearLayout(a);
        inner.setOrientation(LinearLayout.VERTICAL);
        sc.addView(inner);
        a.devToolsScreen.addView(sc, a.lw());
        render();
    }

    private void render() {
        inner.removeAllViews();
        inner.addView(a.makeBack("‹ 返回", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(MainActivity.S_SETTINGS); }
        }), a.wrap());
        TextView title = new TextView(a);
        title.setText("开发者工具");
        title.setTextSize(a.m.subtitleSize + 2f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(MainActivity.C_PRIMARY);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, a.dp(4), 0, a.dp(2));
        inner.addView(title, a.wrap());
        inner.addView(a.grayTip("仅测试版显示；正式版没有这个入口。"), a.wrap());

        inner.addView(a.sectionHeader("诊断"), a.wrap());
        inner.addView(btn("导出诊断包（发给我排查）", new View.OnClickListener() {
            public void onClick(View v) { exportDiag(); }
        }), a.topGap(6));
        inner.addView(a.settingsHint("版本、设备、科目/词书规模、同步配置、最近日志打成一个 txt，可分享。", true), a.wrap());

        inner.addView(a.sectionHeader("数据"), a.wrap());
        inner.addView(btn("查看同步状态", new View.OnClickListener() {
            public void onClick(View v) { showSync(); }
        }), a.topGap(6));
        inner.addView(btn("清空测试历史", new View.OnClickListener() {
            public void onClick(View v) { TestHistory.get().clear(); a.toast("测试历史已清空"); render(); }
        }), a.topGap(6));
        inner.addView(btn("清空运行日志", new View.OnClickListener() {
            public void onClick(View v) { clearLogs(); }
        }), a.topGap(6));

        inner.addView(a.sectionHeader("更新"), a.wrap());
        inner.addView(btn("强制检查更新", new View.OnClickListener() {
            public void onClick(View v) { a.checkUpdate(false); }
        }), a.topGap(6));

        if (a.overDist() > 0) inner.addView(a.makeScrollSpacer());
    }

    private TextView btn(String text, View.OnClickListener l) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(a.m.subtitleSize - 0.5f);
        t.setTextColor(MainActivity.C_TEXT);
        t.setGravity(Gravity.CENTER);
        t.setBackground(a.pill(MainActivity.C_PILL));
        t.setPadding(a.dp(10), a.dp(12), a.dp(10), a.dp(12));
        t.setOnClickListener(l);
        return t;
    }

    private void exportDiag() {
        try {
            File dir = new File(a.getFilesDir(), "diag");
            if (!dir.exists()) dir.mkdirs();
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File f = new File(dir, "diag_" + ts + ".txt");
            StringBuilder sb = new StringBuilder();
            sb.append("WSHZKnowledge 诊断包\n");
            sb.append("时间: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append("\n");
            sb.append("版本: ").append(a.appVersion()).append("\n");
            sb.append("设备: ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                    .append(" / Android ").append(android.os.Build.VERSION.RELEASE).append("\n");
            sb.append("科目: ").append(a.subjects.size()).append(" 个\n");
            StringBuilder names = new StringBuilder();
            for (MainActivity.Subject s : a.subjects) {
                if (names.length() > 0) names.append("、");
                names.append(s.name);
            }
            sb.append("科目列表: ").append(names).append("\n");
            sb.append("词书: ").append(a.wordBooks.size()).append(" 本；当前: ")
                    .append(a.curBook == null ? "未选" : a.curBook.name).append("\n");
            sb.append("每日新词: ").append(a.wordDailyNew).append("；复习上限: ").append(a.wordDailyReview).append("\n");
            sb.append("云端同步地址: ").append(a.prefs.getString("cloud_uri", "")).append("\n");
            sb.append("今日新学: ").append(WordDayStats.newCount(a))
                    .append("；今日复习: ").append(WordDayStats.reviewDone(a)).append("\n");
            TestHistory.Record rec = TestHistory.get().last();
            if (rec != null) {
                sb.append("上次测试: ").append(rec.time).append("，").append(rec.total)
                        .append(" 项，失败 ").append(rec.failed).append("\n");
            }
            sb.append("\n=== 最近日志 ===\n").append(recentLogs());
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            fos.close();
            a.toast("已导出：diag/" + f.getName());
            share(f);
        } catch (Exception e) {
            a.toast("导出失败：" + e.getMessage());
        }
    }

    private String recentLogs() {
        try {
            File[] fs = new File(a.getFilesDir(), "logs").listFiles();
            if (fs == null || fs.length == 0) return "（没有日志，先在设置里打开「记录日志」）\n";
            java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
                public int compare(File x, File y) { return y.getName().compareTo(x.getName()); }
            });
            StringBuilder sb = new StringBuilder("文件: ").append(fs[0].getName()).append("\n");
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.FileInputStream(fs[0]), StandardCharsets.UTF_8));
            java.util.ArrayDeque<String> keep = new java.util.ArrayDeque<String>();
            String line;
            while ((line = r.readLine()) != null) {
                keep.addLast(line);
                if (keep.size() > 300) keep.removeFirst();
            }
            r.close();
            for (String l : keep) sb.append(l).append('\n');
            return sb.toString();
        } catch (Exception e) {
            return "（读日志失败：" + e.getMessage() + "）\n";
        }
    }

    private void share(File f) {
        try {
            Uri u = new Uri.Builder().scheme("content")
                    .authority("com.lizard.hsknowledge.fileprovider")
                    .appendPath("diag").appendPath(f.getName()).build();
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "发送诊断包"));
        } catch (Exception e) {
            a.toast("没有可分享的应用，文件在 files/diag/");
        }
    }

    private void showSync() {
        StringBuilder sb = new StringBuilder();
        sb.append("云端地址: ").append(a.prefs.getString("cloud_uri", "")).append('\n');
        sb.append("词书数: ").append(a.wordBooks.size()).append('\n');
        sb.append("当前词书: ").append(a.curBook == null ? "未选" : a.curBook.name).append('\n');
        sb.append("每日新词/复习上限: ").append(a.wordDailyNew).append(" / ").append(a.wordDailyReview).append('\n');
        sb.append("今日新学/复习: ").append(WordDayStats.newCount(a)).append(" / ")
                .append(WordDayStats.reviewDone(a)).append('\n');
        final TextView card = new TextView(a);
        card.setText(sb.toString());
        card.setTextSize(a.m.subtitleSize - 1f);
        card.setTextColor(MainActivity.C_SUB);
        card.setBackground(a.pill(MainActivity.C_PILL));
        card.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        android.app.AlertDialog d = new android.app.AlertDialog.Builder(a)
                .setTitle("同步状态")
                .setView(card)
                .setPositiveButton("好", null)
                .create();
        a.showDialog(d);
    }

    private void clearLogs() {
        try {
            File[] fs = new File(a.getFilesDir(), "logs").listFiles();
            if (fs != null) for (File f : fs) f.delete();
            a.toast("日志已清空");
        } catch (Exception e) {
            a.toast("清理失败：" + e.getMessage());
        }
    }
}
