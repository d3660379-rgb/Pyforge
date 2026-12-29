package com.pyforge.app.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** One child process: merged output into a RingLog, stdin, graceful stop. */
public final class ProcessRunner {
    public static final int SIGINT = 2;
    public static final int SIGTERM = 15;

    public interface Signaller { void send(Process process, int signal); }

    public interface Listener {
        void onLine(String line);
        void onExit(int code);
    }

    private final Process process;
    private final Signaller signaller;
    private volatile boolean exited;

    public ProcessRunner(List<String> argv, File dir, Map<String, String> env, final RingLog log,
                         final Listener listener, Signaller signaller) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(argv).directory(dir).redirectErrorStream(true);
        builder.environment().putAll(env);
        this.signaller = signaller;
        this.process = builder.start();
        final Thread reader = new Thread(() -> pump(log, listener), "pf-reader");
        reader.setDaemon(true);
        reader.start();
        Thread waiter = new Thread(() -> {
            int code = -1;
            try {
                code = process.waitFor();
                // A grandchild may keep the pipe open, so do not wait for EOF forever.
                reader.join(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exited = true;
            listener.onExit(code);
        }, "pf-waiter");
        waiter.setDaemon(true);
        waiter.start();
    }

    private void pump(RingLog log, Listener listener) {
        StringBuilder line = new StringBuilder();
        boolean carriage = false;
        char[] chunk = new char[4096];
        try (Reader in = new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)) {
            int n;
            while ((n = in.read(chunk)) != -1) {
                for (int i = 0; i < n; i++) {
                    char c = chunk[i];
                    if (c == '\n') {
                        emit(log, listener, line);
                        carriage = false;
                    } else if (c == '\r') {
                        carriage = true;
                    } else {
                        // A lone CR redraws the line (progress bars).
                        if (carriage) line.setLength(0);
                        carriage = false;
                        line.append(c);
                        if (line.length() >= 4000) emit(log, listener, line);
                    }
                }
                if (line.length() > 0 && !in.ready()) log.setPartial(Ansi.strip(line.toString()));
            }
        } catch (IOException ignored) {
            // The stream closes when the process is destroyed.
        }
        if (line.length() > 0) emit(log, listener, line);
    }

    private void emit(RingLog log, Listener listener, StringBuilder line) {
        String text = Ansi.strip(line.toString());
        line.setLength(0);
        log.add(text);
        listener.onLine(text);
    }

    public Process process() { return process; }

    public boolean isAlive() { return !exited; }

    public void write(String text) {
        final byte[] bytes = (text + "\n").getBytes(StandardCharsets.UTF_8);
        new Thread(() -> {
            try {
                OutputStream out = process.getOutputStream();
                synchronized (out) {
                    out.write(bytes);
                    out.flush();
                }
            } catch (IOException ignored) {
                // Process already gone.
            }
        }).start();
    }

    public void interrupt() { if (!exited) signaller.send(process, SIGINT); }

    /** SIGINT, then SIGTERM, then SIGKILL, giving the script time to close its databases. */
    public void stop() {
        if (exited) return;
        Thread stopper = new Thread(() -> {
            try {
                signaller.send(process, SIGINT);
                if (process.waitFor(4, TimeUnit.SECONDS)) return;
                signaller.send(process, SIGTERM);
                if (process.waitFor(3, TimeUnit.SECONDS)) return;
                process.destroyForcibly();
            } catch (InterruptedException e) {
                process.destroyForcibly();
            }
        }, "pf-stopper");
        stopper.start();
    }
}
