package com.lizard.hsknowledge;

import android.widget.*;
import android.app.AlertDialog;
import java.util.List;
import org.json.JSONException;

final class PersonalLibrary {
    final MainActivity a;
    final LinearLayout box;
    final ScrollView scroll;
    final AlertDialog dialog;
    PersonalLibrary(MainActivity a) {
        this.a = a;
        box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
        scroll = new ScrollView(a); scroll.addView(box, a.wrap());
        a.tuneDialogScroll(scroll, box);
        WordPopup.background(a, scroll);
        dialog = new AlertDialog.Builder(a).setView(scroll).create();
    }
    void display() { a.tuneDialogWindow(dialog); a.showDialog(dialog); a.sizeDialog(dialog, 0.9f); }
    void show() { render(); display(); }
    private String book;
    void button(String label, Runnable click) {
        TextView b = a.wordBtn(label, false); b.setSingleLine(false);
        b.setOnClickListener(v -> click.run()); box.addView(b, a.wrapGap(8));
    }
    private void editName(String id, String name) {
        PersonalLibrary form = new PersonalLibrary(a);
        EditText input = new EditText(a); input.setTextSize(a.m.subtitleSize);
        input.setTextColor(MainActivity.C_TEXT); input.setSingleLine(true); input.setText(name);
        form.box.addView(a.pageTitle("单词本名称"), a.wrap());
        form.box.addView(input, a.wrap());
        form.button("保存", () -> {
            try {
                PersonalWords p = PersonalWords.load(a.prefs);
                if (id == null) p.createBook(input.getText().toString());
                else {
                    if (p.get("book:" + id).isEmpty()) { a.toast("单词本已删除"); return; }
                    p.rename(id, input.getText().toString());
                }
                p.save(a.prefs); form.dialog.dismiss(); render();
            } catch (JSONException e) { a.toast("保存失败，请检查名称是否为空或重复"); }
        });
        a.padInner(form.box); form.display();
    }
    private void batch(PersonalWords p, boolean add) {
        String target = book;
        List<String> ids = add ? p.keys("star:") : p.members(target);
        if (add) ids.removeAll(new java.util.HashSet<>(p.members(target)));
        if (ids.isEmpty()) { a.toast(add ? "没有可添加的收藏" : "单词本为空"); return; }
        PersonalLibrary picker = new PersonalLibrary(a);
        java.util.Set<String> selected = new java.util.HashSet<>();
        picker.button(add ? "加入所选" : "移出所选", () -> {
            if (selected.isEmpty()) { a.toast("请先选择单词"); return; }
            try {
                PersonalWords current = PersonalWords.load(a.prefs);
                current.assign(target, selected, add); current.save(a.prefs); picker.dialog.dismiss(); render();
            } catch (JSONException e) { a.toast("归属未保存"); }
        });
        picker.choices(ids, selected, 0); picker.display();
    }
    private void choices(List<String> ids, java.util.Set<String> chosen, int start) {
        int end = Math.min(start + 12, ids.size());
        for (String id : ids.subList(start, end)) {
            CheckBox row = new CheckBox(a); row.setText(id); row.setTextColor(MainActivity.C_TEXT);
            row.setTextSize(a.m.subtitleSize);
            row.setOnCheckedChangeListener((v, on) -> { if (on) chosen.add(id); else chosen.remove(id); });
            box.addView(row, a.wrapGap(4));
        }
        if (end == ids.size()) a.padInner(box);
        else {
            TextView more = a.wordBtn("加载更多", false);
            more.setOnClickListener(v -> { box.removeView(v); choices(ids, chosen, end); });
            box.addView(more, a.wrapGap(8));
        }
    }
    void render() {
        box.removeAllViews();
        TextView back = a.wordBtn("‹ 返回", false);
        back.setOnClickListener(v -> dialog.dismiss()); box.addView(back, a.wrapGap(8));
        try {
            PersonalWords p = PersonalWords.load(a.prefs);
            if (book != null && p.get("book:" + book).isEmpty()) book = null;
            List<String> ids = book == null ? p.keys("star:") : p.members(book);
            if (book == null) {
                if (a.curBook != null && a.bookDownloaded(a.curBook)) {
                    String source = a.curBook.id;
                    button("熟词管理 · " + p.keys(PersonalWords.familiar(source, "")).size(), () -> familiarMenu(source));
                }
                button("新建单词本", () -> editName(null, ""));
                for (String id : p.keys("book:")) button(p.get("book:" + id) + " · " + p.members(id).size(), () -> {
                    PersonalLibrary child = new PersonalLibrary(a); child.book = id; child.parent = this;
                    child.dialog.setOnDismissListener(d -> { if (dialog.isShowing()) render(); }); child.show();
                });
                box.addView(a.pageTitle("全部收藏 · " + ids.size()), a.wrap());
                if (ids.isEmpty()) box.addView(a.grayTip("在单词详情中点击收藏"), a.wrap());
            } else {
                String target = book, name = p.get("book:" + target);
                box.addView(a.pageTitle(name + " · " + ids.size()), a.wrap());
                button("从收藏添加", () -> batch(p, true));
                if (!ids.isEmpty()) button("批量移出", () -> batch(p, false));
                button("重命名", () -> editName(target, name));
                button("删除单词本", () -> a.confirmAction("删除「" + name + "」？", "保留收藏、备注和学习进度。", "确认删除", MainActivity.C_PRIMARY, () -> {
                    try {
                        PersonalWords current = PersonalWords.load(a.prefs);
                        current.put("book:" + target, ""); current.save(a.prefs); dialog.dismiss();
                    } catch (JSONException e) { a.toast("删除失败"); }
                }));
            }
            if (!ids.isEmpty()) {
                button(query.isEmpty() ? "搜索" : "搜索：" + query, () -> {
                    PersonalLibrary search = new PersonalLibrary(a);
                    search.box.addView(a.pageTitle("搜索个人词库"), a.wrap());
                    EditText input = new EditText(a);
                    input.setSingleLine(true);
                    input.setHint("英文、中文释义或备注");
                    input.setText(query);
                    input.setTextSize(a.m.subtitleSize);
                    input.setTextColor(MainActivity.C_TEXT);
                    input.setHintTextColor(MainActivity.C_SUB);
                    search.box.addView(input, a.wrap());
                    search.button("确认搜索", () -> {
                        query = input.getText().toString().trim();
                        search.dialog.dismiss();
                        render();
                    });
                    search.button("清除搜索", () -> {
                        query = "";
                        search.dialog.dismiss();
                        render();
                    });
                    a.padInner(search.box);
                    search.display();
                });
                button(alpha ? "排序：字母" : "排序：最近加入", () -> { alpha = !alpha; render(); });
                List<String> filtered = p.search(ids, query, alpha);
                button("筛选：" + labels[filter], () -> {
                    PersonalLibrary menu = new PersonalLibrary(a);
                    for (int i = 0; i < labels.length; i++) {
                        final int choice = i;
                        menu.button(labels[i], () -> { filter = choice; menu.dialog.dismiss(); render(); });
                    }
                    a.padInner(menu.box); menu.display();
                });
                if (filter != 0) {
                    boolean ready = a.curBook != null && a.bookDownloaded(a.curBook) && a.ensureWordIndex();
                    java.util.Map<String,Integer> index = ready ? PersonalWords.uniqueIndex(a.wWords) : java.util.Collections.emptyMap();
                    java.util.Iterator<String> it = filtered.iterator();
                    int day = a.todayDay();
                    while (it.hasNext()) {
                        String id = it.next();
                        Integer i = index.get(id);
                        if (i == null || i < 0) { if (filter != 6) it.remove(); continue; }
                        boolean known = !p.get(PersonalWords.familiar(a.curBook.id, id)).isEmpty();
                        if (!PersonalWords.matches(a.wProg, i, day, known, filter)) it.remove();
                    }
                    box.addView(a.grayTip(ready ? "依据：" + a.curBook.name : "尚未加载当前词书"), a.wrap());
                }
                if (filtered.isEmpty()) box.addView(a.grayTip("没有匹配的单词"), a.wrap());
                else {
                    button("自由练习 · " + filtered.size() + " 个", () -> choose(p, filtered));
                    button("正式学习（更新进度）", () -> formal(filtered));
                    button("选词 AI 辅学", () -> {
                        PersonalLibrary picker = new PersonalLibrary(a);
                        java.util.Set<String> chosen = new java.util.LinkedHashSet<>();
                        picker.button("选择辅学方式（1–10 词）", () -> WordTutor.menu(a,new java.util.ArrayList<>(chosen),()->{
                            picker.dialog.dismiss(); dialog.dismiss(); if(parent!=null) parent.dialog.dismiss();
                        }));
                        picker.choices(filtered,chosen,0); picker.display();
                    });
                }
                page(p, filtered, 0);
            } else a.padInner(box);
        } catch (JSONException e) { box.addView(a.grayTip("词库无法读取，已保留原数据"), a.wrap()); }
    }
    private PersonalLibrary parent;
    private void formal(List<String> selected) {
        if (a.curBook == null || !a.ensureWordIndex()) { a.toast("请先选择并下载词书"); return; }
        String source = a.curBook.id;
        try {
            java.util.ArrayList<Integer> ids = PersonalWords.load(a.prefs).formal(source, a.wWords, selected);
            if (ids.isEmpty()) { a.toast("本书没有唯一匹配且未跳过的词"); return; }
            a.confirmAction("正式学习 · " + ids.size() + " 个", a.curBook.name + "\n跳过熟词或无法唯一匹配的词："
                    + (selected.size() - ids.size()) + " 个。更新进度和复习日期，新词计入今日已学，不增加计划轮次。",
                    "确认开始", MainActivity.C_PRIMARY, () -> {
                if (a.curBook == null || !source.equals(a.curBook.id) || !a.ensureWordIndex()) { a.toast("请重新选择词书"); return; }
                if (a.wSessionRestored || WordSession.pending(WordSession.local(a), source, a.todayDay()) != null) {
                    a.toast("请先完成正在进行的学习，或选择自由练习"); return;
                }
                try {
                    if (!ids.equals(PersonalWords.load(a.prefs).formal(source, a.wWords, selected))) { a.toast("词书或熟词已变化，请重新选择"); return; }
                } catch (JSONException invalid) { a.toast("词库无法读取"); return; }
                dialog.dismiss();
                if (parent != null) parent.dialog.dismiss();
                a.openWordStudyBrush("vocab:personal", MainActivity.toInts(ids));
            });
        } catch (JSONException invalid) { a.toast("词库无法读取"); }
    }
    private void familiarMenu(String source) {
        if (a.curBook == null || !source.equals(a.curBook.id) || !a.ensureWordIndex()) {
            a.toast("请重新打开当前词书"); return;
        }
        PersonalLibrary menu = new PersonalLibrary(a);
        menu.box.addView(a.pageTitle(a.curBook.name), a.wrap());
        menu.box.addView(a.grayTip("仅影响本书新组建的学习和复习队列，不清除进度，不计为掌握。"), a.wrap());
        menu.button("标记熟词", () -> menu.pickFamiliar(source, true));
        menu.button("恢复学习", () -> menu.pickFamiliar(source, false));
        menu.button("返回词库", () -> menu.dialog.dismiss());
        menu.dialog.setOnDismissListener(d -> render());
        a.padInner(menu.box); menu.display();
    }
    private void pickFamiliar(String source, boolean mark) {
        if (a.curBook == null || !source.equals(a.curBook.id)) return;
        java.util.LinkedHashMap<String,String> options = new java.util.LinkedHashMap<>();
        try {
            PersonalWords p = PersonalWords.load(a.prefs);
            java.util.BitSet skipped = p.skipped(source, a.wWords);
            for (int i = 0; i < a.wWords.size(); i++) {
                if (skipped.get(i) == mark) continue;
                String head = a.wWords.get(i);
                String id = PersonalWords.word(head);
                if (!id.isEmpty()) options.put(id, head);
            }
        } catch (JSONException bad) { a.toast("熟词记录无法读取"); return; }
        if (options.isEmpty()) { a.toast(mark ? "暂无可标记的单词" : "本书暂无熟词"); return; }
        PersonalLibrary picker = new PersonalLibrary(a);
        java.util.Set<String> selected = new java.util.HashSet<>();
        picker.button(mark ? "确认标记所选" : "恢复所选单词", () -> {
            if (selected.isEmpty()) { a.toast("请先选择单词"); return; }
            if (a.curBook == null || !source.equals(a.curBook.id)) { a.toast("词书已切换"); return; }
            try {
                PersonalWords current = PersonalWords.load(a.prefs);
                for (String id : selected) current.put(PersonalWords.familiar(source, id), mark ? options.get(id) : "");
                current.save(a.prefs); picker.dialog.dismiss();
                a.toast((mark ? "已标记 " : "已恢复 ") + selected.size() + " 个词");
            } catch (JSONException bad) { a.toast("熟词修改未保存"); }
        });
        picker.choices(new java.util.ArrayList<>(options.keySet()), selected, 0); picker.display();
    }
    private String query = "";
    private boolean alpha;
    private int filter;
    private static final String[] labels = {"全部", "未学", "学习中", "已掌握", "到期复习", "曾遗忘", "本书无唯一匹配", "已跳过"};
    private EditText field(String hint) {
        EditText input = new EditText(a); input.setSingleLine(true); input.setHint(hint);
        input.setTextColor(MainActivity.C_TEXT); input.setHintTextColor(MainActivity.C_SUB);
        input.setTextSize(a.m.subtitleSize); box.addView(input, a.wrap()); return input;
    }
    private void choose(PersonalWords p, List<String> ids) {
        PersonalLibrary panel = new PersonalLibrary(a);
        panel.book = book;
        panel.dialog.setOnDismissListener(d -> a.stopVoice());
        panel.box.addView(a.grayTip("自由练习 · 不修改学习进度"), a.wrap());
        panel.button("练习全部", () -> panel.begin(p, ids));
        for (int n : new int[]{10, 20}) if (ids.size() >= n)
            panel.button("随机 " + n + " 个", () -> panel.begin(p, PersonalWords.sample(ids, n)));
        panel.button("自定义数量", () -> WordPopup.quantity(a, ids.size(), n -> panel.begin(p, PersonalWords.sample(ids, n))));
        a.padInner(panel.box); panel.display();
    }
    private void begin(PersonalWords p, List<String> ids) {
        List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < ids.size(); i++) order.add(i);
        practice(p, ids, new WordStudyScreen.Drill(order));
    }
    private void practice(PersonalWords p, List<String> ids, WordStudyScreen.Drill drill) {
        a.stopVoice(); box.removeAllViews(); scroll.scrollTo(0, 0);
        button("‹ 返回词库", () -> dialog.dismiss());
        if (drill.pos == drill.ids.size()) {
            box.addView(a.pageTitle("练习结束"), a.wrap());
            box.addView(a.grayTip("认识 " + (drill.pos - drill.retry.size() - drill.skipped)
                    + " · 待巩固 " + drill.retry.size() + " · 跳过 " + drill.skipped), a.wrap());
            if (!drill.retry.isEmpty()) button("重练待巩固词", () -> practice(p, ids, new WordStudyScreen.Drill(drill.retry)));
        } else {
            int index = drill.ids.get(drill.pos);
            String id = ids.get(index), head = p.get(book == null ? "star:" + id : "member:" + book + ":" + id);
            String meaning = p.get("meaning:" + id), note = p.get("note:" + id);
            box.addView(a.grayTip("自由练习 " + (drill.pos + 1) + " / " + drill.ids.size()), a.wrap());
            button(head + " · 发音", () -> a.speakWord(head));
            if (meaning.isEmpty() && note.isEmpty()) button("暂无释义 · 跳过", () -> {
                if (drill.advance(index, 0)) practice(p, ids, drill);
            });
            else {
                TextView reveal = a.wordBtn("查看释义", false); box.addView(reveal, a.wrapGap(8));
                reveal.setOnClickListener(v -> {
                    box.removeView(reveal);
                    box.addView(a.grayTip(meaning + (note.isEmpty() ? "" : "\n备注：" + note)), a.wrap());
                    for (int q : new int[]{5, 3, 1}) button(q == 5 ? "认识" : q == 3 ? "模糊" : "不认识", () -> {
                        if (drill.advance(index, q)) practice(p, ids, drill);
                    });
                    a.padInner(box);
                });
                return;
            }
        }
        a.padInner(box);
    }
    void page(PersonalWords p, List<String> ids, int start) {
        int end = Math.min(start + 12, ids.size());
        for (int i = start; i < end; i++) {
            String id = ids.get(i), head = p.get(book == null ? "star:" + id : "member:" + book + ":" + id), meaning = p.get("meaning:" + id);
            TextView entry = a.wordBtn(head, false); entry.setSingleLine(false);
            entry.setOnClickListener(v -> {
                PersonalLibrary detail = new PersonalLibrary(a);
                detail.box.addView(a.pageTitle(head), a.wrap());
                detail.box.addView(a.grayTip(meaning), a.wrap());
                actions(a, detail.box, head, meaning, null);
                TextView close = a.wordBtn("返回收藏", false);
                close.setOnClickListener(x -> detail.dialog.dismiss());
                detail.box.addView(close, a.wrapGap(8)); a.padInner(detail.box);
                detail.dialog.setOnDismissListener(d -> render()); detail.display();
            });
            box.addView(entry, a.wrapGap(8));
        }
        if (end < ids.size()) {
            TextView more = a.wordBtn("加载更多", false);
            more.setOnClickListener(v -> { box.removeView(more); page(p, ids, end); });
            box.addView(more, a.wrapGap(8));
        } else a.padInner(box);
    }
    static void actions(MainActivity a, LinearLayout parent, String head, String meaning, Runnable changed) {
        if (head == null || head.trim().isEmpty()) return;
        String id = PersonalWords.word(head), key = "star:" + id;
        try {
            PersonalWords data = PersonalWords.load(a.prefs);
            TextView star = a.wordBtn(data.get(key).isEmpty() ? "☆ 收藏" : "★ 取消收藏", false);
            parent.addView(star, a.wrapGap(8));
            TextView addBook = a.wordBtn("加入单词本", false);
            parent.addView(addBook, a.wrapGap(8));
            addBook.setOnClickListener(v -> {
                try {
                    PersonalWords snapshot = PersonalWords.load(a.prefs);
                    PersonalLibrary picker = new PersonalLibrary(a);
                    List<String> books = snapshot.keys("book:");
                    if (books.isEmpty()) { a.toast("请先在个人词库新建单词本"); return; }
                    picker.box.addView(a.grayTip("加入时同时收藏，保留其他归属"), a.wrap());
                    for (String target : books) picker.button(snapshot.get("book:" + target), () -> {
                        try {
                            PersonalWords p = PersonalWords.load(a.prefs);
                            if (p.get(key).isEmpty()) p.put(key, head);
                            if (!meaning.isEmpty() && p.get("meaning:" + id).isEmpty()) p.put("meaning:" + id, meaning);
                            p.assign(target, java.util.Collections.singleton(id), true);
                            p.save(a.prefs); star.setText("★ 取消收藏");
                            picker.dialog.dismiss(); a.toast("已加入单词本");
                        } catch (JSONException bad) { a.toast("加入失败，请重新选择"); }
                    });
                    a.padInner(picker.box); picker.display();
                } catch (JSONException bad) { a.toast("无法读取单词本"); }
            });
            star.setOnClickListener(v -> {
                try {
                    PersonalWords p = PersonalWords.load(a.prefs);
                    boolean add = p.get(key).isEmpty();
                    p.put(key, add ? head : "");
                    if (add && !meaning.isEmpty()) p.put("meaning:" + id, meaning);
                    p.save(a.prefs); star.setText(add ? "★ 取消收藏" : "☆ 收藏");
                    if (changed != null) changed.run();
                } catch (JSONException bad) { a.toast("收藏未保存"); }
            });
            TextView note = a.wordBtn("备注：" + data.get("note:" + id), false);
            note.setSingleLine(false); parent.addView(note, a.wrapGap(8));
            note.setOnClickListener(v -> {
                PersonalLibrary editor = new PersonalLibrary(a);
                EditText input = new EditText(a); input.setTextColor(MainActivity.C_TEXT); input.setTextSize(a.m.subtitleSize);
                try { input.setText(PersonalWords.load(a.prefs).get("note:" + id)); }
                catch (JSONException bad) { a.toast("备注无法读取"); return; }
                editor.box.addView(input, a.wrap());
                TextView save = a.wordBtn("保存备注", true);
                save.setOnClickListener(x -> {
                    try {
                        PersonalWords p = PersonalWords.load(a.prefs);
                        String value = input.getText().toString().trim();
                        p.put("note:" + id, value); p.save(a.prefs);
                        note.setText("备注：" + value); editor.dialog.dismiss();
                    } catch (JSONException bad) { a.toast("备注未保存"); }
                });
                editor.box.addView(save, a.wrapGap(8)); a.padInner(editor.box); editor.display();
            });
        } catch (JSONException bad) { a.toast("个人词库无法读取"); }
    }
}
