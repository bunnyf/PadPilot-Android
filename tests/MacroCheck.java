package com.appleneo.padpilot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import static com.appleneo.padpilot.PhoneActions.Action.*;

final class MacroCheck {
    private static void expect(boolean v){
        if(!v)throw new AssertionError();
    }
    private static CustomKey chord(int code,int mask){return new CustomKey("",code,mask,null);}
    private static CustomKey gesture(PhoneActions.Action a){return new CustomKey("",0,0,a);}
    private static Macro macro(int n,int delay,CustomKey... keys){
        return new Macro(" |:測試, X ",Arrays.asList(keys),n,delay);
    }
    private static final class Sim implements PhoneActions.Timer {
        final List<String> events=new ArrayList<>(),progress=new ArrayList<>();
        Runnable pending;
        int now,due,buttons;
        boolean online=true,cancelKey,cancelPress;
        final PhoneActions mouse=new PhoneActions(this::pointer,this,()->{});
        final MacroRunner runner=new MacroRunner(this,mouse,this::key,m->online,
                (a,b,c,d)->progress.add(a+"/"+b+" "+c+"/"+d));
        void key(int k,int mods){
            expect(buttons==0);
            events.add(now+" k "+k+" "+mods);
            if(cancelKey)runner.cancel();
        }
        void pointer(int b,int x,int y,int wheel){
            buttons=b;
            events.add(now+" m "+b);
            if(b!=0&&cancelPress)runner.cancel();
        }
        public void schedule(Runnable r,int ms){
            expect(ms>0&&pending==null);pending=r;due=now+ms;
        }
        public void remove(Runnable r){expect(pending==r);pending=null;}
        void tick(){
            expect(pending!=null);
            Runnable r=pending;pending=null;now=due;r.run();
        }
        void finish(){
            int n=0;
            while(pending!=null){expect(n++<30000);tick();}
            expect(!runner.busy()&&!mouse.busy()&&buttons==0);
        }
    }
    private static void serialize(){
        Macro preset=Macro.load(3,null),swapped=Macro.load(9,preset.encode());
        expect(preset.preset&&swapped.preset&&preset.name.equals(swapped.name));
        expect(Macro.load(10,null)==null&&Macro.load(1,"")==null);
        Macro legacy=Macro.load(6,new CustomKey("自定|,名",7,8,null).encode());
        expect(!legacy.preset&&legacy.repeat==1&&legacy.intervalMs==500&&legacy.name.equals("自定|,名"));
        expect(legacy.steps.get(0).code==7&&legacy.steps.get(0).modifier==8);
        expect(legacy.available(false,true)&&!legacy.available(true,false));
        Macro m=macro(12,60000,chord(7,15),gesture(HOLD),chord(42,0));
        ArrayList<CustomKey> copy=new ArrayList<>(m.steps);
        Macro x=new Macro("a",copy,3,200);copy.clear();expect(x.steps.size()==3);
        Macro y=Macro.load(0,m.encode());
        expect(!y.preset&&y.name.equals("|:測試, X")&&y.encode().equals(m.encode()));
        expect(y.steps.get(1).action==HOLD && y.intervalMs==60000 && y.repeat==12);
        expect(!y.available(true,false)&&!y.available(false,true)&&y.available(true,true));
        for(String bad:new String[]{"m1:1:50:0::a","m1:0:50:0:4|1||:a","m1:100:50:0:4|1||:a",
                "m1:1:49:0:4|1||:a","m1:1:60001:0:4|1||:a","m1:1:50:1:4|1||,garbage:a",
                "m1:1:50:0:0|0|FOO|:a","m1:2147483648:500:0:4|0||:a","m1:1:50:1:4|1||,:a",
                "m1:1:50:0:"+String.join(",",Collections.nCopies(13,"4|0||"))+":a"}){
            expect(Macro.load(0,bad)==null);
        }
    }
    static void run(){
        serialize();
        Sim s=new Sim();
        Macro two=macro(2,500,chord(4,8),chord(5,1));
        expect(s.runner.start(two,1,true));
        expect(!s.runner.start(two,1,true));
        s.finish();
        expect(s.events.equals(Arrays.asList("0 k 4 8","500 k 5 1","1000 k 4 8","1500 k 5 1")));
        expect(s.progress.equals(Arrays.asList("1/2 1/2","1/2 2/2","2/2 1/2","2/2 2/2","0/0 0/0")));
        Sim mixed=new Sim();
        mixed.runner.start(macro(1,100,gesture(HOLD),chord(6,1),gesture(TAP)),0,false);
        mixed.finish();
        expect(mixed.events.equals(Arrays.asList("0 m 1","680 m 0","820 k 6 1","920 m 1","962 m 0")));
        Sim large=new Sim();
        large.runner.start(new Macro("",Collections.nCopies(12,chord(44,0)),99,50),0,false);
        large.finish();expect(large.events.size()==1188&&large.now==1187*50);
        Sim stop=new Sim();
        stop.runner.start(macro(99,60000,gesture(LEFT),chord(40,0)),0,true);
        stop.tick();Runnable stale=stop.pending;stop.runner.cancel();stop.runner.cancel();
        stop.finish();expect(stop.events.size()==3&&stop.buttons==0);
        stop.runner.start(two,0,false);int before=stop.events.size();
        stale.run();expect(stop.events.size()==before);
        stale=stop.pending;stop.runner.cancel();stale.run();stop.finish();expect(stop.events.size()==before);
        Sim gone=new Sim();
        gone.runner.start(two,1,true);gone.online=false;gone.finish();
        expect(gone.events.size()==1&&!gone.runner.start(two,1,true));
        Sim fail=new Sim();
        fail.cancelKey=true;fail.runner.start(two,0,false);fail.finish();expect(fail.events.size()==1);
        fail.cancelPress=true;fail.runner.start(macro(3,50,gesture(LIKE)),1,true);fail.finish();expect(fail.events.size()==3);
        expect(LanguageChoice.resolve("system",Locale.US).equals("en"));
        expect(LanguageChoice.resolve("system",Locale.TAIWAN).equals("zh-TW"));
        expect(LanguageChoice.resolve("system",Locale.forLanguageTag("zh-Hans-HK")).equals("zh"));
        expect(LanguageChoice.resolve("system",Locale.forLanguageTag("zh-Hant")).equals("zh-TW"));
        expect(LanguageChoice.resolve("zh",Locale.US).equals("zh"));
        expect(Lang.t("设置","en").equals("Settings")&&Lang.t("设置","zh-TW").equals("設定"));
        expect(Lang.t("v0.8   ·   仅使用蓝牙   ·   不上传数据","en").contains("Bluetooth only"));
        for(String lang:new String[]{"zh","zh-TW","en"}){
            expect(String.format(Locale.ROOT,CustomWords.t("%d 步 × %d 轮",lang),12,99).contains("99"));
            for(PhoneActions.Action a:values())expect(!CustomWords.t(a.label,lang).isEmpty());
        }
        System.out.println("OK: 0.7 migration, macro ordering/timing, 99 cycles, cancellation, disconnect, languages");
    }
}
