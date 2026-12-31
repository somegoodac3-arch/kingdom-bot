package com.ev.server;

import android.app.Activity;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.Formatter;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusView;
    private TextView addressView;
    private final Handler handler = new Handler();
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            boolean online = ServerService.running;
            statusView.setText(online ? "NODE ONLINE" : "NODE OFFLINE");
            statusView.setTextColor(online ? 0xFF63E6BE : 0xFFFF8A80);
            addressView.setText(online ? "http://" + getIp() + ":8765" : "Connect to Wi-Fi, then start node");
            handler.postDelayed(this, 1000);
        }
    };

    private String getIp() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            return Formatter.formatIpAddress(wifi.getConnectionInfo().getIpAddress());
        } catch (Exception e) {
            return "Wi-Fi unavailable";
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 36, 28, 24);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("E.V. DEVICE NODE");
        title.setTextSize(27);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView device = new TextView(this);
        device.setText(android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                + "  •  Android " + android.os.Build.VERSION.RELEASE);
        device.setTextColor(0xFF9FB3C8);
        device.setGravity(Gravity.CENTER);
        device.setPadding(0, 8, 0, 0);
        root.addView(device);

        statusView = new TextView(this);
        statusView.setTextSize(20);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, 34, 0, 12);
        root.addView(statusView);

        addressView = new TextView(this);
        addressView.setTextSize(16);
        addressView.setTextColor(0xFFFFFFFF);
        addressView.setGravity(Gravity.CENTER);
        addressView.setPadding(0, 12, 0, 24);
        root.addView(addressView);

        Button start = new Button(this);
        start.setText("START DEVICE NODE");
        start.setOnClickListener(v -> startService(new Intent(this, ServerService.class)));
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("STOP DEVICE NODE");
        stop.setOnClickListener(v -> stopService(new Intent(this, ServerService.class)));
        root.addView(stop);

        TextView details = new TextView(this);
        details.setText("\nAPI: /api/status\nDevice telemetry: /api/device\nPort: 8765\n\nInstall this same E.V. Server APK on the SM-T355Y, J4+ and OPPO A12. Add their IP addresses in the Android 16 Controller.\n\nLocal trusted Wi-Fi only. Do not expose this node to the public internet.");
        details.setTextColor(0xFF9FB3C8);
        details.setTextSize(14);
        details.setPadding(0, 22, 0, 0);
        root.addView(details);

        setContentView(root);
        handler.post(refresh);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(refresh);
        super.onDestroy();
    }
}
