package com.lizard.hsknowledge;

import java.io.*;
import java.net.*;
import java.nio.file.Files;

public class DownloadTest {
    public static void main(String[] args) throws Exception {
        URL.setURLStreamHandlerFactory(protocol -> !protocol.equals("mock") ? null : new URLStreamHandler() {
            protected URLConnection openConnection(URL url) {
                return new HttpURLConnection(url) {
                    public void connect() {}
                    public void disconnect() {}
                    public boolean usingProxy() { return false; }
                    public int getContentLength() { return 204800; }
                    public InputStream getInputStream() {
                        return new ByteArrayInputStream(new byte[url.getHost().equals("short") ? 4096 : 204800]);
                    }
                };
            }
        });
        File dir = Files.createTempDirectory(new File(args[0]).toPath(), "net").toFile();
        boolean[] cancel = {false};
        try {
            ApkUpdater.download(null, "mock://apk", "1", dir, "a.apk", new String[0],
                    (title, text, pct) -> cancel[0] = pct == 100, () -> cancel[0], c -> {});
            throw new AssertionError();
        } catch (Exception e) {
            if (!"已取消".equals(e.getMessage())) throw e;
        }
        boolean truncated = false;
        try {
            DictDownloader.fetchToFile("mock://short", new File(dir, "dict"), 0, (s, p) -> {});
        } catch (EOFException expected) { truncated = true; }
        System.out.println("APK published=" + new File(dir, "a.apk").exists() + ", truncated rejected=" + truncated);
        if (!cancel[0] || new File(dir, "a.apk").exists() || new File(dir, "a.apk.tmp").exists() || !truncated) throw new AssertionError();
    }
}
