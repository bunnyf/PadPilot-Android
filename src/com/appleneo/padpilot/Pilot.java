package com.appleneo.padpilot;

import android.app.Activity;
import android.bluetooth.*;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import static android.Manifest.permission.*;
import static android.view.ViewGroup.LayoutParams.*;

public final class Pilot extends Activity {
    private static final int INK=0xff0c1426, PANEL=0xff172641, KEY=0xff233957,
        MINT=0xff6df4de, SUB=0xffadc3dc, WHITE=0xfff0f7ff, AMBER=0xffffcb87;
    private static final int PERM=14, VISIBLE=15;
    private TextView status,hint;
    private final TextView[] checks=new TextView[4];
    private LinearLayout root,actions,body,home,columns,checkPanel;
    private ScrollView actionScroll;
    private TextView rotateButton;
    private Deck deck;
    private Appearance appearance;
    private String currentLanguage;
    String language(){
        String code=getPreferences(0).getString("language","system");
        return LanguageChoice.resolve(code,getResources().getConfiguration().getLocales().get(0));
    }
    String t(String zh){return Lang.t(zh,currentLanguage);}
    boolean customized(){return appearance!=null && appearance.customized();}
    void openSettings(){
        cancelDrag();
        if(deck!=null)deck.erasePreview();
        appearance.show();
    }
    // Store untranslated labels on the connection screen for live language changes.
    private void write(TextView view,String source){
        view.setTag(source);
        view.setText(t(source));
    }
    private void translate(View view){
        if(view instanceof TextView && view.getTag() instanceof String){
            ((TextView)view).setText(t((String)view.getTag()));
        }else if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)translate(group.getChildAt(i));
        }
    }
    private void appearanceChanged(){
        currentLanguage=language();
        translate(home);
        if(deck!=null)deck.render(wide);
        else if(completed==3 && !failed){
            if(bridge!=null && selected==null)ready();
            else if(bridge!=null||ble!=null)waitForDevice(bridge!=null?bridge.adapter:ble.adapter,selected);
        }
        else if(completed==0 && !failed && ble==null && bridge==null)landing();
        else if(checkPanel!=null)checkPanel.setBackground(fill(PANEL,22));
    }
    void cancelMacro(){if(deck!=null)deck.cancelMacro();}
    void stopQueuedInput(){if(ble!=null)ble.stopQueuedInput();}
    boolean canRun(Macro macro){
        return bridge!=null && bridge.remote!=null && macro.available(bridge.mode!=2,bridge.mode!=3)
                || ble!=null && ble.supports(macro);
    }
    private boolean wide;
    private Bridge bridge;
    private Ble ble;
    private BluetoothDevice selected;
    private int completed=0;
    private boolean visibilityPrompt, failed;
    private final Track track=new Track(this::mouse);
    private boolean wheelWarning;
    void mouse(int btn,int x,int y,int wheel){
        // A boot mouse report carries only buttons and X/Y. Don't silently drop a scroll.
        if(wheel!=0 && ((bridge!=null && bridge.bootMouse()) || (ble!=null && ble.bootMouse()))){
            if(!wheelWarning){
                wheelWarning=true;
                Toast.makeText(this,t("当前连接不支持滚轮，可在「手机遥控」中试用「手势滑动」。"),Toast.LENGTH_LONG).show();
            }
            if(btn==0 && x==0 && y==0)return;
        }
        if(bridge!=null) bridge.mouse(btn,x,y,wheel);
        if(ble!=null) ble.mouse(btn,x,y,wheel);
    }
    private void sendKey(int code,int modifier){
        if(bridge!=null)bridge.key(code,modifier);
        if(ble!=null)ble.key(code,modifier);
    }
    boolean consumer(int mask){
        return bridge!=null ? bridge.consumer(mask) : ble!=null && ble.consumer(mask);
    }

    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);return c;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private LinearLayout.LayoutParams flex(int h){return new LinearLayout.LayoutParams(0,dp(h),1f);}
    private void gap(LinearLayout box,int h){box.addView(new Space(this),lp(MATCH_PARENT,dp(h)));}
    private GradientDrawable fill(int color,int r){
        if(customized() && (color==KEY || color==PANEL))color=(color&0xffffff)|0xb8000000;
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    private TextView text(String msg,int sp,int color,boolean bold){
        TextView t=new TextView(this); write(t,msg);t.setTextColor(color);t.setTextSize(sp);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private TextView btn(String msg,boolean primary,Runnable work){
        TextView v=text(msg,15,primary?INK:WHITE,true);
        v.setGravity(Gravity.CENTER);v.setMaxLines(1);
        v.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x446df4de),
            fill(primary?MINT:KEY,14),null));
        v.setOnClickListener(t->work.run());v.setFocusable(true);
        return v;
    }
    private void action(String label,boolean primary,Runnable work){
        gap(actions,10);actions.addView(btn(label,primary,work),lp(MATCH_PARENT,dp(49)));
    }
    String rotationTitle(){
        return getRequestedOrientation()==ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ? (wide?"竖屏":"横屏") : "自动";
    }
    void rotate(){
        cancelDrag();
        int request=getRequestedOrientation()==ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ? (wide?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
            : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
        setRequestedOrientation(request);
        write(rotateButton,rotationTitle());
        if(deck!=null)deck.render(wide);
    }
    void stopSession(){
        release();landing();note("已断开并释放键鼠服务。");
    }
    private void arrange(){
        write(rotateButton,rotationTitle());
        columns.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        checkPanel.setLayoutParams(wide?new LinearLayout.LayoutParams(0,WRAP_CONTENT,4):lp(MATCH_PARENT,WRAP_CONTENT));
        LinearLayout.LayoutParams scroll=wide?new LinearLayout.LayoutParams(0,MATCH_PARENT,5):new LinearLayout.LayoutParams(MATCH_PARENT,0,1);
        scroll.leftMargin=wide?dp(12):0;
        actionScroll.setLayoutParams(scroll);

        for(int i=0;i<checkPanel.getChildCount();i++){
            int ht=wide?Math.max(28,Math.min(43,(getResources().getConfiguration().screenHeightDp-206)/4)):49;
            checkPanel.getChildAt(i).setLayoutParams(lp(MATCH_PARENT,dp(ht)));
        }
        checkPanel.setPadding(dp(15),dp(wide?5:10),dp(15),dp(wide?5:10));
        root.requestApplyInsets();
    }
    @Override public void onConfigurationChanged(Configuration config){
        super.onConfigurationChanged(config);
        boolean previous=wide;
        wide=config.orientation==Configuration.ORIENTATION_LANDSCAPE;
        arrange();
        if(deck!=null && previous!=wide)deck.render(wide);
        if(previous!=wide)appearance.rearrange();
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
        wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        if(!getPreferences(0).contains("language")){
            try{
                android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
                String initial=info.lastUpdateTime>info.firstInstallTime?"zh":"system";
                getPreferences(0).edit().putString("language",initial).apply();
            }catch(PackageManager.NameNotFoundException ignored){}
        }
        currentLanguage=language();
        track.speed=getPreferences(0).getFloat("speed",1.5f);
        track.precise=getPreferences(0).getBoolean("precise",false);
        track.reverse=getPreferences(0).getBoolean("reverse",false);
        root=col();root.setBackgroundColor(INK);
        appearance=new Appearance(this,root,this::appearanceChanged);

        root.setOnApplyWindowInsetsListener((v,i)->{
            int x=dp(wide?11:13), y=dp(wide?4:9);
            int l=i.getSystemWindowInsetLeft(),r=i.getSystemWindowInsetRight();
            int top=i.getSystemWindowInsetTop(),bottom=i.getSystemWindowInsetBottom();
            if(i.getDisplayCutout()!=null){
                l=Math.max(l,i.getDisplayCutout().getSafeInsetLeft());
                r=Math.max(r,i.getDisplayCutout().getSafeInsetRight());
                top=Math.max(top,i.getDisplayCutout().getSafeInsetTop());
            }
            v.setPadding(x+l,y+top,x+r,y+bottom);
            return i;
        });
        setContentView(root);
        home=col();root.addView(home,lp(MATCH_PARENT,MATCH_PARENT));
        LinearLayout title=row();
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.padpilot);
        icon.setBackground(fill(PANEL,12));icon.setClipToOutline(true);
        title.addView(icon,lp(dp(38),dp(38)));
        TextView brand=text("  PadPilot",21,WHITE,true);
        brand.setSingleLine(true);
        brand.setAutoSizeTextTypeUniformWithConfiguration(12,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.addView(brand,flex(42));
        title.addView(btn("设置",false,this::openSettings),lp(dp(66),dp(38)));
        title.addView(new Space(this),lp(dp(6),dp(1)));
        rotateButton=btn(rotationTitle(),false,this::rotate);
        title.addView(rotateButton,lp(dp(63),dp(38)));
        title.addView(new Space(this),lp(dp(7),dp(1)));
        title.addView(btn("停止",false,this::stopSession),lp(dp(63),dp(38)));
        home.addView(title);
        gap(home,9);
        status=text("",18,MINT,true);home.addView(status);
        gap(home,4);
        hint=text("",14,SUB,false);hint.setLineSpacing(dp(2),1);home.addView(hint);
        gap(home,8);
        body=col();home.addView(body,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        appearance.restore(b);
        landing();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        appearance.save(state);
    }
    private void removeDeck(){
        if(deck!=null){
            deck.erasePreview();deck.resetInput();root.removeView(deck);deck=null;
        }
        home.setVisibility(View.VISIBLE);
    }
    private void landing(){landing(true);}
    private void landing(boolean idle){
        removeDeck();
        body.removeAllViews();completed=0;failed=false;
        status.setTextColor(MINT);write(status,"连接设备");
        note("在手机和目标设备上打开蓝牙，使用时保持 PadPilot 在前台。");
        columns=col();body.addView(columns,lp(MATCH_PARENT,MATCH_PARENT));
        checkPanel=col();checkPanel.setBackground(fill(PANEL,22));
        columns.addView(checkPanel);
        actionScroll=new ScrollView(this);columns.addView(actionScroll);
        LinearLayout inner=col();actionScroll.addView(inner);
        String[] names={"手机蓝牙","键鼠服务","键盘和鼠标","目标设备连接"};
        for(int i=0;i<4;i++){
            LinearLayout line=row();
            line.addView(text(names[i],16,WHITE,false),new LinearLayout.LayoutParams(0,MATCH_PARENT,1));
            checks[i]=text("待检测",14,SUB,true);
            line.addView(checks[i]); checkPanel.addView(line);
        }
        actions=col();inner.addView(actions);
        if(idle){
            action("开启蓝牙键鼠",true,()->begin(null));
            BluetoothManager manager=getSystemService(BluetoothManager.class);
            if(manager!=null)paired(manager.getAdapter());
        }
        gap(inner,16);
        inner.addView(text("v0.12   ·   仅使用蓝牙   ·   不上传数据",13,SUB,false));
        arrange();
    }
    void note(String msg){write(hint,msg);if(deck!=null)deck.notice(msg);}
    void step(int n,String msg){
        completed=n;status.setTextColor(MINT);
        write(status,n==3?"等待目标设备连接":n==4?"已连接":t("正在检测  ")+(n+1)+" / 4");note(msg);
        for(int i=0;i<4;i++){
            write(checks[i],i<n?"通过":i==n?(i==3?"待连接":"检测中"):"等待");
            checks[i].setTextColor(i<n?MINT:SUB);
        }
    }
    void failure(String msg){
        BluetoothDevice retry=selected;
        release();removeDeck();failed=true;
        write(status,"检测未通过");status.setTextColor(AMBER);note(msg);
        int i=Math.min(completed,3);
        write(checks[i],"未通过");checks[i].setTextColor(AMBER);
        actions.removeAllViews();
        action("重新检测",true,()->begin(retry));
    }
    private void paired(BluetoothAdapter adapter){
        if(adapter==null || (Build.VERSION.SDK_INT>=31 &&
                checkSelfPermission(BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED))return;
        try{
            if(!adapter.isEnabled())return;
            java.util.List<BluetoothDevice> devices=new java.util.ArrayList<>(adapter.getBondedDevices());
            devices.sort(java.util.Comparator.comparing(this::name,String.CASE_INSENSITIVE_ORDER));
            for(BluetoothDevice d:devices){
                action(t("连接  ")+name(d),false,()->{
                    if(bridge==null)begin(d);
                    else bridge.connect(d);
                });
            }
        }catch(RuntimeException e){if(bridge!=null)note("无法读取配对列表，请尝试让目标设备主动配对。");}
    }
    private String phoneName(BluetoothAdapter adapter){
        try{
            String local=adapter.getName();
            if(local!=null&&!local.trim().isEmpty())return "“"+local+"”";
        }catch(RuntimeException ignored){}
        return t("这部手机");
    }
    void waitForDevice(BluetoothAdapter adapter,BluetoothDevice target){
        selected=target;
        actions.removeAllViews();
        if(target!=null){
            step(3,"请保持目标设备唤醒，按提示确认连接。");
            write(status,t("正在连接  ")+name(target));
        }else{
            step(3,t("请在目标设备「设置 › 蓝牙」选择")+phoneName(adapter)+t("，按提示确认配对。"));
            paired(adapter);
        }
    }
    void useClassic(Ble previous,BluetoothAdapter adapter,BluetoothDevice target){
        if(ble!=previous)return;
        android.util.Log.i("PadPilot","Switching to classic HID");
        ble=null;
        if(previous!=null)previous.close();
        cancelDrag();
        if(deck!=null)landing(false);
        actions.removeAllViews();
        selected=target;
        bridge=new Bridge(this,adapter,target);
        bridge.start();
    }
    private void begin(BluetoothDevice target){
        release();selected=target;landing(false);
        if(Build.VERSION.SDK_INT>=31 && (checkSelfPermission(BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED)){
            note("请允许访问附近设备，用于蓝牙连接和让目标设备发现本机。");
            try{requestPermissions(new String[]{BLUETOOTH_CONNECT,BLUETOOTH_ADVERTISE},PERM);}
            catch(RuntimeException e){failure("A1 · 当前环境无法申请蓝牙权限。");}
        }else probe();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code!=PERM)return;
        if(checkSelfPermission(BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            failure("A1 · 请在「设置 → 应用 → PadPilot → 权限」中允许访问附近设备。");
        else probe();
    }
    private void probe(){
        try{
            step(0,"正在检查本机蓝牙…");
            BluetoothManager manager=getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            if(adapter==null){failure("A2 · 无法获取手机蓝牙适配器。");return;}
            if(!adapter.isEnabled()){failure("A3 · 请打开手机蓝牙并允许 PadPilot 访问附近设备。");return;}
            root.setKeepScreenOn(true);
            if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED){
                useClassic(null,adapter,selected);
                return;
            }
            try{
                ble=new Ble(this,adapter,selected);
                ble.start();
            }catch(RuntimeException | LinkageError e){
                useClassic(ble,adapter,selected);
            }
        }catch(RuntimeException | LinkageError e){failure(t("A4 · 蓝牙接口异常 · ")+e.getClass().getSimpleName());}
    }
    private String name(BluetoothDevice d){
        try { String s=d.getName();if(s!=null&&!s.isEmpty())return s;return d.getAddress(); }
        catch(RuntimeException e){return t("未知设备");}
    }
    void ready(){
        selected=null;
        cancelDrag();landing(false);
        step(3,t("点「让其他设备发现本机」，再从目标设备的「设置 › 蓝牙」选择")+phoneName(bridge.adapter)+t("。已配对可直接选择下方设备。"));
        if(bridge.mode>=2){
            String partial=bridge.mode==2?"仅键盘":"仅鼠标";
            write(status,t("部分可用 · ")+t(partial));
            write(checks[2],partial);checks[2].setTextColor(AMBER);
        }
        action("让其他设备发现本机 · 120 秒",true,()->{
            try{
                Intent i=new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
                i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,120);
                visibilityPrompt=true;startActivityForResult(i,VISIBLE);
            } catch(RuntimeException e){visibilityPrompt=false;note("D3 · 无法开启可发现模式。也可以从下方选择已配对的目标设备。");}
        });
        action("刷新已配对设备",false,this::ready);
        paired(bridge.adapter);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(appearance.onResult(request,result,data))return;
        if(request==VISIBLE){
            visibilityPrompt=false;
            if(bridge!=null && completed==3 && result<=0)note("未开启可发现模式，可使用已配对设备。");
        }
    }
    void connected(BluetoothDevice d){
        wheelWarning=false;
        android.util.Log.i("PadPilot",bridge==null?"BLE keyboard and mouse ready":"Classic HID connected, mode="+bridge.mode);
        selected=d;
        step(4,"轻点选择，长按拖动，双指上下滚动。");
        String scope=bridge!=null && bridge.mode>=2?(bridge.mode==2?"仅键盘":"仅鼠标"):"已连接";
        write(status,t(scope)+" · "+name(d));
        removeDeck();
        home.setVisibility(View.GONE);
        deck=new Deck(this,name(d),bridge==null?0:bridge.mode,track,this::sendKey);
        root.addView(deck,lp(MATCH_PARENT,MATCH_PARENT));
        deck.render(wide);
    }
    private void cancelDrag(){if(deck!=null)deck.resetInput();else track.cancel();}
    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(!hasFocus)cancelDrag();
    }
    private void release(){
        cancelDrag();
        root.setKeepScreenOn(false);
        Bridge last=bridge;Ble lastBle=ble;
        bridge=null;ble=null;selected=null;
        if(last!=null)last.close();
        if(lastBle!=null)lastBle.close();
    }
    @Override protected void onPause(){
        if(deck!=null)deck.erasePreview();
        cancelDrag();super.onPause();
    }
    @Override protected void onStop(){
        if(!isChangingConfigurations() && !visibilityPrompt && (bridge!=null || ble!=null)){
            release();
            if(!failed){landing();note("应用离开前台，连接已释放。请重新检测。");}
        }
        super.onStop();
    }
    @Override protected void onDestroy(){appearance.close();release();super.onDestroy();}
}
