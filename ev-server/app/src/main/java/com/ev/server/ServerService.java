package com.ev.server;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ServerService extends Service {
    public static volatile boolean running = false;
    private volatile boolean stopping = false;
    private ServerSocket serverSocket;
    private Thread worker;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (worker == null || !worker.isAlive()) {
            stopping = false;
            startForeground(42, buildNotification());
            worker = new Thread(this::serve, "EV-HTTP-Server");
            worker.start();
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        int pendingFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, pendingFlags);
        return new Notification.Builder(this)
                .setContentTitle("E.V. Server 2")
                .setContentText("Local device monitoring is running")
                .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setOngoing(true)
                .setContentIntent(pending)
                .build();
    }

    private void serve() {
        try {
            serverSocket = new ServerSocket(8765);
            running = true;
            while (!stopping) {
                Socket client = serverSocket.accept();
                handle(client);
            }
        } catch (Exception e) {
            if (!stopping) Log.e("EVServer", "HTTP server stopped", e);
        } finally {
            running = false;
            closeServerSocket();
            stopForeground(true);
            stopSelf();
        }
    }

    private String deviceInfoJson() {
        int level = -1;
        int scale = 100;
        int plugged = 0;
        try {
            Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            }
        } catch (Exception ignored) { }
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        boolean charging = plugged != 0;
        long uptimeMinutes = SystemClock.elapsedRealtime() / 60000L;
        String model = Build.MODEL == null ? "Unknown" : Build.MODEL.replace("\\", "\\\\").replace("\"", "\\\"");
        String manufacturer = Build.MANUFACTURER == null ? "Unknown" : Build.MANUFACTURER.replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"device\":\"" + manufacturer + " " + model + "\","
                + "\"android\":\"" + Build.VERSION.RELEASE + "\","
                + "\"sdk\":" + Build.VERSION.SDK_INT + ","
                + "\"batteryPercent\":" + percent + ","
                + "\"charging\":" + charging + ","
                + "\"uptimeMinutes\":" + uptimeMinutes + "}";
    }

    private void handle(Socket socket) {
        try {
            socket.setSoTimeout(5000);
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
            String request = reader.readLine();
            if (request == null) { socket.close(); return; }
            String[] parts = request.split(" ");
            String path = parts.length > 1 ? parts[1] : "/";
            String body;
            int status = 200;
            if ("/".equals(path)) {
                body = "{\"service\":\"E.V. Server 2\",\"status\":\"online\"}";
            } else if ("/api/status".equals(path)) {
                body = "{\"name\":\"E.V. Server 2\",\"status\":\"online\",\"apiVersion\":2}";
            } else if ("/api/device".equals(path)) {
                body = deviceInfoJson();
            } else {
                status = 404;
                body = "{\"error\":\"not_found\"}";
            }
            while (true) {
                String header = reader.readLine();
                if (header == null || header.length() == 0) break;
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            OutputStream out = socket.getOutputStream();
            String reason = status == 200 ? "OK" : "Not Found";
            String headers = "HTTP/1.1 " + status + " " + reason
                    + "\r\nContent-Type: application/json; charset=utf-8"
                    + "\r\nContent-Length: " + bytes.length
                    + "\r\nConnection: close"
                    + "\r\nAccess-Control-Allow-Origin: *\r\n\r\n";
            out.write(headers.getBytes(StandardCharsets.US_ASCII));
            out.write(bytes);
            out.flush();
        } catch (Exception e) {
            Log.w("EVServer", "Client request failed", e);
        } finally {
            try { socket.close(); } catch (Exception ignored) { }
        }
    }

    private void closeServerSocket() {
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) { }
        serverSocket = null;
    }

    @Override public void onDestroy() {
        stopping = true;
        running = false;
        closeServerSocket();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
