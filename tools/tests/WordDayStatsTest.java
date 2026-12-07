package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

/** WordDayStats：今日块合并/规范化/计数。只测纯 JSON 逻辑，不碰 Context。 */
public final class WordDayStatsTest {
    private static JSONObject today(int day, int neu, int review, long at) throws Exception {
        JSONObject o = new JSONObject();
        o.put("day", day);
        o.put("new", neu);
        o.put("review", review);
        o.put("reviewTotal", 0);
        o.put("at", at);
        o.put("fv", WordDayStats.FV);
        return o;
    }

    private static JSONObject ids(JSONArray b1) throws Exception {
        JSONObject o = new JSONObject();
        o.put("b1", b1);
        return o;
    }

    public static void main(String[] args) {
        try {
            // 不同天：取 at 新的那份
            JSONObject a = today(100, 2, 0, 100L);
            JSONObject b = today(101, 3, 1, 200L);
            JSONObject m = WordDayStats.mergeToday(a, b);
            T.eq(m.optInt("day", 0), 101, "merge different days -> newer day");
            T.eq(m.optInt("new", 0), 3, "merge different days -> newer new");

            // 同一天：计数取 max，清单并集
            JSONObject x = today(100, 2, 0, 100L);
            x.put("newIds", ids(new JSONArray("[1,2]")));
            JSONObject y = today(100, 5, 0, 200L);
            y.put("newIds", ids(new JSONArray("[2,3]")));
            JSONObject mm = WordDayStats.mergeToday(x, y);
            T.eq(mm.optInt("new", 0), 3, "same day new = union when lists exist");
            JSONArray merged = mm.optJSONObject("newIds").optJSONArray("b1");
            T.eq(merged.length(), 3, "newIds union size");

            // 清空一本书：云端旧计数还在（new=5），但清单里那本书已删——按清单重算，不虚高
            JSONObject z = today(100, 5, 0, 200L);
            JSONObject zIds = new JSONObject();
            zIds.put("b2", new JSONArray("[3]"));
            z.put("newIds", zIds);
            T.eq(WordDayStats.mergeToday(x, z).optInt("new", 0), 3, "cleared book not counted back");

            // 两侧都无清单：退回取 max
            T.eq(WordDayStats.mergeToday(today(100, 2, 0, 1L), today(100, 3, 0, 2L)).optInt("new", 0),
                    3, "no lists -> max");

            // 旧协议（fv=0）清单不并，计数仍取 max
            JSONObject old = new JSONObject();
            old.put("day", 100); old.put("new", 1); old.put("review", 0); old.put("reviewTotal", 0); old.put("at", 300L);
            old.put("newIds", ids(new JSONArray("[9]")));
            JSONObject mo = WordDayStats.mergeToday(x, old);
            JSONArray moIds = mo.optJSONObject("newIds").optJSONArray("b1");
            T.eq(moIds.length(), 2, "old fv list not unioned");

            // canonToday：at 不参与；new 不同则不同
            JSONObject c1 = today(100, 2, 0, 1L);
            JSONObject c2 = today(100, 2, 0, 999L);
            T.eq(WordDayStats.canonToday(c1), WordDayStats.canonToday(c2), "canon ignores at");
            JSONObject c3 = today(100, 7, 0, 999L);
            T.ok(!WordDayStats.canonToday(c1).equals(WordDayStats.canonToday(c3)), "canon differs when new differs");

            // countIds
            JSONObject cnt = new JSONObject();
            JSONObject b1 = new JSONObject();
            b1.put("b1", new JSONArray("[1,2]"));
            b1.put("b2", new JSONArray("[3]"));
            T.eq(WordDayStats.countIds(b1), 3, "countIds sum");
        } catch (Exception e) {
            T.ok(false, "json exception: " + e);
        }
        System.exit(T.done("WordDayStatsTest"));
    }
}
