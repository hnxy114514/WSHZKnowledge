package com.lizard.hsknowledge;

/**
 * 「点 Star 解锁功能」的纯逻辑：不依赖 Context，可以进桌面单测（StarGateTest）。
 *
 * 三态存法（prefs 的 gh_starred 是 String 而不是 boolean）：
 *   ""（或没有）  还没查过  → 视为未解锁
 *   "1"          已 star（或作者豁免）→ 解锁，之后离线也能用
 *   "0"          查过、没 star → 未解锁
 * 为什么要三态：需要区分「没查过」和「查过没点」，弹窗里要显示「检查一下」还是「一键 Star」。
 *
 * 作者豁免：登录用户名等于仓库所有者时直接算解锁（作者给自己的项目点 star 是被允许的，
 * 但真机实测 PUT 会返回 204，这里仍加豁免，避免接口变动把作者自己锁在门外）。
 */
public final class StarGate {

    /** 仓库所有者，与 MainActivity.REPO_OWNER 一致。作者本人免判定。 */
    public static final String OWNER = "hnxy114514";

    public static final String UNKNOWN = "";
    public static final String ON = "1";
    public static final String OFF = "0";

    private StarGate() { }

    /** 登录用户名是不是仓库所有者。大小写不敏感，null / 空串不算。 */
    public static boolean isOwner(String login) {
        if (login == null) return false;
        String s = login.trim();
        if (s.length() == 0) return false;
        return OWNER.equalsIgnoreCase(s);
    }

    /**
     * 核心判定。stored 是 prefs 里 gh_starred 的原始值，login 是当前 GitHub 用户名。
     * 作者豁免优先于一切，其次看本地记录。
     */
    public static boolean unlocked(String stored, String login) {
        if (isOwner(login)) return true;
        return ON.equals(stored);
    }

    /** 本地记录是否已经明确「点过」或「没点」。作者豁免时不需要再查。 */
    public static boolean resolved(String stored, String login) {
        if (isOwner(login)) return true;
        return ON.equals(stored) || OFF.equals(stored);
    }

    /** 需要联网查一次的条件：有 token、不是作者、本地还没确定。 */
    public static boolean shouldRefresh(String stored, String login, String token) {
        if (token == null || token.length() == 0) return false;
        if (isOwner(login)) return false;
        return !resolved(stored, login);
    }

    /** 联网结果 → 要写进 prefs 的值。查询失败（不确定）时返回 null，调用方不要覆盖旧值。 */
    public static String valueFor(boolean starred) {
        return starred ? ON : OFF;
    }

    /**
     * 「每天最多提醒一次」的判定：上次提醒的日期（yyyyMMdd 整数）与今天不同才提醒。
     * today 传 0 表示调用方拿不到日期，保守当作不同天。
     */
    public static boolean canRemindToday(int lastDay, int today) {
        return lastDay != today;
    }

    /** 功能清单，首次提示与拦截弹窗共用。改这里就等于改对外说法。 */
    public static final String[] FEATURES = new String[]{
            "问 AI 的 API 模式",
            "背单词",
            "公式汇总",
            "化学方程式",
            "元素周期表",
            "语文译文",
            "例题",
    };

    /** 弹窗主文案（注意措辞：是「鼓励作者、作为感谢解锁」，不是「拿功能换 star」）。 */
    public static final String TITLE = "点个 Star 解锁这些功能";

    public static final String INTRO =
            "点 Star 是免费的，相当于给作者点个赞，对作者帮助很大，谢谢支持！";

    /** 功能清单拼成多行短句，给弹窗正文用。 */
    public static String featureList() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < FEATURES.length; i++) {
            if (i > 0) sb.append('\n');
            sb.append("· ").append(FEATURES[i]);
        }
        return sb.toString();
    }
}
