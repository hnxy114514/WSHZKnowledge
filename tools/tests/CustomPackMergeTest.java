package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 拓展包合并纯逻辑：整节点覆盖/分组覆盖/原地替换/新增分组/多包顺序/缺失目标/公式合并。 */
final class CustomPackMergeTest {
    public static void main(String[] args) { run(); }

    static void run() {
        try {
            T.o("CustomPackMerge 覆盖与新增");
            JSONObject base = new JSONObject("{\"v\":17,\"nodes\":["
                    + "{\"id\":\"MA-01\",\"name\":\"第一章\",\"children\":["
                    + "{\"id\":\"261107-MA-01-01-001\",\"name\":\"旧标题\",\"body\":\"旧正文\"},"
                    + "{\"id\":\"261107-MA-01-01-002\",\"name\":\"保留\",\"body\":\"保留内容\"}]},"
                    + "{\"id\":\"MA-02\",\"name\":\"第二章\",\"children\":["
                    + "{\"id\":\"261107-MA-02-01-001\",\"name\":\"旧子节点\",\"body\":\"旧\"}]}]}");
            JSONObject ext = new JSONObject("{\"v\":17,\"nodes\":["
                    + "{\"id\":\"MA-01-01-001\",\"name\":\"新标题\",\"body\":\"新正文\"},"
                    + "{\"id\":\"MA-02\",\"name\":\"第二章（替换）\",\"children\":["
                    + "{\"id\":\"u-new-2-1\",\"name\":\"新子节点\",\"body\":\"内容\"}]},"
                    + "{\"id\":\"u-new-1\",\"name\":\"新增\",\"body\":\"新增内容\"},"
                    + "{\"id\":\"MA-NOPE\",\"name\":\"找不到\",\"body\":\"x\"}]}");
            CustomPackMerge.Result r = CustomPackMerge.applyExtension(base, ext, "数学补充", "math-ext-001");
            T.eq(r.overrides, 2, "两个覆盖（叶子 + 分组）");
            T.eq(r.added, 1, "新增顶层节点数");
            T.eq(r.missing, 1, "缺失目标计入");
            JSONArray roots = base.getJSONArray("nodes");
            T.eq(roots.length(), 3, "底包两个根 + 一个拓展分组");
            JSONObject g1 = roots.getJSONObject(0);
            T.eq(g1.getJSONArray("children").getJSONObject(0).getString("body"), "新正文", "叶子按稳定 ID 原地覆盖");
            T.eq(g1.getJSONArray("children").getJSONObject(1).getString("body"), "保留内容", "同级其它节点保留原位");
            T.eq(roots.getJSONObject(1).getString("name"), "第二章（替换）", "分组整棵替换");
            T.eq(roots.getJSONObject(1).getJSONArray("children").length(), 1, "分组子树整体换成拓展包内容");
            T.eq(roots.getJSONObject(1).getJSONArray("children").getJSONObject(0).getString("id"), "u-new-2-1", "分组子树内容来自拓展包");
            JSONObject extGroup = roots.getJSONObject(2);
            T.eq(extGroup.getString("name"), "拓展·数学补充", "新增节点收进末尾拓展分组");
            T.ok(extGroup.getString("id").startsWith("u-ext-math-ext-001"), "拓展分组 id 由 uid 生成");
            T.eq(extGroup.getJSONArray("children").length(), 1, "只收住新增节点");
            T.eq(extGroup.getJSONArray("children").getJSONObject(0).getString("id"), "u-new-1", "新增节点顺序保留");

            T.o("CustomPackMerge 多包后者覆盖前者");
            JSONObject base2 = new JSONObject(base.toString());
            JSONObject ext2 = new JSONObject("{\"v\":17,\"nodes\":["
                    + "{\"id\":\"MA-01-01-001\",\"name\":\"包2标题\",\"body\":\"包2正文\"},"
                    + "{\"id\":\"u-new-1\",\"name\":\"改新增\",\"body\":\"包2覆盖新增\"}]}");
            CustomPackMerge.Result r2 = CustomPackMerge.applyExtension(base2, ext2, "第二包", "math-ext-002");
            T.eq(r2.overrides, 2, "后一个包覆盖前一个包的节点（含 u- 新增）");
            T.eq(r2.added, 0, "没有新增顶层节点");
            T.eq(r2.missing, 0, "无缺失");
            JSONObject gx = base2.getJSONArray("nodes").getJSONObject(2);
            T.eq(gx.getJSONArray("children").getJSONObject(0).getString("body"), "包2覆盖新增", "后者覆盖先前的 u- 节点");
            T.eq(base2.getJSONArray("nodes").getJSONObject(0).getJSONArray("children").getJSONObject(0).getString("body"), "包2正文", "再次覆盖底包叶子");

            T.o("CustomPackMerge 全量覆盖带日期的原始 ID");
            JSONObject base3 = new JSONObject(base.toString());
            JSONObject ext3 = new JSONObject("{\"v\":17,\"nodes\":["
                    + "{\"id\":\"261107-MA-01-01-002\",\"name\":\"用完整 ID 覆盖\",\"body\":\"新内容\"}]}");
            CustomPackMerge.Result r3 = CustomPackMerge.applyExtension(base3, ext3, "包3", "math-ext-003");
            T.eq(r3.overrides, 1, "完整 ID 按稳定编号匹配");
            T.eq(base3.getJSONArray("nodes").getJSONObject(0).getJSONArray("children").getJSONObject(1).getString("body"), "新内容", "完整 ID 覆盖成功");

            T.o("CustomPackMerge 公式合并");
            String bfj = "{\"v\":1,\"groups\":[{\"name\":\"基础\",\"items\":[{\"name\":\"a\",\"f\":\"1\"}]}]}";
            List<String> ov = new ArrayList<String>();
            ov.add("{\"v\":1,\"groups\":[{\"name\":\"基础\",\"items\":[{\"name\":\"重复\",\"f\":\"0\"}]},{\"name\":\"拓展\",\"items\":[{\"name\":\"b\",\"f\":\"2\"}]}]}");
            String merged = CustomPackMerge.mergeFormulas(bfj, ov);
            JSONArray groups = new JSONObject(merged).getJSONArray("groups");
            T.eq(groups.length(), 2, "同名分组跳过，新分组追加");
            T.eq(groups.getJSONObject(0).getJSONArray("items").getJSONObject(0).getString("name"), "a", "底包分组优先");
            T.eq(groups.getJSONObject(1).getString("name"), "拓展", "追加分组");
            T.ok(CustomPackMerge.formulaGroupNames(bfj).contains("基础"), "公式分组名提取");

            T.o("CustomPackMerge 稳定 ID 收集");
            T.ok(CustomPackMerge.collectStableIds(base3).contains("MA-01-01-001"), "收集叶子稳定 ID");
            T.ok(CustomPackMerge.collectStableIds(base3).contains("MA-02"), "收集分组稳定 ID");
        } catch (Exception e) {
            T.ok(false, "异常: " + e);
        }
        System.exit(T.done("CustomPackMergeTest"));
    }
}
