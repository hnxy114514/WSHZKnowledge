package com.lizard.hsknowledge;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 科目包安装：校验 sha256 → 解压到临时目录 → 原子替换旧目录。失败不能破坏原件。
 *  同时支持文件与 InputStream（APK seed 直接从 assets 流式解压，不落临时 zip）。 */
final class SubjectPackInstaller {
    interface Progress { void on(String stage, int pct); }

    private SubjectPackInstaller() { }

    static String sha256(byte[] data) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        md.update(data);
        StringBuilder sb = new StringBuilder(64);
        for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    static String sha256(File f) throws Exception {
        InputStream in = new BufferedInputStream(new FileInputStream(f), 32 * 1024);
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[32 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder(64);
            for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } finally {
            try { in.close(); } catch (Exception ignored) { }
        }
    }

    static byte[] readAll(InputStream in) throws Exception {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[32 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            try { in.close(); } catch (Exception ignored) { }
        }
    }

    /** 只允许解到 targetDir 内：拒绝绝对路径、..、反斜杠。 */
    private static File safeChild(File root, String name) throws Exception {
        if (name == null || name.length() == 0 || name.startsWith("/") || name.indexOf('\\') >= 0
                || name.indexOf('\0') >= 0) throw new Exception("压缩包路径非法");
        for (String part : name.split("/")) if ("..".equals(part)) throw new Exception("压缩包路径非法");
        File f = new File(root, name);
        String rootPath = root.getCanonicalPath();
        String fPath = f.getCanonicalPath();
        if (!fPath.equals(rootPath) && !fPath.startsWith(rootPath + File.separator)) {
            throw new Exception("压缩包路径越界");
        }
        return f;
    }

    static void extractToDir(File zip, File dir) throws Exception {
        InputStream raw = new BufferedInputStream(new FileInputStream(zip), 32 * 1024);
        try { extractToDir(raw, dir); } finally { try { raw.close(); } catch (Exception ignored) { } }
    }

    /** ZipInputStream 会关掉入参流；调用方负责关闭。清空目标目录后解压。 */
    static void extractToDir(InputStream zipIn, File dir) throws Exception {
        SubjectStore.deleteTree(dir);
        dir.mkdirs();
        ZipInputStream zin = new ZipInputStream(new BufferedInputStream(zipIn, 32 * 1024));
        try {
            ZipEntry e;
            byte[] buf = new byte[32 * 1024];
            int entries = 0;
            while ((e = zin.getNextEntry()) != null) {
                File out = safeChild(dir, e.getName());
                if (e.isDirectory()) {
                    out.mkdirs();
                } else {
                    File parent = out.getParentFile();
                    if (parent != null) parent.mkdirs();
                    FileOutputStream fos = new FileOutputStream(out);
                    try {
                        int n;
                        while ((n = zin.read(buf)) > 0) fos.write(buf, 0, n);
                        fos.flush();
                    } finally {
                        fos.close();
                    }
                }
                entries++;
                if (entries > 20000) throw new Exception("压缩包条目太多");
            }
        } finally {
            try { zin.close(); } catch (Exception ignored) { }
        }
    }

    /** 统一安装 byte[]（下载的 zip 与 APK seed 都走这里）。 */
    static void installBytes(byte[] zip, File dst, String expectedSha, int expectedRev, Progress p) throws Exception {
        if (p == null) p = new Progress() { public void on(String s, int n) { } };
        if (expectedSha != null && expectedSha.length() > 0) {
            p.on("校验中", 0);
            String got = sha256(zip);
            if (!expectedSha.equalsIgnoreCase(got)) throw new Exception("文件校验不一致，请重新下载");
        }
        File parent = dst.getParentFile();
        if (parent != null && !parent.isDirectory()) parent.mkdirs();
        File tmp = new File(parent, ".install_" + dst.getName());
        File bak = new File(parent, ".old_" + dst.getName());
        p.on("解压中", 0);
        try {
            extractToDir(new ByteArrayInputStream(zip), tmp);
            if (!new File(tmp, "subject.json").isFile()
                    || !new File(tmp, "knowledge/nodes.json").isFile()) {
                throw new Exception("压缩包里不是科目包");
            }
            if (expectedRev > 0) {
                int got = SubjectStore.readRevFromDir(tmp);
                if (got != expectedRev) throw new Exception("科目包版本不一致");
            }
            SubjectStore.deleteTree(bak);
            if (dst.exists() && !dst.renameTo(bak)) throw new Exception("旧科目文件正在使用");
            if (!tmp.renameTo(dst)) {
                if (bak.exists()) bak.renameTo(dst);
                throw new Exception("无法保存科目文件");
            }
            SubjectStore.deleteTree(bak);
            p.on("完成", 100);
        } catch (Exception e) {
            SubjectStore.deleteTree(tmp);
            if (!dst.exists() && bak.exists()) bak.renameTo(dst);
            throw e;
        }
    }

    /** 安装到 dst（dst 原样保留到新包完整解出、校验过之后）。 */
    static void install(File zip, File dst, String expectedSha, int expectedRev, Progress p) throws Exception {
        InputStream in = new FileInputStream(zip);
        byte[] all = readAll(in);
        installBytes(all, dst, expectedSha, expectedRev, p);
    }

    /** APK seed 包：从 assets 的 InputStream 直接读入内存（最多约 1MB）→ 校验 → 解压，不在私有目录留 zip。 */
    static void installFromStream(InputStream zip, File dst, String expectedSha, int expectedRev, Progress p) throws Exception {
        installBytes(readAll(zip), dst, expectedSha, expectedRev, p);
    }
}
