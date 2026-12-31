package com.appleneo.padpilot;

import static com.appleneo.padpilot.Check.check;
import java.util.*;

final class LayoutCheck {
    private static String sequence(char kana){
        for(boolean extra:new boolean[]{false,true}){
            for(int row=0;row<10;row++)for(int col=0;col<5;col++){
                if(KeyboardLayout.kana(row,col,extra)!=kana)continue;
                StringBuilder sent=new StringBuilder();
                KeyboardLayout.sendKana(row,col,extra,(code,mods)->{
                    check(mods==0);
                    sent.append(Keys.printable(code,mods));
                });
                return sent.toString();
            }
        }
        throw new AssertionError(kana);
    }
    static void run(){
        check(KeyboardLayout.saved("bad")==KeyboardLayout.ABC);
        for(KeyboardLayout layout:KeyboardLayout.values()){
            check(KeyboardLayout.saved(layout.name())==layout);
            check(Lang.t(layout.hint,"en").startsWith("Keyboard only"));
            check(Lang.t(layout.hint,"zh-TW").startsWith("僅傳送按鍵"));
        }
        for(boolean extra:new boolean[]{false,true}){
            for(int row=0;row<10;row++)for(int col=0;col<5;col++){
                char label=KeyboardLayout.kana(row,col,extra);
                StringBuilder keys=new StringBuilder();
                KeyboardLayout.sendKana(row,col,extra,(code,mods)->{
                    check(mods==0);
                    keys.append(Keys.printable(code,mods));
                });
                check(keys.length()>=1&&keys.length()<=3&&keys.toString().equals(sequence(label)));
            }
        }
        check(sequence('し').equals("shi")&&sequence('つ').equals("tsu"));
        check(sequence('が').equals("ga")&&sequence('ぴ').equals("pi"));
        check(sequence('ん').equals("nn")&&sequence('を').equals("wo"));
        check(sequence('っ').equals("xtu")&&sequence('ょ').equals("xyo"));
        check(sequence('ぢ').equals("di")&&sequence('づ').equals("du"));
        check(sequence('ー').equals("-")&&sequence('。').equals("."));
        check(sequence('き').concat(sequence('ょ')).concat(sequence('う')).equals("kixyou"));
        Preview p=new Preview();
        p.insert('か');p.insert('な');p.accept(80,0);p.accept(42,0);
        check(p.text().equals("な"));p.clear();
        Keys th=new Keys((u,m)->p.accept(u,m,KeyboardLayout.THAI));
        for(char key:"l;ylfu wmp".toCharArray())th.tap(key==' '?Keys.SPACE:Keys.usage(key));
        check(p.text().equals("สวัสดี ไทย"));
        check(KeyboardLayout.thaiCap('j',0).equals("◌่"));
        check(KeyboardLayout.thaiCap('d',0).equals("ก"));
        check(KeyboardLayout.thaiCap('\\',Keys.SHIFT).equals("ฅ"));
        p.clear();
        for(char key:"q2345890-=".toCharArray()){
            th.toggle(Keys.SHIFT);th.tap(Keys.usage(key));
        }
        th.tap(Keys.usage('d'));
        th.windowsLanguage();th.macLanguage(false);
        check(p.text().equals("๐๑๒๓๔๕๖๗๘๙ก")&&th.mods==0);
        Set<Character> all=new HashSet<>();
        for(int code=4;code<=56;code++){
            if(code>=40&&code<45||code==50)continue;
            for(int mods:new int[]{0,Keys.SHIFT}){
                char letter=KeyboardLayout.thai(Keys.printable(code,0),mods);
                check(letter!=0&&all.add(letter));
            }
        }
        check(all.size()==94);
        for(char c='ก';c<='ฮ';c++)check(all.contains(c));
        p.hide(true);th.tap(Keys.usage('j'));p.insert('あ');check(p.length()==0);
        System.out.println("OK: 100 kana-layer positions, 94 Thai positions, local echo, modifiers and privacy");
    }
}
