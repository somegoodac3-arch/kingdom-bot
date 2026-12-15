package com.kingdombot.tablet;

import android.app.BroadcastReceiver;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ShieldAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel channel=new NotificationChannel("shield_alerts","Shield reminders",NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
        android.app.Notification.Builder builder=Build.VERSION.SDK_INT>=26
            ? new android.app.Notification.Builder(context,"shield_alerts")
            : new android.app.Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Lords Mobile shield reminder")
            .setContentText("Your shield expiry reminder is due. Check your game now.")
            .setAutoCancel(true);
        manager.notify(7001,builder.build());
    }
}