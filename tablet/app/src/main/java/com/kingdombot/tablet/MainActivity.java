package com.kingdombot.tablet;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status;
    private final List<ResolveInfo> lordsApps = new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
        addButton("LAUNCH CLONED LORDS MOBILE", () -> launchLord(1));
        addButton("RESCAN INSTALLED GAME COPIES", this::findLordsApps);
        heading("COMMAND MODULES");
        module("Kingdom", "Buildings, resources and collection tracking");
        module("Troops", "Army notes and training checklist");
        module("Quests", "Mission checklist and progress notes");
        module("Guild", "Guild activity and reminders");
        module("Shields", "Create a shield expiry reminder");
        module("Macros", "Save tap/swipe plans; execution requires visible screen and approval");
        module("OCR Scanner", "Screen reading can be added with Android screen-capture permission");
        module("AI Commander", "Command planning interface; no cloud AI key configured");
        heading("IMPORTANT");
        TextView note = new TextView(this);
        note.setText("This starter build launches installed game copies and provides a module dashboard. It does not embed Lords Mobile or automate both games invisibly. Android controls app launching and split-screen; game interaction needs the game visible and your approval.");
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
            if (label.contains("lords mobile") || pkg.contains("lordsmobile") || pkg.contains("lordsmobile")) lordsApps.add(r);
        }
        Collections.sort(lordsApps,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
        status.setText(lordsApps.size()+" Lords Mobile launcher entr"+(lordsApps.size()==1?"y":"ies")+" detected. Original and clone may appear as separate entries.");
    }
    private void launchLord(int index) {
        if (lordsApps.isEmpty()) { findLordsApps(); Toast.makeText(this,"No Lords Mobile copy detected. Check that both copies are installed and visible in the app drawer.",Toast.LENGTH_LONG).show(); return; }
        if (lordsApps.size()==1 && index==1) { Toast.makeText(this,"Only one launcher entry detected. Open your cloned copy once, then rescan.",Toast.LENGTH_LONG).show(); return; }
        int chosen = Math.min(index,lordsApps.size()-1);
        ResolveInfo r = lordsApps.get(chosen);
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(r.activityInfo.packageName,r.activityInfo.name);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(launch); status.setText("Launching "+r.loadLabel(getPackageManager())); }
        catch(Exception e) { Toast.makeText(this,"Could not launch this game copy: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
}
