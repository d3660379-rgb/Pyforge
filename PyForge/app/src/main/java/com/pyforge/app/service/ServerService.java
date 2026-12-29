package com.pyforge.app.service;

import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.pyforge.app.App;
import com.pyforge.app.Prefs;
import com.pyforge.app.runtime.ProcessManager;

/** Keeps the process, CPU and Wi-Fi alive while "Server 24/7" is on. */
public final class ServerService extends Service implements ProcessManager.Listener {
    public static final String ACTION_STOP = "com.pyforge.app.STOP_SERVER";
    private static volatile boolean running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private boolean closing;

    public static boolean isRunning() { return running; }

    public static void start(Context context) {
        ContextCompat.startForegroundService(context, new Intent(context, ServerService.class));
    }

    /** Turns server mode off after the running scripts have exited. */
    public static void shutdownWhenIdle(Context context) {
        if (!running) return;
        context.startService(new Intent(context, ServerService.class).setAction(ACTION_STOP));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onCreate() {
        super.onCreate();
        running = true;
        wakeLock = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PyForge:server");
        wakeLock.setReferenceCounted(false);
        WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        // Deprecated on Android 14+, where the system treats it as low-latency mode.
        wifiLock = wifi.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "PyForge:wifi");
        wifiLock.setReferenceCounted(false);
        App.get(this).processes().addListener(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int type = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        ProcessManager processes = App.get(this).processes();
        ServiceCompat.startForeground(this, Notifications.SERVER_ID,
                Notifications.server(this, processes.activeCount()), type);
        Prefs prefs = new Prefs(this);
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            prefs.setServerMode(false);
            closing = true;
            processes.stopAll();
            finishWhenIdle(0);
            return START_NOT_STICKY;
        }
        if (!prefs.serverMode()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        closing = false;
        if (!wakeLock.isHeld()) wakeLock.acquire();
        if (!wifiLock.isHeld()) wifiLock.acquire();
        // A null intent means Android restarted a killed service.
        if (intent == null) processes.restore();
        return START_STICKY;
    }

    private void finishWhenIdle(int attempt) {
        if (!closing) return;
        if (App.get(this).processes().activeCount() > 0 && attempt < 50) {
            handler.postDelayed(() -> finishWhenIdle(attempt + 1), 200);
        } else {
            stopSelf();
        }
    }

    @Override
    public void onProcessesChanged() {
        getSystemService(NotificationManager.class).notify(Notifications.SERVER_ID,
                Notifications.server(this, App.get(this).processes().activeCount()));
    }

    @Override
    public void onDestroy() {
        running = false;
        closing = false;
        handler.removeCallbacksAndMessages(null);
        App.get(this).processes().removeListener(this);
        if (wakeLock.isHeld()) wakeLock.release();
        if (wifiLock.isHeld()) wifiLock.release();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
