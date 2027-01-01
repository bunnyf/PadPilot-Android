package com.appleneo.padpilot;

/** Physical US HID usages. The OS on the host chooses the active input source. */
final class Keys {
    static final int CTRL=1, SHIFT=2, ALT=4, GUI=8, SPACE=44;
    interface Sink { void key(int usage,int modifier); }
    private final Sink sink;
    int mods;
    Keys(Sink sink){this.sink=sink;}
    void toggle(int mask){mods^=mask;}
    void clear(){mods=0;}
    void tap(int code){shortcut(code,mods);}
    void shortcut(int code,int modifier){
        clear();
        sink.key(code,modifier);
    }
    void windows(){shortcut(0,GUI);}
    void windowsLanguage(){shortcut(SPACE,GUI);}
    void macLanguage(boolean next){shortcut(SPACE,next?CTRL|ALT:CTRL);}
    // Return true as soon as the press is accepted. HID cannot tell us whether
    // the host acted on a key, so never follow an accepted press with a shortcut.
    interface ConsumerSink { boolean press(int mask); }
    enum NavMode { AUTO, COMPAT, ORIGINAL }
    enum AndroidNav {
        BACK(Reports.AC_BACK,41), HOME(Reports.AC_HOME,40), RECENTS(0,43);
        final int mask,original;
        AndroidNav(int mask,int original){this.mask=mask;this.original=original;}
    }
    void navigate(AndroidNav key,NavMode mode,ConsumerSink consumer){
        clear();
        if(key==AndroidNav.RECENTS || mode==NavMode.ORIGINAL){
            // Meta+Tab keeps the overview open after release on supporting hosts.
            shortcut(key.original,GUI);
            return;
        }
        if(mode==NavMode.AUTO && consumer.press(key.mask))return;
        if(key==AndroidNav.BACK)shortcut(41,0); // Plain Esc
        else shortcut(usage('d'),GUI);          // Show desktop
    }
    private static final String DIGITS="1234567890", SYMBOLS="-=[]\\#;'`,./";
    private static final String UPPER="!@#$%^&*()_+{}|~:\"~<>?";
    static int usage(char c){
        if(c>='a'&&c<='z')return c-'a'+4;
        int i=DIGITS.indexOf(c);
        if(i>=0)return i+30;
        i=SYMBOLS.indexOf(c);
        if(i<0)throw new IllegalArgumentException("Unmapped key");
        return 45+i;
    }
    static char printable(int code,int modifier){
        boolean shift=(modifier&SHIFT)!=0;
        if(code>=4 && code<=29)return (char)((shift?'A':'a')+code-4);
        if(code>=30 && code<=39)return (shift?UPPER:DIGITS).charAt(code-30);
        if(code>=45 && code<=56)return shift?UPPER.charAt(code-45+10):SYMBOLS.charAt(code-45);
        if(code==SPACE)return ' ';
        if(code==40)return '↵';
        if(code==43)return '⇥';
        return 0;
    }
    String label(char c){return String.valueOf(printable(usage(c),mods));}
}
