package com.appleneo.padpilot;

/** One deliberate user action per sequence. No retries, repeating timers or queued actions. */
final class PhoneActions {
    enum Action {
        UP(0,-1,"上滑"), DOWN(0,1,"下滑"), LEFT(-1,0,"左滑"), RIGHT(1,0,"右滑"),
        TAP(0,0,"单击"), HOLD(0,0,"长按"), LIKE(0,0,"双击");
        final int x,y;
        final String label;
        Action(int x,int y,String label){this.x=x;this.y=y;this.label=label;}
        boolean swipe(){return x!=0||y!=0;}
    }
    interface Timer {
        void schedule(Runnable r,int ms);
        void remove(Runnable r);
    }
    private final Track.Sink sink;
    private final Timer timer;
    private final Runnable redraw;
    private final static int[] DISTANCE={108,210,336};
    private final static int[] WEIGHTS={4,6,8,10,12,12,12,12,12,12};
    private int generation,index,distance,previous;
    private Runnable pending,completion;
    private boolean pressed,goBack;
    private Action active;

    PhoneActions(Track.Sink sink,Timer timer,Runnable redraw){
        this.sink=sink;this.timer=timer;this.redraw=redraw;
    }
    static Action direction(float dx,float dy){
        float x=Math.abs(dx),y=Math.abs(dy);
        if(Math.max(x,y)<24 || Math.max(x,y)<1.15f*Math.min(x,y))return null;
        return x>y?(dx<0?Action.LEFT:Action.RIGHT):(dy<0?Action.UP:Action.DOWN);
    }
    boolean busy(){return active!=null;}
    String label(){return busy()?active.label+"中":"";}
    boolean start(Action a,int length,boolean recenter){
        return start(a,length,recenter,null);
    }
    boolean start(Action a,int length,boolean recenter,Runnable done){
        if(busy()||a==null)return false;
        completion=done;
        int token=++generation;
        active=a;
        distance=DISTANCE[Math.max(0,Math.min(length,DISTANCE.length-1))];
        goBack=recenter;
        index=previous=0;
        redraw.run();
        step(token);
        return true;
    }
    private void step(int token){
        if(token!=generation||active==null)return;
        pending=null;
        Action a=active;
        int frame=index++;
        int wait;
        if(frame==0){
            send(true,0,0);
            wait=a==Action.HOLD?680:a.swipe()?22:42;
        }else if(!a.swipe()){
            if(frame==1 || frame==3){send(false,0,0);wait=frame==1&&a==Action.LIKE?82:40;}
            else if(frame==2&&a==Action.LIKE){send(true,0,0);wait=42;}
            else {finish();return;}
        }else if(frame==WEIGHTS.length+1){
            send(false,0,0);wait=46;
        }else{
            boolean back=frame>WEIGHTS.length+1;
            int part=frame-(back?WEIGHTS.length+2:1);
            if(part>=WEIGHTS.length || (back&&!goBack)){finish();return;}
            int next=previous+WEIGHTS[part];
            int delta=(next*distance+50)/100-(previous*distance+50)/100;
            previous=next==100?0:next;
            int sign=back?-1:1;
            send(!back,sign*a.x*delta,sign*a.y*delta);
            wait=16;
        }
        // send() may synchronously report a failure and cancel the sequence.
        if(token!=generation)return;
        pending=()->step(token);
        timer.schedule(pending,wait);
    }
    private void send(boolean down,int dx,int dy){
        pressed=down;sink.send(down?1:0,dx,dy,0);
    }
    private void finish(){
        Runnable completed=completion;
        active=null;completion=null;
        redraw.run();
        if(completed!=null)completed.run();
    }
    void cancel(){
        generation++;
        if(pending!=null)timer.remove(pending);
        pending=null;completion=null;active=null;
        if(pressed)send(false,0,0);
        redraw.run();
    }
}
