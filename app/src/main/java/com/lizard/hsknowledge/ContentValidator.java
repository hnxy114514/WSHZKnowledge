package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * W6 自定义内容包（拓展包 / 独立自定义科目）的格式校验，纯 JSON、可桌面单测。
 * 规则见 docs/内容格式规范.md；App 导入与 tools/check_custom.py 用同一套规则。
 *
 * 包的文件结构与云端科目包一致：
 *   subject.json + knowledge/nodes.json (+ knowledge/img/) + 可选 examples/examples.json (+ examples/img/)
 *   + 可选 modules/formulas.json。
 */
final class ContentValidator {
    private ContentValidator() { }

    static final int DATA_VERSION = 17;
    static final int MAX_NODES = 5000;
    static final int MAX_DEPTH = 6;
    static final int MAX_BODY = 20000;
    static final int MAX_NAME = 60;
    static final int MAX_PACK_NAME = 30;
    static final int MAX_TEXT = 20000;
    static final int MAX_FORMULA_NOTE = 120;
    static final int MIN_UID = 6;
    static final int MAX_UID = 64;
    static final int MAX_NODE_ID = 80;

    static final String[] OFFICIAL_KEYS = {
            "chinese", "math", "english", "physics", "chem", "bio", "politics", "history", "geography"
    };

    static boolean isOfficialKey(String s) {
        if (s == null) return false;
        for (String k : OFFICIAL_KEYS) if (k.equals(s)) return true;
        return false;
    }

    /** 与 MainActivity.stableKey 同规则：跳过任意 6 位纯数字段。 */
    static String stableKey(String id) {
        if (id == null || id.length() == 0) return "";
        StringBuilder sb = new StringBuilder(id.length());
        int n = id.length();
        int i = 0;
        while (i < n) {
            int j = id.indexOf('-', i);
            if (j < 0) j = n;
            if (!isSixDigits(id, i, j)) {
                if (sb.length() > 0) sb.append('-');
                sb.append(id, i, j);
            }
            i = j + 1;
        }
        return sb.toString();
    }

    private static boolean isSixDigits(String s, int from, int to) {
        if (to - from != 6) return false;
        for (int i = from; i < to; i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private static boolean hasSixDigitSegment(String id) {
        if (id == null) return false;
        int n = id.length();
        int i = 0;
        while (i < n) {
            int j = id.indexOf('-', i);
            if (j < 0) j = n;
            if (isSixDigits(id, i, j)) return true;
            i = j + 1;
        }
        return false;
    }

    /** 新节点 ID：u- 开头 + 小写字母/数字/连字符；不含 6 位纯数字段（否则 stableKey 会把它吃掉）。 */
    static boolean isNewNodeId(String id) {
        if (id == null || !id.startsWith("u-") || id.length() < 4 || id.length() > MAX_NODE_ID) return false;
        for (int i = 2; i < id.length(); i++) {
            char c = id.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-')) return false;
        }
        return !hasSixDigitSegment(id);
    }

    /** 覆盖节点（底包 ID 或非 u- 的合法 ID）。允许大写字母/数字/连字符。 */
    static boolean isAnyNodeId(String id) {
        if (id == null || id.length() == 0 || id.length() > 100) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (!((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-')) return false;
        }
        return true;
    }

    /** UID：6–64 位小写字母/数字/连字符，首尾不能是连字符，不能含 6 位纯数字段，也不能占用官方科目 UID。 */
    static boolean isUid(String uid) {
        if (uid == null || uid.length() < MIN_UID || uid.length() > MAX_UID) return false;
        if (uid.charAt(0) == '-' || uid.charAt(uid.length() - 1) == '-') return false;
        for (int i = 0; i < uid.length(); i++) {
            char c = uid.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-')) return false;
        }
        return !hasSixDigitSegment(uid) && !isOfficialKey(uid);
    }

    /** 包内图片相对路径：img/…、无 .. / 反斜杠 / 空段，扩展名只收 png/jpg/jpeg/webp。 */
    static boolean isImageRel(String rel) {
        if (rel == null || !rel.startsWith("img/") || rel.length() <= 4) return false;
        if (rel.indexOf('\\') >= 0 || rel.indexOf('\0') >= 0) return false;
        String[] parts = rel.split("/", -1);
        for (String p : parts) if (p.length() == 0 || ".".equals(p) || "..".equals(p)) return false;
        String lower = rel.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp");
    }

    static boolean hasFormulaFeature(JSONObject meta) {
        if (meta == null) return false;
        JSONArray fs = meta.optJSONArray("features");
        if (fs == null) return false;
        for (int i = 0; i < fs.length(); i++) if ("formula".equals(fs.optString(i, ""))) return true;
        return false;
    }

    /** 校验 subject.json（描述文件）；错误追加到 errors，全部中文。 */
    static void validateMeta(JSONObject so, List<String> errors) {
        if (so == null) {
            errors.add("subject.json 不是有效 JSON");
            return;
        }
        int v = so.optInt("v", 0);
        if (v != DATA_VERSION) errors.add("subject.json 的 v 必须是 " + DATA_VERSION + "（当前 " + v + "）");
        String kind = so.optString("kind", "");
        if (!"extension".equals(kind) && !"subject".equals(kind)) {
            errors.add("kind 必须是 extension（拓展包）或 subject（独立自定义科目）");
        }
        String uid = so.optString("uid", "");
        if (uid.length() == 0) errors.add("缺少 uid");
        else if (!isUid(uid))
            errors.add("uid 非法：需 6–64 位小写字母/数字/连字符，首尾不能是连字符，不能含 6 位纯数字段，且不能占用官方科目 UID（当前 " + uid + "）");
        String name = so.optString("name", "");
        if (name.trim().length() == 0) errors.add("缺少 name");
        else if (name.length() > MAX_PACK_NAME) errors.add("name 不能超过 " + MAX_PACK_NAME + " 个字");
        if ("extension".equals(kind)) {
            String ext = so.optString("extends", "");
            if (ext.length() == 0) errors.add("拓展包必须用 extends 显式声明是哪个官方科目的拓展包");
            else if (!isOfficialKey(ext)) errors.add("extends 必须是官方科目 key（chinese/math/english/physics/chem/bio/politics/history/geography），当前 " + ext);
            if (so.has("s") && !so.isNull("s") && so.optString("s", "").length() > 0)
                errors.add("拓展包不要写 s，请用 extends 指定底包");
        } else if ("subject".equals(kind)) {
            String s = so.optString("s", "");
            if (!s.matches("[a-z0-9][a-z0-9-]{0,31}"))
                errors.add("独立自定义科目的 s 只能用小写字母/数字/连字符，1–32 字符");
            else if (isOfficialKey(s)) errors.add("独立自定义科目的 s 不能是官方科目 key：" + s);
            if (so.has("extends") && !so.isNull("extends") && so.optString("extends", "").length() > 0)
                errors.add("独立自定义科目不要写 extends");
        }
        if (so.has("features") && !so.isNull("features")) {
            JSONArray fs = so.optJSONArray("features");
            if (fs == null) {
                errors.add("features 必须是数组");
            } else {
                Set<String> seen = new HashSet<String>();
                for (int i = 0; i < fs.length(); i++) {
                    Object o = fs.opt(i);
                    if (!(o instanceof String)) {
                        errors.add("features 里只能放字符串");
                        continue;
                    }
                    String f = (String) o;
                    if (!"formula".equals(f)) errors.add("自定义内容只开放 formula 功能入口，不支持 features：" + f);
                    else if (!seen.add(f)) errors.add("features 重复：formula");
                }
            }
        }
    }

    static final class NodeCheck {
        int count;
        int maxDepth;
        final Set<String> leafStableIds = new HashSet<String>();
        final List<String> imageRefs = new ArrayList<String>();   // 相对包根：knowledge/img/… 或 examples/img/…
    }

    /** 校验 nodes.json；kind=subject 要求全部 ID 为 u- 新节点；kind=extension 允许顶层非 u- 的覆盖节点，其子树可沿用底包 ID。 */
    static NodeCheck validateNodes(JSONObject nodesFile, String kind, List<String> errors) {
        NodeCheck out = new NodeCheck();
        if (nodesFile == null) {
            errors.add("缺少 knowledge/nodes.json");
            return out;
        }
        int v = nodesFile.optInt("v", 0);
        if (v != DATA_VERSION) errors.add("knowledge/nodes.json 的 v 必须是 " + DATA_VERSION + "（当前 " + v + "）");
        JSONArray roots = nodesFile.optJSONArray("nodes");
        if (roots == null || roots.length() == 0) {
            errors.add("knowledge/nodes.json 缺少 nodes 或为空");
            return out;
        }
        boolean subjectKind = "subject".equals(kind);
        Set<String> seen = new HashSet<String>();
        for (int i = 0; i < roots.length(); i++) {
            JSONObject n = roots.optJSONObject(i);
            String path = "nodes[" + i + "]";
            if (n == null) {
                errors.add(path + " 不是对象");
                continue;
            }
            String id = n.optString("id", "");
            boolean underNew = subjectKind || id.startsWith("u-");
            walkNode(n, path, 1, underNew, seen, out, errors);
        }
        if (out.count > MAX_NODES) errors.add("节点总数超过上限 " + MAX_NODES + "（当前 " + out.count + "）");
        return out;
    }

    private static void walkNode(JSONObject n, String path, int depth, boolean underNew,
                                 Set<String> seen, NodeCheck out, List<String> errors) {
        out.count++;
        if (depth > out.maxDepth) out.maxDepth = depth;
        if (depth > MAX_DEPTH) errors.add(path + " 层级超过上限 " + MAX_DEPTH + " 层");
        String id = n.optString("id", "");
        if (id.length() == 0) {
            errors.add(path + " 缺少 id");
        } else {
            if (underNew) {
                if (!isNewNodeId(id))
                    errors.add(path + " 的新节点 id 非法（必须以 u- 开头、只用小写字母/数字/连字符、不含 6 位数字段）：" + id);
            } else if (!isAnyNodeId(id)) {
                errors.add(path + " 的 id 非法：" + id);
            }
            String k = stableKey(id);
            if (!seen.add(k)) errors.add(path + " 节点 id 重复（稳定编号）：" + id);
        }
        String name = n.optString("name", "");
        if (name.trim().length() == 0) errors.add(path + " 缺少 name");
        else if (name.length() > MAX_NAME) errors.add(path + " 的 name 不能超过 " + MAX_NAME + " 个字");
        boolean hasChildren = n.has("children") && !n.isNull("children");
        JSONArray kids = n.optJSONArray("children");
        if (hasChildren && kids == null) {
            errors.add(path + " 的 children 必须是数组");
            return;
        }
        if (kids != null) {
            if (kids.length() == 0) {
                errors.add(path + " 分组 children 不能为空");
                return;
            }
            for (int j = 0; j < kids.length(); j++) {
                JSONObject co = kids.optJSONObject(j);
                String cp = path + ".children[" + j + "]";
                if (co == null) errors.add(cp + " 不是对象");
                else walkNode(co, cp, depth + 1, underNew, seen, out, errors);
            }
            return;
        }
        // 叶子
        String action = n.optString("action", "");
        if (action.length() > 0) {
            if (!("daily".equals(action) || "wordbook".equals(action) || "search".equals(action)))
                errors.add(path + " 的 action 只能是 daily/wordbook/search");
        }
        String body = n.optString("body", "");
        if (action.length() == 0 && body.trim().length() == 0) errors.add(path + " 叶子需要 body 或 action");
        if (body.length() > MAX_BODY) errors.add(path + " 正文超过 " + MAX_BODY + " 字");
        if (n.has("star") && !n.isNull("star")) {
            Object st = n.opt("star");
            if (!(st instanceof Number)) errors.add(path + " 的 star 必须是 0–3 的数字");
            else {
                int star = n.optInt("star", 2);
                if (star < 0 || star > 3) errors.add(path + " 的 star 只能是 0–3");
            }
        }
        if (n.has("d") && !n.isNull("d")) {
            String d = n.optString("d", "");
            if (d.length() > 0 && !(d.length() == 6 && isSixDigits(d, 0, 6)))
                errors.add(path + " 的 d 必须是 6 位日期字符串（如 261228）");
        }
        String img = n.optString("img", "");
        if (img.length() > 0) {
            if (!isImageRel(img)) errors.add(path + " 的 img 必须是以 img/ 开头的相对路径，且 png/jpg/jpeg/webp");
            else out.imageRefs.add("knowledge/" + img);
        }
        if (n.has("extra") && !n.isNull("extra")) {
            JSONArray extra = n.optJSONArray("extra");
            if (extra == null) errors.add(path + " 的 extra 必须是数组");
            else validateBlocks(extra, path + ".extra", "knowledge", out.imageRefs, errors);
        }
        if (id.length() > 0) out.leafStableIds.add(stableKey(id));
    }

    private static void validateBlocks(JSONArray blocks, String path, String imgFolder,
                                       List<String> refs, List<String> errors) {
        for (int i = 0; i < blocks.length(); i++) {
            JSONObject b = blocks.optJSONObject(i);
            String bp = path + "[" + i + "]";
            if (b == null) {
                errors.add(bp + " 不是对象");
                continue;
            }
            String name = b.optString("name", "");
            if (name.trim().length() == 0) errors.add(bp + " 缺少 name");
            JSONArray items = b.optJSONArray("items");
            if (items == null || items.length() == 0) {
                errors.add(bp + " 缺少 items 或为空");
                continue;
            }
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                String ip = bp + ".items[" + j + "]";
                if (it == null) {
                    errors.add(ip + " 不是对象");
                    continue;
                }
                JSONArray lines = it.optJSONArray("lines");
                if (lines == null || lines.length() == 0) {
                    errors.add(ip + " 缺少 lines 或为空");
                    continue;
                }
                for (int k = 0; k < lines.length(); k++) {
                    JSONObject ln = lines.optJSONObject(k);
                    String lp = ip + ".lines[" + k + "]";
                    if (ln == null) {
                        errors.add(lp + " 不是对象");
                        continue;
                    }
                    String tone = ln.optString("tone", "");
                    if (tone.length() > 0 && !("head".equals(tone) || "body".equals(tone) || "note".equals(tone)))
                        errors.add(lp + " 的 tone 只能是 head/body/note 或省略");
                    String text = ln.optString("text", "");
                    if (text.length() > MAX_TEXT) errors.add(lp + " 的 text 超过 " + MAX_TEXT + " 字");
                    boolean hasImg = false;
                    if (ln.has("imgs") && !ln.isNull("imgs")) {
                        JSONArray imgs = ln.optJSONArray("imgs");
                        if (imgs == null) {
                            errors.add(lp + " 的 imgs 必须是数组");
                        } else {
                            for (int z = 0; z < imgs.length(); z++) {
                                String rel = imgs.optString(z, "");
                                if (!isImageRel(rel)) errors.add(lp + ".imgs[" + z + "] 必须是以 img/ 开头的相对路径，且 png/jpg/jpeg/webp");
                                else {
                                    refs.add(imgFolder + "/" + rel);
                                    hasImg = true;
                                }
                            }
                        }
                    }
                    if (text.trim().length() == 0 && !hasImg) errors.add(lp + " 需要 text 或 imgs");
                }
            }
        }
    }

    /** 校验 examples/examples.json（可选）；node 必须指向本包里的叶子稳定 ID。 */
    static void validateExamples(JSONObject examplesFile, NodeCheck nodes, List<String> errors) {
        if (examplesFile == null) return;
        int v = examplesFile.optInt("v", 0);
        if (v != DATA_VERSION) errors.add("examples/examples.json 的 v 必须是 " + DATA_VERSION + "（当前 " + v + "）");
        JSONArray blocks = examplesFile.optJSONArray("blocks");
        if (blocks == null) {
            errors.add("examples/examples.json 缺少 blocks");
            return;
        }
        for (int i = 0; i < blocks.length(); i++) {
            JSONObject b = blocks.optJSONObject(i);
            String bp = "examples.blocks[" + i + "]";
            if (b == null) {
                errors.add(bp + " 不是对象");
                continue;
            }
            String node = b.optString("node", "");
            if (node.length() == 0) errors.add(bp + " 缺少 node");
            else if (!nodes.leafStableIds.contains(stableKey(node)))
                errors.add(bp + " 的 node 不在本包的叶子节点里：" + node);
            String name = b.optString("name", "");
            if (name.trim().length() == 0) errors.add(bp + " 缺少 name");
            JSONArray items = b.optJSONArray("items");
            if (items == null || items.length() == 0) {
                errors.add(bp + " 缺少 items 或为空");
                continue;
            }
            // 借用单块校验：把 name/items 包成只有一个块的数组
            JSONObject tmp = new JSONObject();
            try {
                tmp.put("name", name.length() == 0 ? "x" : name);
                tmp.put("items", items);
            } catch (Exception ignored) { }
            JSONArray arr = new JSONArray();
            arr.put(tmp);
            validateBlocks(arr, bp, "examples", nodes.imageRefs, errors);
        }
    }

    /** 校验 modules/formulas.json（可选）：与官方公式汇总同一结构 v=1。 */
    static void validateFormulas(JSONObject fo, List<String> errors) {
        if (fo == null) return;
        if (fo.optInt("v", 0) != 1) errors.add("modules/formulas.json 的 v 必须是 1");
        JSONArray groups = fo.optJSONArray("groups");
        if (groups == null || groups.length() == 0) {
            errors.add("modules/formulas.json 缺少 groups 或为空");
            return;
        }
        Set<String> gnames = new HashSet<String>();
        Set<String> inames = new HashSet<String>();
        for (int i = 0; i < groups.length(); i++) {
            JSONObject g = groups.optJSONObject(i);
            String gp = "formulas.groups[" + i + "]";
            if (g == null) { errors.add(gp + " 不是对象"); continue; }
            String gname = g.optString("name", "").trim();
            if (gname.length() == 0) errors.add(gp + " 缺少 name");
            else if (!gnames.add(gname)) errors.add("公式分组重名：" + gname);
            JSONArray items = g.optJSONArray("items");
            if (items == null || items.length() == 0) {
                errors.add(gp + " 缺少 items 或为空");
                continue;
            }
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                String ip = gp + ".items[" + j + "]";
                if (it == null) { errors.add(ip + " 不是对象"); continue; }
                String iname = it.optString("name", "").trim();
                if (iname.length() == 0) errors.add(ip + " 缺少 name");
                else if (!inames.add(iname)) errors.add("公式名称重复：" + iname);
                String f = it.optString("f", "").trim();
                if (f.length() == 0) errors.add(ip + " 缺少 f");
                else if (f.indexOf('$') >= 0) errors.add(ip + " 的 f 不能带 $：" + iname);
                String note = it.optString("note", "");
                if (note.length() > MAX_FORMULA_NOTE) errors.add(ip + " 的 note 不能超过 " + MAX_FORMULA_NOTE + " 字");
                if (it.has("level") && !it.isNull("level")) {
                    String lv = it.optString("level", "");
                    if (lv.length() > 0 && !"教材".equals(lv) && !"结论".equals(lv))
                        errors.add(ip + " 的 level 只能是 教材 / 结论");
                }
            }
        }
    }
}
