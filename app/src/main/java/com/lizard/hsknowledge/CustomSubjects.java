package com.lizard.hsknowledge;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 自定义科目目录扫描 + 解析（阶段 5 收尾，为导入界面铺路）。 */
final class CustomSubjects {
    private CustomSubjects() { }

    /** 扫描 dir 下 *.json，解析成科目；builtinKeys 里的 key 跳过（内置优先）。 */
    static List<MainActivity.Subject> load(File dir, Set<String> builtinKeys,
                                           Map<String, MainActivity.Node> nodeById) {
        List<MainActivity.Subject> out = new ArrayList<MainActivity.Subject>();
        if (dir == null || !dir.isDirectory()) return out;
        File[] fs = dir.listFiles();
        if (fs == null) return out;
        Arrays.sort(fs, new Comparator<File>() {
            public int compare(File x, File y) { return x.getName().compareTo(y.getName()); }
        });
        for (File f : fs) {
            String fn = f.getName();
            if (!fn.endsWith(".json") || "order.json".equals(fn)) continue;
            try {
                String txt = read(f);
                if (txt == null || txt.length() == 0) continue;
                JSONObject root = new JSONObject(txt);
                JSONObject so = root.optJSONObject("subject");
                if (so == null) continue;
                String key = so.optString("s", fn.substring(0, fn.length() - 5));
                if (key.length() == 0 || builtinKeys.contains(key)) continue;
                so.put("s", key);
                if (so.optString("name", "").length() == 0) so.put("name", key);
                MainActivity.Subject s = MainActivity.parseSubject(so, nodeById);
                if (s.roots.isEmpty()) continue;
                out.add(s);
            } catch (Exception ignored) { }
        }
        return out;
    }

    private static String read(File f) {
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            return new String(b, 0, Math.max(0, n), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) { }
        }
    }
}
