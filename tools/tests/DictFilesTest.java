package com.lizard.hsknowledge;

import java.io.File;

final class DictFilesTest {
    public static void main(String[] args) { run(); }

    static void run() {
        File dir = new File(System.getProperty("java.io.tmpdir"), "hz_dict_" + System.nanoTime());
        dir.mkdirs();
        DictFiles df = new DictFiles(dir);

        // 保存 / 读取
        byte[] prog = WordProgress.alloc(3);
        WordProgress.setInterval(prog, 0, 5);
        WordProgress.setDue(prog, 0, 100);
        WordProgress.setReps(prog, 0, 2);
        df.saveProg("cet4", prog);
        T.ok(df.prog("cet4").exists(), "prog written");
        byte[] back = df.loadProg("cet4", 3);
        T.eq(WordProgress.interval(back, 0), 5, "interval roundtrip");
        T.eq(WordProgress.due(back, 0), 100, "due roundtrip");
        T.eq(WordProgress.learnedCount(back, 3), 1, "learned count 1");
        T.eq(df.learned("cet4", 3), 1, "learned() agrees");

        // 文件短于预期：按 min 读，尾部补 0
        byte[] bigger = df.loadProg("cet4", 5);
        T.eq(bigger.length, 40, "alloc 5 words");
        T.eq(WordProgress.interval(bigger, 0), 5, "first 3 words kept");

        // 路径与 downloaded
        T.ok(!df.downloaded("cet6"), "cet6 not downloaded");
        T.ok(df.json("cet4").getName().equals("cet4.json"), "json name");
        T.ok(df.idx("cet4").getName().equals("cet4.idx"), "idx name");
        T.eq(WordProgress.PER, 8, "PER=8");

        // 清理
        df.prog("cet4").delete();
        dir.delete();
        T.done("DictFilesTest");
    }
}
