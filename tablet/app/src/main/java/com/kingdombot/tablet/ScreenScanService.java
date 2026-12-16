package com.kingdombot.tablet;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.nio.ByteBuffer;

public class ScreenScanService extends Service {
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private TextRecognizer recognizer;
    private boolean busy=false;
    private long lastScan=0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable heartbeat= new Runnable(){ public void run(){ if(projection!=null) handler.postDelayed(this,1000); }};
    @Override public void onCreate(){ super.onCreate(); recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS); }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null) return START_NOT_STICKY;
        createChannel();
        Notification n=new NotificationCompat.Builder(this,"kingdom_scan").setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("Kingdom Bot live OCR").setContentText("Reading screen in memory — no screenshots saved").setOngoing(true).build();
        if(Build.VERSION.SDK_INT>=29) startForeground(42,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION); else startForeground(42,n);
        int code=intent.getIntExtra("result_code",Activity.RESULT_CANCELED);
        Intent data=intent.getParcelableExtra("projection_data");
        if(data==null || code!=Activity.RESULT_OK){ stopSelf(); return START_NOT_STICKY; }
        try {
            MediaProjectionManager mgr=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            projection=mgr.getMediaProjection(code,data);
            DisplayMetrics dm=new DisplayMetrics();
            WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            if(Build.VERSION.SDK_INT>=30){ android.view.Display d=wm.getDefaultDisplay(); d.getRealMetrics(dm); } else wm.getDefaultDisplay().getRealMetrics(dm);
            int width=dm.widthPixels, height=dm.heightPixels, density=dm.densityDpi;
            reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2);
            reader.setOnImageAvailableListener(this::onImage,this.handler);
            projection.registerCallback(new MediaProjection.Callback(){ @Override public void onStop(){ stopSelf(); }},handler);
            display=projection.createVirtualDisplay("KingdomBotLiveOCR",width,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
            handler.post(heartbeat);
        } catch(Exception e){ stopSelf(); }
        return START_NOT_STICKY;
    }
    private void onImage(ImageReader source){
        Image image=null;
        try{
            image=source.acquireLatestImage();
            if(image==null || busy || System.currentTimeMillis()-lastScan<950) return;
            busy=true; lastScan=System.currentTimeMillis();
            Image.Plane plane=image.getPlanes()[0]; ByteBuffer buffer=plane.getBuffer();
            int pixelStride=plane.getPixelStride(), rowStride=plane.getRowStride();
            int width=image.getWidth(), height=image.getHeight();
            Bitmap padded=Bitmap.createBitmap(rowStride/pixelStride,height,Bitmap.Config.ARGB_8888);
            padded.copyPixelsFromBuffer(buffer);
            Bitmap frame=Bitmap.createBitmap(padded,0,0,width,height); padded.recycle();
            image.close(); image=null;
            recognizer.process(InputImage.fromBitmap(frame,0)).addOnSuccessListener(result->{
                StringBuilder out=new StringBuilder();
                org.json.JSONArray boxes=new org.json.JSONArray();
                for(Text.TextBlock block:result.getTextBlocks()) {
                    out.append(block.getText()).append("\n");
                    android.graphics.Rect bounds=block.getBoundingBox();
                    if(bounds!=null) {
                        try {
                            org.json.JSONObject item=new org.json.JSONObject();
                            item.put("text",block.getText());
                            item.put("left",bounds.left); item.put("top",bounds.top);
                            item.put("right",bounds.right); item.put("bottom",bounds.bottom);
                            boxes.put(item);
                        } catch (org.json.JSONException ignored) { }
                    }
                }
                getSharedPreferences("kingdom_bot",MODE_PRIVATE).edit()
                    .putString("last_ocr_text",out.toString().trim())
                    .putString("last_ocr_boxes",boxes.toString())
                    .putInt("last_ocr_width",width).putInt("last_ocr_height",height)
                    .putLong("last_live_ocr_time",System.currentTimeMillis()).apply();
            }).addOnCompleteListener(task->{ frame.recycle(); busy=false; });
        }catch(Exception e){ busy=false; }
        finally{ if(image!=null) image.close(); }
    }
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){ NotificationChannel c=new NotificationChannel("kingdom_scan","Kingdom Bot screen scanning",NotificationManager.IMPORTANCE_LOW); ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c); }
    }
    @Override public void onDestroy(){
        handler.removeCallbacksAndMessages(null);
        if(display!=null) display.release();
        if(reader!=null) reader.close();
        if(projection!=null) projection.stop();
        if(recognizer!=null) recognizer.close();
        stopForeground(true); super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent i){ return null; }
}
