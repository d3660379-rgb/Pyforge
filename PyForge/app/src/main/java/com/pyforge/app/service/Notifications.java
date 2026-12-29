package com.pyforge.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.pyforge.app.LocaleHelper;
import com.pyforge.app.R;
import com.pyforge.app.ui.MainActivity;

public final class Notifications {
    static final int SERVER_ID = 1;
    private static final int GUARD_ID = 2;
    private static final String SERVER = "server";
    private static final String GUARD = "guard";

    private Notifications() { }

    public static void createChannels(Context context) {
        Context c = LocaleHelper.wrap(context);
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(SERVER,
                c.getString(R.string.channel_server), NotificationManager.IMPORTANCE_LOW));
        manager.createNotificationChannel(new NotificationChannel(GUARD,
                c.getString(R.string.channel_guard), NotificationManager.IMPORTANCE_HIGH));
    }

    private static NotificationCompat.Builder base(Context c, String channel) {
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(c, channel).setSmallIcon(R.drawable.ic_forge)
                .setColor(c.getColor(R.color.forge_orange)).setContentIntent(open);
    }

    static Notification server(Context context, int active) {
        Context c = LocaleHelper.wrap(context);
        PendingIntent stop = PendingIntent.getService(c, 1,
                new Intent(c, ServerService.class).setAction(ServerService.ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE);
        return base(c, SERVER).setContentTitle(c.getString(R.string.notification_server))
                .setContentText(c.getString(R.string.notification_active, active))
                .setOngoing(true).setOnlyAlertOnce(true)
                .addAction(0, c.getString(R.string.stop_all), stop).build();
    }

    static void guardTriggered(Context context) {
        Context c = LocaleHelper.wrap(context);
        c.getSystemService(NotificationManager.class).notify(GUARD_ID, base(c, GUARD)
                .setContentTitle(c.getString(R.string.guard_title))
                .setContentText(c.getString(R.string.guard_text))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(c.getString(R.string.guard_text)))
                .setAutoCancel(true).build());
    }
}
