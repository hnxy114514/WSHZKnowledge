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
    private static final String CLEANUP_FILE = "CloudSync/cleanup.json";

    /** 坚果云每个账号默认都有的文件夹。 */
    static final String DEFAULT_FOLDER = "我的坚果云";

    private static final String K_EMAIL  = "cloud_email";
    private static final String K_PASS   = "cloud_pass";
    private static final String K_FOLDER = "cloud_folder";
    private static final String K_LAST   = "cloud_last";
    private static final String K_RESULT = "cloud_last_result";

    /** 最近一次拉取到的会话 JSON，UI 线程用 takePulled() 取走。 */
    private static String lastPulled;

    /** 最近一次同步拉下来的词书数量，UI 线程用 takePulledCount() 取走。 */
    private static int lastPulledBooks;

    /** 最近一次同步是否改动了「今日」数据（新词/复习/错词），UI 线程用它决定要不要重绘。 */
    private static boolean lastTodayChanged;

    /** 最近一次同步是否改动了学习节奏（每天新词/复习上限），UI 线程用它重绘设置页。 */
    private static boolean lastRhythmChanged;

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
        SharedPreferences.Editor ed = prefs(c).edit();
        ed.remove(K_EMAIL).remove(K_PASS);
        // 换账号：本机缓存的同步状态不能带到新账号，否则会把旧账号的清除时间戳、
        // 今日统计、错词清单当成新账号的。词书 .prog 属于本机学习进度，保留。
        for (String k : prefs(c).getAll().keySet()) {
            if (k.startsWith("word_cleared") || k.startsWith("word_new_ids_")
                    || k.startsWith("word_review_") || k.equals("word_new_day")
                    || k.equals("word_new_cnt") || k.equals("word_session")
                    || k.equals("word_sess_ts") || k.equals("word_ci_last")
                    || k.equals("word_ci_streak") || k.equals("word_ci_hist")) {
                ed.remove(k);
            }
        }
        ed.apply();
    }

    /**
     * 双向同步，逐本取更推进的那份。
     * 返回 null = 成功；是拉是推看 lastResult()。
     *
     * 安全约束：读清单失败（网络挂了、密码错）就整个放弃，绝不拿本地状态覆盖云端；
     * 清单回写用「本地 ∪ 云端取 max」，拉取失败时云端已有的进度也不会被清掉。
     */
    static synchronized String sync(Context c, File dictDir, String localSession) {
        lastPulled = null;
        lastPulledBooks = 0;
        lastTodayChanged = false;
        lastRhythmChanged = false;
        if (!bound(c)) return "还没绑定坚果云";
        String e = account(c), p = prefs(c).getString(K_PASS, "");
        String base = dirUrl(c);

        // 1. 读云端清单：200 = 有；404 = 云端还没建过；其他 = 失败，先别动任何云端文件
        int[] mcode = new int[1];
        byte[] mbody = fetchBytesWithCode(base + MANIFEST, e, p, mcode);
        if (mcode[0] != 200 && mcode[0] != 404) {
            mark(c, "同步失败（HTTP " + mcode[0] + "）");
            return "同步失败（HTTP " + mcode[0] + "）";
        }
        JSONObject remote = (mcode[0] == 200) ? safeObj(mbody) : new JSONObject();

        // 学习节奏（每天新词/复习上限）无条件跟着云端走：只改设置、没拉词书时也要同步。
        applyRhythm(c, remote);

        // 先处理「清空背诵记录」：一台设备清过，另一台必须跟着清；
        // 本地清了但云端还没清，也在这里把云端清掉——否则下次同步又被云端拉回来。
        applyCleared(c, dictDir, remote, base, e, p);

        Map<String, Integer> local = localLearned(dictDir);
        Map<String, Integer> remoteL = new TreeMap<String, Integer>();
        JSONObject remoteLearned = remote.optJSONObject("learned");
        if (remoteLearned != null) {
            Iterator<?> it = remoteLearned.keys();
            while (it.hasNext()) {
                String id = String.valueOf(it.next());
                remoteL.put(id, remoteLearned.optInt(id, 0));
            }
        }
        // 先执行「测试期预置词」的清理清单：把云端和本地的假进度一起归零。
        // 清单由种过词的那台设备写进云端，另一台设备（手机）读到后也会清，避免脏数据来回弹。
        applyCleanup(base, e, p, remote, local, dictDir, remoteL);

        // 今日统计（新词/复习/记住了/错词清单）也跨设备合并：换设备不丢当天记录。
        // 记下有没有真的变——变了但没拉词书时，UI 也要重绘，否则用户看到的是旧数字。
        JSONObject localToday = readToday(c);
        JSONObject today = mergeToday(localToday, remote.optJSONObject("today"));
        lastTodayChanged = !canonToday(localToday).equals(canonToday(today));
        applyToday(c, today);

        // 逐本统一合并：不再按「已学数大小」分叉。拉云端 → 逐词合并 → 写本地 → 必要时回写。
        TreeSet<String> all = new TreeSet<String>(local.keySet());
        all.addAll(remoteL.keySet());
        Map<String, Integer> learnedNow = new TreeMap<String, Integer>();
        int[] counters = new int[4];
        for (String id : all) mergeBook(base, e, p, dictDir, id, learnedNow, counters);
        int pulled = counters[0], pushed = counters[1], failCode = counters[3];

        // 打卡：云端更晚就以云端为准（天数、最后一天、最近 30 天记录一起）
        JSONObject rci = remote.optJSONObject("ci");
        if (rci != null && rci.optInt("last", 0) > prefs(c).getInt("word_ci_last", 0)) {
            prefs(c).edit()
                    .putInt("word_ci_last", rci.optInt("last", 0))
                    .putInt("word_ci_streak", rci.optInt("streak", 0))
                    .putString("word_ci_hist", rci.optString("hist", ""))
                    .apply();
        }

        // 会话：云端有进行中的、且比本地新，才拉云端；
        // 否则只有本地有进行中的才推上去——手机没背过，不能拿空会话把手表的覆盖掉
        int[] scode = new int[1];
        byte[] sbody = fetchBytesWithCode(base + SESSION, e, p, scode);
        String remoteSession = (scode[0] == 200 && sbody != null)
                ? new String(sbody, java.nio.charset.StandardCharsets.UTF_8) : null;
        long localTs = sessionTs(localSession);
        long remoteTs = sessionTs(remoteSession);
        if (remoteSession != null && sessionActive(remoteSession) && remoteTs > localTs) {
            lastPulled = remoteSession;
        } else if (localSession != null && sessionActive(localSession)
                && (remoteSession == null || !sessionActive(remoteSession) || localTs > remoteTs)) {
            req("PUT", base + SESSION, e, p, utf8(localSession), null);
        }

        // 清单以「这次实际落盘的 .prog 文件」为准，防止清单和文件对不上导致每次重复下载
        int mc = pushManifest(c, dictDir, e, p, learnedNow, remote.optJSONArray("cleanup"));
        if (mc < 200 || mc >= 300) {
            if (failCode == 0) failCode = mc;
        }

        if (failCode != 0) {
            mark(c, "同步失败（HTTP " + failCode + "）");
            return "同步失败（HTTP " + failCode + "）";
        }
        lastPulledBooks = pulled;
        if (pulled == 0 && pushed == 0) {
            if (lastTodayChanged) {
                mark(c, "今日数据已更新");
                return null;
            }
            mark(c, mcode[0] == 404 ? "云端还没有进度" : "已是最新");
            return null;
        }
        mark(c, "拉 " + pulled + " 本 · 推 " + pushed + " 本");
        return null;
    }

    /**
     * 只往上传（背完自动调用）：本地 .prog + 会话 + 清单。
     *
     * 先读云端清单：只推「本地不比云端旧」的书，清单也用两边 max 回写。
     * 手机上可能还停在旧进度（刚打开 App、云同步还没跑完），直接全量推会把
     * 手表刚背的进度覆盖掉——这是「背完切设备反而倒退」的第二个坑。
     */
    static synchronized String push(Context c, File dictDir, String sessionJson) {
        if (!bound(c)) return "还没绑定坚果云";
        String e = account(c), p = prefs(c).getString(K_PASS, "");
        String base = dirUrl(c);

        Map<String, Integer> remoteLearned = new TreeMap<String, Integer>();
        JSONObject remote = new JSONObject();
        int[] mcode = new int[1];
        byte[] mbody = fetchBytesWithCode(base + MANIFEST, e, p, mcode);
        if (mcode[0] == 200) {
            remote = safeObj(mbody);
        } else if (mcode[0] != 404) {
            mark(c, "上传失败（HTTP " + mcode[0] + "），云端清单读不到");
            return "上传失败（HTTP " + mcode[0] + "）";
        }

        // 清空记录也要先对齐，否则手机刚清的进度会被这里用本地旧数据盖回云端
        applyCleared(c, dictDir, remote, base, e, p);

        // 清空对齐后再读云端已学数（applyCleared 可能把某本改成 0）
        JSONObject rl = remote.optJSONObject("learned");
        if (rl != null) {
            Iterator<?> it = rl.keys();
            while (it.hasNext()) {
                String id = String.valueOf(it.next());
                remoteLearned.put(id, rl.optInt(id, 0));
            }
        }

        Map<String, Integer> local = localLearned(dictDir);
        applyCleanup(base, e, p, remote, local, dictDir, remoteLearned);
        // 背完自动上传时也把「今天」合并进去（手机端可能刚背过一半）
        applyToday(c, mergeToday(readToday(c), remote.optJSONObject("today")));
        // 云端打卡记录更新过就取过来，别用本地旧的覆盖云端
        JSONObject rci = remote.optJSONObject("ci");
        if (rci != null && rci.optInt("last", 0) > prefs(c).getInt("word_ci_last", 0)) {
            prefs(c).edit()
                    .putInt("word_ci_last", rci.optInt("last", 0))
                    .putInt("word_ci_streak", rci.optInt("streak", 0))
                    .putString("word_ci_hist", rci.optString("hist", ""))
                    .apply();
        }

        // 逐本统一合并（push 也先拉再合并）：本地旧数据不会盖掉云端更新的复习进度，
        // 只复习不涨已学数、云端词数不同、清单虚高这些情况都由 mergeBook 一处处理。
        Map<String, Integer> learnedNow = new TreeMap<String, Integer>();
        TreeSet<String> all = new TreeSet<String>(local.keySet());
        all.addAll(remoteLearned.keySet());
        int[] counters = new int[4];
        for (String id : all) mergeBook(base, e, p, dictDir, id, learnedNow, counters);
        int ok = counters[1], skipped = counters[2], failCode = counters[3];
        int failed = failCode != 0 ? 1 : 0;

        if (sessionJson != null && sessionJson.length() > 0) {
            // 云端有进行中的、不比本地旧的会话：别用本地的盖掉，留给对方续背
            int[] sc = new int[1];
            byte[] sb = fetchBytesWithCode(base + SESSION, e, p, sc);
            String remoteSession = (sc[0] == 200 && sb != null)
                    ? new String(sb, java.nio.charset.StandardCharsets.UTF_8) : null;
            boolean remoteWins = remoteSession != null && sessionActive(remoteSession)
                    && sessionTs(remoteSession) >= sessionTs(sessionJson);
            if (remoteWins) {
                skipped++;
            } else {
                int code = req("PUT", base + SESSION, e, p, utf8(sessionJson), null);
                if (code >= 200 && code < 300) ok++;
                else { failed++; if (failCode == 0) failCode = code; }
            }
        }

        // 清单以「这次实际落盘的 .prog 文件」为准
        int mc = pushManifest(c, dictDir, e, p, learnedNow, remote.optJSONArray("cleanup"));
        if (mc >= 200 && mc < 300) ok++;
        else { failed++; if (failCode == 0) failCode = mc; }

        if (ok == 0 && failed > 0) {
            mark(c, "上传失败（HTTP " + failCode + "）");
            return "上传失败（HTTP " + failCode + "）";
        }
        mark(c, skipped > 0
                ? "已上传 " + ok + " 个，跳过 " + skipped + " 本（云端更新）"
                : (failed == 0 ? "已上传 " + ok + " 个文件" : "已上传 " + ok + " 个，失败 " + failed));
        return null;
    }

    static String takePulled() {
        String s = lastPulled;
        lastPulled = null;
        return s;
    }

    static int takePulledCount() {
        int n = lastPulledBooks;
        lastPulledBooks = 0;
        return n;
    }

    /** 本次同步有没有改到「今日」数据；取走即清零。 */
    static boolean takeTodayChanged() {
        boolean v = lastTodayChanged;
        lastTodayChanged = false;
        return v;
    }

    /** 本次同步有没有改到学习节奏（每天新词/复习上限）；取走即清零。 */
    static boolean takeRhythmChanged() {
        boolean v = lastRhythmChanged;
        lastRhythmChanged = false;
        return v;
    }

    /** 把云端清单里的学习节奏应用到本地；和本地不同就记一笔，让 UI 重绘。
     *  本地有比云端更新的设置修改时间（word_rhythm_at）时，先不拿云端的旧值覆盖，
     *  等推送把本地的新设置传上去，否则「刚改完设置、同步一下又变回去」。 */
    private static void applyRhythm(Context c, JSONObject remote) {
        SharedPreferences pr = prefs(c);
        long remoteAt = remote.optLong("rhythmAt", 0);
        long localAt = pr.getLong("word_rhythm_at", 0);
        if (remoteAt < localAt) return;
        int dn = remote.optInt("dailyNew", 0);
        if (dn > 0 && dn != pr.getInt("word_daily_new", 10)) {
            pr.edit().putInt("word_daily_new", dn).apply();
            lastRhythmChanged = true;
        }
        int dr = remote.optInt("dailyReview", 0);
        if (dr > 0 && dr != pr.getInt("word_daily_review", 50)) {
            pr.edit().putInt("word_daily_review", dr).apply();
            lastRhythmChanged = true;
        }
    }

    /** 把「今日」对象规范化成字符串，用来判断合并前后有没有真的变化。 */
    private static String canonToday(JSONObject t) {
        if (t == null || t.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(t.optInt("day", 0)).append('|')
                .append(t.optInt("new", 0)).append('|')
                .append(t.optInt("review", 0)).append('|')
                .append(t.optInt("reviewTotal", 0));
        appendMap(sb, t.optJSONObject("newIds"));
        appendMap(sb, t.optJSONObject("miss"));
        return sb.toString();
    }

    private static void appendMap(StringBuilder sb, JSONObject m) {
        if (m == null) return;
        sb.append('#');
        java.util.TreeSet<String> keys = new java.util.TreeSet<String>();
        Iterator<?> it = m.keys();
        while (it.hasNext()) keys.add(String.valueOf(it.next()));
        for (String k : keys) {
            sb.append(k).append(':');
            JSONArray a = m.optJSONArray(k);
            if (a == null) continue;
            java.util.TreeSet<Integer> vals = new java.util.TreeSet<Integer>();
            for (int i = 0; i < a.length(); i++) vals.add(a.optInt(i));
            for (Integer v : vals) sb.append(v).append(',');
            sb.append(';');
        }
    }

    // ── 清空背诵记录 ──────────────────────────────────────────
    //
    // 清除是「写操作」，必须同步到云端；否则下一次 sync 发现云端 learned 更大，
    // 又整本拉回来——用户看到的就是「清完一同步，进度全回来了」。
    // 规则：每本书记一个清除时间戳（毫秒），云端 manifest 的 clearedAt 里存一份。
    //   - 云端时间戳更新 → 本地这本归零（.prog 字节全 0），不进重来池；
    //   - 本地时间戳更新 → 云端这本归零（PUT 全 0），清单 learned=0。
    // 时间戳只增不减；两边相等表示已对齐，什么也不做。

    private static final String CLEARED_KEY = "word_cleared";

    private static JSONObject localCleared(Context c) {
        try {
            return new JSONObject(prefs(c).getString(CLEARED_KEY, "{}"));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private static void saveCleared(Context c, JSONObject o) {
        prefs(c).edit().putString(CLEARED_KEY, o.toString()).apply();
    }

    /** 云端和本地的清除时间戳对齐；会把 remote 里的 learned/clearedAt 一并改好。 */
    private static void applyCleared(Context c, File dictDir, JSONObject remote,
                                     String base, String e, String p) {
        try {
            JSONObject localClear = localCleared(c);
            JSONObject remoteClear = remote.optJSONObject("clearedAt");
            if (remoteClear == null) remoteClear = new JSONObject();
            JSONObject remoteLearned = remote.optJSONObject("learned");
            if (remoteLearned == null) remoteLearned = new JSONObject();

            // 1) 云端清过这本、本地还没清 → 本地归零
            Iterator<?> it = remoteClear.keys();
            while (it.hasNext()) {
                String id = String.valueOf(it.next());
                long rt = remoteClear.optLong(id, 0);
                long lt = localClear.optLong(id, 0);
                if (rt > lt) {
                    zeroLocalBook(dictDir, id);
                    removeBookFromToday(c, id);
                    removeBookFromTodayJson(remote, id);
                    localClear.put(id, rt);
                    // 云端清单里也别再报旧数，否则主循环又按「云端更多」把清零后的文件拉回来
                    remoteLearned.put(id, 0);
                }
            }

            // 2) 本地清过这本、云端还没清 → 把云端也清掉
            Iterator<?> it2 = localClear.keys();
            while (it2.hasNext()) {
                String id = String.valueOf(it2.next());
                long lt = localClear.optLong(id, 0);
                long rt = remoteClear.optLong(id, 0);
                if (lt > rt) {
                    zeroCloudBook(base, e, p, id, dictDir);
                    remoteLearned.put(id, 0);
                    remoteClear.put(id, lt);
                    removeBookFromToday(c, id);
                    removeBookFromTodayJson(remote, id);
                    clearCloudSessionIf(base, e, p, id);
                }
            }

            remote.put("clearedAt", remoteClear);
            remote.put("learned", remoteLearned);
            saveCleared(c, localClear);
        } catch (Throwable ignored) {
            // 清空记录出问题不能拖垮整次同步；下次同步还会再试
        }
    }

    /** 把本地这本的 .prog 全部字节写 0（保留文件长度，词书索引不用动）。 */
    private static void zeroLocalBook(File dictDir, String id) {
        File f = new File(dictDir, id + ".prog");
        if (!f.exists()) return;
        byte[] d = readAll(f);
        if (d == null) return;
        boolean changed = false;
        for (int i = 0; i < d.length; i++) {
            if (d[i] != 0) {
                d[i] = 0;
                changed = true;
            }
        }
        if (changed) writeAll(f, d);
    }

    /** 把云端的这本 .prog 写 0；云端没有就删掉，避免另一台设备又拉回旧数据。 */
    private static void zeroCloudBook(String base, String e, String p, String id, File dictDir) {
        int[] code = new int[1];
        byte[] d = fetchBytesWithCode(base + PREFIX + id + ".prog", e, p, code);
        int len = (d != null) ? d.length : 0;
        if (len == 0) {
            byte[] l = readAll(new File(dictDir, id + ".prog"));
            if (l != null) len = l.length;
        }
        if (len <= 0) {
            req("DELETE", base + PREFIX + id + ".prog", e, p, null, null);
            return;
        }
        req("PUT", base + PREFIX + id + ".prog", e, p, new byte[len], null);
    }

    /** 云端会话如果是被清掉的那本书，删掉它，别让另一台设备续上旧进度。 */
    private static void clearCloudSessionIf(String base, String e, String p, String id) {
        int[] code = new int[1];
        byte[] b = fetchBytesWithCode(base + SESSION, e, p, code);
        if (code[0] != 200 || b == null) return;
        JSONObject o = safeObj(b);
        if (id.equals(o.optString("book", ""))) {
            req("DELETE", base + SESSION, e, p, null, null);
        }
    }

    /** 从云端清单的 today 里去掉这本书——不然合并时又把旧错词/旧新词并回来。 */
    private static void removeBookFromTodayJson(JSONObject remote, String id) {
        try {
            JSONObject t = remote.optJSONObject("today");
            if (t == null) return;
            JSONObject newIds = t.optJSONObject("newIds");
            if (newIds != null) newIds.remove(id);
            JSONObject miss = t.optJSONObject("miss");
            if (miss != null) miss.remove(id);
            remote.put("today", t);
        } catch (Throwable ignored) {
        }
    }

    /** 从「今天」的本地记录里去掉这本书，并把今日新词数减回去。 */
    private static void removeBookFromToday(Context c, String id) {
        SharedPreferences pr = prefs(c);
        int removedNew = arrLen(pr.getString("word_new_ids_" + id, ""));
        SharedPreferences.Editor ed = pr.edit()
                .remove("word_new_ids_" + id)
                .remove("word_review_" + id);
        if (pr.getInt("word_new_day", 0) == localDay()) {
            ed.putInt("word_new_cnt", Math.max(0, pr.getInt("word_new_cnt", 0) - removedNew));
        }
        ed.apply();
    }

    private static int arrLen(String json) {
        if (json == null || json.length() == 0) return 0;
        try {
            return new JSONArray(json).length();
        } catch (Throwable t) {
            return 0;
        }
    }

    // ── 清单 ──────────────────────────────────────────────────

    /** 写清单：每本学了多少 + 打卡状态。返回 HTTP 码。 */
    private static int pushManifest(Context c, File dictDir, String e, String p) {
        return pushManifest(c, dictDir, e, p, localLearned(dictDir), null);
    }

    /** 写清单，用调用方合并好的「每本已学词数」，避免覆盖掉云端更推进的数据。
     *  cleanup = 需要保留的清理清单（跨设备清假进度用），原样写回。 */
    private static int pushManifest(Context c, File dictDir, String e, String p,
                                    Map<String, Integer> learnedMap, JSONArray cleanup) {
        try {
            JSONObject o = new JSONObject();
            JSONObject learned = new JSONObject();
            JSONArray books = new JSONArray();

            for (Map.Entry<String, Integer> en : learnedMap.entrySet()) {
                books.put(en.getKey());
                learned.put(en.getKey(), en.getValue());
            }
            JSONObject ci = new JSONObject();
            ci.put("last", prefs(c).getInt("word_ci_last", 0));
            ci.put("streak", prefs(c).getInt("word_ci_streak", 0));
            ci.put("hist", prefs(c).getString("word_ci_hist", ""));

            o.put("v", 3);
            // 今日统计：新词/复习数、今日新学词号、今日没记住清单（跨设备合并用）
            JSONObject today = readToday(c);
            if (today.length() > 0) o.put("today", today);
            o.put("books", books);
            o.put("learned", learned);
            o.put("ci", ci);
            // 学习节奏：每天新词数、每天复习上限（带修改时间，旧设置不覆盖新设置）
            o.put("dailyNew", prefs(c).getInt("word_daily_new", 10));
            o.put("dailyReview", prefs(c).getInt("word_daily_review", 50));
            o.put("rhythmAt", prefs(c).getLong("word_rhythm_at", 0));
            // 清空背诵记录的时间戳：另一台设备凭它把本地也清掉，避免又拉回旧进度
            JSONObject cleared = localCleared(c);
            if (cleared.length() > 0) o.put("clearedAt", cleared);
            if (cleanup != null && cleanup.length() > 0) o.put("cleanup", cleanup);

            return req("PUT", dirUrl(c) + MANIFEST, e, p, utf8(o.toString()), null);
        } catch (Throwable t) {
            return -1;
        }
    }

    // ── 测试期预置词清理 ──────────────────────────────────────

    /**
     * 把「哪些书的哪些词是测试包种下的假进度」写进云端清单。
     * 清单只增不减（幂等），每台设备 sync / push 时都会读一次，
     * 保证脏数据不会在手表和手机之间来回弹。
     */
    static synchronized boolean stageCleanup(Context c, File dictDir, Map<String, int[]> items) {
        if (!bound(c) || items == null || items.isEmpty()) return true;
        try {
            String e = account(c), p = prefs(c).getString(K_PASS, "");
            String base = dirUrl(c);
            int[] mcode = new int[1];
            byte[] mbody = fetchBytesWithCode(base + MANIFEST, e, p, mcode);
            if (mcode[0] != 200 && mcode[0] != 404) return false;
            JSONObject man = (mcode[0] == 200) ? safeObj(mbody) : new JSONObject();
            JSONArray arr = man.optJSONArray("cleanup");
            if (arr == null) arr = new JSONArray();
            for (Map.Entry<String, int[]> en : items.entrySet()) {
                String book = en.getKey();
                JSONObject entry = null;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && book.equals(o.optString("book"))) { entry = o; break; }
                }
                if (entry == null) {
                    entry = new JSONObject();
                    entry.put("book", book);
                    entry.put("ids", new JSONArray());
                    arr.put(entry);
                }
                JSONArray ids = entry.optJSONArray("ids");
                if (ids == null) { ids = new JSONArray(); entry.put("ids", ids); }
                for (int num : en.getValue()) {
                    boolean exists = false;
                    for (int i = 0; i < ids.length(); i++) if (ids.optInt(i) == num) { exists = true; break; }
                    if (!exists) ids.put(num);
                }
            }
            man.put("cleanup", arr);
            int code = req("PUT", base + MANIFEST, e, p, utf8(man.toString()), null);
            // 另外存一份独立文件：旧版客户端只认 manifest，会把 cleanup 字段整个重写掉；
            // 独立文件不归它们管，清理清单永远丢不了。
            req("PUT", base + CLEANUP_FILE, e, p, utf8(arr.toString()), null);
            return code >= 200 && code < 300;
        } catch (Throwable t) {
            return false;
        }
    }

    /** sync / push 之前先执行一次清理：云端和本地对应 .prog 的种子词归零。 */
    private static void applyCleanup(String base, String e, String p, JSONObject remote,
                                     Map<String, Integer> local, File dictDir,
                                     Map<String, Integer> remoteLearned) {
        JSONArray arr = null;
        int[] cc = new int[1];
        byte[] cf = fetchBytesWithCode(base + CLEANUP_FILE, e, p, cc);
        if (cc[0] == 200 && cf != null) {
            try { arr = new JSONArray(new String(cf, "UTF-8")); } catch (Throwable t) { arr = null; }
        }
        if (arr == null) arr = remote.optJSONArray("cleanup");
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String id = o.optString("book", "");
            JSONArray ids = o.optJSONArray("ids");
            if (id.length() == 0 || ids == null || ids.length() == 0) continue;

            // 云端：拉下来 → 归零 → 只有真改动了才推回去（稳态下云端早已干净，省流量）
            int[] code = new int[1];
            byte[] d = fetchBytesWithCode(base + PREFIX + id + ".prog", e, p, code);
            if (code[0] == 200 && d != null) {
                boolean changed = false;
                for (int k = 0; k < ids.length(); k++) changed |= zeroWord(d, ids.optInt(k));
                if (changed) {
                    int put = req("PUT", base + PREFIX + id + ".prog", e, p, d, null);
                    if (put >= 200 && put < 300) {
                        remoteLearned.put(id, WordProgress.learnedCount(d, d.length / WordProgress.PER));
                    }
                }
            }

            // 本地：同样归零，免得「本地还没清、云端已清」时把假数据又推上去
            File lf = new File(dictDir, id + ".prog");
            byte[] ld = readAll(lf);
            if (ld != null) {
                boolean changed = false;
                for (int k = 0; k < ids.length(); k++) changed |= zeroWord(ld, ids.optInt(k));
                if (changed && writeAll(lf, ld)) {
                    local.put(id, WordProgress.learnedCount(ld, ld.length / WordProgress.PER));
                }
            }
        }
    }

    /** 把一个词的进度清零；返回是否真的改动过。 */
    private static boolean zeroWord(byte[] prog, int i) {
        if (i < 0 || i * WordProgress.PER + WordProgress.PER > prog.length) return false;
        boolean dirty = WordProgress.interval(prog, i) != 0 || WordProgress.due(prog, i) != 0
                || WordProgress.reps(prog, i) != 0 || WordProgress.lapse(prog, i) != 0;
        WordProgress.setInterval(prog, i, 0);
        WordProgress.setDue(prog, i, 0);
        WordProgress.setReps(prog, i, 0);
        WordProgress.setLapse(prog, i, 0);
        return dirty;
    }

    // ── 今日统计（跨设备） ────────────────────────────────────
    // 本地 prefs 里的「今天」：新词数、复习数、今日新学词号、今日没记住清单。
    // sync / push 时和云端 manifest 的 today 块合并，换设备才有同一份当天记录。

    /** 本地日号，口径必须和 MainActivity.todayDay() 一样。 */
    private static int localDay() {
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        long now = System.currentTimeMillis();
        return (int) ((now + tz.getOffset(now)) / 86400000L);
    }

    /** 把本地 prefs 的「今天」读成 JSON；没有今天的记录就返回空对象。 */
    static JSONObject readToday(Context c) {
        JSONObject t = new JSONObject();
        try {
            int today = localDay();
            int nd = prefs(c).getInt("word_new_day", 0);
            // 复习计数写在 word_review_done_day，不能拿「错词清单日」word_review_day 来判断，
            // 否则错词清单一空，今天复习过的数就会被当成 0 清掉。
            int rd = prefs(c).getInt("word_review_done_day", 0);
            int rtd = prefs(c).getInt("word_review_total_day", 0);
            if (nd != today && rd != today && rtd != today) return t;
            t.put("day", today);
            t.put("new", nd == today ? prefs(c).getInt("word_new_cnt", 0) : 0);
            t.put("review", rd == today ? prefs(c).getInt("word_review_done_cnt", 0) : 0);
            t.put("reviewTotal", rtd == today ? prefs(c).getInt("word_review_total", 0) : 0);
            JSONObject newIds = new JSONObject();
            JSONObject miss = new JSONObject();
            for (Map.Entry<String, ?> en : prefs(c).getAll().entrySet()) {
                String k = en.getKey();
                if (!(en.getValue() instanceof String)) continue;
                if (k.startsWith("word_new_ids_")) {
                    JSONArray a = safeArr((String) en.getValue());
                    if (a != null && a.length() > 0) newIds.put(k.substring(13), a);
                } else if (k.startsWith("word_review_") && !isTodayScalar(k)
                        && !k.startsWith("word_review_day_")) {
                    // 每本词书的错词清单带自己的日期，昨天的清单不能当成今天的同步出去
                    String book = k.substring(12);
                    int bookDay = prefs(c).getInt("word_review_day_" + book, today);
                    if (bookDay != today) continue;
                    JSONArray a = safeArr((String) en.getValue());
                    if (a != null && a.length() > 0) miss.put(book, a);
                }
            }
            t.put("newIds", newIds);
            t.put("miss", miss);
        } catch (Throwable ignored) { }
        return t;
    }

    private static boolean isTodayScalar(String k) {
        return k.equals("word_review_day") || k.equals("word_review_done_day")
                || k.equals("word_review_done_cnt") || k.equals("word_review_total")
                || k.equals("word_review_total_day");
    }

    private static JSONArray safeArr(String s) {
        try {
            return new JSONArray(s);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 合并两份 today：day 不同取新的；同一天计数取大、清单取并集。 */
    static JSONObject mergeToday(JSONObject a, JSONObject b) {
        if (a == null || a.length() == 0) return b;
        if (b == null || b.length() == 0) return a;
        int da = a.optInt("day", 0), db = b.optInt("day", 0);
        if (da == 0) return b;
        if (db == 0) return a;
        if (da != db) return da > db ? a : b;
        try {
            JSONObject out = new JSONObject();
            out.put("day", da);
            JSONObject newIds = unionMap(a.optJSONObject("newIds"), b.optJSONObject("newIds"));
            int unionNew = countIds(newIds);
            // 两台设备同一天各背一半时，单取 max 会少算；用并集词数兜底
            // （旧版没记清单时并集是 0，max 仍然有效）
            out.put("new", Math.max(Math.max(a.optInt("new", 0), b.optInt("new", 0)), unionNew));
            out.put("review", Math.max(a.optInt("review", 0), b.optInt("review", 0)));
            out.put("reviewTotal", Math.max(a.optInt("reviewTotal", 0), b.optInt("reviewTotal", 0)));
            out.put("newIds", newIds);
            out.put("miss", unionMap(a.optJSONObject("miss"), b.optJSONObject("miss")));
            return out;
        } catch (Throwable t) {
            return a;
        }
    }

    /** 数一个 {书: [词号]} 里所有词号的总数。 */
    private static int countIds(JSONObject m) {
        if (m == null) return 0;
        int c = 0;
        Iterator<?> it = m.keys();
        while (it.hasNext()) {
            JSONArray a = m.optJSONArray(String.valueOf(it.next()));
            if (a != null) c += a.length();
        }
        return c;
    }

    /** 两个 {书: [词号]} 按书取并集去重。 */
    private static JSONObject unionMap(JSONObject a, JSONObject b) throws Exception {
        JSONObject out = new JSONObject();
        java.util.LinkedHashSet<String> books = new java.util.LinkedHashSet<String>();
        if (a != null) {
            Iterator<?> it = a.keys();
            while (it.hasNext()) books.add(String.valueOf(it.next()));
        }
        if (b != null) {
            Iterator<?> it = b.keys();
            while (it.hasNext()) books.add(String.valueOf(it.next()));
        }
        for (String book : books) {
            JSONArray outArr = new JSONArray();
            java.util.TreeSet<Integer> seen = new java.util.TreeSet<Integer>();
            addIds(seen, a == null ? null : a.optJSONArray(book));
            addIds(seen, b == null ? null : b.optJSONArray(book));
            for (Integer v : seen) outArr.put(v);
            if (outArr.length() > 0) out.put(book, outArr);
        }
        return out;
    }

    private static void addIds(java.util.TreeSet<Integer> seen, JSONArray a) {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) {
            int v = a.optInt(i, -1);
            if (v >= 0) seen.add(v);
        }
    }

    /** 把合并好的 today 写回本地 prefs（只应用今天的；跨天直接丢弃）。 */
    static void applyToday(Context c, JSONObject t) {
        if (t == null) return;
        int day = t.optInt("day", 0);
        if (day != localDay()) return;
        try {
            SharedPreferences.Editor ed = prefs(c).edit();
            ed.putInt("word_new_day", day).putInt("word_new_cnt", t.optInt("new", 0));
            ed.putInt("word_review_day", day)
                    .putInt("word_review_done_day", day)
                    .putInt("word_review_done_cnt", t.optInt("review", 0))
                    .putInt("word_review_total_day", day)
                    .putInt("word_review_total", t.optInt("reviewTotal", 0));
            JSONObject newIds = t.optJSONObject("newIds");
            if (newIds != null) {
                Iterator<?> it = newIds.keys();
                while (it.hasNext()) {
                    String book = String.valueOf(it.next());
                    JSONArray a = newIds.optJSONArray(book);
                    if (a != null) ed.putString("word_new_ids_" + book, a.toString());
                }
            }
            JSONObject miss = t.optJSONObject("miss");
            if (miss != null) {
                Iterator<?> it = miss.keys();
                while (it.hasNext()) {
                    String book = String.valueOf(it.next());
                    JSONArray a = miss.optJSONArray(book);
                    if (a != null) {
                        ed.putString("word_review_" + book, a.toString());
                        ed.putInt("word_review_day_" + book, day);   // 清单自己的日期
                    }
                }
            }
            // 今天清单里没有的书：清掉「今天」的旧残留，别把昨天的清单串到明天
            for (Map.Entry<String, ?> en : prefs(c).getAll().entrySet()) {
                String k = en.getKey();
                if (k.startsWith("word_review_day_")) {          // 这些是 int 值
                    if (miss == null || !miss.has(k.substring(16))) ed.remove(k);
                    continue;
                }
                if (!(en.getValue() instanceof String)) continue;
                if (k.startsWith("word_new_ids_") && (newIds == null || !newIds.has(k.substring(13)))) {
                    ed.remove(k);
                }
                if (k.startsWith("word_review_") && !isTodayScalar(k)
                        && (miss == null || !miss.has(k.substring(12)))) {
                    ed.remove(k);
                }
            }
            ed.apply();
        } catch (Throwable ignored) { }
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

    /** 逐本合并一本词书的进度：拉云端 → 逐词合并 → 写本地 → 必要时回写云端。
     *  所有分支都走这里，不再按「已学数大小」分叉：只复习不涨数、云端词数不同、
     *  清单比文件虚高，这些问题在「统一合并 + 以文件为准」下都不存在。
     *  counters = {pulled, pushed, skipped, failCode}。 */
    private static void mergeBook(String base, String e, String p, File dictDir, String id,
                                  Map<String, Integer> learnedOut, int[] counters) {
        File lf = new File(dictDir, id + ".prog");
        byte[] localP = readAll(lf);
        int[] code = new int[1];
        byte[] remoteP = fetchBytesWithCode(base + PREFIX + id + ".prog", e, p, code);
        if (code[0] != 200 && code[0] != 404) {
            if (counters[3] == 0) counters[3] = code[0];
            if (localP != null) learnedOut.put(id, WordProgress.learnedCount(localP, localP.length / WordProgress.PER));
            return;
        }
        if (code[0] == 404 || remoteP == null) {
            // 云端还没有这本：本地有就补传
            if (localP != null) {
                int pc = req("PUT", base + PREFIX + id + ".prog", e, p, localP, null);
                if (pc >= 200 && pc < 300) counters[1]++;
                else if (counters[3] == 0) counters[3] = pc;
                learnedOut.put(id, WordProgress.learnedCount(localP, localP.length / WordProgress.PER));
            }
            return;
        }
        // 两边的词数可能不同（词书更新过）：以长的那份为底，短的那份并进去
        byte[] merged;
        if (localP == null) {
            merged = remoteP.clone();
        } else if (remoteP.length >= localP.length) {
            merged = remoteP.clone();
            WordProgress.mergeInto(merged, localP);
        } else {
            merged = localP.clone();
            WordProgress.mergeInto(merged, remoteP);
        }
        if (localP == null || !java.util.Arrays.equals(merged, localP)) {
            if (writeAll(lf, merged)) counters[0]++;
        }
        if (!java.util.Arrays.equals(merged, remoteP)) {
            int pc = req("PUT", base + PREFIX + id + ".prog", e, p, merged, null);
            if (pc >= 200 && pc < 300) counters[1]++;
            else if (counters[3] == 0) counters[3] = pc;
        }
        learnedOut.put(id, WordProgress.learnedCount(merged, merged.length / WordProgress.PER));
    }

    /** 所有词书已学词数之和（页面上显示用）。 */
    static int progressTotal(Context c, File dictDir) {
        int sum = 0;
        for (int v : localLearned(dictDir).values()) sum += v;
        return sum;
    }

    /** 一个 .prog 里学过的词数：间隔 > 0 或复习次数 > 0。每词 8 字节，格式见 WordProgress。 */
    private static int learnedIn(File f) { return WordProgress.learnedInFile(f); }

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

    /** GET 一个文件：返回 body（非 200 为 null），code[0] 写 HTTP 码，-1 表示异常。 */
    private static byte[] fetchBytesWithCode(String url, String e, String p, int[] code) {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        code[0] = req("GET", url, e, p, null, bo);
        return code[0] == 200 ? bo.toByteArray() : null;
    }

    /** 会话是不是「背到一半」：队列还有没走完的词。 */
    private static boolean sessionActive(String json) {
        if (json == null) return false;
        try {
            JSONObject o = new JSONObject(json);
            JSONArray q = o.optJSONArray("queue");
            if (q == null || q.length() == 0) return false;
            return o.optInt("pos", 0) < q.length();
        } catch (Throwable t) {
            return false;
        }
    }

    private static long sessionTs(String json) {
        if (json == null) return 0;
        try {
            return new JSONObject(json).optLong("ts", 0);
        } catch (Throwable t) {
            return 0;
        }
    }

    private static JSONObject safeObj(byte[] b) {
        if (b == null) return new JSONObject();
        try {
            return new JSONObject(new String(b, java.nio.charset.StandardCharsets.UTF_8));
        } catch (Throwable t) {
            return new JSONObject();
        }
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
