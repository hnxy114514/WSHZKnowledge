package com.lizard.hsknowledge;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

/**
 * 词书下载、解压、建索引：纯逻辑，不碰界面。
 * 进度通过 Progress 回调交给 MainActivity 去刷新那一行按钮。
 */
final class DictDownloader {
    interface Progress {
        void onProgress(String stage, int pct);
    }

    private DictDownloader() {
    }

    /** 带进度的下载。大小已知时按已读数算百分比，每 5% 才回调一次。 */
    static void fetchToFile(String url, File out, long expectSize, Progress p) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "HZKnowledge-Android");
            InputStream in = c.getInputStream();
            FileOutputStream fos = new FileOutputStream(out);
            int declared = c.getContentLength();
            long total = declared > 0 ? declared : expectSize;
            long got = 0;
            int last5 = -1;
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
                got += n;
                if (total > 0) {
                    int pct = (int) (got * 100 / total);
                    if (pct / 5 != last5) {
                        last5 = pct / 5;
                        p.onProgress("下载中", pct);
                    }
                }
            }
            fos.flush();
            fos.close();
            in.close();
            if (got < declared) throw new java.io.EOFException("文件不完整");
        } finally {
            try { c.disconnect(); } catch (Exception ignored) { }
        }
        if (out.length() < 1000) throw new Exception("文件不完整");
    }

    /** 解压 zip 里的第一个 JSON 到目标文件。 */
    static void extractZip(File zip, File json) throws Exception {
        java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(
                new BufferedInputStream(new FileInputStream(zip)));
        try {
            java.util.zip.ZipEntry e = zin.getNextEntry();
            if (e == null) throw new Exception("压缩包是空的");
            FileOutputStream fos = new FileOutputStream(json);
            byte[] buf = new byte[32 * 1024];
            int n;
            while ((n = zin.read(buf)) > 0) fos.write(buf, 0, n);
            fos.flush();
            fos.close();
        } finally {
            try { zin.close(); } catch (Exception ignored) { }
        }
    }

    /**
     * 扫一遍 JSON 记录每行的字节偏移与词头，写成 idx 文件。
     * 必须顺序流式扫，不能用 RandomAccessFile.readLine()（每字节一次 native 调用，19MB 词书要几十秒）。
     */
    static void buildIndex(File json, File idx, Progress p) throws Exception {
        ArrayList<String> words = new ArrayList<String>();
        ArrayList<Integer> offs = new ArrayList<Integer>();
        ArrayList<Integer> lens = new ArrayList<Integer>();

        final long total = json.length();
        final byte[] buf = new byte[64 * 1024];
        final byte[] line = new byte[64 * 1024];
        int lineLen = 0;
        long lineStart = 0;
        long pos = 0;
        int last5 = -1;

        InputStream raw = new BufferedInputStream(new FileInputStream(json), 64 * 1024);
        try {
            int n;
            while ((n = raw.read(buf)) > 0) {
                for (int i = 0; i < n; i++) {
                    byte c = buf[i];
                    if (c == '\n') {
                        String w = MainActivity.headOf(line, lineLen);
                        if (w != null) {
                            words.add(w);
                            offs.add((int) lineStart);
                            lens.add((int) (pos + i - lineStart + 1));
                        }
                        lineStart = pos + i + 1;
                        lineLen = 0;
                    } else if (lineLen < line.length) {
                        line[lineLen++] = c;
                    }
                }
                pos += n;
                if (total > 0) {
                    int pct = (int) (pos * 100 / total);
                    if (pct / 5 != last5) {
                        last5 = pct / 5;
                        p.onProgress("整理中", pct);
                    }
                }
            }
            if (lineLen > 0) {
                String w = MainActivity.headOf(line, lineLen);
                if (w != null) {
                    words.add(w);
                    offs.add((int) lineStart);
                    lens.add((int) (pos - lineStart));
                }
            }
        } finally {
            try { raw.close(); } catch (Exception ignored) { }
        }

        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(idx)));
        try {
            out.writeInt(0x48575A31);   // "HWZ1"
            out.writeInt(words.size());
            for (int i = 0; i < words.size(); i++) {
                MainActivity.wStr(out, words.get(i));
                out.writeInt(offs.get(i));
                out.writeInt(lens.get(i));
            }
            out.flush();
        } finally {
            out.close();
        }
    }
}
