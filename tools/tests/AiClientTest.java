package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

/** AiClient 纯逻辑单测：请求体、SSE 事件解析、HTTP 错误分类。 */
public class AiClientTest {
    public static void main(String[] args) {
        T.o("AiClient buildBody");
        try {
            JSONArray msgs = new JSONArray();
            msgs.put(new JSONObject().put("role", "user").put("content", "hi"));

            JSONObject b0 = AiClient.buildBody("m1", msgs, 0.7f, 100, 1, 0);
            T.eq(b0.optString("model"), "m1", "model");
            T.eq(b0.optBoolean("stream"), true, "stream");
            T.eq(b0.optInt("max_tokens"), 100, "max_tokens");
            T.eq(b0.optString("reasoning_effort"), "medium", "think=1 -> medium");
            T.eq(b0.optJSONArray("messages").length(), 1, "messages 条数");

            JSONObject b1 = AiClient.buildBody("m1", msgs, 0.7f, 100, 2, 0);
            T.eq(b1.optString("reasoning_effort"), "high", "think=2 -> high");

            JSONObject b2 = AiClient.buildBody("m1", msgs, 0.7f, 100, 0, 0);
            T.eq(b2.has("reasoning_effort"), false, "think=0 无 reasoning_effort");

            JSONObject b3 = AiClient.buildBody("m1", msgs, 0.7f, 100, 1, 2);
            T.eq(b3.has("max_tokens"), false, "level=2 无 max_tokens");
            T.eq(b3.has("temperature"), false, "level=2 无 temperature");
            T.eq(b3.has("reasoning_effort"), false, "level=2 无 reasoning_effort");

            T.o("AiClient parseSseLine");
            AiClient.Ev e0 = AiClient.parseSseLine("data: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}");
            T.eq(e0.content, "你", "delta content");
            AiClient.Ev e1 = AiClient.parseSseLine("data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"想\"},\"finish_reason\":\"stop\"}]}");
            T.eq(e1.reasoning, "想", "reasoning_content");
            T.eq(e1.finish, "stop", "finish_reason");
            T.eq(AiClient.parseSseLine("data: [DONE]").done, true, "[DONE] done");
            T.eq(AiClient.parseSseLine("   "), null, "空行 null");
            T.eq(AiClient.parseSseLine("event: ping"), null, "非事件行 null");
            AiClient.Ev e2 = AiClient.parseSseLine("{\"choices\":[{\"message\":{\"content\":\"整段\",\"reasoning_content\":\"r\"}}]}");
            T.eq(e2.content, "整段", "非流式整段 content");
            T.eq(e2.reasoning, "r", "非流式整段 reasoning");

            T.o("AiClient classifyHttp");
            T.eq(AiClient.classifyHttp(401), "auth", "401");
            T.eq(AiClient.classifyHttp(403), "auth", "403");
            T.eq(AiClient.classifyHttp(404), "notfound", "404");
            T.eq(AiClient.classifyHttp(400), "param", "400");
            T.eq(AiClient.classifyHttp(429), "ratelimit", "429");
            T.eq(AiClient.classifyHttp(500), "server", "500");
            T.eq(AiClient.classifyHttp(503), "server", "503");
            T.eq(AiClient.classifyHttp(418), "http", "418");
        } catch (Throwable e) {
            T.ok(false, "异常：" + e);
        }
        T.done("AiClientTest");
    }
}
