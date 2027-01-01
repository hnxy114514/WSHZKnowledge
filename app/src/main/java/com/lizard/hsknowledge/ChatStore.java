package com.lizard.hsknowledge;

import java.io.*;
import java.util.HashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** 同进程按文件合并快照，后台任务只刷新最新状态。 */
final class ChatStore {
    private static final HashMap<File,String> pending = new HashMap<>();

    static synchronized JSONArray read(File file) throws Exception {
        if (pending.containsKey(file)) return new JSONArray(pending.get(file));
        if (!file.exists()) file = new File(file.getPath() + ".bak");
        if (!file.exists()) return new JSONArray();
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            byte[] bytes = new byte[(int) file.length()];
            in.readFully(bytes);
            return new JSONArray(new String(bytes, "UTF-8"));
        }
    }

    static synchronized void stage(File file, JSONArray rows) throws IOException {
        String text = rows.toString();
        if (text == null) throw new IOException("序列化失败");
        pending.put(file, text);
    }

    static synchronized void stageRef(File file, JSONObject current) throws Exception {
        JSONArray old = read(file);
        JSONArray rows = new JSONArray().put(current);
        String label = current.getString("label");
        for (int i = 0; i < old.length() && rows.length() < 20; i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !label.equals(item.optString("label", ""))) rows.put(item);
        }
        stage(file, rows);
    }

    static synchronized void flush(File file) throws IOException {
        String text = pending.get(file);
        if (text == null) return;
        File tmp = new File(file.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes("UTF-8"));
            out.getFD().sync();
        }
        File backup = new File(file.getPath() + ".bak");
        // 部分平台不支持覆盖式重命名，先保留完整旧版，断电后读备份。
        if (!tmp.renameTo(file)) {
            if (!file.isFile() || (backup.exists() && !backup.delete())
                    || !file.renameTo(backup) || !tmp.renameTo(file))
                throw new IOException("聊天记录替换失败");
        }
        pending.remove(file);
        if (backup.exists() && !backup.delete()) throw new IOException("旧备份清理失败");
    }
}
