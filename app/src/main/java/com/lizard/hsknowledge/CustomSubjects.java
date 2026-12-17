package com.lizard.hsknowledge;

import org.json.JSONObject;
import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 自定义科目目录扫描 + 解析（阶段 5 收尾，为导入界面铺路）。
 *  新结构：custom/<s>/subject.json + nodes.json；兼容旧的 custom/*.json（subject 里带 nodes）。 */
final class CustomSubjects {
    private CustomSubjects() { }

    /** 扫描 dir 下的自定义科目；builtinKeys 里的 key 跳过（内置优先），同一 key 只取第一个。 */
    static List<MainActivity.Subject> load(File dir, Set<String> builtinKeys,
                                           Map<String, MainActivity.Node> nodeById) {
        List<MainActivity.Subject> out = new ArrayList<MainActivity.Subject>();
        if (dir == null || !dir.isDirectory()) return out;
        File[] fs = dir.listFiles();
        if (fs == null) return out;
        Arrays.sort(fs, new Comparator<File>() {
            public int compare(File x, File y) { return x.getName().compareTo(y.getName()); }
        });
        Set<String> seen = new HashSet<String>();
        for (File f : fs) {
            try {
                if (f.isDirectory()) {
                    File sf = new File(f, "subject.json");
                    File nf = new File(f, "nodes.json");
                    if (!sf.isFile() || !nf.isFile()) continue;
                    JSONObject so = new JSONObject(read(sf));
                    String key = so.optString("s", "");
                    // 目录名必须就是科目 key；和内置同 key 的跳过，别动内置目录
                    if (key.length() == 0 || !key.equals(f.getName())) continue;
                    if (builtinKeys.contains(key) || seen.contains(key)) continue;
                    JSONArray ns = new JSONObject(read(nf)).optJSONArray("nodes");
                    if (ns == null) continue;
                    so.put("nodes", ns);
                    if (so.optString("name", "").length() == 0) so.put("name", key);
                    MainActivity.Subject s = MainActivity.parseSubject(so, nodeById);
                    if (s.roots.isEmpty()) continue;
                    seen.add(key);
                    out.add(s);
                } else {
                    String fn = f.getName();
                    if (!fn.endsWith(".json") || "order.json".equals(fn)) continue;
                    String txt = read(f);
                    if (txt == null || txt.length() == 0) continue;
                    JSONObject root = new JSONObject(txt);
                    JSONObject so = root.optJSONObject("subject");
                    if (so == null) continue;
                    String key = so.optString("s", fn.substring(0, fn.length() - 5));
                    if (key.length() == 0 || builtinKeys.contains(key) || seen.contains(key)) continue;
                    so.put("s", key);
                    if (so.optString("name", "").length() == 0) so.put("name", key);
                    MainActivity.Subject s = MainActivity.parseSubject(so, nodeById);
                    if (s.roots.isEmpty()) continue;
                    seen.add(key);
                    out.add(s);
                }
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
