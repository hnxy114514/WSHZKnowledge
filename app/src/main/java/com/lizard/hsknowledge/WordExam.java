package com.lizard.hsknowledge;
import java.util.*;
import android.widget.*;
import org.json.*;

final class WordExam {
    static final String[] names = {"中选英","判断正误","听音选词","拼写","混合测试"};
    final MainActivity a;
    final PersonalLibrary panel;
    final List<String> heads = new ArrayList<>(), meanings = new ArrayList<>();
    final int[] right = new int[4], total = new int[4];
    final boolean phone;
    int pos, mode, ticket;
    WordExam(MainActivity a) {
        this.a = a; panel = new PersonalLibrary(a);
        phone = !a.getPackageManager().hasSystemFeature("android.hardware.type.watch") && !a.getResources().getConfiguration().isScreenRound() && a.getResources().getConfiguration().smallestScreenWidthDp >= 300;
        panel.dialog.setOnDismissListener(d -> a.stopVoice());
    }
    static boolean accepts(String expected, String answer) {
        return !expected.trim().isEmpty() && PersonalWords.word(expected).equals(PersonalWords.word(answer));
    }
    static boolean distinct(List<String> meanings, String candidate) {
        if (candidate.isEmpty() || candidate.matches(".*[，,；;、/].*")) return false;
        for (String s : meanings) if (s.contains(candidate) || candidate.contains(s)) return false;
        return true;
    }
    void button(String label, Runnable run) {
        TextView b = a.wordBtn(label, false); b.setSingleLine(false); b.setOnClickListener(v -> run.run()); panel.box.addView(b,a.wrapGap(5));
    }
    void text(String s) { panel.box.addView(a.grayTip(s),a.wrapGap(5)); }
    void show() {
        if (!a.ensureWordIndex()) return;
        List<Integer> pool = new ArrayList<>();
        for (int i=0;i<a.wWords.size();i++) pool.add(i);
        Collections.shuffle(pool);
        Set<String> seen = new HashSet<>();
        for (int i : pool.subList(0,Math.min(100,pool.size()))) {
            JSONObject o = a.readWordLine(i);
            for (String k : new String[]{"content","word","content"}) if (o != null) o=o.optJSONObject(k);
            JSONArray tr=o==null?null:o.optJSONArray("trans");
            if (tr==null || tr.length()!=1 || tr.optJSONObject(0)==null) continue;
            String m=tr.optJSONObject(0).optString("tranCn").trim(), h=a.wWords.get(i).trim();
            if (!h.isEmpty() && distinct(meanings,m) && seen.add(PersonalWords.word(h))) { heads.add(h); meanings.add(m); }
            if (heads.size()==10) break;
        }
        if (heads.size()<4) { a.toast("可用单义词不足 4 个，请换词书或重试"); return; }
        text("随机 "+heads.size()+" 题 · 不改学习进度");
        for (int i=0;i<5;i++) {
            final int type=i;
            if (i==3 && !phone) continue;
            button(names[i],()->{ mode=type; next(); });
        }
        button("返回",panel.dialog::dismiss); a.padInner(panel.box); panel.display();
    }
    void reset() { a.stopVoice(); panel.box.removeAllViews(); panel.scroll.scrollTo(0,0); }
    void next() {
        reset(); final int token=++ticket;
        if (pos==heads.size()) {
            text("测试结束 · 正确 / 已答"); int answered=0;
            for(int i=0;i<4;i++) { answered+=total[i]; if(total[i]>0) text(names[i]+"  "+right[i]+" / "+total[i]); }
            text("跳过 "+(pos-answered)+" 题"); button("返回",panel.dialog::dismiss); a.padInner(panel.box); return;
        }
        boolean audio=a.online() && !a.muteOn();
        List<Integer> types=new ArrayList<>(Arrays.asList(0,1));
        if(audio) types.add(2); if(phone) types.add(3);
        int type=mode==4?types.get(pos%types.size()):mode;
        String h=heads.get(pos), m=meanings.get(pos);
        text(names[type]+" · "+(pos+1)+" / "+heads.size());
        List<Integer> opts=new ArrayList<>();
        for(int i=0;i<heads.size();i++) if(i!=pos) opts.add(i);
        Collections.shuffle(opts);
        if(type==1) {
            boolean yes=new Random().nextBoolean(); text(h+"\n"+(yes?m:meanings.get(opts.get(0))));
            button("正确",()->answer(token,type,yes)); button("错误",()->answer(token,type,!yes));
        } else if(type==3) {
            text(m); EditText input=new EditText(a); input.setSingleLine(true); input.setTextColor(MainActivity.C_TEXT); input.setTextSize(a.m.subtitleSize);
            input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); panel.box.addView(input,a.wrap());
            button("提交",()->{ String value=input.getText().toString().trim(); if(value.isEmpty()) a.toast("请输入拼写"); else answer(token,type,accepts(h,value)); });
        } else if(type==2 && !audio) {
            text("离线或静音，无法播放。可改做中选英。"); button("改做中选英",()->{mode=0;next();});
        } else {
            if(type==2) button("播放 / 重听",()->a.speakWord(h)); else text(m);
            opts=new ArrayList<>(opts.subList(0,3)); opts.add(pos); Collections.shuffle(opts);
            for(int i:opts) button(heads.get(i),()->answer(token,type,i==pos));
        }
        button("跳过 · 不计分",()->{if(token==ticket){pos++;next();}}); a.padInner(panel.box);
    }
    void answer(int token,int type,boolean ok) {
        if(token!=ticket) return; ticket++; reset(); total[type]++; if(ok) right[type]++;
        text(ok?"答对了":"答错了"); text(heads.get(pos)+"\n"+meanings.get(pos));
        int current=pos++; button(pos==heads.size()?"查看结果":"下一题",this::next);
        PersonalLibrary.actions(a,panel.box,heads.get(current),meanings.get(current),null); a.padInner(panel.box);
    }
}
