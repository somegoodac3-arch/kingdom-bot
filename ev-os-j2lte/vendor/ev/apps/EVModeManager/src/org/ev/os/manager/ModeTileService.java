package org.ev.os.manager;

import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings switch for fast, user-initiated E.V. mode changes. */
public final class ModeTileService extends TileService {
    @Override public void onStartListening() {
        super.onStartListening();
        refreshTile();
    }

    @Override public void onClick() {
        super.onClick();
        boolean enabled = getSharedPreferences("ev_mode", MODE_PRIVATE)
                .getBoolean("server_mode", false);
        boolean next = !enabled;
        getSharedPreferences("ev_mode", MODE_PRIVATE).edit()
                .putBoolean("server_mode", next).apply();

        Intent service = new Intent(this, ModeService.class);
        service.setAction(next ? ModeService.ACTION_START : ModeService.ACTION_STOP);
        if (next && Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        refreshTile();
    }

    private void refreshTile() {
        if (getQsTile() == null) return;
        boolean enabled = getSharedPreferences("ev_mode", MODE_PRIVATE)
                .getBoolean("server_mode", false);
        getQsTile().setState(enabled ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        getQsTile().setLabel(enabled ? "E.V. Server" : "E.V. Mode");
        getQsTile().updateTile();
    }
}
