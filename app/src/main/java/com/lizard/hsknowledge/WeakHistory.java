package com.lizard.hsknowledge;

/** 单词的本机学习日记录；同日弱项优先，重复答对不增加天数。 */
final class WeakHistory {
    int lastDay, weakDay, weakDays, grade, correctDays;
    private static final String PREFIX = "word_weak_v1_";

    static String key(String book, int id) { return PREFIX + book + "_" + id; }
    String encode() {
        return lastDay + ":" + weakDay + ":" + weakDays + ":" + grade + ":" + correctDays;
    }
    static WeakHistory decode(String raw) {
        WeakHistory h = new WeakHistory();
        if (raw == null || raw.isEmpty()) return h;
        String[] fields = raw.split(":", -1);
        if (fields.length != 5) return null;
        try {
            h.lastDay = Integer.parseInt(fields[0]);
            h.weakDay = Integer.parseInt(fields[1]);
            h.weakDays = Integer.parseInt(fields[2]);
            h.grade = Integer.parseInt(fields[3]);
            h.correctDays = Integer.parseInt(fields[4]);
        } catch (NumberFormatException invalid) { return null; }
        if (h.weakDay < 1 || h.lastDay < h.weakDay || h.weakDays < 1 || h.weakDays > h.weakDay
                || h.correctDays < 0 || h.correctDays > 3) return null;
        if (h.lastDay == h.weakDay) return h.correctDays == 0 && (h.grade == 1 || h.grade == 3) ? h : null;
        return h.grade == 5 && h.correctDays > 0 ? h : null;
    }
    static void save(android.content.SharedPreferences prefs, String book, int id, int day, int q) {
        String k = key(book, id);
        String raw = prefs.getString(k, null);
        if (raw == null && q == 5) return;
        WeakHistory h = decode(raw);
        if (h == null) return;
        h.record(day, q);
        if (h.weakDays > 0 && !h.encode().equals(raw)) prefs.edit().putString(k, h.encode()).apply();
    }

    void record(int day, int q) {
        if (day <= 0 || day < lastDay || (q != 1 && q != 3 && q != 5)) return;
        if (day != lastDay) {
            lastDay = day;
            grade = 5;
            if (q == 5 && weakDays > 0) correctDays = Math.min(3, correctDays + 1);
        }
        grade = Math.min(grade, q);
        if (q != 5) {
            if (weakDay != day) weakDays++;
            weakDay = day;
            correctDays = 0;
        }
    }

    boolean consolidated() { return correctDays >= 3; }
    static final class Groups {
        final java.util.Set<Integer> all = new java.util.LinkedHashSet<>(),
                missed = new java.util.LinkedHashSet<>(), fuzzy = new java.util.LinkedHashSet<>(),
                repeated = new java.util.LinkedHashSet<>(), across = new java.util.LinkedHashSet<>(),
                stable = new java.util.LinkedHashSet<>(), legacy = new java.util.LinkedHashSet<>();
        void add(int id, WeakHistory h, int day, boolean today, boolean frequent) {
            int grade = h == null ? 0 : h.weakToday(day);
            if (grade == 1) missed.add(id);
            else if (grade == 3) fuzzy.add(id);
            else if (today) legacy.add(id);
            if (frequent) repeated.add(id);
            if (h != null && h.acrossDays()) across.add(id);
            if (h != null && h.consolidated()) stable.add(id);
            if (today || frequent || (h != null && h.weakDays > 0)) all.add(id);
        }
    }
    static java.util.ArrayList<Integer> sample(java.util.Collection<Integer> source, int count) {
        java.util.ArrayList<Integer> copy = new java.util.ArrayList<>(new java.util.LinkedHashSet<>(source));
        java.util.Collections.shuffle(copy);
        copy.subList(Math.min(copy.size(), Math.max(0, count)), copy.size()).clear();
        return copy;
    }
    boolean acrossDays() { return weakDays >= 2 && !consolidated(); }
    int weakToday(int day) { return day == weakDay ? grade : 0; }
}
