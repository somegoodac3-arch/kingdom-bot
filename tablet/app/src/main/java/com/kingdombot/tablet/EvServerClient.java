package com.kingdombot.tablet;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Small authenticated client for the E.V. Anywhere API. Never performs device actions itself. */
public final class EvServerClient {
    private static final String PREFS = "ev_server";
    private final Context context;

    public EvServerClient(Context context) { this.context = context.getApplicationContext(); }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String baseUrl() { return prefs().getString("base_url", ""); }
    public boolean isPaired() {
        return !baseUrl().isEmpty() && !prefs().getString("device_token", "").isEmpty();
    }

    public void configure(String url, String enrollmentCode, Callback callback) {
        String normalized = url == null ? "" : url.trim().replaceAll("/+$", "");
        if (!(normalized.startsWith("https://") || normalized.matches("http://(10\\.|192\\.168\\.|172\\.(1[6-9]|2[0-9]|3[01])\\.|127\\.0\\.0\\.1).*"))) {
            callback.done(null, "Use HTTPS for remote access. HTTP is allowed only for private LAN addresses.");
            return;
        }
        try {
            JSONObject body = new JSONObject();
            body.put("device_id", "rallymax-tablet");
            body.put("name", "Android 16 Tablet");
            body.put("role", "dashboard");
            body.put("enrollment_code", enrollmentCode);
            JSONObject result = request(normalized + "/v1/devices/register", "POST", null, body);
            String token = result.optString("device_token", "");
            if (token.isEmpty()) throw new IOException("Server did not return a device token.");
            prefs().edit().putString("base_url", normalized).putString("device_token", token).apply();
            callback.done(result, null);
        } catch (Exception e) { callback.done(null, message(e)); }
    }

    public void heartbeat(Callback callback) {
        JSONObject body = new JSONObject();
        try { body.put("state", "online"); body.put("metadata", new JSONObject().put("client", "RallyMax").put("platform", "Android")); }
        catch (Exception ignored) {}
        call("/v1/heartbeat", "POST", body, callback);
    }

    public void devices(Callback callback) { call("/v1/devices", "GET", null, callback); }

    private void call(String path, String method, JSONObject body, Callback callback) {
        new Thread(() -> {
            try {
                if (!isPaired()) throw new IOException("Connect this tablet to the E.V. server first.");
                JSONObject result = request(baseUrl() + path, method,
                    prefs().getString("device_token", ""), body);
                callback.done(result, null);
            } catch (Exception e) { callback.done(null, message(e)); }
        }, "EV-Server-IO").start();
    }

    private JSONObject request(String endpoint, String method, String token, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        if (token != null) connection.setRequestProperty("Authorization", "Bearer " + token);
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = connection.getResponseCode();
        InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) text.append(line);
        }
        connection.disconnect();
        JSONObject parsed = text.length() == 0 ? new JSONObject() : new JSONObject(text.toString());
        if (code < 200 || code >= 300) throw new IOException(parsed.optString("detail", "Server returned HTTP " + code));
        return parsed;
    }

    private String message(Exception e) { return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
    public interface Callback { void done(JSONObject result, String error); }
}
