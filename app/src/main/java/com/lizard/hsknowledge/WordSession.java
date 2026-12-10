package com.lizard.hsknowledge;

import org.json.JSONObject;

/** 会话（「背到哪了」）的协议判定，集中在这里。
 *
 *  以前 active/ts/mode 的判定散在 buildSessionJson 和 applySession 里，
 *  两边各写一份条件，改一处忘另一处就会出现「空会话盖掉手表进度」这种 bug。
 */
final class WordSession {

    private WordSession() { }

    /** 会话超过两天就过期：旧设备残留的会话不该把现在正在背的盖掉。 */
    static final long EXPIRE_MS = 2L * 86400000L;

    /** 有没有真实进度：队列没走完，并且已经推进过或背过词。
     *  点开学习页没背就退，队列虽然没走完，也不能算「进行中」。 */
    static boolean active(int[] queue, int pos, boolean countedOrDone) {
        return queue != null && pos < queue.length && (pos > 0 || countedOrDone);
    }

    static boolean expired(long ts) {
        return ts > 0 && System.currentTimeMillis() - ts > EXPIRE_MS;
    }

    static int mode(JSONObject o) {
        return o == null ? -1 : o.optInt("mode", -1);
    }

    static long ts(JSONObject o) {
        return o == null ? 0 : o.optLong("ts", 0);
    }

    /** 会话是不是「今天」的。跨天不续背：昨天的轮今天从新的一轮开始。
     *  新会话带 day 字段；旧会话没有 day，按 ts 换算成本地日号兜底。 */
    static boolean sameDay(JSONObject o, int today) {
        if (o == null) return false;
        int d = o.optInt("day", 0);
        if (d > 0) return d == today;
        long t = ts(o);
        if (t <= 0) return false;
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        return (int) ((t + tz.getOffset(t)) / 86400000L) == today;
    }
}
