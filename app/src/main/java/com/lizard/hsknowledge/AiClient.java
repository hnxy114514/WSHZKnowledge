package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

/** AI 接口纯逻辑：请求体、SSE 事件解析、HTTP 错误分类。
 *  不依赖 Activity / 网络，可直接单元测试（tools/tests/AiClientTest.java）。
 *  从 AiChatScreen 抽出（2026-12-07），聊天页只负责「发请求 + 渲染」。 */
final class AiClient {

    private AiClient() { }

    /** 请求体：level 0 带思考强度，level 1 去掉思考，level 2 只留 model/messages（降级重试）。 */
    static JSONObject buildBody(String model, JSONArray ctx, float temp, int maxTok, int think, int level) {
        JSONObject b = new JSONObject();
        try {
            b.put("model", model);
            b.put("messages", ctx);
            b.put("stream", true);
            if (level < 2) {
                b.put("max_tokens", maxTok);
                b.put("temperature", temp);
            }
            if (level == 0 && think > 0) {
                b.put("reasoning_effort", think == 1 ? "medium" : "high");
            }
        } catch (Throwable ignored) { }
        return b;
    }

    /** 一个事件块：正文增量、思考增量、结束原因；done 表示收到 [DONE]。 */
    static final class Ev {
        String content = "";
        String reasoning = "";
        String finish = "";
        boolean done;
    }

    /** 解析一行 SSE：非事件行返回 null；[DONE] 返回 done=true；data:{...} 或裸 {...} 解析成 Ev。 */
    static Ev parseSseLine(String line) {
        if (line == null) return null;
        String s = line.trim();
        if (s.length() == 0) return null;
        if (s.startsWith("data:")) {
            String d = s.substring(5).trim();
            if ("[DONE]".equals(d)) {
                Ev ev = new Ev();
                ev.done = true;
                return ev;
            }
            return parseEventJson(d);
        }
        if (s.startsWith("{")) return parseEventJson(s);
        return null;
    }

    /** 解析一个 JSON 事件（流式 delta 或非流式 message 都兼容）。 */
    static Ev parseEventJson(String json) {
        Ev ev = new Ev();
        try {
            JSONObject o = new JSONObject(json);
            JSONArray ch = o.optJSONArray("choices");
            if (ch == null || ch.length() == 0) return ev;
            JSONObject c0 = ch.optJSONObject(0);
            if (c0 == null) return ev;
            String fr = optStr(c0, "finish_reason");
            if (fr.length() > 0) ev.finish = fr;
            JSONObject delta = c0.optJSONObject("delta");
            if (delta == null) delta = c0.optJSONObject("message");
            if (delta != null) {
                ev.reasoning = optStr(delta, "reasoning_content");
                ev.content = optStr(delta, "content");
            }
        } catch (Throwable ignored) { }
        return ev;
    }

    /** HTTP 状态分类：auth(401/403) / notfound(404) / ratelimit(429) / param(400) / server(5xx) / http(其他)。 */
    static String classifyHttp(int code) {
        if (code == 401 || code == 403) return "auth";
        if (code == 404) return "notfound";
        if (code == 400) return "param";
        if (code == 429) return "ratelimit";
        if (code >= 500) return "server";
        return "http";
    }

    private static String optStr(JSONObject o, String k) {
        if (o == null) return "";
        String v = o.optString(k, "");
        return v == null || "null".equals(v) ? "" : v;
    }
}
