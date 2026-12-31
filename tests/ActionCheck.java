package com.appleneo.padpilot;

import java.util.ArrayList;
import java.util.List;
import com.appleneo.padpilot.PhoneActions.Action;
import static com.appleneo.padpilot.PhoneActions.Action.*;

/** Deterministic local checks. No Android classes, sleeping, or Bluetooth calls. */
final class ActionCheck {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static final class Frame {
        final int ms,button,x,y;
        Frame(int ms,int button,int x,int y){this.ms=ms;this.button=button;this.x=x;this.y=y;}
    }
    private static final class Clock implements PhoneActions.Timer,Track.Sink {
        final List<Frame> frames=new ArrayList<>();
        final PhoneActions actions=new PhoneActions(this,this,()->{});
        Runnable next;
        int now,due,cancelOn;
        public void send(int b,int x,int y,int wheel){
            check((b==0||b==1)&&wheel==0&&Math.abs(x)<=127&&Math.abs(y)<=127,"invalid mouse report");
            frames.add(new Frame(now,b,x,y));
            if(frames.size()==cancelOn)actions.cancel();
        }
        public void schedule(Runnable r,int ms){
            check(next==null&&ms>0,"overlapping or immediate timer");
            next=r;due=now+ms;
        }
        public void remove(Runnable r){
            check(next==r,"cancelled wrong timer");
            next=null;
        }
        void tick(){
            check(next!=null,"missing callback");
            Runnable r=next;next=null;now=due;r.run();
        }
        void drain(){
            for(int i=0;next!=null&&i<32;i++)tick();
            check(next==null&&!actions.busy()&&actions.label().isEmpty(),"timer did not stop");
        }
    }
    private static void click(Action a,int... times){
        Clock c=new Clock();
        check(!c.actions.start(null,0,true)&&c.frames.isEmpty()&&c.next==null,"null gesture sent");
        check(c.actions.start(a,1,true)&&c.actions.busy(),"click not started");
        check(c.frames.size()==1&&c.actions.label().equals(a.label+"中"),"missing first press");
        while(c.next!=null){
            check(!c.actions.start(RIGHT,1,true),"busy gesture accepted");
            check(c.frames.size()<=times.length&&c.now<1000,"unexpected repeat");
            c.tick();
        }
        c.drain();
        check(c.frames.size()==times.length,"wrong click count "+a);
        for(int i=0;i<times.length;i++){
            Frame f=c.frames.get(i);
            check(f.ms==times[i]&&f.button==1-i%2&&f.x==0&&f.y==0,"click timing or order "+a);
        }
        c.actions.cancel();
        check(c.frames.size()==times.length,"idle cancel sent a release");
    }
    private static void swipe(Action a,int dx,int dy,int length,int distance,boolean back){
        Clock c=new Clock();
        check(c.actions.start(a,length,back),"swipe not started");
        c.drain();
        int x=0,y=0,releases=0;
        Frame press=c.frames.get(0);
        check(press.button==1&&press.x==0&&press.y==0&&press.ms==0,"must press before moving");
        for(int i=1;i<c.frames.size();i++){
            Frame f=c.frames.get(i);
            if(f.button==0&&releases==0){
                check(f.x==0&&f.y==0&&x==dx*distance&&y==dy*distance,"release at wrong distance "+a);
                releases++;
            }else{
                check(f.button==1-releases,"unexpected re-press");
                int step=f.x*dx+f.y*dy;
                check(f.x*dy==f.y*dx&&(releases==0?step>0:back&&step<0),"incorrect swipe direction");
            }
            x+=f.x;y+=f.y;
        }
        check(releases==1&&x==(back?0:dx*distance)&&y==(back?0:dy*distance),"wrong final displacement");
    }
    private static void cancellation(){
        Clock c=new Clock();
        c.actions.start(UP,1,true);c.tick();
        Runnable stale=c.next;
        c.actions.cancel();c.actions.cancel();
        check(c.next==null&&!c.actions.busy()&&c.frames.size()==3&&c.frames.get(2).button==0,"cancel must release once");
        c.actions.start(TAP,0,false);
        Runnable pending=c.next;
        stale.run();
        check(c.next==pending&&c.frames.size()==4,"stale swipe disturbed a new tap");
        c.drain();
        check(c.frames.size()==5,"stale swipe was re-sent");

        Clock gap=new Clock();
        gap.actions.start(LIKE,0,false);gap.tick();
        stale=gap.next;gap.actions.cancel();stale.run();gap.drain();
        check(gap.frames.size()==2&&gap.frames.get(1).button==0,"second click sent after cancellation");

        Clock failure=new Clock();
        failure.cancelOn=1;
        failure.actions.start(HOLD,0,false);
        check(!failure.actions.busy()&&failure.next==null&&failure.frames.size()==2
            &&failure.frames.get(1).button==0,"synchronous cancellation rearmed a timer");
    }
    private static void bindings(){
        int[] codes={6,25,27,29,29,4,11,43,44};
        for(int i=0;i<12;i++){
            CustomKey k=CustomKey.load(i,null);
            check(i<codes.length?k!=null&&k.code==codes[i]&&k.modifier==(i==4?10:8):k==null,"wrong default "+i);
            check(CustomKey.load(i,"")==null,"cleared slot restored a default");
        }
        check(CustomKey.load(-1,null)==null&&CustomKey.load(12,null)==null,"invalid default slot");
        for(int group=0;group<CustomKey.CODES.length;group++){
            for(int code:CustomKey.CODES[group])for(int mod=0;mod<=15;mod++){
                CustomKey a=new CustomKey("  测试|键  ",code,mod,null);
                CustomKey b=CustomKey.load(11,a.encode());
                check(b!=null&&b.group()==group&&b.code==code&&b.modifier==mod&&b.action==null
                    &&b.name.equals("测试|键")&&b.encode().equals(a.encode()),"invalid chord round trip");
            }
        }
        for(Action a:Action.values()){
            CustomKey b=CustomKey.load(0,new CustomKey("",5,15,a).encode());
            check(b!=null&&b.action==a&&b.code==0&&b.modifier==0&&b.group()==CustomKey.GESTURE
                &&b.name.isEmpty()&&b.caption().contains(a.label),"gesture mixed with keyboard");
        }
        for(String bad:new String[]{"4|0|","broken","x|0||name","0|0||blank","-1|0||bad","50|0||bad",
                "83|0||bad","2147483648|0||overflow","6|16||bad","6|-1||bad","6|x||bad",
                "0|0|UNKNOWN|bad","4|0|UP|mixed","0|8|TAP|mixed"})
            check(CustomKey.load(0,bad)==null,"invalid binding accepted: "+bad);
        check(CustomKey.label(58).equals("F1")&&CustomKey.label(69).equals("F12"),"function key boundaries");
    }
    static void run(){
        check(PhoneActions.direction(23.99f,0)==null&&PhoneActions.direction(30,29)==null,"ambiguous swipe");
        check(PhoneActions.direction(24,0)==RIGHT&&PhoneActions.direction(-24,0)==LEFT
            &&PhoneActions.direction(0,-24)==UP&&PhoneActions.direction(0,24)==DOWN,"swipe threshold");
        int[] distances={108,108,210,336,336};
        for(int i=0;i<distances.length;i++)for(boolean back:new boolean[]{false,true}){
            swipe(UP,0,-1,i-1,distances[i],back);swipe(DOWN,0,1,i-1,distances[i],back);
            swipe(LEFT,-1,0,i-1,distances[i],back);swipe(RIGHT,1,0,i-1,distances[i],back);
        }
        click(TAP,0,42);click(LIKE,0,42,124,166);click(HOLD,0,680);
        cancellation();bindings();
        System.out.println("OK: 40 swipe paths, click timing, cancellation, stale callbacks and custom bindings");
    }
}
