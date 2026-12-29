package com.pyforge.app.runtime;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.pyforge.app.Prefs;
import com.pyforge.app.core.PortDetector;
import com.pyforge.app.core.ProcessRunner;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

/** Runs any number of independent Python processes. Call from the main thread. */
public final class ProcessManager {
    public interface Listener { void onProcessesChanged(); }

    private final Prefs prefs;
    private final PythonRuntime runtime;
    private final BooleanSupplier batteryCritical;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService prober = Executors.newSingleThreadExecutor();
    private final List<ScriptInstance> instances = new ArrayList<>();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private boolean probing;
    private final Terminal terminal;

    public ProcessManager(Context context, PythonRuntime runtime, BooleanSupplier batteryCritical) {
        this.prefs = new Prefs(context);
        this.runtime = runtime;
        this.batteryCritical = batteryCritical;
        this.terminal = new Terminal(runtime, batteryCritical, this::changed);
        load();
    }

    public Terminal terminal() { return terminal; }

    public List<ScriptInstance> instances() { return instances; }

    public int activeCount() {
        int count = 0;
        for (ScriptInstance i : instances) if (i.isActive()) count++;
        if (terminal.isBusy()) count++;
        return count;
    }

    public ScriptInstance find(String id) {
        for (ScriptInstance i : instances) if (i.id.equals(id)) return i;
        return null;
    }

    public void addListener(Listener l) { listeners.add(l); }

    public void removeListener(Listener l) { listeners.remove(l); }

    /** Adds a card for the script (or reuses it) and starts it. */
    public ScriptInstance run(File script) {
        for (ScriptInstance i : instances) {
            if (i.script.equals(script)) {
                // Run from the editor must pick up the saved changes.
                if (i.isActive()) restart(i);
                else start(i);
                return i;
            }
        }
        ScriptInstance instance = new ScriptInstance(null, script);
        instances.add(instance);
        start(instance);
        return instance;
    }

    public void start(ScriptInstance s) {
        if (s.state == ScriptInstance.State.RUNNING || s.state == ScriptInstance.State.STARTING
                || s.state == ScriptInstance.State.STOPPING) return;
        if (batteryCritical.getAsBoolean()) {
            s.log.add("[PyForge] Battery Guard: battery below 5%, connect a charger");
            changed();
            return;
        }
        s.shouldRun = true;
        s.state = ScriptInstance.State.STARTING;
        s.port = -1;
        s.candidatePort = -1;
        final int generation = ++s.generation;
        changed();
        worker.execute(() -> {
            try {
                runtime.ensureInstalled();
                main.post(() -> launch(s, generation));
            } catch (IOException e) {
                main.post(() -> fail(s, generation, e));
            }
        });
    }

    private void launch(ScriptInstance s, int generation) {
        if (s.generation != generation || s.state != ScriptInstance.State.STARTING) return;
        try {
            if (!s.script.isFile()) throw new IOException("Script not found: " + s.script);
            s.runner = new ProcessRunner(
                    Arrays.asList(runtime.executable(), "-u", s.script.getAbsolutePath()),
                    s.script.getParentFile(), runtime.environment(), s.log,
                    new ProcessRunner.Listener() {
                        @Override public void onLine(String line) {
                            int port = PortDetector.detect(line);
                            if (port > 0 && s.generation == generation) s.candidatePort = port;
                        }

                        @Override public void onExit(int code) {
                            main.post(() -> exited(s, generation, code));
                        }
                    }, new AndroidSignaller());
            s.pid = AndroidSignaller.pid(s.runner.process());
            s.startedAt = SystemClock.elapsedRealtime();
            s.state = ScriptInstance.State.RUNNING;
            s.log.add("[PyForge] started, PID " + s.pid);
            changed();
            probe();
        } catch (IOException e) {
            fail(s, generation, e);
        }
    }

    private void fail(ScriptInstance s, int generation, IOException e) {
        if (s.generation != generation) return;
        s.log.add("[PyForge] " + e.getMessage());
        s.state = ScriptInstance.State.CRASHED;
        s.shouldRun = false;
        changed();
    }

    private void exited(ScriptInstance s, int generation, int code) {
        if (s.generation != generation) return;
        long uptime = SystemClock.elapsedRealtime() - s.startedAt;
        boolean requested = s.state == ScriptInstance.State.STOPPING;
        s.runner = null;
        s.pid = -1;
        s.port = -1;
        s.exitCode = code;
        s.log.add("[PyForge] exit code " + code);
        if (!requested && code != 0 && s.autoRestart && s.shouldRun && !batteryCritical.getAsBoolean()) {
            long delay = s.restartPolicy.nextDelayMs(uptime);
            s.state = ScriptInstance.State.RESTARTING;
            s.log.add("[PyForge] auto-restart in " + delay / 1000 + " s");
            main.postDelayed(() -> {
                if (s.generation == generation && s.state == ScriptInstance.State.RESTARTING) {
                    s.state = ScriptInstance.State.STOPPED;
                    start(s);
                }
            }, delay);
        } else {
            s.state = requested || code == 0 ? ScriptInstance.State.STOPPED : ScriptInstance.State.CRASHED;
            s.shouldRun = false;
        }
        changed();
    }

    public void stop(ScriptInstance s) {
        s.shouldRun = false;
        s.restartPolicy.reset();
        if (s.runner != null && s.runner.isAlive()) {
            s.state = ScriptInstance.State.STOPPING;
            s.runner.stop();
        } else {
            s.generation++;
            s.state = ScriptInstance.State.STOPPED;
        }
        changed();
    }

    public void restart(ScriptInstance s) {
        stop(s);
        startWhenStopped(s, s.generation, 0);
    }

    private void startWhenStopped(ScriptInstance s, int generation, int attempt) {
        if (s.generation != generation || attempt > 50) return;
        if (s.state == ScriptInstance.State.STOPPING) {
            main.postDelayed(() -> startWhenStopped(s, generation, attempt + 1), 200);
        } else {
            start(s);
        }
    }

    public void stopAll() {
        terminal.stop();
        for (ScriptInstance s : instances) if (s.isActive()) stop(s);
    }

    public void remove(ScriptInstance s) {
        stop(s);
        instances.remove(s);
        changed();
    }

    public void setAutoRestart(ScriptInstance s, boolean on) {
        if (s.autoRestart == on) return;
        s.autoRestart = on;
        changed();
    }

    /** Restores scripts that were running when Android killed the app. */
    public void restore() {
        for (ScriptInstance s : instances) if (s.shouldRun && !s.isActive()) start(s);
    }

    /** A port counts only once something really accepts connections on it. */
    private void probe() {
        if (probing) return;
        probing = true;
        main.postDelayed(new Runnable() {
            @Override public void run() {
                boolean running = false;
                for (ScriptInstance s : instances) {
                    if (s.state != ScriptInstance.State.RUNNING) continue;
                    running = true;
                    final int candidate = s.candidatePort;
                    final int generation = s.generation;
                    if (candidate > 0 && candidate != s.port) {
                        prober.execute(() -> {
                            if (accepts(candidate)) main.post(() -> {
                                if (s.generation == generation && s.state == ScriptInstance.State.RUNNING) {
                                    s.port = candidate;
                                    changed();
                                }
                            });
                        });
                    }
                }
                if (running) main.postDelayed(this, 1000);
                else probing = false;
            }
        }, 500);
    }

    private static boolean accepts(int port) {
        for (String host : new String[]{"127.0.0.1", "::1"}) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), 300);
                return true;
            } catch (IOException ignored) {
                // Try the next address family.
            }
        }
        return false;
    }

    private void changed() {
        save();
        for (Listener l : listeners) l.onProcessesChanged();
    }

    private void save() {
        JSONArray array = new JSONArray();
        try {
            for (ScriptInstance s : instances) {
                array.put(new JSONObject().put("id", s.id).put("path", s.script.getAbsolutePath())
                        .put("auto", s.autoRestart).put("run", s.shouldRun));
            }
        } catch (JSONException e) {
            return;
        }
        prefs.setInstances(array.toString());
    }

    private void load() {
        try {
            JSONArray array = new JSONArray(prefs.instances());
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                ScriptInstance s = new ScriptInstance(o.getString("id"), new File(o.getString("path")));
                s.autoRestart = o.optBoolean("auto");
                s.shouldRun = o.optBoolean("run");
                instances.add(s);
            }
        } catch (JSONException ignored) {
            // Corrupt preferences: start with an empty list.
        }
    }
}
