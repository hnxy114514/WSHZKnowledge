package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.List;

/** 关于页的静态信息：纯数据，方便改文案和单测（AboutInfoTest）。 */
public final class AboutInfo {

    public static final String AUTHOR = "核能蜥蜴";
    public static final String DESC = "因为爱好做的软件。\n冷知识：其实作者的身份是个音乐人。";
    public static final String EMAIL = "3444140854@qq.com";
    public static final String GITHUB = "hnxy114514";
    public static final String REPO_URL = "https://github.com/hnxy114514/WSHZKnowledge";
    public static final String RELEASE_URL = REPO_URL + "/releases/latest";
    public static final String AVATAR_URL = "https://github.com/hnxy114514.png?size=200";
    public static final String QR_URL;

    static {
        String q = RELEASE_URL;
        try {
            q = java.net.URLEncoder.encode(q, "UTF-8");
        } catch (Exception ignored) { }
        QR_URL = "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=" + q;
    }

    private AboutInfo() { }

    public static String intro() {
        return "九科知识点 · 背单词 · 每日一句 · 问 AI";
    }

    /** 作者卡上的链接行：{标题, URL}。 */
    public static List<String[]> links() {
        List<String[]> out = new ArrayList<String[]>();
        out.add(new String[]{"GitHub", REPO_URL});
        out.add(new String[]{"邮箱", "mailto:" + EMAIL});
        out.add(new String[]{"意见反馈", REPO_URL + "/issues"});
        return out;
    }
}
