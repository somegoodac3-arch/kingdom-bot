package com.kingdombot.tablet;

import android.app.Activity;
import android.media.projection.MediaProjectionManager;
import android.app.AlertDialog;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;
import android.provider.Settings;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import android.content.SharedPreferences;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status, delayLabel;
    private final List<ResolveInfo> lordsApps = new ArrayList<>();
    private SharedPreferences prefs;
    private int actionDelay = 1000;
    private final ExecutorService aiExecutor=Executors.newSingleThreadExecutor();
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    private static final int PICK_OCR_IMAGE = 4102;
    private static final int PICK_OCR_FOLDER = 4103;
    private static final int CAPTURE_SCREEN = 4104;

    private static final String[] KINGDOM = {"Collect available resources", "Check construction queue", "Check research queue", "Review building upgrades", "Check resource production"};
    private static final String[] TROOPS = {"Check troop training queue", "Review hospital capacity", "Check infirmary wounded", "Review army composition", "Check familiar training"};
    private static final String[] QUESTS = {"Complete admin quests", "Complete guild quests", "Complete VIP quests", "Check daily quests", "Claim available rewards"};
    private static final String[] GUILD = {"Check guild gifts", "Review guild help requests", "Check guild fest tasks", "Review guild event schedule", "Send a guild message"};
    private static final String[] SHIELDS = {"Check current shield status", "Record shield expiry time", "Prepare next shield", "Verify shield before logging off"};
    private static final String[] MACROS = {"Open Lords Mobile manually", "Keep the game visible while testing", "Confirm each action before running", "Use the saved action delay"};
    
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kingdom_bot", MODE_PRIVATE);
        actionDelay = prefs.getInt("action_delay_ms", 1000);
        getWindow().setStatusBarColor(Color.rgb(18,24,39));
        getWindow().setNavigationBarColor(Color.rgb(18,24,39));
        buildUi();
        findLordsApps();
        requestNotificationPermission();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 5101);
        }
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(24),dp(18),dp(28)); root.setBackgroundColor(Color.rgb(12,18,32));
        if (Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener((v,insets) -> { v.setPadding(dp(18),dp(24)+insets.getSystemWindowInsetTop(),dp(18),dp(28)+insets.getSystemWindowInsetBottom()); return insets; });
        scroll.addView(root); setContentView(scroll);
        TextView title = new TextView(this); title.setText("KINGDOM BOT"); title.setTextColor(Color.WHITE); title.setTextSize(27); title.setTypeface(null,Typeface.BOLD); root.addView(title);
        TextView sub = new TextView(this); sub.setText("TABLET COMMAND CENTER  •  Android 16"); sub.setTextColor(Color.rgb(153,174,205)); sub.setTextSize(12); sub.setPadding(0,dp(5),0,dp(18)); root.addView(sub);
        status = new TextView(this); status.setText("Ready · Choose a game copy to launch"); status.setTextColor(Color.rgb(151,225,185)); status.setTextSize(14); status.setPadding(dp(12),dp(12),dp(12),dp(12)); status.setBackgroundColor(Color.rgb(25,43,53)); root.addView(status);
        heading("SINGLE ACCOUNT");
        addButton("LAUNCH LORDS MOBILE", () -> launchLord(0));
        addButton("RESCAN LORDS MOBILE", this::findLordsApps);
        heading("AUTOMATION SETTINGS");
        delayLabel = new TextView(this); delayLabel.setText("Delay between actions: "+actionDelay+" ms"); delayLabel.setTextColor(Color.WHITE); delayLabel.setTextSize(15); root.addView(delayLabel);
        SeekBar delay = new SeekBar(this); delay.setMax(5000); delay.setProgress(actionDelay); root.addView(delay);
        TextView hint = new TextView(this); hint.setText("Saved delay preference for future approved, visible-screen macros. It does not run taps by itself."); hint.setTextColor(Color.rgb(170,185,207)); hint.setTextSize(12); hint.setPadding(0,dp(4),0,dp(8)); root.addView(hint);
        delay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int value,boolean user) { actionDelay=Math.max(100,value); delayLabel.setText("Delay between actions: "+actionDelay+" ms"); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { prefs.edit().putInt("action_delay_ms",actionDelay).apply(); }
        });
        heading("COMMAND MODULES");
        module("Kingdom", "Persistent building and resource checklist", () -> openChecklist("Kingdom", KINGDOM));
        module("Troops", "Persistent army and training checklist", () -> openChecklist("Troops", TROOPS));
        module("Quests", "Persistent quest checklist", () -> openChecklist("Quests", QUESTS));
        module("Guild", "Persistent guild activity checklist", () -> openChecklist("Guild", GUILD));
        module("Shields", "Shield safety checklist and expiry note", this::openShield);
        module("Macros", "Save coordinate taps for visible-screen execution", this::openMacro);
        addButton("RUN SAVED VISIBLE-SCREEN MACRO", this::confirmRunMacro);
        addButton("STOP MACRO", () -> { MacroAccessibilityService.stop(); status.setText("Macro stop requested."); });
        module("OCR Scanner", "Live screen scanning; frames are processed in memory, not saved", this::showOcrStatus);
        addButton("START BUILT-IN LIVE AUTO OCR", this::startLiveCapture);
        addButton("STOP LIVE AUTO OCR", () -> { stopService(new Intent(this, ScreenScanService.class)); status.setText("Live OCR stopped."); });
        module("AI Commander", "Online Gemini AI plus offline on-device rule-based assistant", this::showAiStatus);
        addButton("SET ONLINE AI API KEY", this::setOnlineAiKey);
        addButton("ASK ONLINE AI", this::askOnlineAi);
        addButton("ASK OFFLINE AI", this::showAiStatus);
        heading("UPDATES");
        addButton("CHECK FOR APK UPDATES", () -> openUrl("https://github.com/somegoodac3-arch/kingdom-bot/actions"));
        addButton("VIEW PROJECT / RELEASES", () -> openUrl("https://github.com/somegoodac3-arch/kingdom-bot/releases"));
        heading("IMPORTANT");
        TextView note = new TextView(this);
        note.setText("Single-account mode. Built-in live OCR uses Android screen-capture permission and processes frames in memory; it does not save screenshot files. Stop scanning any time. Macros tap only saved coordinates after your confirmation; the game must remain visible for coordinate taps.");
        note.setTextColor(Color.rgb(190,201,220)); note.setTextSize(13); note.setPadding(dp(4),dp(4),dp(4),dp(10)); root.addView(note);
    }
    private void heading(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.rgb(112,180,255)); t.setTextSize(13); t.setTypeface(null,Typeface.BOLD); t.setPadding(0,dp(22),0,dp(9)); root.addView(t);
    }
    private void addButton(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(14); b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38,76,125)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(54)); p.bottomMargin=dp(9); root.addView(b,p); b.setOnClickListener(v -> action.run());
    }
    private void module(String name, String desc, Runnable action) {
        TextView t = new TextView(this); t.setText(name+"\n"+desc+"\n\nTAP TO OPEN  ›"); t.setTextColor(Color.WHITE); t.setTextSize(15); t.setPadding(dp(14),dp(13),dp(14),dp(13)); t.setBackgroundColor(Color.rgb(27,37,56));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(8); root.addView(t,p); t.setOnClickListener(v -> action.run());
    }
    private void openChecklist(String name, String[] tasks) {
        boolean[] checked = new boolean[tasks.length];
        for (int i=0;i<tasks.length;i++) checked[i]=prefs.getBoolean("task_"+name+"_"+i,false);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(name+" checklist")
            .setMultiChoiceItems(tasks,checked,(d,which,isChecked)->prefs.edit().putBoolean("task_"+name+"_"+which,isChecked).apply())
            .setPositiveButton("DONE",null)
            .setNeutralButton("RESET", (d,w)->{
                SharedPreferences.Editor e=prefs.edit();
                for(int i=0;i<tasks.length;i++) e.remove("task_"+name+"_"+i);
                e.apply(); openChecklist(name,tasks);
            }).create();
        dialog.show();
    }
    private void openShield() {
        EditText minutes = new EditText(this); minutes.setInputType(2); minutes.setHint("Minutes until shield expires");
        new AlertDialog.Builder(this).setTitle("Shield expiry reminder")
            .setMessage("Set a local notification reminder.")
            .setView(minutes).setPositiveButton("SET REMINDER",(d,w)->{
                try {
                    int mins=Integer.parseInt(minutes.getText().toString().trim());
                    if(mins<1 || mins>10080) throw new IllegalArgumentException();
                    long when=System.currentTimeMillis()+mins*60000L;
                    Intent alarm=new Intent(this,ShieldAlarmReceiver.class);
                    PendingIntent pi=PendingIntent.getBroadcast(this,7001,alarm,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                    AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
                    if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
                    else if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
                    else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);
                    Toast.makeText(this,"Shield reminder scheduled",Toast.LENGTH_LONG).show();
                } catch(Exception e) { Toast.makeText(this,"Enter 1 to 10080 minutes.",Toast.LENGTH_LONG).show(); }
            }).setNegativeButton("CANCEL",null).show();
    }
    private void openMacro() {
        EditText steps = new EditText(this); steps.setMinLines(4); steps.setGravity(48); steps.setHint("Example:\n120,450\n680,900\nOne x,y tap per line");
        steps.setText(prefs.getString("macro_plan",""));
        new AlertDialog.Builder(this).setTitle("Macro plan")
            .setMessage("Enter screen coordinates as x,y (one tap per line). Save, enable Kingdom Bot in Accessibility settings, then press RUN and confirm. Keep Lords Mobile visible.")
            .setView(steps).setPositiveButton("SAVE PLAN",(d,w)->{
                prefs.edit().putString("macro_plan",steps.getText().toString()).apply();
                Toast.makeText(this,"Macro plan saved",Toast.LENGTH_SHORT).show();
            }).setNeutralButton("ENABLE ACCESSIBILITY",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton("CANCEL",null).show();
    }
    private void confirmRunMacro() {
        String plan=prefs.getString("macro_plan","");
        if(plan.trim().isEmpty()) { Toast.makeText(this,"Save a coordinate macro first.",Toast.LENGTH_LONG).show(); return; }
        if(!MacroAccessibilityService.isEnabled()) { new AlertDialog.Builder(this).setTitle("Enable Accessibility").setMessage("Enable Kingdom Bot in Android Accessibility settings, then return here.").setPositiveButton("OPEN SETTINGS",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("CANCEL",null).show(); return; }
        new AlertDialog.Builder(this).setTitle("Run macro?").setMessage("This will tap saved coordinates with "+actionDelay+" ms delay. Keep Lords Mobile visible. Start now?").setPositiveButton("RUN",(d,w)->{ boolean ok=MacroAccessibilityService.start(plan,actionDelay); Toast.makeText(this,ok?"Macro started":"No valid coordinates or macro already running.",Toast.LENGTH_LONG).show(); }).setNegativeButton("CANCEL",null).show();
    }
    private void showOcrStatus() {
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
        pick.setType("image/*");
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(pick,"Choose a game screenshot"),PICK_OCR_IMAGE);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==CAPTURE_SCREEN && resultCode==RESULT_OK && data!=null) {
            Intent service=new Intent(this,ScreenScanService.class);
            service.putExtra("result_code",resultCode);
            service.putExtra("projection_data",data);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(service); else startService(service);
            status.setText("Live Auto OCR running. Screenshots are processed in memory only.");
            return;
        }
        if(requestCode==PICK_OCR_FOLDER && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            Uri tree=data.getData();
            getContentResolver().takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            prefs.edit().putString("auto_ocr_tree",tree.toString()).apply();
            PeriodicWorkRequest work=new PeriodicWorkRequest.Builder(AutoOcrWorker.class,15,TimeUnit.MINUTES).build();
            WorkManager.getInstance(this).enqueueUniquePeriodicWork("kingdom_auto_ocr",androidx.work.ExistingPeriodicWorkPolicy.UPDATE,work);
            status.setText("Auto OCR enabled for selected folder (runs periodically, about every 15 minutes).");
            Toast.makeText(this,"Auto OCR enabled",Toast.LENGTH_LONG).show();
            return;
        }
        if(requestCode==PICK_OCR_IMAGE && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            try {
                InputImage image=InputImage.fromFilePath(this,data.getData());
                TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
                status.setText("Reading screenshot with on-device OCR...");
                recognizer.process(image).addOnSuccessListener(result -> {
                    StringBuilder out=new StringBuilder();
                    for(Text.TextBlock block:result.getTextBlocks()) out.append(block.getText()).append("\n\n");
                    String found=out.toString().trim();
                    if(found.isEmpty()) found="No readable text found.";
                    final String ocrText=found;
                    prefs.edit().putString("last_ocr_text",ocrText).apply();
                    new AlertDialog.Builder(this).setTitle("OCR result").setMessage(ocrText).setPositiveButton("CLOSE",null).setNeutralButton("COPY",(d,w)->{
                        android.content.ClipboardManager cb=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                        cb.setPrimaryClip(android.content.ClipData.newPlainText("OCR text",ocrText));
                        Toast.makeText(this,"OCR text copied",Toast.LENGTH_SHORT).show();
                    }).show();
                    status.setText("Screenshot OCR complete.");
                }).addOnFailureListener(error -> Toast.makeText(this,"OCR failed: "+error.getMessage(),Toast.LENGTH_LONG).show()).addOnCompleteListener(task -> recognizer.close());
            } catch(Exception e) { Toast.makeText(this,"Could not read image: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
        }
    }
    private void startLiveCapture() {
        MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(),CAPTURE_SCREEN);
    }
    private void chooseAutoOcrFolder() {
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(pick,PICK_OCR_FOLDER);
    }
    private void setOnlineAiKey() {
        EditText key=new EditText(this);
        key.setSingleLine(true);
        key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setHint("Paste Gemini API key");
        key.setText(prefs.getString("gemini_api_key",""));
        new AlertDialog.Builder(this).setTitle("Online AI setup")
            .setMessage("Add your Gemini API key. It is stored on this device. Never share it with anyone.")
            .setView(key)
            .setPositiveButton("SAVE",(d,w)->{
                String value=key.getText().toString().trim();
                if(value.isEmpty()) { prefs.edit().remove("gemini_api_key").apply(); Toast.makeText(this,"Online AI key cleared.",Toast.LENGTH_SHORT).show(); }
                else { prefs.edit().putString("gemini_api_key",value).apply(); Toast.makeText(this,"Online AI key saved on this device.",Toast.LENGTH_SHORT).show(); }
            }).setNegativeButton("CANCEL",null).show();
    }
    private String buildAiPrompt() {
        String ocr=prefs.getString("last_ocr_text","");
        if(ocr.trim().isEmpty()) ocr="No OCR text is available yet. Ask the user to start live OCR or scan a screenshot.";
        return "You are Kingdom Bot AI Commander for Lords Mobile. Analyze the OCR text from the player's current game screen. Give concise, practical, safe next-step suggestions. Do not claim to see information absent from OCR. Do not claim to perform actions. Never invent timers, quantities, troop counts, or coordinates. If screen context is unclear, say what screen or screenshot is needed. Keep actions as suggestions for user approval.\n\nCURRENT OCR TEXT:\n"+ocr;
    }
    private void askOnlineAi() {
        String key=prefs.getString("gemini_api_key","");
        if(key.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Online AI not configured")
                .setMessage("Add a Gemini API key first. Offline AI works without internet or a key.")
                .setPositiveButton("SET KEY",(d,w)->setOnlineAiKey()).setNegativeButton("CANCEL",null).show();
            return;
        }
        status.setText("Online AI is thinking...");
        addAiDialog("Online AI", "Connecting...");
        aiExecutor.execute(()->{
            HttpURLConnection connection=null;
            try {
                String encoded=URLEncoder.encode(key,"UTF-8");
                URL url=new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="+encoded);
                connection=(HttpURLConnection)url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
                JSONObject part=new JSONObject().put("text",buildAiPrompt());
                JSONArray parts=new JSONArray().put(part);
                JSONObject content=new JSONObject().put("parts",parts);
                JSONObject body=new JSONObject().put("contents",new JSONArray().put(content))
                    .put("generationConfig",new JSONObject().put("temperature",0.35).put("maxOutputTokens",700));
                try(OutputStream os=connection.getOutputStream()){ os.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
                int code=connection.getResponseCode();
                InputStream stream=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();
                StringBuilder raw=new StringBuilder();
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
                    String line; while((line=reader.readLine())!=null) raw.append(line);
                }
                JSONObject response=new JSONObject(raw.toString());
                if(code<200||code>=300) {
                    String message=response.optJSONObject("error")!=null?response.getJSONObject("error").optString("message","HTTP "+code):"HTTP "+code;
                    throw new Exception(message);
                }
                JSONArray candidates=response.optJSONArray("candidates");
                if(candidates==null||candidates.length()==0) throw new Exception("AI returned no answer. Try again.");
                JSONObject answerContent=candidates.getJSONObject(0).optJSONObject("content");
                JSONArray answerParts=answerContent==null?null:answerContent.optJSONArray("parts");
                StringBuilder answer=new StringBuilder();
                if(answerParts!=null) for(int i=0;i<answerParts.length();i++) answer.append(answerParts.getJSONObject(i).optString("text",""));
                if(answer.length()==0) throw new Exception("AI returned an empty answer.");
                String result=answer.toString().trim();
                mainHandler.post(()->{
                    status.setText("Online AI response ready.");
                    new AlertDialog.Builder(this).setTitle("Online AI Commander").setMessage(result).setPositiveButton("OK",null).show();
                });
            } catch(Exception e) {
                String error=e.getMessage()==null?"Connection failed":e.getMessage();
                mainHandler.post(()->{
                    status.setText("Online AI unavailable. Offline AI is still ready.");
                    new AlertDialog.Builder(this).setTitle("Online AI error").setMessage(error+"\n\nYou can use ASK OFFLINE AI without internet.").setPositiveButton("USE OFFLINE AI",(d,w)->showAiStatus()).setNegativeButton("CLOSE",null).show();
                });
            } finally { if(connection!=null) connection.disconnect(); }
        });
    }
    private void addAiDialog(String title,String message) {
        // A short status dialog; the completed response is shown when the network request finishes.
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("CLOSE",null).show();
    }
    private void showAiStatus() {
        String text=prefs.getString("last_ocr_text","");
        String lower=text.toLowerCase(Locale.ROOT);
        StringBuilder advice=new StringBuilder("OFFLINE AI COMMANDER\\n\\n");
        if(text.isEmpty()) advice.append("Scan the game screen with Live Auto OCR first, then ask again.");
        else {
            boolean matched=false;
            if(lower.contains("food") || lower.contains("stone") || lower.contains("timber") || lower.contains("ore")) { advice.append("• Resource screen detected: review production and collect available resources.\\n"); matched=true; }
            if(lower.contains("research") || lower.contains("academy")) { advice.append("• Research screen detected: check the active research queue.\\n"); matched=true; }
            if(lower.contains("training") || lower.contains("barracks")) { advice.append("• Troops screen detected: review training queue and hospital capacity.\\n"); matched=true; }
            if(lower.contains("guild")) { advice.append("• Guild screen detected: check gifts and help requests.\\n"); matched=true; }
            if(lower.contains("shield")) { advice.append("• Shield text found: verify expiry and set a reminder.\\n"); matched=true; }
            if(!matched) advice.append("No known screen keywords matched. Review the OCR text manually.\\n");
            advice.append("\\nOCR TEXT:\\n").append(text);
        }
        new AlertDialog.Builder(this).setTitle("Offline AI Commander").setMessage(advice.toString()).setPositiveButton("OK",null).show();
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
          .setMessage("This build is configured for one Lords Mobile account.")
          .setPositiveButton("OK",null).show();
    }
    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch(Exception e) { Toast.makeText(this,"Could not open link.",Toast.LENGTH_SHORT).show(); }
    }
}
