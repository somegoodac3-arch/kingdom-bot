package com.kingdombot.tablet;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;

public class UpdateCheckWorker extends Worker {
    private static final String RELEASE_API =
        "https://api.github.com/repos/somegoodac3-arch/kingdom-bot/releases/latest";

    public UpdateCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void schedule(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
            UpdateCheckWorker.class, 12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "kingdom_bot_background_update_check",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            request);
    }

    @NonNull @Override public Result doWork() {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(RELEASE_API);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "KingdomBot-Android-Updater");
            int code = connection.getResponseCode();
            if (code == 404) return Result.success(); // No GitHub release published yet.
            if (code < 200 || code >= 300) return Result.retry();

            StringBuilder raw = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) raw.append(line);
            }
            JSONObject release = new JSONObject(raw.toString());
            if (release.optBoolean("draft", false) || release.optBoolean("prerelease", false))
                return Result.success();

            String tag = release.optString("tag_name", "").trim();
            String current = BuildConfig.VERSION_NAME;
            if (tag.startsWith("v") || tag.startsWith("V")) tag = tag.substring(1);
            if (tag.isEmpty() || tag.equals(current)) return Result.success();

            android.content.SharedPreferences prefs = getApplicationContext()
                .getSharedPreferences("kingdom_bot", Context.MODE_PRIVATE);
            if (tag.equals(prefs.getString("update_downloaded_tag", "")))
                return Result.success();

            JSONArray assets = release.optJSONArray("assets");
            if (assets == null) return Result.success();
            String apkUrl = null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                String name = asset.optString("name", "");
                if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) {
                    apkUrl = asset.optString("browser_download_url", null);
                    if (apkUrl != null && !apkUrl.isEmpty()) break;
                }
            }
            if (apkUrl == null || apkUrl.isEmpty()) return Result.success();

            DownloadManager manager = (DownloadManager) getApplicationContext()
                .getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) return Result.retry();
            String safeTag = tag.replaceAll("[^A-Za-z0-9._-]", "_");
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(apkUrl));
            request.setTitle("Kingdom Bot update " + tag);
            request.setDescription("APK download complete: tap the notification to install.");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS, "KingdomBot-" + safeTag + ".apk");
            manager.enqueue(request);
            prefs.edit().putString("update_downloaded_tag", tag).apply();
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
