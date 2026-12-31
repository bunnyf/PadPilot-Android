package com.appleneo.padpilot;

final class CustomWords {
    private static final String[][] WORDS={
        {"轻点执行   ·   长按编辑   ·   点 ＋ 添加","Tap to run  ·  Hold to edit  ·  + to add","輕點執行   ·   長按編輯   ·   點 ＋ 新增"},
        {"长按编辑","Hold to edit","長按編輯"},
        {"添加按键","Add button","新增按鍵"},
        {"当前连接不支持此动作，长按可编辑","Action unavailable on this connection. Hold to edit.","目前連線不支援此動作，長按可編輯"},
        {"不可用","Unavailable","無法使用"},
        {"轮次","Cycle","輪次"},{"步骤","Step","步驟"},{"停止","Stop","停止"},
        {"%d 步 × %d 轮","%d steps × %d","%d 步 × %d 輪"},{"重复 %d 次","Repeat × %d","重複 %d 次"},
        {"按键","Button","按鍵"},{"名称（可选）","Name (optional)","名稱（選填）"},
        {"取消","Cancel","取消"},{"返回","Back","返回"},{"保存","Save","儲存"},{"完成","Done","完成"},
        {"换位","Swap","換位"},{"选择换位目标","Swap with","選擇換位目標"},{"空位","Empty","空位"},
        {"清空此键","Clear button","清空此鍵"},{"确认清空","Confirm clear","確認清空"},
        {"执行轮数","Cycles","執行輪數"},{"间隔（毫秒）","Delay (ms)","間隔（毫秒）"},
        {"每个动作完成后等待指定间隔，再执行下个动作或下一轮。","The delay starts after each action and also applies between cycles.","每個動作完成後等待指定間隔，再執行下個動作或下一輪。"},
        {"轮数须为 1–99 的整数","Enter 1–99 whole cycles","輪數須為 1–99 的整數"},
        {"间隔须为 50–60000 的整数","Enter 50–60000 whole milliseconds","間隔須為 50–60000 的整數"},
        {"至少添加一个步骤","Add at least one step","至少新增一個步驟"},
        {"轻点步骤可修改","Tap a step to edit","輕點步驟可修改"},
        {"添加步骤","Add step","新增步驟"},{"上移","Move up","上移"},{"下移","Move down","下移"},
        {"移除步骤","Remove step","移除步驟"},{"选择手势","Pick a gesture","選擇手勢"},{"选择按键","Pick a key","選擇按鍵"},
        {"字母","ABC","字母"},{"数字","123","數字"},{"常用","Edit","常用"},{"符号","#+=","符號"},
        {"功能","F1–12","功能"},{"手势","Gestures","手勢"},
        {"上滑","Swipe up","上滑"},{"下滑","Swipe down","下滑"},{"左滑","Swipe left","左滑"},{"右滑","Swipe right","右滑"},
        {"单击","Tap","單擊"},{"长按","Hold","長按"},{"双击","Double tap","雙擊"},
        {"回车","Enter","換行"},{"退格","Bksp","退格"},{"空格","Space","空白"},
        {"复制","Copy","複製"},{"粘贴","Paste","貼上"},{"剪切","Cut","剪下"},
        {"撤销","Undo","復原"},{"重做","Redo","重做"},{"全选","Select all","全選"},
        {"主屏幕","Home","主畫面"},{"切换应用","Switch apps","切換 App"},{"搜索","Search","搜尋"}
    };
    static String t(String zh,String language){
        int col="en".equals(language)?1:"zh-TW".equals(language)?2:0;
        if(col!=0)for(String[] row:WORDS)if(row[0].equals(zh))return row[col];
        return zh;
    }
}
