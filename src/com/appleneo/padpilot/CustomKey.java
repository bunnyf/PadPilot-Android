package com.appleneo.padpilot;

/** A single physical key chord or one pointer gesture. Empty slots are null. */
final class CustomKey {
    static final String[] GROUPS={"字母","数字","常用","符号","功能","手势"};
    static final int[][] CODES={
        {4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29},
        {30,31,32,33,34,35,36,37,38,39},
        {40,41,42,43,44,57,73,74,75,76,77,78,80,82,81,79},
        {45,46,47,48,49,51,52,53,54,55,56},
        {58,59,60,61,62,63,64,65,66,67,68,69}
    };
    static final int GESTURE=CODES.length;
    static final String[] MODS={"Ctrl","Shift","Alt","⌘ / Win"};
    static final int[] MASKS={Keys.CTRL,Keys.SHIFT,Keys.ALT,Keys.GUI};
    final String name;
    final int code,modifier;
    final PhoneActions.Action action;

    CustomKey(String name,int code,int modifier,PhoneActions.Action action){
        this.name=name.trim();
        this.action=action;
        this.code=action==null?code:0;
        this.modifier=action==null?(modifier&15):0;
    }
    static String label(int code){
        switch(code){
            case 40:return "回车"; case 41:return "Esc"; case 42:return "退格";
            case 43:return "Tab"; case 44:return "空格"; case 57:return "Caps";
            case 73:return "Ins"; case 74:return "Home"; case 75:return "PgUp";
            case 76:return "Del"; case 77:return "End"; case 78:return "PgDn";
            case 80:return "←"; case 82:return "↑"; case 81:return "↓"; case 79:return "→";
            default:
                if(code>=58&&code<=69)return "F"+(code-57);
                return String.valueOf(Character.toUpperCase(Keys.printable(code,0)));
        }
    }
    int group(){
        if(action!=null)return GESTURE;
        for(int i=0;i<CODES.length;i++)for(int k:CODES[i])if(k==code)return i;
        return -1;
    }
    String caption(){
        if(action!=null)return "手势 · "+action.label;
        StringBuilder s=new StringBuilder();
        for(int i=0;i<MASKS.length;i++)if((modifier&MASKS[i])!=0)s.append(i==3?"⌘":MODS[i]).append(" ");
        return s.append(label(code)).toString();
    }
    String encode(){
        return code+"|"+modifier+"|"+(action==null?"":action.name())+"|"+name;
    }
    static CustomKey load(int slot,String raw){
        if(raw==null){
            String[] initial={"复制","粘贴","剪切","撤销","重做","全选","主屏幕","切换应用","搜索"};
            int[] key={6,25,27,29,29,4,11,43,44};
            if(slot<0||slot>=initial.length)return null;
            return new CustomKey(initial[slot],key[slot],Keys.GUI|(slot==4?Keys.SHIFT:0),null);
        }
        String[] parts=raw.split("\\|",4);
        if(parts.length!=4)return null;
        try{
            int code=Integer.parseInt(parts[0]),modifier=Integer.parseInt(parts[1]);
            PhoneActions.Action action=parts[2].isEmpty()?null:PhoneActions.Action.valueOf(parts[2]);
            if(modifier<0||modifier>15||(action!=null&&(code!=0||modifier!=0)))return null;
            CustomKey key=new CustomKey(parts[3],code,modifier,action);
            return key.group()<0?null:key;
        }catch(IllegalArgumentException ex){return null;}
    }
}
