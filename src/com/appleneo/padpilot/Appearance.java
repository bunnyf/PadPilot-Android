package com.appleneo.padpilot;

import android.app.Activity;
import android.app.Dialog;
import android.app.AlertDialog;
import android.os.CancellationSignal;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static android.view.ViewGroup.LayoutParams.*;

/** Foreground settings. Only a resized, metadata-free copy of the selected image is kept. */
final class Appearance {
    private static final int PICK=6701, DRIVE=6702, PHOTO=-1;
    private static final String BG="appearance.background";
    private static final int MINT=0xff6df4de, WHITE=0xfff0f7ff, SUB=0xffb7cde6;
    private static final int[] COLORS={0xff0c1426,0xff103f44,0xff1e365d,0xff392c5a,0xff502b40,0xff292e35};
    private final Pilot ui;
    private final View root;
    private final Runnable onChange;
    private final SharedPreferences prefs;
    private final ExecutorService worker=Executors.newFixedThreadPool(2);
    private final File image;
    private Dialog dialog;
    private Bitmap bitmap;
    private boolean closed, loading;
    private int generation;
    private Dialog progress;
    private Runnable timeout;
    private CancellationSignal signal;
    private Uri pending;
    private boolean fromDrive;
    private static final String PENDING="appearance.import";
    void save(Bundle state){
        if(pending!=null){
            state.putParcelable(PENDING,pending);
            state.putBoolean(PENDING+".drive",fromDrive);
        }
    }
    void restore(Bundle state){
        Uri uri=state==null?null:state.getParcelable(PENDING);
        if(uri!=null){
            fromDrive=state.getBoolean(PENDING+".drive");
            load(uri);
        }else apply();
    }

    Appearance(Pilot ui, View root, Runnable onChange){
        this.ui=ui;this.root=root;this.onChange=onChange;
        prefs=ui.getPreferences(0);
        image=new File(ui.getFilesDir(),"pad-background.jpg");
    }
    private int selection(){
        int value=prefs.getInt(BG,0);
        return value>=PHOTO && value<COLORS.length ? value : 0;
    }
    boolean customized(){return selection()!=0;}
    private String tr(String zh,String tw,String en){
        switch(ui.language()){
            case "zh": return zh;
            case "zh-TW": return tw;
            default: return en;
        }
    }
    private int dp(int n){return Math.round(n*ui.getResources().getDisplayMetrics().density);}
    private void toast(String msg){Toast.makeText(ui,msg,Toast.LENGTH_LONG).show();}
    private void heading(LinearLayout box,String title){
        TextView t=new TextView(ui);
        t.setText(title);t.setTextColor(MINT);t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);t.setAccessibilityHeading(true);
        t.setPadding(dp(3),dp(7),dp(3),dp(4));box.addView(t);
    }
    private Button button(String text,int color,boolean selected,Runnable run){
        Button b=new Button(ui);
        b.setAllCaps(false);b.setText(text);b.setTextSize(15);b.setTextColor(WHITE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(43));b.setMinimumHeight(dp(43));
        b.setGravity(Gravity.CENTER);b.setSelected(selected);
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(13));
        g.setStroke(dp(selected?2:1),selected?MINT:0x50adc3dc);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x446df4de),g,null));
        b.setPadding(dp(5),dp(6),dp(5),dp(6));
        b.setOnClickListener(v->run.run());
        return b;
    }
    private void dismiss(){
        if(dialog!=null)dialog.dismiss();
        dialog=null;
    }
    void rearrange(){if(dialog!=null)show();}
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(ui);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    void show(){
        if(closed||ui.isFinishing())return;
        dismiss();
        int screenWidth=ui.getWindow().getDecorView().getWidth();
        boolean wide=screenWidth>=dp(570);
        int width=Math.min(dp(wide?664:420),screenWidth-dp(24));
        LinearLayout panel=column();
        panel.setPadding(dp(15),dp(9),dp(15),dp(12));
        LinearLayout head=new LinearLayout(ui);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(ui);
        title.setText(tr("设置","設定","Settings"));title.setTextColor(WHITE);
        title.setTextSize(20);title.setTypeface(Typeface.DEFAULT_BOLD);title.setPadding(dp(3),0,0,0);
        head.addView(title,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));
        Button done=button(tr("完成","完成","Done"),MINT,true,this::dismiss);
        done.setTextColor(COLORS[0]);head.addView(done,dp(82),dp(42));
        panel.addView(head,MATCH_PARENT,dp(46));
        ScrollView scroll=new ScrollView(ui);
        panel.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT,1));
        LinearLayout groups=new LinearLayout(ui);
        groups.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        scroll.addView(groups,MATCH_PARENT,WRAP_CONTENT);
        LinearLayout languages=column(),box=column();
        if(wide){
            groups.addView(languages,new LinearLayout.LayoutParams(0,WRAP_CONTENT,36));
            groups.addView(new Space(ui),dp(14),1);
            groups.addView(box,new LinearLayout.LayoutParams(0,WRAP_CONTENT,64));
        }else{
            groups.addView(languages,MATCH_PARENT,WRAP_CONTENT);
            groups.addView(box,MATCH_PARENT,WRAP_CONTENT);
        }
        heading(languages,tr("界面语言","介面語言","Language"));
        String[] codes={"system","zh","zh-TW","en"};
        String[] names={tr("跟随系统","跟隨系統","System default"),"简体中文","繁體中文","English"};
        String saved=prefs.getString("language","system");
        RadioGroup group=new RadioGroup(ui);
        languages.addView(group,MATCH_PARENT,WRAP_CONTENT);
        for(int i=0;i<codes.length;i++){
            RadioButton radio=new RadioButton(ui);
            radio.setId(View.generateViewId());radio.setTag(codes[i]);radio.setText(names[i]);
            radio.setTextColor(WHITE);radio.setTextSize(16);radio.setMinHeight(dp(48));
            group.addView(radio,MATCH_PARENT,WRAP_CONTENT);
            if(codes[i].equals(saved))group.check(radio.getId());
        }
        group.setOnCheckedChangeListener((g,id)->{
            View item=g.findViewById(id);
            if(item==null || saved.equals(item.getTag()))return;
            prefs.edit().putString("language",(String)item.getTag()).apply();
            dismiss();apply();onChange.run();show();
        });
        heading(box,tr("背景颜色","背景顏色","Background color"));
        String[] palette={tr("默认","預設","Default"),tr("松石","松石","Teal"),
            tr("深海","深海","Ocean"),tr("鸢尾","鳶尾","Iris"),
            tr("莓果","莓果","Berry"),tr("石墨","石墨","Graphite")};
        int selected=selection();
        for(int i=0;i<COLORS.length;i+=3){
            LinearLayout row=new LinearLayout(ui);
            box.addView(row,MATCH_PARENT,WRAP_CONTENT);
            for(int j=0;j<3;j++){
                final int k=i+j;
                Button b=button(palette[k],COLORS[k],selected==k,()->{dismiss();choose(k);});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,WRAP_CONTENT,1);
                p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,p);
            }
        }
        heading(box,tr("背景图片","背景圖片","Background image"));
        if(selected==PHOTO&&bitmap!=null){
            ImageView preview=new ImageView(ui);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            preview.setImageBitmap(bitmap);
            preview.setContentDescription(tr("当前背景预览","目前背景預覽","Current background preview"));
            box.addView(preview,MATCH_PARENT,dp(72));
            box.addView(new Space(ui),1,dp(8));
        }
        TextView info=new TextView(ui);
        info.setText(tr("图片限 20 MB，选图时蓝牙可能暂时断开。选用纯色会移除图片。",
            "圖片限 20 MB，選圖時藍牙可能暫時中斷。選用純色會移除圖片。",
            "Up to 20 MB. Bluetooth may disconnect while choosing a photo. Choosing a color removes the photo."));
        info.setTextColor(SUB);info.setTextSize(12);info.setPadding(dp(3),dp(4),dp(3),0);
        LinearLayout sources=new LinearLayout(ui);
        sources.addView(button(selected==PHOTO?tr("更换图片","更換圖片","Replace image"):
            tr("选择图片","選擇圖片","Choose image"),0xff233957,false,()->pick(false)),
            new LinearLayout.LayoutParams(0,MATCH_PARENT,1));
        if(BackgroundImage.picker(true).resolveActivity(ui.getPackageManager())!=null){
            sources.addView(new Space(ui),dp(8),1);
            sources.addView(button("Google Drive",0xff233957,false,()->pick(true)),
                new LinearLayout.LayoutParams(0,MATCH_PARENT,1));
        }
        box.addView(sources,MATCH_PARENT,WRAP_CONTENT);
        if(selected==PHOTO){
            box.addView(new Space(ui),1,dp(8));
            box.addView(button(tr("移除图片并恢复默认","移除圖片並恢復預設","Remove image and reset"),
                COLORS[0],false,()->{dismiss();choose(0);}),MATCH_PARENT,WRAP_CONTENT);
        }
        box.addView(info);
        dialog=new Dialog(ui,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog.setContentView(panel);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff111e33);bg.setCornerRadius(dp(20));
        dialog.getWindow().setBackgroundDrawable(bg);
        dialog.setOnDismissListener(d->{if(dialog==d)dialog=null;});
        dialog.show();
        dialog.getWindow().setLayout(width,WRAP_CONTENT);
    }
    private void choose(int index){
        cancelLoad();bitmap=null;
        prefs.edit().putInt(BG,index).apply();
        image.delete();
        apply();onChange.run();
    }
    private void pick(boolean drive){
        try{
            ui.startActivityForResult(BackgroundImage.picker(drive),drive?DRIVE:PICK);
            dismiss();
        }catch(RuntimeException e){
            if(drive)toast(tr("无法打开 Google Drive，请点「选择图片」。","無法開啟 Google Drive，請點「選擇圖片」。","Cannot open Google Drive. Try the system picker."));
            else toast(tr("无法打开系统选图工具","無法開啟系統選圖工具","Cannot open the system image picker."));
        }
    }
    boolean onResult(int request,int result,Intent data){
        if(request!=PICK&&request!=DRIVE)return false;
        if(closed)return true;
        fromDrive=request==DRIVE;
        String source=fromDrive?"Drive":"System";
        if(result!=Activity.RESULT_OK){
            android.util.Log.i("PadPilot",source+" picker returned without a selection");
            show();
            toast(fromDrive?tr("未收到图片。请确认 Drive 能打开原图后重试。","未收到圖片。請確認 Drive 能開啟原圖後重試。","No image received. Check that Drive can open the original and try again."):
                tr("未选取图片，背景未变。","未選取圖片，背景未變。","No image selected. Background unchanged."));
            return true;
        }
        Uri uri;
        try{uri=BackgroundImage.selected(data);}
        catch(RuntimeException e){uri=null;}
        android.util.Log.i("PadPilot",source+(uri==null?" picker returned no content URI":" image received"));
        if(uri==null)error(Failure.READ,null);
        else load(uri);
        return true;
    }
    private enum Failure { READ, SIZE, DECODE, SAVE, TIMEOUT }
    private void error(Failure failure,Uri source){
        if(closed||ui.isFinishing())return;
        android.util.Log.w("PadPilot","Background import: "+failure);
        String msg;
        switch(failure){
            case SIZE:msg=tr("图片超过 20 MB，请选择较小的图片。","圖片超過 20 MB，請選擇較小的圖片。","Select an image up to 20 MB.");break;
            case DECODE:msg=tr("图片过大、损坏或格式不支持，请换一张 JPG 或 PNG。","圖片過大、損毀或格式不支援，請改選 JPG 或 PNG。","Image too large, damaged or unsupported. Try a JPG or PNG.");break;
            case SAVE:msg=tr("无法保存图片，请检查手机剩余空间。","無法儲存圖片，請檢查手機剩餘空間。","Cannot save the image. Check available storage.");break;
            case TIMEOUT:msg=tr("读取图片超时。请检查网络，或先把云端图片下载到手机。","讀取圖片逾時。請檢查網路，或先將雲端圖片下載到手機。","Loading timed out. Check your connection or download the image to your phone first.");break;
            default:msg=tr("无法读取图片。请确认文件可打开，或先把云端图片下载到手机。","無法讀取圖片。請確認檔案可開啟，或先將雲端圖片下載到手機。","Cannot read this file. Check access or download the image to your phone first.");
        }
        dismiss();
        if(fromDrive && (failure==Failure.READ||failure==Failure.TIMEOUT)){
            msg=tr("Google Drive 未能提供完整图片。请确认手机能在 Drive 打开原图，再点「重试」。也可以先在 Drive 将图片设为离线可用。",
                "Google Drive 未能提供完整圖片。請確認手機能在 Drive 開啟原圖，再點「重試」。也可以先在 Drive 將圖片設為離線可用。",
                "Could not read the full image from Google Drive. Check that Drive can open the original or make it available offline, then retry.");
        }
        AlertDialog.Builder prompt=new AlertDialog.Builder(ui).setTitle(tr("背景未更新","背景未更新","Background not updated"))
            .setMessage(msg).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(tr("重新选择","重新選取","Choose again"),(d,which)->pick(fromDrive));
        if(source!=null&&(failure==Failure.READ||failure==Failure.TIMEOUT))
            prompt.setNeutralButton(tr("重试","重試","Retry"),(d,which)->load(source));
        dialog=prompt.create();
        dialog.setOnDismissListener(d->{if(dialog==d)dialog=null;});
        dialog.show();
    }
    private void finishLoad(){
        loading=false;pending=null;signal=null;
        if(timeout!=null)root.removeCallbacks(timeout);
        timeout=null;
        if(progress!=null)progress.dismiss();
        progress=null;
    }
    private void cancelLoad(){
        ++generation;
        CancellationSignal current=signal;
        finishLoad();
        if(current!=null)current.cancel();
    }
    private void showProgress(int job){
        LinearLayout row=new LinearLayout(ui);
        row.setPadding(dp(18),dp(20),dp(18),dp(8));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new ProgressBar(ui),dp(32),dp(32));
        TextView label=new TextView(ui);
        label.setPadding(dp(16),0,0,0);label.setTextColor(WHITE);label.setTextSize(15);
        label.setText(tr("正在读取图片，云端文件可能需要下载…","正在讀取圖片，雲端檔案可能需要下載…","Loading image. Cloud files may take a moment…"));
        row.addView(label,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));
        progress=new AlertDialog.Builder(ui).setView(row)
            .setNegativeButton(android.R.string.cancel,(d,which)->{if(job==generation)cancelLoad();})
            .setOnCancelListener(d->{if(job==generation)cancelLoad();}).create();
        progress.setCanceledOnTouchOutside(false);
        progress.show();
        timeout=()->{
            if(job!=generation||!loading)return;
            Uri source=pending;
            cancelLoad();error(Failure.TIMEOUT,source);
        };
        root.postDelayed(timeout,60000);
    }
    void apply(){
        if(closed)return;
        int choice=selection();
        if(choice==PHOTO && bitmap!=null){
            root.setBackground(new Cover(bitmap));
        }else{
            root.setBackgroundColor(COLORS[Math.max(0,choice)]);
            if(choice==PHOTO && !loading)load(null);
        }
    }

    private void load(Uri source){
        cancelLoad();
        loading=true;
        pending=source;
        final int job=generation;
        final CancellationSignal cancel=new CancellationSignal();
        signal=cancel;
        if(source!=null)showProgress(job);
        worker.execute(()->{
            boolean saving=false;
            try{
                Bitmap decoded=source==null?BackgroundImage.decode(image):
                    BackgroundImage.read(ui.getContentResolver(),source,ui.getCacheDir(),cancel);
                cancel.throwIfCanceled();
                saving=source!=null;
                File ready=saving?BackgroundImage.stage(decoded,image):null;
                ui.runOnUiThread(()->{
                    if(closed || generation!=job){
                        if(ready!=null)ready.delete();
                        return;
                    }
                    finishLoad();
                    if(ready!=null && !ready.renameTo(image)){
                        ready.delete();apply();error(Failure.SAVE,source);return;
                    }
                    bitmap=decoded;
                    if(ready!=null)prefs.edit().putInt(BG,PHOTO).apply();
                    apply();
                    android.util.Log.i("PadPilot",ready==null?"Background restored":"Background imported");
                    if(ready!=null){
                        onChange.run();
                        toast(tr("背景图片已应用","背景圖片已套用","Background image applied"));
                    }
                });
            }catch(IOException|RuntimeException|OutOfMemoryError e){
                Failure why=saving?Failure.SAVE:e instanceof BackgroundImage.TooLarge?Failure.SIZE:
                    e instanceof BackgroundImage.InvalidImage||e instanceof OutOfMemoryError?Failure.DECODE:Failure.READ;
                ui.runOnUiThread(()->{
                    if(closed || generation!=job)return;
                    finishLoad();
                    if(source==null)choose(0);else apply();
                    error(why,source);
                });
            }
        });
    }
    void close(){
        closed=true;cancelLoad();dismiss();worker.shutdownNow();bitmap=null;
    }
    // A view background is laid out again on rotation, so no additional bitmap is allocated.
    private static final class Cover extends Drawable {
        private final Bitmap photo;
        private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
        private final RectF frame=new RectF();
        Cover(Bitmap photo){this.photo=photo;}
        @Override public void draw(Canvas c){
            Rect r=getBounds();
            if(r.isEmpty())return;
            float w=photo.getWidth(),h=photo.getHeight(),scale=Math.max(r.width()/w,r.height()/h);
            float x=r.exactCenterX()-w*scale/2,y=r.exactCenterY()-h*scale/2;
            c.save();c.clipRect(r);c.drawColor(COLORS[0]);
            frame.set(x,y,x+w*scale,y+h*scale);c.drawBitmap(photo,null,frame,paint);
            c.drawColor(0x60091226);c.restore();
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
