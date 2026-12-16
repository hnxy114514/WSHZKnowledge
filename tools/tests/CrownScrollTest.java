package com.lizard.hsknowledge;

/** 桌面单测：表冠滚动量。 */
public final class CrownScrollTest {
    public static void main(String[] args) {
        T.o("CrownScroll");
        T.eq(105, CrownScroll.delta(1f, 300), "一格 = 35% 屏高");
        T.eq(-105, CrownScroll.delta(-1f, 300), "反向");
        T.eq(53, CrownScroll.delta(0.5f, 300), "半格");
        T.eq(0, CrownScroll.delta(0f, 300), "0 不动");
        T.eq(0, CrownScroll.delta(Float.NaN, 300), "NaN 保护");
        T.eq(0, CrownScroll.delta(1f, 0), "高度 0 保护");
        T.eq(300, CrownScroll.delta(5f, 300), "限幅一屏");
        T.eq(-300, CrownScroll.delta(-5f, 300), "限幅一屏（负）");
        T.ok(CrownScroll.pickAxis(1f, -1f) == 1f, "优先 VSCROLL");
        T.ok(CrownScroll.pickAxis(0f, -1f) == -1f, "回退 AXIS_SCROLL");
        T.ok(CrownScroll.pickAxis(0f, 0f) == 0f, "都没有 = 0");
        System.exit(T.done("CrownScrollTest"));
    }
}
