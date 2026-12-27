package com.lizard.hsknowledge;

/** 屏幕注册表：缺页/重复/懒建/返回目标。 */
public final class ScreenRegistryTest {
    public static void main(String[] args) {
        ScreenRegistry<Object, Object> r = new ScreenRegistry<Object, Object>(3);
        T.eq(r.count(), 3, "count");
        r.screen(0, "v0", "s0", null, new ScreenRegistry.Back() {
            public int target() { return 7; }
        });
        T.eq(r.back(0), 7, "back target");
        T.eq(r.view(0), "v0", "view getter");
        T.eq(r.scroll(0), "s0", "scroll getter");
        T.ok(r.has(0) && !r.has(1), "has/not has");

        final int[] built = new int[]{0};
        r.screen(1, "v1", null, new ScreenRegistry.Builder() {
            public void build() { built[0]++; }
        }, null);
        r.build(1);
        T.eq(built[0], 1, "lazy builder called");
        r.build(2);
        T.eq(built[0], 1, "missing builder no-op");
        T.eq(r.back(1), -1, "missing back -1");

        boolean missing = false;
        try { r.requireViews(); } catch (IllegalStateException e) { missing = true; }
        T.ok(missing, "missing screen fails requireViews");

        boolean dup = false;
        try { r.screen(0, "dup", null, null, null); } catch (IllegalStateException e) { dup = true; }
        T.ok(dup, "duplicate screen rejected");

        ScreenRegistry<Object, Object> full = new ScreenRegistry<Object, Object>(2);
        full.screen(0, "a", null, null, null);
        full.screen(1, "b", null, null, null);
        full.requireViews();
        T.eq(full.registeredViews(), 2, "all views registered");
        equal(full.registeredViews(), 2, "registered count after require");
        System.exit(T.done("ScreenRegistryTest"));
    }

    private static void equal(int a, int b, String name) {
        T.eq(a, b, name);
    }
}
