package com.lizard.hsknowledge;

import android.view.View;
import android.widget.LinearLayout;

/**
 * W4b：表冠调整页（设置 → 表冠调整）。
 *
 * 只负责这一页的控件与设置读写；表冠滚动机制（dispatchGenericMotionEvent / Choreographer）
 * 仍由 MainActivity 统一处理，避免把“滚动”和“设置页”混在一起。
 */
final class CrownScreen {
    private final MainActivity a;

    CrownScreen(MainActivity activity) {
        this.a = activity;
    }

    void build() {
        a.crownScroll = new OverScrollScrollView(a);
        a.crownScroll.setVerticalScrollBarEnabled(false);
        a.roundPadScroll(a.crownScroll);
        a.crownInner = new LinearLayout(a);
        a.crownInner.setOrientation(LinearLayout.VERTICAL);
        a.crownScroll.addView(a.crownInner);
        a.crownScreen.addView(a.crownScroll, a.lw());
    }

    /** 开关、反向、速度（速度滑条复用显示调节那套 sliderRow）。改完立即生效。 */
    void render() {
        int keepY = (a.crownInner.getChildCount() > 0) ? a.crownScroll.getScrollY() : -1;
        a.crownInner.removeAllViews();
        if (a.overDist() > 0) a.crownInner.addView(a.makeScrollSpacer());
        a.crownInner.addView(a.makeBack("‹ 返回设置", new View.OnClickListener() {
            public void onClick(View v) { a.goBack(MainActivity.S_SETTINGS); }
        }), a.wrapM());
        a.crownInner.addView(a.pageTitle("表冠调整"), a.wrap());
        a.crownInner.addView(a.grayTip("旋转表冠滚动页面。"), a.wrap());

        a.crownInner.addView(a.toggleRow("表冠滚动", crownOn(), new View.OnClickListener() {
            public void onClick(View v) {
                a.prefs.edit().putBoolean("crown_on", !crownOn()).apply();
                render();
            }
        }), a.wrap());
        a.crownInner.addView(a.settingsHint("关闭后旋转表冠不滚动页面。", false), a.wrap());
        a.crownInner.addView(a.toggleRow("反方向", crownReverse(), new View.OnClickListener() {
            public void onClick(View v) {
                a.prefs.edit().putBoolean("crown_reverse", !crownReverse()).apply();
                render();
            }
        }), a.wrap());
        a.crownInner.addView(a.settingsHint("旋转的方向反了，就把这个打开。", false), a.wrap());

        a.crownInner.addView(a.sliderRow("表冠速度（1 慢 → 3 快）", crownSpeed() + 1, 1, 3, 1, "档",
                new MainActivity.OnFloatChange() {
                    public void onChanged(float v) { saveCrownSpeed(Math.round(v) - 1); }
                }));
        a.crownInner.addView(a.settingsHint("每转一格滚动多少，默认 2 档。", true), a.wrap());
        a.padInner(a.crownInner);
        if (keepY >= 0) a.scrollToY(a.crownScroll, keepY);
        else a.scrollToTop(a.crownScroll);
    }

    boolean crownOn() { return a.prefs.getBoolean("crown_on", true); }

    boolean crownReverse() { return a.prefs.getBoolean("crown_reverse", false); }

    /** 速度档位 0=慢 / 1=中 / 2=快（默认 1）。 */
    int crownSpeed() {
        int v = a.prefs.getInt("crown_speed", CrownScroll.SPEED_DEFAULT);
        return v < 0 ? 0 : (v > 2 ? 2 : v);
    }

    void saveCrownSpeed(int level) {
        if (level < 0) level = 0;
        if (level > 2) level = 2;
        if (level != a.prefs.getInt("crown_speed", CrownScroll.SPEED_DEFAULT)) {
            a.prefs.edit().putInt("crown_speed", level).apply();
        }
    }
}
