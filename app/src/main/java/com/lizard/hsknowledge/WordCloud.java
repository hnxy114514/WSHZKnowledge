package com.lizard.hsknowledge;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * 背单词进度、打卡与「背到哪了」的云同步（坚果云 WebDAV）。
 *
 * 同步三类东西：
 *   ① 每本词书一个 .prog —— 间隔、到期日、复习次数、忘记次数；
 *   ② session.json —— 当前阶段、第几轮、第几个、主队列、重来池；
 *   ③ manifest.json —— 每本词书学了多少、打卡天数与记录。
 *
 * 两条实测出来的硬约束：
 *   · **只用 GET / PUT / DELETE**。Android 的 HttpURLConnection 拒绝 MKCOL、PROPFIND，
 *     一调就抛异常，表现是「账号没错但一直说连不上」。
 *   · **文件必须落在坚果云已有的文件夹里**。PUT 到 /dav/ 根目录返回 404，
 *     只有 /dav/<文件夹>/<文件> 才返回 201。
 *
 * 方向判断**按每本词书的已学词数**，逐本取更推进的那份，不看时间：
 *   云端某本更多 → 下那本；本地某本更多 → 上那本；两边一样就不动。
 * 这样「手机背 CET4、手表背高考」也不会互相覆盖。
 *
 * 这些方法都会发网络请求，**必须在后台线程调用**。返回 null 表示成功。
 * 邮箱与应用密码只存在本机 SharedPreferences，不写进仓库（见《工作要求》C3）。
 */
final class WordCloud {

    private static final String BASE = "https://dav.jianguoyun.com/dav/";
    private static final String PREFIX = "hsk_";
    private static final String MANIFEST = PREFIX + "manifest.json";
    private static final String SESSION  = PREFIX + "session.json";

    /** 坚果云每个账号默认都有的文件夹。 */
    static final String DEFAULT_FOLDER = "我的坚果云";

    private static final String K_EMAIL  = "cloud_email";
    private static final String K_PASS   = "cloud_pass";
    private static final String K_FOLDER = "cloud_folder";
    private static final String K_LAST   = "cloud_last";
    private static final String K_RESULT = "cloud_last_result";

    /** 最近一次拉取到的会话 JSON，UI 线程用 takePulled() 取走。 */
    private static String lastPulled;

    private WordCloud() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static boolean bound(Context c) {
        SharedPreferences p = prefs(c);
        return p.getString(K_EMAIL, "").length() > 0 && p.getString(K_PASS, "").length() > 0;
    }

    static String account(Context c) { return prefs(c).getString(K_EMAIL, ""); }

    static String folder(Context c) {
        String f = prefs(c).getString(K_FOLDER, "");
        return f.length() == 0 ? DEFAULT_FOLDER : f;
    }

    static String accountLabel(Context c) {
        String e = account(c);
        if (e.length() == 0) return "未绑定";
        int at = e.indexOf('@');
        return at > 1 ? e.substring(0, 1) + "***" + e.substring(at) : e;
    }

    static String lastSync(Context c) { return prefs(c).getString(K_LAST, ""); }

    static String lastResult(Context c) { return prefs(c).getString(K_RESULT, ""); }

    /** 绑定并验证：往目标文件夹 PUT 一个探测文件，能区分「密码错」和「文件夹不存在」。 */
    static String bind(Context c, String email, String pass, String folder) {
        String e = email == null ? "" : email.trim();
        String p = pass == null ? "" : pass.trim();
        String f = folder == null ? "" : folder.trim();
        if (e.length() == 0 || p.length() == 0) return "邮箱和应用密码都要填";
        if (f.length() == 0) f = DEFAULT_FOLDER;

        String base = dirUrl(f);
        int code = req("PUT", base + PREFIX + "probe.txt", e, p, utf8("probe"), null);
        if (code == 200 || code == 201 || code == 204) {
            req("DELETE", base + PREFIX + "probe.txt", e, p, null, null);
        } else if (code == 404) {
            return "云端没有「" + f + "」这个文件夹，换一个或先在坚果云里建一个";
        } else if (code == 401 || code == 403) {
            return "邮箱或应用密码不对";
        } else if (code == -1) {
            return "连不上坚果云，检查网络";
        } else {
            return "连接失败（HTTP " + code + "）";
        }

        prefs(c).edit().putString(K_EMAIL, e).putString(K_PASS, p).putString(K_FOLDER, f).apply();
        mark(c, "已绑定");
        return null;
    }

    static void unbind(Context c) {
        prefs(c).edit().remove(K_EMAIL).remove(K_PASS).apply();
    }

    /**
     * 双向同步，逐本取更推进的那份。
     * 返回 null = 成功；是拉是推看 lastResult()。
     */
    static String sync(Context c, File dictDir, String localSession) {
        if (!bound(c)) return "还没绑定坚果云";
        String e = account(c), p = prefs(c).getString(K_PASS, "");
        String base = dirUrl(c);

        JSONObject remote = safeObj(fetchText(base + MANIFEST, e, p, 200));
        JSONObject remoteLearned = remote.optJSONObject("learned");

        Map<String, Integer> local = localLearned(dictDir);
        TreeSet<String> all = new TreeSet<String>(local.keySet());
        if (remoteLearned != null) {
            Iterator<?> it = remoteLearned.keys();
            while (it.hasNext()) all.add(String.valueOf(it.next()));
        }

        int pulled = 0, pushed = 0, failCode = 0;
        for (String id : all) {
            int l = local.containsKey(id) ? local.get(id) : 0;
            int r = remoteLearned == null ? 0 : remoteLearned.optInt(id, 0);

            if (r > l) {
                byte[] d = fetchBytes(base + PREFIX + id + ".prog", e, p);
                if (d != null && writeAll(new File(dictDir, id + ".prog"), d)) pulled++;
            } else if (l > r) {
                byte[] d = readAll(new File(dictDir, id + ".prog"));
                if (d != null) {
                    int code = req("PUT", base + PREFIX + id + ".prog", e, p, d, null);
                    if (code >= 200 && code < 300) pushed++;
                    else if (failCode == 0) failCode = code;
                }
            }
        }

        // 打卡：云端更晚就以云端为准（天数、最后一天、最近 30 天记录一起）
        JSONObject rci = remote.optJSONObject("ci");
        if (rci != null && rci.optInt("last", 0) > prefs(c).getInt("word_ci_last", 0)) {
            prefs(c).edit()
                    .putInt("word_ci_last", rci.optInt("last", 0))
                    .putInt("word_ci_streak", rci.optInt("streak", 0))
                    .putString("word_ci_hist", rci.optString("hist", ""))
                    .apply();
        }

        // 会话：拉过就先用云端的（applySession 会校验词书）；
        // 没拉说明本地不落后，把「背到哪了」也推上去，换设备才接得上
        if (pulled > 0) {
            lastPulled = fetchText(base + SESSION, e, p, 200);
            // 云端更推进，学习节奏也跟着云端走
            int dn = remote.optInt("dailyNew", 0);
            if (dn > 0) prefs(c).edit().putInt("word_daily_new", dn).apply();
        } else if (localSession != null && localSession.length() > 0) {
            req("PUT", base + SESSION, e, p, utf8(localSession), null);
        }

        // 合并后的本地状态回写清单
        int mc = pushManifest(c, dictDir, e, p);
        if (mc != 0 && failCode == 0) failCode = mc;

        if (pulled == 0 && pushed == 0 && mc >= 200 && mc < 300) {
            mark(c, "已是最新");
            return null;
        }
        if (failCode != 0) {
            mark(c, "同步失败（HTTP " + failCode + "）");
            return "同步失败（HTTP " + failCode + "）";
        }
        mark(c, "拉 " + pulled + " 本 · 推 " + pushed + " 本");
        return null;
    }

    /** 只往上传（背完自动调用）：本地所有 .prog + 会话 + 清单。 */
    static String push(Context c, File dictDir, String sessionJson) {
        if (!bound(c)) return "还没绑定坚果云";
        String e = account(c), p = prefs(c).getString(K_PASS, "");
        String base = dirUrl(c);

        int ok = 0, failed = 0, failCode = 0;

        File[] progs = dictDir.listFiles(new java.io.FileFilter() {
            public boolean accept(File f) {
                return f.isFile() && f.getName().endsWith(".prog");
            }
        });
        if (progs != null) {
            for (File f : progs) {
                byte[] data = readAll(f);
                if (data == null) { failed++; continue; }
                int code = req("PUT", base + PREFIX + f.getName(), e, p, data, null);
                if (code >= 200 && code < 300) ok++;
                else { failed++; if (failCode == 0) failCode = code; }
            }
        }

        if (sessionJson != null && sessionJson.length() > 0) {
            int code = req("PUT", base + SESSION, e, p, utf8(sessionJson), null);
            if (code >= 200 && code < 300) ok++;
            else { failed++; if (failCode == 0) failCode = code; }
        }

        int mc = pushManifest(c, dictDir, e, p);
        if (mc >= 200 && mc < 300) ok++;
        else { failed++; if (failCode == 0) failCode = mc; }

        if (ok == 0 && failed > 0) {
            mark(c, "上传失败（HTTP " + failCode + "）");
            return "上传失败（HTTP " + failCode + "）";
        }
        mark(c, failed == 0 ? "已上传 " + ok + " 个文件" : "已上传 " + ok + " 个，失败 " + failed);
        return null;
    }

    /** 从云端拉回（整本覆盖），返回拉到的会话 JSON。 */
    static String pull(Context c, File dictDir) {
        if (!bound(c)) return null;
        String e = account(c), p = prefs(c).getString(K_PASS, "");
        pullAll(c, dictDir, e, p);
        return fetchText(dirUrl(c) + SESSION, e, p, 200);
    }

    static String takePulled() {
        String s = lastPulled;
        lastPulled = null;
        return s;
    }

    // ── 清单 ──────────────────────────────────────────────────

    /** 写清单：每本学了多少 + 打卡状态。返回 HTTP 码。 */
    private static int pushManifest(Context c, File dictDir, String e, String p) {
        try {
            JSONObject o = new JSONObject();
            JSONObject learned = new JSONObject();
            JSONArray books = new JSONArray();

            for (Map.Entry<String, Integer> en : localLearned(dictDir).entrySet()) {
                books.put(en.getKey());
                learned.put(en.getKey(), en.getValue());
            }
            JSONObject ci = new JSONObject();
            ci.put("last", prefs(c).getInt("word_ci_last", 0));
            ci.put("streak", prefs(c).getInt("word_ci_streak", 0));
            ci.put("hist", prefs(c).getString("word_ci_hist", ""));

            o.put("v", 3);
            o.put("books", books);
            o.put("learned", learned);
            o.put("ci", ci);
            // 学习节奏：每天新词数。哪边的进度更推进，就用哪边的配置
            o.put("dailyNew", prefs(c).getInt("word_daily_new", 10));

            return req("PUT", dirUrl(c) + MANIFEST, e, p, utf8(o.toString()), null);
        } catch (Throwable t) {
            return -1;
        }
    }

    private static void pullAll(Context c, File dictDir, String e, String p) {
        String base = dirUrl(c);
        JSONObject remote = safeObj(fetchText(base + MANIFEST, e, p, 200));
        JSONObject learned = remote.optJSONObject("learned");
        if (learned == null) {
            mark(c, "云端还没有进度");
            return;
        }

        int n = 0;
        Iterator<?> it = learned.keys();
        while (it.hasNext()) {
            String id = String.valueOf(it.next());
            byte[] d = fetchBytes(base + PREFIX + id + ".prog", e, p);
            if (d != null && writeAll(new File(dictDir, id + ".prog"), d)) n++;
        }

        JSONObject ci = remote.optJSONObject("ci");
        if (ci != null) {
            prefs(c).edit()
                    .putInt("word_ci_last", ci.optInt("last", 0))
                    .putInt("word_ci_streak", ci.optInt("streak", 0))
                    .putString("word_ci_hist", ci.optString("hist", ""))
                    .apply();
        }

        lastPulled = fetchText(base + SESSION, e, p, 200);
        int dn = remote.optInt("dailyNew", 0);
        if (dn > 0) prefs(c).edit().putInt("word_daily_new", dn).apply();
        mark(c, "已下载 " + n + " 本词书的进度");
    }

    // ── 统计 ──────────────────────────────────────────────────

    /** 每本词书的已学词数。键是词书 id。 */
    static Map<String, Integer> localLearned(File dictDir) {
        Map<String, Integer> m = new TreeMap<String, Integer>();
        File[] fs = dictDir.listFiles(new java.io.FileFilter() {
            public boolean accept(File f) {
                return f.isFile() && f.getName().endsWith(".prog");
            }
        });
        if (fs != null) {
            for (File f : fs) {
                String id = f.getName().substring(0, f.getName().length() - 5);
                m.put(id, learnedIn(f));
            }
        }
        return m;
    }

    /** 所有词书已学词数之和（页面上显示用）。 */
    static int progressTotal(Context c, File dictDir) {
        int sum = 0;
        for (int v : localLearned(dictDir).values()) sum += v;
        return sum;
    }

    /** 一个 .prog 里学过的词数：间隔 > 0 或复习次数 > 0。每词 8 字节。 */
    private static int learnedIn(File f) {
        byte[] d = readAll(f);
        if (d == null) return 0;
        int n = d.length / 8, c = 0;
        for (int i = 0; i < n; i++) {
            int interval = ((d[i * 8 + 1] & 0xFF) << 8) | (d[i * 8 + 2] & 0xFF);
            int reps = d[i * 8 + 5] & 0xFF;
            if (interval > 0 || reps > 0) c++;
        }
        return c;
    }

    // ── HTTP ──────────────────────────────────────────────────

    private static String dirUrl(Context c) { return dirUrl(folder(c)); }

    private static String dirUrl(String folder) {
        try {
            return BASE + URLEncoder.encode(folder, "UTF-8").replace("+", "%20") + "/";
        } catch (Throwable t) {
            return BASE + folder + "/";
        }
    }

    /** 只支持标准方法：GET / PUT / DELETE。返回 HTTP 码，-1 表示异常。 */
    private static int req(String method, String url, String email, String pass,
                           byte[] body, OutputStream out) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(12000);
            c.setReadTimeout(25000);
            c.setRequestProperty("Authorization", "Basic " + Base64.encodeToString(
                    (email + ":" + pass).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    Base64.NO_WRAP));
            c.setRequestProperty("Content-Type", "application/octet-stream");
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Length", String.valueOf(body.length));
                OutputStream o = c.getOutputStream();
                o.write(body);
                o.close();
            }
            int code = c.getResponseCode();
            if (out != null && code >= 200 && code < 300) {
                InputStream in = c.getInputStream();
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                in.close();
            }
            return code;
        } catch (Throwable t) {
            return -1;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String fetchText(String url, String e, String p, int expect) {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (req("GET", url, e, p, null, bo) != expect) return null;
        return new String(bo.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static byte[] fetchBytes(String url, String e, String p) {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (req("GET", url, e, p, null, bo) != 200) return null;
        return bo.toByteArray();
    }

    private static JSONObject safeObj(String json) {
        if (json == null) return new JSONObject();
        try {
            return new JSONObject(json);
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private static byte[] utf8(String s) {
        return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static void mark(Context c, String result) {
        String t = new SimpleDateFormat("MM-dd HH:mm", Locale.US).format(new Date());
        prefs(c).edit().putString(K_LAST, t).putString(K_RESULT, result).apply();
    }

    private static byte[] readAll(File f) {
        if (f == null || !f.exists() || f.length() <= 0 || f.length() > 2 * 1024 * 1024) return null;
        try {
            InputStream in = new FileInputStream(f);
            try {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) bo.write(buf, 0, len);
                return bo.toByteArray();
            } finally {
                try { in.close(); } catch (Throwable ignored) { }
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean writeAll(File f, byte[] data) {
        try {
            OutputStream out = new FileOutputStream(f);
            try {
                out.write(data);
                out.flush();
            } finally {
                try { out.close(); } catch (Throwable ignored) { }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
