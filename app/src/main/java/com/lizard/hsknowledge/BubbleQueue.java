package com.lizard.hsknowledge;

import java.util.ArrayDeque;

/**
 * 小提示的纯队列状态（不碰 Android View / Handler，桌面可单测）。
 *
 * 约定：队头是“当前正在显示的那一条”，调用方按 currentDurationMs() 定时，到点
 * removeCurrent() 后再显示新的队头。总数 >= FAST_AT 时剩余每条都是 1 秒（含当前显示
 * 中的那条也要缩短），<=4 时是 3 秒。总数硬上限 MAX：add 后若变为 11，会直接丢弃
 * 当时显示中的队头并返回 true，调用方必须立刻切到新的队头（新提示不丢，只砍当前）。
 */
final class BubbleQueue {
    static final int FAST_AT = 5;
    static final int MAX = 10;
    static final long NORMAL_MS = 3000L;
    static final long FAST_MS = 1000L;

    private final ArrayDeque<String> q = new ArrayDeque<String>();

    static long durationForCount(int count) {
        return count >= FAST_AT ? FAST_MS : NORMAL_MS;
    }

    /** @return true = 刚发生“超过 MAX，强制丢弃当前队头”；调用方应立即切换到新的队头显示。 */
    boolean add(String text) {
        if (text == null || text.length() == 0) return false;
        q.addLast(text);
        if (q.size() > MAX) {
            q.removeFirst();     // 被掐掉的是当时正在显示的那条；新的一条留在队尾
            return true;
        }
        return false;
    }

    int size() { return q.size(); }
    boolean isEmpty() { return q.isEmpty(); }
    String current() { return q.peekFirst(); }
    String removeCurrent() { return q.pollFirst(); }
    long currentDurationMs() { return durationForCount(q.size()); }
}
