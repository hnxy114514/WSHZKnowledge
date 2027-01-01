package com.lizard.hsknowledge;

/**
 * 背单词进度（.prog 文件）的读写、字段访问与统计。
 *
 * 每词固定 8 字节，首次全 0。字段偏移（大端）：
 * <pre>
 *   字节 1～2：间隔天数 interval
 *   字节 3～4：到期日 due（todayDay() 的序号）
 *   字节 5   ：连续记住次数 reps
 *   字节 6   ：忘过次数 lapse
 *   字节 0   ：记住了（新词第一次点认识且当天没模糊过）
 *   字节 7   ：学习时长（秒，合并取大）；生词本里也当连续认识次数
 *   字节 3 的最高位：测试期预置词标记（4.2.14 起，清理清单用）
 * </pre>
 * interval == 0 且 reps == 0 表示还没学过。
 *
 * 以前这份格式知识在 MainActivity（ensureWordIndex / saveWordProgress /
 * progByte / progShort / 各处统计）和 WordCloud（learnedIn）各写一份，
 * 改格式要改两处，容易漏；现在统一在这里，两边都调本类。
 */
public final class WordProgress {
    /** 每词占几个字节。 */
    public static final int PER = 8;
    private static final int OFF_INTERVAL = 1;
    private static final int OFF_DUE = 3;
    private static final int OFF_REPS = 5;
    private static final int OFF_LAPSE = 6;

    private WordProgress() { }

    /** 给 words 个词分配全 0 的进度缓冲。 */
    public static byte[] alloc(int words) {
        return new byte[Math.max(0, words) * PER];
    }

    /** 把 .prog 读进 buf；文件长度必须正好等于 buf，否则一个字节都不读（保持全 0）。 */
    public static boolean load(java.io.File f, byte[] buf) {
        if (f == null || buf == null || !f.exists() || f.length() != buf.length) return false;
        java.io.DataInputStream in = null;
        try {
            in = new java.io.DataInputStream(new java.io.BufferedInputStream(
                    new java.io.FileInputStream(f)));
            in.readFully(buf);
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) { }
        }
    }

    /** 读文件里读得动的部分（词书版本不同导致长度不一致时用），返回读到的字节数。 */
    public static int loadCompat(java.io.File f, byte[] buf) {
        if (f == null || buf == null || !f.exists() || f.length() == 0) return 0;
        java.io.DataInputStream in = null;
        try {
            in = new java.io.DataInputStream(new java.io.BufferedInputStream(
                    new java.io.FileInputStream(f)));
            int n = (int) Math.min(buf.length, f.length());
            in.readFully(buf, 0, n);
            return n;
        } catch (Exception e) {
            return 0;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) { }
        }
    }

    /** 把 buf 写回 .prog。失败返回 false（不抛异常，调用方照旧继续）。 */
    public static boolean save(java.io.File f, byte[] buf) {
        if (f == null || buf == null) return false;
        java.io.FileOutputStream fo = null;
        try {
            fo = new java.io.FileOutputStream(f);
            fo.write(buf);
            fo.flush();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (fo != null) try { fo.close(); } catch (Exception ignored) { }
        }
    }

    // ---- 字段访问（k 是字节偏移，与旧代码的 progByte(i, k) 保持一致）----

    public static int getByte(byte[] p, int i, int k) {
        return p[i * PER + k] & 0xFF;
    }

    public static void setByte(byte[] p, int i, int k, int v) {
        p[i * PER + k] = (byte) v;
    }

    public static int getShort(byte[] p, int i, int k) {
        return ((p[i * PER + k] & 0xFF) << 8) | (p[i * PER + k + 1] & 0xFF);
    }

    public static void setShort(byte[] p, int i, int k, int v) {
        p[i * PER + k] = (byte) ((v >> 8) & 0xFF);
        p[i * PER + k + 1] = (byte) (v & 0xFF);
    }

    // ---- 语义字段 ----

    public static int interval(byte[] p, int i) { return getShort(p, i, OFF_INTERVAL); }
    public static int due(byte[] p, int i) { return getShort(p, i, OFF_DUE); }
    public static int reps(byte[] p, int i) { return getByte(p, i, OFF_REPS); }
    public static int lapse(byte[] p, int i) { return getByte(p, i, OFF_LAPSE); }

    public static void setInterval(byte[] p, int i, int v) { setShort(p, i, OFF_INTERVAL, v); }
    public static void setDue(byte[] p, int i, int v) { setShort(p, i, OFF_DUE, v); }
    public static void setReps(byte[] p, int i, int v) { setByte(p, i, OFF_REPS, v); }
    public static void setLapse(byte[] p, int i, int v) { setByte(p, i, OFF_LAPSE, v); }

    /** 背过至少一次：间隔 > 0 或复习次数 > 0。 */
    public static boolean started(byte[] p, int i) {
        if (p == null) return false;
        return interval(p, i) > 0 || reps(p, i) > 0;
    }

    // ---- 统计 ----

    /** 已学词数。 */
    public static int learnedCount(byte[] p, int words) {
        if (p == null) return 0;
        int c = 0;
        for (int i = 0; i < words; i++) if (started(p, i)) c++;
        return c;
    }

    /** 到 day 那天为止要复习的词数（只算学过的）。 */
    public static int dueCount(byte[] p, int words, int day) {
        return dueCount(p, words, day, new java.util.BitSet());
    }
    static int dueCount(byte[] p, int words, int day, java.util.BitSet skipped) {
        if (p == null) return 0;
        int c = 0;
        for (int i = 0; i < words; i++) {
            if (skipped.get(i) || !started(p, i)) continue;
            if (due(p, i) <= day) c++;
        }
        return c;
    }

    /** 还没学过的新词数。 */
    public static int freshCount(byte[] p, int words) {
        return freshCount(p, words, new java.util.BitSet());
    }
    static int freshCount(byte[] p, int words, java.util.BitSet skipped) {
        int c = 0;
        for (int i = 0; i < words; i++) if (!skipped.get(i) && (p == null || !started(p, i))) c++;
        return c;
    }

    /** {已掌握, 学习中, 未学}。掌握 = 间隔满 21 天（连对到 30 天档，即连着记住 6 次）。 */
    public static int[] stats(byte[] p, int words) {
        if (p == null) return new int[]{0, 0, words};
        int learned = 0, mastered = 0;
        for (int i = 0; i < words; i++) {
            if (!started(p, i)) continue;
            learned++;
            if (interval(p, i) >= 21) mastered++;
        }
        return new int[]{mastered, learned - mastered, words - learned};
    }

    /**
     * 索引与进度是否可用。**调用方要判断「这本书背完了没」之前必须先过这一关。**
     *
     * 踩过的坑：stats(null, 0) 返回 {0,0,0}，未学数是 0；设置页拿 [2] 判「<=0 就是背完了」，
     * 于是「还没加载」被读成「已经背完了」（2026-12-20 用户截图）。
     * 判断条件收在这里，别再让各页面自己拼。
     *
     * @param ready   MainActivity.wordIdxReady
     * @param hasProg 进度是否已分配（wProg != null）
     * @param words   已加载的词数（wWords.size()）
     * @param bookOk  内存里这份数据是不是当前那本书的（wIdxBookId 与 curBook.id 一致）
     */
    public static boolean statsUsable(boolean ready, boolean hasProg, int words, boolean bookOk) {
        return ready && hasProg && words > 0 && bookOk;
    }

    /**
     * 「记住了」：新词第一次就点「认识」、当天没点过模糊 / 不认识，由 MainActivity 写第 0 字节。
     * 之后复习时点「模糊 / 不认识」会清掉。已掌握（间隔 >= 21 天）是另一回事，别混。
     */
    public static boolean known(byte[] p, int id) {
        if (p == null) return false;
        int o = id * PER;
        return o + 1 <= p.length && p[o] != 0;
    }

    public static void setKnown(byte[] p, int id, boolean v) {
        if (p == null) return;
        int o = id * PER;
        if (o + 1 <= p.length) p[o] = (byte) (v ? 1 : 0);
    }

    /** 已学、记住了但还没到「已掌握」的词数（和已掌握不重叠，主页分开显示）。 */
    public static int knownCount(byte[] p, int words) {
        if (p == null) return 0;
        int c = 0;
        for (int i = 0; i < words; i++) {
            if (!started(p, i)) continue;
            if (interval(p, i) >= 21) continue;
            if (p[i * PER] != 0) c++;
        }
        return c;
    }

    /**
     * 把 src 里「更推进」的词合并进 dst（原地改 dst）。
     *
     * 用在哪：「只复习」不会增加已学词数，但会把复习词的间隔/到期日往后推。
     * 两台设备 learned 数一样时，单看数量分不出谁新，只能逐词比进度；
     * 间隔更大 / 到期更晚 / 连续记住次数更多的那个版本胜出。
     *
     * @return dst 是否被改动过
     */
    public static boolean mergeInto(byte[] dst, byte[] src) {
        if (dst == null || src == null) return false;
        int n = Math.min(dst.length, src.length) / PER;
        boolean changed = false;
        for (int i = 0; i < n; i++) {
            int off = i * PER;
            if (moreAdvanced(src, i, dst, i)) {
                // 整词跟随更推进的 src；「记住过」一边没学就取学过的、两边都学取 AND；
                // 遗忘次数取更大的（别把「忘过」洗掉）；学习时长也取更大的。
                boolean aStarted = started(dst, i), bStarted = started(src, i);
                byte known = (byte) ((aStarted && bStarted)
                        ? (dst[off] & src[off]) : (dst[off] | src[off]));
                int lap = Math.max(lapse(dst, i), lapse(src, i));
                int sec = Math.max(getByte(dst, i, 7), getByte(src, i, 7));
                System.arraycopy(src, off, dst, off, PER);
                dst[off] = known;
                setLapse(dst, i, lap);
                setByte(dst, i, 7, sec);
                changed = true;
            } else {
                // 并列或 dst 更推进：known 按同样规则合并，禁止「一边记住」把忘过的词复活
                boolean aStarted = started(dst, i), bStarted = started(src, i);
                byte known = (byte) ((aStarted && bStarted)
                        ? (dst[off] & src[off]) : (dst[off] | src[off]));
                if (dst[off] != known) { dst[off] = known; changed = true; }
                // 忘过几次是累计事实，谁更推进都取大的；否则「这台忘了两次」会被
                // 「那台没忘」的旧记录洗掉，错词本里就少一个词
                if (lapse(src, i) > lapse(dst, i)) {
                    setLapse(dst, i, lapse(src, i));
                    changed = true;
                }
                int sec = Math.max(getByte(dst, i, 7), getByte(src, i, 7));
                if (sec != getByte(dst, i, 7)) { setByte(dst, i, 7, sec); changed = true; }
            }
        }
        return changed;
    }

    /** 本地日号，口径与 MainActivity.todayDay() / WordCloud.localDay() 一致。 */
    private static int localDay() {
        long now = System.currentTimeMillis();
        return (int) ((now + java.util.TimeZone.getDefault().getOffset(now)) / 86400000L);
    }

    /** a 的第 i 个词是否比 b 的第 j 个词更推进。 */
    private static boolean moreAdvanced(byte[] a, int i, byte[] b, int j) {
        int today = localDay();
        int adue = due(a, i);
        // 今天/明天就到期、且忘过更多次：这是最近一次「复习时忘了」的结果（间隔被打回 1），
        // 不能被另一台设备更早的大间隔盖掉。长期过期未复习的旧数据不适用。
        if (adue >= today && adue <= today + 1 && lapse(a, i) > lapse(b, j)) return true;
        // 反过来：对方是「今天刚复习忘了」的，这边的旧大间隔也不能盖它
        int bdue = due(b, j);
        if (bdue >= today && bdue <= today + 1 && lapse(b, j) > lapse(a, i)) return false;
        int ai = interval(a, i), bi = interval(b, j);
        if (ai != bi) return ai > bi;
        int bd = due(b, j);
        if (adue != bd) return adue > bd;
        int ar = reps(a, i), br = reps(b, j);
        if (ar != br) return ar > br;
        // 都相同时少忘一次算更稳住（lapse 小）
        return lapse(a, i) < lapse(b, j);
    }

    /** 一个 .prog 文件里学过的词数（按文件长度推词数）。读不到返回 0。 */
    public static int learnedInFile(java.io.File f) {
        if (f == null || !f.isFile()) return 0;
        int n = (int) (f.length() / PER);
        if (n <= 0) return 0;
        byte[] d = new byte[n * PER];
        if (!load(f, d)) return 0;
        return learnedCount(d, n);
    }
}
