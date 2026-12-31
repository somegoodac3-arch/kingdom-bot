package org.ev.os.manager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Restores Server Mode only when the user explicitly enabled it before reboot. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        boolean enabled = context.getSharedPreferences("ev_mode", Context.MODE_PRIVATE)
                .getBoolean("server_mode", false);
        if (!enabled) return;

        Intent service = new Intent(context, ModeService.class);
        service.setAction(ModeService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
        else context.startService(service);
    }
}
