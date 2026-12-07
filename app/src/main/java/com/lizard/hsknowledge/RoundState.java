package com.lizard.hsknowledge;

import org.json.JSONArray;
import org.json.JSONObject;

/** 轮内「已评过的词」「忘记的词」与 JSON 互转（恢复轮状态用，纯函数可测）。 */
final class RoundState {
    private RoundState() {}

    static JSONArray toArray(java.util.Set<Integer> set) {
        JSONArray arr = new JSONArray();
        if (set != null) {
            for (Integer v : set) arr.put(v);
        }
        return arr;
    }

    static void toSet(JSONArray arr, java.util.Set<Integer> set) {
        if (set == null) return;
        set.clear();
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) set.add(arr.optInt(i));
    }
}
