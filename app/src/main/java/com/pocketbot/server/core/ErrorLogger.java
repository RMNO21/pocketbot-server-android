package com.pocketbot.server.core;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public class ErrorLogger {
    private static final long ONE_HOUR_MS = 60L * 60L * 1000L;
    private static final int MAX_ENTRIES = 300;
    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();

    public static class Entry {
        public final long timestampMs;
        public final String tag;
        public final String message;

        Entry(long timestampMs, String tag, String message) {
            this.timestampMs = timestampMs;
            this.tag = tag == null ? "APP" : tag;
            this.message = message == null ? "" : message;
        }
    }

    public static synchronized void log(String tag, String message) {
        long now = System.currentTimeMillis();
        pruneLocked(now);
        ENTRIES.addLast(new Entry(now, tag, message));
        while (ENTRIES.size() > MAX_ENTRIES) {
            ENTRIES.removeFirst();
        }
    }

    public static synchronized void log(String tag, Throwable t) {
        if (t == null) return;
        String msg = t.getClass().getSimpleName() + ": " + (t.getMessage() == null ? "(no message)" : t.getMessage());
        log(tag, msg);
    }

    public static synchronized int countLastHour() {
        pruneLocked(System.currentTimeMillis());
        return ENTRIES.size();
    }

    public static synchronized String getLastHourReport() {
        long now = System.currentTimeMillis();
        pruneLocked(now);
        if (ENTRIES.isEmpty()) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append("=== PocketBot Errors (").append(ENTRIES.size()).append(") ===\n");
        List<Entry> copy = new ArrayList<>(ENTRIES);
        for (Entry e : copy) {
            sb.append("[").append(sdf.format(new Date(e.timestampMs))).append("] ")
              .append("[").append(e.tag).append("] ")
              .append(e.message).append("\n");
        }
        return sb.toString();
    }

    private static void pruneLocked(long now) {
        long cutoff = now - ONE_HOUR_MS;
        while (!ENTRIES.isEmpty() && ENTRIES.peekFirst().timestampMs < cutoff) {
            ENTRIES.removeFirst();
        }
    }
}
