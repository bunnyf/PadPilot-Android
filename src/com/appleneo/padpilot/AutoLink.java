package com.appleneo.padpilot;

/** One connection attempt. All events run on the same thread as the deadline. */
final class AutoLink {
    private enum State { STARTING, WAITING, NEGOTIATING, READY, CLOSED }
    private State state=State.STARTING;
    private final PhoneActions.Timer timer;
    private final Runnable fallback;
    private Runnable pending;

    AutoLink(PhoneActions.Timer timer,Runnable fallback){
        this.timer=timer;
        this.fallback=fallback;
        arm(12000);
    }
    private void cancel(){
        if(pending!=null)timer.remove(pending);
        pending=null;
    }
    private void arm(int ms){
        cancel();
        pending=new Runnable(){
            public void run(){
                if(this!=pending)return;
                pending=null;
                failed();
            }
        };
        timer.schedule(pending,ms);
    }
    void advertising(boolean selected){
        if(state!=State.STARTING)return;
        state=State.WAITING;
        arm(selected?6000:15000);
    }
    // Only actual HID traffic qualifies. Generic GATT links and battery reads
    // are common on already-paired phones. Repeated reads must not stall fallback.
    void hidRequest(){
        if(state!=State.WAITING)return;
        state=State.NEGOTIATING;
        arm(15000);
    }
    /** True only on the first complete, usable pair of input subscriptions. */
    boolean inputs(boolean keyboard,boolean mouse,boolean suspended){
        if(state==State.CLOSED||state==State.STARTING)return false;
        if(state==State.READY){
            if(!keyboard||!mouse)failed();
            return false;
        }
        if(keyboard||mouse)hidRequest();
        if(!keyboard||!mouse||suspended)return false;
        cancel();
        state=State.READY;
        return true;
    }
    void failed(){
        if(state==State.CLOSED)return;
        close();
        fallback.run();
    }
    void close(){
        state=State.CLOSED;
        cancel();
    }
}
