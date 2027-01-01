package com.appleneo.padpilot;

/** Button sources overlap. Only transitions of their combined mask reach the host. */
final class Track {
    interface Sink { void send(int buttons, int x, int y, int wheel); }
    static final int HOLD_MS=330;
    private static final float SLOP=6;
    private final Sink sink;
    private float x,y,originX,originY,rx,ry,centroid,scrollFraction;
    private long start;
    private boolean multi,held,locked,usedButton,moved;
    private int count,manual;
    float speed=1.5f;
    boolean precise,reverse;
    Track(Sink out){sink=out;}
    boolean locked(){return locked;}
    int mask(){return manual | ((held||locked)?1:0);}
    private void changed(int before){
        int after=mask();
        if(before!=after){
            rx=ry=scrollFraction=0;
            sink.send(after,0,0,0);
        }
    }
    void lock(boolean value){
        int before=mask();
        // The left tile is disabled while latched and may not receive its UP.
        if(value)manual&=~1;
        locked=value;
        usedButton=true;
        held=false;
        changed(before);
    }
    void button(int bit,boolean down){
        int before=mask();
        usedButton=true;
        if(down)manual|=bit;else manual&=~bit;
        changed(before);
    }
    void begin(int n,float x,float y,long now){contacts(n,x,y,y,now);}
    // Rebase when fingers join or leave. Keep the primary and centroid separate:
    // a drag always follows one finger, a scroll always follows the pair.
    void contacts(int n,float x,float y,float middleY,long now){
        if(count==0){
            start=now;multi=moved=false;usedButton=mask()!=0;
            originX=x;originY=y;
        }
        if(n>1)multi=true;
        count=n;
        this.x=x;this.y=y;centroid=middleY;rx=ry=scrollFraction=0;
    }
    boolean hold(){
        if(count!=1 || multi || held || usedButton || moved)return false;
        int before=mask();held=true;changed(before);return true;
    }
    void move(int n,float x,float y){move(n,x,y,y);}
    void move(int n,float x,float y,float middleY){
        if(n!=count || n<1)return;
        float dx=x-this.x,dy=y-this.y,scrollY=middleY-centroid;
        this.x=x;this.y=y;centroid=middleY;
        if(mask()==0){
            if(multi){
                if(n==2 && !usedButton)scroll(scrollY);
                return;
            }
            if(!moved && !usedButton){
                // Use displacement from touch down, not cumulative sensor noise.
                float ax=x-originX,ay=y-originY;
                if(ax*ax+ay*ay<SLOP*SLOP)return;
                moved=true;
            }
        }
        float gain=precise?speed*.4f:speed;
        rx+=dx*gain;ry+=dy*gain;
        int a=(int)rx,b=(int)ry;rx-=a;ry-=b;
        int steps=(Math.max(Math.abs(a),Math.abs(b))+126)/127;
        for(int i=steps;i>0;i--){
            int sx=a/i,sy=b/i;
            sink.send(mask(),sx,sy,0);
            a-=sx;b-=sy;
        }
    }
    // A dedicated wheel gesture cannot move the pointer, tap or compete with a drag.
    boolean canScroll(){return mask()==0 && count==0;}
    void resetScroll(){scrollFraction=0;}
    // Buttons scroll towards the named end of the list. A finger moves the content,
    // so an upward swipe and the "scroll down" button both send a negative wheel.
    void scrollButton(boolean up,int length){
        if(!canScroll())return;
        resetScroll();
        int ticks=length<=0?1:length==1?3:6;
        wheel(up?ticks:-ticks);
    }
    void scrollList(float delta,int length){
        if(canScroll())scroll(delta*(length<=0?.5f:length==1?1f:2f));
    }
    private void wheel(int ticks){
        if(ticks!=0)sink.send(0,0,0,reverse?-ticks:ticks);
    }
    void scroll(float delta){
        if(mask()!=0)return;
        scrollFraction+=delta/(precise?24f:12f);
        int ticks=(int)scrollFraction;
        scrollFraction-=ticks;
        wheel(ticks);
    }
    void end(long now){
        boolean click=count==1 && !multi && !usedButton && mask()==0 && !moved && now-start<HOLD_MS;
        int before=mask();count=0;held=false;changed(before);
        if(click){sink.send(1,0,0,0);sink.send(0,0,0,0);}
    }
    void cancel(){
        int before=mask();
        count=manual=0;held=locked=false;usedButton=true;resetScroll();
        changed(before);
    }
}
