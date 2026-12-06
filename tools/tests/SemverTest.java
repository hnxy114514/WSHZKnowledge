package com.lizard.hsknowledge;

/** Semver：主版本三段 + pre 序号。 */
public final class SemverTest {
    public static void main(String[] args) {
        T.ok(Semver.compare("v4.3.2pre3", "v4.3.2") < 0, "pre3 < stable of same version");
        T.ok(Semver.compare("v4.3.2", "v4.3.2pre3") > 0, "stable > pre3 of same version");
        T.ok(Semver.compare("v4.3.2pre3", "v4.3.2pre2") > 0, "pre3 > pre2");
        T.ok(Semver.compare("v4.3.2pre2", "v4.3.2pre3") < 0, "pre2 < pre3");
        T.eq(Semver.compare("v4.3.2", "4.3.2"), 0, "v prefix ignored");
        T.ok(Semver.compare("4.3.2", "4.3.10") < 0, "4.3.2 < 4.3.10 (numeric, not string)");
        T.eq(Semver.pre("v4.3.2"), 0, "stable has no pre index");
        T.eq(Semver.pre("v4.3.2pre"), 1, "bare pre = pre1");
        T.eq(Semver.pre("v4.3.2pre12"), 12, "pre12 = 12");
        int[] p = Semver.parse("v4.3.2pre3");
        T.arr(p, new int[]{4, 3, 2}, "parse 4.3.2");
        T.arr(Semver.parse(null), new int[]{0, 0, 0}, "parse null safe");
        T.ok(Semver.compare("4.3.3pre3", "4.3.3") < 0, "4.3.3pre3 < 4.3.3");
        T.ok(Semver.compare("4.3.3", "4.3.3pre3") > 0, "4.3.3 > 4.3.3pre3");
        System.exit(T.done("SemverTest"));
    }
}
