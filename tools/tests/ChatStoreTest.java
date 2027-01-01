package com.lizard.hsknowledge;

import java.io.*;
import java.nio.file.Files;
import java.util.concurrent.*;
import org.json.*;

public class ChatStoreTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("chat-test").toFile();
        File main = new File(dir, "main"), refs = new File(dir, "refs");
        File tmp = new File(dir, "main.tmp");
        ChatStore.stage(main, new JSONArray().put("旧"));
        Callable<Void> delayed = () -> { ChatStore.flush(main); return null; };
        ChatStore.stage(main, new JSONArray());
        check(ChatStore.read(main).length() == 0);
        ChatStore.flush(main);
        delayed.call();
        check(ChatStore.read(main).length() == 0);
        check(tmp.mkdir());
        ChatStore.stage(main, new JSONArray().put("新"));
        try { ChatStore.flush(main); throw new AssertionError(); } catch (IOException expected) { }
        check("[]".equals(new String(Files.readAllBytes(main.toPath()), "UTF-8")));
        Files.delete(tmp.toPath());
        ChatStore.flush(main);
        check("新".equals(ChatStore.read(main).getString(0)));
        File backup = new File(dir, "main.bak");
        Files.move(main.toPath(), backup.toPath());
        Files.write(tmp.toPath(), new byte[]{91});
        check("新".equals(ChatStore.read(main).getString(0)));
        ChatStore.stage(main, new JSONArray());
        ChatStore.flush(main);
        check(!backup.exists() && ChatStore.read(main).length() == 0);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            java.util.List<Future<?>> jobs = new java.util.ArrayList<>();
            for (int i = 0; i < 16; i++) {
                final String label = String.valueOf(i);
                jobs.add(pool.submit(() -> {
                    ChatStore.stageRef(refs, new JSONObject().put("label", label));
                    ChatStore.flush(refs);
                    return null;
                }));
            }
            for (Future<?> job : jobs) job.get();
        } finally { pool.shutdownNow(); }
        check(ChatStore.read(refs).length() == 16);
        ChatStore.stageRef(refs, new JSONObject().put("label", "0"));
        check(ChatStore.read(refs).length() == 16);
        for (int i = 16; i < 24; i++)
            ChatStore.stageRef(refs, new JSONObject().put("label", String.valueOf(i)));
        ChatStore.flush(refs);
        check(ChatStore.read(refs).length() == 20);
        check("23".equals(ChatStore.read(refs).getJSONObject(0).getString("label")));
        Files.delete(main.toPath());
        Files.delete(refs.toPath());
        Files.delete(dir.toPath());
        System.out.println("ChatStoreTest: 11 PASS");
    }
}
