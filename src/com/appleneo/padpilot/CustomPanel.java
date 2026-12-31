package com.appleneo.padpilot;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Consumer;
import static android.view.ViewGroup.LayoutParams.*;
import static com.appleneo.padpilot.CustomKey.*;

/** Only taps on the idle grid dispatch input. Editor pages share one local draft. */
final class CustomPanel extends LinearLayout {
    private static final int INK=0xff0c1426,RAIL=0xff162439,KEY=0xff253954,AUX=0xff1a2c46,
        MINT=0xff6df4de,SUB=0xffacc2df,WHITE=0xfff1f7ff,AMBER=0xffffc36f;
    private final Pilot ui;
    private final boolean wide,allowMouse,allowKeys;
    private final Consumer<Macro> play;
    private final Runnable stop;
    private final Macro[] slots=new Macro[12];
    private final SharedPreferences prefs;
    private Dialog dialog;
    private boolean running;
    private TextView status,halt;
    private LinearLayout grid;

    CustomPanel(Pilot ui,boolean wide,boolean allowMouse,boolean allowKeys,Consumer<Macro> play,Runnable stop){
        super(ui);
        this.ui=ui;this.wide=wide;this.allowMouse=allowMouse;this.allowKeys=allowKeys;
        this.play=play;this.stop=stop;
        prefs=ui.getPreferences(0);
        for(int i=0;i<slots.length;i++)slots[i]=Macro.load(i,prefs.getString(id(i),null));
        setOrientation(VERTICAL);
        setMotionEventSplittingEnabled(false);
        render();
    }
    private String t(String zh){return CustomWords.t(zh,ui.language());}
    private static String id(int i){return "custom.slot."+i;}
    private String caption(CustomKey k){
        if(k.action!=null)return t("手势")+" · "+t(k.action.label);
        StringBuilder s=new StringBuilder();
        for(int i=0;i<MASKS.length;i++)if((k.modifier&MASKS[i])!=0)s.append(i==3?"⌘":MODS[i]).append(' ');
        return s.append(t(label(k.code))).toString();
    }
    private String title(Macro m){
        if(!m.name.isEmpty())return m.preset?t(m.name):m.name;
        return caption(m.steps.get(0));
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout box(int direction){
        LinearLayout l=new LinearLayout(ui);l.setOrientation(direction);l.setGravity(Gravity.CENTER);return l;
    }
    private TextView text(String s,int sp,int color){
        TextView v=new TextView(ui);
        v.setText(s);v.setGravity(Gravity.CENTER);v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);
        v.setTextColor(color);v.setTextSize(sp);v.setTypeface(Typeface.create("sans-serif-medium",0));
        v.setIncludeFontPadding(false);return v;
    }
    private GradientDrawable fill(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    private void style(View v,int color){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x446df4de),fill(color,12),null));
    }
    private LayoutParams col(float weight){
        LayoutParams p=new LayoutParams(0,MATCH_PARENT,weight);
        int n=dp(3);p.setMargins(n,n,n,n);return p;
    }
    private LinearLayout row(LinearLayout parent,int height){
        LinearLayout r=box(HORIZONTAL);
        parent.addView(r,new LayoutParams(MATCH_PARENT,dp(height)));return r;
    }
    private TextView button(LinearLayout r,String s,int fg,int bg,Runnable run){
        TextView v=text(s,14,fg);style(v,bg);v.setOnClickListener(t->run.run());v.setFocusable(true);
        r.addView(v,col(1));return v;
    }
    private void enable(TextView v,boolean on){v.setEnabled(on);v.setAlpha(on?1f:.38f);}
    private void render(){
        removeAllViews();
        LinearLayout bar=row(this,50);
        status=text(t("轻点执行   ·   长按编辑   ·   点 ＋ 添加"),13,SUB);
        bar.addView(status,col(2.4f));
        halt=button(bar,t("停止"),WHITE,0xffbb3048,()->{if(running)stop.run();});
        halt.setVisibility(GONE);halt.setTextSize(17);
        grid=box(VERTICAL);addView(grid,new LayoutParams(MATCH_PARENT,0,1));
        int cols=wide?4:3;
        for(int i=0;i<slots.length;i+=cols){
            LinearLayout r=box(HORIZONTAL);grid.addView(r,new LayoutParams(MATCH_PARENT,0,1));
            for(int j=0;j<cols;j++)tile(r,i+j);
        }
    }
    void progress(int cycle,int total,int step,int steps){
        boolean active=cycle>0;
        if(active!=running){
            running=active;
            if(active)close();
            grid.setAlpha(active?.38f:1f);
            for(int i=0;i<grid.getChildCount();i++){
                LinearLayout r=(LinearLayout)grid.getChildAt(i);
                for(int j=0;j<r.getChildCount();j++){
                    View v=r.getChildAt(j);v.cancelPendingInputEvents();v.setEnabled(!active);
                }
            }
            halt.setVisibility(active?VISIBLE:GONE);status.setTextColor(active?MINT:SUB);
        }
        status.setText(active?t("轮次")+" "+cycle+"/"+total+"   ·   "+t("步骤")+" "+step+"/"+steps:
            t("轻点执行   ·   长按编辑   ·   点 ＋ 添加"));
    }
    private void tile(LinearLayout r,int i){
        Macro m=slots[i];
        LinearLayout v=box(VERTICAL);
        boolean sequence=m!=null&&(m.steps.size()>1||m.repeat>1);
        int bg=m==null?RAIL:sequence?0xff183c45:KEY;
        if(ui.customized())bg=(bg&0xffffff)|0xb0000000;
        r.addView(v,col(1));style(v,bg);
        v.setPadding(dp(4),0,dp(4),0);v.setFocusable(true);
        if(m==null){
            v.addView(text("＋",24,MINT));
            v.setContentDescription(t("添加按键")+" "+(i+1));
        }else{
            String title=title(m);
            boolean usable=m.available(allowMouse,allowKeys);
            String detail=!usable?t("不可用"):m.steps.size()>1?
                String.format(Locale.ROOT,t("%d 步 × %d 轮"),m.steps.size(),m.repeat):
                m.repeat>1?String.format(Locale.ROOT,t("重复 %d 次"),m.repeat):caption(m.steps.get(0));
            v.addView(text(title,wide?16:18,WHITE),MATCH_PARENT,WRAP_CONTENT);
            if(!detail.equals(title)){
                v.addView(new Space(ui),1,dp(wide?2:6));
                v.addView(text(detail,13,usable?MINT:AMBER),MATCH_PARENT,WRAP_CONTENT);
            }
            v.setContentDescription(title+" · "+detail+" · "+t("长按编辑"));
        }
        v.setOnLongClickListener(t->{if(t.isAttachedToWindow())edit(i);return true;});
        v.setOnClickListener(t->{
            if(running||dialog!=null||!t.isAttachedToWindow()||!hasWindowFocus())return;
            if(m==null){edit(i);return;}
            if(!m.available(allowMouse,allowKeys)){
                Toast.makeText(ui,t("当前连接不支持此动作，长按可编辑"),Toast.LENGTH_SHORT).show();return;
            }
            play.accept(m);
        });
    }
    private void store(int i,Macro m){
        slots[i]=m;
        prefs.edit().putString(id(i),m==null?"":m.encode()).apply();
        close();render();
    }
    private void swap(int a,int b){
        Macro temp=slots[a];slots[a]=slots[b];slots[b]=temp;
        SharedPreferences.Editor e=prefs.edit();
        for(int i:new int[]{a,b})e.putString(id(i),slots[i]==null?"":slots[i].encode());
        e.apply();close();render();
    }
    void close(){
        Dialog d=dialog;dialog=null;
        if(d!=null)d.dismiss();
    }
    private void edit(int i){
        if(running||dialog!=null||!isAttachedToWindow()||!hasWindowFocus())return;
        Dialog d=new Dialog(ui,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog=d;
        d.setOnDismissListener(ignored->{if(dialog==d)dialog=null;});
        d.setCanceledOnTouchOutside(false);
        Editor editor=new Editor(i);
        d.setContentView(editor.root);
        d.setOnKeyListener((dlg,key,event)->{
            if(key!=KeyEvent.KEYCODE_BACK||!editor.subpage)return false;
            if(event.getAction()==KeyEvent.ACTION_UP)editor.overview();
            return true;
        });
        Window window=d.getWindow();
        window.setBackgroundDrawable(fill(INK,18));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d.show();
        int width=Math.min(dp(wide?640:444),Math.max(dp(240),ui.getWindow().getDecorView().getWidth()-dp(20)));
        window.setLayout(width,WRAP_CONTENT);
    }

    private final class Editor {
        final int index;
        final ArrayList<CustomKey> steps=new ArrayList<>();
        final LinearLayout root=box(VERTICAL),form=box(VERTICAL),options=box(VERTICAL),list=box(VERTICAL);
        final ScrollView scroll=new ScrollView(ui);
        final EditText name,cycles,delay;
        final TextView heading=text("",15,MINT),save,back;
        boolean subpage;
        int code,mods,category,editing,position;
        PhoneActions.Action action;

        Editor(int i){
            index=i;Macro original=slots[i];
            if(original!=null)steps.addAll(original.steps);
            root.setPadding(dp(9),dp(7),dp(9),dp(9));
            root.setFocusableInTouchMode(true);root.requestFocus();
            LinearLayout head=row(root,50);
            back=button(head,t("取消"),SUB,RAIL,()->{if(subpage)overview();else close();});
            head.addView(heading,col(2));
            save=button(head,t("保存"),INK,MINT,this::commit);
            root.addView(scroll,new LayoutParams(MATCH_PARENT,WRAP_CONTENT,1));
            scroll.addView(form,new FrameLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
            name=input(t("名称（可选）"),original==null?"":original.preset?t(original.name):original.name,false);
            cycles=input(t("执行轮数"),String.valueOf(original==null?1:original.repeat),true);
            delay=input(t("间隔（毫秒）"),String.valueOf(original==null?Macro.DEFAULT_MS:original.intervalMs),true);
            overview();
        }
        private EditText input(String hint,String value,boolean number){
            EditText f=new EditText(ui);
            f.setSingleLine(true);f.setTextSize(15);f.setTextColor(WHITE);f.setHintTextColor(SUB);
            f.setHint(hint);f.setContentDescription(hint);
            f.setInputType(number?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            f.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_EXTRACT_UI|
                EditorInfo.IME_FLAG_NO_FULLSCREEN|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(number?10:24)});
            f.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
            f.setText(value);f.setSelectAllOnFocus(number);
            f.setBackground(fill(RAIL,10));f.setPadding(dp(12),0,dp(10),0);
            return f;
        }
        private void page(boolean child,String title){
            if(!subpage&&child)position=scroll.getScrollY();
            subpage=child;
            root.requestFocus();
            InputMethodManager im=ui.getSystemService(InputMethodManager.class);
            if(im!=null&&root.getWindowToken()!=null)im.hideSoftInputFromWindow(root.getWindowToken(),0);
            // The input fields remain attached to their own overview container.
            form.removeAllViews();
            heading.setText(title);back.setText(t(child?"返回":"取消"));
            save.setVisibility(VISIBLE);enable(save,true);
            save.setText(t(child?"完成":"保存"));
            scroll.scrollTo(0,0);
        }
        final LinearLayout settings=box(VERTICAL);
        private void overview(){
            page(false,t("按键")+" "+(index+1));
            if(settings.getChildCount()==0){
                settings.addView(name,MATCH_PARENT,dp(43));
                LinearLayout labels=row(settings,29);
                labels.addView(text(t("执行轮数")+"  1–99",12,SUB),col(1));
                labels.addView(text(t("间隔（毫秒）")+"  50–60000",12,SUB),col(1.35f));
                LinearLayout fields=row(settings,49);
                fields.addView(cycles,col(1));fields.addView(delay,col(1.35f));
                TextView hint=text(t("每个动作完成后等待指定间隔，再执行下个动作或下一轮。"),12,SUB);
                hint.setSingleLine(false);hint.setMaxLines(3);hint.setPadding(dp(3),dp(4),dp(3),dp(6));
                settings.addView(hint,MATCH_PARENT,WRAP_CONTENT);
            }
            form.addView(settings,MATCH_PARENT,WRAP_CONTENT);
            form.addView(list,MATCH_PARENT,WRAP_CONTENT);
            rows();
            save.setOnClickListener(v->commit());
            if(slots[index]!=null){
                LinearLayout manage=row(form,48);
                button(manage,t("换位"),SUB,RAIL,this::positions);
                TextView clear=button(manage,t("清空此键"),AMBER,RAIL,()->{});
                armClear(clear);
            }
            scroll.post(()->{if(!subpage)scroll.scrollTo(0,position);});
        }
        private void armClear(TextView clear){
            clear.setText(t("清空此键"));
            clear.setOnClickListener(v->{
                clear.setText(t("确认清空"));clear.setOnClickListener(t->store(index,null));
                clear.postDelayed(()->{if(clear.isAttachedToWindow())armClear(clear);},3500);
            });
        }
        private int number(EditText f,int low,int high,String error){
            int n;
            try{n=Integer.parseInt(f.getText().toString());}catch(NumberFormatException e){n=-1;}
            if(n>=low&&n<=high)return n;
            f.requestFocus();f.setError(t(error));return -1;
        }
        private void commit(){
            if(subpage||running)return;
            int n=number(cycles,1,Macro.MAX_REPEAT,"轮数须为 1–99 的整数");if(n<0)return;
            int ms=number(delay,Macro.MIN_MS,Macro.MAX_MS,"间隔须为 50–60000 的整数");if(ms<0)return;
            if(steps.isEmpty()){
                Toast.makeText(ui,t("至少添加一个步骤"),Toast.LENGTH_SHORT).show();return;
            }
            store(index,new Macro(name.getText().toString().trim(),new ArrayList<>(steps),n,ms));
        }
        private void rows(){
            list.removeAllViews();
            LinearLayout heading=row(list,48);
            heading.addView(text(t("步骤")+" "+steps.size()+"/"+Macro.MAX_STEPS,14,SUB),col(1));
            TextView add=button(heading,"＋ "+t("添加步骤"),INK,MINT,()->pick(steps.size()));
            enable(add,steps.size()<Macro.MAX_STEPS);
            if(!steps.isEmpty())list.addView(text(t("轻点步骤可修改"),12,SUB),MATCH_PARENT,dp(23));
            for(int i=0;i<steps.size();i++){
                final int j=i;
                LinearLayout line=row(list,50);
                TextView edit=button(line,(i+1)+"   "+caption(steps.get(i)),WHITE,KEY,()->pick(j));
                edit.setLayoutParams(col(wide?6:3.3f));
                edit.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);edit.setPadding(dp(10),0,0,0);
                TextView up=button(line,"↑",MINT,AUX,()->move(j,j-1));
                TextView down=button(line,"↓",MINT,AUX,()->move(j,j+1));
                TextView remove=button(line,"×",AMBER,RAIL,()->{steps.remove(j);rows();});
                up.setContentDescription(t("上移"));down.setContentDescription(t("下移"));
                remove.setContentDescription(t("移除步骤")+" "+(i+1));
                up.setTextSize(19);down.setTextSize(19);remove.setTextSize(20);
                enable(up,i>0);enable(down,i<steps.size()-1);
            }
        }
        private void move(int a,int b){
            java.util.Collections.swap(steps,a,b);rows();
        }
        private void positions(){
            page(true,t("选择换位目标"));save.setVisibility(GONE);
            int cols=wide?4:3;
            LinearLayout r=null;
            for(int i=0;i<slots.length;i++){
                final int j=i;
                if(i%cols==0)r=row(form,54);
                Macro m=slots[i];
                TextView v=button(r,(i+1)+" "+(m==null?t("空位"):title(m)),i==index?MINT:WHITE,KEY,()->swap(index,j));
                v.setEnabled(i!=index);
            }
        }
        private void pick(int i){
            editing=i;
            CustomKey k=i<steps.size()?steps.get(i):null;
            category=k==null?(allowKeys?2:GESTURE):k.group();
            code=k==null?0:k.code;mods=k==null?0:k.modifier;action=k==null?null:k.action;
            page(true,"");
            form.addView(options,MATCH_PARENT,WRAP_CONTENT);
            save.setOnClickListener(v->{
                if(!subpage||(code==0&&action==null))return;
                CustomKey picked=new CustomKey("",code,mods,action);
                if(editing<steps.size())steps.set(editing,picked);
                else if(steps.size()<Macro.MAX_STEPS)steps.add(picked);
                overview();
            });
            options();
        }
        private void choice(LinearLayout row,String title,boolean selected,Runnable run){
            TextView v=button(row,title,selected?INK:WHITE,selected?MINT:AUX,run);
            v.setSelected(selected);
        }
        private void options(){
            options.removeAllViews();
            boolean valid=action!=null||code!=0;
            enable(save,valid);
            heading.setText(valid?caption(new CustomKey("",code,mods,action)):t(category==GESTURE?"选择手势":"选择按键"));
            LinearLayout groups=null;
            for(int i=0;i<GROUPS.length;i++){
                if(i%(wide?6:3)==0)groups=row(options,46);
                final int group=i;
                choice(groups,t(GROUPS[i]),category==i,()->{
                    if(category==group)return;
                    category=group;code=0;action=null;options();
                });
            }
            if(category==GESTURE){
                LinearLayout r=null;
                for(PhoneActions.Action a:PhoneActions.Action.values()){
                    if(a.ordinal()%(wide?4:3)==0)r=row(options,49);
                    choice(r,t(a.label),action==a,()->{action=a;options();});
                }
                return;
            }
            LinearLayout modifiers=row(options,46);
            for(int i=0;i<MASKS.length;i++){
                final int mask=MASKS[i];
                choice(modifiers,MODS[i],(mods&mask)!=0,()->{mods^=mask;options();});
            }
            int[] codes=CODES[category];
            int cols=category==2?(wide?8:4):wide?9:category==0?6:5;
            if(category==4||category==3)cols=wide?6:4;
            LinearLayout r=null;
            for(int i=0;i<codes.length;i++){
                if(i%cols==0)r=row(options,46);
                final int value=codes[i];
                choice(r,t(label(value)),value==code,()->{code=value;options();});
            }
            for(int i=codes.length;i%cols!=0;i++)r.addView(new Space(ui),col(1));
        }
    }
}
