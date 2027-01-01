package com.lizard.hsknowledge;
public class WordTutorTest {
    public static void main(String[] args) {
        for(int i=0;i<7;i++) {
            String s=WordTutor.prompt(i,"cat、dog");
            if(!s.contains("cat、dog") || !s.contains("AI 生成") || !s.contains(WordTutor.tasks[i])) throw new AssertionError();
        }
        if(!WordTutor.prompt(7,"cat").isEmpty()) throw new AssertionError();
        System.out.println("WordTutorTest: PASS");
    }
}
