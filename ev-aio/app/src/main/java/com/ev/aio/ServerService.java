package com.ev.aio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ServerService extends Service {
    public static volatile boolean running = false;
    private volatile boolean stopping = false;
    private ServerSocket serverSocket;
    private Thread worker;
    private Thread discoveryWorker;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (worker == null || !worker.isAlive()) {
            stopping = false;
            startForeground(42, buildNotification());
            worker = new Thread(this::serve, "EV-HTTP-Server");
            worker.start();
            startDiscoveryResponder();
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        int pendingFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, pendingFlags);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel("ev_local_service", "E.V. Local Service", NotificationManager.IMPORTANCE_LOW);
            manager.createNotificationChannel(channel);
            builder = new Notification.Builder(this, "ev_local_service");
        } else {
            builder = new Notification.Builder(this);
        }
        return builder.setContentTitle("E.V. Universal 4.0.2")
                .setContentText("Local device node service is running")
                .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setOngoing(true).setContentIntent(pending).build();
    }

    private void serve() {
        try {
            serverSocket = new ServerSocket(8765);
            running = true;
            while (!stopping) handle(serverSocket.accept());
        } catch (Exception e) {
            if (!stopping) Log.e("EVServer", "HTTP server stopped", e);
        } finally {
            running = false;
            closeServerSocket();
            stopForeground(true);
            stopSelf();
        }
    }

    private void startDiscoveryResponder() {
        discoveryWorker = new Thread(() -> {
            java.net.DatagramSocket discovery = null;
            try {
                discovery = new java.net.DatagramSocket(8766);
                discovery.setSoTimeout(1000);
                byte[] buffer = new byte[128];
                while (!stopping) {
                    try {
                        java.net.DatagramPacket packet = new java.net.DatagramPacket(buffer, buffer.length);
                        discovery.receive(packet);
                        String request = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
                        if (!"EV_DISCOVER_V1".equals(request)) continue;
                        byte[] response = deviceInfoJson().getBytes(StandardCharsets.UTF_8);
                        java.net.DatagramPacket reply = new java.net.DatagramPacket(response, response.length, packet.getAddress(), packet.getPort());
                        discovery.send(reply);
                    } catch (java.net.SocketTimeoutException ignored) { }
                }
            } catch (Exception e) {
                if (!stopping) Log.w("EVServer", "Discovery responder stopped", e);
            } finally { if (discovery != null) discovery.close(); }
        }, "EV-UDP-Discovery");
        discoveryWorker.start();
    }

    private String deviceInfoJson() {
        int level = -1, scale = 100, plugged = 0;
        try {
            Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            }
        } catch (Exception ignored) { }
        int percent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : -1;
        return "{\"device\":" + JSONObject.quote(Build.MANUFACTURER + " " + Build.MODEL)
                + ",\"android\":" + JSONObject.quote(Build.VERSION.RELEASE)
                + ",\"sdk\":" + Build.VERSION.SDK_INT
                + ",\"batteryPercent\":" + percent
                + ",\"charging\":" + (plugged != 0)
                + ",\"uptimeMinutes\":" + (SystemClock.elapsedRealtime() / 60000L)
                + ",\"status\":\"online\"}";
    }

    private String fetchChild(String label, String address) {
        try {
            String base = address.trim();
            if (base.isEmpty()) return null;
            if (!base.startsWith("http://") && !base.startsWith("https://")) base = "http://" + base;
            if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
            HttpURLConnection c = (HttpURLConnection) new URL(base + "/api/device").openConnection();
            c.setConnectTimeout(1800);
            c.setReadTimeout(1800);
            try {
                InputStream in = c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[1024]; int n;
                while ((n = in.read(b)) != -1) out.write(b, 0, n);
                JSONObject item = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                item.put("node", label);
                item.put("status", "online");
                return item.toString();
            } finally { c.disconnect(); }
        } catch (Exception e) {
            try {
                JSONObject offline = new JSONObject();
                offline.put("node", label);
                offline.put("status", "offline");
                offline.put("device", "Not reachable");
                return offline.toString();
            } catch (Exception ignored) { return "{}"; }
        }
    }

    private String allDevicesJson() {
        JSONArray devices = new JSONArray();
        try {
            JSONObject self = new JSONObject(deviceInfoJson());
            self.put("node", Build.MODEL + " (LOCAL)");
            devices.put(self);
            String j4 = getSharedPreferences("ev_universal", MODE_PRIVATE).getString("j4_ip", "");
            String oppo = getSharedPreferences("ev_universal", MODE_PRIVATE).getString("oppo_ip", "");
            String a = fetchChild("SAMSUNG J4+", j4);
            String b = fetchChild("OPPO A12", oppo);
            if (a != null) devices.put(new JSONObject(a));
            if (b != null) devices.put(new JSONObject(b));
        } catch (Exception e) { Log.e("EVServer", "Hub aggregation failed", e); }
        return devices.toString();
    }

    private void handle(Socket socket) {
        try {
            socket.setSoTimeout(6000);
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
            String request = reader.readLine();
            if (request == null) { socket.close(); return; }
            String[] parts = request.split(" ");
            String path = parts.length > 1 ? parts[1] : "/";
            String body; int status = 200;
            if ("/".equals(path)) body = "{\"service\":\"E.V. Server 3\",\"status\":\"online\"}";
            else if ("/api/status".equals(path)) body = "{\"name\":\"E.V. Hub\",\"status\":\"online\",\"apiVersion\":3}";
            else if ("/api/device".equals(path)) body = deviceInfoJson();
            else if ("/api/devices".equals(path)) body = allDevicesJson();
            else { status = 404; body = "{\"error\":\"not_found\"}"; }
            while (true) { String h = reader.readLine(); if (h == null || h.length() == 0) break; }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            OutputStream out = socket.getOutputStream();
            String reason = status == 200 ? "OK" : "Not Found";
            String headers = "HTTP/1.1 " + status + " " + reason
                    + "\r\nContent-Type: application/json; charset=utf-8"
                    + "\r\nContent-Length: " + bytes.length
                    + "\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n\r\n";
            out.write(headers.getBytes(StandardCharsets.US_ASCII)); out.write(bytes); out.flush();
        } catch (Exception e) { Log.w("EVServer", "Client request failed", e); }
        finally { try { socket.close(); } catch (Exception ignored) { } }
    }

    private void closeServerSocket() {
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) { }
        serverSocket = null;
    }
    @Override public void onDestroy() {
        stopping = true; running = false; closeServerSocket(); if (discoveryWorker != null) discoveryWorker.interrupt(); stopForeground(true); super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
