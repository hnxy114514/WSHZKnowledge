package com.lizard.hsknowledge;

/**
 * 更新通道选版：纯逻辑，不碰网络，桌面可单测。
 *
 * 规则：
 *  - 正式通道：API（latest）与静态 version.json 取更新的那个（镜像有缓存，API 可能旧）；
 *  - 测试通道：beta.json / Release 列表给的 tag 是唯一权威，version.json 只兜底不纠偏——
 *    同主版本的正式版按「正式版 > 测试版」会盖掉测试版（如 4.3.3 盖掉 4.3.3pre3），
 *    那会把测试用户误推回正式版。
 */
final class UpdatePolicy {
    private UpdatePolicy() {}

    static String chooseTag(boolean betaChannel, String apiTag, String staticTag) {
        String api = apiTag == null ? "" : apiTag;
        String stat = staticTag == null ? "" : staticTag;
        if (api.length() == 0) return stat;
        if (betaChannel || stat.length() == 0) return api;
        return Semver.compare(stat, api) > 0 ? stat : api;
    }
}
