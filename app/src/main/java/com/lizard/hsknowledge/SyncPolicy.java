package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;

/**
 * 同步清单的纯构造（不碰 Context / File / 网络）。阶段 3：从 WordCloud.pushManifest 抽出。
 * 只负责「把已知数据组装成 manifest JSON」，网络写入仍由 WordCloud 做。
 */
final class SyncPolicy {
    private SyncPolicy() {}

    static JSONObject buildManifest(Map<String, Integer> learnedMap, JSONArray cleanup,
                                    JSONObject today, int ciLast, int ciStreak, String ciHist,
                                    int dailyNew, int dailyReview, long rhythmAt,
                                    JSONObject clearedAt) {
        try {
            JSONObject o = new JSONObject();
            JSONObject learned = new JSONObject();
            JSONArray books = new JSONArray();
            if (learnedMap != null) {
                for (Map.Entry<String, Integer> en : learnedMap.entrySet()) {
                    books.put(en.getKey());
                    learned.put(en.getKey(), en.getValue());
                }
            }
            JSONObject ci = new JSONObject();
            ci.put("last", ciLast);
            ci.put("streak", ciStreak);
            ci.put("hist", ciHist == null ? "" : ciHist);

            o.put("v", 3);
            if (today != null && today.length() > 0) o.put("today", today);
            o.put("books", books);
            o.put("learned", learned);
            o.put("ci", ci);
            o.put("dailyNew", dailyNew);
            o.put("dailyReview", dailyReview);
            o.put("rhythmAt", rhythmAt);
            if (clearedAt != null && clearedAt.length() > 0) o.put("clearedAt", clearedAt);
            if (cleanup != null && cleanup.length() > 0) o.put("cleanup", cleanup);
            return o;
        } catch (Throwable t) {
            return new JSONObject();
        }
    }
}
