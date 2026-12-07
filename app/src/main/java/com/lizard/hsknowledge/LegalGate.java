package com.lizard.hsknowledge;

/**
 * 用户协议同意状态的纯逻辑：版本号 + 判断。
 * 改协议时把 VERSION + 1，升级后首次启动会重新弹窗。
 * 不依赖 Context，可以进桌面单测（LegalGateTest）。
 */
public final class LegalGate {

    public static final int VERSION = 1;

    private LegalGate() { }

    public static String versionLabel() {
        return String.valueOf(VERSION);
    }

    /** stored 是本机记录的协议版本；没同意过是空串。 */
    public static boolean needsAgree(String stored) {
        return !versionLabel().equals(stored);
    }
}
