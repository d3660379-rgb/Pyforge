package com.pyforge.app.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.pyforge.app.App;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;
import com.pyforge.app.billing.FeatureFlags;
import com.pyforge.app.service.ServerService;

final class ServerMode {
    private ServerMode() { }

    static void set(Activity activity, boolean on) {
        App app = App.get(activity);
        Prefs prefs = new Prefs(activity);
        if (!on) {
            // Turning the server off keeps scripts running; only the foreground service goes away.
            prefs.setServerMode(false);
            activity.stopService(new Intent(activity, ServerService.class));
            return;
        }
        if (!app.features().isEnabled(FeatureFlags.Feature.SERVER_24_7)) return;
        if (app.guard().isCritical()) {
            Toast.makeText(activity, R.string.guard_title, Toast.LENGTH_LONG).show();
            return;
        }
        prefs.setServerMode(true);
        requestNotifications(activity);
        ServerService.start(activity);
    }

    static void requestNotifications(Activity activity) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(activity,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    static boolean ignoresBatteryOptimizations(Activity activity) {
        return activity.getSystemService(PowerManager.class)
                .isIgnoringBatteryOptimizations(activity.getPackageName());
    }

    @SuppressLint("BatteryLife")
    static void requestIgnoreBatteryOptimizations(Activity activity) {
        try {
            activity.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + activity.getPackageName())));
        } catch (ActivityNotFoundException e) {
            activity.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }
}
