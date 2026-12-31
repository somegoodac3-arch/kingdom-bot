package com.ev.server;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.Formatter;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusView, addressView;
    private EditText j4Address, oppoAddress;
    private final Handler handler = new Handler();
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            boolean online = ServerService.running;
            statusView.setText(online ? "HUB ONLINE" : "HUB OFFLINE");
            statusView.setTextColor(online ? 0xFF63E6BE : 0xFFFF8A80);
            addressView.setText(online ? "ONE HUB ADDRESS: http://" + getIp() + ":8765" : "Connect to Wi-Fi, then start hub");
            handler.postDelayed(this, 1000);
        }
    };

    private String getIp() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            return Formatter.formatIpAddress(wifi.getConnectionInfo().getIpAddress());
        } catch (Exception e) { return "Wi-Fi unavailable"; }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs = getSharedPreferences("ev_hub", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(24, 28, 24, 24);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("E.V. HUB");
        title.setTextSize(28); title.setTextColor(0xFFFFFFFF); title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView device = new TextView(this);
        device.setText(android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + " • Android " + android.os.Build.VERSION.RELEASE);
        device.setTextColor(0xFF9FB3C8); device.setGravity(Gravity.CENTER); device.setPadding(0, 8, 0, 0);
        root.addView(device);

        statusView = new TextView(this);
        statusView.setTextSize(20); statusView.setGravity(Gravity.CENTER); statusView.setPadding(0, 26, 0, 10);
        root.addView(statusView);
        addressView = new TextView(this);
        addressView.setTextSize(16); addressView.setTextColor(0xFFFFFFFF); addressView.setGravity(Gravity.CENTER);
        addressView.setPadding(0, 8, 0, 18); root.addView(addressView);

        TextView hint = new TextView(this);
        hint.setText("Add the two remote node addresses. Leave blank if a device is not configured.");
        hint.setTextColor(0xFF9FB3C8); root.addView(hint);

        j4Address = field("Samsung J4+ IP:8765", prefs.getString("j4_ip", ""));
        root.addView(j4Address);
        oppoAddress = field("OPPO A12 IP:8765", prefs.getString("oppo_ip", ""));
        root.addView(oppoAddress);

        Button save = new Button(this);
        save.setText("SAVE NODE ADDRESSES");
        save.setOnClickListener(v -> prefs.edit()
                .putString("j4_ip", j4Address.getText().toString().trim())
                .putString("oppo_ip", oppoAddress.getText().toString().trim()).apply());
        root.addView(save);

        Button start = new Button(this);
        start.setText("START E.V. HUB");
        start.setOnClickListener(v -> {
            prefs.edit().putString("j4_ip", j4Address.getText().toString().trim())
                    .putString("oppo_ip", oppoAddress.getText().toString().trim()).apply();
            startService(new Intent(this, ServerService.class));
        });
        root.addView(start);
        Button stop = new Button(this);
        stop.setText("STOP HUB");
        stop.setOnClickListener(v -> stopService(new Intent(this, ServerService.class)));
        root.addView(stop);

        TextView details = new TextView(this);
        details.setText("\nHub API: /api/devices\nPort: 8765\n\nInstall this app on SM-T355Y as the hub. Install the same node app on J4+ and OPPO A12, start their nodes, then enter their IP addresses above. The controller needs only this hub IP.\n\nAll devices must share trusted Wi-Fi. Do not expose this service publicly.");
        details.setTextColor(0xFF9FB3C8); details.setTextSize(13); details.setPadding(0, 18, 0, 0);
        root.addView(details);
        setContentView(root);
        handler.post(refresh);
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setHint(hint); e.setText(value);
        e.setTextColor(0xFFFFFFFF); e.setHintTextColor(0xFF718096);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        return e;
    }
    @Override protected void onDestroy() { handler.removeCallbacks(refresh); super.onDestroy(); }
}
