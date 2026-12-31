package org.ev.os.manager;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** E.V. OS dashboard entry point for the J2 alpha. */
public final class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout page;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ev_mode", MODE_PRIVATE);
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null) render();
    }

    private void render() {
        boolean server = prefs.getBoolean("server_mode", false);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(24));
        root.setBackgroundColor(0xff0b1220);
        scroll.addView(root);

        TextView eyebrow = text("PERSONAL DEVICE SYSTEM", 11, 0xff7dd3fc, false);
        root.addView(eyebrow);
        TextView title = text("E.V. OS", 34, 0xfff8fafc, true);
        title.setPadding(0, dp(5), 0, 0);
        root.addView(title);
        TextView subtitle = text("Galaxy J2  •  Local-first assistant", 14, 0xff9fb0c5, false);
        subtitle.setPadding(0, dp(3), 0, dp(20));
        root.addView(subtitle);

        LinearLayout modeCard = card();
        TextView modeTitle = text(server ? "SERVER MODE ACTIVE" : "NORMAL MODE", 20,
                server ? 0xff6ee7b7 : 0xff93c5fd, true);
        modeCard.addView(modeTitle);
        TextView modeInfo = text(server
                ? "The E.V. background service is running. Network control stays locked until secure pairing is implemented."
                : "Your phone is in regular Android mode. E.V. background services are stopped.",
                14, 0xffd2dbea, false);
        modeInfo.setPadding(0, dp(8), 0, dp(12));
        modeCard.addView(modeInfo);
        Button toggle = button(server ? "Switch to Normal Mode" : "Enable E.V. Server Mode");
        toggle.setOnClickListener(v -> setMode(!prefs.getBoolean("server_mode", false)));
        modeCard.addView(toggle, matchWrap());
        root.addView(modeCard);

        TextView section = text("DEVICE OVERVIEW", 13, 0xff93c5fd, true);
        section.setPadding(0, dp(22), 0, dp(10));
        root.addView(section);
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statCard("BATTERY", batteryText()), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(statCard("STORAGE", storageText()), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(stats);

        TextView actions = text("QUICK ACTIONS", 13, 0xff93c5fd, true);
        actions.setPadding(0, dp(22), 0, dp(10));
        root.addView(actions);
        Button apps = button("Open installed apps");
        apps.setOnClickListener(v -> startActivity(new Intent(this, EVHomeActivity.class)));
        root.addView(apps, matchWrap());
        Button settings = button("Android Settings");
        settings.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (Exception ignored) { }
        });
        root.addView(settings, matchWrap());
        Button refresh = button("Refresh device status");
        refresh.setOnClickListener(v -> render());
        root.addView(refresh, matchWrap());

        TextView footer = text("E.V. alpha • J2 / j2lte\nRemote access is disabled. This dashboard does not yet replace Android SystemUI or Settings.",
                12, 0xff8292a8, false);
        footer.setPadding(0, dp(24), 0, dp(8));
        root.addView(footer);
        setContentView(scroll);
    }

    private LinearLayout statCard(String label, String value) {
        LinearLayout card = card();
        TextView heading = text(label, 11, 0xff9fb0c5, true);
        TextView data = text(value, 18, 0xfff8fafc, true);
        data.setPadding(0, dp(7), 0, 0);
        card.addView(heading);
        card.addView(data);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(4), 0, dp(4), 0);
        card.setLayoutParams(lp);
        return card;
    }

    private String batteryText() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) return "Unavailable";
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (level < 0 || scale <= 0) return "Unavailable";
        int percent = Math.round(level * 100f / scale);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        return percent + "%" + (charging ? " • Charging" : "");
    }

    private String storageText() {
        try {
            StatFs fs = new StatFs(new File(getFilesDir().getAbsolutePath()).getAbsolutePath());
            long free = fs.getAvailableBytes() / (1024L * 1024L);
            long total = fs.getTotalBytes() / (1024L * 1024L);
            return free + " MB free\n" + total + " MB total";
        } catch (Exception e) {
            return "Unavailable";
        }
    }

    private void setMode(boolean server) {
        prefs.edit().putBoolean("server_mode", server).apply();
        Intent service = new Intent(this, ModeService.class);
        service.setAction(server ? ModeService.ACTION_START : ModeService.ACTION_STOP);
        if (server && android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        render();
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        box.setBackgroundColor(0xff172338);
        return box;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        return b;
    }

    private LinearLayout.LayoutParams matchWrap() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(7);
        return lp;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}