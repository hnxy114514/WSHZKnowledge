package com.lizard.hsknowledge;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 科目数据定位：**九科**全部是云端下载包，运行时数据都在 filesDir/subjects/<key>/；
 *  APK 里不再放任何科目 seed。目录里都是同一套 subject.json + knowledge/ + examples/ + modules/。 */
final class SubjectStore {
    /** 远端目录缓存文件：成功刷新过一次后写它，下次启动先读它再回退 APK 里自带的 catalog。 */
    static final String CATALOG_CACHE = "subject_catalog.json";

    static final class Entry {
        String key, name, updated = "", sha256 = "";
        long size;
        int files;
        int rev;
        int minApp;
    }

    private SubjectStore() { }

    static File downloadsRoot(Context c) {
        return new File(c.getFilesDir(), "subjects");
    }

    static File dir(Context c, String key) {
        return new File(downloadsRoot(c), key);
    }

    /** 只看私有目录（不再因为“内置”就假装已安装）。损坏（缺 nodes）也算未安装。 */
    static boolean isInstalled(Context c, String key) {
        File d = dir(c, key);
        return new File(d, "subject.json").isFile() && new File(d, "knowledge/nodes.json").isFile();
    }

    /** 已安装科目的 subject.json → rev；目录缺失/文件坏 = -1；老包没有 rev 字段 = 0。 */
    static int installedRev(Context c, String key) {
        return readRevFromDir(dir(c, key));
    }

    static int readRevFromDir(File d) {
        if (d == null || !new File(d, "subject.json").isFile()
                || !new File(d, "knowledge/nodes.json").isFile()) return -1;
        try {
            JSONObject o = new JSONObject(readText(new File(d, "subject.json")));
            return o.optInt("rev", 0);
        } catch (Exception e) {
            return -1;
        }
    }

    /** 以 data/<key>/... 读一个科目文件：官方科目走私有目录；catalog.json 等非科目 asset 仍读 assets。
     *  W6 自定义包的图片路径是 custom/<uid>/<kind>/img/...，也从私有目录读对应包。 */
    static InputStream openPath(Context c, String path) throws IOException {
        if (path != null && path.startsWith("data/")) {
            String rest = path.substring(5);
            int i = rest.indexOf('/');
            if (i > 0) {
                String key = rest.substring(0, i);
                String rel = rest.substring(i + 1);
                return new FileInputStream(new File(dir(c, key), rel));
            }
        }
        if (path != null && path.startsWith("custom/")) {
            String rest = path.substring(7);
            int i = rest.indexOf('/');
            if (i > 0) {
                String uid = rest.substring(0, i);
                String rel = rest.substring(i + 1);
                return new FileInputStream(new File(CustomPacks.packDir(c.getFilesDir(), uid), rel));
            }
        }
        return c.getAssets().open(path);
    }

    /** APK 自带的目录：rev/updated/minApp + zip 的 size/sha256。 */
    static List<Entry> readAssetCatalog(Context c) throws Exception {
        return parseCatalog(readAssetText(c, "data/catalog.json"));
    }

    /**
     * 启动/刷新用的目录：优先上次成功拉到的远端缓存；不行再回退 APK 自带的 catalog。
     * 解析出来的 rev/sha 都只是“目录摘要”，安装后的真实版本仍读该科 subject.json。
     */
    static List<Entry> readBestCatalog(Context c) throws Exception {
        File f = new File(c.getFilesDir(), CATALOG_CACHE);
        if (f.isFile()) {
            try {
                List<Entry> l = parseCatalog(readText(f));
                if (l.size() >= 9) return l;
            } catch (Exception ignored) { }
        }
        return readAssetCatalog(c);
    }

    static void writeCatalogCache(Context c, String text) throws Exception {
        File f = new File(c.getFilesDir(), CATALOG_CACHE);
        File tmp = new File(f.getAbsolutePath() + ".tmp");
        FileOutputStream out = new FileOutputStream(tmp);
        try {
            out.write(text.getBytes("UTF-8"));
            out.flush();
        } finally { out.close(); }
        if (!tmp.renameTo(f)) {
            tmp.delete();
            throw new IOException("目录缓存写入失败");
        }
    }

    static List<Entry> parseCatalog(String text) throws Exception {
        List<Entry> out = new ArrayList<Entry>();
        JSONObject root = new JSONObject(text);
        JSONArray arr = root.optJSONArray("subjects");
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Entry e = new Entry();
            e.key = o.optString("s", "");
            e.name = o.optString("name", e.key);
            e.rev = o.optInt("rev", 0);
            e.updated = o.optString("updated", "");
            e.minApp = o.optInt("minApp", 0);
            e.size = o.optLong("size", 0L);
            e.sha256 = o.optString("sha256", "");
            e.files = o.optInt("files", 0);
            if (e.key.length() > 0) out.add(e);
        }
        return out;
    }

    static String readAssetText(Context c, String name) throws Exception {
        InputStream is = c.getAssets().open(name);
        try { return new String(readAll(is), "UTF-8"); } finally { is.close(); }
    }

    static String readText(File f) throws Exception {
        InputStream is = new FileInputStream(f);
        try { return new String(readAll(is), "UTF-8"); } finally { is.close(); }
    }

    static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(8192);
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toByteArray();
    }

    /** 递归删目录（删下载科目等）。 */
    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) deleteTree(x);
        f.delete();
    }

}
