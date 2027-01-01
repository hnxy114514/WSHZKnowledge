package com.lizard.hsknowledge;

import org.json.*;
import java.util.*;

/** 独立于词书进度；每条归属、备注和熟词标记分别合并。 */
final class PersonalWords {
    private static final String KEY = "personal_words_v1";
    private final JSONObject rows = new JSONObject();
    private long clock;
    static String word(String head) {
        return java.text.Normalizer.normalize(head.trim(), java.text.Normalizer.Form.NFC)
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
    static String familiar(String book, String head) {
        return "known:" + book.length() + ":" + book + word(head);
    }
    java.util.BitSet skipped(String book, List<String> heads) {
        String prefix = familiar(book, "");
        java.util.BitSet mask = new java.util.BitSet();
        Set<String> known = new HashSet<>(keys(prefix));
        if (!known.isEmpty()) for (int i = 0; i < heads.size(); i++) {
            if (known.contains(word(heads.get(i)))) mask.set(i);
        }
        return mask;
    }
    static java.util.BitSet skipped(MainActivity a) {
        if (a.curBook != null) try {
            return load(a.prefs).skipped(a.curBook.id, a.wWords);
        } catch (JSONException bad) { a.toast("熟词记录无法读取，原记录未修改"); }
        return new java.util.BitSet();
    }
    static Map<String,Integer> uniqueIndex(List<String> heads) {
        Map<String,Integer> index = new HashMap<>();
        for (int i = 0; i < heads.size(); i++) {
            String id = word(heads.get(i));
            if (!id.isEmpty()) index.put(id, index.containsKey(id) ? -1 : i);
        }
        return index;
    }
    ArrayList<Integer> formal(String book, List<String> heads, List<String> selected) {
        Map<String,Integer> index = uniqueIndex(heads);
        ArrayList<Integer> result = new ArrayList<>();
        for (String id : new LinkedHashSet<>(selected)) {
            Integer i = index.get(id);
            if (i != null && i >= 0 && get(familiar(book, id)).isEmpty()) result.add(i);
        }
        return result;
    }
    static boolean matches(byte[] prog, int i, int day, boolean known, int filter) {
        if (filter == 0) return true;
        if (known) return filter == 7;
        if (prog == null) return false;
        boolean started = WordProgress.started(prog, i);
        switch (filter) {
            case 1: return !started;
            case 2: return started && WordProgress.interval(prog, i) < 21;
            case 3: return started && WordProgress.interval(prog, i) >= 21;
            case 4: return started && WordProgress.due(prog, i) <= day;
            case 5: return WordProgress.lapse(prog, i) > 0;
            default: return false;
        }
    }
    String createBook(String name) throws JSONException {
        String id = UUID.randomUUID().toString();
        rename(id, name);
        return id;
    }
    void rename(String id, String name) throws JSONException {
        name = name.trim();
        if (name.isEmpty()) throw new JSONException("请输入名称");
        for (String other : keys("book:"))
            if (!other.equals(id) && name.equalsIgnoreCase(get("book:" + other))) throw new JSONException("名称重复");
        put("book:" + id, name);
    }
    List<String> members(String id) {
        if (get("book:" + id).isEmpty()) return Collections.emptyList();
        return keys("member:" + id + ":");
    }
    void assign(String id, Collection<String> words, boolean add) throws JSONException {
        if (get("book:" + id).isEmpty()) throw new JSONException("单词本已删除");
        for (String w : words) {
            String key = "member:" + id + ":" + w;
            String head = get("star:" + w);
            if (!add) put(key, "");
            else if (!head.isEmpty() && get(key).isEmpty()) put(key, head);
        }
    }
    List<String> search(List<String> source, String query, boolean alphabetical) {
        String term = word(query);
        List<String> result = new ArrayList<>();
        for (String id : source) {
            if (id.contains(term) || word(get("meaning:" + id)).contains(term)
                    || word(get("note:" + id)).contains(term)) result.add(id);
        }
        if (alphabetical) Collections.sort(result);
        return result;
    }
    static List<String> sample(List<String> source, int count) {
        List<String> copy = new ArrayList<>(new LinkedHashSet<>(source));
        if (count < 1 || count > copy.size()) return Collections.emptyList();
        Collections.shuffle(copy);
        return new ArrayList<>(copy.subList(0, count));
    }
    List<String> keys(String prefix) {
        List<String> result = new ArrayList<>();
        for (Iterator<String> it = rows.keys(); it.hasNext();) {
            String k = it.next();
            if (k.startsWith(prefix) && !get(k).isEmpty()) result.add(k.substring(prefix.length()));
        }
        Collections.sort(result, (x,y) -> Long.compare(rows.optJSONArray(prefix+y).optLong(0), rows.optJSONArray(prefix+x).optLong(0)));
        return result;
    }
    String get(String key) {
        JSONArray row = rows.optJSONArray(key);
        return row == null ? "" : row.optString(2, "");
    }
    void put(String key, String value) throws JSONException {
        clock = Math.max(clock + 1, System.currentTimeMillis());
        rows.put(key, new JSONArray().put(clock).put(UUID.randomUUID().toString()).put(value));
    }
    String encode() throws JSONException { return new JSONObject().put("v", 1).put("rows", rows).toString(); }
    boolean merge(String raw) throws JSONException {
        JSONObject root = new JSONObject(raw);
        if (root.getInt("v") != 1) throw new JSONException("词库版本不支持");
        JSONObject incoming = root.getJSONObject("rows");
        JSONObject changes = new JSONObject();
        long latest = clock;
        for (Iterator<String> it = incoming.keys(); it.hasNext();) {
            String key = it.next();
            JSONArray r = incoming.getJSONArray(key), old = rows.optJSONArray(key);
            long ts = r.getLong(0);
            if (ts <= 0 || ts == Long.MAX_VALUE || !(r.get(1) instanceof String) || !(r.get(2) instanceof String))
                throw new JSONException("词库记录异常");
            latest = Math.max(latest, ts);
            if (old == null || ts > old.getLong(0) || (ts == old.getLong(0) && compare(r, old) > 0)) changes.put(key, r);
        }
        for (Iterator<String> it = changes.keys(); it.hasNext();) {
            String key = it.next(); rows.put(key, changes.get(key));
        }
        clock = latest;
        return changes.length() != 0;
    }
    private static int compare(JSONArray a, JSONArray b) throws JSONException {
        // 同一毫秒冲突时删除优先，保留删除记录防止旧端复活。
        boolean x = a.getString(2).isEmpty(), y = b.getString(2).isEmpty();
        return x == y ? a.getString(1).compareTo(b.getString(1)) : x ? 1 : -1;
    }
    static PersonalWords load(android.content.SharedPreferences prefs) throws JSONException {
        PersonalWords p = new PersonalWords();
        String raw = prefs.getString(KEY, null);
        if (raw != null) p.merge(raw);
        return p;
    }
    void save(android.content.SharedPreferences prefs) throws JSONException {
        synchronized (PersonalWords.class) {
            String raw = prefs.getString(KEY, null);
            if (raw != null) merge(raw);
            prefs.edit().putString(KEY, encode()).apply();
        }
    }
}
