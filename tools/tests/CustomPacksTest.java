package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** W6 自定义包文件层：zip 校验/解压/安装/备份/更新/删除/重命名/上下文校验。 */
final class CustomPacksTest {
    public static void main(String[] args) {
        try { run(); } catch (Exception e) { T.ok(false, "异常: " + e); }
        System.exit(T.done("CustomPacksTest"));
    }

    static void run() throws Exception {
        File root = new File(System.getProperty("java.io.tmpdir"), "hz_custom_test_" + System.nanoTime());
        File filesDir = new File(root, "files");
        File src = new File(root, "src");
        write(new File(filesDir, "subjects/math/subject.json"),
                "{\"v\":17,\"s\":\"math\",\"name\":\"数学\",\"features\":[\"formula\"]}");
        write(new File(filesDir, "subjects/math/knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"MA-01\",\"name\":\"第一章\",\"children\":["
                        + "{\"id\":\"261107-MA-01-01-001\",\"name\":\"旧标题\",\"body\":\"旧正文\"},"
                        + "{\"id\":\"261107-MA-01-01-002\",\"name\":\"保留\",\"body\":\"保留内容\"}]}]}");
        write(new File(filesDir, "subjects/math/modules/formulas.json"),
                "{\"v\":1,\"groups\":[{\"name\":\"基础\",\"items\":[{\"name\":\"a\",\"f\":\"1\"}]}]}");

        T.o("CustomPacks 合法拓展包（覆盖 + 新增 + 图片 + 例题）");
        File pack1 = new File(src, "pack1");
        write(new File(pack1, "subject.json"),
                "{\"v\":17,\"kind\":\"extension\",\"uid\":\"math-ext-001\",\"name\":\"数学补充\",\"extends\":\"math\"}");
        write(new File(pack1, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"MA-01-01-001\",\"name\":\"覆盖标题\",\"body\":\"覆盖正文\"},"
                        + "{\"id\":\"u-new-1\",\"name\":\"新增\",\"body\":\"新增内容\",\"img\":\"img/pic.png\"}]}");
        write(new File(pack1, "knowledge/img/pic.png"), "PNGDATA");
        write(new File(pack1, "examples/examples.json"),
                "{\"v\":17,\"blocks\":[{\"node\":\"u-new-1\",\"name\":\"例题\",\"unit\":\"道\",\"mark\":\"例\","
                        + "\"items\":[{\"lines\":[{\"tag\":\"题干\",\"text\":\"题目\"},{\"text\":\"\",\"imgs\":[\"img/ex.png\"]}]}]}]}");
        write(new File(pack1, "examples/img/ex.png"), "PNGDATA");
        File zip1 = new File(root, "pack1.zip");
        zipDir(pack1, zip1);
        CustomPacks.ImportResult r1 = CustomPacks.importZip(zip1, filesDir);
        T.ok(r1.ok, "合法拓展包导入成功：" + r1.errors);
        T.ok(!r1.updated, "新 UID 是新增");
        T.eq(r1.nodeCount, 2, "节点数");
        T.ok(new File(CustomPacks.packDir(filesDir, "math-ext-001"), "knowledge/nodes.json").isFile(), "解压进了 packs/<uid>/");
        T.ok(CustomPacks.hasAnyPack(filesDir), "hasAnyPack");

        List<CustomPacks.Info> infos = CustomPacks.scan(filesDir);
        T.eq(infos.size(), 1, "scan 到 1 个包");
        CustomPacks.Pack rp = CustomPacks.readPack(filesDir, infos.get(0));
        JSONObject rt = CustomPacks.prepareRuntime(rp);
        JSONObject newLeaf = findNodeById(rt.getJSONArray("nodes"), "u-new-1");
        T.ok(newLeaf != null, "运行时找到新增节点");
        T.eq(newLeaf == null ? "" : newLeaf.optString("img", ""),
                "custom/math-ext-001/knowledge/img/pic.png", "节点图片改写为 custom 逻辑路径");
        JSONArray extra = newLeaf == null ? null : newLeaf.optJSONArray("extra");
        T.ok(extra != null && extra.length() == 1, "examples 合并进叶子 extra");
        String imgInEx = "";
        if (extra != null) {
            JSONArray lines = extra.getJSONObject(0).getJSONArray("items").getJSONObject(0).getJSONArray("lines");
            for (int i = 0; i < lines.length(); i++) {
                JSONArray ims = lines.getJSONObject(i).optJSONArray("imgs");
                if (ims != null && ims.length() > 0) imgInEx = ims.optString(0, "");
            }
        }
        T.eq(imgInEx, "custom/math-ext-001/examples/img/ex.png", "例题图片改写为 examples 逻辑路径");

        T.o("CustomPacks 同 UID 更新与备份");
        File pack1b = new File(src, "pack1b");
        write(new File(pack1b, "subject.json"),
                "{\"v\":17,\"kind\":\"extension\",\"uid\":\"math-ext-001\",\"name\":\"数学补充\",\"extends\":\"math\"}");
        write(new File(pack1b, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"MA-01-01-001\",\"name\":\"覆盖标题\",\"body\":\"覆盖正文v2\"}]}");
        File zip1b = new File(root, "pack1b.zip");
        zipDir(pack1b, zip1b);
        CustomPacks.ImportResult r1b = CustomPacks.importZip(zip1b, filesDir);
        T.ok(r1b.ok && r1b.updated, "同 UID 导入=更新：" + r1b.errors);
        String newNodes = CustomPacks.readText(new File(CustomPacks.packDir(filesDir, "math-ext-001"), "knowledge/nodes.json"));
        T.ok(newNodes.contains("覆盖正文v2"), "新内容已替换");
        File bakNodes = new File(CustomPacks.backupDir(filesDir), "math-ext-001/knowledge/nodes.json");
        T.ok(bakNodes.isFile(), "旧版本留下一份备份");
        T.ok(bakNodes.isFile() && CustomPacks.readText(bakNodes).contains("覆盖正文") && !CustomPacks.readText(bakNodes).contains("v2"), "备份里是上一版");

        T.o("CustomPacks 覆盖目标不存在 / 同 UID 改 kind 拒绝");
        File pack2 = new File(src, "pack2");
        write(new File(pack2, "subject.json"),
                "{\"v\":17,\"kind\":\"extension\",\"uid\":\"math-ext-002\",\"name\":\"坏覆盖\",\"extends\":\"math\"}");
        write(new File(pack2, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"MA-NOPE\",\"name\":\"找不到\",\"body\":\"x\"}]}");
        File zip2 = new File(root, "pack2.zip");
        zipDir(pack2, zip2);
        CustomPacks.ImportResult r2 = CustomPacks.importZip(zip2, filesDir);
        T.ok(!r2.ok && joined(r2.errors).contains("覆盖目标不存在"), "覆盖目标不存在被拦截：" + r2.errors);
        T.ok(!CustomPacks.packDir(filesDir, "math-ext-002").exists(), "失败不留包目录");
        File pack1c = new File(src, "pack1c");
        write(new File(pack1c, "subject.json"),
                "{\"v\":17,\"kind\":\"subject\",\"uid\":\"math-ext-001\",\"s\":\"x-other\",\"name\":\"改类型\"}");
        write(new File(pack1c, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"u-x-1\",\"name\":\"n\",\"body\":\"b\"}]}");
        File zip1c = new File(root, "pack1c.zip");
        zipDir(pack1c, zip1c);
        CustomPacks.ImportResult r1c = CustomPacks.importZip(zip1c, filesDir);
        T.ok(!r1c.ok && joined(r1c.errors).contains("保持不变"), "同 UID 不允许改 kind/目标：" + r1c.errors);

        T.o("CustomPacks 底包未安装");
        File pack3 = new File(src, "pack3");
        write(new File(pack3, "subject.json"),
                "{\"v\":17,\"kind\":\"extension\",\"uid\":\"english-ext-001\",\"name\":\"英语补充\",\"extends\":\"english\"}");
        write(new File(pack3, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"u-en-1\",\"name\":\"新增\",\"body\":\"x\"}]}");
        File zip3 = new File(root, "pack3.zip");
        zipDir(pack3, zip3);
        CustomPacks.ImportResult r3 = CustomPacks.importZip(zip3, filesDir);
        T.ok(!r3.ok && joined(r3.errors).contains("未安装"), "底包未安装被拦截：" + r3.errors);

        T.o("CustomPacks 路径穿越与坏包");
        File badZip = new File(root, "bad.zip");
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(badZip));
        try {
            zos.putNextEntry(new ZipEntry("../evil.txt"));
            zos.write("x".getBytes("UTF-8"));
            zos.closeEntry();
        } finally { zos.close(); }
        CustomPacks.ImportResult rb = CustomPacks.importZip(badZip, filesDir);
        T.ok(!rb.ok && joined(rb.errors).contains("路径非法"), "路径穿越被拦截：" + rb.errors);
        T.ok(!new File(root, "evil.txt").exists() && !new File(filesDir, "evil.txt").exists(), "没有写到目标目录外");
        File notZip = new File(root, "notzip.zip");
        write(notZip, "hello");
        CustomPacks.ImportResult rn = CustomPacks.importZip(notZip, filesDir);
        T.ok(!rn.ok, "非 zip 被拒绝");

        T.o("CustomPacks 独立自定义科目与 s 冲突");
        File pack4 = new File(src, "pack4");
        write(new File(pack4, "subject.json"),
                "{\"v\":17,\"kind\":\"subject\",\"uid\":\"my-notes-001\",\"s\":\"x-notes\",\"name\":\"笔记科目\"}");
        write(new File(pack4, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"u-g-1\",\"name\":\"分组\",\"children\":["
                        + "{\"id\":\"u-l-1\",\"name\":\"叶子\",\"body\":\"正文\"}]}]}");
        File zip4 = new File(root, "pack4.zip");
        zipDir(pack4, zip4);
        CustomPacks.ImportResult r4 = CustomPacks.importZip(zip4, filesDir);
        T.ok(r4.ok && r4.nodeCount == 2, "独立自定义科目导入成功：" + r4.errors);
        T.eq(CustomPacks.scan(filesDir).size(), 2, "scan 到 2 个包");
        File pack5 = new File(src, "pack5");
        write(new File(pack5, "subject.json"),
                "{\"v\":17,\"kind\":\"subject\",\"uid\":\"my-notes-002\",\"s\":\"x-notes\",\"name\":\"另一个\"}");
        write(new File(pack5, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"u-l-2\",\"name\":\"叶子\",\"body\":\"正文\"}]}");
        File zip5 = new File(root, "pack5.zip");
        zipDir(pack5, zip5);
        CustomPacks.ImportResult r5 = CustomPacks.importZip(zip5, filesDir);
        T.ok(!r5.ok && joined(r5.errors).contains("已被另一个包占用"), "同 s 的第二个独立科目被拦截：" + r5.errors);

        T.o("CustomPacks 公式分组重名");
        File pack6 = new File(src, "pack6");
        write(new File(pack6, "subject.json"),
                "{\"v\":17,\"kind\":\"extension\",\"uid\":\"math-ext-formula-001\",\"name\":\"公式拓展\",\"extends\":\"math\",\"features\":[\"formula\"]}");
        write(new File(pack6, "knowledge/nodes.json"),
                "{\"v\":17,\"nodes\":[{\"id\":\"u-f-1\",\"name\":\"公式相关\",\"body\":\"x\"}]}");
        write(new File(pack6, "modules/formulas.json"),
                "{\"v\":1,\"groups\":[{\"name\":\"基础\",\"items\":[{\"name\":\"b\",\"f\":\"2\"}]}]}");
        File zip6 = new File(root, "pack6.zip");
        zipDir(pack6, zip6);
        CustomPacks.ImportResult r6 = CustomPacks.importZip(zip6, filesDir);
        T.ok(!r6.ok && joined(r6.errors).contains("公式分组重名"), "与底包公式分组重名被拦截：" + r6.errors);
        write(new File(pack6, "modules/formulas.json"),
                "{\"v\":1,\"groups\":[{\"name\":\"拓展公式\",\"items\":[{\"name\":\"b\",\"f\":\"2\"}]}]}");
        zipDir(pack6, zip6);
        CustomPacks.ImportResult r6b = CustomPacks.importZip(zip6, filesDir);
        T.ok(r6b.ok, "公式拓展包导入成功：" + r6b.errors);
        T.ok(CustomPacks.readFormulasText(filesDir, "math-ext-formula-001").contains("拓展公式"), "读到拓展包公式");

        T.o("CustomPacks 重命名与删除");
        CustomPacks.renamePack(filesDir, "my-notes-001", "改名科目");
        boolean renamed = false;
        for (CustomPacks.Info i : CustomPacks.scan(filesDir)) if (i.uid.equals("my-notes-001") && i.name.equals("改名科目")) renamed = true;
        T.ok(renamed, "重命名只改显示名");
        boolean tooLong = false;
        try { CustomPacks.renamePack(filesDir, "my-notes-001", "一个超过三十个字的名字一个超过三十个字的名字一个超过三十个字的名字一个超过三十个字的名字"); }
        catch (Exception e) { tooLong = true; }
        T.ok(tooLong, "超长名字被拒绝");
        CustomPacks.deletePack(filesDir, "my-notes-001");
        T.ok(!CustomPacks.packDir(filesDir, "my-notes-001").exists(), "删除包目录");
        CustomPacks.deletePack(filesDir, "math-ext-001");
        T.ok(!CustomPacks.packDir(filesDir, "math-ext-001").exists()
                && !new File(CustomPacks.backupDir(filesDir), "math-ext-001").exists(), "删除本体和备份");

        CustomPacks.deleteTree(root);
    }

    private static String joined(List<String> errors) {
        StringBuilder sb = new StringBuilder();
        for (String e : errors) { if (sb.length() > 0) sb.append(" | "); sb.append(e); }
        return sb.toString();
    }

    private static JSONObject findNodeById(JSONArray arr, String id) {
        if (arr == null) return null;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject n = arr.optJSONObject(i);
            if (n == null) continue;
            if (id.equals(n.optString("id", ""))) return n;
            JSONArray kids = n.optJSONArray("children");
            if (kids != null) {
                JSONObject h = findNodeById(kids, id);
                if (h != null) return h;
            }
        }
        return null;
    }

    private static void write(File f, String text) throws Exception {
        File p = f.getParentFile();
        if (p != null && !p.isDirectory()) p.mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        try { out.write(text.getBytes("UTF-8")); out.flush(); } finally { out.close(); }
    }

    private static void zipDir(File dir, File zip) throws Exception {
        File p = zip.getParentFile();
        if (p != null && !p.isDirectory()) p.mkdirs();
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zip));
        try { addZip(zos, dir, ""); } finally { zos.close(); }
    }

    private static void addZip(ZipOutputStream zos, File dir, String prefix) throws Exception {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String rel = prefix.length() == 0 ? f.getName() : prefix + "/" + f.getName();
            if (f.isDirectory()) {
                addZip(zos, f, rel);
            } else {
                zos.putNextEntry(new ZipEntry(rel));
                FileInputStream in = new FileInputStream(f);
                try {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
                } finally { in.close(); }
                zos.closeEntry();
            }
        }
    }
}
