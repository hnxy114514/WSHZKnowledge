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

    /** 复刻 WordHomeScreen 的颜色判断：有进行中的轮，或一轮都还没背完 → 蓝。 */
    private static boolean blue(int rounds, int active) {
        return active == 1 || rounds == 0;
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
            JSONObject counts = WordDayStats.mergeToday(today(100, 2, 0, 1L), today(100, 3, 0, 2L));
            T.eq(WordDayStats.mergeToday(counts, counts).optInt("new", 0), 3,
                    "repeated merge preserves count without lists");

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

            // planDone（今天背完了没）：同一天取或，旧客户端缺字段时保留有值的；canon 要能看出差别
            JSONObject pd0 = today(100, 2, 0, 1L);
            pd0.put("planDone", 0);
            JSONObject pd1 = today(100, 2, 0, 2L);
            pd1.put("planDone", 1);
            T.eq(WordDayStats.mergeToday(pd0, pd1).optInt("planDone", 0), 1, "planDone merge -> 1");
            T.eq(WordDayStats.mergeToday(pd1, pd0).optInt("planDone", 0), 1, "planDone merge -> 1 reversed");
            JSONObject pdOld = today(100, 2, 0, 3L);   // 旧版本传的块，没有 planDone
            T.eq(WordDayStats.mergeToday(pdOld, pd1).optInt("planDone", 0), 1, "planDone kept when other side old");
            T.ok(!WordDayStats.canonToday(pd0).equals(WordDayStats.canonToday(pd1)),
                    "canon differs when planDone differs");

            // ---- 对抗用例：planDone 跨设备同步的边界 ----
            // 1) 跨天：昨天完成（planDone=1）不能带到今天
            JSONObject yday = today(99, 50, 0, 100L);
            yday.put("planDone", 1);
            JSONObject tday = today(100, 0, 0, 200L);
            tday.put("planDone", 0);
            JSONObject mday = WordDayStats.mergeToday(yday, tday);
            T.eq(mday.optInt("day", 0), 100, "planDone: newer day wins");
            T.eq(mday.optInt("planDone", 0), 0, "planDone: yesterday's done not carried to today");

            // 2) 旧客户端（有一天的块但没有 planDone 字段）上传：本地今天已完成，不能被抹掉
            JSONObject newWithDone = today(100, 3, 0, 300L);
            newWithDone.put("planDone", 1);
            JSONObject oldNoField = today(100, 9, 0, 400L);   // 没有 planDone
            T.eq(WordDayStats.mergeToday(newWithDone, oldNoField).optInt("planDone", 0), 1,
                    "planDone: old client cannot erase done");

            // 3) planDoneAction：null / 缺字段 = 别动；1 = 置位；0 或异常值 = 清掉
            T.ok(WordDayStats.planDoneAction(null) == null, "planDoneAction: null -> null");
            T.ok(WordDayStats.planDoneAction(pdOld) == null, "planDoneAction: missing -> null");
            T.ok(WordDayStats.planDoneAction(pd1).intValue() == 1, "planDoneAction: 1 -> 1");
            T.ok(WordDayStats.planDoneAction(pd0).intValue() == 0, "planDoneAction: 0 -> 0");
            JSONObject pdWeird = today(100, 2, 0, 5L);
            pdWeird.put("planDone", 2);
            T.ok(WordDayStats.planDoneAction(pdWeird).intValue() == 0, "planDoneAction: non-1 -> 0");

            // 4) 空块与对称性：合并结果不依赖参数顺序
            JSONObject empty = new JSONObject();
            T.eq(WordDayStats.mergeToday(empty, pd1).optInt("planDone", 0), 1, "planDone: merge empty+done");
            T.eq(WordDayStats.canonToday(WordDayStats.mergeToday(pd0, pd1)),
                    WordDayStats.canonToday(WordDayStats.mergeToday(pd1, pd0)), "planDone: merge symmetric");

            // 5) 端到端推演：手表背完（new=50、rounds=1、planDone=1）→ 手机本地只学了 10 个、没背完
            JSONObject watch = today(100, 50, 0, 500L);
            JSONObject watchIds = new JSONObject();
            watchIds.put("b1", new JSONArray("[1,2,3]"));
            watch.put("newIds", watchIds);
            watch.put("rounds", 1);
            watch.put("planDone", 1);
            JSONObject phone = today(100, 10, 0, 100L);
            phone.put("planDone", 0);
            JSONObject mergedE2e = WordDayStats.mergeToday(phone, watch);
            T.eq(mergedE2e.optInt("planDone", 0), 1, "e2e: phone shows done after merge");
            T.eq(mergedE2e.optInt("rounds", 0), 1, "e2e: rounds max");
            T.eq(mergedE2e.optInt("new", 0), 3, "e2e: new from union list");
            T.ok(WordDayStats.planDoneAction(mergedE2e).intValue() == 1, "e2e: apply action = set done");

            // 6) 反方向：手机背完，手表今天没有记录（readToday 空）→ 直接拿手机的块
            JSONObject phoneDone = today(100, 20, 0, 600L);
            phoneDone.put("planDone", 1);
            T.eq(WordDayStats.mergeToday(empty, phoneDone).optInt("planDone", 0), 1,
                    "e2e: watch without today takes phone's done");

            // 7) 一天最多 3 轮：设备分别背完 1 轮和 3 轮取 3；跨天不继承；异常值 clamp 到 3
            JSONObject r1 = today(100, 0, 0, 1L);
            r1.put("rounds", 1);
            r1.put("planDone", 1);
            JSONObject r3 = today(100, 0, 0, 2L);
            r3.put("rounds", 3);
            r3.put("planDone", 1);
            T.eq(WordDayStats.mergeToday(r1, r3).optInt("rounds", 0), 3, "rounds: 1+3 -> 3");
            JSONObject ry = today(99, 0, 0, 3L);
            ry.put("rounds", 3);
            T.eq(WordDayStats.mergeToday(ry, r1).optInt("rounds", 0), 1, "rounds: yesterday's 3 not carried");
            JSONObject r9 = today(100, 0, 0, 4L);
            r9.put("rounds", 9);
            T.eq(WordDayStats.mergeToday(r9, r1).optInt("rounds", 0), 3, "rounds: weird 9 clamped to 3");
            // canon 必须能看出轮数变化，否则手机同步到第 2/3 轮后主页不重绘
            T.ok(!WordDayStats.canonToday(r1).equals(WordDayStats.canonToday(r3)),
                    "canon differs when rounds differs");

            // 8) 推送清单：buildManifest 必须原样带上 today（含 planDone / rounds），否则手表推上去就丢
            java.util.Map<String, Integer> learned = new java.util.HashMap<String, Integer>();
            learned.put("b1", 100);
            JSONObject mf = SyncPolicy.buildManifest(learned, new JSONArray(), watch, 0, 0, "", 50, 10, 0L, null);
            JSONObject todayOut = mf.optJSONObject("today");
            T.ok(todayOut != null, "manifest: today present");
            T.eq(todayOut == null ? -1 : todayOut.optInt("planDone", 0), 1, "manifest: planDone carried");
            T.eq(todayOut == null ? -1 : todayOut.optInt("rounds", 0), 1, "manifest: rounds carried");

            // 9) reviewed 清单也要进 canon：否则手机同步到「今天复习的词」后不重绘
            JSONObject rv1 = today(100, 0, 0, 1L);
            JSONObject rv2 = today(100, 0, 0, 2L);
            JSONObject rvMap = new JSONObject();
            rvMap.put("b1", new JSONArray("[7]"));
            rv2.put("reviewed", rvMap);
            T.ok(!WordDayStats.canonToday(rv1).equals(WordDayStats.canonToday(rv2)),
                    "canon differs when reviewed differs");

            // 10) 进行中的轮（active）：颜色判断的核心，跨设备不能粘住
            JSONObject aNo = today(100, 0, 0, 1L);
            aNo.put("rounds", 1);
            aNo.put("planDone", 1);
            aNo.put("active", 0);
            JSONObject aYes = today(100, 0, 0, 2L);
            aYes.put("rounds", 1);
            aYes.put("active", 1);
            // 同轮数：一边进行中 → 进行中（两台设备都可能开着同一轮）
            T.eq(WordDayStats.mergeToday(aNo, aYes).optInt("active", 0), 1, "active: same rounds -> or");
            // 轮数不同：以完成更多轮的设备为准。背完一轮后 active 必须是 0，不能被旧设备粘住
            JSONObject staleActive = today(100, 0, 0, 3L);
            staleActive.put("rounds", 0);
            staleActive.put("active", 1);
            T.eq(WordDayStats.mergeToday(aNo, staleActive).optInt("active", 0), 0,
                    "active: finished round wins over stale active");
            // 跨天：昨天的进行中不能带到今天
            JSONObject yActive = today(99, 0, 0, 4L);
            yActive.put("rounds", 1);
            yActive.put("active", 1);
            T.eq(WordDayStats.mergeToday(yActive, aNo).optInt("active", 0), 0,
                    "active: yesterday's active not carried");
            // canon 必须能看出 active 变化，否则同步后按钮不重绘
            T.ok(!WordDayStats.canonToday(aNo).equals(WordDayStats.canonToday(aYes)),
                    "canon differs when active differs");
            // roundActiveAction：null / 缺字段 = 别动；1 = 置位；0 = 清掉
            T.ok(WordDayStats.roundActiveAction(null) == null, "activeAction: null -> null");
            T.ok(WordDayStats.roundActiveAction(pdOld) == null, "activeAction: missing -> null");
            T.ok(WordDayStats.roundActiveAction(aYes).intValue() == 1, "activeAction: 1 -> 1");
            T.ok(WordDayStats.roundActiveAction(aNo).intValue() == 0, "activeAction: 0 -> 0");

            // 11) 颜色推导（与 WordHomeScreen 同一套条件）：蓝 = 有进行中的轮，或一轮都没背完
            T.ok(blue(0, 0), "color: 第一轮没开始 blue");
            T.ok(!blue(1, 0), "color: 第一轮背完 gray");
            T.ok(blue(1, 1), "color: 第二轮进行中 blue");
            T.ok(!blue(2, 0), "color: 第二轮背完 gray");
            T.ok(blue(2, 1), "color: 第三轮进行中 blue");
            T.ok(!blue(3, 0), "color: 第三轮背完 gray");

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
