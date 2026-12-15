package com.kingdombot.tablet;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.documentfile.provider.DocumentFile;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AutoOcrWorker extends Worker {
    public AutoOcrWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        Context context=getApplicationContext();
        SharedPreferences prefs=context.getSharedPreferences("kingdom_bot",Context.MODE_PRIVATE);
        String treeText=prefs.getString("auto_ocr_tree",null);
        if(treeText==null) return Result.success();
        try {
            DocumentFile root=DocumentFile.fromTreeUri(context,Uri.parse(treeText));
            if(root==null || !root.canRead()) return Result.retry();
            List<DocumentFile> images=new ArrayList<>();
            collectImages(root,images,0);
            long last=prefs.getLong("last_auto_ocr_modified",0L);
            DocumentFile newest=null;
            for(DocumentFile f:images) {
                if(f.lastModified()>last && (newest==null || f.lastModified()>newest.lastModified())) newest=f;
            }
            if(newest==null) return Result.success();
            Bitmap bitmap;
            try(InputStream in=context.getContentResolver().openInputStream(newest.getUri())) {
                if(in==null) return Result.retry();
                bitmap=BitmapFactory.decodeStream(in);
            }
            if(bitmap==null) return Result.success();
            TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            try {
                com.google.mlkit.vision.text.Text result=Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap,0)));
                StringBuilder text=new StringBuilder();
                for(Text.TextBlock block:result.getTextBlocks()) text.append(block.getText()).append("\n\n");
                prefs.edit().putString("last_ocr_text",text.toString().trim())
                    .putLong("last_auto_ocr_modified",newest.lastModified()).apply();
            } finally {
                recognizer.close();
                bitmap.recycle();
            }
            return Result.success();
        } catch(Exception e) {
            return Result.retry();
        }
    }

    private void collectImages(DocumentFile folder,List<DocumentFile> out,int depth) {
        if(depth>4) return;
        DocumentFile[] files=folder.listFiles();
        if(files==null) return;
        for(DocumentFile f:files) {
            if(f.isDirectory()) collectImages(f,out,depth+1);
            else {
                String type=f.getType();
                if(type!=null && type.startsWith("image/")) out.add(f);
            }
        }
    }
}
