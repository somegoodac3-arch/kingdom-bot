package com.kingdombot.tablet;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native E.V. command hub. All actions are routed to RallyMax's existing on-device modules. */
public class EvControlActivity extends Activity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(5, 12, 28));
        getWindow().setNavigationBarColor(Color.rgb(5, 12, 28));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(28));
        page.setBackgroundColor(Color.rgb(5, 12, 28));
        scroll.addView(page);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("RALLYMAX  /  BUILT-IN ASSISTANT");
        eyebrow.setTextColor(Color.rgb(91, 190, 255));
        eyebrow.setTextSize(11);
        eyebrow.setTypeface(null, Typeface.BOLD);
        page.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("E.V. CONTROL");
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, dp(7), 0, dp(4));
        page.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Your native command hub. Choose a tool below; RallyMax will open its on-device feature and ask before actions that affect the game.");
        intro.setTextColor(Color.rgb(175, 197, 225));
        intro.setTextSize(13);
        intro.setPadding(0, 0, 0, dp(18));
        page.addView(intro);

        addSection(page, "SCREEN INTELLIGENCE");
        addAction(page, "LIVE SCREEN SCAN", "Read the current game screen with Android screen-capture permission.", "live_ocr");
        addAction(page, "SCAN A SCREENSHOT", "Run on-device text recognition on an image you choose.", "screenshot_ocr");
        addAction(page, "ONLINE AI COMMANDER", "Ask the configured Gemini service to analyze the latest scan.", "ai_online");
        addAction(page, "OFFLINE AI COMMANDER", "Get local suggestions from the latest OCR without internet.", "ai_offline");

        addSection(page, "KINGDOM TOOLS");
        addAction(page, "KINGDOM TASKS", "Track resources, construction and research.", "kingdom");
        addAction(page, "TROOPS", "Track training, hospitals and army tasks.", "troops");
        addAction(page, "QUESTS & EVENTS", "Track daily, guild and VIP goals.", "quests");
        addAction(page, "GUILD", "Track gifts, help requests and community tasks.", "guild");
        addAction(page, "SHIELD REMINDER", "Set a local reminder for shield expiry.", "shield");

        addSection(page, "AUTOMATION — APPROVAL REQUIRED");
        addAction(page, "TAP MACROS", "Review and save coordinate-based macro steps.", "macro");
        addAction(page, "AI TARGET TAP", "Find a visible OCR label; confirm before tapping.", "target_tap");
        addAction(page, "START SAFE AUTO PILOT", "Only eligible, clearly verified actions are considered.", "autopilot");
        addAction(page, "MASTER STOP", "Immediately stop active macros and Auto Pilot taps.", "stop");

        addSection(page, "CONNECTED DEVICES — E.V. ANYWHERE");
        addAction(page, "CONNECT THIS TABLET", "Pair this tablet with your OPPO-hosted or cloud E.V. server.", "server_connect");
        addAction(page, "CHECK DEVICE STATUS", "Fetch the latest online/offline status from the shared server.", "server_status");

        addSection(page, "APP");
        addAction(page, "CHANGE THEME", "Choose RallyMax's accent color.", "theme");

        TextView foot = new TextView(this);
        foot.setText("E.V. runs locally inside RallyMax. Screen capture and Accessibility require your Android permission. Online AI requires internet and a configured service. Device pairing is not enabled yet.");
        foot.setTextColor(Color.rgb(140, 160, 188));
        foot.setTextSize(11);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(dp(8), dp(22), dp(8), dp(8));
        foot.setText("E.V. local tools work on this device. The server connection shares status and reports; remote phone control is not enabled yet. Screen capture and Accessibility require Android permission.");\n        page.addView(foot, new LinearLayout.LayoutParams(-1, -2));

        setContentView(scroll);
    }

    private void addSection(LinearLayout page, String label) {
        TextView heading = new TextView(this);
        heading.setText(label);
        heading.setTextColor(Color.rgb(91, 190, 255));
        heading.setTextSize(11);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(dp(2), dp(20), 0, dp(9));
        page.addView(heading);
    }

    private void addAction(LinearLayout page, String title, String description, String action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(13));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(16, 34, 60));
        background.setCornerRadius(dp(15));
        background.setStroke(dp(1), Color.rgb(43, 75, 112));
        card.setBackground(background);

        TextView name = new TextView(this);
        name.setText(title);
        name.setTextColor(Color.WHITE);
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        card.addView(name);

        TextView detail = new TextView(this);
        detail.setText(description);
        detail.setTextColor(Color.rgb(166, 188, 218));
        detail.setTextSize(12);
        detail.setPadding(0, dp(4), 0, 0);
        card.addView(detail);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        page.addView(card, params);
        if ("server_connect".equals(action)) {
            card.setOnClickListener(v -> showServerSetup());
            return;
        }
        if ("server_status".equals(action)) {
            card.setOnClickListener(v -> showServerStatus());
            return;
        }
        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            intent.putExtra("ev_action", action);
            startActivity(intent);
            finish();
        });
    }


    private void showServerSetup() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), 0);
        android.widget.EditText url = new android.widget.EditText(this);
        url.setSingleLine(true);
        url.setHint("https://your-secure-server.example");
        url.setText(new EvServerClient(this).baseUrl());
        form.addView(url);
        android.widget.EditText code = new android.widget.EditText(this);
        code.setSingleLine(true);
        code.setHint("One-time enrollment code");
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(code);
        new android.app.AlertDialog.Builder(this).setTitle("Connect to E.V. Anywhere")
            .setMessage("Enter the server URL and enrollment code created on your OPPO/cloud server. Use HTTPS for remote access.")
            .setView(form)
            .setPositiveButton("PAIR TABLET", (d, w) -> {
                new EvServerClient(this).configure(url.getText().toString(), code.getText().toString(),
                    (result, error) -> runOnUiThread(() -> {
                        if (error != null) new android.app.AlertDialog.Builder(this).setTitle("Connection failed").setMessage(error).setPositiveButton("OK", null).show();
                        else new android.app.AlertDialog.Builder(this).setTitle("Tablet paired").setMessage("This tablet received its own device token. You can now check the shared device list.").setPositiveButton("OK", null).show();
                    }));
            }).setNegativeButton("CANCEL", null).show();
    }

    private void showServerStatus() {
        EvServerClient client = new EvServerClient(this);
        client.heartbeat((beat, error) -> {
            if (error != null) {
                runOnUiThread(() -> new android.app.AlertDialog.Builder(this).setTitle("E.V. server unavailable").setMessage(error).setPositiveButton("OK", null).show());
                return;
            }
            client.devices((result, deviceError) -> runOnUiThread(() -> {
                if (deviceError != null) {
                    new android.app.AlertDialog.Builder(this).setTitle("Could not load devices").setMessage(deviceError).setPositiveButton("OK", null).show();
                    return;
                }
                org.json.JSONArray devices = result.optJSONArray("devices");
                StringBuilder report = new StringBuilder();
                if (devices != null) for (int i = 0; i < devices.length(); i++) {
                    org.json.JSONObject item = devices.optJSONObject(i);
                    if (item == null) continue;
                    report.append(item.optString("name", item.optString("device_id")))
                        .append("  •  ").append(item.optString("connection", "unknown"))
                        .append("  •  ").append(item.optString("role", "")).append("\\n");
                }
                if (report.length() == 0) report.append("No devices enrolled yet.");
                new android.app.AlertDialog.Builder(this).setTitle("E.V. device status").setMessage(report.toString()).setPositiveButton("OK", null).show();
            }));
        });
    }
}