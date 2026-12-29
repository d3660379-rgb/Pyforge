package com.pyforge.app.core;

import java.util.ArrayDeque;

/** Thread-safe ring buffer of output lines. */
public final class RingLog {
    public static final int DEFAULT_CAPACITY = 500;
    private static final int MAX_LINE = 2000;

    private final int capacity;
    private final ArrayDeque<String> lines = new ArrayDeque<>();
    private String partial = "";
    private long version;

    public RingLog() { this(DEFAULT_CAPACITY); }

    public RingLog(int capacity) { this.capacity = capacity; }

    public synchronized void add(String line) {
        lines.addLast(trim(line));
        while (lines.size() > capacity) lines.removeFirst();
        partial = "";
        version++;
    }

    /** Unterminated text such as an input() prompt. */
    public synchronized void setPartial(String text) {
        partial = trim(text);
        version++;
    }

    public synchronized void clear() {
        lines.clear();
        partial = "";
        version++;
    }

    public synchronized int size() { return lines.size(); }

    public synchronized long version() { return version; }

    public synchronized String text() { return tail(Integer.MAX_VALUE); }

    public synchronized String tail(int count) {
        StringBuilder out = new StringBuilder();
        int skip = Math.max(0, lines.size() - count);
        for (String line : lines) {
            if (skip > 0) { skip--; continue; }
            if (out.length() > 0) out.append('\n');
            out.append(line);
        }
        if (!partial.isEmpty()) {
            if (out.length() > 0) out.append('\n');
            out.append(partial);
        }
        return out.toString();
    }

    private static String trim(String s) {
        return s.length() > MAX_LINE ? s.substring(0, MAX_LINE) + "…" : s;
    }
}
