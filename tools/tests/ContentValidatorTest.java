package com.lizard.hsknowledge;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class ContentValidatorTest {
    public static void main(String[] args) { run(); }

    static void run() {
        try {
            JSONObject ok = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"测试\",\"nodes\":[{\"name\":\"章节\",\"children\":[{\"id\":\"u-tst-1\",\"name\":\"叶子\",\"body\":\"内容\"}]}]}}");
            T.eq(validate(ok).size(), 0, "合法文件无错误");

            JSONObject badV = new JSONObject("{\"v\":15,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[{\"id\":\"a\",\"name\":\"b\",\"body\":\"c\"}]}}");
            T.ok(!validate(badV).isEmpty(), "v 必须是 16");

            JSONObject badS = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"TST\",\"name\":\"x\",\"nodes\":[{\"id\":\"a\",\"name\":\"b\",\"body\":\"c\"}]}}");
            T.ok(!validate(badS).isEmpty(), "s 非法");

            JSONObject noNodes = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[]}}");
            T.ok(!validate(noNodes).isEmpty(), "nodes 不能为空");

            JSONObject dup = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[{\"id\":\"a\",\"name\":\"b\",\"body\":\"c\"},{\"id\":\"a\",\"name\":\"d\",\"body\":\"e\"}]}}");
            T.ok(!validate(dup).isEmpty(), "id 重复");

            JSONObject noBody = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[{\"id\":\"a\",\"name\":\"b\"}]}}");
            T.ok(!validate(noBody).isEmpty(), "叶子需要 body 或 action");

            JSONObject badAct = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[{\"id\":\"a\",\"name\":\"b\",\"action\":\"jump\"}]}}");
            T.ok(!validate(badAct).isEmpty(), "action 非法");

            JSONObject deep = new JSONObject("{\"v\":16,\"subject\":{\"s\":\"tst\",\"name\":\"x\",\"nodes\":[{\"name\":\"g\",\"children\":[{\"name\":\"h\"}]}]}}");
            T.ok(!validate(deep).isEmpty(), "分组递归里的叶子缺 body");
        } catch (Exception ex) {
            T.ok(false, "异常: " + ex);
        }
        T.done("ContentValidatorTest");
    }

    private static List<String> validate(JSONObject o) {
        List<String> e = new ArrayList<String>();
        ContentValidator.validate(o, e);
        return e;
    }
}
