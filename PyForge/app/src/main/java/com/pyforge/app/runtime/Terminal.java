package com.pyforge.app.runtime;

import android.os.Handler;
import android.os.Looper;

import com.pyforge.app.core.CommandLine;
import com.pyforge.app.core.ProcessRunner;
import com.pyforge.app.core.RingLog;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

/** One interactive session: a command at a time, further input goes to its stdin. */
public final class Terminal {
    public final RingLog log = new RingLog(1000);
    private final PythonRuntime runtime;
    private final BooleanSupplier batteryCritical;
    private final Runnable onStateChanged;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ProcessRunner runner;
    private boolean starting;
    private int generation;
    private File cwd;
    private String command = "";
    private long startedAt;

    Terminal(PythonRuntime runtime, BooleanSupplier batteryCritical, Runnable onStateChanged) {
        this.runtime = runtime;
        this.batteryCritical = batteryCritical;
        this.onStateChanged = onStateChanged;
        this.cwd = runtime.projectsDir();
    }

    public boolean isBusy() { return starting || runner != null; }

    public File cwd() { return cwd; }

    public String command() { return command; }

    public long busySeconds() { return (android.os.SystemClock.elapsedRealtime() - startedAt) / 1000; }

    public void submit(String input) {
        if (runner != null) {
            log.add("» " + input);
            runner.write(input);
            return;
        }
        String line = input.trim();
        if (line.isEmpty() || starting) return;
        log.add("$ " + line);
        List<String> words = CommandLine.split(line);
        if (words.isEmpty()) return;
        if (words.get(0).equals("clear")) {
            log.clear();
        } else if (words.get(0).equals("cd")) {
            changeDirectory(words.size() > 1 ? words.get(1) : null);
        } else if (batteryCritical.getAsBoolean()) {
            log.add("[PyForge] Battery Guard: battery below 5%");
        } else {
            launch(line);
        }
    }

    private void changeDirectory(String target) {
        File next = target == null ? runtime.projectsDir()
                : target.startsWith("/") ? new File(target) : new File(cwd, target);
        try {
            next = next.getCanonicalFile();
        } catch (IOException e) {
            log.add("cd: " + e.getMessage());
            return;
        }
        if (next.isDirectory()) cwd = next;
        else log.add("cd: no such directory: " + target);
    }

    private void launch(String line) {
        starting = true;
        command = line;
        startedAt = android.os.SystemClock.elapsedRealtime();
        final int current = ++generation;
        onStateChanged.run();
        worker.execute(() -> {
            try {
                runtime.ensureInstalled();
                main.post(() -> start(line, current));
            } catch (IOException e) {
                main.post(() -> {
                    log.add("[PyForge] " + e.getMessage());
                    starting = false;
                    onStateChanged.run();
                });
            }
        });
    }

    private void start(String line, int current) {
        if (current != generation) return;
        starting = false;
        try {
            runner = new ProcessRunner(CommandLine.resolve(line, runtime.executable()), cwd,
                    runtime.environment(), log, new ProcessRunner.Listener() {
                @Override public void onLine(String text) { }

                @Override public void onExit(int code) {
                    main.post(() -> {
                        if (current != generation) return;
                        if (code != 0) log.add("[exit " + code + "]");
                        runner = null;
                        onStateChanged.run();
                    });
                }
            }, new AndroidSignaller());
        } catch (IOException e) {
            log.add("[PyForge] " + e.getMessage());
        }
        onStateChanged.run();
    }

    /** Ctrl+C: interrupts the program and leaves it running if it handles the signal. */
    public void interrupt() {
        if (runner != null) runner.interrupt();
    }

    public void stop() {
        if (starting) {
            starting = false;
            generation++;
        } else if (runner != null) {
            runner.stop();
        }
    }
}
