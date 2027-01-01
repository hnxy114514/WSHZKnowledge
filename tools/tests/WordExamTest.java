package com.lizard.hsknowledge;
public class WordExamTest {
    public static void main(String[] args) {
        if (!WordExam.accepts("Cat"," cat ") || WordExam.accepts("cat","cats")) throw new AssertionError();
        java.util.List<String> m=java.util.Arrays.asList("猫");
        if(WordExam.distinct(m,"小猫") || WordExam.distinct(m,"走；跑") || !WordExam.distinct(m,"狗")) throw new AssertionError();
        System.out.println("WordExamTest: PASS");
    }
}
