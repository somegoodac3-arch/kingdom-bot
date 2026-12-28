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
        if (!normalized.startsWith("https://")) {
            callback.done(null, "Use an HTTPS address for the server. For the OPPO host, put it behind a secure HTTPS tunnel or reverse proxy.");
            return;
        }
        new Thread(() -> {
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
        }, "EV-Server-Pair").start();
    }

