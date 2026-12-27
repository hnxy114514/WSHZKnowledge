package com.lizard.hsknowledge;

/** 桌面单测：表冠滚动量（速度 / 反向）。 */
public final class CrownScrollTest {
    public static void main(String[] args) {
        T.o("CrownScroll");
        T.eq(-54, CrownScroll.delta(1f, 300, 1, false), "中档 18% 屏高（默认取反）");
        T.eq(-30, CrownScroll.delta(1f, 300, 0, false), "慢档 10% 屏高（默认取反）");
        T.eq(-90, CrownScroll.delta(1f, 300, 2, false), "快档 30% 屏高（默认取反）");
        T.eq(54, CrownScroll.delta(-1f, 300, 1, false), "反向轴值（默认取反后变正）");
        T.eq(54, CrownScroll.delta(1f, 300, 1, true), "打开反方向：恢复不取反");
        T.eq(0, CrownScroll.delta(0f, 300, 1, false), "0 不动");
        T.eq(0, CrownScroll.delta(Float.NaN, 300, 1, false), "NaN 保护");
        T.eq(0, CrownScroll.delta(1f, 0, 1, false), "高度 0 保护");
        T.eq(-300, CrownScroll.delta(5f, 300, 2, false), "限幅一屏（默认取反）");
        T.eq(300, CrownScroll.delta(-5f, 300, 2, false), "限幅一屏（默认取反后为正）");
        T.eq(-90, CrownScroll.delta(1f, 300, 9, false), "档位超上限按快档");
        T.eq(-30, CrownScroll.delta(1f, 300, -1, false), "档位低于下限按慢档");
        T.ok(CrownScroll.pickAxis(1f, -1f) == 1f, "优先 VSCROLL");
        T.ok(CrownScroll.pickAxis(0f, -1f) == -1f, "回退 AXIS_SCROLL");
        T.ok(CrownScroll.pickAxis(0f, 0f) == 0f, "都没有 = 0");
        T.eq(0, CrownScroll.frameStep(0), "帧步进：剩余 0 不动");
        T.eq(30, CrownScroll.frameStep(100), "帧步进：走剩余量的 30%");
        T.eq(-30, CrownScroll.frameStep(-100), "帧步进：负数方向一致");
        T.eq(1, CrownScroll.frameStep(1), "帧步进：剩 1px 至少走 1px");
        T.eq(-1, CrownScroll.frameStep(-1), "帧步进：剩 -1px 至少走 -1px");
        T.eq(1, CrownScroll.frameStep(2), "帧步进：不越过目标");
        int rem = 300;
        boolean bad = false;
        for (int i = 0; i < 60 && rem != 0; i++) {
            int s = CrownScroll.frameStep(rem);
            if (s == 0 || (rem > 0 && s > rem) || (rem < 0 && s < rem)) bad = true;
            rem -= s;
        }
        T.ok(rem == 0 && !bad, "帧步进：60 帧内收敛且不越过");
        System.exit(T.done("CrownScrollTest"));
    }
}
