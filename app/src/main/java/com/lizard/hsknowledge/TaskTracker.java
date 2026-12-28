package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * W7 后台任务追踪器（纯 Java，可桌面单测）。
 *
 * 每个后台任务 start(tag) 得到一个 Token；任务结束时 finish(token)；
 * 页面销毁时 cancelAll() 之后所有令牌都视为取消、新任务一启动就取消；
 * 进行中的线程在 bindThread 后也会被 interrupt。失败通过 recordFailure(module, context, e)
 * 记录来源（只保留最近 20 条），不会静默丢失。
 *
 * MainActivity 里的 runBg / postUi 用它实现“后台执行 + 主线程回调 + 页面销毁后取消”。
 */
final class TaskTracker {
    private static final int MAX_FAILURES = 20;

    static final class Token {
        final String tag;
        private volatile boolean cancelled;
        private volatile Thread thread;

        Token(String tag) {
            this.tag = tag == null ? "" : tag;
        }

        String tag() { return tag; }

        boolean isCancelled() { return cancelled; }

        void cancel() {
            cancelled = true;
            Thread t = thread;
            if (t != null) {
                try { t.interrupt(); } catch (Exception ignored) { }
            }
        }

        void bindThread(Thread t) {
            thread = t;
            if (cancelled && t != null) {
                try { t.interrupt(); } catch (Exception ignored) { }
            }
        }
    }

    private final List<Token> active = new ArrayList<Token>();
    private final List<String> failures = new ArrayList<String>();
    private boolean disposed;

    /** 开始一个具名任务；已销毁时返回的令牌直接处于取消状态且不进入活动表。 */
    synchronized Token start(String tag) {
        Token t = new Token(tag);
        if (disposed) {
            t.cancel();
        } else {
            active.add(t);
        }
        return t;
    }

    /** 任务结束（无论成功失败都调用）。 */
    synchronized void finish(Token t) {
        if (t != null) active.remove(t);
    }

    /** 页面销毁：取消全部活动任务，并让之后开启的任务立即取消。 */
    void cancelAll() {
        List<Token> copy;
        synchronized (this) {
            disposed = true;
            copy = new ArrayList<Token>(active);
            active.clear();
        }
        for (Token t : copy) t.cancel();
    }

    /** 该令牌是否已取消（含整页已销毁）。 */
    synchronized boolean isCancelled(Token t) {
        return disposed || t == null || t.isCancelled();
    }

    synchronized int activeCount() { return active.size(); }

    synchronized boolean isDisposed() { return disposed; }

    /** 记录一次失败，带模块/上下文/异常类型与消息；只留最近 MAX_FAILURES 条。 */
    void recordFailure(String module, String context, Throwable e) {
        String line = describe(module, context, e);
        synchronized (this) {
            if (failures.size() >= MAX_FAILURES) failures.remove(0);
            failures.add(line);
        }
    }

    static String describe(String module, String context, Throwable e) {
        String m = module == null ? "" : module;
        String c = context == null ? "" : context;
        String detail;
        if (e == null) {
            detail = "unknown";
        } else {
            String msg = e.getMessage();
            detail = e.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
        }
        return "[" + m + "] " + c + " -> " + detail;
    }

    synchronized List<String> failures() {
        return new ArrayList<String>(failures);
    }

    synchronized void clearFailures() { failures.clear(); }
}
