package com.lizard.hsknowledge;
import java.util.*;
import android.widget.TextView;

final class WordTutor {
    static final String[] labels={"用法解释","记忆方法","双语例句","词根词缀","易混辨析","选词短文","出题练习","自由提问"};
    static final String[] tasks={"解释常见义项、词性和搭配","给出简短助记方法，联想和真实词源分开","给两个高中难度例句及翻译","解释可靠的词根词缀，不确定时不要强行拆分","对比易混词的语境并举例","用所有选词写一篇高中英语短文，附译文","用选词设计填空练习，末尾单列答案和解析"};
    static String prompt(int type,String words) {
        return type==tasks.length ? "" : "请以【AI 生成，仅供参考】开头，"+tasks[type]+"。目标词："+words;
    }
    static void menu(MainActivity a,List<String> selected,Runnable close) {
        if(selected.isEmpty() || selected.size()>10){a.toast("请选择 1–10 个词");return;}
        if(!a.aiApiReady()){a.toast(a.aiApiMissing());return;}
        String words=android.text.TextUtils.join("、",selected);
        PersonalLibrary p=new PersonalLibrary(a);
        p.box.addView(a.grayTip("AI 生成，仅供参考。点击发送才会向已配置服务提交选词和问题，可能计费。\n"+words),a.wrap());
        for(int i=0;i<labels.length;i++){
            final int type=i; TextView b=a.wordBtn(labels[i],false);
            b.setOnClickListener(v->{p.dialog.dismiss();close.run();a.wordDraft(words,prompt(type,words));});
            p.box.addView(b,a.wrapGap(5));
        }
        a.padInner(p.box);p.display();
    }
}
