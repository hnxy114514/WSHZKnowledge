package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;
import java.util.TreeMap;

final class SyncPolicyTest {
    public static void main(String[] args) { run(); }

    static void run() {
        try {
        // 1. learned / books / ci / 节奏
        Map<String, Integer> m = new TreeMap<String, Integer>();
        m.put("cet4", 5);
        m.put("cet6", 2);
        JSONObject o = SyncPolicy.buildManifest(m, null, null, 3, 2, "1,1,0", 20, 50, 100L, null);
        T.eq(o.optInt("v", 0), 3, "v=3");
        T.eq(o.optJSONObject("learned").optInt("cet4", 0), 5, "cet4=5");
        T.eq(o.optJSONArray("books").length(), 2, "books 2");
        T.eq(o.optJSONObject("ci").optInt("last", 0), 3, "ci.last");
        T.eq(o.optJSONObject("ci").optString("hist", ""), "1,1,0", "ci.hist");
        T.eq(o.optInt("dailyNew", 0), 20, "dailyNew");
        T.eq(o.optInt("dailyReview", 0), 50, "dailyReview");
        T.eq(o.optLong("rhythmAt", 0), 100L, "rhythmAt");
        T.ok(o.optJSONArray("cleanup") == null, "cleanup empty not written");
        T.ok(o.optJSONObject("today") == null, "today empty not written");

        // 2. cleanup / today / clearedAt 原样保留
        JSONArray cleanup = new JSONArray();
        JSONObject c1 = new JSONObject();
        c1.put("book", "cet4");
        cleanup.put(c1);
        JSONObject today = new JSONObject();
        today.put("new", 3);
        JSONObject cleared = new JSONObject();
        cleared.put("cet4", 123L);
        JSONObject o2 = SyncPolicy.buildManifest(m, cleanup, today, 0, 0, "", 10, 50, 0L, cleared);
        T.eq(o2.optJSONArray("cleanup").length(), 1, "cleanup kept");
        T.eq(o2.optJSONObject("today").optInt("new", 0), 3, "today kept");
        T.eq(o2.optJSONObject("clearedAt").optLong("cet4", 0), 123L, "clearedAt kept");

        // 3. null 安全
        JSONObject o3 = SyncPolicy.buildManifest(null, null, null, 0, 0, null, 0, 0, 0L, null);
        T.eq(o3.optJSONArray("books").length(), 0, "null learned safe");
        T.eq(o3.optJSONObject("ci").optString("hist", "x"), "", "null hist -> empty");
        } catch (Throwable t) {
            T.ok(false, "exception: " + t.getClass().getSimpleName());
        }
        T.done("SyncPolicyTest");
    }
}
