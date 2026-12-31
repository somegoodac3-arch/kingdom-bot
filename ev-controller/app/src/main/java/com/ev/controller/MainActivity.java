package com.ev.controller;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private EditText serverAddress;
    private TextView status;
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
        title.setText("E.V. CONTROLLER");
        title.setTextSize(28);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Connect to your E.V. Server over local Wi-Fi");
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
        serverAddress.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(serverAddress, new LinearLayout.LayoutParams(-1, -2));

        status = new TextView(this);
        status.setText("NOT CONNECTED");
        status.setTextColor(0xFFFFCC80);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 28, 0, 20);
        root.addView(status);

        connectButton = new Button(this);
        connectButton.setText("CONNECT TO SERVER");
        connectButton.setOnClickListener(v -> checkServer());
        root.addView(connectButton, new LinearLayout.LayoutParams(-1, -2));

        TextView help = new TextView(this);
        help.setText("\n1. Start E.V. Server on the SM-T355Y.\n2. Enter its IP address shown in the server app.\n3. Keep both devices on the same Wi-Fi.\n\nThis first controller build checks server connectivity only.");
        help.setTextColor(0xFF9FB3C8);
        help.setTextSize(14);
        root.addView(help);

        setContentView(root);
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
        final String url = endpoint + "/api/status";
        connectButton.setEnabled(false);
        status.setText("CONNECTING...");
        status.setTextColor(0xFFFFCC80);

        new Thread(() -> {
            HttpURLConnection connection = null;
            String message;
            boolean ok = false;
            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                int code = connection.getResponseCode();
                InputStream input = code >= 200 && code < 400 ? connection.getInputStream() : connection.getErrorStream();
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int count;
                while (input != null && (count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                String body = new String(output.toByteArray(), StandardCharsets.UTF_8);
                ok = code == 200 && body.contains("\"status\":\"online\"");
                message = ok ? "CONNECTED — E.V. SERVER ONLINE" : "SERVER REPLIED, BUT STATUS WAS UNEXPECTED";
            } catch (Exception e) {
                message = "CONNECTION FAILED — CHECK IP AND WI-FI";
            } finally {
                if (connection != null) connection.disconnect();
            }
            final boolean connected = ok;
            final String result = message;
            runOnUiThread(() -> {
                status.setText(result);
                status.setTextColor(connected ? 0xFF63E6BE : 0xFFFF8A80);
                connectButton.setEnabled(true);
            });
        }, "EV-Connect-Check").start();
    }
}
