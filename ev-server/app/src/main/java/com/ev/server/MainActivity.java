package com.ev.server;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.DhcpInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.Formatter;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private TextView statusView, addressView, discoveryView;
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
        hint.setText("AUTO-DETECT finds E.V. nodes on this Wi-Fi. Manual IPs remain available below.");
        hint.setTextColor(0xFF9FB3C8); root.addView(hint);

        discoveryView = new TextView(this);
        discoveryView.setText("No scan performed yet.");
        discoveryView.setTextColor(0xFF63E6BE);
        discoveryView.setPadding(0, 10, 0, 10);
        root.addView(discoveryView);

        Button discover = new Button(this);
        discover.setText("AUTO-DETECT DEVICES");
        discover.setOnClickListener(v -> discoverNodes(discover));
        root.addView(discover);

        j4Address = field("Samsung J4+ IP:8765", prefs.getString("j4_ip", ""));
        root.addView(j4Address);
        oppoAddress = field("OPPO A12 IP:8765", prefs.getString("oppo_ip", ""));
        root.addView(oppoAddress);

        Button save = new Button(this);
        save.setText("SAVE NODE ADDRESSES");
        save.setOnClickListener(v -> saveAddresses(prefs));
        root.addView(save);

        Button start = new Button(this);
        start.setText("START E.V. HUB");
        start.setOnClickListener(v -> {
            saveAddresses(prefs);
            startService(new Intent(this, ServerService.class));
        });
        root.addView(start);
        Button stop = new Button(this);
        stop.setText("STOP HUB");
        stop.setOnClickListener(v -> stopService(new Intent(this, ServerService.class)));
        root.addView(stop);

        TextView details = new TextView(this);
        details.setText("\nHub API: /api/devices\nPort: 8765\n\nInstall this app on SM-T355Y as the hub. Install the same node app on J4+ and OPPO A12, start their nodes, then tap AUTO-DETECT DEVICES. The controller needs only this hub IP.\n\nAll devices must share trusted Wi-Fi. Do not expose this service publicly.");
        details.setTextColor(0xFF9FB3C8); details.setTextSize(13); details.setPadding(0, 18, 0, 0);
        root.addView(details);
        setContentView(root);
        handler.post(refresh);
    }

    private void saveAddresses(SharedPreferences prefs) {
        prefs.edit().putString("j4_ip", j4Address.getText().toString().trim())
                .putString("oppo_ip", oppoAddress.getText().toString().trim()).apply();
    }

    private void discoverNodes(Button button) {
        button.setEnabled(false);
        discoveryView.setText("Scanning this Wi-Fi network for E.V. nodes...");
        new Thread(() -> {
            Map<String, String> found = new LinkedHashMap<>();
            DatagramSocket socket = null;
            try {
                WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                DhcpInfo dhcp = wifi.getDhcpInfo();
                int broadcast = (dhcp.ipAddress & dhcp.netmask) | ~dhcp.netmask;
                byte[] request = "EV_DISCOVER_V1".getBytes(StandardCharsets.UTF_8);
                socket = new DatagramSocket();
                socket.setBroadcast(true);
                socket.setSoTimeout(350);
                InetAddress target = InetAddress.getByName(Formatter.formatIpAddress(broadcast));
                socket.send(new DatagramPacket(request, request.length, target, 8766));
                long end = System.currentTimeMillis() + 3500;
                byte[] buffer = new byte[2048];
                while (System.currentTimeMillis() < end) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        socket.receive(packet);
                        String ip = packet.getAddress().getHostAddress();
                        if (ip.equals(getIp())) continue;
                        JSONObject info = new JSONObject(new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8));
                        String device = info.optString("device", "E.V. Node");
                        String lower = device.toLowerCase();
                        if (lower.contains("j4") || lower.contains("sm-j4")) found.put("j4", ip + ":8765");
                        else if (lower.contains("oppo") || lower.contains("cph2083")) found.put("oppo", ip + ":8765");
                        else found.put("other-" + ip, ip + ":8765");
                    } catch (java.net.SocketTimeoutException ignored) { }
                }
            } catch (Exception e) {
                runOnUiThread(() -> discoveryView.setText("Scan failed. Check Wi-Fi and try again."));
            } finally { if (socket != null) socket.close(); }
            runOnUiThread(() -> {
                SharedPreferences prefs = getSharedPreferences("ev_hub", MODE_PRIVATE);
                if (found.containsKey("j4")) j4Address.setText(found.get("j4"));
                if (found.containsKey("oppo")) oppoAddress.setText(found.get("oppo"));
                saveAddresses(prefs);
                StringBuilder result = new StringBuilder();
                if (found.containsKey("j4")) result.append("J4+ found: ").append(found.get("j4")).append("\n");
                if (found.containsKey("oppo")) result.append("OPPO A12 found: ").append(found.get("oppo")).append("\n");
                for (Map.Entry<String, String> entry : found.entrySet()) {
                    if (entry.getKey().startsWith("other-")) result.append("Other E.V. node: ").append(entry.getValue()).append("\n");
                }
                if (result.length() == 0) result.append("No nodes found. Make sure E.V. Server is running on each device and all are on the same Wi-Fi.");
                discoveryView.setText(result.toString());
                button.setEnabled(true);
            });
        }, "EV-Node-Discovery").start();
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
