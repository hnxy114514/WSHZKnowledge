package com.lizard.hsknowledge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自动更新时的总体进度与 20% 里程碑（纯逻辑，桌面可单测）。
 *
 * 浏览器/后台下载不靠界面：一次自动更新可能同时更新多科，每科按目录里的
 * zip 大小加权，算出整体进度。下载中的科目最高只算到 95%——因为下载完成后
 * 还有校验、解压；只有 SubjectDownloadBatch 把它标记成 DONE 才计入 100%。
 * 这样“进度 100%”不会在真正安装完成前出现。
 *
 * 进度可能因为进入校验/解压阶段而短暂回退、或者某科失败后重试；已提示过的
 * 20/40/60/80/100 里程碑只往上走一次，不重复弹。当前快照的进度只增不减由
 * {@link #highWater} 保存，失败/重试才清零该科的高水位。
 */
final class SubjectDownloadProgress {

    private final LinkedHashMap<String, Long> weights = new LinkedHashMap<String, Long>();
    private final LinkedHashMap<String, Integer> highWater = new LinkedHashMap<String, Integer>();
    private int notifiedPct = 0;

    /** 登记一科本次要更新的科目；size 只用于加权，0/负数按 1 处理。 */
    void addTarget(String key, long size) {
        if (key == null || key.length() == 0) return;
        weights.put(key, Math.max(1L, size));
        if (!highWater.containsKey(key)) highWater.put(key, 0);
    }

    int targetCount() {
        return weights.size();
    }

    /**
     * 当前总体进度（0..100），并按本次快照更新每科高水位。
     * DONE=100；FAILED=0；下载/排队中取历史高水位并封顶 95；不在批次中按 0。
     */
    int percent(SubjectDownloadBatch batch) {
        if (batch == null || weights.isEmpty()) return 0;
        long total = 0, got = 0;
        for (Map.Entry<String, Long> e : weights.entrySet()) {
            String key = e.getKey();
            long w = Math.max(1L, e.getValue().longValue());
            total += w;
            SubjectDownloadBatch.Item it = batch.get(key);
            int part = 0;
            if (it != null) {
                if (it.status == SubjectDownloadBatch.DONE) {
                    highWater.put(key, 100);
                    part = 100;
                } else if (it.status == SubjectDownloadBatch.FAILED) {
                    highWater.put(key, 0);
                    part = 0;
                } else {
                    int p = Math.max(0, Math.min(100, it.pct));
                    Integer old = highWater.get(key);
                    int high = Math.max(old == null ? 0 : old.intValue(), p);
                    highWater.put(key, high);
                    part = Math.min(95, high);
                }
            }
            got += w * part;
        }
        if (total <= 0L) return 0;
        int pct = (int) (got / total);
        return Math.max(0, Math.min(100, pct));
    }

    /**
     * 返回本次新跨过的 20/40/60/80/100 里程碑（升序），调用方负责排队提示。
     * 进度一次跳很多级时会把所有跨过的级别都返回，不让用户漏掉中间档。
     */
    List<Integer> takeMilestones(SubjectDownloadBatch batch) {
        int pct = percent(batch);
        List<Integer> out = new ArrayList<Integer>();
        while (notifiedPct < 100 && pct >= notifiedPct + 20) {
            notifiedPct += 20;
            out.add(notifiedPct);
        }
        return out;
    }

    int notifiedPercent() {
        return notifiedPct;
    }
}
