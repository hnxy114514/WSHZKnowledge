package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * W6 自定义内容包（拓展包 / 独立自定义科目）的文件层：扫描、校验、解压安装、备份、删除、重命名、
 * 读取以及运行时 JSON 预处理（合并 examples / 改写图片路径）。纯 Java + org.json，可桌面单测。
 *
 * 存储：filesDir/custom/packs/<uid>/（解压后的 subject.json + knowledge/ + examples/ + modules/）
 *       filesDir/custom/backup/<uid>/（同 UID 更新前的上一版，只留 1 份）
 *       filesDir/custom/tmp/（导入中的临时目录，用完即删）
 */
final class CustomPacks {
    private CustomPacks() { }

    static final int MAX_ZIP_BYTES = 20 * 1024 * 1024;
    static final int MAX_TOTAL_BYTES = 50 * 1024 * 1024;
    static final int MAX_ENTRY_BYTES = 10 * 1024 * 1024;
    static final int MAX_ENTRIES = 2000;

    static File customRoot(File filesDir) { return new File(filesDir, "custom"); }
    static File packsDir(File filesDir) { return new File(customRoot(filesDir), "packs"); }
    static File backupDir(File filesDir) { return new File(customRoot(filesDir), "backup"); }
    static File tmpDir(File filesDir) { return new File(customRoot(filesDir), "tmp"); }
    static File packDir(File filesDir, String uid) { return new File(packsDir(filesDir), uid); }

    static final class Info {
        String uid = "", kind = "", name = "", extendsKey = "", s = "";
        boolean formula;
        int nodeCount;
        File dir;
    }

    static final class Pack {
        Info info;
        JSONObject meta;
        JSONObject nodes;
        JSONObject examples;
        JSONObject formulas;
        String formulasText;
    }

    static final class ImportResult {
        boolean ok;
        boolean updated;
        Info info;
        int nodeCount;
        final List<String> errors = new ArrayList<String>();
    }

    static boolean isOfficialKey(String s) { return ContentValidator.isOfficialKey(s); }

    static List<Info> scan(File filesDir) {
        List<Info> out = new ArrayList<Info>();
        File[] fs = packsDir(filesDir).listFiles();
        if (fs == null) return out;
        for (File d : fs) {
            if (d == null || !d.isDirectory()) continue;
            File sf = new File(d, "subject.json");
            if (!sf.isFile()) continue;
            try {
                JSONObject m = new JSONObject(readText(sf));
                Info info = infoFromMeta(m, d);
                if (info.uid.length() == 0) info.uid = d.getName();
                info.dir = d;
                info.nodeCount = countNodes(new File(d, "knowledge/nodes.json"));
                out.add(info);
            } catch (Exception ignored) {
                // 读不出来的目录不列；文件没被改动
            }
        }
        Collections.sort(out, new Comparator<Info>() {
            public int compare(Info a, Info b) { return a.uid.compareTo(b.uid); }
        });
        return out;
    }

    static boolean hasAnyPack(File filesDir) {
        File[] fs = packsDir(filesDir).listFiles();
        if (fs == null) return false;
        for (File f : fs) if (f != null && f.isDirectory() && new File(f, "subject.json").isFile()) return true;
        return false;
    }

    static Info infoFromMeta(JSONObject m, File dir) {
        Info info = new Info();
        if (m != null) {
            info.uid = m.optString("uid", "");
            info.kind = m.optString("kind", "");
            info.name = m.optString("name", info.uid);
            info.extendsKey = m.optString("extends", "");
            info.s = m.optString("s", "");
            info.formula = ContentValidator.hasFormulaFeature(m);
        }
        info.dir = dir;
        return info;
    }

    /** 从磁盘读一个包（解压后的目录）。图片路径仍是包内原始相对路径，运行时再 prepareRuntime。 */
    static Pack readPack(File filesDir, Info info) throws Exception {
        File dir = info.dir != null ? info.dir : packDir(filesDir, info.uid);
        File sf = new File(dir, "subject.json");
        File nf = new File(dir, "knowledge/nodes.json");
        if (!sf.isFile() || !nf.isFile()) throw new Exception("包文件不完整：" + info.uid);
        Pack p = new Pack();
        p.meta = new JSONObject(readText(sf));
        p.info = infoFromMeta(p.meta, dir);
        if (p.info.uid.length() == 0) p.info.uid = info.uid;
        p.nodes = new JSONObject(readText(nf));
        File ef = new File(dir, "examples/examples.json");
        if (ef.isFile()) p.examples = new JSONObject(readText(ef));
        File ff = new File(dir, "modules/formulas.json");
        if (ff.isFile()) {
            p.formulasText = readText(ff);
            p.formulas = new JSONObject(p.formulasText);
        }
        return p;
    }

    /**
     * 运行时预处理：把 examples/examples.json 按稳定编号合进叶子 extra，再把图片引用改成
     * custom/<uid>/knowledge|examples/img/...（SubjectStore.openPath 认识 custom/ 前缀）。
     * 返回 nodesFile（内含 nodes 数组，供 parseSubject 使用）。每次 load 都是新读的 Pack，可安全原地改。
     */
    static JSONObject prepareRuntime(Pack pack) {
        if (pack == null || pack.nodes == null) return pack == null ? null : pack.nodes;
        if (pack.examples != null) mergeExamples(pack.nodes, pack.examples);
        rewriteImages(pack.nodes, pack.info.uid);
        return pack.nodes;
    }

    private static void mergeExamples(JSONObject nodesFile, JSONObject exFile) {
        if (nodesFile == null || exFile == null) return;
        JSONArray blocks = exFile.optJSONArray("blocks");
        JSONArray roots = nodesFile.optJSONArray("nodes");
        if (blocks == null || roots == null) return;
        HashMap<String, JSONObject> byKey = new HashMap<String, JSONObject>();
        indexLeavesByStable(roots, byKey);
        for (int i = 0; i < blocks.length(); i++) {
            JSONObject bo = blocks.optJSONObject(i);
            if (bo == null) continue;
            JSONObject n = byKey.get(ContentValidator.stableKey(bo.optString("node", "")));
            if (n == null) continue;
            try {
                JSONArray ex = n.optJSONArray("extra");
                if (ex == null) {
                    ex = new JSONArray();
                    n.put("extra", ex);
                }
                ex.put(bo);
            } catch (Exception ignored) { }
        }
    }

    private static void indexLeavesByStable(JSONArray nodes, HashMap<String, JSONObject> out) {
        if (nodes == null) return;
        for (int i = 0; i < nodes.length(); i++) {
            JSONObject n = nodes.optJSONObject(i);
            if (n == null) continue;
            JSONArray kids = n.optJSONArray("children");
            if (kids != null) indexLeavesByStable(kids, out);
            else {
                String id = n.optString("id", "");
                if (id.length() > 0) out.put(ContentValidator.stableKey(id), n);
            }
        }
    }

    private static void rewriteImages(JSONObject nodesFile, String uid) {
        JSONArray roots = nodesFile.optJSONArray("nodes");
        if (roots != null) rewriteNodeImages(roots, uid);
    }

    private static void rewriteNodeImages(JSONArray nodes, String uid) {
        for (int i = 0; i < nodes.length(); i++) {
            JSONObject n = nodes.optJSONObject(i);
            if (n == null) continue;
            JSONArray kids = n.optJSONArray("children");
            if (kids != null) {
                rewriteNodeImages(kids, uid);
                continue;
            }
            String img = n.optString("img", "");
            if (img.length() > 0 && !img.startsWith("custom/")) {
                try { n.put("img", "custom/" + uid + "/knowledge/" + img); } catch (Exception ignored) { }
            }
            JSONArray extra = n.optJSONArray("extra");
            if (extra == null) continue;
            for (int bi = 0; bi < extra.length(); bi++) {
                JSONObject b = extra.optJSONObject(bi);
                if (b == null) continue;
                boolean fromExamples = b.optString("node", "").length() > 0;
                String folder = fromExamples ? "examples" : "knowledge";
                JSONArray items = b.optJSONArray("items");
                if (items == null) continue;
                for (int ij = 0; ij < items.length(); ij++) {
                    JSONObject it = items.optJSONObject(ij);
                    if (it == null) continue;
                    JSONArray lines = it.optJSONArray("lines");
                    if (lines == null) continue;
                    for (int lk = 0; lk < lines.length(); lk++) {
                        JSONObject ln = lines.optJSONObject(lk);
                        if (ln == null) continue;
                        JSONArray ims = ln.optJSONArray("imgs");
                        if (ims == null) continue;
                        for (int z = 0; z < ims.length(); z++) {
                            String p = ims.optString(z, "");
                            if (p.length() > 0 && !p.startsWith("custom/")) {
                                try { ims.put(z, "custom/" + uid + "/" + folder + "/" + p); } catch (Exception ignored) { }
                            }
                        }
                    }
                }
            }
        }
    }

    private static int countNodes(File nodesFile) {
        try {
            if (!nodesFile.isFile()) return 0;
            JSONObject f = new JSONObject(readText(nodesFile));
            return countNodes(f.optJSONArray("nodes"));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int countNodes(JSONArray arr) {
        if (arr == null) return 0;
        int n = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            n++;
            JSONArray kids = o.optJSONArray("children");
            if (kids != null) n += countNodes(kids);
        }
        return n;
    }

    /**
     * 校验并导入一个 zip（一个 zip = 一个包）。全过程先在临时目录里完成，全部通过才原子换入 packs/<uid>/；
     * 同 UID 更新时旧目录移到 backup/<uid>/（只留上一版）。失败不破坏已安装内容。
     */
    static ImportResult importZip(File zip, File filesDir) {
        ImportResult r = new ImportResult();
        File tmp = null;
        try {
            if (zip == null || !zip.isFile()) throw new Exception("找不到要导入的 zip 文件");
            if (zip.length() > MAX_ZIP_BYTES) throw new Exception("zip 文件太大（上限 20MB）");
            File tmpRoot = tmpDir(filesDir);
            if (!tmpRoot.isDirectory() && !tmpRoot.mkdirs()) throw new Exception("无法创建临时目录");
            tmp = new File(tmpRoot, "import-" + System.currentTimeMillis() + "-" + (int) (Math.random() * 100000));
            deleteTree(tmp);
            if (!tmp.mkdirs()) throw new Exception("无法创建临时目录");
            extractZip(zip, tmp, r.errors);
            if (!r.errors.isEmpty()) return r;

            File mf = new File(tmp, "subject.json");
            File nf = new File(tmp, "knowledge/nodes.json");
            File ef = new File(tmp, "examples/examples.json");
            File ff = new File(tmp, "modules/formulas.json");
            JSONObject meta = new JSONObject(readText(mf));
            JSONObject nodes = new JSONObject(readText(nf));
            JSONObject examples = ef.isFile() ? new JSONObject(readText(ef)) : null;
            JSONObject formulas = ff.isFile() ? new JSONObject(readText(ff)) : null;

            List<String> errors = r.errors;
            ContentValidator.validateMeta(meta, errors);
            String kind = meta.optString("kind", "");
            ContentValidator.NodeCheck nc = ContentValidator.validateNodes(nodes, kind, errors);
            ContentValidator.validateExamples(examples, nc, errors);
            ContentValidator.validateFormulas(formulas, errors);
            boolean hasFormula = ContentValidator.hasFormulaFeature(meta);
            if (hasFormula && formulas == null) errors.add("features 声明了 formula，但缺少 modules/formulas.json");
            if (!hasFormula && formulas != null) errors.add("包含 modules/formulas.json 时 features 必须声明 formula");
            for (String ref : nc.imageRefs) {
                if (!new File(tmp, ref).isFile()) errors.add("引用的图片不存在：" + ref);
            }
            Info info = infoFromMeta(meta, tmp);
            if (info.uid.length() == 0) info.uid = "";
            if (errors.isEmpty()) validateForImport(filesDir, info, kind, meta, nodes, formulas, errors);
            if (!errors.isEmpty()) return r;

            File dst = packDir(filesDir, info.uid);
            File parent = dst.getParentFile();
            if (parent != null && !parent.isDirectory()) parent.mkdirs();
            File bak = new File(backupDir(filesDir), info.uid);
            boolean existing = new File(dst, "subject.json").isFile() || dst.isDirectory();
            if (existing) {
                deleteTree(bak);
                if (bak.getParentFile() != null) bak.getParentFile().mkdirs();
                if (!dst.renameTo(bak)) throw new Exception("旧版本备份失败，原文件未改动");
                if (!tmp.renameTo(dst)) {
                    if (bak.exists()) bak.renameTo(dst);
                    throw new Exception("无法保存自定义包");
                }
                r.updated = true;
            } else {
                if (!tmp.renameTo(dst)) throw new Exception("无法保存自定义包");
                r.updated = false;
            }
            r.ok = true;
            r.info = info;
            r.info.dir = dst;
            r.info.nodeCount = nc.count;
            r.nodeCount = nc.count;
            return r;
        } catch (Exception e) {
            if (r.errors.isEmpty()) r.errors.add(e.getMessage() == null ? String.valueOf(e) : e.getMessage());
            return r;
        } finally {
            if (tmp != null) deleteTree(tmp);
        }
    }

    private static void extractZip(File zip, File tmp, List<String> errors) throws Exception {
        long total = 0;
        int entries = 0;
        Set<String> seen = new HashSet<String>();
        ZipInputStream zin = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip), 32 * 1024));
        try {
            ZipEntry e;
            byte[] buf = new byte[32 * 1024];
            while ((e = zin.getNextEntry()) != null) {
                entries++;
                if (entries > MAX_ENTRIES) throw new Exception("压缩包条目太多（上限 " + MAX_ENTRIES + "）");
                String name = e.getName();
                if (name == null || name.length() == 0) throw new Exception("压缩包里有空路径");
                if (name.startsWith("/") || name.indexOf('\\') >= 0 || name.indexOf('\0') >= 0)
                    throw new Exception("压缩包路径非法：" + name);
                boolean dir = e.isDirectory() || name.endsWith("/");
                String clean = dir && name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
                if (clean.length() == 0) continue;
                for (String part : clean.split("/", -1)) {
                    if (part.length() == 0 || ".".equals(part) || "..".equals(part))
                        throw new Exception("压缩包路径非法：" + name);
                }
                if (dir) continue;
                if (!seen.add(clean)) throw new Exception("压缩包里有重复条目：" + clean);
                if (!allowedPath(clean)) throw new Exception("压缩包内有未识别的文件：" + clean);
                File out = safeChild(tmp, clean);
                File p = out.getParentFile();
                if (p != null && !p.isDirectory()) p.mkdirs();
                FileOutputStream fos = new FileOutputStream(out);
                long entryBytes = 0;
                try {
                    int n;
                    while ((n = zin.read(buf)) > 0) {
                        entryBytes += n;
                        total += n;
                        if (entryBytes > MAX_ENTRY_BYTES)
                            throw new Exception("压缩包内单个文件太大（上限 10MB）：" + clean);
                        if (total > MAX_TOTAL_BYTES) throw new Exception("压缩包解压后总大小超过上限（50MB）");
                        fos.write(buf, 0, n);
                    }
                    fos.flush();
                } finally {
                    try { fos.close(); } catch (Exception ignored) { }
                }
            }
        } finally {
            try { zin.close(); } catch (Exception ignored) { }
        }
        if (!new File(tmp, "subject.json").isFile() || !new File(tmp, "knowledge/nodes.json").isFile()) {
            errors.add("压缩包里缺少 subject.json 或 knowledge/nodes.json");
        }
    }

    private static boolean allowedPath(String name) {
        if ("subject.json".equals(name) || "knowledge/nodes.json".equals(name)
                || "examples/examples.json".equals(name) || "modules/formulas.json".equals(name)) return true;
        if (name.startsWith("knowledge/img/") || name.startsWith("examples/img/")) return isImageName(name);
        return false;
    }

    private static boolean isImageName(String name) {
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp");
    }

    /** 只允许解到 targetDir 内：拒绝绝对路径、..、反斜杠（同 SubjectPackInstaller 的规则）。 */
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

    /** 导入时的上下文校验：UID 更新一致性、底包已安装、覆盖目标存在、s 不重复、公式分组不重名。 */
    private static void validateForImport(File filesDir, Info info, String kind, JSONObject meta,
                                          JSONObject nodes, JSONObject formulas, List<String> errors) throws Exception {
        if (!ContentValidator.isUid(info.uid)) return;
        File dst = packDir(filesDir, info.uid);
        File oldMetaF = new File(dst, "subject.json");
        if (oldMetaF.isFile()) {
            try {
                JSONObject old = new JSONObject(readText(oldMetaF));
                String oldKind = old.optString("kind", "");
                String oldTarget = "extension".equals(oldKind) ? old.optString("extends", "") : old.optString("s", "");
                String newTarget = "extension".equals(kind) ? info.extendsKey : info.s;
                if (!oldKind.equals(kind) || !oldTarget.equals(newTarget)) {
                    errors.add("UID「" + info.uid + "」已被另一个包占用：更新时 kind 与 extends/s 必须保持不变");
                }
            } catch (Exception ignored) { }
        }
        if ("extension".equals(kind)) {
            File baseDir = new File(new File(filesDir, "subjects"), info.extendsKey);
            File baseNodesF = new File(baseDir, "knowledge/nodes.json");
            if (!new File(baseDir, "subject.json").isFile() || !baseNodesF.isFile()) {
                errors.add("底包「" + info.extendsKey + "」未安装，请先在科目管理里下载后再导入");
            } else {
                JSONObject baseNodes = new JSONObject(readText(baseNodesF));
                Set<String> ids = CustomPackMerge.collectStableIds(baseNodes);
                JSONArray roots = nodes.optJSONArray("nodes");
                if (roots != null) {
                    for (int i = 0; i < roots.length(); i++) {
                        JSONObject n = roots.optJSONObject(i);
                        if (n == null) continue;
                        String id = n.optString("id", "");
                        if (id.length() == 0 || id.startsWith("u-")) continue;
                        if (!ids.contains(ContentValidator.stableKey(id))) {
                            errors.add("覆盖目标不存在：底包 " + info.extendsKey + " 里没有节点 " + id);
                        }
                    }
                }
                if (formulas != null) {
                    Set<String> newGroups = CustomPackMerge.formulaGroupNames(formulas.toString());
                    Set<String> existing = new HashSet<String>();
                    File bf = new File(baseDir, "modules/formulas.json");
                    if (bf.isFile()) existing.addAll(CustomPackMerge.formulaGroupNames(readText(bf)));
                    File[] fs = packsDir(filesDir).listFiles();
                    if (fs != null) for (File d : fs) {
                        if (d == null || !d.isDirectory() || info.uid.equals(d.getName())) continue;
                        File sf = new File(d, "subject.json");
                        if (!sf.isFile()) continue;
                        try {
                            JSONObject m = new JSONObject(readText(sf));
                            if ("extension".equals(m.optString("kind", ""))
                                    && info.extendsKey.equals(m.optString("extends", ""))
                                    && ContentValidator.hasFormulaFeature(m)) {
                                File ff = new File(d, "modules/formulas.json");
                                if (ff.isFile()) existing.addAll(CustomPackMerge.formulaGroupNames(readText(ff)));
                            }
                        } catch (Exception ignored) { }
                    }
                    for (String g : newGroups) {
                        if (existing.contains(g)) errors.add("公式分组重名：底包或已安装拓展包里已有「" + g + "」");
                    }
                }
            }
        } else if ("subject".equals(kind)) {
            File[] fs = packsDir(filesDir).listFiles();
            if (fs != null) for (File d : fs) {
                if (d == null || !d.isDirectory() || info.uid.equals(d.getName())) continue;
                File sf = new File(d, "subject.json");
                if (!sf.isFile()) continue;
                try {
                    JSONObject m = new JSONObject(readText(sf));
                    if ("subject".equals(m.optString("kind", "")) && info.s.equals(m.optString("s", "")))
                        errors.add("自定义科目 s「" + info.s + "」已被另一个包占用");
                } catch (Exception ignored) { }
            }
        }
    }

    /** 删除包本体以及它的备份。 */
    static void deletePack(File filesDir, String uid) {
        if (!ContentValidator.isUid(uid)) return;
        deleteTree(packDir(filesDir, uid));
        deleteTree(new File(backupDir(filesDir), uid));
    }

    /** 只改显示名（subject.json 的 name），不动 uid/kind/extends/s 与节点。 */
    static void renamePack(File filesDir, String uid, String newName) throws Exception {
        if (!ContentValidator.isUid(uid)) throw new Exception("UID 非法");
        String name = newName == null ? "" : newName.trim();
        if (name.length() == 0) throw new Exception("名称不能为空");
        if (name.length() > ContentValidator.MAX_PACK_NAME) throw new Exception("名称不能超过 " + ContentValidator.MAX_PACK_NAME + " 个字");
        File dir = packDir(filesDir, uid);
        File sf = new File(dir, "subject.json");
        if (!sf.isFile()) throw new Exception("找不到这个包");
        JSONObject m = new JSONObject(readText(sf));
        m.put("name", name);
        writeTextAtomic(sf, m.toString());
    }

    static String readFormulasText(File filesDir, String uid) {
        try {
            File f = new File(packDir(filesDir, uid), "modules/formulas.json");
            return f.isFile() ? readText(f) : null;
        } catch (Exception e) {
            return null;
        }
    }

    static void writeTextAtomic(File f, String text) throws Exception {
        File tmp = new File(f.getAbsolutePath() + ".tmp");
        FileOutputStream out = new FileOutputStream(tmp);
        try {
            out.write(text.getBytes("UTF-8"));
            out.flush();
        } finally {
            try { out.close(); } catch (Exception ignored) { }
        }
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) {
            tmp.delete();
            throw new Exception("保存失败");
        }
    }

    static String readText(File f) throws Exception {
        InputStream is = new FileInputStream(f);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(8192);
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            try { is.close(); } catch (Exception ignored) { }
        }
    }

    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) deleteTree(x);
        f.delete();
    }
}
