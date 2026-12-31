package com.appleneo.padpilot;

/** Local keycaps and physical key sequences. No conversion state or host IME control. */
enum KeyboardLayout {
    ABC("ABC","仅发送按键 · 输入法由目标设备处理"),
    JAPANESE("日本語","仅发送按键 · 请在目标设备选日文罗马字输入"),
    THAI("ไทย","仅发送按键 · 请在目标设备选泰文 Kedmanee");

    final String title,hint;
    KeyboardLayout(String title,String hint){this.title=title;this.hint=hint;}
    static KeyboardLayout saved(String name){
        for(KeyboardLayout layout:values())if(layout.name().equals(name))return layout;
        return ABC;
    }

    // One tap sends a fixed sequence of unmodified keys to a Japanese Romaji keyboard.
    private static final String[] KANA={
        "あいうえお","かきくけこ","さしすせそ","たちつてと","なにぬねの",
        "はひふへほ","まみむめも","やゆよ、。","らりるれろ","わをんっー",
        "がぎぐげご","ざじずぜぞ","だぢづでど","ばびぶべぼ","ぱぴぷぺぽ",
        "ぁぃぅぇぉ","ゃゅょっゎ","ゔー、。・","１２３４５","６７８９０"
    };
    private static final String[] ROMAJI={
        "a i u e o","ka ki ku ke ko","sa shi su se so","ta chi tsu te to","na ni nu ne no",
        "ha hi fu he ho","ma mi mu me mo","ya yu yo , .","ra ri ru re ro","wa wo nn xtu -",
        "ga gi gu ge go","za ji zu ze zo","da di du de do","ba bi bu be bo","pa pi pu pe po",
        "xa xi xu xe xo","xya xyu xyo xtu xwa","vu - , . /","1 2 3 4 5","6 7 8 9 0"
    };
    private static final String[][] STROKES=new String[ROMAJI.length][];
    static {
        for(int i=0;i<ROMAJI.length;i++)STROKES[i]=ROMAJI[i].split(" ");
    }
    static char kana(int row,int column,boolean extra){
        return KANA[row+(extra?10:0)].charAt(column);
    }
    static void sendKana(int row,int column,boolean extra,Keys.Sink out){
        String keys=STROKES[row+(extra?10:0)][column];
        for(int i=0;i<keys.length();i++)out.key(Keys.usage(keys.charAt(i)),0);
    }

    // Thai Kedmanee, indexed by US physical key position. Dotted circles
    // illustrate combining marks on keycaps only. They are never sent or echoed.
    private static final String POSITIONS="`1234567890-=qwertyuiop[]\\asdfghjkl;'zxcvbnm,./";
    private static final String NORMAL="_ๅ/-ภถุึคตจขช"+"ๆไำพะัีรนยบลฃ"+"ฟหกดเ้่าสวง"+"ผปแอิืทมใฝ";
    private static final String SHIFTED="%+๑๒๓๔ู฿๕๖๗๘๙"+"๐\"ฎฑธํ๊ณฯญฐ,ฅ"+"ฤฆฏโฌ็๋ษศซ."+"()ฉฮฺ์?ฒฬฦ";
    static char thai(char position,int mods){
        int i=POSITIONS.indexOf(position);
        return i<0?0:((mods&Keys.SHIFT)==0?NORMAL:SHIFTED).charAt(i);
    }
    static String thaiCap(char position,int mods){
        char ch=thai(position,mods);
        return Character.getType(ch)==Character.NON_SPACING_MARK?"◌"+ch:String.valueOf(ch);
    }
}
