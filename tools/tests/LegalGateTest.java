package com.lizard.hsknowledge;

/** 桌面单测：协议同意状态（不依赖 Android）。 */
public class LegalGateTest {
    public static void main(String[] a) {
        T.o("LegalGate 协议版本");
        T.eq("1", LegalGate.versionLabel(), "versionLabel");
        T.ok(LegalGate.needsAgree(""), "空串需要同意");
        T.ok(LegalGate.needsAgree(null), "null 需要同意");
        T.ok(!LegalGate.needsAgree("1"), "已同意 v1 不再弹");
        T.ok(LegalGate.needsAgree("0"), "旧版本需要重新同意");
        T.eq("1", String.valueOf(LegalGate.VERSION), "VERSION=1");
        T.done("LegalGateTest");
    }
}
