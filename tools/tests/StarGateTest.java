package com.lizard.hsknowledge;

/** 桌面单测：点 Star 解锁的三态判定、作者豁免、每日提醒（不依赖 Android）。 */
public class StarGateTest {
    public static void main(String[] a) {
        T.o("StarGate 三态判定");
        T.ok(!StarGate.unlocked("", null), "空记录 + 未登录 = 未解锁");
        T.ok(!StarGate.unlocked("0", null), "\"0\" = 未解锁");
        T.ok(StarGate.unlocked("1", null), "\"1\" = 已解锁");
        T.ok(!StarGate.unlocked(null, null), "null 记录 = 未解锁");
        T.ok(!StarGate.unlocked("1x", null), "脏数据不当作已解锁");

        T.o("StarGate 作者豁免");
        T.ok(StarGate.isOwner("hnxy114514"), "用户名命中所有者");
        T.ok(StarGate.isOwner("HNXY114514"), "大小写不敏感");
        T.ok(!StarGate.isOwner("hnxy11451"), "前缀不算");
        T.ok(!StarGate.isOwner("hnxy1145140"), "多一位不算");
        T.ok(!StarGate.isOwner(""), "空串不算");
        T.ok(!StarGate.isOwner(null), "null 不算");
        T.ok(!StarGate.isOwner("  "), "纯空格不算");
        T.ok(StarGate.isOwner(" hnxy114514 "), "两边空格去掉后命中");
        T.ok(StarGate.unlocked("", "hnxy114514"), "作者没记录也解锁");
        T.ok(StarGate.unlocked("0", "hnxy114514"), "作者本地是 0 也解锁");

        T.o("StarGate resolved / shouldRefresh");
        T.ok(!StarGate.resolved("", null), "空记录未确定");
        T.ok(StarGate.resolved("1", null), "\"1\" 已确定");
        T.ok(StarGate.resolved("0", null), "\"0\" 已确定");
        T.ok(StarGate.resolved("", "hnxy114514"), "作者免查");
        T.ok(!StarGate.shouldRefresh("1", "someone", "tok"), "已解锁不再查");
        T.ok(!StarGate.shouldRefresh("0", "someone", "tok"), "已明确没点也不反复查");
        T.ok(StarGate.shouldRefresh("", "someone", "tok"), "未确定 + 有 token 才查");
        T.ok(!StarGate.shouldRefresh("", "someone", ""), "没 token 不查");
        T.ok(!StarGate.shouldRefresh("", "someone", null), "token 为 null 不查");
        T.ok(!StarGate.shouldRefresh("", "hnxy114514", "tok"), "作者不查");

        T.o("StarGate 结果写入值");
        T.eq(StarGate.valueFor(true), "1", "starred=true → \"1\"");
        T.eq(StarGate.valueFor(false), "0", "starred=false → \"0\"");

        T.o("StarGate 每天最多提醒一次");
        T.ok(StarGate.canRemindToday(0, 20261220), "从没提醒过可以提醒");
        T.ok(!StarGate.canRemindToday(20261220, 20261220), "同一天不重复提醒");
        T.ok(StarGate.canRemindToday(20261219, 20261220), "换天可以提醒");

        T.o("StarGate 功能清单");
        T.eq(StarGate.FEATURES.length, 7, "七个功能");
        String list = StarGate.featureList();
        for (String f : StarGate.FEATURES) {
            T.ok(list.indexOf(f) >= 0, "清单里有「" + f + "」");
        }
        T.ok(list.indexOf("问 AI 的 API 模式") < list.indexOf("背单词"), "保持声明顺序");
        T.ok(StarGate.TITLE.length() > 0 && StarGate.INTRO.length() > 0, "文案非空");

        T.done("StarGateTest");
    }
}
