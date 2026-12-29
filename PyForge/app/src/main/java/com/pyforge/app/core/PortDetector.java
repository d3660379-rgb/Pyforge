package com.pyforge.app.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the local port a server announces in its log line. */
public final class PortDetector {
    private static final Pattern ADDRESS = Pattern.compile(
            "(?:localhost|127\\.0\\.0\\.1|0\\.0\\.0\\.0|\\[::1?\\]):(\\d{2,5})(?!\\d)");
    private static final Pattern SERVING = Pattern.compile(
            "(?i)(?:serving|listening|running|started)\\b.*?\\bport[ =:]+(\\d{2,5})(?!\\d)");
    private static final Pattern BARE = Pattern.compile(
            "(?i)(?:serving|listening|running)\\b.*?(?:on|at)\\s+:(\\d{2,5})(?!\\d)");

    private PortDetector() { }

    /** @return the port, or -1 when the line announces none. */
    public static int detect(String line) {
        String clean = Ansi.strip(line);
        for (Pattern p : new Pattern[]{ADDRESS, SERVING, BARE}) {
            Matcher m = p.matcher(clean);
            if (m.find()) {
                int port = Integer.parseInt(m.group(1));
                if (port > 0 && port <= 65535) return port;
            }
        }
        return -1;
    }
}
