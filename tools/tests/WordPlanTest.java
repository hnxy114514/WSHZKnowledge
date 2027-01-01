package com.lizard.hsknowledge;
public class WordPlanTest {
    public static void main(String[] args) {
        int[][] cases={{0,0,2,0},{10,5,1,15},{20,50,3,10},{21,1,2,11},{201,0,1,-1},{400,0,2,200}};
        for(int[] c:cases) if(WordSettingsScreen.quota(c[0],c[1],c[2])!=c[3]) throw new AssertionError(java.util.Arrays.toString(c));
        if (!WordSettingsScreen.matchesBook("高考必备","GaoKao"," gaokao ",1)
                || WordSettingsScreen.matchesBook("高考必备","GaoKao","",2)
                || !WordSettingsScreen.matchesBook("英语四级","CET4","四级",2)
                || !WordSettingsScreen.matchesBook("雅思","IELTS","ielts",3)
                || !WordSettingsScreen.matchesBook("阅读","read","",4)) throw new AssertionError("分类检索");
        if (WordSession.key("A").equals(WordSession.key("B")) || !WordSession.legacyBook("{book:'A'}").equals("A")
                || !WordSession.legacyBook("bad").isEmpty()) throw new AssertionError("分书续背兼容");
        if (WordStudyScreen.roundSize(3,20,7)!=7 || WordStudyScreen.roundSize(0,20,7)!=20
                || WordStudyScreen.roundSize(3,20,201)!=20) throw new AssertionError("临时加量隔离");
        if (!WordBooksScreen.matchesFilter(4,4) || WordBooksScreen.matchesFilter(4,0)
                || !WordBooksScreen.matchesFilter(1,0) || !WordBooksScreen.matchesFilter(2,1)
                || !WordBooksScreen.matchesFilter(3,2)) throw new AssertionError("词书筛选");
        System.out.println("WordPlanTest: PASS");
    }
}
