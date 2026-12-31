package org.ev.os.manager;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public final class ModeService extends Service {
    public static final String ACTION_START = "org.ev.os.manager.START";
    public static final String ACTION_STOP = "org.ev.os.manager.STOP";
    private static final String CHANNEL = "ev_server_mode";

    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "E.V. Server Mode", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Persistent status for local E.V. services");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            getSharedPreferences("ev_mode", MODE_PRIVATE).edit().putBoolean("server_mode", false).apply();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        getSharedPreferences("ev_mode", MODE_PRIVATE).edit().putBoolean("server_mode", true).apply();
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setContentTitle("E.V. Server Mode active")
                .setContentText("Local services are running; remote control is not enabled.")
                .setOngoing(true)
                .build();
        startForeground(41, notification);
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
