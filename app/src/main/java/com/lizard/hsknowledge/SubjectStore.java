package com.lizard.hsknowledge;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 科目数据定位：内置三科在 assets/data/<key>/，下载的科目在 filesDir/subjects/<key>/。
 *  两处目录里都是同一套 subject.json + knowledge/ + examples/ + modules/。 */
final class SubjectStore {
    static final String[] BUNDLED = {"chinese", "math", "english"};

    static final class Entry {
        String key, name, sha256 = "";
        long size;
        int files;
        boolean bundled;
    }

    private SubjectStore() { }

    static boolean isBundled(String key) {
        if (key == null) return false;
        for (String k : BUNDLED) if (k.equals(key)) return true;
        return false;
    }

    static File downloadsRoot(Context c) {
        return new File(c.getFilesDir(), "subjects");
    }

    static File dir(Context c, String key) {
        return new File(downloadsRoot(c), key);
    }

    static boolean isInstalled(Context c, String key) {
        return isBundled(key) || new File(dir(c, key), "subject.json").isFile();
    }

    /** 以 data/<key>/... 或 assets 里的相对路径读一个文件：内置走 assets，下载科目走私有目录。 */
    static InputStream openPath(Context c, String path) throws IOException {
        if (path != null && path.startsWith("data/")) {
            String rest = path.substring(5);
            int i = rest.indexOf('/');
            if (i > 0) {
                String key = rest.substring(0, i);
                String rel = rest.substring(i + 1);
                if (!isBundled(key)) {
                    File f = new File(dir(c, key), rel);
                    if (f.isFile()) return new FileInputStream(f);
                    throw new java.io.FileNotFoundException(path);
                }
            }
        }
        return c.getAssets().open(path);
    }

    /** 读内置 assets/data/catalog.json：三科 bundled + 六个下载包的 size/sha256。
     *  远端 cloud/subject_packs.json 同格式，可在需要时覆盖。 */
    static List<Entry> readBundledCatalog(Context c) throws Exception {
        InputStream is = c.getAssets().open("data/catalog.json");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        return parseCatalog(new String(bos.toByteArray(), "UTF-8"));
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
            e.bundled = o.optBoolean("bundled", false);
            e.size = o.optLong("size", 0L);
            e.sha256 = o.optString("sha256", "");
            e.files = o.optInt("files", 0);
            if (e.key.length() > 0) out.add(e);
        }
        return out;
    }

    /** 递归删目录（删下载科目等）。 */
    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) deleteTree(x);
        f.delete();
    }

}
