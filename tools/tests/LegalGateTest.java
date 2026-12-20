package com.lizard.hsknowledge;

/** 桌面单测：协议同意状态（不依赖 Android）。 */
public class LegalGateTest {
    public static void main(String[] a) {
        T.o("LegalGate 协议版本");
        T.eq("4", LegalGate.versionLabel(), "versionLabel");
        T.ok(LegalGate.needsAgree(""), "空串需要同意");
        T.ok(LegalGate.needsAgree(null), "null 需要同意");
        T.ok(LegalGate.needsAgree("1"), "只同意过 v1，v4 需要重新同意");
        T.ok(LegalGate.needsAgree("2"), "只同意过 v2，v4 需要重新同意");
        T.ok(LegalGate.needsAgree("3"), "只同意过 v3，v4 需要重新同意");
        T.ok(!LegalGate.needsAgree("4"), "已同意 v4 不再弹");
        T.ok(LegalGate.needsAgree("0"), "旧版本需要重新同意");
        T.eq("4", String.valueOf(LegalGate.VERSION), "VERSION=4");
        T.done("LegalGateTest");
    }
}
