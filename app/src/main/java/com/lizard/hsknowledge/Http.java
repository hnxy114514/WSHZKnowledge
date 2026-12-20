package com.lizard.hsknowledge;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 所有一次性 HTTP 请求的收口：超时、UA、错误码、读文本/字节、下载小文件。
 * MainActivity 里原来的 httpGetText / httpPost / downToFile 等只做转发，行为不变。
 */
final class Http {
    static final String UA = "HZKnowledge-Android";
    static final String GITHUB_ACCEPT = "application/vnd.github+json";

    private Http() {
    }

    static String getText(String url, String accept, int connectMs, int readMs) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setConnectTimeout(connectMs);
            cn.setReadTimeout(readMs);
            cn.setInstanceFollowRedirects(true);
            if (accept != null) cn.setRequestProperty("Accept", accept);
            cn.setRequestProperty("User-Agent", UA);
            return readText(cn.getInputStream());
        } finally {
            cn.disconnect();
        }
    }

    /** 有道：Accept 必须是 application/json，别的头它会直接 500。 */
    static String getTextDict(String url, int connectMs, int readMs) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setConnectTimeout(connectMs);
            cn.setReadTimeout(readMs);
            cn.setInstanceFollowRedirects(true);
            cn.setRequestProperty("Accept", "application/json");
            cn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko)");
            return readText(cn.getInputStream());
        } finally {
            cn.disconnect();
        }
    }

    static byte[] getBytes(String url, int connectMs, int readMs) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setConnectTimeout(connectMs);
            cn.setReadTimeout(readMs);
            cn.setInstanceFollowRedirects(true);
            cn.setRequestProperty("User-Agent", UA);
            return readAll(cn.getInputStream());
        } finally {
            cn.disconnect();
        }
    }

    /** 头像这类点缀资源：失败返回 null，不抛。 */
    static byte[] getBytesQuiet(String url, int connectMs, int readMs) {
        try {
            return getBytes(url, connectMs, readMs);
        } catch (Exception e) {
            return null;
        }
    }

    static String post(String url, String body, String contentType, String token, String scheme) throws Exception {
        return post(url, body, contentType, token, scheme, 10000, 15000);
    }

    /**
     * OAuth 专用：只走直连（绝不过镜像，device_code / token 交给第三方代理等于泄露），
     * 并且对「网络层抖动」重试 2 次（共 3 次）。业务错误不重试——重试也没用，还拖时间。
     *
     * 为什么要重试：朋友真机报过
     * `unexpected end of stream on com.android.okhttp.Address@xxx`，
     * 这是连接被中途掐断，再连一次往往就好了。以前只有一次机会。
     */
    static String postOAuth(String url, String body) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (attempt > 0) {
                try {
                    Thread.sleep(attempt == 1 ? 600L : 1500L);   // 短退避
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            try {
                return post(url, body, "application/x-www-form-urlencoded", null, "token",
                        8000, 12000);
            } catch (Exception e) {
                last = e;
                if (!isNetworkError(e)) throw e;   // 业务错误（HTTP 4xx 带 body）不再重试
            }
        }
        throw (last == null) ? new Exception("没连上 GitHub") : last;
    }

    /** 这条异常是不是「网络层」问题（可重试）。抽成 static 便于单测。 */
    static boolean isNetworkError(Throwable e) {
        if (e == null) return false;
        if (e instanceof java.io.IOException) return true;
        String s = (e.getMessage() == null) ? "" : e.getMessage();
        String low = s.toLowerCase(java.util.Locale.US);
        // post() 里 HTTP 错误是 "HTTP 400 ..." 这种；带状态码的当业务错误
        if (low.startsWith("http ") || low.matches("^http \\d{3}.*")) return false;
        return low.contains("stream") || low.contains("reset") || low.contains("closed")
                || low.contains("broken pipe") || low.contains("timeout")
                || low.contains("timed out") || low.contains("socket")
                || low.contains("econn") || low.contains("ehost") || low.contains("enotfound")
                || low.contains("unable to resolve host") || low.contains("failed to connect")
                || low.contains("network") || low.contains("unexpected end")
                || low.contains("okhttp");
    }

    private static String post(String url, String body, String contentType, String token,
                               String scheme, int connectMs, int readMs) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            cn.setRequestMethod("POST");
            cn.setConnectTimeout(connectMs);
            cn.setReadTimeout(readMs);
            cn.setDoOutput(true);
            cn.setFixedLengthStreamingMode(data.length);
            cn.setRequestProperty("Content-Type", contentType);
            cn.setRequestProperty("Accept", "application/json");
            cn.setRequestProperty("User-Agent", UA);
            if (token != null) cn.setRequestProperty("Authorization", scheme + " " + token);
            OutputStream os = cn.getOutputStream();
            os.write(data);
            os.close();
            int code = cn.getResponseCode();
            InputStream is = (code >= 400) ? cn.getErrorStream() : cn.getInputStream();
            return is == null ? "" : readText(is);
        } finally {
            cn.disconnect();
        }
    }

    /** GitHub 带 token 的 GET：4xx 把响应体带进异常，别只剩「加载失败」。 */
    static String getAuthed(String url, String token) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setConnectTimeout(8000);
            cn.setReadTimeout(12000);
            cn.setRequestProperty("Accept", GITHUB_ACCEPT);
            cn.setRequestProperty("User-Agent", UA);
            cn.setRequestProperty("Authorization", "token " + token);
            int code = cn.getResponseCode();
            InputStream is = (code >= 400) ? cn.getErrorStream() : cn.getInputStream();
            String s = is == null ? "" : readText(is);
            if (code >= 400) throw new Exception("HTTP " + code + (s.length() > 0 ? " " + s : ""));
            return s;
        } finally {
            cn.disconnect();
        }
    }

    /** 小文件下载（发音 10 KB、助记图 45 KB）：先写 .part，完整了再改名。 */
    static void downToFile(String url, File out) throws Exception {
        downToFile(url, out, 8000, 15000);
    }

    /**
     * star 状态查询：204 = 已 star，404 = 没 star。这两个是业务答案，不是错误，
     * 所以不能走 getAuthed（它把 4xx 一律当异常抛）。其它码才抛。
     */
    static boolean isStarred(String url, String token) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setRequestMethod("GET");
            cn.setConnectTimeout(8000);
            cn.setReadTimeout(12000);
            cn.setRequestProperty("Accept", GITHUB_ACCEPT);
            cn.setRequestProperty("User-Agent", UA);
            if (token != null) cn.setRequestProperty("Authorization", "token " + token);
            int code = cn.getResponseCode();
            if (code == 204) return true;
            if (code == 404) return false;
            InputStream is = (code >= 400) ? cn.getErrorStream() : cn.getInputStream();
            String s = is == null ? "" : readText(is);
            if (code >= 400) throw new Exception("HTTP " + code + (s.length() > 0 ? " " + s : ""));
            // 200 带 body 说明仓库存在但接口形态变了；保守当作未 star，别误放行
            return false;
        } finally {
            cn.disconnect();
        }
    }

    /**
     * 一键 star（PUT）/ 取消 star（DELETE）。成功返回 204。
     * 注意必须发一个空 body：不带 Content-Length 时部分网络栈会回 411。
     */
    static boolean setStar(String url, String token, boolean star) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            cn.setRequestMethod(star ? "PUT" : "DELETE");
            cn.setConnectTimeout(10000);
            cn.setReadTimeout(15000);
            cn.setRequestProperty("Accept", GITHUB_ACCEPT);
            cn.setRequestProperty("User-Agent", UA);
            cn.setRequestProperty("Content-Length", "0");
            if (token != null) cn.setRequestProperty("Authorization", "token " + token);
            if (star) {
                cn.setDoOutput(true);
                cn.setFixedLengthStreamingMode(0);
                cn.getOutputStream().close();
            }
            int code = cn.getResponseCode();
            if (code == 204 || code == 200) return true;
            InputStream is = (code >= 400) ? cn.getErrorStream() : cn.getInputStream();
            String s = is == null ? "" : readText(is);
            throw new Exception("HTTP " + code + (s.length() > 0 ? " " + s : ""));
        } finally {
            cn.disconnect();
        }
    }

    static void downToFile(String url, File out, int connectMs, int readMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(connectMs);
            c.setReadTimeout(readMs);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            int code = c.getResponseCode();
            if (code >= 400) throw new Exception("HTTP " + code);
            InputStream in = c.getInputStream();
            File tmp = new File(out.getAbsolutePath() + ".part");
            FileOutputStream fos = new FileOutputStream(tmp);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            fos.flush();
            fos.close();
            in.close();
            if (tmp.length() < 300) { tmp.delete(); throw new Exception("文件不完整"); }
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new Exception("写入失败");
        } finally {
            try { c.disconnect(); } catch (Exception ignored) { }
        }
    }

    private static String readText(InputStream is) throws Exception {
        return new String(readAll(is), StandardCharsets.UTF_8);
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = is.read(b)) > 0) bos.write(b, 0, n);
        is.close();
        return bos.toByteArray();
    }
}
