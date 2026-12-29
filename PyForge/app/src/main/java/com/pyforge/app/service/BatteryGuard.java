package com.pyforge.app.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import com.pyforge.app.App;
import com.pyforge.app.Prefs;
import com.pyforge.app.core.BatteryPolicy;

/** Registered for the whole life of the process, with or without the 24/7 service. */
public final class BatteryGuard extends BroadcastReceiver {
    private volatile boolean critical;
    private volatile int percent = -1;
    private boolean handled;

    public void register(Context context) {
        // ACTION_BATTERY_CHANGED is sticky: the current state arrives at once.
        Intent sticky = context.registerReceiver(this, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (sticky != null) {
            read(sticky);
            // Let the first delivery run the shutdown if the app starts below the threshold.
            handled = false;
        }
    }

    public boolean isCritical() { return critical; }

    public int percent() { return percent; }

    private void read(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        boolean plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        percent = level >= 0 && scale > 0 ? level * 100 / scale : -1;
        critical = BatteryPolicy.isCritical(level, scale, plugged);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        read(intent);
        // Act once per drop below the threshold; new starts are refused while critical.
        if (!critical) {
            handled = false;
            return;
        }
        if (handled) return;
        handled = true;
        App app = App.get(context);
        boolean serverOn = new Prefs(context).serverMode();
        if (app.processes().activeCount() == 0 && !serverOn) return;
        app.processes().stopAll();
        new Prefs(context).setServerMode(false);
        // The service stays up until scripts have closed, then stops itself and releases the locks.
        ServerService.shutdownWhenIdle(context);
        Notifications.guardTriggered(context);
    }
}
