package com.lizard.hsknowledge;

/** Rhythm.accept：远端节奏是否覆盖本地。 */
public final class RhythmTest {
    public static void main(String[] args) {
        T.arr(Rhythm.accept(10, 20, 5, 60), new int[]{-1, -1}, "remote older -> no apply");
        T.arr(Rhythm.accept(30, 20, 5, 60), new int[]{5, 60}, "remote newer -> apply");
        T.arr(Rhythm.accept(30, 20, 0, 60), new int[]{-1, 60}, "0 = unset, keep local new");
        T.arr(Rhythm.accept(30, 20, 500, 60), new int[]{-1, 60}, "new > 200 ignored");
        T.arr(Rhythm.accept(30, 20, 10, 400), new int[]{10, -1}, "review > 300 ignored");
        T.arr(Rhythm.accept(30, 20, 0, 0), new int[]{-1, -1}, "both unset");
        System.exit(T.done("RhythmTest"));
    }
}
