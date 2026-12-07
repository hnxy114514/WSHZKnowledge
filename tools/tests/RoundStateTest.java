package com.lizard.hsknowledge;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;

/** RoundState：集合与 JSON 往返、空集、null 安全。 */
public final class RoundStateTest {
    public static void main(String[] args) {
        Set<Integer> src = new HashSet<Integer>();
        src.add(3);
        src.add(7);
        src.add(12);
        JSONArray arr = RoundState.toArray(src);
        T.eq(arr.length(), 3, "转数组");

        Set<Integer> dst = new HashSet<Integer>();
        dst.add(99);
        RoundState.toSet(arr, dst);
        T.eq(dst.size(), 3, "恢复后先清空再加");
        T.ok(dst.contains(3) && dst.contains(7) && dst.contains(12), "内容一致");

        Set<Integer> empty = new HashSet<Integer>();
        RoundState.toSet(RoundState.toArray(empty), dst);
        T.eq(dst.size(), 0, "空集覆盖");

        RoundState.toSet(null, dst);
        T.eq(dst.size(), 0, "null 安全");

        T.done("RoundStateTest");
    }
}
