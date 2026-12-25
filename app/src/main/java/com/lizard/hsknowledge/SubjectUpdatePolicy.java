package com.lizard.hsknowledge;

/** 科目 rev 比较的纯规则（无 Android 依赖，桌面可单测）。 */
final class SubjectUpdatePolicy {
    private SubjectUpdatePolicy() { }

    /** 远端包的 rev 比已安装的大才算有更新；没有安装（-1）不算更新、应走安装/下载。 */
    static boolean hasUpdate(int installedRev, int remoteRev) {
        return installedRev >= 0 && remoteRev > 0 && remoteRev > installedRev;
    }

    /** 内置 seed 要不要装：目录缺失/损坏（-1）一定重装；种子 rev 比已安装的高才覆盖。
     *  用户下载更新到更高 rev 时，旧 APK 里的 seed 不能把新版盖回去。 */
    static boolean shouldSeed(int installedRev, int seedRev) {
        if (seedRev <= 0) return false;
        return installedRev < 0 || seedRev > installedRev;
    }
}
