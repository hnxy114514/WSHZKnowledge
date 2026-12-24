package com.lizard.hsknowledge;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;

import java.util.ArrayDeque;

/**
 * 弹窗“叠层”管理器（不是普通队列）。
 *
 * A 正在显示时又弹 B：B 直接盖在最上面，A 不关闭、状态和回调都保留；B 关闭后 A
 * 仍然在，可以继续操作。每个按钮/返回键只会 dismiss 它自己那一层的 AlertDialog，
 * 这里只按“是谁被关闭了”把它从栈里删掉，绝不清整栈、绝不顺手关下面那层。
 */
final class DialogStack {
    private final ArrayDeque<AlertDialog> stack = new ArrayDeque<AlertDialog>();

    /** 统一入口：所有 AlertDialog 都从这里 show，最后显示的在栈顶。 */
    void show(final AlertDialog d) {
        if (d == null || d.isShowing()) return;
        stack.remove(d);                 // 同一实例若曾被异常残留在栈里，先清掉自己
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface dialog) {
                stack.remove(d);         // 只移除“刚刚被关掉的那个实例”
                AlertDialog top = stack.peekLast();
                if (top != null && top.getWindow() != null) {
                    try {
                        View v = top.getWindow().getDecorView();
                        v.requestFocus();
                    } catch (Throwable ignored) { }
                }
            }
        });
        stack.addLast(d);
        try {
            d.show();
        } catch (Throwable t) {
            stack.remove(d);
            throw (t instanceof RuntimeException) ? (RuntimeException) t : new RuntimeException(t);
        }
    }

    int depth() { return stack.size(); }
}
