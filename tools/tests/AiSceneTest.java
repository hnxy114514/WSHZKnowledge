package com.lizard.hsknowledge;

import java.util.Map;

/** 5.0 问 AI 场景模板与变量（纯逻辑）。 */
public final class AiSceneTest {
    public static void main(String[] args) {
        T.o("问 AI 场景");
        T.eq(true, AiScene.defaultTemplate(AiScene.KNOWLEDGE).contains("{name}"), "knowledge 默认模板含变量");
        T.eq("", AiScene.defaultTemplate("nope"), "未知场景模板为空");
        T.eq("科目模板", AiScene.template(AiScene.KNOWLEDGE, "科目模板"), "科目模板覆盖场景默认");
        T.eq(true, AiScene.template(AiScene.KNOWLEDGE, "  ").contains("{body}"), "空科目模板走默认");
        Map<String, String> v = AiScene.vars(AiScene.KNOWLEDGE, "1.3 等比数列", "数学", "数列", "正文",
                null, null, null, null, null, null, null, null);
        T.eq(4, v.size(), "变量只收非空");
        T.eq("1.3 等比数列", AiScene.render("{name}", v), "替换 name");
        T.eq("{nope}", AiScene.render("{nope}", v), "未知变量保留");
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 1600; i++) big.append('a');
        T.eq(1501, AiScene.shorten(big.toString(), 1500).length(), "截断追加省略号");
        T.eq("abc", AiScene.shorten("abc", 1500), "短文本不截断");
        T.eq("", AiScene.render(null, v), "null 安全");
        Map<String, String> inj = new java.util.HashMap<String, String>();
        inj.put("a", "{b}");
        inj.put("b", "X");
        T.eq("{b}", AiScene.render("{a}", inj), "变量值里的 {b} 不会被二次替换");
        Map<String, String> esc = new java.util.HashMap<String, String>();
        esc.put("a", "$1\\x");
        T.eq("$1\\x", AiScene.render("{a}", esc), "变量值含 $ 和反斜杠安全");
        T.eq(true, AiScene.defaultTemplate(AiScene.FORMULA).contains("{name}"), "formula 场景模板");
        T.eq(true, AiScene.defaultTemplate(AiScene.EQUATION).contains("{body}"), "equation 场景模板");
        System.exit(T.done("AiScene"));
    }
}
