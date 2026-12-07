package com.lizard.hsknowledge;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** AiContext 纯逻辑单测：关键词提取、标签剔除、标题打分、模板变量。 */
public class AiContextTest {
    public static void main(String[] args) {
        try {
            T.o("AiContext parseRelatedKeys");
            List<String> ks = AiContext.parseRelatedKeys("正文\n【相关:等比数列|数列求和|前n项和】");
            T.eq(ks.size(), 3, "三个关键词");
            T.eq(ks.get(0), "等比数列", "第一个");

            T.eq(AiContext.parseRelatedKeys("文本【相关:公式|等比数列】").size(), 1, "去泛词");
            T.eq(AiContext.parseRelatedKeys("文本【相关:数|学】").size(), 0, "去单字");
            T.eq(AiContext.parseRelatedKeys("文本【相关:等比数列").size(), 0, "半截标签无关键词");
            T.eq(AiContext.parseRelatedKeys("【相关:等比数列|等比数列】").size(), 1, "去重");
            T.eq(AiContext.parseRelatedKeys(null).size(), 0, "null 安全");

            T.o("AiContext stripRelatedTag");
            T.eq(AiContext.stripRelatedTag("正文【相关:a|b】"), "正文", "完整标签");
            T.eq(AiContext.stripRelatedTag("正文【相关:a|b"), "正文", "半截标签藏掉");
            T.eq(AiContext.stripRelatedTag("正文"), "正文", "无标签原样");

            T.o("AiContext score");
            T.eq(AiContext.score("等比数列", "等比数列", false), 1010, "完全同名叶子");
            T.eq(AiContext.score("等比数列", "等比数列", true), 1000, "完全同名分组");
            T.eq(AiContext.score("等比数列", "2.1 等比数列", false), 910, "去编号同名");
            T.eq(AiContext.score("等比数列", "三角函数", false), -1, "不匹配");

            T.o("AiContext expand");
            Map<String, String> vars = new HashMap<String, String>();
            vars.put("name", "等比数列");
            vars.put("body", "定义…");
            T.eq(AiContext.expand("知识点：{name}\n{body}", vars), "知识点：等比数列\n定义…", "替换变量");
            T.eq(AiContext.expand("{x}", vars), "{x}", "未知变量保留");
            T.eq(AiContext.expand("{body}", Collections.singletonMap("body", null)), "", "null 值变空");
        } catch (Throwable e) {
            T.ok(false, "异常：" + e);
        }
        T.done("AiContextTest");
    }
}
