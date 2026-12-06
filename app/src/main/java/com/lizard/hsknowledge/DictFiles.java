package com.lizard.hsknowledge;

import java.io.File;

/**
 * 词书文件路径与 .prog 读写（不碰 Context / prefs）。阶段 3 数据层的第一刀：
 * 把 bookJson/bookIdx/bookProg 从 MainActivity 的 dictDir() 计算里拆出来，便于单测。
 * 书目列表/当前书选择仍留在 MainActivity（涉及 prefs 与 UI），不在这里。
 */
final class DictFiles {
    private final File dir;

    DictFiles(File dir) { this.dir = dir; }

    File json(String id) { return new File(dir, id + ".json"); }

    File idx(String id) { return new File(dir, id + ".idx"); }

    File prog(String id) { return new File(dir, id + ".prog"); }

    boolean downloaded(String id) { return json(id).exists(); }

    /** 读 .prog：长度不符按较短读（与 loadCompat 一致），文件不存在返回全 0。 */
    byte[] loadProg(String id, int words) {
        byte[] p = new byte[Math.max(0, words * WordProgress.PER)];
        WordProgress.loadCompat(prog(id), p);
        return p;
    }

    void saveProg(String id, byte[] p) {
        WordProgress.save(prog(id), p);
    }

    int learned(String id, int words) {
        return WordProgress.learnedCount(loadProg(id, words), words);
    }
}
