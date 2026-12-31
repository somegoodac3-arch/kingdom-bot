package com.ev.controller;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private EditText hubAddress;
    private TextView status, devices;
    private Button refreshButton;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("ev_hub", MODE_PRIVATE);
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(22, 28, 22, 28);
        root.setBackgroundColor(0xFF101827); scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("E.V. CONTROL CENTER"); title.setTextSize(25);
        title.setTextColor(0xFFFFFFFF); title.setGravity(Gravity.CENTER); root.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("ONE HUB IP • THREE DEVICE NODES");
        subtitle.setTextSize(14); subtitle.setTextColor(0xFF9FB3C8);
        subtitle.setGravity(Gravity.CENTER); subtitle.setPadding(0, 8, 0, 18); root.addView(subtitle);

        hubAddress = new EditText(this);
        hubAddress.setSingleLine(true); hubAddress.setTextColor(0xFFFFFFFF);
        hubAddress.setHintTextColor(0xFF718096); hubAddress.setHint("SM-T355Y Hub IP:8765");
        hubAddress.setText(prefs.getString("hub_ip", ""));
        hubAddress.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(hubAddress);

        status = new TextView(this); status.setText("HUB NOT CHECKED");
        status.setTextColor(0xFFFFCC80); status.setTextSize(16); status.setPadding(0, 12, 0, 12);
        root.addView(status);
        devices = new TextView(this); devices.setText("Enter the SM-T355Y hub address and refresh.");
        devices.setTextColor(0xFFB7C8D9); devices.setTextSize(15); root.addView(devices);

        refreshButton = new Button(this); refreshButton.setText("REFRESH ALL DEVICES");
        refreshButton.setOnClickListener(v -> refreshHub()); root.addView(refreshButton);
        TextView note = new TextView(this);
        note.setText("\nOnly one IP is needed here: the SM-T355Y hub. The hub checks the J4+ and OPPO A12 nodes. All devices must be on the same trusted Wi-Fi. Monitoring only; no remote commands or screen control.");
        note.setTextColor(0xFF9FB3C8); note.setTextSize(13); note.setPadding(4, 14, 4, 12); root.addView(note);
        setContentView(scroll);
    }

    private String getText(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setRequestMethod("GET"); c.setConnectTimeout(9000); c.setReadTimeout(9000);
            int code = c.getResponseCode();
            InputStream in = code >= 200 && code < 400 ? c.getInputStream() : c.getErrorStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[1024]; int n;
            while (in != null && (n = in.read(b)) != -1) out.write(b, 0, n);
            if (code != 200) throw new IllegalStateException("HTTP " + code);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally { c.disconnect(); }
    }

    private void refreshHub() {
        String value = hubAddress.getText().toString().trim();
        prefs.edit().putString("hub_ip", value).apply();
        if (value.isEmpty()) { status.setText("ENTER HUB IP"); return; }
        final String requestBase = (value.startsWith("http://") || value.startsWith("https://") ? value : "http://" + value);
        final String hubUrl = requestBase.endsWith("/") ? requestBase.substring(0, requestBase.length() - 1) : requestBase;
        refreshButton.setEnabled(false); status.setText("CHECKING HUB...");
        new Thread(() -> {
            try {
                JSONArray array = new JSONArray(getText(hubUrl + "/api/devices"));
                StringBuilder output = new StringBuilder();
                int online = 0;
                for (int i = 0; i < array.length(); i++) {
                    JSONObject d = array.getJSONObject(i);
                    boolean isOnline = "online".equals(d.optString("status"));
                    if (isOnline) online++;
                    output.append(isOnline ? "● ONLINE  " : "○ OFFLINE  ")
                            .append(d.optString("node", "DEVICE")).append("\n");
                    if (isOnline) {
                        output.append("  ").append(d.optString("device", "Unknown"))
                                .append(" • Android ").append(d.optString("android", "?"))
                                .append(" • Battery ").append(d.optInt("batteryPercent", -1)).append("%")
                                .append(d.optBoolean("charging") ? " • Charging" : "")
                                .append("\n  Uptime: ").append(d.optLong("uptimeMinutes")).append(" min\n");
                    } else output.append("  ").append(d.optString("device", "No response")).append("\n");
                    output.append("\n");
                }
                final String result = output.toString();
                final int count = online;
                runOnUiThread(() -> {
                    status.setText("HUB ONLINE • " + count + "/" + array.length() + " NODES ONLINE");
                    status.setTextColor(0xFF63E6BE); devices.setText(result);
                    refreshButton.setEnabled(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("HUB OFFLINE"); status.setTextColor(0xFFFF8A80);
                    devices.setText("No response. Check the hub IP and ensure E.V. Hub is running.");
                    refreshButton.setEnabled(true);
                });
            }
        }, "EV-Hub-Monitor").start();
    }
}
