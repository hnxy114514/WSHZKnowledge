package com.lizard.hsknowledge;
public class PersonalWordsTest {
    public static void main(String[] args) throws Exception {
        PersonalWords a = new PersonalWords(), b = new PersonalWords();
        String key = "star:" + PersonalWords.word(" Abandon " );
        a.put(key, "abandon"); String old = a.encode();
        b.merge(old); b.put("note:abandon", "备注");
        a.put(key, ""); a.merge(b.encode()); b.merge(a.encode()); b.merge(old);
        if (!b.get("star:abandon").isEmpty() || !a.get("note:abandon").equals("备注")) throw new AssertionError();
        b.put(PersonalWords.familiar("A", "Cat"), "1");
        a.merge(b.encode()); a.merge(b.encode());
        if (!a.get(PersonalWords.familiar("B", "cat")).isEmpty() || !a.get(PersonalWords.familiar("A", "cat")).equals("1")) throw new AssertionError();
        try { a.merge("{v:2,rows:{}}"); throw new AssertionError(); } catch (org.json.JSONException expected) { }
        String x = a.createBook("阅读"), y = a.createBook("作文");
        a.put("star:cat", "Cat"); a.put("star:dog", "Dog");
        java.util.List<String> words = a.keys("star:");
        a.assign(x, words, true); a.assign(y, words, true);
        String snapshot = a.encode();
        a.rename(x, "阅读生词"); a.assign(x, words, false); a.merge(snapshot);
        if (!a.members(x).isEmpty() || a.members(y).size() != 2 || a.keys("book:").size() != 2) throw new AssertionError("归属隔离");
        a.put("book:" + y, ""); a.merge(snapshot);
        if (!a.members(y).isEmpty() || a.keys("star:").size() != 2) throw new AssertionError("删除不影响收藏");
        a.put("meaning:cat", "猫"); a.put("note:dog", "宠物");
        String before = a.encode();
        if (!a.search(words, " CAT ", false).equals(a.search(words, "猫", true))
                || !a.search(words, "宠物", false).contains("dog")
                || !a.search(words, "", true).get(0).equals("cat")) throw new AssertionError("搜索排序");
        if (PersonalWords.sample(words, 1).size() != 1 || !PersonalWords.sample(words, 3).isEmpty()
                || !before.equals(a.encode())) throw new AssertionError("抽样不修改原数据");
        java.util.List<String> heads = java.util.Arrays.asList("Cat", "Dog", "fish", "bird");
        a.put(PersonalWords.familiar("A", "Dog"), "Dog");
        byte[] prog = new byte[32]; prog[1] = 1; byte[] original = prog.clone();
        java.util.BitSet mask = a.skipped("A", heads);
        if (WordStudyScreen.advanceKnown(new int[]{0,1,2}, 0, mask) != 2
                || WordStudyScreen.advanceKnown(new int[]{2,0,1}, 1, mask) != 3
                || WordStudyScreen.advanceKnown(new int[]{2,1}, 0, mask) != 0) throw new AssertionError("续背跳过连续熟词及末词");
        if (!PersonalWords.matches(prog, 0, 300, false, 4) || PersonalWords.matches(prog, 0, 300, true, 4)
                || !PersonalWords.matches(prog, 1, 300, false, 1) || !PersonalWords.matches(prog, 0, 300, true, 7))
            throw new AssertionError("个人词库筛选");
        if (WordProgress.dueCount(prog, 4, 301, mask) != 0 || WordProgress.freshCount(prog, 4, mask) != 2
                || WordProgress.freshCount(null, 4, mask) != 2) throw new AssertionError("排除手动跳过");
        for (int mode : new int[]{0,1,3}) {
            ReviewQueue.Plan plan = ReviewQueue.build(prog, 4, 300, mode, 2, 1, 0, 0, a.skipped("A", heads));
            if (plan.due.length != 0 || (mode == 1 ? plan.fresh.length != 0 : plan.fresh[0] != 2)) throw new AssertionError("熟词跳过与补位");
        }
        a.put(PersonalWords.familiar("A", "cat"), "");
        if (WordProgress.dueCount(prog, 4, 301, a.skipped("A", heads)) != 1) throw new AssertionError("恢复预计复习数量");
        if (ReviewQueue.build(prog, 4, 300, 1, 2, 1, 0, 0, a.skipped("A", heads)).due[0] != 0
                || !java.util.Arrays.equals(prog, original)) throw new AssertionError("恢复原到期进度");
        java.util.List<String> mixed = java.util.Arrays.asList("Cat", "Dog", "bird", "BIRD");
        java.util.List<String> selected = java.util.Arrays.asList("dog", "bird", "fish", "cat", "cat");
        if (!a.formal("A", mixed, selected).equals(java.util.Arrays.asList(0))
                || !a.formal("B", mixed, selected).equals(java.util.Arrays.asList(1, 0))) throw new AssertionError("正式学习排除歧义、缺词和本书熟词");
        PersonalWords remote = new PersonalWords();
        if (!remote.merge(a.encode()) || remote.merge(a.encode())) throw new AssertionError("重复同步不重复上传");
        String prior = remote.encode();
        remote.put("star:dog", "");
        a.put("note:cat", "新备注");
        if (!remote.merge(a.encode()) || remote.merge(prior) || !remote.get("star:dog").isEmpty()
                || !remote.get("note:cat").equals("新备注")) throw new AssertionError("冲突重读保留双方改动");
        System.out.println("PersonalWordsTest: PASS");
    }
}
