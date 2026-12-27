package com.lizard.hsknowledge;

/**
 * 屏幕注册表（纯 Java，桌面可单测）。
 *
 * 把“每屏的 View、滚动容器、懒建回调、返回目标”收在一处。MainActivity 负责提供
 * Android View，注册表负责按 id 分发；这样 showScreen 不再维护两套手写数组，
 * 新增/漏注册也会在启动时直接报错。
 */
final class ScreenRegistry<V, S> {
    interface Builder { void build(); }
    interface Back { int target(); }

    private final Object[] views;
    private final Object[] scrolls;
    private final Builder[] builders;
    private final Back[] backs;

    ScreenRegistry(int count) {
        if (count <= 0) throw new IllegalArgumentException("count <= 0");
        views = new Object[count];
        scrolls = new Object[count];
        builders = new Builder[count];
        backs = new Back[count];
    }

    void screen(int id, V view, S scroll, Builder builder, Back back) {
        if (id < 0 || id >= views.length) throw new IndexOutOfBoundsException("screen " + id);
        if (views[id] != null) throw new IllegalStateException("重复注册 screen " + id);
        if (view == null) throw new IllegalArgumentException("screen " + id + " 没有 View");
        views[id] = view;
        scrolls[id] = scroll;
        builders[id] = builder;
        backs[id] = back;
    }

    boolean has(int id) {
        return id >= 0 && id < views.length && views[id] != null;
    }

    @SuppressWarnings("unchecked")
    V view(int id) {
        return id >= 0 && id < views.length ? (V) views[id] : null;
    }

    @SuppressWarnings("unchecked")
    S scroll(int id) {
        return id >= 0 && id < scrolls.length ? (S) scrolls[id] : null;
    }

    /** 懒建回调；页面已在 buildUi 建好则传 null。 */
    void build(int id) {
        if (id >= 0 && id < builders.length && builders[id] != null) builders[id].build();
    }

    int back(int id) {
        return id >= 0 && id < backs.length && backs[id] != null ? backs[id].target() : -1;
    }

    int count() { return views.length; }

    int registeredViews() {
        int n = 0;
        for (Object v : views) if (v != null) n++;
        return n;
    }

    /** 启动时校验所有屏幕都登记了 View；漏一个立即暴露，不等切页时 NPE。 */
    void requireViews() {
        for (int i = 0; i < views.length; i++) {
            if (views[i] == null) throw new IllegalStateException("屏幕未注册: " + i);
        }
    }
}
