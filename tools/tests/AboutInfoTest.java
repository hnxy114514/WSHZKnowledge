package com.lizard.hsknowledge;

import java.util.List;

/** 桌面单测：关于页静态信息。 */
public class AboutInfoTest {
    public static void main(String[] a) {
        T.o("作者信息");
        T.ok(AboutInfo.AUTHOR != null && AboutInfo.AUTHOR.length() > 0, "作者名非空");
        T.ok(AboutInfo.EMAIL.contains("@"), "邮箱含 @");
        T.ok(AboutInfo.REPO_URL.startsWith("https://github.com/"), "仓库是 GitHub 链接");
        T.ok(AboutInfo.RELEASE_URL.endsWith("/releases/latest"), "发布页链接正确");
        T.ok(AboutInfo.AVATAR_URL.contains("hnxy114514"), "头像地址含用户名");
        T.o("链接列表");
        List<String[]> links = AboutInfo.links();
        T.eq(3, links.size(), "链接 3 条");
        T.ok(links.get(0)[1].equals(AboutInfo.REPO_URL), "第一条是 GitHub");
        T.ok(links.get(1)[1].equals(AboutInfo.EMAIL), "第二条是邮箱");
        T.o("二维码");
        // v5.2.0 起分享二维码是打包的静态图 assets/qr_share.png，不再走 qrserver API；
        // 这里只校验链接本身（图的生成在 build 前离线做一次）。
        T.ok(AboutInfo.RELEASE_URL.equals(AboutInfo.REPO_URL + "/releases/latest"), "二维码内容是发布页");
        T.ok(AboutInfo.RELEASE_URL.startsWith("https://github.com/"), "二维码内容是 GitHub 链接");
        T.done("AboutInfoTest");
    }
}
