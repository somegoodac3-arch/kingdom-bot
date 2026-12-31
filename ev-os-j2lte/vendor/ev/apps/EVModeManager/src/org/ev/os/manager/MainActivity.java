package org.ev.os.manager;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView modeLabel;
    private TextView detail;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ev_mode", MODE_PRIVATE);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null) render();
    }

    private void render() {
        boolean server = prefs.getBoolean("server_mode", false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(36), dp(24), dp(24));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xff101827);

        TextView title = new TextView(this);
        title.setText("E.V. OS");
        title.setTextColor(0xfff4f7fb);
        title.setTextSize(32);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("J2 • Local device assistant");
        subtitle.setTextColor(0xffaab8ca);
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(6), 0, dp(30));
        root.addView(subtitle);

        modeLabel = new TextView(this);
        modeLabel.setText(server ? "SERVER MODE" : "NORMAL MODE");
        modeLabel.setTextColor(server ? 0xff72e0b2 : 0xff83b8ff);
        modeLabel.setTextSize(23);
        modeLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(modeLabel);

        detail = new TextView(this);
        detail.setText(server
                ? "E.V. background service is enabled on this device."
                : "Android stays in its normal mode. E.V. services are stopped.");
        detail.setTextColor(0xffd0d8e4);
        detail.setTextSize(15);
        detail.setPadding(0, dp(12), 0, dp(28));
        root.addView(detail);

        Button toggle = new Button(this);
        toggle.setText(server ? "Switch to Normal Mode" : "Enable E.V. Server Mode");
        toggle.setAllCaps(false);
        toggle.setOnClickListener(v -> setMode(!prefs.getBoolean("server_mode", false)));
        root.addView(toggle, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView note = new TextView(this);
        note.setText("Prototype milestone  •  No remote control endpoint is enabled. Pairing and approval safeguards will be added before network control.");
        note.setTextColor(0xff91a0b4);
        note.setTextSize(12);
        note.setPadding(0, dp(28), 0, 0);
        root.addView(note);

        setContentView(root);
    }

    private void setMode(boolean server) {
        prefs.edit().putBoolean("server_mode", server).apply();
        Intent intent = new Intent(this, ModeService.class);
        if (server) {
            intent.setAction(ModeService.ACTION_START);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
        } else {
            intent.setAction(ModeService.ACTION_STOP);
            startService(intent);
        }
        render();
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
