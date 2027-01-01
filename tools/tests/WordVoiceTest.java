package com.lizard.hsknowledge;
public class WordVoiceTest {
    public static void main(String[] args) {
        if (WordVoice.times(0)!=1 || WordVoice.times(3)!=3 || WordVoice.times(4)!=1) throw new AssertionError();
        if (WordVoice.speed(75)!=75 || WordVoice.speed(125)!=125 || WordVoice.speed(-1)!=100) throw new AssertionError();
        if (WordVoice.headset(2) || WordVoice.headset(8) || !WordVoice.headset(3) || !WordVoice.headset(26)) throw new AssertionError();
        System.out.println("WordVoiceTest: PASS");
    }
}
