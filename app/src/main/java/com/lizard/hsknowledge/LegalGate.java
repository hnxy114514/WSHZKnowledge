package com.lizard.hsknowledge;

/**
 * 用户协议同意状态的纯逻辑：版本号 + 判断。
 * 改协议时把 VERSION + 1，升级后首次启动会重新弹窗。
 * 不依赖 Context，可以进桌面单测（LegalGateTest）。
 */
public final class LegalGate {

    // v4：补 GitHub 登录令牌与「一键 Star」条款（2026-12-20）。
    // v5：User Agreement / Privacy Policy add Mojuan and CNExams question-bank sources and licenses (2026-12-28).
    // 改这里会让所有老用户下次启动重新同意一次，别随手动。
    public static final int VERSION = 5;

    private LegalGate() { }

    public static String versionLabel() {
        return String.valueOf(VERSION);
    }

    /** stored 是本机记录的协议版本；没同意过是空串。 */
    public static boolean needsAgree(String stored) {
        return !versionLabel().equals(stored);
    }
}
