package com.lizard.hsknowledge;

/** 按每日新词估算背完剩余词要多少天（纯函数，桌面可测）。 */
final class Eta {
    private Eta() {}

    /** remaining 已背完返回 0；perDay 非法返回 -1（无法估算）。 */
    static int daysLeft(int remaining, int perDay) {
        if (remaining <= 0) return 0;
        if (perDay <= 0) return -1;
        return (remaining + perDay - 1) / perDay;
    }
}
