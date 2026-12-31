package org.ev.os.manager;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Optional E.V. home surface: app launcher in Normal Mode, service dashboard in Server Mode. */
public final class EVHomeActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout content;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ev_mode", MODE_PRIVATE);
        renderHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null) renderHome();
    }

    private void renderHome() {
        boolean server = prefs.getBoolean("server_mode", false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(16));
        root.setBackgroundColor(0xff101827);

        TextView title = new TextView(this);
        title.setText(server ? "E.V. Server" : "E.V. Home");
        title.setTextColor(0xfff4f7fb);
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(server ? "Local assistant services" : "Your Android apps");
        subtitle.setTextColor(0xffaab8ca);
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(4), 0, dp(16));
        root.addView(subtitle);

        Button toggle = new Button(this);
        toggle.setAllCaps(false);
        toggle.setText(server ? "Switch to Normal Mode" : "Enable E.V. Server Mode");
        toggle.setOnClickListener(v -> setMode(!prefs.getBoolean("server_mode", false)));
        root.addView(toggle, new LinearLayout.LayoutParams(-1, dp(50)));

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(12), 0, dp(12));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        if (server) renderServerDashboard();
        else renderAppList();

        setContentView(root);
    }

    private void renderServerDashboard() {
        TextView status = new TextView(this);
        status.setText("SERVER MODE ACTIVE\nE.V. local service is enabled. Remote control and network APIs remain disabled until secure pairing is implemented.");
        status.setTextColor(0xffd0d8e4);
        status.setTextSize(16);
        status.setPadding(dp(14), dp(18), dp(14), dp(18));
        status.setBackgroundColor(0xff1b2a3d);
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));

        Button manager = new Button(this);
        manager.setText("Open E.V. Mode Manager");
        manager.setAllCaps(false);
        manager.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        content.addView(manager, new LinearLayout.LayoutParams(-1, dp(52)));

        Button normal = new Button(this);
        normal.setText("Open Android apps");
        normal.setAllCaps(false);
        normal.setOnClickListener(v -> {
            prefs.edit().putBoolean("server_mode", false).apply();
            stopService(new Intent(this, ModeService.class));
            renderHome();
        });
        content.addView(normal, new LinearLayout.LayoutParams(-1, dp(52)));
    }

    private void renderAppList() {
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(query, 0);
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(getPackageManager()))
                        .compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager())));
            }
        });

        for (ResolveInfo app : apps) {
            String packageName = app.activityInfo.packageName;
            String className = app.activityInfo.name;
            Button item = new Button(this);
            item.setAllCaps(false);
            item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            item.setText(app.loadLabel(getPackageManager()));
            Drawable icon = app.loadIcon(getPackageManager());
            if (icon != null) {
                icon.setBounds(0, 0, dp(28), dp(28));
                item.setCompoundDrawables(icon, null, null, null);
                item.setCompoundDrawablePadding(dp(12));
            }
            item.setOnClickListener(v -> {
                Intent launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setClassName(packageName, className);
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(launch); } catch (Exception ignored) { }
            });
            content.addView(item, new LinearLayout.LayoutParams(-1, dp(52)));
        }
    }

    private void setMode(boolean server) {
        prefs.edit().putBoolean("server_mode", server).apply();
        Intent service = new Intent(this, ModeService.class);
        service.setAction(server ? ModeService.ACTION_START : ModeService.ACTION_STOP);
        if (server && android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        renderHome();
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
