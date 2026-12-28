package com.kingdombot.tablet;

import android.app.Activity;
import android.app.DownloadManager;
import android.net.ConnectivityManager;
import android.net.Network;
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
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.ListenableFuture;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status, delayLabel;
    private final List<ResolveInfo> lordsApps = new ArrayList<>();
    private final List<ResolveInfo> townshipApps = new ArrayList<>();
    private String selectedGame = "Lords Mobile";
    private TextView selectedGameLabel;
    private Spinner gamePicker;
    private SharedPreferences prefs;
    private int actionDelay = 1000;
    private boolean firebaseReady = false;
    private FirebaseAuth firebaseAuth;
    private GoogleSignInClient googleSignInClient;
    private static final int GOOGLE_SIGN_IN_REQUEST = 5102;
    private int themeIndex = 0;
    private boolean experimentalMode = false;
    private static final String[] THEME_NAMES = {"Blue", "Purple", "Gold", "Green", "Red", "Pink", "Cyan"};
    private static final int[] THEME_COLORS = {
        Color.rgb(40,150,255), Color.rgb(166,105,255), Color.rgb(245,185,55),
        Color.rgb(55,205,130), Color.rgb(245,85,95), Color.rgb(245,105,180), Color.rgb(40,220,220)
    };
    private int accent() { return THEME_COLORS[Math.max(0, Math.min(themeIndex, THEME_COLORS.length-1))]; }
    private int accentLight() {
        int c=accent(); return Color.rgb(Math.min(255,Color.red(c)+65),Math.min(255,Color.green(c)+65),Math.min(255,Color.blue(c)+65));
    }
    private int accentDark() {
        int c=accent(); return Color.rgb(Math.max(0,Color.red(c)-20),Math.max(0,Color.green(c)-65),Math.max(0,Color.blue(c)-100));
    }
    private void showThemePicker() {
        new AlertDialog.Builder(this).setTitle("RallyMax theme")
            .setSingleChoiceItems(THEME_NAMES,themeIndex,(dialog,which)->{
                themeIndex=which; prefs.edit().putInt("theme_index",themeIndex).apply();
                dialog.dismiss(); buildUi();
                Toast.makeText(this,THEME_NAMES[themeIndex]+" theme applied",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("CANCEL",null).show();
    }
    private final ExecutorService aiExecutor=Executors.newSingleThreadExecutor();
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    private final Handler autoPilotHandler=new Handler(Looper.getMainLooper());
    private boolean autoPilotRunning=false;
    private Switch masterAutoSwitch;
    private boolean updatingMasterSwitch=false;
    private int autoPilotActions=0;
    private String lastAutoPilotOcr="";
    private long autoPilotStartedAt=0L;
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
        try {
            FirebaseApp firebaseApp = FirebaseApp.initializeApp(this);
            firebaseReady = firebaseApp != null;
            if (firebaseReady) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
                firebaseAuth = FirebaseAuth.getInstance();
                GoogleSignInOptions signInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail().requestIdToken(getString(R.string.default_web_client_id)).build();
                googleSignInClient = GoogleSignIn.getClient(this, signInOptions);
            }
        } catch (Exception firebaseError) {
            firebaseReady = false;
            android.util.Log.e("RallyMaxAI", "Firebase initialization failed", firebaseError);
        }
        prefs = getSharedPreferences("rallymax", MODE_PRIVATE);
        actionDelay = prefs.getInt("action_delay_ms", 1000);
        themeIndex = prefs.getInt("theme_index", 0);
        experimentalMode = prefs.getBoolean("experimental_mode", false);
        getWindow().setStatusBarColor(Color.rgb(7,13,27));
        getWindow().setNavigationBarColor(Color.rgb(7,13,27));
        selectedGame = prefs.getString("selected_game", "Lords Mobile");
        buildUi();
        dispatchEvAction(getIntent());
        findGameApps();
        requestNotificationPermission();
        UpdateCheckWorker.schedule(this);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        dispatchEvAction(intent);
    }

    private void dispatchEvAction(Intent intent) {
        if (intent == null) return;
        String action = intent.getStringExtra("ev_action");
        if (action == null || action.trim().isEmpty()) return;
        intent.removeExtra("ev_action");
        switch (action) {
            case "live_ocr": startLiveCapture(); break;
            case "screenshot_ocr": showOcrStatus(); break;
            case "ai_online": askOnlineAi(); break;
            case "ai_offline": showAiStatus(); break;
            case "kingdom": openChecklist("Kingdom", KINGDOM); break;
            case "troops": openChecklist("Troops", TROOPS); break;
            case "quests": openChecklist("Quests", QUESTS); break;
            case "guild": openChecklist("Community", GUILD); break;
            case "shield": openShield(); break;
            case "macro": openMacro(); break;
            case "target_tap": askAiTargetTap(); break;
            case "autopilot": confirmStartAutoPilot(); break;
            case "stop": stopAutoPilot("MASTER STOP pressed from E.V. Control."); break;
            case "theme": showThemePicker(); break;
            default:
                Toast.makeText(this, "Unknown E.V. command.", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null && selectedGameLabel != null) {
            String detected = prefs.getString("selected_game", selectedGame);
            if (!detected.equals(selectedGame)) {
                selectedGame = detected;
                selectedGameLabel.setText("Active game detected: " + selectedGame);
                status.setText("Auto-switched to " + selectedGame + " profile.");
                if (gamePicker != null) gamePicker.setSelection(selectedGame.equals("Township") ? 1 : 0);
            }
        }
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
        root.setPadding(dp(20),dp(22),dp(20),dp(30));
        root.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(3,9,22),Color.rgb(8,24,48),Color.rgb(4,12,29)}));
        if (Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener((v,insets) -> { v.setPadding(dp(20),dp(22)+insets.getSystemWindowInsetTop(),dp(20),dp(30)+insets.getSystemWindowInsetBottom()); return insets; });
        scroll.setFillViewport(true); scroll.setClipToPadding(false); scroll.addView(root); setContentView(scroll);
        LinearLayout hero = new LinearLayout(this); hero.setOrientation(LinearLayout.VERTICAL); hero.setPadding(dp(20),dp(20),dp(20),dp(20));
        hero.setBackground(panel(Color.rgb(8,28,58),accentLight(),26)); hero.setElevation(dp(9));
        TextView eyebrow = new TextView(this); eyebrow.setText("RALLYMAX V1  /  TABLET COMMAND CENTER"); eyebrow.setTextColor(accentLight()); eyebrow.setTextSize(10); eyebrow.setLetterSpacing(.13f); eyebrow.setTypeface(null,Typeface.BOLD); hero.addView(eyebrow);
        TextView title = new TextView(this); title.setText("RALLYMAX V1"); title.setTextColor(Color.WHITE); title.setTextSize(34); title.setLetterSpacing(.02f); title.setTypeface(null,Typeface.BOLD); title.setPadding(0,dp(7),0,0); hero.addView(title);
        TextView sub = new TextView(this); sub.setText("NEON COMMAND DECK  •  AI + AUTOMATION"); sub.setTextColor(Color.rgb(190,207,230)); sub.setTextSize(13); sub.setPadding(0,dp(4),0,dp(14)); hero.addView(sub);
        status = new TextView(this); status.setText("READY  •  Scan for your game"); status.setTextColor(Color.rgb(158,240,196)); status.setTextSize(12); status.setTypeface(null,Typeface.BOLD); status.setPadding(dp(12),dp(11),dp(12),dp(11)); status.setBackground(panel(Color.rgb(18,57,58),Color.rgb(45,112,100),14)); hero.addView(status);
        root.addView(hero, new LinearLayout.LayoutParams(-1,-2));
        addButton("⚡  QUICK SCAN", () -> startLiveCapture());
        addButton("✦  OPEN AI COMMANDER", () -> askOnlineAi());
        addButton("◈  OPEN E.V. CONTROL", () -> startActivity(new Intent(this, EvControlActivity.class)));
        addButton("☷  CHANGE THEME  ·  "+THEME_NAMES[themeIndex].toUpperCase(), () -> showThemePicker());
        heading("EXPERIMENTAL LAB");
        Switch experimentalSwitch = new Switch(this);
        experimentalSwitch.setText("  EXPERIMENTAL MODE");
        experimentalSwitch.setTextColor(Color.WHITE);
        experimentalSwitch.setTextSize(15);
        experimentalSwitch.setTypeface(null,Typeface.BOLD);
        experimentalSwitch.setPadding(dp(14),dp(12),dp(14),dp(12));
        experimentalSwitch.setChecked(experimentalMode);
        experimentalSwitch.setBackground(panel(Color.rgb(15,34,62),accent(),18));
        LinearLayout.LayoutParams expParams = new LinearLayout.LayoutParams(-1,dp(58));
        expParams.bottomMargin=dp(7); root.addView(experimentalSwitch,expParams);
        TextView expInfo = new TextView(this);
        expInfo.setText("Preview features are experimental. Actions that affect the game still ask you to confirm before tapping.");
        expInfo.setTextColor(Color.rgb(160,190,220)); expInfo.setTextSize(12);
        expInfo.setPadding(dp(5),dp(3),dp(5),dp(4)); root.addView(expInfo);
        experimentalSwitch.setOnCheckedChangeListener((buttonView,isChecked)->{
            if(isChecked) {
                new AlertDialog.Builder(this).setTitle("Enable Experimental Mode?")
                    .setMessage("Experimental features may behave unpredictably. Keep the game visible and review every suggested action. RallyMax will still ask before sending taps; this does not enable unattended gameplay.")
                    .setPositiveButton("ENABLE",(d,w)->{ experimentalMode=true; prefs.edit().putBoolean("experimental_mode",true).apply(); status.setText("EXPERIMENTAL MODE ON"); })
                    .setNegativeButton("CANCEL",(d,w)->experimentalSwitch.setChecked(false)).show();
            } else { experimentalMode=false; prefs.edit().putBoolean("experimental_mode",false).apply(); status.setText("Experimental mode off."); }
        });
        heading("FULL CONTROL / RISKY MODE");
        Switch fullControlSwitch = new Switch(this);
        fullControlSwitch.setText("  FULL CONTROL MODE (BETA)");
        fullControlSwitch.setTextColor(Color.WHITE);
        fullControlSwitch.setTextSize(15);
        fullControlSwitch.setTypeface(null,Typeface.BOLD);
        fullControlSwitch.setPadding(dp(14),dp(12),dp(14),dp(12));
        fullControlSwitch.setChecked(prefs.getBoolean("full_control_mode",false));
        fullControlSwitch.setBackground(panel(Color.rgb(15,34,62),accent(),18));
        LinearLayout.LayoutParams fullParams = new LinearLayout.LayoutParams(-1,dp(58));
        fullParams.bottomMargin=dp(7); root.addView(fullControlSwitch,fullParams);
        TextView fullInfo = new TextView(this);
        fullInfo.setText("Lets RallyMax prepare and run visible game actions through Android Accessibility. Android permissions are required; actions remain reviewable and stoppable.");
        fullInfo.setTextColor(Color.rgb(160,190,220)); fullInfo.setTextSize(12);
        fullInfo.setPadding(dp(5),dp(3),dp(5),dp(4)); root.addView(fullInfo);
        fullControlSwitch.setOnCheckedChangeListener((button,isChecked)->{
            if(isChecked) new AlertDialog.Builder(this).setTitle("Enable Full Control beta?")
                .setMessage("RallyMax can only interact with the visible game after you enable its Accessibility service. This does not bypass Android restrictions. Review each action and use STOP if anything looks wrong.")
                .setPositiveButton("ENABLE",(d,w)->{ prefs.edit().putBoolean("full_control_mode",true).apply(); status.setText("FULL CONTROL BETA enabled"); })
                .setNegativeButton("CANCEL",(d,w)->fullControlSwitch.setChecked(false)).show();
            else { prefs.edit().putBoolean("full_control_mode",false).apply(); status.setText("Full Control mode off."); }
        });
        Switch riskySwitch = new Switch(this);
        riskySwitch.setText("  RISKY MODE — ACCOUNT RISK");
        riskySwitch.setTextColor(Color.rgb(255,150,150));
        riskySwitch.setTextSize(14);
        riskySwitch.setTypeface(null,Typeface.BOLD);
        riskySwitch.setPadding(dp(14),dp(12),dp(14),dp(12));
        riskySwitch.setChecked(prefs.getBoolean("risky_mode",false));
        riskySwitch.setBackground(panel(Color.rgb(62,25,35),Color.rgb(190,65,80),18));
        LinearLayout.LayoutParams riskyParams = new LinearLayout.LayoutParams(-1,dp(58));
        riskyParams.topMargin=dp(8); riskyParams.bottomMargin=dp(7); root.addView(riskySwitch,riskyParams);
        riskySwitch.setOnCheckedChangeListener((button,isChecked)->{
            if(isChecked) new AlertDialog.Builder(this).setTitle("RISKY MODE")
                .setMessage("Some game automation or messaging may violate game rules and could lead to restrictions or a ban. This mode only labels and organizes risky actions; it does not bypass game protections or remove action confirmations.")
                .setPositiveButton("I UNDERSTAND",(d,w)->{ prefs.edit().putBoolean("risky_mode",true).apply(); status.setText("RISKY MODE ON — account risk"); })
                .setNegativeButton("CANCEL",(d,w)->riskySwitch.setChecked(false)).show();
            else { prefs.edit().putBoolean("risky_mode",false).apply(); status.setText("Risky mode off."); }
        });
        addButton("⚠  RISKY ACTIONS",()->openRiskyActions());
        addButton("＋  ADD CUSTOM INSTRUCTION",()->addRiskyInstruction());
        addButton("▶  OPEN CONTROL PANEL",()->{
            if(!prefs.getBoolean("full_control_mode",false)) {
                Toast.makeText(this,"Enable Full Control Mode first.",Toast.LENGTH_SHORT).show();
                return;
            }
            if(!MacroAccessibilityService.isEnabled()) {
                new AlertDialog.Builder(this).setTitle("Accessibility required")
                    .setMessage("Enable RallyMax/Kingdom Bot in Android Accessibility settings. Then return and open the control panel.")
                    .setPositiveButton("OPEN SETTINGS",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                    .setNegativeButton("CANCEL",null).show();
            } else openMacro();
        });
        heading("UPDATES");
        addButton("CHECK FOR UPDATES", () -> {
            androidx.work.OneTimeWorkRequest request = new androidx.work.OneTimeWorkRequest.Builder(UpdateCheckWorker.class).build();
            WorkManager.getInstance(this).enqueue(request);
            status.setText("Checking GitHub for updates in the background...");
            Toast.makeText(this,"Update check queued",Toast.LENGTH_SHORT).show();
        });
        heading("GAME PROFILE");
        selectedGameLabel = new TextView(this);
        selectedGameLabel.setText("Selected game: " + selectedGame);
        selectedGameLabel.setTextColor(Color.WHITE); selectedGameLabel.setTextSize(15);
        selectedGameLabel.setPadding(dp(15),dp(14),dp(15),dp(14));
        selectedGameLabel.setBackground(panel(Color.rgb(22,34,55),Color.rgb(43,64,94),16));
        root.addView(selectedGameLabel,new LinearLayout.LayoutParams(-1,-2));
        TextView autoSwitchNote = new TextView(this);
        autoSwitchNote.setText("AUTO-SWITCH: detects Lords Mobile or Township when it becomes the active app. Enable Kingdom Bot accessibility service in Android Settings. Switching works while the service is enabled; taps still require the game to be visible.");
        autoSwitchNote.setTextColor(Color.rgb(164,183,210)); autoSwitchNote.setTextSize(12);
        autoSwitchNote.setPadding(dp(4),dp(8),dp(4),0);
        root.addView(autoSwitchNote);
        gamePicker = new Spinner(this);
        String[] games = {"Lords Mobile","Township"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, games);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gamePicker.setAdapter(adapter);
        gamePicker.setSelection(selectedGame.equals("Township") ? 1 : 0);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,dp(52)); sp.topMargin=dp(8); root.addView(gamePicker,sp);
        gamePicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            boolean first = true;
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String next = games[position];
                if (first) { first=false; return; }
                selectedGame = next;
                prefs.edit().putString("selected_game",selectedGame).apply();
                selectedGameLabel.setText("Selected game: " + selectedGame);
                findGameApps();
                status.setText(selectedGame + " profile selected.");
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        addButton("RESCAN INSTALLED GAMES", () -> findGameApps());
        addButton("LAUNCH SELECTED GAME", () -> launchSelectedGame());
        heading("SCREEN READING & AI");
        module("Live Auto OCR","Read the active game screen in memory",()->startLiveCapture());
        module("Scan Screenshot","Choose a screenshot for on-device OCR",()->showOcrStatus());
        module("Online AI Commander","Ask Gemini about the selected game",()->askOnlineAi());
        module("Offline AI Commander","On-device rule-based suggestions",()->showAiStatus());
        addButton("TEST GEMINI CONNECTION",()->testOnlineAiConnection());
        addButton("FIND DEBUG TOKEN",()->showDebugTokenHelper());
        addButton("AI CONNECTION / SETUP HELP",()->setOnlineAiKey());
        heading("GAME TOOLS");
        module("City / Kingdom Tasks","Saved progress checklist",()->openChecklist(selectedGame.equals("Township")?"Township City":"Kingdom",selectedGame.equals("Township")?new String[]{"Check crop fields","Collect factory goods","Check trains and orders","Review barn storage","Expand town"}:KINGDOM));
        module("Production / Troops","Game progress checklist",()->openChecklist(selectedGame.equals("Township")?"Township Production":"Troops",selectedGame.equals("Township")?new String[]{"Check factory queues","Collect finished goods","Prepare train orders","Review animal feed"}:TROOPS));
        module("Quests & Events","Track daily goals",()->openChecklist("Quests",QUESTS));
        module("Community","Track guild/community tasks",()->openChecklist("Community",GUILD));
        module("Shield Reminder","Local reminder timer",()->openShield());
        module("Tap Macros","User-approved coordinate taps; keep game visible",()->openMacro());
        module("AI Target Tap","Describe a visible button; AI finds its OCR area",()->askAiTargetTap());
        heading("MASTER AUTOMATION");
        masterAutoSwitch = new Switch(this);
        masterAutoSwitch.setText("  MASTER SWITCH — DO SAFE TASKS");
        masterAutoSwitch.setTextColor(Color.WHITE);
        masterAutoSwitch.setTextSize(15);
        masterAutoSwitch.setTypeface(null,Typeface.BOLD);
        masterAutoSwitch.setPadding(dp(14),dp(12),dp(14),dp(12));
        masterAutoSwitch.setChecked(autoPilotRunning);
        masterAutoSwitch.setBackground(panel(Color.rgb(15,48,54),Color.rgb(45,190,155),18));
        LinearLayout.LayoutParams masterParams = new LinearLayout.LayoutParams(-1,dp(60));
        masterParams.bottomMargin=dp(8); root.addView(masterAutoSwitch,masterParams);
        TextView masterInfo = new TextView(this);
        masterInfo.setText("One switch starts or stops the safe Auto Pilot loop. It handles only verified Collect, Claim, Guild Help and eligible queue actions. Rallies, purchases, gems, speed-ups, attacks and messages still need separate approval or remain blocked.");
        masterInfo.setTextColor(Color.rgb(160,190,220)); masterInfo.setTextSize(12);
        masterInfo.setPadding(dp(5),dp(3),dp(5),dp(10)); root.addView(masterInfo);
        masterAutoSwitch.setOnCheckedChangeListener((button,isChecked)->{
            if(updatingMasterSwitch) return;
            if(isChecked) confirmStartAutoPilot();
            else stopAutoPilot("MASTER SWITCH OFF — automation stopped.");
        });
        heading("ON-DEVICE AUTO PILOT");
        addButton("▶  START SAFE AUTO PILOT",()->confirmStartAutoPilot());
        addButton("■  MASTER STOP — STOP ALL TAPS",()->stopAutoPilot("Master STOP pressed."));
        TextView autoPilotInfo = new TextView(this);
        autoPilotInfo.setText("Runs on this device with fresh Live OCR. Auto Pilot may tap clear Collect, Claim and Guild Help labels. It may also tap Train, Upgrade or Research only when OCR explicitly shows the matching screen, an available queue, a displayed cost and “enough resources”; otherwise it skips. Rally invitations always require your approval. No gems, speed-ups, attacks or messages. MASTER STOP ends all taps.");
        autoPilotInfo.setTextColor(Color.rgb(160,190,220)); autoPilotInfo.setTextSize(12);
        autoPilotInfo.setPadding(dp(5),dp(3),dp(5),dp(12)); root.addView(autoPilotInfo);
        addButton("RUN SAVED MACRO",()->confirmRunMacro());
        addButton("SET MACRO DELAY: "+actionDelay+" MS",()->setActionDelay());
        TextView disclaimer = new TextView(this);
        disclaimer.setText("RALLYMAX IS AN INDEPENDENT, UNOFFICIAL APP. It is not affiliated with, endorsed by, or sponsored by IGG or Lords Mobile. Game names belong to their respective owners. Review the game's rules before using automation features.");
        disclaimer.setTextColor(Color.rgb(145,160,184));
        disclaimer.setTextSize(11);
        disclaimer.setGravity(android.view.Gravity.CENTER);
        disclaimer.setPadding(dp(8),dp(22),dp(8),dp(10));
        root.addView(disclaimer,new LinearLayout.LayoutParams(-1,-2));

    }
    private android.graphics.drawable.GradientDrawable panel(int fill,int stroke,int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();        d.setColor(fill); d.setCornerRadius(dp(radius)); d.setStroke(dp(1),stroke); return d;
    }
    private void heading(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(accentLight()); t.setTextSize(11); t.setLetterSpacing(.12f); t.setTypeface(null,Typeface.BOLD); t.setPadding(dp(2),dp(25),0,dp(11)); root.addView(t);
    }
    private void addButton(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(13); b.setTypeface(null,Typeface.BOLD); b.setLetterSpacing(.015f); b.setTextColor(Color.WHITE);
        b.setPadding(dp(14),0,dp(14),0); b.setBackground(panel(accentDark(),accentLight(),16)); b.setElevation(dp(2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(54)); p.bottomMargin=dp(10); root.addView(b,p); b.setOnClickListener(v -> action.run());
    }
    private void module(String name, String desc, Runnable action) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(dp(15),dp(14),dp(13),dp(14)); card.setBackground(panel(Color.rgb(22,34,55),Color.rgb(43,64,94),17)); card.setElevation(dp(2));
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this); title.setText(name); title.setTextColor(Color.WHITE); title.setTextSize(16); title.setTypeface(null,Typeface.BOLD); words.addView(title);
        TextView detail = new TextView(this); detail.setText(desc); detail.setTextColor(Color.rgb(164,183,210)); detail.setTextSize(12); detail.setPadding(0,dp(4),0,0); words.addView(detail);
        card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow = new TextView(this); arrow.setText("OPEN  ›"); arrow.setTextColor(accentLight()); arrow.setTextSize(10); arrow.setTypeface(null,Typeface.BOLD); arrow.setPadding(dp(10),0,0,0); card.addView(arrow);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(9); root.addView(card,p);
        card.setOnClickListener(v -> action.run());
    }
    private void openChecklist(String name, String[] tasks) {
        boolean[] checked = new boolean[tasks.length];
        for (int i=0;i<tasks.length;i++) checked[i]=prefs.getBoolean("task_"+name+"_"+i,false);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(name+" checklist")
            .setMultiChoiceItems(tasks,checked,(d,which,isChecked)->prefs.edit().putBoolean("task_"+name+"_"+which,isChecked).apply())
            .setPositiveButton("DONE",null)
            .setNegativeButton("RESET", (d,w)->{
                SharedPreferences.Editor e=prefs.edit();
                for(int i=0;i<tasks.length;i++) e.putBoolean("task_"+name+"_"+i,false);
                e.apply(); openChecklist(name,tasks);
            })
            .setNeutralButton("SELECT ALL", (d,w)->{
                SharedPreferences.Editor e=prefs.edit();
                for(int i=0;i<tasks.length;i++) e.putBoolean("task_"+name+"_"+i,true);
                e.apply(); openChecklist(name,tasks);
            }).create();
        dialog.show();
    }
    private void openRiskyActions() {
        String[] actions = {
            "Automatically join rallies",
            "Send in-game chat or guild messages",
            "Repeat actions rapidly",
            "Spend gems, speed-ups, or resources",
            "Run actions that may risk account restrictions"
        };
        String[] keys = {"risky_rallies","risky_messages","risky_repeat","risky_spend","risky_account"};
        boolean[] checked = new boolean[keys.length];
        for (int i=0;i<keys.length;i++) checked[i]=prefs.getBoolean(keys[i],false);
        new AlertDialog.Builder(this).setTitle("Risky action list")
            .setMessage("These are warning labels only. Enabling an item does not run it. Game rules may prohibit automation.")
            .setMultiChoiceItems(actions,checked,(dialog,which,isChecked)->prefs.edit().putBoolean(keys[which],isChecked).apply())
            .setPositiveButton("SAVE",null).setNegativeButton("CLOSE",null).show();
    }
    private void addRiskyInstruction() {
        EditText instruction = new EditText(this);
        instruction.setMinLines(3);
        instruction.setGravity(48);
        instruction.setHint("Describe a custom action or instruction...");
        instruction.setText(prefs.getString("risky_custom_instruction",""));
        new AlertDialog.Builder(this).setTitle("Add custom instruction")
            .setMessage("Saved as a note for RallyMax. It will not execute automatically.")
            .setView(instruction)
            .setPositiveButton("SAVE",(d,w)->{
                String value=instruction.getText().toString().trim();
                prefs.edit().putString("risky_custom_instruction",value).apply();
                Toast.makeText(this,value.isEmpty()?"Custom instruction cleared.":"Custom instruction saved.",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("CANCEL",null).show();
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
    private void setActionDelay() {
        EditText value=new EditText(this); value.setInputType(InputType.TYPE_CLASS_NUMBER); value.setText(String.valueOf(actionDelay));
        new AlertDialog.Builder(this).setTitle("Macro tap delay").setMessage("Choose 100 to 10000 milliseconds.").setView(value)
            .setPositiveButton("SAVE",(d,w)->{try{int n=Integer.parseInt(value.getText().toString().trim());if(n<100||n>10000)throw new Exception();actionDelay=n;prefs.edit().putInt("action_delay_ms",n).apply();Toast.makeText(this,"Delay saved: "+n+" ms",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Enter 100–10000 ms.",Toast.LENGTH_LONG).show();}})
            .setNegativeButton("CANCEL",null).show();
    }
    private void confirmRunMacro() {
        String plan=prefs.getString("macro_plan","");
        if(plan.trim().isEmpty()) { Toast.makeText(this,"Save a coordinate macro first.",Toast.LENGTH_LONG).show(); return; }
        if(!MacroAccessibilityService.isEnabled()) { new AlertDialog.Builder(this).setTitle("Enable Accessibility").setMessage("Enable Kingdom Bot in Android Accessibility settings, then return here.").setPositiveButton("OPEN SETTINGS",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("CANCEL",null).show(); return; }
        new AlertDialog.Builder(this).setTitle("Run macro?").setMessage("This will tap saved coordinates with "+actionDelay+" ms delay. Keep Lords Mobile visible. Start now?").setPositiveButton("RUN",(d,w)->{ boolean ok=MacroAccessibilityService.start(plan,actionDelay); Toast.makeText(this,ok?"Macro started":"No valid coordinates or macro already running.",Toast.LENGTH_LONG).show(); }).setNegativeButton("CANCEL",null).show();
    }
    private void confirmStartAutoPilot() {
        if (!prefs.getBoolean("full_control_mode",false)) {
            new AlertDialog.Builder(this).setTitle("Enable Full Control first")
                .setMessage("Turn on FULL CONTROL MODE and review its warning before starting Auto Pilot.")
                .setPositiveButton("OK",null).show();
            return;
        }
        if (!MacroAccessibilityService.isEnabled()) {
            new AlertDialog.Builder(this).setTitle("Accessibility required")
                .setMessage("Enable RallyMax in Android Accessibility settings. Review Android's system warning before allowing the service.")
                .setPositiveButton("OPEN SETTINGS",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("CANCEL",null).show();
            return;
        }
        if (!MacroAccessibilityService.isGameForeground()) {
            new AlertDialog.Builder(this).setTitle("Open Lords Mobile first")
                .setMessage("Open Lords Mobile and keep it in the foreground. Auto Pilot will stop if you leave the game.")
                .setPositiveButton("LAUNCH GAME",(d,w)->launchSelectedGame())
                .setNegativeButton("CANCEL",null).show();
            return;
        }
        long scanTime=prefs.getLong("last_live_ocr_time",0L);
        if (scanTime==0L || System.currentTimeMillis()-scanTime>5000L) {
            new AlertDialog.Builder(this).setTitle("Live OCR required")
                .setMessage("Start Live Auto OCR, approve Android's screen-capture prompt, then return and start Auto Pilot.")
                .setPositiveButton("START LIVE OCR",(d,w)->startLiveCapture())
                .setNegativeButton("CANCEL",null).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Start MASTER AUTOMATION?")
            .setMessage("This master switch starts the safe Auto Pilot loop. It only taps clearly recognized Collect, Claim and Guild Help labels, plus Train, Upgrade or Research when the strict OCR checks pass. It skips unclear screens. Rally invitations still need your approval. It will not attack, buy, spend gems, use speed-ups or send messages. Turn the switch OFF or press MASTER STOP to halt all taps.")
            .setPositiveButton("ENTER CODE",(d,w)->showMasterRunCode())
            .setNegativeButton("CANCEL",(d,w)->setMasterSwitch(false))
            .setOnCancelListener(d->setMasterSwitch(false)).show();
    }

    private void showMasterRunCode() {
        EditText codeInput = new EditText(this);
        codeInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        codeInput.setHint("4-digit start code");
        codeInput.setSingleLine(true);
        codeInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        int pad=dp(18);
        LinearLayout holder=new LinearLayout(this);
        holder.setPadding(pad,dp(8),pad,dp(4));
        holder.addView(codeInput,new LinearLayout.LayoutParams(-1,dp(52)));
        new AlertDialog.Builder(this).setTitle("MASTER RUN CODE")
            .setMessage("Enter your 4-digit code to start safe automation.")
            .setView(holder)
            .setPositiveButton("UNLOCK & START",(d,w)->{
                if ("3544".equals(codeInput.getText().toString().trim())) {
                    startAutoPilot();
                    Toast.makeText(this,"MASTER RUN STARTED",Toast.LENGTH_SHORT).show();
                } else {
                    showMainRunCode();
                }
            })
            .setNegativeButton("CANCEL",(d,w)->setMasterSwitch(false)).show();
    }

    private void showMainRunCode() {
        EditText mainCodeInput = new EditText(this);
        mainCodeInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        mainCodeInput.setHint("Main 4-digit code");
        mainCodeInput.setSingleLine(true);
        mainCodeInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        int pad=dp(18);
        LinearLayout holder=new LinearLayout(this);
        holder.setPadding(pad,dp(8),pad,dp(4));
        holder.addView(mainCodeInput,new LinearLayout.LayoutParams(-1,dp(52)));
        new AlertDialog.Builder(this).setTitle("MAIN CODE")
            .setMessage("First code incorrect. Enter the main code to continue.")
            .setView(holder)
            .setPositiveButton("UNLOCK & START",(d,w)->{
                if ("7777".equals(mainCodeInput.getText().toString().trim())) {
                    startAutoPilot();
                    Toast.makeText(this,"MASTER RUN STARTED",Toast.LENGTH_SHORT).show();
                } else {
                    setMasterSwitch(false);
                    Toast.makeText(this,"Incorrect main code. Automation remains OFF.",Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("CANCEL",(d,w)->setMasterSwitch(false))
            .setOnCancelListener(d->setMasterSwitch(false)).show();
    }

    private void setMasterSwitch(boolean checked) {
        if(masterAutoSwitch==null) return;
        updatingMasterSwitch=true;
        masterAutoSwitch.setChecked(checked);
        updatingMasterSwitch=false;
    }

    private void startAutoPilot() {
        autoPilotHandler.removeCallbacksAndMessages(null);
        autoPilotRunning=true;
        setMasterSwitch(true);
        autoPilotActions=0;
        lastAutoPilotOcr="";
        autoPilotStartedAt=System.currentTimeMillis();
        status.setText("AUTO PILOT ACTIVE — safe visible tasks only");
        autoPilotHandler.postDelayed(this::runAutoPilotStep,1200L);
    }

    private String normalizeAutoPilotText(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9 ]"," ").trim().replaceAll("\\s+"," ");
    }

    private boolean isSafeAutoPilotLabel(String value) {
        String label=normalizeAutoPilotText(value);
        if (label.isEmpty() || label.length()>48) return false;
        return label.equals("collect") || label.startsWith("collect ")
            || label.equals("claim") || label.startsWith("claim ")
            || label.equals("help") || label.startsWith("help ");
    }

    // Queue actions are fail-closed: require explicit evidence in the same fresh OCR.
    private boolean isVerifiedQueueAction(String value, String screenText) {
        String label=normalizeAutoPilotText(value);
        String ocr=normalizeAutoPilotText(screenText);
        if (label.isEmpty() || ocr.isEmpty()) return false;
        if (ocr.contains("not enough") || ocr.contains("insufficient")
                || ocr.contains("use gems") || ocr.contains("speed up")
                || ocr.contains("instant finish")) return false;
        boolean queueAvailable = ocr.contains("queue available")
                || ocr.contains("available queue") || ocr.contains("free queue")
                || ocr.contains("queue free") || ocr.contains("1 queue available");
        boolean costShown = ocr.contains("cost") || ocr.contains("required resources");
        boolean affordable = ocr.contains("enough resources")
                || ocr.contains("sufficient resources") || ocr.contains("resources sufficient");
        if (!queueAvailable || !costShown || !affordable) return false;
        boolean troopScreen = ocr.contains("barracks") || ocr.contains("training troops");
        boolean buildingScreen = ocr.contains("building") || ocr.contains("construction")
                || ocr.contains("builder");
        boolean researchScreen = ocr.contains("academy") || ocr.contains("research");
        return ((label.equals("train") || label.startsWith("train ")
                    || label.equals("start training")) && troopScreen)
            || ((label.equals("upgrade") || label.startsWith("upgrade "))
                    && buildingScreen && !researchScreen)
            || ((label.equals("research") || label.startsWith("research ")
                    || label.equals("start research")) && researchScreen);
    }

    private void runAutoPilotStep() {
        if(!autoPilotRunning) return;
        if(!MacroAccessibilityService.isEnabled() || !MacroAccessibilityService.isGameForeground()) {
            stopAutoPilot("Auto Pilot stopped: Accessibility unavailable or Lords Mobile left foreground.");
            return;
        }
        long scanTime=prefs.getLong("last_live_ocr_time",0L);
        if(scanTime==0L || System.currentTimeMillis()-scanTime>5000L) {
            stopAutoPilot("Auto Pilot stopped because live OCR became stale.");
            return;
        }
        String ocr=prefs.getString("last_ocr_text","");
        if(ocr.trim().isEmpty() || ocr.equals(lastAutoPilotOcr)) {
            autoPilotHandler.postDelayed(this::runAutoPilotStep,1100L);
            return;
        }
        String raw=prefs.getString("last_ocr_boxes","");
        try {
            JSONArray boxes=new JSONArray(raw);
            for(int i=0;i<boxes.length();i++) {
                JSONObject box=boxes.optJSONObject(i);
                if(box==null) continue;
                String label=box.optString("text","");
                boolean safeAction=isSafeAutoPilotLabel(label);
                boolean verifiedQueueAction=isVerifiedQueueAction(label,ocr);
                if(!safeAction && !verifiedQueueAction) continue;
                float x=(box.optInt("left")+box.optInt("right"))/2f;
                float y=(box.optInt("top")+box.optInt("bottom"))/2f;
                lastAutoPilotOcr=ocr;
                if(!MacroAccessibilityService.tapAt(x,y)) {
                    stopAutoPilot("Auto Pilot stopped because Android rejected the tap.");
                    return;
                }
                autoPilotActions++;
                status.setText("AUTO PILOT: "+autoPilotActions+" actions — "+label+(verifiedQueueAction?" (queue check passed)":""));
                autoPilotHandler.postDelayed(this::runAutoPilotStep,1800L);
                return;
            }
            lastAutoPilotOcr=ocr;
            autoPilotHandler.postDelayed(this::runAutoPilotStep,1100L);
        } catch(Exception error) {
            stopAutoPilot("Auto Pilot stopped because OCR locations could not be read.");
        }
    }

    private void stopAutoPilot(String reason) {
        autoPilotRunning=false;
        setMasterSwitch(false);
        autoPilotHandler.removeCallbacksAndMessages(null);
        MacroAccessibilityService.stop();
        if(status!=null) status.setText(reason);
    }

    @Override protected void onDestroy() {
        stopAutoPilot("RallyMax closed.");
        aiExecutor.shutdownNow();
        super.onDestroy();
    }

    private void showOcrStatus() {
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
        pick.setType("image/*");
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(pick,"Choose a game screenshot"),PICK_OCR_IMAGE);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==GOOGLE_SIGN_IN_REQUEST && resultCode==RESULT_OK && data!=null) {
            finishGoogleSignIn(data);
            return;
        }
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
        String message = "Kingdom Bot V2 uses Firebase AI Logic with the Gemini Developer API. You do NOT need to paste an API key or Google password into the app.\\n\\n" +
            "SETUP (one time):\\n" +
            "1. Open Firebase Console and select your Gemini Project.\\n" +
            "2. Open AI Logic and finish Get started using Gemini Developer API (not Vertex AI).\\n" +
            "3. Open App Check → Apps → this Android app → Manage debug tokens.\\n" +
            "4. Run this debug APK and find 'DebugAppCheckProvider' in Logcat. Copy its debug token and register it in Firebase.\\n" +
            "5. Open App Check → APIs and check Firebase AI Logic.\\n\\n" +
            "Then return here and tap TEST GEMINI CONNECTION. Keep this debug APK and its token private.";
        new AlertDialog.Builder(this).setTitle("Gemini AI setup")
            .setMessage(message).setPositiveButton("TEST NOW",(d,w)->testOnlineAiConnection())
            .setNegativeButton("CLOSE",null).show();
    }

    private void startGoogleSignIn() {
        if (!firebaseReady || googleSignInClient == null || firebaseAuth == null) {
            new AlertDialog.Builder(this).setTitle("Google sign-in not configured")
                .setMessage("Firebase is not ready. Check google-services.json and the Google OAuth web client in Firebase Console.")
                .setPositiveButton("OK",null).show();
            return;
        }
        status.setText("Opening Google sign-in...");
        startActivityForResult(googleSignInClient.getSignInIntent(), GOOGLE_SIGN_IN_REQUEST);
    }

    private void finishGoogleSignIn(Intent data) {
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            if (account == null || account.getIdToken() == null) {
                Toast.makeText(this,"Google did not return an ID token. Check the OAuth web client ID.",Toast.LENGTH_LONG).show();
                return;
            }
            AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            firebaseAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
                if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                    String email = firebaseAuth.getCurrentUser().getEmail();
                    status.setText("Google account connected.");
                    Toast.makeText(this,"Connected: " + (email == null ? "Google account" : email),Toast.LENGTH_LONG).show();
                } else {
                    String error = task.getException() == null ? "Unknown Firebase Authentication error." : task.getException().getMessage();
                    new AlertDialog.Builder(this).setTitle("Google account connection failed")
                        .setMessage(error + "\\n\\nEnable Authentication → Sign-in method → Google in Firebase Console. Add this app's SHA-1 and SHA-256 fingerprints if requested.")
                        .setPositiveButton("OK",null).show();
                }
            });
        } catch (ApiException error) {
            new AlertDialog.Builder(this).setTitle("Google sign-in cancelled or failed")
                .setMessage("Google sign-in status: " + error.getStatusCode())
                .setPositiveButton("OK",null).show();
        }
    }

    private void showGoogleAccountStatus() {
        if (firebaseAuth == null || firebaseAuth.getCurrentUser() == null) {
            new AlertDialog.Builder(this).setTitle("No Google account connected")
                .setMessage("Tap CONNECT GOOGLE ACCOUNT to sign in. This account connection is separate from Gemini API billing and quotas.")
                .setPositiveButton("OK",null).show();
            return;
        }
        String email = firebaseAuth.getCurrentUser().getEmail();
        new AlertDialog.Builder(this).setTitle("Google account connected")
            .setMessage("Signed in as: " + (email == null ? "Google account" : email) +
                "\\n\\nThis connects RallyMax to Firebase Authentication. It does not grant access to a paid Gemini plan or change AI quotas.")
            .setPositiveButton("OK",null)
            .setNegativeButton("SIGN OUT",(d,w)->{
                firebaseAuth.signOut();
                if (googleSignInClient != null) googleSignInClient.signOut();
                status.setText("Google account signed out.");
                Toast.makeText(this,"Signed out",Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void testOnlineAiConnection() {
        if (!firebaseReady) {
            new AlertDialog.Builder(this).setTitle("Firebase is not initialized")
                .setMessage("Firebase configuration was not loaded. Check that google-services.json belongs to package com.kingdombot.tablet and the Firebase project is configured for this Android app.")
                .setPositiveButton("OK",null).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
            android.net.Network active = cm == null ? null : cm.getActiveNetwork();
            android.net.NetworkCapabilities caps = active == null || cm == null ? null : cm.getNetworkCapabilities(active);
            if (caps == null || !caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                new AlertDialog.Builder(this).setTitle("No internet connection")
                    .setMessage("Connect the tablet to Wi-Fi or mobile data, then test again.")
                    .setPositiveButton("OK",null).show();
                return;
            }
        }
        status.setText("Testing Gemini connection...");
        addAiDialog("Gemini connection test","Sending a small test request. Please wait...");
        generateWithFirebaseAi("Reply with exactly: KINGDOM BOT AI ONLINE", answer -> mainHandler.post(() -> {
            status.setText("Gemini connected successfully.");
            new AlertDialog.Builder(this).setTitle("Gemini is working")
                .setMessage("Connection successful. Gemini replied:\\n\\n" + answer)
                .setPositiveButton("GREAT",null).show();
        }), error -> mainHandler.post(() -> {
            status.setText("Gemini connection failed. Offline tools remain available.");
            new AlertDialog.Builder(this).setTitle("Gemini connection failed")
                .setMessage(error + "\\n\\nOpen AI CONNECTION / SETUP HELP for Firebase setup steps.")
                .setPositiveButton("SETUP HELP",(d,w)->setOnlineAiKey())
                .setNegativeButton("CLOSE",null).show();
        }));
    }

    private void generateWithFirebaseAi(String prompt, java.util.function.Consumer<String> onSuccess,
                                        java.util.function.Consumer<String> onError) {
        if (!firebaseReady) {
            onError.accept("Firebase is not initialized. Verify google-services.json and the Android package name.");
            return;
        }
        try {
            GenerativeModel base = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.8-flash");
            GenerativeModelFutures model = GenerativeModelFutures.from(base);
            Content content = new Content.Builder().addText(prompt).build();
            ListenableFuture<GenerateContentResponse> future = model.generateContent(content);
            Futures.addCallback(future, new FutureCallback<GenerateContentResponse>() {
                @Override public void onSuccess(GenerateContentResponse response) {
                    String answer = response == null ? null : response.getText();
                    if (answer == null || answer.trim().isEmpty()) onError.accept("Gemini returned an empty answer. Try again.");
                    else onSuccess.accept(answer.trim());
                }
                @Override public void onFailure(Throwable error) {
                    Throwable rootCause = error;
                    while (rootCause.getCause() != null && rootCause.getCause() != rootCause) rootCause = rootCause.getCause();
                    String detail = rootCause.getMessage() == null ? rootCause.getClass().getSimpleName() : rootCause.getMessage();
                    String lower = detail.toLowerCase(Locale.ROOT);
                    String guidance;
                    if (lower.contains("app check") || lower.contains("403") || lower.contains("unauthorized") || lower.contains("permission denied")) {
                        guidance = "App Check blocked the request. Register this tablet's DebugAppCheckProvider token in Firebase Console → App Check → Apps → Manage debug tokens. Also check App Check → APIs → Firebase AI Logic.";
                    } else if (lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted")) {
                        guidance = "The Gemini free-tier quota or rate limit was reached. Wait and retry.";
                    } else if (lower.contains("404") || (lower.contains("model") && lower.contains("not found"))) {
                        guidance = "Firebase could not find the selected model. Check AI Logic setup and that Gemini Developer API is selected.";
                    } else if (lower.contains("network") || lower.contains("timeout") || lower.contains("unable to resolve")) {
                        guidance = "The tablet could not reach Gemini. Check Wi-Fi, VPN, Private DNS, and try again.";
                    } else {
                        guidance = "Check Firebase AI Logic setup, Gemini Developer API selection, App Check debug-token registration, and the exact error above.";
                    }
                    android.util.Log.e("KingdomBotAI", "Gemini request failed: " + detail, error);
                    onError.accept(detail + "\\n\\nWHAT TO CHECK: " + guidance);
                }
            }, aiExecutor);
        } catch (Exception error) {
            String detail = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
            android.util.Log.e("KingdomBotAI", "Could not start Gemini request", error);
            onError.accept(detail + "\\n\\nCheck Firebase initialization and AI Logic setup.");
        }
    }
    private String buildAiPrompt() {
        String ocr=prefs.getString("last_ocr_text","");
        if(ocr.trim().isEmpty()) ocr="No OCR text is available yet. Ask the user to start Live Auto OCR or scan a screenshot first.";
        if(ocr.length()>7000) ocr=ocr.substring(0,7000);
        String custom=prefs.getString("custom_risky_instruction","");
        if(custom.length()>500) custom=custom.substring(0,500);
        return "You are RallyMax's Lords Mobile screen-reading task planner. Inspect CURRENT OCR only, identify the current game screen, report what is ready, and produce a safe ordered task plan. Never invent troop counts, queue slots, resource amounts, timers, button labels, coordinates, or screen state. If OCR is incomplete or ambiguous, say NEEDS RESCAN and do not guess.\n\n" +
            "TASK KNOWLEDGE / CHECK ORDER:\n" +
            "1) TROOPS: identify Barracks/training screen, troop type, quantity and resource cost only when visibly shown; check whether a training queue is active/full. Recommend training only if the game visibly offers a valid free queue and sufficient resources. Do not use speed-ups or gems.\n" +
            "2) BUILDINGS: identify construction/building screen; check builder queue, available upgrade button, displayed requirements and timers. Start only a clearly free/available normal upgrade; never spend gems or use speed-ups.\n" +
            "3) RESEARCH: identify Academy/research screen; check active queue, available research, prerequisites and displayed costs. Never use speed-ups or gems.\n" +
            "4) RESOURCES: identify clearly visible ready-to-collect resource nodes and claim/collect controls.\n" +
            "5) GUILD: identify visible Help, gifts and guild request controls. Do not compose or send chat messages.\n" +
            "6) QUESTS: identify completed/claimable rewards; do not purchase anything to complete a quest.\n" +
            "7) RALLIES: detect rally invitations and show rally leader, target, troop requirement and timer if visible. NEVER join automatically. Always ask the player and wait for explicit confirmation for each rally.\n\n" +
            "EXECUTION RULES: You are the planner, not proof that a tap happened. Give a numbered plan with SCREEN, OBSERVED EVIDENCE, PROPOSED ACTION, RISK and CONFIDENCE (HIGH/MEDIUM/LOW). Automatic actions are permitted only for unambiguous visible Collect, Claim and Guild Help controls. Training, building and research must be presented as proposed steps until the app has a verified screen-specific action and the player confirms the displayed troop/building/research details. Rallies always require explicit confirmation. Never attack, march, heal, shield, teleport, buy, spend gems, use speed-ups, send messages, or use premium items without a separate explicit confirmation. If the target cannot be verified, stop and request a fresh scan. Never claim an action succeeded until a fresh OCR scan verifies the result. Respect MASTER STOP immediately.\n\n" +
            "CUSTOM PLAYER NOTE (preference only, never permission to bypass safety): "+custom+"\n\nGAME: "+selectedGame+"\nCURRENT OCR TEXT:\n"+ocr;
    }
    private void askOnlineAi() {
        status.setText("Firebase Gemini AI is thinking...");
        addAiDialog("Online AI", "Connecting to Gemini Developer API...");
        generateWithFirebaseAi(buildAiPrompt(), result -> mainHandler.post(() -> {
            status.setText("Online AI response ready.");
            new AlertDialog.Builder(this).setTitle("Online AI Commander").setMessage(result).setPositiveButton("OK",null).show();
        }), error -> mainHandler.post(() -> {
            status.setText("Online AI unavailable. Offline AI is still ready.");
            new AlertDialog.Builder(this).setTitle("Firebase AI error")
                .setMessage(error + "\n\nIf this is an App Check error, register the app's debug token in Firebase Console.")
                .setPositiveButton("USE OFFLINE AI",(d,w)->showAiStatus()).setNegativeButton("CLOSE",null).show();
        }));
    }
    private void addAiDialog(String title,String message) {
        // A short status dialog; the completed response is shown when the network request finishes.
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("CLOSE",null).show();
    }
    private void showAiStatus() {
        String text=prefs.getString("last_ocr_text","");
        String lower=text.toLowerCase(Locale.ROOT);
        StringBuilder advice=new StringBuilder("OFFLINE AI COMMANDER — "+selectedGame+"\\n\\n");
        if(text.trim().isEmpty()) advice.append("No screen text yet. Start Live Auto OCR once and approve Android screen capture. OCR then runs on-device without internet.");
        else {
            boolean matched=false;
            if(selectedGame.equals("Township")) {
                if(lower.contains("crop") || lower.contains("wheat") || lower.contains("corn") || lower.contains("carrot") || lower.contains("field")) { advice.append("• Township crops: check ready fields, replant empty plots, and prioritize crops needed by current orders.\\n"); matched=true; }
                if(lower.contains("factory") || lower.contains("production") || lower.contains("goods")) { advice.append("• Factories: collect finished goods and queue items needed for trains or orders.\\n"); matched=true; }
                if(lower.contains("train") || lower.contains("railroad") || lower.contains("orders")) { advice.append("• Trains and orders: check arrival status, load available requested goods, and send when ready.\\n"); matched=true; }
                if(lower.contains("barn") || lower.contains("storage") || lower.contains("capacity")) { advice.append("• Barn: review storage capacity before collecting more goods.\\n"); matched=true; }
                if(lower.contains("expansion") || lower.contains("land")) { advice.append("• Town expansion: review available land and required materials before spending resources.\\n"); matched=true; }
            } else {
                if(lower.contains("food") || lower.contains("stone") || lower.contains("timber") || lower.contains("ore")) { advice.append("• Resources: review production and collect available resources.\\n"); matched=true; }
                if(lower.contains("research") || lower.contains("academy")) { advice.append("• Research: check the active research queue.\\n"); matched=true; }
                if(lower.contains("training") || lower.contains("barracks")) { advice.append("• Troops: review training queue and hospital capacity.\\n"); matched=true; }
                if(lower.contains("guild")) { advice.append("• Guild: check gifts and help requests.\\n"); matched=true; }
                if(lower.contains("shield")) { advice.append("• Shield: verify expiry and set a reminder.\\n"); matched=true; }
                if(lower.contains("building") || lower.contains("upgrade")) { advice.append("• Buildings: check upgrade timers and available construction queue.\\n"); matched=true; }
            }
            if(!matched) advice.append("No known screen keywords matched. Keep the game open and rescan, or review the OCR text manually.\\n");
            advice.append("\\nOCR TEXT:\\n").append(text);
        }
        new AlertDialog.Builder(this).setTitle("Offline AI Commander").setMessage(advice.toString()).setPositiveButton("OK",null).show();
    }
    private void findGameApps() {
        lordsApps.clear(); townshipApps.clear();
        Intent query = new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = pm.queryIntentActivities(query,0);
        for (ResolveInfo r: all) {
            String label = String.valueOf(r.loadLabel(pm)).toLowerCase(Locale.ROOT);
            String pkg = r.activityInfo.packageName.toLowerCase(Locale.ROOT);
            if (label.contains("lords mobile") || pkg.contains("lordsmobile")) lordsApps.add(r);
            if (label.contains("township") || pkg.contains("township")) townshipApps.add(r);
        }
        Comparator<ResolveInfo> byName=(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm)));
        Collections.sort(lordsApps,byName); Collections.sort(townshipApps,byName);
        List<ResolveInfo> found=selectedGame.equals("Township")?townshipApps:lordsApps;
        status.setText(found.size()+" "+selectedGame+" launcher entr"+(found.size()==1?"y":"ies")+" found in this Android profile.");
    }
    private void launchSelectedGame() {
        List<ResolveInfo> found=selectedGame.equals("Township")?townshipApps:lordsApps;
        if(found.isEmpty()) { findGameApps(); Toast.makeText(this,selectedGame+" was not detected. Install it in this Android profile, then rescan.",Toast.LENGTH_LONG).show(); return; }
        ResolveInfo r=found.get(0);
        Intent launch=new Intent(Intent.ACTION_MAIN); launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(r.activityInfo.packageName,r.activityInfo.name); launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(launch); status.setText("Launching "+r.loadLabel(getPackageManager())); }
        catch(Exception e) { Toast.makeText(this,"Could not launch game: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    private void launchLord(int index) { selectedGame="Lords Mobile"; launchSelectedGame(); }
    private void openCloneHelp() {
        new AlertDialog.Builder(this).setTitle("OnePlus cloned game")
          .setMessage("This build is configured for one Lords Mobile account.")
          .setPositiveButton("OK",null).show();
    }
    private void askAiTargetTap() {
        EditText command=new EditText(this);
        command.setSingleLine(true);
        command.setHint("Example: tap Help, Collect, or Train");
        new AlertDialog.Builder(this).setTitle("AI target tap")
            .setMessage("Keep the game visible and Live Auto OCR running. Describe the visible button or label you want. Kingdom Bot will locate its OCR box and ask before tapping.")
            .setView(command)
            .setPositiveButton("FIND TARGET",(d,w)->{
                String instruction=command.getText().toString().trim();
                if(instruction.isEmpty()) { Toast.makeText(this,"Enter a visible target.",Toast.LENGTH_SHORT).show(); return; }
                locateTargetWithAi(instruction);
            }).setNegativeButton("CANCEL",null).show();
    }
    private void locateTargetWithAi(String instruction) {
        String raw=prefs.getString("last_ocr_boxes","");
        if(raw.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("No screen locations")
                .setMessage("Start Live Auto OCR, approve screen capture, and keep the game visible.").setPositiveButton("OK",null).show();
            return;
        }
        status.setText("AI is locating the target...");
        aiExecutor.execute(() -> {
            try {
                JSONArray boxes=new JSONArray(raw);
                StringBuilder labels=new StringBuilder();
                for(int i=0;i<boxes.length();i++) labels.append(i+1).append(". ").append(boxes.getJSONObject(i).optString("text","")).append("\\n");
                String prompt="You help locate a game UI target using OCR labels. User instruction: "+instruction+
                    "\\nGame: "+selectedGame+"\\nVisible OCR labels:\\n"+labels+
                    "\\nChoose only the single label that best matches the requested visible target. Return only exact label text from the list. If no safe clear match, return NONE. Do not invent labels.";
                generateWithFirebaseAi(prompt, chosen -> {
                    int found=-1;
                    String wanted=chosen.trim().toLowerCase(Locale.ROOT);
                    if(!wanted.equals("none")) {
                        for(int i=0;i<boxes.length();i++) {
                            String label=boxes.optJSONObject(i).optString("text","").trim().toLowerCase(Locale.ROOT);
                            if(!label.isEmpty() && (label.equals(wanted) || label.contains(wanted) || wanted.contains(label))) { found=i; break; }
                        }
                    }
                    if(found<0) {
                        mainHandler.post(()->new AlertDialog.Builder(this).setTitle("Target not found")
                            .setMessage("Gemini couldn't identify a clear matching OCR label. Try the exact visible button text.")
                            .setPositiveButton("OK",null).show());
                        return;
                    }
                    JSONObject box=boxes.optJSONObject(found);
                    float x=(box.optInt("left")+box.optInt("right"))/2f;
                    float y=(box.optInt("top")+box.optInt("bottom"))/2f;
                    String label=box.optString("text","target");
                    mainHandler.post(()->{
                        status.setText("Target found: "+label);
                        new AlertDialog.Builder(this).setTitle("Confirm AI tap")
                            .setMessage("Target: "+label+"\\nTap position: "+Math.round(x)+", "+Math.round(y)+
                                "\\n\\nCheck that this is the correct game button. Nothing is tapped until you confirm.")
                            .setPositiveButton("TAP",(dialog,which)->{
                                if(!MacroAccessibilityService.isEnabled()) {
                                    new AlertDialog.Builder(this).setTitle("Accessibility required")
                                        .setMessage("Enable Kingdom Bot in Android Accessibility settings to tap the game screen.")
                                        .setPositiveButton("OPEN SETTINGS",(dd,ww)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                                        .setNegativeButton("CANCEL",null).show();
                                } else {
                                    boolean ok=MacroAccessibilityService.tapAt(x,y);
                                    status.setText(ok?"AI target tap sent.":"Tap failed. Keep the game visible and stop any running macro.");
                                    Toast.makeText(this,ok?"Tap sent":"Tap unavailable",Toast.LENGTH_LONG).show();
                                }
                            }).setNegativeButton("CANCEL",null).show();
                    });
                }, error -> mainHandler.post(()->new AlertDialog.Builder(this).setTitle("AI target error")
                    .setMessage(error).setPositiveButton("OK",null).show()));
            } catch(Exception e) {
                String message=e.getMessage()==null?"Could not read OCR locations.":e.getMessage();
                mainHandler.post(()->new AlertDialog.Builder(this).setTitle("Target not found").setMessage(message).setPositiveButton("OK",null).show());
            }
        });
    }

    private void showDebugTokenHelper() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(8),dp(18),dp(4));
        TextView instructions = new TextView(this);
        instructions.setText("1. Tap TEST GEMINI CONNECTION to initialize Firebase App Check.\\n\\n2. In AndroidIDE Logcat, search for DebugAppCheckProvider.\\n\\n3. Copy the value after 'Debug secret token' and paste it below.\\n\\nAndroid prevents RallyMax from reading its own private Logcat, so this one copy step is required.");
        instructions.setTextColor(Color.WHITE);
        instructions.setTextSize(14);
        box.addView(instructions);
        EditText tokenInput = new EditText(this);
        tokenInput.setHint("Paste Firebase App Check debug token");
        tokenInput.setSingleLine(true);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        tokenInput.setTextColor(Color.WHITE);
        tokenInput.setHintTextColor(Color.LTGRAY);
        box.addView(tokenInput,new LinearLayout.LayoutParams(-1,dp(54)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Firebase AI debug token").setView(box)
            .setPositiveButton("COPY TOKEN",null)
            .setNeutralButton("OPEN FIREBASE",(d,w)->openUrl("https://console.firebase.google.com/project/gen-lang-client-0295439092/appcheck"))
            .setNegativeButton("CLOSE",null).create();
        dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String token=tokenInput.getText().toString().trim();
            if(token.isEmpty()) { tokenInput.setError("Paste the token copied from Logcat first."); return; }
            android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Firebase App Check debug token",token));
            Toast.makeText(this,"Debug token copied. Register it in Firebase App Check.",Toast.LENGTH_LONG).show();
        }));
        dialog.show();
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch(Exception e) { Toast.makeText(this,"Could not open link.",Toast.LENGTH_SHORT).show(); }
    }
}