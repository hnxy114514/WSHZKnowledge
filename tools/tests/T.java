package com.lizard.hsknowledge;

/**
 * 桌面单测的断言与汇总。每个测试类一个 main，跑完调用 done() 决定退出码。
 * 输出保持 ASCII，避免 Windows 控制台 GBK 乱码。
 */
final class T {
    static int pass, fail;

    static void ok(boolean c, String name) {
        if (c) pass++;
        else { fail++; System.out.println("  FAIL: " + name); }
    }

    static void o(String name) {
        System.out.println("  -- " + name + " --");
    }

    static void eq(int a, int b, String name) {
        ok(a == b, name + " (got " + a + ", want " + b + ")");
    }

    static void eq(Object a, Object b, String name) {
        ok(a == null ? b == null : a.equals(b), name + " (got " + a + ", want " + b + ")");
    }

    static void arr(int[] a, int[] b, String name) {
        boolean same = a != null && b != null && a.length == b.length;
        if (same) for (int i = 0; i < a.length; i++) if (a[i] != b[i]) { same = false; break; }
        ok(same, name + " (got " + java.util.Arrays.toString(a) + ", want " + java.util.Arrays.toString(b) + ")");
    }

    static int done(String suite) {
        System.out.println(suite + ": " + pass + " pass, " + fail + " fail");
        return fail == 0 ? 0 : 1;
    }
}
