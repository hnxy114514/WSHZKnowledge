package com.lizard.hsknowledge;

/** Eta：整批、零头进一、已背完、非法速度。 */
public final class EtaTest {
    public static void main(String[] args) {
        T.eq(Eta.daysLeft(100, 10), 10, "整批刚好");
        T.eq(Eta.daysLeft(101, 10), 11, "零头进一");
        T.eq(Eta.daysLeft(0, 10), 0, "已背完");
        T.eq(Eta.daysLeft(50, 0), -1, "速度为 0 时无法估算");
        T.done("EtaTest");
    }
}
