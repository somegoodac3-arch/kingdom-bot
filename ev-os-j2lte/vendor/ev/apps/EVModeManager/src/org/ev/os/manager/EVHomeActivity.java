package org.ev.os.manager;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** E.V. Home: default home surface with a searchable app grid and Server Mode dashboard. */
public final class EVHomeActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;
    private LinearLayout content;
    private EditText search;
    private List<ResolveInfo> launcherApps = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ev_mode", MODE_PRIVATE);
        loadApps();
        renderHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null) {
            loadApps();
            renderHome();
        }
    }

    private void loadApps() {
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        launcherApps = getPackageManager().queryIntentActivities(query, 0);
        Collections.sort(launcherApps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(getPackageManager()))
                        .compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager())));
            }
        });
    }

    private void renderHome() {
        boolean server = prefs.getBoolean("server_mode", false);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(14));
        root.setBackgroundColor(0xff0b1220);

        TextView brand = new TextView(this);
        brand.setText("E.V.");
        brand.setTextColor(0xff8bb8ff);
        brand.setTextSize(13);
        brand.setLetterSpacing(0.18f);
        root.addView(brand);

        TextView title = new TextView(this);
        title.setText(server ? "Server Mode" : "Home");
        title.setTextColor(0xfff4f7fb);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(server ? "Your local assistant hub" : "Your apps, one place");
        subtitle.setTextColor(0xff9eacc0);
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(3), 0, dp(14));
        root.addView(subtitle);

        LinearLayout modeCard = new LinearLayout(this);
        modeCard.setGravity(Gravity.CENTER_VERTICAL);
        modeCard.setOrientation(LinearLayout.HORIZONTAL);
        modeCard.setPadding(dp(14), dp(10), dp(10), dp(10));
        modeCard.setBackgroundColor(0xff17263a);
        TextView modeLabel = new TextView(this);
        modeLabel.setText(server ? "E.V. services are enabled" : "Android normal mode");
        modeLabel.setTextColor(0xffe5edf8);
        modeLabel.setTextSize(14);
        modeCard.addView(modeLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        Button toggle = new Button(this);
        toggle.setAllCaps(false);
        toggle.setText(server ? "Normal" : "E.V. Mode");
        toggle.setOnClickListener(v -> setMode(!prefs.getBoolean("server_mode", false)));
        modeCard.addView(toggle);
        root.addView(modeCard, new LinearLayout.LayoutParams(-1, -2));

        if (server) {
            content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            ScrollView scroll = new ScrollView(this);
            scroll.addView(content);
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
            renderServerDashboard();
        } else {
            search = new EditText(this);
            search.setSingleLine(true);
            search.setTextColor(0xfff4f7fb);
            search.setHintTextColor(0xff8998ad);
            search.setHint("Search apps");
            search.setTextSize(15);
            search.setPadding(dp(14), 0, dp(14), 0);
            search.setBackgroundColor(0xff17263a);
            LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(48));
            searchParams.topMargin = dp(14);
            root.addView(search, searchParams);

            ScrollView scroll = new ScrollView(this);
            content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(0, dp(14), 0, dp(12));
            scroll.addView(content);
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
            renderAppGrid("");
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    renderAppGrid(s == null ? "" : s.toString());
                }
                @Override public void afterTextChanged(Editable e) { }
            });
        }

        TextView footer = new TextView(this);
        footer.setText("E.V. OS • J2 alpha");
        footer.setTextColor(0xff64748b);
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, 0);
        root.addView(footer);
        setContentView(root);
    }

    private void renderServerDashboard() {
        TextView status = new TextView(this);
        status.setText("LOCAL ASSISTANT\nServer Mode is a prototype switch only. The network server and remote control are not implemented yet.");
        status.setTextColor(0xffd0dceb);
        status.setTextSize(15);
        status.setPadding(dp(16), dp(18), dp(16), dp(18));
        status.setBackgroundColor(0xff17263a);
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));

        addAction("Open E.V. dashboard", () -> startActivity(new Intent(this, MainActivity.class)));
        addAction("Open Android Settings", () -> startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)));
        addAction("Back to app launcher", () -> setMode(false));
    }

    private void renderAppGrid(String filter) {
        content.removeAllViews();
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String needle = filter.toLowerCase(Locale.ROOT).trim();
        int count = 0;
        for (ResolveInfo app : launcherApps) {
            CharSequence label = app.loadLabel(getPackageManager());
            if (!String.valueOf(label).toLowerCase(Locale.ROOT).contains(needle)) continue;
            grid.addView(createAppTile(app), new GridLayout.LayoutParams());
            count++;
        }
        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("No matching apps");
            empty.setTextColor(0xff9eacc0);
            empty.setPadding(dp(8), dp(18), dp(8), dp(18));
            content.addView(empty);
        } else {
            content.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private View createAppTile(ResolveInfo app) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(5), dp(12), dp(5), dp(12));
        tile.setBackgroundColor(0xff111e30);

        ImageView icon = new ImageView(this);
        Drawable drawable = app.loadIcon(getPackageManager());
        icon.setImageDrawable(drawable);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        TextView label = new TextView(this);
        label.setText(app.loadLabel(getPackageManager()));
        label.setTextColor(0xffe5edf8);
        label.setTextSize(12);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
        labelParams.topMargin = dp(7);
        tile.addView(label, labelParams);

        tile.setOnClickListener(v -> {
            Intent launch = new Intent(Intent.ACTION_MAIN);
            launch.addCategory(Intent.CATEGORY_LAUNCHER);
            launch.setClassName(app.activityInfo.packageName, app.activityInfo.name);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(launch); } catch (Exception ignored) { }
        });
        return tile;
    }

    private void addAction(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.topMargin = dp(10);
        content.addView(button, params);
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