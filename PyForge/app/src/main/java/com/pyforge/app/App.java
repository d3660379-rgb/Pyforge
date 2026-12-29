package com.pyforge.app;

import android.app.Application;
import android.content.Context;

import com.pyforge.app.billing.FeatureFlags;
import com.pyforge.app.billing.SubscriptionManager;
import com.pyforge.app.runtime.ProcessManager;
import com.pyforge.app.runtime.PythonRuntime;
import com.pyforge.app.service.BatteryGuard;
import com.pyforge.app.service.Notifications;

public final class App extends Application {
    private PythonRuntime runtime;
    private ProcessManager processes;
    private BatteryGuard guard;
    private FeatureFlags features;

    public static App get(Context context) { return (App) context.getApplicationContext(); }

    @Override
    public void onCreate() {
        super.onCreate();
        Notifications.createChannels(this);
        features = new FeatureFlags(new SubscriptionManager(this));
        runtime = new PythonRuntime(this);
        guard = new BatteryGuard();
        processes = new ProcessManager(this, runtime, guard::isCritical);
        guard.register(this);
    }

    public PythonRuntime runtime() { return runtime; }

    public ProcessManager processes() { return processes; }

    public BatteryGuard guard() { return guard; }

    public FeatureFlags features() { return features; }
}
