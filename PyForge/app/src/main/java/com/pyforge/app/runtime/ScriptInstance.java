package com.pyforge.app.runtime;

import com.pyforge.app.core.ProcessRunner;
import com.pyforge.app.core.RestartPolicy;
import com.pyforge.app.core.RingLog;

import java.io.File;
import java.util.UUID;

/** One card on the dashboard. State is changed on the main thread only. */
public final class ScriptInstance {
    public enum State { STOPPED, STARTING, RUNNING, STOPPING, RESTARTING, CRASHED }

    public final String id;
    public final File script;
    public final RingLog log = new RingLog();
    final RestartPolicy restartPolicy = new RestartPolicy();

    boolean autoRestart;
    boolean shouldRun;
    State state = State.STOPPED;
    ProcessRunner runner;
    int pid = -1;
    int exitCode;
    long startedAt;
    int generation;
    volatile int candidatePort = -1;
    volatile int port = -1;

    ScriptInstance(String id, File script) {
        this.id = id == null ? UUID.randomUUID().toString() : id;
        this.script = script;
    }

    public String name() {
        File parent = script.getParentFile();
        return parent == null ? script.getName() : parent.getName() + "/" + script.getName();
    }

    public State state() { return state; }

    public boolean autoRestart() { return autoRestart; }

    public int pid() { return pid; }

    public int exitCode() { return exitCode; }

    public int port() { return port; }

    public boolean isActive() {
        return state != State.STOPPED && state != State.CRASHED;
    }

    public long uptimeMs() {
        return state == State.RUNNING || state == State.STOPPING
                ? android.os.SystemClock.elapsedRealtime() - startedAt : 0;
    }

    public void write(String text) {
        if (runner != null && runner.isAlive()) {
            log.add("» " + text);
            runner.write(text);
        }
    }
}
