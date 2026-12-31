package com.appleneo.padpilot;

import static com.appleneo.padpilot.Check.check;

final class LinkCheck implements PhoneActions.Timer {
    private Runnable pending;
    private int delay, switches;
    private final AutoLink link=new AutoLink(this,()->switches++);

    public void schedule(Runnable r,int ms){
        check(pending==null);
        pending=r;delay=ms;
    }
    public void remove(Runnable r){check(r==pending);pending=null;}
    private void expire(){
        Runnable task=pending;
        pending=null;
        task.run();
        task.run();
        check(switches==1&&pending==null);
    }
    static void run(){
        LinkCheck startup=new LinkCheck();
        check(startup.delay==12000);
        startup.expire();
        startup.link.advertising(true);
        check(!startup.link.inputs(true,true,false)&&startup.pending==null);

        LinkCheck paired=new LinkCheck();
        Runnable startupDeadline=paired.pending;
        paired.link.advertising(true);
        startupDeadline.run();
        check(paired.delay==6000&&paired.switches==0);
        paired.expire();
        paired.link.failed();
        check(paired.switches==1);

        LinkCheck first=new LinkCheck();
        first.link.advertising(false);
        check(first.delay==15000);
        Runnable wait=first.pending;
        first.link.advertising(false);
        check(!first.link.inputs(false,false,false)&&first.pending==wait);
        first.link.hidRequest();
        Runnable negotiation=first.pending;
        check(wait!=negotiation);
        wait.run();
        first.link.hidRequest();
        check(!first.link.inputs(true,false,false)&&first.pending==negotiation);
        check(!first.link.inputs(false,true,false)&&first.pending==negotiation);
        first.expire();
        check(!first.link.inputs(true,true,false));

        LinkCheck success=new LinkCheck();
        success.link.advertising(true);
        check(!success.link.inputs(false,true,false)&&success.delay==15000);
        Runnable delayed=success.pending;
        check(!success.link.inputs(true,true,true));
        check(success.link.inputs(true,true,false));
        delayed.run();
        check(!success.link.inputs(true,true,false));
        check(!success.link.inputs(true,true,true));
        check(success.switches==0&&success.pending==null);
        check(!success.link.inputs(true,false,false)&&success.switches==1);

        LinkCheck stop=new LinkCheck();
        stop.link.advertising(true);
        Runnable late=stop.pending;
        stop.link.close();
        late.run();
        stop.link.failed();
        check(stop.switches==0&&stop.pending==null);
        LinkCheck unavailable=new LinkCheck();
        unavailable.link.failed();
        unavailable.link.failed();
        check(unavailable.switches==1&&unavailable.pending==null);
        System.out.println("OK: BLE priority, full HID readiness, bounded fallback, cancellation and stale events");
    }
}
