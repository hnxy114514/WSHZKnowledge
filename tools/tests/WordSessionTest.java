package com.lizard.hsknowledge;

import org.json.JSONObject;

/** WordSession：active / expired / mode / ts 边界。 */
public final class WordSessionTest {
    public static void main(String[] args) {
        int[] q = new int[]{1, 2, 3};

        T.ok(!WordSession.active(null, 0, true), "null queue not active");
        T.ok(!WordSession.active(q, 0, false), "opened but no progress -> not active");
        T.ok(WordSession.active(q, 0, true), "counted or done -> active");
        T.ok(WordSession.active(q, 1, false), "pos advanced -> active");
        T.ok(!WordSession.active(q, 3, true), "queue finished -> not active");

        long now = System.currentTimeMillis();
        T.ok(WordSession.expired(now - 3L * 86400000L), "3 days old -> expired");
        T.ok(!WordSession.expired(now - 86400000L), "1 day old -> not expired");
        T.ok(!WordSession.expired(0), "ts 0 -> not expired");
        T.ok(!WordSession.expired(now), "now -> not expired");

        T.eq(WordSession.mode(null), -1, "mode null -> -1");
        T.eq(WordSession.ts(null), 0L, "ts null -> 0");

        try {
            JSONObject o = new JSONObject();
            o.put("mode", 2);
            o.put("ts", 123456789L);
            T.eq(WordSession.mode(o), 2, "mode from json");
            T.eq(WordSession.ts(o), 123456789L, "ts from json");
        } catch (Exception e) {
            T.ok(false, "json build threw " + e);
        }
        System.exit(T.done("WordSessionTest"));
    }
}
