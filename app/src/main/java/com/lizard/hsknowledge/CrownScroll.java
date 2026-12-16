package com.lizard.hsknowledge;

/** 表冠 / 滚轮滚动量计算（纯逻辑，可桌面单测）。
 *  手表表冠在 Android 上一般走 MotionEvent.ACTION_SCROLL：AXIS_VSCROLL 优先，没有再取 AXIS_SCROLL；
 *  轴值为正 = 往下翻（scrollY 增大），与鼠标滚轮一致。 */
final class CrownScroll {
    private CrownScroll() { }

    /** 速度档位：慢 / 中 / 快，每格滚动 = 可视高度 × 这个比例。 */
    static final float[] SPEEDS = {0.10f, 0.18f, 0.30f};
    static final int SPEED_DEFAULT = 1;
    /** 平滑滚动每帧走剩余距离的比例（帧驱动，见 frameStep）。 */
    static final float FRAME_FACTOR = 0.30f;

    /** 一次事件的滚动像素：轴值 × 可视高度 × 速度档位比例，限幅 ±一屏；reverse=true 反向；无效值返回 0。 */
    static int delta(float axis, int viewportHeight, int speedLevel, boolean reverse) {
        if (viewportHeight <= 0 || Float.isNaN(axis) || Float.isInfinite(axis) || axis == 0f) return 0;
        int lvl = speedLevel < 0 ? 0 : (speedLevel >= SPEEDS.length ? SPEEDS.length - 1 : speedLevel);
        float a = reverse ? -axis : axis;
        int d = Math.round(a * viewportHeight * SPEEDS[lvl]);
        if (d > viewportHeight) d = viewportHeight;
        if (d < -viewportHeight) d = -viewportHeight;
        return d;
    }

    /** 取轴值：优先 AXIS_VSCROLL，为 0 时回退到 AXIS_SCROLL（有的设备只报后者）。 */
    static float pickAxis(float vScroll, float scrollAxis) {
        if (vScroll != 0f) return vScroll;
        return scrollAxis;
    }

    /** 平滑滚动的一帧位移：向目标走剩余量的 FRAME_FACTOR，四舍五入后至少 1 像素、绝不越过目标。
     *  不在事件里一次跳完，而是每帧挪一部分，解决「一格一跳」的顿挫。 */
    static int frameStep(int remaining) {
        if (remaining == 0) return 0;
        int s = Math.round(remaining * FRAME_FACTOR);
        if (s == 0) s = remaining > 0 ? 1 : -1;
        if (remaining > 0 && s > remaining) s = remaining;
        if (remaining < 0 && s < remaining) s = remaining;
        return s;
    }
}
