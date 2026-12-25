package com.lizard.hsknowledge;

/** 科目 rev 更新/seed 覆盖规则：装有更高 rev 时，旧 seed 不能倒退。 */
public final class SubjectUpdatePolicyTest {
    public static void main(String[] args) {
        T.ok(!SubjectUpdatePolicy.hasUpdate(-1, 1), "not installed is not an update");
        T.ok(SubjectUpdatePolicy.hasUpdate(0, 1), "old pre-rev package gets update");
        T.ok(SubjectUpdatePolicy.hasUpdate(1, 2), "2 > 1 is update");
        T.ok(!SubjectUpdatePolicy.hasUpdate(2, 2), "same rev not update");
        T.ok(!SubjectUpdatePolicy.hasUpdate(3, 2), "never downgrade to lower rev");
        T.ok(!SubjectUpdatePolicy.hasUpdate(3, 0), "invalid/old catalog rev is not update");
        T.ok(SubjectUpdatePolicy.shouldSeed(-1, 1), "missing seed gets installed");
        T.ok(SubjectUpdatePolicy.shouldSeed(0, 1), "old package without rev gets seed");
        T.ok(SubjectUpdatePolicy.shouldSeed(1, 2), "newer seed in app update replaces");
        T.ok(!SubjectUpdatePolicy.shouldSeed(2, 2), "same rev keep installed copy");
        T.ok(!SubjectUpdatePolicy.shouldSeed(5, 1), "user updated newer must not be overwritten by old seed");
        T.ok(!SubjectUpdatePolicy.shouldSeed(5, 0), "missing seed rev does nothing");
        System.exit(T.done("SubjectUpdatePolicyTest"));
    }
}
