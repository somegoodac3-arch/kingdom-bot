package com.ev.controller;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private EditText serverAddress;
    private TextView status;
    private TextView deviceInfo;
    private Button connectButton;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 36, 28, 28);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("E.V. CONTROLLER 2");
        title.setTextSize(28);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Live monitoring over your local Wi-Fi");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF9FB3C8);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 28);
        root.addView(subtitle);

        TextView label = new TextView(this);
        label.setText("SERVER ADDRESS");
        label.setTextColor(0xFF9FB3C8);
        label.setTextSize(12);
        root.addView(label);

        serverAddress = new EditText(this);
        serverAddress.setSingleLine(true);
        serverAddress.setTextColor(0xFFFFFFFF);
        serverAddress.setHintTextColor(0xFF718096);
        serverAddress.setHint("192.168.1.100:8765");
        serverAddress.setTextSize(16);
        serverAddress.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(serverAddress, new LinearLayout.LayoutParams(-1, -2));

        status = new TextView(this);
        status.setText("NOT CONNECTED");
        status.setTextColor(0xFFFFCC80);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 28, 0, 12);
        root.addView(status);

        deviceInfo = new TextView(this);
        deviceInfo.setText("Device details will appear after connecting.");
        deviceInfo.setTextColor(0xFF9FB3C8);
        deviceInfo.setTextSize(15);
        deviceInfo.setGravity(Gravity.CENTER);
        deviceInfo.setPadding(8, 12, 8, 24);
        root.addView(deviceInfo);

        connectButton = new Button(this);
        connectButton.setText("CONNECT / REFRESH");
        connectButton.setOnClickListener(v -> checkServer());
        root.addView(connectButton, new LinearLayout.LayoutParams(-1, -2));

        TextView help = new TextView(this);
        help.setText("\n1. Start E.V. Server 2 on the SM-T355Y.\n2. Enter its IP address and port 8765.\n3. Keep both devices on the same Wi-Fi.\n\nV2 reads device status only. It does not execute commands or control the screen.");
        help.setTextColor(0xFF9FB3C8);
        help.setTextSize(14);
        root.addView(help);

        setContentView(root);
    }

    private String getText(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            int code = connection.getResponseCode();
            InputStream input = code >= 200 && code < 400 ? connection.getInputStream() : connection.getErrorStream();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while (input != null && (count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            if (code != 200) throw new IllegalStateException("HTTP " + code);
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private void checkServer() {
        String value = serverAddress.getText().toString().trim();
        if (value.isEmpty()) {
            status.setText("ENTER SERVER ADDRESS");
            status.setTextColor(0xFFFF8A80);
            return;
        }
        String endpoint = value.contains("://") ? value : "http://" + value;
        if (endpoint.endsWith("/")) endpoint = endpoint.substring(0, endpoint.length() - 1);
        final String baseUrl = endpoint;
        connectButton.setEnabled(false);
        status.setText("CONNECTING...");
        status.setTextColor(0xFFFFCC80);

        new Thread(() -> {
            boolean ok = false;
            String message;
            String details = "Device details unavailable. Update the server app to v2.";
            try {
                JSONObject health = new JSONObject(getText(baseUrl + "/api/status"));
                ok = "online".equals(health.optString("status"));
                if (ok) {
                    JSONObject device = new JSONObject(getText(baseUrl + "/api/device"));
                    int battery = device.optInt("batteryPercent", -1);
                    String batteryText = battery >= 0 ? battery + "%" : "Unknown";
                    details = "DEVICE: " + device.optString("device", "Unknown")
                            + "\nANDROID: " + device.optString("android", "Unknown")
                            + " (SDK " + device.optInt("sdk", 0) + ")"
                            + "\nBATTERY: " + batteryText
                            + "  •  " + (device.optBoolean("charging") ? "Charging" : "Not charging")
                            + "\nDEVICE UPTIME: " + device.optLong("uptimeMinutes") + " minutes";
                }
                message = ok ? "CONNECTED — SERVER ONLINE" : "SERVER STATUS NOT AVAILABLE";
            } catch (Exception e) {
                message = "CONNECTION FAILED — CHECK IP, PORT AND WI-FI";
            }
            final boolean connected = ok;
            final String result = message;
            final String info = details;
            runOnUiThread(() -> {
                status.setText(result);
                status.setTextColor(connected ? 0xFF63E6BE : 0xFFFF8A80);
                deviceInfo.setText(info);
                connectButton.setEnabled(true);
            });
        }, "EV-Device-Monitor").start();
    }
}
