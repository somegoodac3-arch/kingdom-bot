package com.kingdombot.tablet;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status, delayLabel;
    private final List<ResolveInfo> lordsApps = new ArrayList<>();
    private SharedPreferences prefs;
    private int actionDelay = 1000;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kingdom_bot", MODE_PRIVATE);
        actionDelay = prefs.getInt("action_delay_ms", 1000);
        getWindow().setStatusBarColor(Color.rgb(18,24,39));
        getWindow().setNavigationBarColor(Color.rgb(18,24,39));
        buildUi();
        findLordsApps();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(24),dp(18),dp(28)); root.setBackgroundColor(Color.rgb(12,18,32));
        scroll.addView(root); setContentView(scroll);
        TextView title = new TextView(this); title.setText("KINGDOM BOT"); title.setTextColor(Color.WHITE); title.setTextSize(27); title.setTypeface(null,Typeface.BOLD); root.addView(title);
        TextView sub = new TextView(this); sub.setText("TABLET COMMAND CENTER  •  Android 16"); sub.setTextColor(Color.rgb(153,174,205)); sub.setTextSize(12); sub.setPadding(0,dp(5),0,dp(18)); root.addView(sub);
        status = new TextView(this); status.setText("Ready · Choose a game copy to launch"); status.setTextColor(Color.rgb(151,225,185)); status.setTextSize(14); status.setPadding(dp(12),dp(12),dp(12),dp(12)); status.setBackgroundColor(Color.rgb(25,43,53)); root.addView(status);
        heading("GAME ACCOUNTS");
        addButton("LAUNCH ORIGINAL LORDS MOBILE", () -> launchLord(0));
        addButton("OPEN CLONED LORDS MOBILE (ONEPLUS)", this::openCloneHelp);
        addButton("RESCAN INSTALLED GAME COPIES", this::findLordsApps);
        heading("AUTOMATION SETTINGS");
        delayLabel = new TextView(this); delayLabel.setText("Delay between actions: "+actionDelay+" ms"); delayLabel.setTextColor(Color.WHITE); delayLabel.setTextSize(15); root.addView(delayLabel);
        SeekBar delay = new SeekBar(this); delay.setMax(5000); delay.setProgress(actionDelay); root.addView(delay);
        TextView hint = new TextView(this); hint.setText("Default: 1000 ms (1 second). This saves the preferred delay for future approved macros; it does not itself run game actions."); hint.setTextColor(Color.rgb(170,185,207)); hint.setTextSize(12); hint.setPadding(0,dp(4),0,dp(8)); root.addView(hint);
        delay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int value,boolean user) { actionDelay=Math.max(100,value); delayLabel.setText("Delay between actions: "+actionDelay+" ms"); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { prefs.edit().putInt("action_delay_ms",actionDelay).apply(); }
        });
        heading("COMMAND MODULES");
        module("Kingdom", "Buildings, resources and collection tracking");
        module("Troops", "Army notes and training checklist");
        module("Quests", "Mission checklist and progress notes");
        module("Guild", "Guild activity and reminders");
        module("Shields", "Create a shield expiry reminder");
        module("Macros", "Delay preference saved; actual game actions still need an approved macro and visible screen");
        module("OCR Scanner", "OCR automation is not yet implemented in this starter build");
        module("AI Commander", "AI command execution is not yet implemented in this starter build");
        heading("UPDATES");
        addButton("CHECK FOR APK UPDATES", () -> openUrl("https://github.com/somegoodac3-arch/kingdom-bot/actions"));
        addButton("VIEW PROJECT / RELEASES", () -> openUrl("https://github.com/somegoodac3-arch/kingdom-bot/releases"));
        heading("IMPORTANT");
        TextView note = new TextView(this);
        note.setText("OnePlus App Cloner may keep the clone in a separate profile that ordinary Android apps cannot query or launch. Use the OnePlus clone icon in the app drawer. This app cannot embed the game or guarantee invisible background automation of two game copies.");
        note.setTextColor(Color.rgb(190,201,220)); note.setTextSize(13); note.setPadding(dp(4),dp(4),dp(4),dp(10)); root.addView(note);
    }
    private void heading(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.rgb(112,180,255)); t.setTextSize(13); t.setTypeface(null,Typeface.BOLD); t.setPadding(0,dp(22),0,dp(9)); root.addView(t);
    }
    private void addButton(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(14); b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38,76,125)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(54)); p.bottomMargin=dp(9); root.addView(b,p); b.setOnClickListener(v -> action.run());
    }
    private void module(String name, String desc) {
        TextView t = new TextView(this); t.setText(name+"\n"+desc); t.setTextColor(Color.WHITE); t.setTextSize(15); t.setPadding(dp(14),dp(13),dp(14),dp(13)); t.setBackgroundColor(Color.rgb(27,37,56));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(8); root.addView(t,p);
    }
    private void findLordsApps() {
        lordsApps.clear();
        Intent query = new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = pm.queryIntentActivities(query,0);
        for (ResolveInfo r: all) {
            String label = String.valueOf(r.loadLabel(pm)).toLowerCase(Locale.ROOT);
            String pkg = r.activityInfo.packageName.toLowerCase(Locale.ROOT);
            if (label.contains("lords mobile") || pkg.contains("lordsmobile")) lordsApps.add(r);
        }
        Collections.sort(lordsApps,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
        status.setText(lordsApps.size()+" Lords Mobile launcher entr"+(lordsApps.size()==1?"y":"ies")+" visible in this Android profile.");
    }
    private void launchLord(int index) {
        if (lordsApps.isEmpty()) { findLordsApps(); Toast.makeText(this,"Original Lords Mobile was not detected. Open it once, then rescan.",Toast.LENGTH_LONG).show(); return; }
        ResolveInfo r = lordsApps.get(0);
        Intent launch = new Intent(Intent.ACTION_MAIN); launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(r.activityInfo.packageName,r.activityInfo.name); launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(launch); status.setText("Launching "+r.loadLabel(getPackageManager())); }
        catch(Exception e) { Toast.makeText(this,"Could not launch game: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    private void openCloneHelp() {
        new AlertDialog.Builder(this).setTitle("OnePlus cloned game")
          .setMessage("OnePlus App Cloner stores its copy in a separate profile. Android does not expose that clone as a normal app to this app. Open the cloned Lords Mobile icon directly from your app drawer, then use split-screen with Kingdom Bot as needed.")
          .setPositiveButton("OK",null).show();
    }
    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch(Exception e) { Toast.makeText(this,"Could not open link.",Toast.LENGTH_SHORT).show(); }
    }
}
