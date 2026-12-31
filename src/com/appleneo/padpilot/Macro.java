package com.appleneo.padpilot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A finite list of complete key chords or pointer actions. No nested macros. */
final class Macro {
    static final int MAX_STEPS=12, MAX_REPEAT=99, MIN_MS=50, MAX_MS=60000, DEFAULT_MS=500;
    final String name;
    final List<CustomKey> steps;
    final int repeat,intervalMs;
    final boolean preset;

    Macro(String name,List<CustomKey> steps,int repeat,int intervalMs){
        this(name,steps,repeat,intervalMs,false);
    }
    private Macro(String name,List<CustomKey> keys,int repeat,int intervalMs,boolean preset){
        if(keys.isEmpty() || keys.size()>MAX_STEPS || repeat<1 || repeat>MAX_REPEAT ||
                intervalMs<MIN_MS || intervalMs>MAX_MS)throw new IllegalArgumentException("Invalid macro limits");
        ArrayList<CustomKey> copy=new ArrayList<>(keys.size());
        for(CustomKey k:keys){
            if(k==null || k.group()<0)throw new IllegalArgumentException("Invalid macro step");
            copy.add(new CustomKey("",k.code,k.modifier,k.action));
        }
        this.steps=Collections.unmodifiableList(copy);
        this.name=name.trim();
        this.preset=preset;
        this.repeat=repeat;
        this.intervalMs=intervalMs;
    }
    boolean available(boolean allowMouse,boolean allowKeys){
        for(CustomKey k:steps)if(k.action==null?!allowKeys:!allowMouse)return false;
        return true;
    }
    // Step names are empty, leaving the trailing field free for arbitrary user text.
    String encode(){
        StringBuilder s=new StringBuilder("m1:").append(repeat).append(':').append(intervalMs)
                .append(':').append(preset?'1':'0').append(':');
        for(int i=0;i<steps.size();i++){
            if(i!=0)s.append(',');
            s.append(steps.get(i).encode());
        }
        return s.append(':').append(name).toString();
    }
    static Macro load(int slot,String raw){
        if(raw==null || !raw.startsWith("m1:")){
            CustomKey old=CustomKey.load(slot,raw);
            return old==null?null:new Macro(old.name,Collections.singletonList(old),1,DEFAULT_MS,raw==null);
        }
        try{
            String[] fields=raw.split(":",6);
            if(fields.length!=6 || !(fields[3].equals("0")||fields[3].equals("1")))return null;
            String[] items=fields[4].split(",",MAX_STEPS+1);
            if(items.length>MAX_STEPS)return null;
            ArrayList<CustomKey> steps=new ArrayList<>();
            for(String token:items){
                CustomKey k=CustomKey.load(slot,token);
                if(k==null||!k.name.isEmpty())return null;
                steps.add(k);
            }
            return new Macro(fields[5],steps,Integer.parseInt(fields[1]),Integer.parseInt(fields[2]),fields[3].equals("1"));
        }catch(IllegalArgumentException ex){return null;}
    }
}
