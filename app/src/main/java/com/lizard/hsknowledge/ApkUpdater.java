package com.lizard.hsknowledge;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * APK 下载器：先直连、再依次换镜像，带进度与取消。
 *
 * 纯网络，不碰界面：进度通过 {@link Progress} 回调交给调用方（MainActivity 负责 post 到主线程）。
 * 镜像前缀由调用方传入（MainActivity 里还有其他地方共用同一组镜像），这里不重复定义。
 */
final class ApkUpdater {

    private ApkUpdater() { }

    interface Progress {
        /** 在后台线程调用：title 如「正在下载 v4.3.1」，detail 如「12% · 0.4/4.2 MB · 直连」。 */
        void show(String title, String detail, int percent);
    }

    interface Cancelled {
        boolean cancelled();
    }

    interface ConnSink {
        /** 让调用方记下当前连接，取消下载时可以 disconnect。 */
        void set(HttpURLConnection cn);
    }

    /**
     * 下载 APK 到 dir/apkFile。失败会清掉半截文件并抛异常（带最后一次的错误信息）。
     *
     * @param mirrors 镜像前缀，按顺序尝试；originUrl 走直连（i == 0）
     */
    static void download(Context c, String originUrl, String tag, File dir, String apkFile,
                         String[] mirrors, Progress progress, Cancelled cancel, ConnSink sink)
            throws Exception {
        deleteQuietly(new File(dir, apkFile));
        deleteQuietly(new File(dir, apkFile + ".tmp"));
        String lastErr = null;
        for (int i = 0; i <= mirrors.length; i++) {
            if (cancel.cancelled()) throw new Exception("已取消");
            String src = sourceName(i, mirrors);
            String u = (i == 0) ? originUrl : mirrors[i - 1] + originUrl;
            progress.show("正在下载 " + tagWithV(tag), i == 0 ? "直连，正在连接…" : "切换镜像 " + src + "…", 0);
            File tmp = new File(dir, apkFile + ".tmp");
            if (tmp.exists() && !tmp.delete()) { }
            HttpURLConnection cn = null;
            FileOutputStream fos = null;
            try {
                cn = (HttpURLConnection) new URL(u).openConnection();
                sink.set(cn);
                if (cancel.cancelled()) throw new Exception("已取消");
                // 直连只在前面几秒试一下：超过 5 秒还没动静就直接换镜像，别让人干等（反馈 #43）
                boolean direct = (i == 0);
                cn.setConnectTimeout(direct ? 5000 : 8000);
                cn.setReadTimeout(direct ? 5000 : 20000);
                cn.setInstanceFollowRedirects(true);
                cn.setRequestProperty("User-Agent", "HZKnowledge-Android");
                int total = cn.getContentLength();
                InputStream is = cn.getInputStream();
                fos = new FileOutputStream(tmp);
                byte[] b = new byte[16384];
                int n, done = 0, lastPct = -1;
                long t0 = System.currentTimeMillis();
                while ((n = is.read(b)) > 0) {
                    if (cancel.cancelled()) throw new Exception("已取消");
                    if (direct && done == 0 && System.currentTimeMillis() - t0 > 5000) {
                        throw new Exception("直连太慢");
                    }
                    fos.write(b, 0, n);
                    done += n;
                    if (done < 150 * 1024 && System.currentTimeMillis() - t0 > (direct ? 8000 : 15000)) {
                        throw new Exception("连接太慢");
                    }
                    int pct = (total > 0) ? (int) (done * 100L / total) : -1;
                    if (pct != lastPct) {
                        lastPct = pct;
                        progress.show("正在下载 " + tagWithV(tag), progressText(done, total, src), pct);
                        if (cancel.cancelled()) throw new Exception("已取消");
                    }
                }
                is.close();
                fos.close();
                fos = null;
                if (total > 0 && done < total) throw new Exception("连接中断");
                if (done < 200 * 1024) throw new Exception("返回内容不是安装包");
                File dst = new File(dir, apkFile);
                if (cancel.cancelled()) throw new Exception("已取消");
                if (dst.exists() && !dst.delete()) { }
                if (!tmp.renameTo(dst)) throw new Exception("保存安装包失败");
                prefs(c).edit().putString("apk_tag", tag).apply();
                return;
            } catch (Exception e) {
                lastErr = e.getMessage();
                if (cancel.cancelled()) throw new Exception("已取消", e);
            } finally {
                if (fos != null) { try { fos.close(); } catch (Exception ignored) { } }
                deleteQuietly(tmp);
                if (cn != null) { try { cn.disconnect(); } catch (Exception ignored) { } }
            }
        }
        throw new Exception(lastErr == null ? "所有下载源都失败" : lastErr);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    private static String sourceName(int i, String[] mirrors) {
        if (i <= 0) return "直连";
        String s = mirrors[i - 1].replace("https://", "");
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static String progressText(long done, long total, String src) {
        if (total > 0) {
            return String.format(Locale.US, "%d%% · %.1f/%.1f MB · %s",
                    (int) (done * 100L / total), done / 1048576.0, total / 1048576.0, src);
        }
        return String.format(Locale.US, "%.1f MB · %s", done / 1048576.0, src);
    }

    private static String tagWithV(String tag) {
        if (tag == null || tag.length() == 0) return "";
        return (tag.startsWith("v") || tag.startsWith("V")) ? tag : "v" + tag;
    }

    private static void deleteQuietly(File f) {
        try { if (f != null && f.exists()) f.delete(); } catch (Exception ignored) { }
    }
}
