package com.lizard.hsknowledge;

/** 科目 rev 比较的纯规则（无 Android 依赖，桌面可单测）。 */
final class SubjectUpdatePolicy {
    private SubjectUpdatePolicy() { }

    /** 远端包的 rev 比已安装的大才算有更新；没有安装（-1）不算更新、应走安装/下载。 */
    static boolean hasUpdate(int installedRev, int remoteRev) {
        return installedRev >= 0 && remoteRev > 0 && remoteRev > installedRev;
    }

}
