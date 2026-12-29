package com.pyforge.app.runtime;

import android.app.ActivityManager;
import android.content.Context;
import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Android hides /proc/stat, so CPU is measured for PyForge's own processes. */
public final class ProcStats {
    private final Map<Integer, Long> lastTicks = new HashMap<>();
    private long lastTime;

    /** Percent of all cores used by the app and its scripts since the previous call. */
    public int cpuPercent(List<ScriptInstance> instances) {
        long now = SystemClock.elapsedRealtime();
        Map<Integer, Long> ticks = new HashMap<>();
        put(ticks, android.os.Process.myPid());
        for (ScriptInstance s : instances) if (s.pid() > 0) put(ticks, s.pid());
        long delta = 0;
        for (Map.Entry<Integer, Long> e : ticks.entrySet()) {
            Long previous = lastTicks.get(e.getKey());
            if (previous != null) delta += Math.max(0, e.getValue() - previous);
        }
        long elapsed = now - lastTime;
        lastTicks.clear();
        lastTicks.putAll(ticks);
        boolean first = lastTime == 0;
        lastTime = now;
        if (first || elapsed <= 0) return 0;
        long hz = Os.sysconf(OsConstants._SC_CLK_TCK);
        double percent = delta * 1000.0 / hz / elapsed * 100 / Runtime.getRuntime().availableProcessors();
        return (int) Math.min(100, Math.round(percent));
    }

    private static void put(Map<Integer, Long> ticks, int pid) {
        String line = firstLine("/proc/" + pid + "/stat");
        if (line == null) return;
        // Fields after the ")" of the command name: utime and stime are the 12th and 13th.
        String[] f = line.substring(line.lastIndexOf(')') + 2).split(" ");
        if (f.length > 12) ticks.put(pid, Long.parseLong(f[11]) + Long.parseLong(f[12]));
    }

    public static long rssMb(int pid) {
        try (BufferedReader in = new BufferedReader(new FileReader("/proc/" + pid + "/status"))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("VmRSS:")) return Long.parseLong(line.replaceAll("\\D", "")) / 1024;
            }
        } catch (IOException ignored) {
            // Process ended.
        }
        return 0;
    }

    /** @return {used MB, total MB} for the whole device. */
    public static long[] deviceMemoryMb(Context context) {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        context.getSystemService(ActivityManager.class).getMemoryInfo(info);
        return new long[]{(info.totalMem - info.availMem) >> 20, info.totalMem >> 20};
    }

    private static String firstLine(String path) {
        try (BufferedReader in = new BufferedReader(new FileReader(path))) {
            return in.readLine();
        } catch (IOException e) {
            return null;
        }
    }
}
