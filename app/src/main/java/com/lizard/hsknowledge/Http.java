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
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        try {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            cn.setRequestMethod("POST");
            cn.setConnectTimeout(10000);
            cn.setReadTimeout(15000);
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
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(8000);
            c.setReadTimeout(15000);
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
