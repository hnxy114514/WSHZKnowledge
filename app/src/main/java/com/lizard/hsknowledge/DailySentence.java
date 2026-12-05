package com.lizard.hsknowledge;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 每日一句：调一言（hitokoto）接口取一批句子并清洗。
 * UI 只管拿到 List 之后怎么显示，网络和解析都在这里。
 */
final class DailySentence {
    /** 每类至少备这么多条。 */
    static final int WANT = 10;
    private static final String API = "https://v1.hitokoto.cn/";

    private DailySentence() {
    }

    /** kind = "phil"（哲理）或 "poem"（诗词）；取不到返回空表，绝不编句子。 */
    static List<String> fetch(String kind) {
        List<String> got = new ArrayList<String>();
        String cats = "phil".equals(kind) ? "c=k&c=d" : "c=i";
        for (int i = 0; i < WANT * 3 && got.size() < WANT; i++) {
            try {
                String body = Http.getText(API + "?" + cats + "&encode=json&charset=utf-8",
                        "application/json", 4000, 5000);
                JSONObject o = new JSONObject(body);
                String t = o.optString("hitokoto", "").trim();
                String from = o.optString("from", "").trim();
                String who = o.optString("from_who", "").trim();
                if (t.length() == 0) continue;
                if ("null".equalsIgnoreCase(who)) who = "";
                if ("null".equalsIgnoreCase(from)) from = "";
                String src = who.length() > 0 ? who : from;
                String line = src.length() > 0 ? (t + "\n—— " + src) : t;
                if (!got.contains(line)) got.add(line);
            } catch (Exception ignored) {
                // 单次失败继续下一次；全失败返回空表，由界面提示
            }
        }
        return got;
    }
}
