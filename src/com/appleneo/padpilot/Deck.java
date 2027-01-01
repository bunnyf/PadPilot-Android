package com.appleneo.padpilot;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

import static android.view.ViewGroup.LayoutParams.*;

/** Connection-independent surface. Rotation replaces the views, never the HID services. */
final class Deck extends LinearLayout {
    private static final int INK=0xff0c1426, RAIL=0xff162439, KEY=0xff253954, AUX=0xff1a2c46,
        MINT=0xff6df4de, SUB=0xffacc2df, WHITE=0xfff1f7ff, AMBER=0xffffc36f;
    private static final String NUM="1234567890", SYMBOL="-=[]\\;'`,.";
    private final Pilot ui;
    private final Track track;
    private final Keys keys;
    private final Keys.Sink keyboardOut;
    private KeyboardLayout layout;
    private boolean extraKana;
    private final Preview preview=new Preview();
    private TextView echo,visibilityButton,clearButton;
    private HorizontalScrollView echoScroll;
    private final Runnable hold;
    private final String device;
    private final boolean allowMouse,allowKeys;
    private enum Page { POINTER, KEYBOARD, PHONE, CUSTOM }
    private Page page;
    private final PhoneActions gestures;
    private final MacroRunner runner;
    private int length,scrollLength;
    private boolean typing,wide,mirror,symbol,comeBack;
    private enum PhoneMode { POINT, SCROLL, SWIPE }
    private PhoneMode phoneMode=PhoneMode.POINT;
    private CustomPanel custom;
    private TextView latch,primary,deviceLabel;
    private Surface pad;
    private WheelStrip wheel;
    private final ArrayList<Runnable> updateKeys=new ArrayList<>();

    Deck(Pilot host, String name, int partial, Track track, Keys.Sink out){
        super(host);
        ui=host; device=name; this.track=track; hold=()->{
            if(pad!=null && pad.touching && track.hold()){
                pad.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                pad.invalidate();
            }
        };
        length=Math.max(0,Math.min(2,ui.getPreferences(0).getInt("swipeLength",1)));
        scrollLength=Math.max(0,Math.min(2,ui.getPreferences(0).getInt("scrollLength",1)));
        comeBack=ui.getPreferences(0).getBoolean("recenter",true);
        PhoneActions.Timer timer=new PhoneActions.Timer(){
            public void schedule(Runnable r,int ms){postDelayed(r,ms);}
            public void remove(Runnable r){removeCallbacks(r);}
        };
        gestures=new PhoneActions(ui::mouse,timer,()->{if(pad!=null)pad.invalidate();});
        keyboardOut=out;
        layout=KeyboardLayout.saved(ui.getPreferences(0).getString("keyboardLayout","ABC"));
        preview.hide(ui.getPreferences(0).getBoolean("hidePreview",false));
        keys=new Keys((usage,modifier)->{
            out.key(usage,modifier);
            if(typing && preview.accept(usage,modifier,layout))updatePreview();
        });
        runner=new MacroRunner(timer,gestures,keys::shortcut,
            macro->page==Page.CUSTOM && isAttachedToWindow() && hasWindowFocus() && ui.canRun(macro),
            (cycle,total,step,steps)->{if(custom!=null)custom.progress(cycle,total,step,steps);});
        allowMouse=partial!=2;allowKeys=partial!=3;typing=!allowMouse;
        page=typing?Page.KEYBOARD:Page.POINTER;
        mirror=ui.getPreferences(0).getBoolean("mirror",false);
        setOrientation(VERTICAL);
        setMotionEventSplittingEnabled(true);
    }
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private LayoutParams w(float weight){return new LayoutParams(0,MATCH_PARENT,weight);}
    private LayoutParams h(float weight){return new LayoutParams(MATCH_PARENT,0,weight);}
    private LayoutParams size(int x,int y){return new LayoutParams(x,y);}
    private LinearLayout box(boolean horizontal){
        LinearLayout l=new LinearLayout(ui);
        l.setOrientation(horizontal?HORIZONTAL:VERTICAL);
        l.setMotionEventSplittingEnabled(true);
        l.setGravity(Gravity.CENTER);
        return l;
    }
    private LinearLayout line(LinearLayout parent,float weight){
        LinearLayout row=box(true);parent.addView(row,h(weight));return row;
    }
    private GradientDrawable fill(int color,float radius){
        if(ui.customized() && (color==KEY || color==RAIL || color==AUX))color=(color&0xffffff)|0xb8000000;
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    private TextView label(String s,int sp,int fg){
        TextView t=new TextView(ui);
        t.setGravity(Gravity.CENTER);t.setText(ui.t(s));t.setTextSize(sp);t.setTextColor(fg);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setSingleLine(true);t.setHorizontallyScrolling(false);t.setIncludeFontPadding(false);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    private void style(TextView v,int fg,int bg){
        v.setTextColor(fg);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x446df4de),fill(bg,wide?12:11),null));
    }
    private TextView tile(LinearLayout row,String name,float weight,int sp,int fg,int bg,Runnable tap){
        TextView v=label(name,sp,fg);style(v,fg,bg);
        v.setAutoSizeTextTypeUniformWithConfiguration(10,sp,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setOnClickListener(t->tap.run());v.setFocusable(true);
        LayoutParams p=w(weight);
        int mx=dp(wide?2.5f:1.75f),my=dp(wide?2.5f:2);
        p.setMargins(mx,my,mx,my);row.addView(v,p);return v;
    }
    private void topButton(LinearLayout row,String name,int width,Runnable action){
        TextView v=label(name,14,SUB);
        v.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setOnClickListener(t->action.run());v.setFocusable(true);style(v,SUB,RAIL);
        LayoutParams p=size(dp(width),MATCH_PARENT);p.setMargins(dp(6),dp(3),0,dp(3));row.addView(v,p);
    }
    private void header(){
        LinearLayout row=box(true);
        addView(row,size(MATCH_PARENT,dp(wide?(typing?40:45):48)));
        ImageView icon=new ImageView(ui);icon.setImageResource(R.drawable.padpilot);
        icon.setBackground(fill(RAIL,10));icon.setClipToOutline(true);
        row.addView(icon,size(dp(34),dp(34)));
        TextView id=label("",15,WHITE);id.setText("  "+device);id.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        deviceLabel=id;
        row.addView(id,w(1));
        if(wide)row.addView(modes(),size(dp(Math.min(352,Math.max(238,getResources().getConfiguration().screenWidthDp-398))),MATCH_PARENT));
        if(wide)row.addView(new Space(ui),w(.23f));
        topButton(row,"设置",65,ui::openSettings);
        topButton(row,ui.rotationTitle(),60,ui::rotate);
        topButton(row,"断开",58,ui::stopSession);
        addView(new Space(ui),size(MATCH_PARENT,dp(typing&&wide?2:5)));
    }
    private LinearLayout modes(){
        LinearLayout l=box(true);l.setBackground(fill(RAIL,15));l.setPadding(dp(1),dp(1),dp(1),dp(1));
        if(allowMouse)tab(l,"触控板",Page.POINTER);
        if(allowKeys)tab(l,"键盘",Page.KEYBOARD);
        if(allowMouse)tab(l,"手机遥控",Page.PHONE);
        tab(l,"自定义",Page.CUSTOM);
        return l;
    }
    private void tab(LinearLayout l,String title,Page which){
        boolean selected=page==which;
        tile(l,title,which==Page.PHONE?1.27f:1,14,selected?INK:SUB,selected?MINT:RAIL,()->change(which)).setSelected(selected);
    }
    void cancelMacro(){
        if(!runner.busy())return;
        runner.cancel();
        ui.stopQueuedInput();
    }
    private void runMacro(Macro macro){
        if(page!=Page.CUSTOM||!hasWindowFocus()||runner.busy()||!isAttachedToWindow())return;
        if(!runner.start(macro,length,comeBack))
            Toast.makeText(ui,CustomWords.t("当前连接不支持此动作，长按可编辑",ui.language()),Toast.LENGTH_SHORT).show();
        else performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }
    void resetInput(){
        cancelMacro();
        gestures.cancel();
        removeCallbacks(hold);
        track.cancel();keys.clear();refresh();
        if(pad!=null){pad.touching=false;pad.invalidate();}
        if(wheel!=null)wheel.finish();
        showLock();
    }
    void notice(String message){
        if(message.matches("[A-Z][0-9]+ .*")||message.startsWith("无法")){
            cancelMacro();
            if(gestures.busy())gestures.cancel();
            message=ui.t(message);
            deviceLabel.setText("  "+message);
            Toast.makeText(ui,message,Toast.LENGTH_SHORT).show();
        }
    }
    void render(boolean landscape){
        resetInput();wide=landscape;symbol=false;
        if(custom!=null){custom.close();custom=null;}
        removeAllViews();updateKeys.clear();latch=primary=null;pad=null;wheel=null;
        echo=null;echoScroll=null;clearButton=null;visibilityButton=null;
        header();
        switch(page){
            case KEYBOARD:keyboard();break;
            case PHONE:phonePage();break;
            case CUSTOM:
                custom=new CustomPanel(ui,wide,allowMouse,allowKeys,this::runMacro,this::cancelMacro);
                addView(custom,h(1));break;
            default:pointer();
        }
        if(!wide){
            addView(new Space(ui),size(MATCH_PARENT,dp(6)));
            addView(modes(),size(MATCH_PARENT,dp(52)));
        }
    }
    private void change(Page next){
        if(page!=next){erasePreview();extraKana=false;page=next;typing=next==Page.KEYBOARD;render(wide);}
    }
    @Override protected void onDetachedFromWindow(){
        resetInput();
        if(custom!=null)custom.close();
        super.onDetachedFromWindow();
    }

    private void showLock(){
        if(latch==null)return;
        boolean on=track.locked();
        latch.setText(ui.t(on?"释放左键":"锁住左键"));
        latch.setSelected(on);
        latch.setContentDescription(ui.t(on?"左键已锁住，点按释放":"锁住左键，点按保持按下"));
        style(latch,on?INK:MINT,on?AMBER:KEY);
        latch.setCompoundDrawablesWithIntrinsicBounds(new LockIcon(on),null,null,null);
        if(on){primary.setPressed(false);primary.setScaleX(1);primary.setScaleY(1);}
        primary.setEnabled(!on);primary.setText(ui.t(on?"左键已按住":"左键"));
        primary.setAlpha(on?.55f:1f);
        pad.invalidate();
    }
    private final class LockIcon extends Drawable {
        final boolean on; final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        LockIcon(boolean locked){on=locked;}
        public int getIntrinsicWidth(){return dp(22);}
        public int getIntrinsicHeight(){return dp(22);}
        public void draw(Canvas c){
            c.save();c.translate(getBounds().left,getBounds().top);c.scale(dp(22)/22f,dp(22)/22f);
            paint.setColor(on?INK:MINT);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.75f);paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawRoundRect(4,10,18,20,3,3,paint);
            c.drawArc(7,2,15,11,180,180,false,paint);
            c.drawLine(7,6,7,10,paint);if(on)c.drawLine(15,6,15,10,paint);
            c.drawLine(11,14,11,16,paint);c.restore();
        }
        public void setAlpha(int a){paint.setAlpha(a);}
        public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private TextView mouseButton(LinearLayout row,int bit){
        TextView b=tile(row,bit==1?"左键":"右键",bit==1?1.26f:1,17,bit==1?INK:WHITE,bit==1?MINT:KEY,
            ()->{track.button(bit,true);track.button(bit,false);});
        b.setOnTouchListener((v,e)->{
            if(!v.isEnabled() && e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    track.button(bit,true);v.setPressed(true);v.setScaleX(.97f);v.setScaleY(.97f);break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    track.button(bit,false);v.setPressed(false);v.setScaleX(1);v.setScaleY(1);break;
            }
            if(pad!=null)pad.invalidate();
            return true;
        });return b;
    }
    private void clicks(LinearLayout r){
        primary=mouseButton(r,1);mouseButton(r,2);
    }
    private void lockSwitch(LinearLayout r,float weight){
        latch=tile(r,"锁住左键",weight,15,MINT,KEY,()->{
            removeCallbacks(hold);
            track.lock(!track.locked());showLock();latch.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        });
        latch.setPadding(dp(10),0,dp(8),0);
        showLock();
    }
    private LinearLayout speed(){
        LinearLayout row=box(true);
        row.addView(label("  速度",13,SUB),size(dp(43),MATCH_PARENT));
        SeekBar bar=new SeekBar(ui);
        bar.setMax(10);bar.setProgress(Math.round(track.speed*4)-2);
        bar.setContentDescription(ui.t("指针速度"));
        TextView rate=label(rate(),13,SUB);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){
                track.speed=(value+2)/4f;rate.setText(rate());
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){
                ui.getPreferences(0).edit().putFloat("speed",track.speed).apply();
            }
        });
        row.addView(bar,w(1));row.addView(rate,size(dp(50),MATCH_PARENT));
        option(row,"精细","精细移动和滚动",false);
        option(row,"反向滚动","反转滚动方向",true);
        if(wide)topButton(row,"换手",62,()->{
            mirror=!mirror;ui.getPreferences(0).edit().putBoolean("mirror",mirror).apply();render(true);
        });
        return row;
    }
    private void option(LinearLayout row,String title,String desc,boolean direction){
        TextView v=label(title,13,SUB);
        v.setContentDescription(ui.t(desc));v.setFocusable(true);
        Runnable show=()->{
            boolean on=direction?track.reverse:track.precise;
            style(v,on?INK:SUB,on?MINT:RAIL);v.setSelected(on);
        };
        v.setOnClickListener(t->{
            if(direction)toggleReverse();
            else{
                track.precise=!track.precise;track.resetScroll();
                ui.getPreferences(0).edit().putBoolean("precise",track.precise).apply();
            }
            show.run();pad.invalidate();
        });
        LayoutParams p=size(dp(direction?74:49),MATCH_PARENT);
        p.setMargins(dp(4),dp(3),0,dp(3));row.addView(v,p);show.run();
    }
    private void toggleReverse(){
        track.reverse=!track.reverse;track.resetScroll();
        ui.getPreferences(0).edit().putBoolean("reverse",track.reverse).apply();
    }
    private String rate(){return Float.toString(track.speed)+"×";}
    private LinearLayout touchArea(){
        LinearLayout row=box(true);
        wheel=new WheelStrip();
        boolean left=mirror&&wide;
        LayoutParams params=size(dp(51),MATCH_PARENT);
        params.setMargins(left?0:dp(6),0,left?dp(6):0,0);
        if(left)row.addView(wheel,params);
        row.addView(pad,w(1));
        if(!left)row.addView(wheel,params);
        return row;
    }
    private final class WheelStrip extends TextView {
        boolean sliding;
        float last;
        WheelStrip(){
            super(ui);
            setGravity(Gravity.CENTER);setTextSize(15);
            setText(ui.t("↑\n\n滚动\n\n↓"));
            setContentDescription(ui.t("单指上下滑动滚动页面"));
            finish();
        }
        void finish(){
            sliding=false;setTextColor(MINT);setBackground(fill(AUX,16));
        }
        @Override public boolean onTouchEvent(MotionEvent event){
            int op=event.getActionMasked();
            float y=event.getY()/getResources().getDisplayMetrics().density;
            if(op==MotionEvent.ACTION_DOWN && track.canScroll()){
                last=y;sliding=true;track.resetScroll();
                setTextColor(INK);setBackground(fill(MINT,16));
            }else if(sliding){
                if(!track.canScroll() || event.getPointerCount()>1 || op==MotionEvent.ACTION_CANCEL){
                    finish();
                }else if(op==MotionEvent.ACTION_MOVE || op==MotionEvent.ACTION_UP){
                    track.scroll(y-last);last=y;
                    if(op==MotionEvent.ACTION_UP)finish();
                }
            }
            return true;
        }
    }
    private void pointer(){
        pad=new Surface();
        if(wide){
            LinearLayout panels=box(true),left=box(false),right=box(false);
            addView(panels,h(1));
            if(!mirror)panels.addView(left,w(36));
            panels.addView(right,w(64));
            if(mirror)panels.addView(left,w(36));
            left.setPadding(mirror?dp(10):0,0,mirror?0:dp(10),0);
            right.addView(touchArea(),h(1));right.addView(speed(),size(MATCH_PARENT,dp(46)));
            if(allowKeys)shortcuts(line(left,1));
            clicks(line(left,1.35f));
            LinearLayout lockRow=line(left,1.06f);lockSwitch(lockRow,1.55f);
            if(allowKeys)key(lockRow,"空格",44,1);
            if(allowKeys)arrows(line(left,1));
        }else{
            addView(touchArea(),h(1));addView(new Space(ui),size(MATCH_PARENT,dp(6)));
            LinearLayout row=box(true);addView(row,size(MATCH_PARENT,dp(60)));
            clicks(row);lockSwitch(row,1.55f);
            addView(speed(),size(MATCH_PARENT,dp(46)));
            if(allowKeys){
                LinearLayout a=box(true),b=box(true);
                addView(a,size(MATCH_PARENT,dp(50)));addView(b,size(MATCH_PARENT,dp(50)));
                shortcuts(a);key(a,"空格",44,1);arrows(b);
            }
        }
    }
    private boolean phoneReady(){
        return page==Page.PHONE && isAttachedToWindow() && hasWindowFocus() &&
            allowMouse && !gestures.busy() && pad!=null && !pad.touching;
    }
    private void runPhone(PhoneActions.Action action){
        if(!phoneReady())return;
        if(gestures.start(action,length,comeBack))performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }
    private void verticalKey(LinearLayout row,boolean up){
        TextView button=tile(row,"",1,16,MINT,KEY,()->{
            if(!phoneReady())return;
            if(phoneMode==PhoneMode.SWIPE){
                runPhone(up?PhoneActions.Action.UP:PhoneActions.Action.DOWN);
            }else{
                track.scrollButton(up,scrollLength);
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
        });
        updateKeys.add(()->button.setText(ui.t(phoneMode==PhoneMode.SWIPE?
            (up?"↑   上滑":"↓   下滑"):(up?"↑   向上滚动":"↓   向下滚动"))));
    }
    private boolean showedNavHint;
    private String navPreference(Keys.AndroidNav nav){
        return "navigation."+nav.name()+"."+Integer.toHexString(device.hashCode());
    }
    private Keys.NavMode navMode(Keys.AndroidNav nav){
        String saved=ui.getPreferences(0).getString(navPreference(nav),"");
        for(Keys.NavMode mode:Keys.NavMode.values())if(mode.name().equals(saved))return mode;
        return Keys.NavMode.AUTO;
    }
    private void navKey(LinearLayout row,String title,Keys.AndroidNav nav){
        boolean configurable=nav!=Keys.AndroidNav.RECENTS;
        TextView button=tile(row,title,1,15,WHITE,AUX,()->{
            if(!allowKeys || !phoneReady())return;
            keys.navigate(nav,navMode(nav),ui::consumer);
            if(configurable && !showedNavHint){
                showedNavHint=true;
                Toast.makeText(ui,ui.t("若按键无效，长按返回或主页可切换按键方式。"),Toast.LENGTH_SHORT).show();
            }
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        });
        if(!configurable)return;
        button.setOnLongClickListener(anchor->{
            if(!allowKeys || !phoneReady())return true;
            boolean back=nav==Keys.AndroidNav.BACK;
            PopupMenu popup=new PopupMenu(ui,anchor);
            Menu menu=popup.getMenu();
            Keys.NavMode selected=navMode(nav);
            for(Keys.NavMode mode:Keys.NavMode.values()){
                String label=mode==Keys.NavMode.AUTO?ui.t("自动 · 优先系统键"):
                    mode==Keys.NavMode.COMPAT?(back?"Esc":"Win + D"):(back?"Win + Esc":"Win + Enter");
                menu.add(1,mode.ordinal(),mode.ordinal(),label).setCheckable(true).setChecked(mode==selected);
            }
            menu.setGroupCheckable(1,true,true);
            popup.setOnMenuItemClickListener(item->{
                Keys.NavMode mode=Keys.NavMode.values()[item.getItemId()];
                ui.getPreferences(0).edit().putString(navPreference(nav),mode.name()).apply();
                return true;
            });
            popup.show();
            return true;
        });
    }
    private void phoneModeKey(LinearLayout row,String title,PhoneMode mode){
        TextView button=tile(row,title,1,15,MINT,AUX,()->{
            if(phoneReady())setPhoneMode(mode);
        });
        updateKeys.add(()->{
            boolean selected=phoneMode==mode;
            style(button,selected?INK:SUB,selected?MINT:RAIL);
            button.setSelected(selected);
        });
    }
    private void actionKey(LinearLayout row,String title,PhoneActions.Action action,float weight,int fg,int bg){
        tile(row,title,weight,16,fg,bg,()->runPhone(action));
    }
    private void phonePage(){
        LinearLayout cluster=box(false),tools=box(false);
        if(wide){
            LinearLayout panels=box(true);addView(panels,h(1));
            if(!mirror)panels.addView(cluster,w(41));
            panels.addView(tools,w(59));
            if(mirror)panels.addView(cluster,w(41));
            cluster.setPadding(mirror?dp(12):0,0,mirror?0:dp(12),0);
        }else{
            addView(tools,h(1));addView(new Space(ui),size(MATCH_PARENT,dp(8)));
            addView(cluster,h(1));
        }
        verticalKey(line(cluster,1),true);
        LinearLayout middle=line(cluster,1.15f);
        actionKey(middle,"←  左滑",PhoneActions.Action.LEFT,1,MINT,KEY);
        actionKey(middle,"单击",PhoneActions.Action.TAP,.82f,INK,MINT);
        actionKey(middle,"右滑  →",PhoneActions.Action.RIGHT,1,MINT,KEY);
        verticalKey(line(cluster,1),false);
        LinearLayout extras=line(cluster,1.1f);
        actionKey(extras,"♥   双击点赞",PhoneActions.Action.LIKE,1.65f,0xffffb3c9,0xff532940);
        actionKey(extras,"长按",PhoneActions.Action.HOLD,1,WHITE,AUX);
        if(allowKeys){
            LinearLayout nav=line(cluster,1);
            navKey(nav,"◁  返回",Keys.AndroidNav.BACK);
            navKey(nav,"○  主页",Keys.AndroidNav.HOME);
            navKey(nav,"□  最近任务",Keys.AndroidNav.RECENTS);
        }
        LinearLayout mode=box(true);
        tools.addView(mode,size(MATCH_PARENT,dp(48)));
        phoneModeKey(mode,"定位指针",PhoneMode.POINT);
        phoneModeKey(mode,"列表滚动",PhoneMode.SCROLL);
        phoneModeKey(mode,"手势滑动",PhoneMode.SWIPE);
        if(wide)topButton(mode,"换手",60,()->{
            mirror=!mirror;ui.getPreferences(0).edit().putBoolean("mirror",mirror).apply();render(true);
        });
        pad=new Surface();
        LayoutParams area=h(1);area.setMargins(dp(2),dp(6),dp(2),dp(6));tools.addView(pad,area);
        LinearLayout opts=box(true);tools.addView(opts,size(MATCH_PARENT,dp(49)));
        String[] scales={"短滑","标准","长滑"},steps={"小步","标准","大步"};
        for(int i=0;i<scales.length;i++){
            int n=i;
            TextView control=tile(opts,scales[i],1,14,SUB,AUX,()->{
                if(!phoneReady())return;
                boolean drag=phoneMode==PhoneMode.SWIPE;
                if(drag)length=n;else scrollLength=n;
                ui.getPreferences(0).edit().putInt(drag?"swipeLength":"scrollLength",n).apply();refresh();
            });
            updateKeys.add(()->{
                boolean drag=phoneMode==PhoneMode.SWIPE;
                boolean selected=n==(drag?length:scrollLength);
                control.setText(ui.t(drag?scales[n]:steps[n]));
                style(control,selected?MINT:SUB,selected?KEY:RAIL);
                control.setSelected(selected);
            });
        }
        TextView option=tile(opts,"",1.65f,14,MINT,AUX,()->{
            if(!phoneReady())return;
            if(phoneMode==PhoneMode.SWIPE){
                comeBack=!comeBack;
                ui.getPreferences(0).edit().putBoolean("recenter",comeBack).apply();
            }else toggleReverse();
            refresh();
        });
        updateKeys.add(()->{
            boolean drag=phoneMode==PhoneMode.SWIPE, on=drag?comeBack:track.reverse;
            option.setText(ui.t(drag?(comeBack?"回位 · 开":"回位 · 关"):"反向滚动"));
            style(option,on?INK:SUB,on?MINT:RAIL);option.setSelected(on);
        });
        setPhoneMode(phoneMode);
    }
    private void setPhoneMode(PhoneMode mode){
        phoneMode=mode;
        track.resetScroll();
        pad.setContentDescription(ui.t(mode==PhoneMode.SWIPE?"手势区，单指向四个方向滑动":
            mode==PhoneMode.SCROLL?"单指上下滑动滚动页面":"单指定位，双指滚动"));
        pad.invalidate();refresh();
    }
    private final class Surface extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean touching;float tx,ty,startX,startY;
        int finger;
        Surface(){super(ui);setContentDescription(ui.t("触控板，轻点选择，长按拖动，双指滚动"));}
        protected void onSizeChanged(int x,int y,int oldX,int oldY){
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,ui.customized()?new int[]{0x581b344c,0x6514263f}:new int[]{0xff1b344c,0xff14263f});
            bg.setCornerRadius(dp(22));setBackground(bg);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float x=getWidth()/2f,y=getHeight()/2f;
            boolean lock=(track.mask()&1)!=0;
            int accent=lock?AMBER:MINT;
            p.setStyle(Paint.Style.FILL);p.setColor(0x353e90a4);
            for(float i=x%dp(18)+dp(12);i<2*x-dp(12);i+=dp(18))
                for(float j=y%dp(18)+dp(12);j<2*y-dp(12);j+=dp(18))c.drawCircle(i,j,dp(.8f),p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(lock?2:1));p.setColor(lock?AMBER:0xff2e5066);
            c.drawRoundRect(dp(1),dp(1),2*x-dp(1),2*y-dp(1),dp(22),dp(22),p);
            if(y>dp(46)){
                float cy=y-dp(14);
                p.setStrokeWidth(dp(1.5f));p.setColor(lock?0x66ffc36f:0x426df4de);
                c.drawCircle(x-dp(3),cy-dp(3),dp(17),p);
                c.drawCircle(x-dp(3),cy-dp(3),dp(10),p);
                p.setStyle(Paint.Style.FILL);p.setColor(accent);
                Path cursor=new Path();cursor.moveTo(x-dp(5),cy-dp(5));cursor.lineTo(x+dp(18),cy+dp(4));
                cursor.lineTo(x+dp(8),cy+dp(8));cursor.lineTo(x+dp(4),cy+dp(18));cursor.close();c.drawPath(cursor,p);
            }
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(14));
            p.setColor(lock?AMBER:SUB);
            String caption=track.locked()?"左键已锁住  ·  抬手继续拖动":
                lock?"左键按下  ·  拖动中":"轻点选择  ·  长按拖动  ·  双指滚动";
            if(page==Page.PHONE){
                caption=gestures.busy()?gestures.label():phoneMode==PhoneMode.SWIPE?"向上、下、左、右滑动":
                    phoneMode==PhoneMode.SCROLL?"单指上下滚动列表":"单指定位，双指滚动";
            }
            caption=ui.t(caption);
            float maxWidth=Math.max(dp(20),getWidth()-dp(18));
            if(p.measureText(caption)>maxWidth)p.setTextSize(p.getTextSize()*maxWidth/p.measureText(caption));
            c.drawText(caption,x,y+(y>dp(46)?dp(33):dp(5)),p);
            if(touching){
                p.setColor(lock?0x39ffc36f:0x396df4de);c.drawCircle(tx,ty,dp(22),p);
                p.setColor(accent);c.drawCircle(tx,ty,dp(4),p);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int n=e.getPointerCount(),op=e.getActionMasked();
            float unit=getResources().getDisplayMetrics().density;
            tx=e.getX();ty=n==2?(e.getY()+e.getY(1))/2:e.getY();
            boolean phone=page==Page.PHONE;
            if(phone && gestures.busy())return true;
            if(phone && phoneMode!=PhoneMode.POINT){
                if(op==MotionEvent.ACTION_DOWN){
                    touching=true;startX=tx;startY=ty;
                    track.resetScroll();
                }else if(n>1 || op==MotionEvent.ACTION_CANCEL){
                    touching=false;track.resetScroll();
                }else if(touching && (op==MotionEvent.ACTION_MOVE || op==MotionEvent.ACTION_UP)){
                    if(phoneMode==PhoneMode.SCROLL){
                        track.scrollList((ty-startY)/unit,scrollLength);
                        startY=ty;
                    }
                    if(op==MotionEvent.ACTION_UP){
                        touching=false;track.resetScroll();
                        if(phoneMode==PhoneMode.SWIPE)
                            runPhone(PhoneActions.direction((tx-startX)/unit,(ty-startY)/unit));
                    }
                }
                invalidate();return true;
            }
            if(op==MotionEvent.ACTION_CANCEL){
                resetInput();return true;
            }
            if(op==MotionEvent.ACTION_DOWN){
                finger=e.getPointerId(0);touching=true;
                if(wheel!=null && wheel.sliding)wheel.finish();
            }
            if(!touching)return true;
            int lift=op==MotionEvent.ACTION_POINTER_UP?e.getActionIndex():-1;
            int index=e.findPointerIndex(finger);
            if(index<0 || index==lift){
                index=lift==0?1:0;
                finger=e.getPointerId(index);
            }
            tx=e.getX(index);ty=e.getY(index);
            int remaining=n-(lift>=0?1:0);
            float middleY=ty;
            if(remaining==2){
                for(int i=0;i<n;i++)if(i!=lift && i!=index)middleY=(ty+e.getY(i))*.5f;
            }
            if(op==MotionEvent.ACTION_DOWN || op==MotionEvent.ACTION_POINTER_DOWN || lift>=0){
                Deck.this.removeCallbacks(hold);
                track.contacts(remaining,tx/unit,ty/unit,middleY/unit,e.getEventTime());
                if(!phone && op==MotionEvent.ACTION_DOWN)Deck.this.postDelayed(hold,Track.HOLD_MS);
            }else if(op==MotionEvent.ACTION_MOVE || op==MotionEvent.ACTION_UP){
                track.move(n,tx/unit,ty/unit,middleY/unit);
                if(op==MotionEvent.ACTION_UP){
                    Deck.this.removeCallbacks(hold);
                    if(phone)track.cancel();else track.end(e.getEventTime());
                    touching=false;
                }
            }
            invalidate();return true;
        }
    }
    private void refresh(){for(Runnable update:updateKeys)update.run();}
    private void key(LinearLayout row,String name,int code,float width){
        tile(row,name,width,name.length()==1?18:15,WHITE,AUX,()->{keys.tap(code);refresh();});
    }
    private void quick(LinearLayout row,String name,int code,int modifier){
        tile(row,name,1,15,WHITE,AUX,()->{keys.shortcut(code,modifier);refresh();});
    }
    private void shortcuts(LinearLayout row){
        key(row,"Esc",41,1);quick(row,"⌘ H",11,8);quick(row,"⌘ Tab",43,8);
    }
    private void arrows(LinearLayout row){
        key(row,"←",80,1);key(row,"↑",82,1);key(row,"↓",81,1);key(row,"→",79,1);
        if(!typing)key(row,"↵",40,1);
    }
    private void win(LinearLayout row){
        TextView win=tile(row,"Win",1,15,MINT,AUX,()->{keys.windows();refresh();});
        win.setContentDescription(ui.t("Win 键，长按后可再按字母组成快捷键"));
        win.setOnLongClickListener(v->{keys.toggle(Keys.GUI);refresh();return true;});
        updateKeys.add(()->{
            boolean on=(keys.mods&Keys.GUI)!=0;
            style(win,on?INK:MINT,on?MINT:AUX);
        });
    }
    private void winLang(LinearLayout row){
        tile(row,"Win 换语",1.3f,14,MINT,AUX,()->{keys.windowsLanguage();refresh();})
            .setContentDescription(ui.t("Windows 切换输入法，Win 加空格"));
    }
    private void macLang(LinearLayout row){
        TextView mac=tile(row,"iPad / Mac 换语",1.7f,14,MINT,AUX,()->{keys.macLanguage(false);refresh();});
        mac.setContentDescription(ui.t("发送 Control 加空格，长按同时加 Option"));
        mac.setOnLongClickListener(v->{keys.macLanguage(true);refresh();return true;});
    }
    private void mod(LinearLayout row,String name,int bit){
        TextView m=tile(row,name,1,15,SUB,AUX,()->{keys.toggle(bit);refresh();});
        updateKeys.add(()->{
            boolean on=(keys.mods&bit)!=0;
            style(m,on?INK:SUB,on?MINT:AUX);m.setSelected(on);
        });
    }
    private void symbols(LinearLayout row){
        TextView key=tile(row,"#+=",1,14,SUB,AUX,()->{symbol=!symbol;refresh();});
        updateKeys.add(()->{key.setText(symbol?"123":"#+=");style(key,symbol?INK:SUB,symbol?MINT:AUX);});
    }
    private void letters(LinearLayout row,String chars){
        for(char c:chars.toCharArray()){
            int pos=NUM.indexOf(c);
            TextView v=tile(row,"",1,18,WHITE,KEY,()->{
                char ch=symbol&&pos>=0?SYMBOL.charAt(pos):c;
                keys.tap(Keys.usage(ch));refresh();
            });
            updateKeys.add(()->v.setText(keys.label(symbol&&pos>=0?SYMBOL.charAt(pos):c)));
        }
    }
    void erasePreview(){
        preview.clear();
        updatePreview();
    }
    private void updatePreview(){
        if(echo==null)return;
        boolean hidden=preview.hidden(),empty=preview.length()==0;
        clearButton.setEnabled(!empty);
        clearButton.setAlpha(empty?.48f:1f);
        visibilityButton.setText(ui.t(hidden?"显示":"隐藏"));
        visibilityButton.setContentDescription(ui.t(hidden?"重新开始本机预览":"隐藏并清空本机预览"));
        if(hidden||empty){
            echo.setTextColor(SUB);echo.setTextSize(14);
            echo.setText(ui.t(hidden?"已隐藏 · 不记录输入":"在此预览按键"));
            echoScroll.scrollTo(0,0);
            return;
        }
        String content=preview.text();
        int at=preview.cursor();
        android.text.SpannableStringBuilder line=new android.text.SpannableStringBuilder(content);
        line.insert(at,"│");
        line.setSpan(new android.text.style.ForegroundColorSpan(MINT),at,at+1,0);
        echo.setTextSize(wide?17:18);echo.setTextColor(WHITE);echo.setText(line);
        final TextView view=echo;
        view.post(()->{
            if(view!=echo || view.getLayout()==null || preview.length()==0)return;
            int x=Math.round(view.getLayout().getPrimaryHorizontal(preview.cursor()));
            int left=echoScroll.getScrollX(),right=left+echoScroll.getWidth();
            if(x<left+dp(8))echoScroll.scrollTo(Math.max(0,x-dp(20)),0);
            else if(x>right-dp(20))echoScroll.scrollTo(x-echoScroll.getWidth()+dp(24),0);
        });
    }
    private void previewBar(){
        LinearLayout row=box(true);
        LayoutParams params=size(MATCH_PARENT,dp(wide?38:46));
        params.setMargins(dp(2),dp(1),dp(2),dp(3));
        addView(row,params);
        row.setBackground(fill(RAIL,12));
        row.setPadding(dp(9),0,dp(3),0);
        row.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(android.os.Build.VERSION.SDK_INT>=29)
            row.setImportantForContentCapture(IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        if(wide)row.addView(layoutTabs(),size(dp(186),MATCH_PARENT));
        else row.addView(label("预览",12,MINT),size(dp(34),MATCH_PARENT));
        echoScroll=new HorizontalScrollView(ui);
        echoScroll.setHorizontalScrollBarEnabled(false);
        echoScroll.setSaveEnabled(false);
        echoScroll.setOverScrollMode(OVER_SCROLL_NEVER);
        echoScroll.setPadding(dp(6),0,dp(4),0);
        row.addView(echoScroll,w(1));
        echo=label("",17,WHITE);
        echo.setTextDirection(TEXT_DIRECTION_LTR);echo.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        echo.setEllipsize(null);echo.setHorizontallyScrolling(true);echo.setSaveEnabled(false);
        if(layout==KeyboardLayout.ABC)echo.setTypeface(Typeface.MONOSPACE);
        echoScroll.addView(echo,new FrameLayout.LayoutParams(WRAP_CONTENT,MATCH_PARENT));
        visibilityButton=previewAction(row,"隐藏",()->{
            preview.hide(!preview.hidden());
            ui.getPreferences(0).edit().putBoolean("hidePreview",preview.hidden()).apply();
            updatePreview();
        });
        clearButton=previewAction(row,"清空",this::erasePreview);
        clearButton.setContentDescription(ui.t("只清空本机预览"));
        updatePreview();
    }
    private TextView previewAction(LinearLayout row,String title,Runnable run){
        TextView v=label(title,14,SUB);
        v.setFocusable(true);style(v,SUB,KEY);v.setOnClickListener(t->run.run());
        LayoutParams p=size(dp(wide?62:51),MATCH_PARENT);
        p.setMargins(dp(4),dp(3),0,dp(3));row.addView(v,p);return v;
    }
    private LinearLayout layoutTabs(){
        LinearLayout row=box(true);
        for(KeyboardLayout option:KeyboardLayout.values()){
            boolean current=option==layout;
            TextView tab=tile(row,option.title,option==KeyboardLayout.JAPANESE?1.2f:1,15,
                current?INK:SUB,current?MINT:RAIL,()->{
                    if(layout==option)return;
                    erasePreview();
                    layout=option;extraKana=false;
                    ui.getPreferences(0).edit().putString("keyboardLayout",layout.name()).apply();
                    render(wide);
                });
            tab.setSelected(current);
        }
        return row;
    }
    private void keyboard(){
        if(!wide)addView(layoutTabs(),size(MATCH_PARENT,dp(43)));
        previewBar();
        TextView guide=label(layout.hint,12,SUB);
        guide.setGravity(Gravity.CENTER);
        guide.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        addView(guide,size(MATCH_PARENT,dp(wide?19:24)));
        if(layout==KeyboardLayout.JAPANESE)japanese();
        else if(layout==KeyboardLayout.THAI)thai();
        else latin();
        refresh();
    }
    private void middle(LinearLayout mid){
        mid.setPadding(dp(6),0,dp(6),0);
        LinearLayout m=line(mid,1);key(m,"Esc",41,1);key(m,"Tab",43,1);
        m=line(mid,1);quick(m,"⌘ H",11,8);quick(m,"⌘ Tab",43,8);
        m=line(mid,1);win(m);winLang(m);
        macLang(line(mid,1));arrows(line(mid,1));
    }
    private void navigation(LinearLayout parent){
        LinearLayout r=line(parent,1);win(r);winLang(r);macLang(r);
        r=line(parent,1);shortcuts(r);key(r,"Tab",43,1);
        arrows(line(parent,1));
    }
    private void modifiers(LinearLayout row){
        mod(row,"Ctrl",Keys.CTRL);mod(row,"Alt",Keys.ALT);mod(row,"⌘",Keys.GUI);
    }
    private void latin(){
        if(wide){
            LinearLayout panels=box(true);addView(panels,h(1));
            LinearLayout left=box(false),mid=box(false),right=box(false);
            panels.addView(left,w(37));panels.addView(mid,w(26));panels.addView(right,w(37));
            letters(line(left,1),"12345");
            letters(line(right,1),"67890");
            letters(line(left,1),"qwert");letters(line(right,1),"yuiop");
            letters(line(left,1),"asdfg");
            LinearLayout r=line(right,1);letters(r,"hjkl");key(r,"⌫",42,1);
            LinearLayout l=line(left,1);mod(l,"Shift",Keys.SHIFT);letters(l,"zxcv");
            letters(line(right,1),"bnm,.");
            l=line(left,1);modifiers(l);key(l,"空格",44,2);
            r=line(right,1);key(r,"空格",44,1.6f);symbols(r);letters(r,"/");key(r,"回车",40,1.4f);
            middle(mid);
        }else{
            LinearLayout v=box(false);addView(v,h(1));
            letters(line(v,1),NUM);letters(line(v,1),"qwertyuiop");
            letters(line(v,1),"asdfghjkl");
            LinearLayout r=line(v,1);mod(r,"⇧",Keys.SHIFT);letters(r,"zxcvbnm");key(r,"⌫",42,1.25f);
            r=line(v,1);symbols(r);letters(r,"-=[];,./");
            r=line(v,1);modifiers(r);
            key(r,"空格",44,2.1f);key(r,"回车",40,1.4f);
            navigation(v);
        }
    }

    private void kana(LinearLayout row,int group){
        for(int i=0;i<5;i++){
            int index=i;
            TextView cap=tile(row,"",1,19,WHITE,KEY,()->{
                keys.clear();
                KeyboardLayout.sendKana(group,index,extraKana,keyboardOut);
                if(preview.insert(KeyboardLayout.kana(group,index,extraKana)))updatePreview();
                refresh();
            });
            updateKeys.add(()->cap.setText(String.valueOf(KeyboardLayout.kana(group,index,extraKana))));
        }
    }
    private void kanaLayer(LinearLayout row){
        TextView layer=tile(row,"",1.6f,16,MINT,AUX,()->{
            keys.clear();extraKana=!extraKana;refresh();
        });
        layer.setContentDescription(ui.t("切换浊音、小假名和数字"));
        updateKeys.add(()->{
            layer.setText(extraKana?"あ・か":"が・ゃ");
            style(layer,extraKana?INK:MINT,extraKana?MINT:AUX);
            layer.setSelected(extraKana);
        });
    }
    private void japanese(){
        LinearLayout panel=box(wide);addView(panel,h(1));
        if(wide){
            LinearLayout left=box(false),mid=box(false),right=box(false);
            panel.addView(left,w(38));panel.addView(mid,w(24));panel.addView(right,w(38));
            for(int i=0;i<5;i++){
                kana(line(left,1),i);kana(line(right,1),i+5);
            }
            LinearLayout l=line(left,1);kanaLayer(l);key(l,"空白",Keys.SPACE,2);
            LinearLayout r=line(right,1);key(r,"空白",Keys.SPACE,1.3f);key(r,"確定 ↵",40,1.5f);key(r,"⌫",42,1);
            middle(mid);
        }else{
            for(int i=0;i<5;i++){
                LinearLayout row=line(panel,1);
                kana(row,i);row.addView(new Space(ui),size(dp(5),1));kana(row,i+5);
            }
            LinearLayout row=line(panel,1);
            kanaLayer(row);key(row,"空白",Keys.SPACE,2);key(row,"確定 ↵",40,1.6f);key(row,"⌫",42,1);
            navigation(panel);
        }
    }

    private void thaiKeys(LinearLayout row,String positions){
        for(char position:positions.toCharArray()){
            TextView cap=tile(row,"",1,21,WHITE,KEY,()->{keys.tap(Keys.usage(position));refresh();});
            cap.setIncludeFontPadding(true);
            updateKeys.add(()->cap.setText(KeyboardLayout.thaiCap(position,keys.mods)));
        }
    }
    private void thai(){
        LinearLayout panel=box(wide);addView(panel,h(1));
        if(wide){
            LinearLayout left=box(false),mid=box(false),right=box(false);
            panel.addView(left,w(37));panel.addView(mid,w(22));panel.addView(right,w(41));
            thaiKeys(line(left,1),"`12345");thaiKeys(line(right,1),"67890-=");
            thaiKeys(line(left,1),"qwerty");thaiKeys(line(right,1),"uiop[]\\");
            thaiKeys(line(left,1),"asdfg");thaiKeys(line(right,1),"hjkl;'");
            LinearLayout l=line(left,1);mod(l,"⇧",Keys.SHIFT);thaiKeys(l,"zxcvb");
            LinearLayout r=line(right,1);thaiKeys(r,"nm,./");key(r,"⌫",42,1.3f);
            l=line(left,1);modifiers(l);key(l,"เว้นวรรค",Keys.SPACE,2);
            r=line(right,1);key(r,"เว้นวรรค",Keys.SPACE,2);mod(r,"⇧",Keys.SHIFT);key(r,"↵",40,1.3f);
            middle(mid);
        }else{
            thaiKeys(line(panel,1),NUM);
            thaiKeys(line(panel,1),"qwertyuiop");
            thaiKeys(line(panel,1),"asdfghjkl;");
            thaiKeys(line(panel,1),"zxcvbnm,./");
            LinearLayout r=line(panel,1);mod(r,"⇧",Keys.SHIFT);thaiKeys(r,"`-=[]\\'");key(r,"⌫",42,1.25f);
            r=line(panel,1);modifiers(r);key(r,"เว้นวรรค",Keys.SPACE,2.1f);key(r,"↵",40,1.4f);
            navigation(panel);
        }
    }
}
