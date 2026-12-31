package com.ev.aio;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.DhcpInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;
    private TextView status, output;
    private EditText hubIp, j4Ip, oppoIp;
    private Button refresh;
    private String role;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ev_universal", MODE_PRIVATE);
        String model = BuildInfo.model();
        if (model.contains("T355")) role = "HUB";
        else if (model.contains("OPD2481") || android.os.Build.VERSION.SDK_INT >= 35) role = "CONTROLLER";
        else role = "NODE";
        buildBase();
        if ("HUB".equals(role)) showHub();
        else if ("CONTROLLER".equals(role)) showController();
        else showNode();
        addAppLibraryButton();
    }

    private void buildBase() {
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22,26,22,28); root.setBackgroundColor(0xFF101827);
        scroll.addView(root); setContentView(scroll);
        TextView title = new TextView(this); title.setText("E.V. UNIVERSAL AIO");
        title.setTextSize(25); title.setTextColor(0xFFFFFFFF); title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView device = new TextView(this);
        device.setText(android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+" • Android "+android.os.Build.VERSION.RELEASE+"\nAUTO ROLE: "+role);
        device.setTextColor(0xFF9FB3C8); device.setGravity(Gravity.CENTER); device.setPadding(0,9,0,18);
        root.addView(device);
        status = new TextView(this); status.setTextSize(17); status.setTextColor(0xFF63E6BE);
        status.setPadding(0,10,0,12); root.addView(status);
        output = new TextView(this); output.setTextColor(0xFFDAE5F0); output.setTextSize(15);
        root.addView(output);
    }

    private void showHub() {
        status.setText("HUB MODE • ONE CENTRAL ADDRESS");
        addLabel("J4+ node address"); j4Ip = addField(prefs.getString("j4_ip",""), "192.168.x.x:8765");
        addLabel("OPPO A12 node address"); oppoIp = addField(prefs.getString("oppo_ip",""), "192.168.x.x:8765");
        Button scan = addButton("AUTO-DETECT DEVICES");
        scan.setOnClickListener(v -> discover(scan));
        addButton("SAVE NODE ADDRESSES").setOnClickListener(v -> saveNodes());
        addButton("START E.V. HUB").setOnClickListener(v -> { saveNodes(); startServer(); status.setText("HUB STARTING • PORT 8765"); });
        addButton("STOP E.V. HUB").setOnClickListener(v -> { stopService(new Intent(this,ServerService.class)); status.setText("HUB STOPPED"); });
        output.setText("This SM-T355Y is the central hub. Install this same APK on J4+ and OPPO A12; their apps automatically run as nodes. All devices must use the same trusted Wi-Fi.");
    }

    private void showNode() {
        status.setText("NODE MODE • THIS DEVICE IS READY TO JOIN THE HUB");
        output.setText("This device runs the E.V. local node service. Install the same Universal APK on the SM-T355Y hub and OPD2481 controller. Keep all devices on the same trusted Wi-Fi.");
        addButton("START / RESTART NODE").setOnClickListener(v -> { startServer(); status.setText("NODE ONLINE • PORT 8765"); });
        addButton("STOP NODE").setOnClickListener(v -> { stopService(new Intent(this,ServerService.class)); status.setText("NODE STOPPED"); });
        startServer();
        status.setText("NODE SERVICE STARTING • PORT 8765");
    }

    private void showController() {
        status.setText("CONTROLLER MODE • CONNECT TO THE HUB");
        hubIp = addField(prefs.getString("hub_ip",""), "SM-T355Y hub IP:8765");
        Button scanHub = addButton("AUTO-DETECT SM-T355Y HUB");
        scanHub.setOnClickListener(v -> discoverHub(scanHub));
        refresh = addButton("REFRESH ALL DEVICES");
        refresh.setOnClickListener(v -> refreshHub());
        output.setText("Enter the SM-T355Y hub address. The hub collects the J4+ and OPPO A12 node status. This screen uses one hub IP.");
    }

    private void addAppLibraryButton() {
        addButton("OPEN INSTALLED APP LIBRARY").setOnClickListener(v -> showApps());
    }

    private void showApps() {
        root.removeAllViews();
        TextView heading = new TextView(this); heading.setText("INSTALLED APPS");
        heading.setTextSize(23); heading.setTextColor(0xFFFFFFFF); root.addView(heading);
        Button back = addButton("BACK TO E.V. DASHBOARD");
        back.setOnClickListener(v -> recreate());
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        Collections.sort(apps, (a,b) -> pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        int shown=0;
        for (ApplicationInfo app: apps) {
            Intent launch = pm.getLaunchIntentForPackage(app.packageName);
            if (launch == null) continue;
            Button item = addButton(pm.getApplicationLabel(app).toString());
            item.setOnClickListener(v -> { try { startActivity(launch); } catch(Exception ignored) {} });
            shown++;
        }
        TextView count = new TextView(this); count.setText("Launchable apps: "+shown);
        count.setTextColor(0xFF9FB3C8); root.addView(count,0);
    }

    private void discoverHub(Button button) {
        button.setEnabled(false); status.setText("SEARCHING FOR SM-T355Y HUB...");
        new Thread(() -> {
            DatagramSocket socket = null;
            String found = null;
            try {
                WifiManager wifi = (WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
                DhcpInfo dhcp = wifi.getDhcpInfo();
                int broadcast = (dhcp.ipAddress & dhcp.netmask) | ~dhcp.netmask;
                socket = new DatagramSocket();
                socket.setBroadcast(true);
                socket.setSoTimeout(350);
                byte[] msg = "EV_DISCOVER_V1".getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(msg, msg.length,
                        InetAddress.getByName(Formatter.formatIpAddress(broadcast)), 8766));
                long until = System.currentTimeMillis() + 3000;
                byte[] buf = new byte[1024];
                while (System.currentTimeMillis() < until && found == null) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buf, buf.length);
                        socket.receive(packet);
                        JSONObject info = new JSONObject(new String(packet.getData(), packet.getOffset(),
                                packet.getLength(), StandardCharsets.UTF_8));
                        String device = info.optString("device", "").toLowerCase(Locale.ROOT);
                        if (device.contains("t355")) found = packet.getAddress().getHostAddress() + ":8765";
                    } catch (SocketTimeoutException ignored) { }
                }
            } catch (Exception ignored) {
            } finally { if (socket != null) socket.close(); }
            final String address = found;
            runOnUiThread(() -> {
                if (address != null) {
                    hubIp.setText(address);
                    prefs.edit().putString("hub_ip", address).apply();
                    status.setText("SM-T355Y HUB FOUND • " + address);
                } else {
                    status.setText("HUB NOT FOUND • CHECK SAME WI-FI OR ENTER IP");
                }
                button.setEnabled(true);
            });
        }, "EV-Hub-Discovery").start();
    }

    private void refreshHub() {
        String value=hubIp.getText().toString().trim();
        prefs.edit().putString("hub_ip",value).apply();
        if(value.isEmpty()){status.setText("ENTER HUB IP");return;}
        final String base=(value.startsWith("http://")||value.startsWith("https://"))?value:"http://"+value;
        final String url=base.endsWith("/")?base.substring(0,base.length()-1):base;
        refresh.setEnabled(false); status.setText("CHECKING HUB...");
        new Thread(() -> {
            try {
                JSONArray list=new JSONArray(getText(url+"/api/devices"));
                StringBuilder b=new StringBuilder(); int online=0;
                for(int i=0;i<list.length();i++){
                    JSONObject d=list.getJSONObject(i); boolean ok="online".equals(d.optString("status"));
                    if(ok)online++;
                    b.append(ok?"● ONLINE  ":"○ OFFLINE  ").append(d.optString("node","DEVICE")).append("\n");
                    b.append("  ").append(d.optString("device","Unknown")).append(" • Android ").append(d.optString("android","?")).append("\n");
                    b.append("  Battery ").append(d.optInt("batteryPercent",-1)).append("% • ").append(d.optBoolean("charging")?"Charging":"Not charging").append("\n\n");
                }
                final String result=b.toString(); final int count=online;
                runOnUiThread(() -> {status.setText("HUB ONLINE • "+count+"/"+list.length()+" DEVICES ONLINE");output.setText(result);refresh.setEnabled(true);});
            } catch(Exception e){runOnUiThread(() -> {status.setText("HUB OFFLINE • CHECK IP / WI-FI");refresh.setEnabled(true);});}
        },"EV-Universal-Monitor").start();
    }

    private String getText(String address) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
        try { c.setConnectTimeout(5000); c.setReadTimeout(7000); InputStream in=c.getInputStream();
            ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[1024]; int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n); return new String(out.toByteArray(),StandardCharsets.UTF_8);
        } finally {c.disconnect();}
    }

    private void discover(Button button) {
        button.setEnabled(false); status.setText("SCANNING WI-FI...");
        new Thread(() -> {
            Map<String,String> found=new HashMap<>(); DatagramSocket socket=null;
            try {
                WifiManager wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
                DhcpInfo dhcp=wifi.getDhcpInfo(); int broadcast=(dhcp.ipAddress&dhcp.netmask)|~dhcp.netmask;
                socket=new DatagramSocket(); socket.setBroadcast(true); socket.setSoTimeout(350);
                byte[] msg="EV_DISCOVER_V1".getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(msg,msg.length,InetAddress.getByName(Formatter.formatIpAddress(broadcast)),8766));
                long until=System.currentTimeMillis()+3000; byte[] buf=new byte[1024];
                while(System.currentTimeMillis()<until){try{
                    DatagramPacket p=new DatagramPacket(buf,buf.length);socket.receive(p);
                    JSONObject d=new JSONObject(new String(p.getData(),p.getOffset(),p.getLength(),StandardCharsets.UTF_8));
                    String name=d.optString("device","").toLowerCase(), ip=p.getAddress().getHostAddress()+":8765";
                    if(name.contains("j4"))found.put("j4",ip); else if(name.contains("oppo")||name.contains("cph2083"))found.put("oppo",ip);
                }catch(SocketTimeoutException ignored){}}
            }catch(Exception ignored){}finally{if(socket!=null)socket.close();}
            runOnUiThread(() -> {if(found.containsKey("j4"))j4Ip.setText(found.get("j4"));if(found.containsKey("oppo"))oppoIp.setText(found.get("oppo"));saveNodes();status.setText(found.isEmpty()?"NO NODES FOUND • USE MANUAL IP":"DEVICE SCAN COMPLETE");button.setEnabled(true);});
        },"EV-Universal-Discovery").start();
    }

    private void saveNodes(){prefs.edit().putString("j4_ip",j4Ip.getText().toString().trim()).putString("oppo_ip",oppoIp.getText().toString().trim()).apply();}
    private void startServer(){try{startService(new Intent(this,ServerService.class));}catch(Exception e){status.setText("SERVICE START FAILED");}}
    private void addLabel(String value){TextView t=new TextView(this);t.setText(value);t.setTextColor(0xFF9FB3C8);t.setPadding(0,12,0,3);root.addView(t);}
    private EditText addField(String value,String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);e.setTextColor(0xFFFFFFFF);e.setHintTextColor(0xFF718096);e.setInputType(17);root.addView(e);return e;}
    private Button addButton(String value){Button b=new Button(this);b.setText(value);root.addView(b);return b;}
    private static class BuildInfo { static String model(){return android.os.Build.MODEL==null?"":android.os.Build.MODEL.toUpperCase(Locale.ROOT);} }
}
