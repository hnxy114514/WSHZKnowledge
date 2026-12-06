package com.lizard.hsknowledge;

/** UpdatePolicy.chooseTag：正式通道取新，测试通道认 beta 权威。 */
public final class UpdatePolicyTest {
    public static void main(String[] args) {
        T.eq(UpdatePolicy.chooseTag(false, "v4.3.3", "v4.3.4"), "v4.3.4", "stable: static newer wins");
        T.eq(UpdatePolicy.chooseTag(false, "v4.3.4", "v4.3.3"), "v4.3.4", "stable: api newer wins");
        T.eq(UpdatePolicy.chooseTag(true, "v4.3.3pre3", "v4.3.3"), "v4.3.3pre3", "beta: api pre tag wins over static stable");
        T.eq(UpdatePolicy.chooseTag(true, "", "v4.3.3"), "v4.3.3", "beta: no api -> static fallback");
        T.eq(UpdatePolicy.chooseTag(false, "v4.3.4", ""), "v4.3.4", "stable: no static -> api");
        T.eq(UpdatePolicy.chooseTag(false, "", ""), "", "both empty");
        System.exit(T.done("UpdatePolicyTest"));
    }
}
