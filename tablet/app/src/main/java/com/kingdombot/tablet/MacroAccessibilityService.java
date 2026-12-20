package com.kingdombot.tablet;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class MacroAccessibilityService extends AccessibilityService {
    private static MacroAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<float[]> points = new ArrayList<>();
    private boolean running;
    private boolean gameForeground;
    private int index, delayMs = 1000;
    @Override public void onServiceConnected() { super.onServiceConnected(); instance = this; gameForeground=false; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && event.getEventType() != AccessibilityEvent.TYPE_WINDOWS_CHANGED)) return;
        CharSequence packageName = event.getPackageName();
        if (packageName == null) return;
        String pkg = packageName.toString().toLowerCase(java.util.Locale.ROOT);
        String game = null;
        if (pkg.contains("township")) game = "Township";
        else if (pkg.contains("lordsmobile") || pkg.contains("lords.mobile")) game = "Lords Mobile";
        else {
            try {
                CharSequence label = getPackageManager().getApplicationLabel(
                    getPackageManager().getApplicationInfo(pkg, 0));
                String name = label.toString().toLowerCase(java.util.Locale.ROOT);
                if (name.contains("township")) game = "Township";
                else if (name.contains("lords mobile")) game = "Lords Mobile";
            } catch (PackageManager.NameNotFoundException ignored) {}
        }
        if (game != null) {
            gameForeground=true;
            SharedPreferences prefs = getSharedPreferences("rallymax", MODE_PRIVATE);
            String previous = prefs.getString("selected_game", "Lords Mobile");
            if (!game.equals(previous)) stopMacro();
            prefs.edit()
                .putString("selected_game", game)
                .putString("active_game_package", pkg)
                .putLong("last_game_detected", System.currentTimeMillis())
                .apply();
        } else {
            gameForeground=false;
            if (running) {
                // Never continue coordinate taps after the user leaves a recognized game.
                stopMacro();
            }
        }
    }
    @Override public void onInterrupt() { gameForeground=false; stopMacro(); }
    @Override public void onDestroy() { gameForeground=false; stopMacro(); if (instance == this) instance = null; super.onDestroy(); }
    public static boolean isEnabled() { return instance != null; }
    public static boolean isGameForeground() { return instance != null && instance.gameForeground; }
    public static boolean start(String plan, int delay) { return instance != null && instance.begin(plan, delay); }
    public static void stop() { if (instance != null) instance.stopMacro(); }
    public static boolean tapAt(float x, float y) {
        return instance != null && instance.gameForeground && instance.dispatchSingleTap(x, y);
    }
    private boolean dispatchSingleTap(float x, float y) {
        if (!gameForeground || running || x < 0 || y < 0 ||
            x >= getResources().getDisplayMetrics().widthPixels ||
            y >= getResources().getDisplayMetrics().heightPixels) return false;
        Path path = new Path(); path.moveTo(x, y);
        GestureDescription gesture = new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, 80)).build();
        return dispatchGesture(gesture, null, null);
    }
    private boolean begin(String plan, int delay) {
        if (!gameForeground) return false;
        points.clear();
        for (String line : plan.split("\\r?\\n")) {
            String[] xy = line.trim().split(",");
            if (xy.length != 2) continue;
            try {
                float x = Float.parseFloat(xy[0].trim()), y = Float.parseFloat(xy[1].trim());
                if (x >= 0 && y >= 0 && x < getResources().getDisplayMetrics().widthPixels && y < getResources().getDisplayMetrics().heightPixels) points.add(new float[]{x,y});
            } catch (NumberFormatException ignored) {}
        }
        if (points.isEmpty() || running) return false;
        delayMs = Math.max(100, Math.min(delay, 10000)); index = 0; running = true;
        tapNext(); return true;
    }
    private void tapNext() {
        if (!running) return;
        if (index >= points.size()) { running = false; Toast.makeText(this,"Macro finished",Toast.LENGTH_SHORT).show(); return; }
        float[] p = points.get(index++);
        Path path = new Path(); path.moveTo(p[0],p[1]);
        GestureDescription gesture = new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,70)).build();
        if (!dispatchGesture(gesture,new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription g) { if (running) handler.postDelayed(() -> tapNext(),delayMs); }
            @Override public void onCancelled(GestureDescription g) { stopMacro(); }
        },null)) stopMacro();
    }
    private void stopMacro() { running=false; handler.removeCallbacksAndMessages(null); }
}