package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class ContentValidatorTest {
    public static void main(String[] args) { run(); }

    static void run() {
        try {
            T.o("ContentValidator 稳定编号/ID 规则");
            T.eq(ContentValidator.stableKey("261107-MA-01-01-001"), "MA-01-01-001", "跳过日期段");
            T.eq(ContentValidator.stableKey("MA-01-01-001"), "MA-01-01-001", "无日期段原样");
            T.eq(ContentValidator.stableKey("u-ext-abc-001"), "u-ext-abc-001", "u- ID 原样");
            T.ok(ContentValidator.isNewNodeId("u-abc-1"), "合法新节点 ID");
            T.ok(!ContentValidator.isNewNodeId("MA-01"), "官方 ID 不是新节点 ID");
            T.ok(!ContentValidator.isNewNodeId("u-123456-x"), "新节点 ID 禁 6 位数字段");
            T.ok(ContentValidator.isUid("my-notes-001"), "合法 uid");
            T.ok(!ContentValidator.isUid("english"), "官方 key 不能当 uid");
            T.ok(!ContentValidator.isUid("abc"), "uid 太短");
            T.ok(ContentValidator.isOfficialKey("math") && !ContentValidator.isOfficialKey("x-notes"), "官方科目 key");

            T.o("ContentValidator 描述文件");
            T.ok(meta(metaJson("subject", "my-notes-001", "x-notes", "笔记", null, null)).isEmpty(), "合法独立自定义科目");
            T.ok(!meta(metaJson("subject", "my-notes-001", "x-notes", "笔记", null, "v16")).isEmpty(), "v 错");
            T.ok(!meta(metaJson("other", "my-notes-001", "x-notes", "笔记", null, null)).isEmpty(), "kind 错");
            JSONObject badFeat = metaJson("subject", "my-notes-001", "x-notes", "笔记", null, null);
            badFeat.put("features", new JSONArray().put("wordbook"));
            T.ok(!meta(badFeat).isEmpty(), "features 只允许 formula");
            JSONObject goodFeat = metaJson("subject", "my-notes-001", "x-notes", "笔记", null, null);
            goodFeat.put("features", new JSONArray().put("formula"));
            T.ok(meta(goodFeat).isEmpty(), "features formula 合法");
            JSONObject extWithS = metaJson("extension", "my-math-ext-001", null, "拓展", "math", null);
            extWithS.put("s", "math");
            T.ok(!meta(extWithS).isEmpty(), "拓展包不要写 s");
            T.ok(!meta(metaJson("extension", "my-math-ext-001", null, "拓展", "physics-x", null)).isEmpty(), "extends 必须是官方 key");
            T.ok(meta(metaJson("extension", "my-math-ext-001", null, "拓展", "math", null)).isEmpty(), "合法拓展包描述");

            T.o("ContentValidator 节点");
            JSONObject sn = new JSONObject();
            sn.put("v", 17);
            JSONArray sroots = new JSONArray();
            JSONObject sg = new JSONObject().put("id", "u-g-1").put("name", "分组");
            JSONArray skids = new JSONArray();
            skids.put(new JSONObject().put("id", "u-leaf-1").put("name", "叶子").put("body", "正文"));
            sg.put("children", skids);
            sroots.put(sg);
            sn.put("nodes", sroots);
            T.ok(nodes("subject", sn).isEmpty(), "合法自定义科目节点");
            JSONObject badSubject = new JSONObject(sn.toString());
            badSubject.getJSONArray("nodes").getJSONObject(0).put("id", "MA-01");
            T.ok(!nodes("subject", badSubject).isEmpty(), "独立科目必须 u- 前缀");

            JSONObject en = new JSONObject();
            en.put("v", 17);
            JSONArray eroots = new JSONArray();
            eroots.put(new JSONObject().put("id", "MA-01-01-001").put("name", "覆盖").put("body", "新"));
            eroots.put(new JSONObject().put("id", "u-new-1").put("name", "新增").put("body", "内容"));
            en.put("nodes", eroots);
            T.ok(nodes("extension", en).isEmpty(), "合法拓展包节点（覆盖 + 新增）");
            JSONObject dup = new JSONObject(en.toString());
            dup.put("v", 17);
            JSONArray droots = new JSONArray();
            droots.put(new JSONObject().put("id", "261107-MA-01-01-001").put("name", "a").put("body", "x"));
            droots.put(new JSONObject().put("id", "MA-01-01-001").put("name", "b").put("body", "y"));
            dup.put("nodes", droots);
            T.ok(!nodes("extension", dup).isEmpty(), "稳定编号重复报错");

            JSONObject badLeaf = new JSONObject(en.toString());
            badLeaf.getJSONArray("nodes").getJSONObject(1).remove("body");
            T.ok(!nodes("extension", badLeaf).isEmpty(), "叶子需要 body 或 action");
            JSONObject longBody = new JSONObject(en.toString());
            StringBuilder big = new StringBuilder();
            for (int i = 0; i < 20001; i++) big.append('字');
            longBody.getJSONArray("nodes").getJSONObject(1).put("body", big.toString());
            T.ok(!nodes("extension", longBody).isEmpty(), "正文超 20000 字报错");
            JSONObject badImg = new JSONObject(en.toString());
            badImg.getJSONArray("nodes").getJSONObject(1).put("img", "a.png");
            T.ok(!nodes("extension", badImg).isEmpty(), "img 必须以 img/ 开头");
            JSONObject goodImg = new JSONObject(en.toString());
            goodImg.getJSONArray("nodes").getJSONObject(1).put("img", "img/a.png");
            ContentValidator.NodeCheck imgCheck = new ContentValidator.NodeCheck();
            List<String> imgErrs = new ArrayList<String>();
            imgCheck = ContentValidator.validateNodes(goodImg, "extension", imgErrs);
            T.ok(imgErrs.isEmpty(), "img 相对路径合法");
            T.ok(imgCheck.imageRefs.contains("knowledge/img/a.png"), "收集 knowledge 图片引用");
            JSONObject badTone = new JSONObject(en.toString());
            JSONObject extraBlock = new JSONObject().put("name", "译文");
            JSONArray eitems = new JSONArray();
            JSONArray elines = new JSONArray();
            elines.put(new JSONObject().put("tag", "原文").put("text", "内容").put("tone", "color"));
            eitems.put(new JSONObject().put("lines", elines));
            extraBlock.put("items", eitems);
            JSONObject leafEx = badTone.getJSONArray("nodes").getJSONObject(1);
            leafEx.put("extra", new JSONArray().put(extraBlock));
            T.ok(!nodes("extension", badTone).isEmpty(), "extra tone 非法报错");

            T.o("ContentValidator examples/formulas");
            ContentValidator.NodeCheck check = new ContentValidator.NodeCheck();
            check.leafStableIds.add("u-new-1");
            JSONObject ex = new JSONObject();
            ex.put("v", 17);
            JSONArray blocks = new JSONArray();
            JSONObject b = new JSONObject().put("node", "u-new-1").put("name", "例题");
            JSONArray lines = new JSONArray();
            lines.put(new JSONObject().put("tag", "题干").put("text", "题目").put("tone", "head"));
            b.put("items", new JSONArray().put(new JSONObject().put("lines", lines)));
            blocks.put(b);
            ex.put("blocks", blocks);
            List<String> exErrs = new ArrayList<String>();
            ContentValidator.validateExamples(ex, check, exErrs);
            T.ok(exErrs.isEmpty(), "合法 examples");
            JSONObject badEx = new JSONObject(ex.toString());
            badEx.getJSONArray("blocks").getJSONObject(0).put("node", "u-not-exist");
            List<String> badExErrs = new ArrayList<String>();
            ContentValidator.validateExamples(badEx, check, badExErrs);
            T.ok(!badExErrs.isEmpty(), "examples 指向不存在的叶子报错");

            JSONObject fo = new JSONObject();
            fo.put("v", 1);
            JSONObject g = new JSONObject().put("name", "分组");
            g.put("items", new JSONArray().put(new JSONObject().put("name", "公式").put("f", "a^{2}")));
            fo.put("groups", new JSONArray().put(g));
            List<String> ferrs = new ArrayList<String>();
            ContentValidator.validateFormulas(fo, ferrs);
            T.ok(ferrs.isEmpty(), "合法 formulas");
            JSONObject badFo = new JSONObject(fo.toString());
            badFo.getJSONArray("groups").getJSONObject(0).getJSONArray("items").getJSONObject(0).put("f", "$a$");
            List<String> ferrs2 = new ArrayList<String>();
            ContentValidator.validateFormulas(badFo, ferrs2);
            T.ok(!ferrs2.isEmpty(), "formulas 的 f 不能带 $");
        } catch (Exception ex) {
            T.ok(false, "异常: " + ex);
        }
        System.exit(T.done("ContentValidatorTest"));
    }

    private static List<String> meta(JSONObject m) {
        List<String> e = new ArrayList<String>();
        ContentValidator.validateMeta(m, e);
        return e;
    }

    private static List<String> nodes(String kind, JSONObject n) {
        List<String> e = new ArrayList<String>();
        ContentValidator.validateNodes(n, kind, e);
        return e;
    }

    private static JSONObject metaJson(String kind, String uid, String s, String name, String ext, String v) {
        JSONObject m = new JSONObject();
        try {
            m.put("v", "v16".equals(v) ? 16 : 17);
            m.put("kind", kind);
            m.put("uid", uid);
            m.put("name", name);
            if (s != null) m.put("s", s);
            if (ext != null) m.put("extends", ext);
        } catch (Exception ignored) { }
        return m;
    }
}
