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

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private final String[] ids = {"tablet", "j4", "oppo"};
    private final String[] names = {"SM-T355Y SERVER", "SAMSUNG J4+", "OPPO A12"};
    private final EditText[] addresses = new EditText[3];
    private final TextView[] statuses = new TextView[3];
    private final TextView[] details = new TextView[3];
    private Button refreshButton;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("ev_devices", MODE_PRIVATE);
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 28, 22, 28);
        root.setBackgroundColor(0xFF101827);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("E.V. CONTROL CENTER");
        title.setTextSize(25);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("3 device nodes • Local Wi-Fi • Live status");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF9FB3C8);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 22);
        root.addView(subtitle);

        for (int i = 0; i < ids.length; i++) addDeviceCard(root, i);

        refreshButton = new Button(this);
        refreshButton.setText("REFRESH ALL DEVICES");
        refreshButton.setOnClickListener(v -> refreshAll());
        root.addView(refreshButton, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("\nInstall E.V. Server on the SM-T355Y, J4+ and OPPO A12. Start Server on each one. Enter each device's IP address above. Install this Controller on the Android 16 tablet.\n\nAll devices must be on the same trusted Wi-Fi. Monitoring only: no remote commands or screen control yet.");
        note.setTextColor(0xFF9FB3C8);
        note.setTextSize(13);
        note.setPadding(4, 14, 4, 12);
        root.addView(note);
        setContentView(scroll);
    }

    private void addDeviceCard(LinearLayout root, int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 14, 16, 16);
        card.setBackgroundColor(0xFF1B293B);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = 14;
        root.addView(card, cardParams);

        TextView name = new TextView(this);
        name.setText(names[index]);
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(17);
        card.addView(name);

        addresses[index] = new EditText(this);
        addresses[index].setSingleLine(true);
        addresses[index].setTextColor(0xFFFFFFFF);
        addresses[index].setHintTextColor(0xFF718096);
        addresses[index].setHint("IP address:8765");
        addresses[index].setText(prefs.getString(ids[index], ""));
        addresses[index].setTextSize(15);
        addresses[index].setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        card.addView(addresses[index], new LinearLayout.LayoutParams(-1, -2));

        statuses[index] = new TextView(this);
        statuses[index].setText("NOT CHECKED");
        statuses[index].setTextColor(0xFFFFCC80);
        statuses[index].setTextSize(14);
        statuses[index].setPadding(0, 10, 0, 4);
        card.addView(statuses[index]);

        details[index] = new TextView(this);
        details[index].setText("No device data yet.");
        details[index].setTextColor(0xFFB7C8D9);
        details[index].setTextSize(13);
        card.addView(details[index]);
    }

    private String getText(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(4500);
            connection.setReadTimeout(4500);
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

    private void refreshAll() {
        refreshButton.setEnabled(false);
        for (int i = 0; i < ids.length; i++) {
            final int index = i;
            String value = addresses[i].getText().toString().trim();
            prefs.edit().putString(ids[i], value).apply();
            if (value.isEmpty()) {
                statuses[i].setText("ADDRESS NOT SET");
                statuses[i].setTextColor(0xFFFFCC80);
                details[i].setText("Enter this device's IP and port 8765.");
                continue;
            }
            String endpoint = value.contains("://") ? value : "http://" + value;
            if (endpoint.endsWith("/")) endpoint = endpoint.substring(0, endpoint.length() - 1);
            final String baseUrl = endpoint;
            statuses[i].setText("CHECKING...");
            statuses[i].setTextColor(0xFFFFCC80);
            new Thread(() -> {
                boolean connected = false;
                String info;
                try {
                    JSONObject health = new JSONObject(getText(baseUrl + "/api/status"));
                    if (!"online".equals(health.optString("status"))) throw new IllegalStateException("Offline");
                    JSONObject device = new JSONObject(getText(baseUrl + "/api/device"));
                    int battery = device.optInt("batteryPercent", -1);
                    info = "DEVICE: " + device.optString("device", "Unknown")
                            + "\nANDROID: " + device.optString("android", "Unknown")
                            + " (SDK " + device.optInt("sdk", 0) + ")"
                            + "\nBATTERY: " + (battery >= 0 ? battery + "%" : "Unknown")
                            + " • " + (device.optBoolean("charging") ? "Charging" : "Not charging")
                            + "\nUPTIME: " + device.optLong("uptimeMinutes") + " min";
                    connected = true;
                } catch (Exception e) {
                    info = "No response. Check that E.V. Server is running and the IP is correct.";
                }
                final boolean ok = connected;
                final String result = info;
                runOnUiThread(() -> {
                    statuses[index].setText(ok ? "ONLINE" : "OFFLINE");
                    statuses[index].setTextColor(ok ? 0xFF63E6BE : 0xFFFF8A80);
                    details[index].setText(result);
                    boolean allFinished = true;
                    for (TextView status : statuses) {
                        if ("CHECKING...".contentEquals(status.getText())) allFinished = false;
                    }
                    if (allFinished) refreshButton.setEnabled(true);
                });
            }, "EV-Monitor-" + ids[index]).start();
        }
        boolean anyChecking = false;
        for (TextView status : statuses) if ("CHECKING...".contentEquals(status.getText())) anyChecking = true;
        if (!anyChecking) refreshButton.setEnabled(true);
    }
}
