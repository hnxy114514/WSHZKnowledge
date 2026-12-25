package com.lizard.hsknowledge;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 桌面测试 seed/下载共用的 SubjectPackInstaller：sha、rev、原子替换、zip 越界。 */
public final class SubjectPackInstallerTest {
    private static byte[] zip(Map<String, String> files) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream z = new ZipOutputStream(bos);
        for (Map.Entry<String, String> en : files.entrySet()) {
            z.putNextEntry(new ZipEntry(en.getKey()));
            z.write(en.getValue().getBytes("UTF-8"));
            z.closeEntry();
        }
        z.close();
        return bos.toByteArray();
    }

    private static Map<String, String> good(int rev) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("subject.json", "{\"v\":17,\"s\":\"unit\",\"name\":\"单元\",\"rev\":" + rev + "}");
        m.put("knowledge/nodes.json", "{\"v\":17,\"nodes\":[]}");
        return m;
    }

    public static void main(String[] args) throws Exception {
        File root = new File("build/_installer_test");
        SubjectStore.deleteTree(root);
        File dst = new File(root, "unit");
        byte[] good3 = zip(good(3));
        String sha3 = SubjectPackInstaller.sha256(good3);

        SubjectPackInstaller.installBytes(good3, dst, sha3, 3, null);
        T.eq(SubjectStore.readRevFromDir(dst), 3, "install good rev=3");
        T.ok(!new File(root, ".install_unit").exists(), "tmp cleaned after install");
        T.ok(!new File(root, ".old_unit").exists(), "backup cleaned after install");

        boolean threw = false;
        try { SubjectPackInstaller.installBytes(good3, dst, "deadbeef", 3, null); }
        catch (Exception e) { threw = true; }
        T.ok(threw, "bad sha rejected");
        T.eq(SubjectStore.readRevFromDir(dst), 3, "old copy kept after bad sha");

        byte[] good4 = zip(good(4));
        String sha4 = SubjectPackInstaller.sha256(good4);
        threw = false;
        try { SubjectPackInstaller.installBytes(good4, dst, sha4, 99, null); }
        catch (Exception e) { threw = true; }
        T.ok(threw, "bad expected rev rejected");
        T.eq(SubjectStore.readRevFromDir(dst), 3, "old copy kept after bad rev");

        Map<String, String> slip = new LinkedHashMap<String, String>();
        slip.put("../evil.txt", "x");
        slip.put("subject.json", "{\"rev\":1}");
        slip.put("knowledge/nodes.json", "{}");
        threw = false;
        try { SubjectPackInstaller.installBytes(zip(slip), dst, "", -1, null); }
        catch (Exception e) { threw = true; }
        T.ok(threw, "zip slip rejected");
        T.ok(!new File(root, "evil.txt").exists(), "no evil file next to unit");
        T.eq(SubjectStore.readRevFromDir(dst), 3, "old copy kept after zip slip");

        Map<String, String> noNodes = new LinkedHashMap<String, String>();
        noNodes.put("subject.json", "{\"rev\":4}");
        threw = false;
        try { SubjectPackInstaller.installBytes(zip(noNodes), dst, "", -1, null); }
        catch (Exception e) { threw = true; }
        T.ok(threw, "zip without nodes rejected");
        T.eq(SubjectStore.readRevFromDir(dst), 3, "old copy kept after incomplete zip");

        SubjectPackInstaller.installFromStream(new ByteArrayInputStream(good4), dst, sha4, 4, null);
        T.eq(SubjectStore.readRevFromDir(dst), 4, "stream install updates rev to 4");

        SubjectStore.deleteTree(root);
        System.exit(T.done("SubjectPackInstallerTest"));
    }
}
