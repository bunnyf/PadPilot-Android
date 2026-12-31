package com.appleneo.padpilot;

import java.util.function.Predicate;

/** Only one action or delay may be pending. Each new run owns a unique generation. */
final class MacroRunner {
    interface Progress { void show(int cycle,int total,int step,int steps); }
    private final PhoneActions.Timer timer;
    private final PhoneActions gestures;
    private final Keys.Sink keyboard;
    private final Predicate<Macro> ready;
    private final Progress progress;
    private Macro macro;
    private int generation,index,length;
    private boolean recenter;
    private Runnable pending;

    MacroRunner(PhoneActions.Timer timer,PhoneActions gestures,Keys.Sink keyboard,
                Predicate<Macro> ready,Progress progress){
        this.timer=timer;this.gestures=gestures;this.keyboard=keyboard;
        this.ready=ready;this.progress=progress;
    }
    boolean busy(){return macro!=null;}
    boolean start(Macro next,int length,boolean recenter){
        if(next==null||busy()||gestures.busy()||!ready.test(next))return false;
        this.length=length;this.recenter=recenter;
        macro=next;index=0;
        play(++generation);
        return true;
    }
    private void play(int token){
        if(token!=generation || macro==null)return;
        pending=null;
        if(!ready.test(macro)){cancel();return;}
        int size=macro.steps.size();
        CustomKey step=macro.steps.get(index%size);
        progress.show(index/size+1,macro.repeat,index%size+1,size);
        if(token!=generation)return;
        if(step.action==null){
            keyboard.key(step.code,step.modifier);
            advance(token);
        }else if(!gestures.start(step.action,length,recenter,()->advance(token)))cancel();
    }
    private void advance(int token){
        // A send failure may synchronously invalidate this run.
        if(token!=generation||macro==null)return;
        if(++index>=macro.repeat*macro.steps.size()){
            macro=null;progress.show(0,0,0,0);return;
        }
        pending=()->play(token);
        timer.schedule(pending,macro.intervalMs);
    }
    void cancel(){
        if(!busy())return;
        generation++;
        macro=null;
        if(pending!=null)timer.remove(pending);
        pending=null;
        gestures.cancel();
        progress.show(0,0,0,0);
    }
}
