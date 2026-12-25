package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * 多科下载的纯状态机（无 Android 依赖，桌面可单测）。
 *
 * 每个科目一条 Item：QUEUED → ACTIVE → DONE / FAILED。最多同时 ACTIVE 3 条，
 * 其余 QUEUED 占位排队；活动任务结束（成功或失败）才从队列补位。成功= DONE，
 * 在统一 loadData 把数据读进内存前**不能删除状态**（否则界面会重新显示下载按钮）。
 * 只有调用方确认刷新完成后才 clearDone()，失败条目可 retry() 回队列。
 */
final class SubjectDownloadBatch {
    static final int MAX_ACTIVE = 3;
    static final int QUEUED = 0, ACTIVE = 1, DONE = 2, FAILED = 3;

    static final class Item {
        final String key;
        int status = QUEUED;
        int pct = -1;
        String stage = "等待中";
        String error = "";
        Item(String key) { this.key = key; }
    }

    private final LinkedHashMap<String, Item> items = new LinkedHashMap<String, Item>();

    Item get(String key) { return key == null ? null : items.get(key); }
    boolean contains(String key) { return key != null && items.containsKey(key); }
    int size() { return items.size(); }

    int count(int status) {
        int n = 0;
        for (Item it : items.values()) if (it.status == status) n++;
        return n;
    }
    boolean hasActiveOrQueued() { return count(ACTIVE) + count(QUEUED) > 0; }
    boolean hasDone() { return count(DONE) > 0; }

    /** @return 因空出名额而新变为 ACTIVE 的项（从 QUEUED 里按加入顺序补位），调用方要启动它们的线程。 */
    private List<Item> fill() {
        List<Item> started = new ArrayList<Item>();
        int active = count(ACTIVE);
        for (Item it : items.values()) {
            if (active >= MAX_ACTIVE) break;
            if (it.status == QUEUED) {
                it.status = ACTIVE;
                it.pct = 0;
                it.stage = "下载中";
                started.add(it);
                active++;
            }
        }
        return started;
    }

    List<Item> add(String key) {
        if (key == null || items.containsKey(key)) return new ArrayList<Item>();
        items.put(key, new Item(key));
        return fill();
    }

    /** 失败后只重下这一科，排到队列里（有空位就立即 ACTIVE）。 */
    List<Item> retry(String key) {
        Item it = get(key);
        if (it == null || it.status != FAILED) return new ArrayList<Item>();
        it.status = QUEUED;
        it.pct = -1;
        it.stage = "等待中";
        it.error = "";
        return fill();
    }

    /** 终态（DONE/FAILED）之后迟到的进度回调必须忽略。 */
    boolean setProgress(String key, String stage, int pct) {
        Item it = get(key);
        if (it == null || it.status != ACTIVE) return false;
        it.stage = stage == null ? "" : stage;
        it.pct = pct;
        return true;
    }

    /** ACTIVE 结束：成功→DONE（状态保留到刷新完成）；失败→FAILED；返回新补位的 ACTIVE 项。 */
    List<Item> finish(String key, boolean ok, String error) {
        Item it = get(key);
        if (it == null || it.status != ACTIVE) return new ArrayList<Item>();
        if (ok) {
            it.status = DONE;
            it.pct = 100;
            it.stage = "下载完成";
            it.error = "";
        } else {
            it.status = FAILED;
            it.stage = "下载失败";
            it.error = error == null ? "下载失败" : error;
        }
        return fill();
    }

    void clearDone() {
        Iterator<Item> i = items.values().iterator();
        while (i.hasNext()) if (i.next().status == DONE) i.remove();
    }

    void remove(String key) { if (key != null) items.remove(key); }
    void clear() { items.clear(); }

    String summary() {
        int a = count(ACTIVE), q = count(QUEUED), d = count(DONE), f = count(FAILED);
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append("已完成 ").append(d).append(" 科");
        if (f > 0) { if (sb.length() > 0) sb.append("，"); sb.append("失败 ").append(f).append(" 科"); }
        if (a > 0) { if (sb.length() > 0) sb.append("，"); sb.append("下载中 ").append(a).append(" 科"); }
        if (q > 0) { if (sb.length() > 0) sb.append("，"); sb.append("等待中 ").append(q).append(" 科"); }
        return sb.toString();
    }
}
