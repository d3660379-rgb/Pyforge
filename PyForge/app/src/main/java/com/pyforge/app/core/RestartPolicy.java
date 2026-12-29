package com.pyforge.app.core;

/** Exponential back-off so a script that crashes at once does not spin the CPU. */
public final class RestartPolicy {
    private static final long STABLE_MS = 60_000;
    private static final long MAX_DELAY_MS = 30_000;
    private int failures;

    public long nextDelayMs(long uptimeMs) {
        if (uptimeMs >= STABLE_MS) failures = 0;
        long delay = Math.min(MAX_DELAY_MS, 1000L << Math.min(failures, 5));
        failures++;
        return delay;
    }

    public void reset() { failures = 0; }
}
