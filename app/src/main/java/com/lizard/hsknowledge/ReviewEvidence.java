package com.lizard.hsknowledge;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;

/** 只观察本机已提交作答，不参与排期。 */
final class ReviewEvidence {
    static final String[] LABELS = {"1 天", "2–3 天", "4–7 天", "8–14 天", "15–30 天", "31 天以上"};
    static int bucket(int gap) {
        return gap <= 0 ? -1 : gap == 1 ? 0 : gap <= 3 ? 1 : gap <= 7 ? 2 : gap <= 14 ? 3 : gap <= 30 ? 4 : 5;
    }
    static boolean add(JSONArray data, int gap, int q, boolean quiz, boolean eligible) throws JSONException {
        int group = bucket(gap);
        if (!eligible || group < 0 || (q != 1 && q != 3 && q != 5)) return false;
        int i = group * 6 + (quiz ? 3 : 0) + (q - 1) / 2;
        data.put(i, data.optLong(i, 0) + 1);
        return true;
    }
    static String prefix(String book) { return "word_evidence_v1:" + book.length() + ":" + book + ":"; }
    static void record(MainActivity a, int id, int day, int q, boolean quiz, boolean fresh) {
        String base = prefix(a.curBook.id), key = base + id;
        SharedPreferences prefs = a.prefs;
        int last = prefs.getInt(key, 0);
        if (last >= day) return;
        SharedPreferences.Editor edit = prefs.edit().putInt(key, day);
        try {
            JSONArray data = new JSONArray(prefs.getString(base, "[]"));
            if (add(data, day-last, q, quiz, last > 0 && !fresh && !a.isBrush() && !a.wCounted.contains(id)))
                edit.putString(base, data.toString());
        } catch (JSONException invalid) { return; }
        edit.apply();
    }
    static String describe(JSONArray data) {
        StringBuilder out = new StringBuilder();
        for (int i=0; i<LABELS.length*6; i+=3) {
            long miss=data.optLong(i,0), fuzzy=data.optLong(i+1,0), ok=data.optLong(i+2,0);
            long n=miss+fuzzy+ok;
            if (n<=0) continue;
            out.append(LABELS[i/6]).append(i%6==0 ? " · 自评认识 " : " · 选择答对 ")
                    .append(ok).append('/').append(n).append("（").append(Math.round(100.0*ok/n)).append("%）\n")
                    .append(i%6==0 ? "不认识 " : "答错 ").append(miss);
            if (i%6==0) out.append(" · 模糊 ").append(fuzzy);
            out.append("\n\n");
        }
        return out.length()==0 ? "暂无跨日复习样本" : out.toString().trim();
    }
    static void show(MainActivity a) {
        if (a.curBook==null) return;
        PersonalLibrary panel = new PersonalLibrary(a);
        panel.box.addView(a.pageTitle("复习间隔表现"),a.wrap());
        panel.box.addView(a.grayTip("本机本书 · 全部样本。按距上次本机提交评分的天数分组，只统计跨日首次普通复习。专项作答只更新间隔起点。样本少时请谨慎解读，不改变排期。"),a.wrapGap(6));
        try {
            panel.box.addView(a.grayTip(describe(new JSONArray(a.prefs.getString(prefix(a.curBook.id),"[]")))),a.wrapGap(6));
        } catch (JSONException invalid) { a.toast("样本无法读取，原数据已保留"); return; }
        android.widget.TextView back=a.wordBtn("返回日历",false);
        back.setOnClickListener(v->panel.dialog.dismiss()); panel.box.addView(back,a.wrapGap(6));
        a.padInner(panel.box); panel.display();
    }
}
