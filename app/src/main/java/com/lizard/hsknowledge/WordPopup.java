package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.widget.*;
import android.view.inputmethod.EditorInfo;

final class WordPopup {
    static void background(MainActivity a, ScrollView scroll) {
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(MainActivity.C_CARD);
        bg.setCornerRadius(a.dp(16));
        scroll.setBackground(bg);
        scroll.setClipToOutline(true);
    }
    interface Start { void run(int count); }
    static void quantity(MainActivity a, int max, Start start) {
        quantity(a, max, "随机练习数量", start);
    }
    static void quantity(MainActivity a, int max, String title, Start start) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
        box.addView(a.pageTitle(title), a.wrap());
        EditText count = new EditText(a);
        count.setSingleLine(true);
        count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        count.setImeOptions(EditorInfo.IME_ACTION_DONE);
        count.setHint("请输入 1–" + max);
        count.setTextSize(a.m.subtitleSize);
        count.setTextColor(MainActivity.C_TEXT);
        count.setHintTextColor(MainActivity.C_SUB);
        box.addView(count, a.wrap());
        TextView ok = a.wordBtn("确认并开始", true), cancel = a.wordBtn("取消", false);
        box.addView(ok, a.wrapGap(8)); box.addView(cancel, a.wrapGap(8)); a.padInner(box);
        ScrollView sc = new ScrollView(a); sc.addView(box, a.wrap());
        a.tuneDialogScroll(sc, box); background(a, sc);
        AlertDialog d = new AlertDialog.Builder(a).setView(sc).create();
        cancel.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> {
            if (!d.isShowing() || !ok.isEnabled()) return;
            int n;
            try { n = Integer.parseInt(count.getText().toString()); }
            catch (NumberFormatException invalid) { n = 0; }
            if (n < 1 || n > max) { count.setError("请输入 1 到 " + max); return; }
            ok.setEnabled(false); d.dismiss(); start.run(n);
        });
        count.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            ok.performClick(); return true;
        });
        a.tuneDialogWindow(d); a.showDialog(d); a.sizeDialog(d, 0.9f);
    }
}
