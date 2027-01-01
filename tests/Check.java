package com.appleneo.padpilot;
import java.util.*;

public final class Check {
    static void same(byte[] actual,int... wanted) {
        if(actual.length!=wanted.length) throw new AssertionError("incorrect report length");
        for(int i=0;i<actual.length;i++) if((actual[i]&255)!=wanted[i]) throw new AssertionError(Arrays.toString(actual));
    }
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        ActionCheck.run();
        MacroCheck.run();
        LinkCheck.run();
        LayoutCheck.run();
        byte[] d=Reports.SDP;
        byte[] keys=Reports.single(true), mouse=Reports.single(false);
        int consumerStart=keys.length+mouse.length;
        check(consumerStart<d.length);
        check(keys[7]==1 && mouse[7]==2 && keys[keys.length-1]==(byte)192 && mouse[mouse.length-1]==(byte)192);
        check(Arrays.equals(Arrays.copyOf(d,keys.length),keys));
        check(Arrays.equals(Arrays.copyOfRange(d,keys.length,consumerStart),mouse));
        same(Arrays.copyOfRange(d,consumerStart,consumerStart+8),5,12,9,1,161,1,133,3);
        int depth=0, size=0, count=0, id=0,page=0;
        List<Integer> usages=new ArrayList<>();
        int[] in=new int[4],out=new int[4];
        for(int i=0;i<d.length;){
            int tag=d[i++]&255, n=tag&3;
            if(n==3)n=4;
            int value=n>0?d[i]&255:0;
            if(n>=2)value|=(d[i+1]&255)<<8;
            i+=n;
            switch(tag){
                case 0x05:page=value;break;
                case 0x0a:if(page==12)usages.add(value);break;
                case 0xa1:depth++;break;
                case 0xc0:depth--;break;
                case 0x85:id=value;break;
                case 0x75:size=value;break;
                case 0x95:count=value;break;
                case 0x81:
                    if(id==Reports.CONSUMER){
                        check(page==12);
                        if(in[id]==0)check(value==2&&size==1&&count==2);
                        else check(value==1&&in[id]==2);
                    }
                    in[id]+=size*count;break;
                case 0x91:out[id]+=size*count;break;
            }
            check(depth>=0 && i<=d.length);
        }
        check(depth==0 && in[1]==64 && in[2]==32 && in[3]==8 && out[1]==8 && out[3]==0);
        check(usages.equals(Arrays.asList(0x224,0x223)));
        same(Reports.consumer(Reports.AC_BACK),1);
        same(Reports.consumer(Reports.AC_HOME),2);
        same(Reports.consumer(0),0);
        try {Reports.consumer(3);throw new AssertionError("both navigation keys pressed");}
        catch(IllegalArgumentException expected){}
        same(Reports.key(11,8),8,0,11,0,0,0,0,0);
        same(Reports.key(0,0),0,0,0,0,0,0,0,0);
        same(Reports.mouse(2,-5,200,-200,false),2,251,127,129);
        same(Reports.mouse(15,-2,2,1,true),7,254,2);
        byte[] drag=Reports.mouse(1,-100,4,0,false);
        check(Reports.mergeMotion(drag,1,-27,2,0));
        check(!Reports.mergeMotion(drag,1,-1,0,0));
        check(!Reports.mergeMotion(drag,1,1,0,0));
        check(!Reports.mergeMotion(drag,0,0,0,0));
        check(!Reports.mergeMotion(drag,1,0,0,1));
        check(!Reports.mergeMotion(Reports.mouse(1,0,0,0,true),1,1,1,0));
        same(drag,1,129,6,0);
        List<byte[]> sent=new ArrayList<>();
        Track t=new Track((b,x,y,w)->sent.add(Reports.mouse(b,x,y,w,false)));
        t.begin(1,0,0,0); t.end(100);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),0,0,0,0);
        t.begin(1,0,0,0);t.hold();t.move(1,20,-10);t.cancel();t.end(400);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),1,30,241,0);same(sent.remove(0),0,0,0,0);
        t.begin(1,0,0,100);t.begin(2,0,0,110);t.move(2,0,35);t.end(130);t.end(144);
        same(sent.remove(0),0,0,0,2);
        t.begin(1,0,0,150);t.move(1,-200,20);t.hold();t.end(650);
        for(int i=0;i<3;i++)same(sent.remove(0),0,156,10,0);
        check(sent.isEmpty());
        // A latched press survives lifts and a second finger. Drag takes precedence over wheel.
        t.lock(true);t.lock(true);
        same(sent.remove(0),1,0,0,0);
        for(int i=0;i<2;i++){
            t.begin(1,0,0,100);t.move(1,4,0);t.end(150);
            same(sent.remove(0),1,6,0,0);
        }
        t.begin(1,5,0,200);t.end(240);
        t.begin(2,5,0,300);t.move(2,5,-18);t.end(400);
        same(sent.remove(0),1,0,229,0);check(sent.isEmpty()&&t.locked());
        t.lock(false);t.cancel();same(sent.remove(0),0,0,0,0);
        // Long press can become a latched press without a second mouse-down.
        t.begin(1,0,0,0);t.hold();t.lock(true);t.end(650);
        t.cancel();t.cancel();same(sent.remove(0),1,0,0,0);same(sent.remove(0),0,0,0,0);
        // Left thumb holds a button, right thumb moves and lifts independently.
        t.button(1,true);t.begin(1,0,0,20);t.move(1,8,2);t.end(85);
        t.begin(1,0,0,100);t.button(1,false);t.end(130);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),1,12,3,0);
        same(sent.remove(0),0,0,0,0);check(sent.isEmpty());
        t.lock(true);t.button(2,true);t.button(2,false);t.cancel();
        for(int b:new int[]{1,3,1,0})same(sent.remove(0),b,0,0,0);
        check(sent.isEmpty() && !t.locked() && t.mask()==0);
        t.button(1,true);t.lock(true);t.lock(false);t.button(1,false);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),0,0,0,0);check(sent.isEmpty());
        // Long stationary holds tolerate noise, and the second finger never releases the drag.
        t.begin(1,10,20,0);
        for(int i=0;i<60;i++)t.move(1,10+(i%3)-1,20+(i%5)-2);
        t.move(1,10,20);check(t.hold()&&!t.hold()&&!t.canScroll());
        t.contacts(2,10,20,90,400);
        t.move(2,10,20,130);
        t.move(2,20,24,110);
        t.contacts(1,235,180,180,500); // transfer primary without a jump
        t.move(1,237,182);t.end(550);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),1,15,6,0);
        same(sent.remove(0),1,3,3,0);same(sent.remove(0),0,0,0,0);
        check(sent.isEmpty()&&t.canScroll());
        // Two fingers without a button use their centroid. The remaining finger cannot tap.
        t.begin(1,4,0,0);t.contacts(2,4,0,30,30);t.move(2,42,0,54);
        t.contacts(1,90,108,108,75);t.move(1,108,148);check(!t.hold());t.end(130);
        same(sent.remove(0),0,0,0,2);check(sent.isEmpty());
        t.begin(1,0,0,0);t.move(1,7,0);t.move(1,0,0);check(!t.hold());t.end(100);
        same(sent.remove(0),0,10,0,0);same(sent.remove(0),0,246,0,0);check(sent.isEmpty());
        // A button remains held across pad lifts. No strays from the wheel or stale cancels.
        t.button(1,true);t.begin(1,30,60,0);t.contacts(2,30,60,100,10);
        t.move(2,30,64,180);t.contacts(1,30,64,64,15);t.end(20);t.scroll(70);
        t.begin(1,25,25,40);t.move(1,25,27);t.button(1,false);t.end(75);
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),1,0,6,0);
        same(sent.remove(0),1,0,3,0);same(sent.remove(0),0,0,0,0);check(sent.isEmpty());
        t.precise=true;t.reverse=true;
        t.scroll(8);t.scroll(8);t.scroll(8);same(sent.remove(0),0,0,0,255);
        t.scroll(23);t.resetScroll();t.scroll(1);
        t.lock(true);t.begin(1,0,0,100);for(int i=1;i<=5;i++)t.move(1,0,i);
        t.end(150);t.cancel();t.cancel();
        same(sent.remove(0),1,0,0,0);
        for(int i=0;i<3;i++)same(sent.remove(0),1,0,1,0);
        same(sent.remove(0),0,0,0,0);check(sent.isEmpty() && t.canScroll());
        System.out.println("OK: long-press jitter, drag priority, primary handoff, two-thumb drag, wheel and precision");
        t.precise=false;
        int[] steps={1,3,6};
        for(boolean reverse:new boolean[]{false,true}){
            t.reverse=reverse;
            int sign=reverse?-1:1;
            for(int i=0;i<steps.length;i++){
                t.scrollButton(true,i);
                t.scrollButton(false,i);
                same(sent.remove(0),0,0,0,(sign*steps[i])&255);
                same(sent.remove(0),0,0,0,(-sign*steps[i])&255);
                t.scrollList(-24,i);
                same(sent.remove(0),0,0,0,(-sign*(1<<i))&255);
            }
        }
        t.reverse=false;
        t.scrollList(11,1);t.resetScroll();t.scrollList(1,1);
        check(sent.isEmpty());
        t.scrollList(11,1);same(sent.remove(0),0,0,0,1);
        t.begin(1,0,0,0);t.scrollButton(false,0);t.scrollList(42,1);t.cancel();
        t.lock(true);t.scrollButton(true,2);t.scrollList(-42,2);t.cancel();
        same(sent.remove(0),1,0,0,0);same(sent.remove(0),0,0,0,0);
        check(sent.isEmpty()&&t.canScroll());
        Keys k=new Keys((u,m)->sent.add(Reports.key(u,m)));
        List<Integer> consumer=new ArrayList<>();
        Keys.ConsumerSink available=consumer::add;
        Keys.ConsumerSink unavailable=mask->false;
        Keys.ConsumerSink forbidden=mask->{throw new AssertionError("unexpected consumer key");};
        k.toggle(Keys.SHIFT);
        k.navigate(Keys.AndroidNav.BACK,Keys.NavMode.AUTO,available);
        k.navigate(Keys.AndroidNav.HOME,Keys.NavMode.AUTO,available);
        check(consumer.equals(Arrays.asList(1,2))&&k.mods==0&&sent.isEmpty());
        k.navigate(Keys.AndroidNav.BACK,Keys.NavMode.AUTO,unavailable);
        k.navigate(Keys.AndroidNav.HOME,Keys.NavMode.AUTO,unavailable);
        k.toggle(Keys.CTRL);
        k.navigate(Keys.AndroidNav.BACK,Keys.NavMode.COMPAT,forbidden);
        k.navigate(Keys.AndroidNav.HOME,Keys.NavMode.COMPAT,forbidden);
        for(int i=0;i<2;i++){
            same(sent.remove(0),0,0,41,0,0,0,0,0);
            same(sent.remove(0),8,0,7,0,0,0,0,0);
        }
        k.navigate(Keys.AndroidNav.BACK,Keys.NavMode.ORIGINAL,forbidden);
        k.navigate(Keys.AndroidNav.HOME,Keys.NavMode.ORIGINAL,forbidden);
        same(sent.remove(0),8,0,41,0,0,0,0,0);
        same(sent.remove(0),8,0,40,0,0,0,0,0);
        for(Keys.NavMode mode:Keys.NavMode.values()){
            k.navigate(Keys.AndroidNav.RECENTS,mode,forbidden);
            same(sent.remove(0),8,0,43,0,0,0,0,0);
        }
        check(k.mods==0&&sent.isEmpty());
        System.out.println("OK: remote wheel only, both directions, step sizes, drag exclusion");
        System.out.println("OK: Consumer Back/Home, single-dispatch fallback, manual shortcuts and Recents");
        k.toggle(Keys.SHIFT);k.windows();k.windowsLanguage();
        k.macLanguage(false);k.macLanguage(true);
        k.toggle(Keys.GUI);k.tap(Keys.usage('e'));k.tap(Keys.usage('a'));
        same(sent.remove(0),8,0,0,0,0,0,0,0);
        same(sent.remove(0),8,0,44,0,0,0,0,0);
        same(sent.remove(0),1,0,44,0,0,0,0,0);
        same(sent.remove(0),5,0,44,0,0,0,0,0);
        same(sent.remove(0),8,0,8,0,0,0,0,0);
        same(sent.remove(0),0,0,4,0,0,0,0,0);
        check(k.mods==0 && sent.isEmpty());
        k.toggle(Keys.SHIFT);
        check(k.label('a').equals("A") && k.label('/').equals("?") && k.label('1').equals("!"));
        check(Keys.usage(',')==54 && Keys.usage('.')==55 && Keys.usage('/')==56);
        Preview echo=new Preview();
        Keys keyboard=new Keys((u,m)->echo.accept(u,m));
        keyboard.toggle(Keys.SHIFT);keyboard.tap(Keys.usage('a'));
        keyboard.tap(Keys.SPACE);keyboard.tap(Keys.usage('b'));
        keyboard.toggle(Keys.SHIFT);keyboard.tap(Keys.usage('1'));
        check(echo.text().equals("A b!")&&echo.cursor()==4);
        keyboard.tap(80);keyboard.tap(42);keyboard.tap(Keys.usage('c'));
        check(echo.text().equals("A c!")&&echo.cursor()==3);
        keyboard.tap(79);keyboard.tap(40);keyboard.tap(43);
        keyboard.windows();keyboard.macLanguage(false);keyboard.windowsLanguage();
        keyboard.toggle(Keys.GUI);keyboard.tap(Keys.usage('e'));
        check(echo.text().equals("A c!↵⇥"));
        echo.hide(true);keyboard.tap(Keys.usage('x'));check(echo.hidden()&&echo.length()==0);
        echo.hide(false);check(echo.text().isEmpty()&&echo.cursor()==0);
        keyboard.tap(42);keyboard.tap(80);keyboard.tap(79);check(echo.cursor()==0);
        for(int i=0;i<Preview.LIMIT+20;i++)keyboard.tap(Keys.usage('q'));
        keyboard.tap(Keys.usage('z'));check(echo.length()==Preview.LIMIT && echo.text().endsWith("qz"));
        for(int i=0;i<Preview.LIMIT;i++)keyboard.tap(80);
        keyboard.tap(Keys.usage('n'));check(echo.text().startsWith("nq")&&echo.cursor()==1);
        echo.clear();check(echo.length()==0&&echo.cursor()==0);
        String plain="1234567890-=[]\\;'`,./";
        String upper="!@#$%^&*()_+{}|:\"~<>?";
        for(int i=0;i<plain.length();i++){
            int u=Keys.usage(plain.charAt(i));
            check(Keys.printable(u,0)==plain.charAt(i) && Keys.printable(u,Keys.SHIFT)==upper.charAt(i));
        }
        System.out.println("OK: local preview, editing, symbols, shortcut filtering, privacy switch, buffer bounds");
        System.out.println("OK: HID descriptors, pointer and gestures, independent thumb buttons, drag latch and safety release, Win, macOS and Windows input source, modifiers and symbols");
    }
}
