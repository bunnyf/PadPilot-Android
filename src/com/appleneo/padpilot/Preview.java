package com.appleneo.padpilot;

import java.util.Arrays;

/** Short-lived local echo. Only PadPilot's own on-screen keyboard calls this. */
final class Preview {
    static final int LIMIT=256;
    private final char[] chars=new char[LIMIT];
    private int size,cursor;
    private boolean hidden;

    boolean hidden(){return hidden;}
    int cursor(){return cursor;}
    int length(){return size;}
    String text(){return new String(chars,0,size);}
    void clear(){
        Arrays.fill(chars,'\0');
        cursor=size=0;
    }
    void hide(boolean value){
        clear();hidden=value;
    }
    boolean accept(int code,int mods){
        return accept(code,mods,KeyboardLayout.ABC);
    }
    boolean accept(int code,int mods,KeyboardLayout layout){
        if(hidden || (mods&~Keys.SHIFT)!=0)return false;
        if(code==80 || code==79){
            if(mods!=0)return false;
            cursor=Math.max(0,Math.min(size,cursor+(code==80?-1:1)));
            return true;
        }
        if(code==42){
            if(cursor==0)return false;
            System.arraycopy(chars,cursor,chars,cursor-1,size-cursor);
            cursor--;chars[--size]=0;
            return true;
        }
        if(layout==KeyboardLayout.THAI){
            char thai=KeyboardLayout.thai(Keys.printable(code,0),mods);
            if(thai!=0)return insert(thai);
        }
        return insert(Keys.printable(code,mods));
    }
    boolean insert(char c){
        if(hidden||c==0)return false;
        if(size==LIMIT){
            // Preserve the text next to the insertion point.
            if(cursor>0){System.arraycopy(chars,1,chars,0,size-1);cursor--;}
            size--;
        }
        System.arraycopy(chars,cursor,chars,cursor+1,size-cursor);
        chars[cursor++]=c;size++;
        return true;
    }
}
