package com.appleneo.padpilot;

import java.util.HashMap;
import java.util.Map;

/** UI labels only. Translate fixed fragments before inserting device names or user text. */
final class Lang {
    private Lang() {}
    private static final Map<String, String[]> labels = new HashMap<>();
    private static final String FOOTER = "   ·   仅使用蓝牙   ·   不上传数据";

    static String t(String zh, String language) {
        int index = "en".equals(language) ? 1 : "zh-TW".equals(language) ? 0 : -1;
        if (index < 0 || zh == null) return zh;
        String[] row = labels.get(zh);
        if (row != null) return row[index];
        if (zh.startsWith("v") && zh.endsWith(FOOTER))
            return zh.substring(0, zh.length() - FOOTER.length()) + labels.get(FOOTER)[index];
        return zh;
    }

    private static void add(String zh, String tw, String en) {
        labels.put(zh, new String[]{tw, en});
    }

    static {
        add("设置", "設定", "Settings");
        add("竖屏", "直向", "Portrait");
        add("横屏", "橫向", "Wide");
        add("自动", "自動", "Auto");
        add("停止", "停止", "Stop");
        add("已断开并释放键鼠服务。", "已中斷連線並停止鍵鼠服務。", "Disconnected. Keyboard and mouse service stopped.");
        add("连接设备", "連接裝置", "Connect a device");
        add("在手机和目标设备上打开蓝牙，使用时保持 PadPilot 在前台。", "在手機和目標裝置上開啟藍牙，使用時請讓 PadPilot 保持在前景。", "Turn on Bluetooth on both devices. Keep PadPilot open while in use.");
        add("手机蓝牙", "手機藍牙", "Phone Bluetooth");
        add("键鼠服务", "鍵鼠服務", "Input service");
        add("键盘和鼠标", "鍵盤與滑鼠", "Keyboard & mouse");
        add("目标设备连接", "目標裝置連線", "Device connection");
        add("待检测", "待檢查", "Pending");
        add("开启蓝牙键鼠", "啟用藍牙鍵鼠", "Start keyboard & mouse");
        add(FOOTER, "   ·   僅使用藍牙   ·   不上傳資料", "   ·   Bluetooth only   ·   No uploads");
        add("已连接", "已連線", "Connected");
        add("正在检测  ", "正在檢查  ", "Checking  ");
        add("通过", "通過", "OK");
        add("待连接", "待連線", "Ready");
        add("检测中", "檢查中", "Checking");
        add("等待", "等候", "Waiting");
        add("检测未通过", "檢查未通過", "Check failed");
        add("未通过", "未通過", "Failed");
        add("重新检测", "重新檢查", "Retry");
        add("等待目标设备连接", "等候目標裝置連線", "Waiting for a device");
        add("请允许访问附近设备，用于蓝牙连接和让目标设备发现本机。", "請允許存取附近的裝置，以便連接藍牙並讓其他裝置找到本機。", "Allow nearby device access to connect via Bluetooth and let other devices find this phone.");
        add("A1 · 当前环境无法申请蓝牙权限。", "A1 · 目前無法要求藍牙權限。", "A1 · Cannot request Bluetooth permission.");
        add("A1 · 请在「设置 → 应用 → PadPilot → 权限」中允许访问附近设备。", "A1 · 請到「設定 → 應用程式 → PadPilot → 權限」允許存取附近的裝置。", "A1 · Allow Nearby devices in Settings → Apps → PadPilot → Permissions.");
        add("正在检查本机蓝牙…", "正在檢查本機藍牙…", "Checking Bluetooth…");
        add("A2 · 无法获取手机蓝牙适配器。", "A2 · 無法取得手機的藍牙介面卡。", "A2 · Bluetooth adapter unavailable.");
        add("A3 · 请打开手机蓝牙并允许 PadPilot 访问附近设备。", "A3 · 請開啟手機藍牙並允許 PadPilot 存取附近的裝置。", "A3 · Turn on Bluetooth and allow PadPilot to access nearby devices.");
        add("A4 · 蓝牙接口异常 · ", "A4 · 藍牙介面異常 · ", "A4 · Bluetooth error · ");
        add("未知设备", "未知裝置", "Unknown device");
        add("这部手机", "這部手機", "this phone");
        add("点「让其他设备发现本机」，再从目标设备的「设置 › 蓝牙」选择", "點選「讓其他裝置找到本機」，再從目標裝置的「設定 › 藍牙」選取", "Tap “Make discoverable”, then open Settings › Bluetooth on the other device and choose ");
        add("。已配对可直接选择下方设备。", "。若已配對，請直接選取下方裝置。", ". Already paired? Select a device below.");
        add("仅键盘", "僅鍵盤", "Keyboard only");
        add("仅鼠标", "僅滑鼠", "Mouse only");
        add("部分可用 · ", "部分可用 · ", "Limited · ");
        add("让其他设备发现本机 · 120 秒", "讓其他裝置找到本機 · 120 秒", "Make discoverable · 120 s");
        add("D3 · 无法开启可发现模式。也可以从下方选择已配对的目标设备。", "D3 · 無法開啟可被搜尋模式。可從下方選取已配對的目標裝置。", "D3 · Cannot make this phone discoverable. Choose a paired device below.");
        add("刷新已配对设备", "重新整理已配對裝置", "Refresh paired devices");
        add("连接  ", "連接  ", "Connect  ");
        add("无法读取配对列表，请尝试让目标设备主动配对。", "無法讀取配對清單，請從目標裝置發起配對。", "Cannot read paired devices. Start pairing on the other device.");
        add("未开启可发现模式，可使用已配对设备。", "本機無法被搜尋，仍可使用已配對的裝置。", "Not discoverable. You can still use paired devices.");
        add("轻点选择，长按拖动，双指上下滚动。", "輕點選取，長按拖曳，雙指上下捲動。", "Tap to select, hold to drag, scroll with two fingers.");
        add("应用离开前台，连接已释放。请重新检测。", "應用程式進入背景，連線已中斷。請重新檢查。", "PadPilot disconnected in the background. Run the check again.");

        // Navigation, pointer, gestures and accessibility.
        add("断开", "中斷", "End");
        add("触控板", "觸控板", "Pad");
        add("键盘", "鍵盤", "Keys");
        add("仅发送按键 · 输入法由目标设备处理", "僅傳送按鍵 · 輸入法由目標裝置處理", "Keyboard only · The receiving device handles input methods");
        add("仅发送按键 · 请在目标设备选日文罗马字输入", "僅傳送按鍵 · 請在目標裝置選日文羅馬字輸入", "Keyboard only · Select Japanese Romaji on the other device");
        add("仅发送按键 · 请在目标设备选泰文 Kedmanee", "僅傳送按鍵 · 請在目標裝置選泰文 Kedmanee", "Keyboard only · Select Thai Kedmanee on the other device");
        add("切换浊音、小假名和数字", "切換濁音、小假名和數字", "Toggle voiced kana, small kana and digits");
        add("手机遥控", "手機遙控", "Remote");
        add("自定义", "自訂", "Custom");
        add("释放左键", "放開左鍵", "Release");
        add("锁住左键", "鎖定左鍵", "Lock");
        add("左键已锁住，点按释放", "左鍵已鎖定，點一下放開", "Left button locked. Tap to release.");
        add("锁住左键，点按保持按下", "鎖定左鍵，點一下保持按下", "Tap to hold the left button down.");
        add("左键已按住", "已按住左鍵", "Held");
        add("左键", "左鍵", "Left");
        add("右键", "右鍵", "Right");
        add("  速度", "  速度", "Speed");
        add("指针速度", "游標速度", "Pointer speed");
        add("精细", "精細", "Fine");
        add("精细移动和滚动", "精細移動和捲動", "Precise movement and scrolling");
        add("反向滚动", "反向捲動", "Reverse");
        add("反转滚动方向", "反轉捲動方向", "Reverse scroll direction");
        add("换手", "換手", "Swap");
        add("↑\n\n滚动\n\n↓", "↑\n\n捲動\n\n↓", "↑\n\nScroll\n\n↓");
        add("单指上下滑动滚动页面", "單指上下滑動以捲動頁面", "Slide one finger up or down to scroll.");
        add("空格", "空白", "Space");
        add("回车", "輸入", "Enter");
        add("↑   上滑", "↑   上滑", "↑   Up");
        add("↑   向上滚动", "↑   向上捲動", "↑   Scroll up");
        add("↓   向下滚动", "↓   向下捲動", "↓   Scroll down");
        add("◁  返回", "◁  返回", "◁  Back");
        add("○  主页", "○  主畫面", "○  Home");
        add("□  最近任务", "□  最近使用", "□  Recents");
        add("自动 · 优先系统键", "自動 · 優先系統鍵", "Auto · System key first");
        add("若按键无效，长按返回或主页可切换按键方式。", "若按鍵無效，長按返回或主畫面可切換按鍵方式。", "If a key has no effect, hold Back or Home to change its shortcut.");
        add("←  左滑", "←  左滑", "←  Left");
        add("单击", "點一下", "Tap");
        add("右滑  →", "右滑  →", "Right  →");
        add("↓   下滑", "↓   下滑", "↓   Down");
        add("♥   双击点赞", "♥   點兩下按讚", "♥   Double tap");
        add("长按", "長按", "Hold");
        add("定位指针", "定位游標", "Point");
        add("列表滚动", "列表捲動", "Scroll");
        add("小步", "小步", "Small");
        add("大步", "大步", "Large");
        add("单指上下滚动列表", "單指上下捲動列表", "Slide one finger to scroll");
        add("单指定位，双指滚动", "單指定位，雙指捲動", "Point · 2-finger scroll");
        add("手势滑动", "手勢滑動", "Swipe");
        add("短滑", "短滑", "Short");
        add("标准", "標準", "Std");
        add("长滑", "長滑", "Long");
        add("回位 · 开", "歸位 · 開", "Reset on");
        add("回位 · 关", "歸位 · 關", "Reset off");
        add("手势区，单指向四个方向滑动", "手勢區，以單指朝四個方向滑動", "Gesture area. Swipe up, down, left or right.");
        add("触控板，轻点选择，长按拖动，双指滚动", "觸控板，輕點選取，長按拖曳，雙指捲動", "Trackpad. Tap to select, hold to drag, scroll with two fingers.");
        add("左键已锁住  ·  抬手继续拖动", "左鍵已鎖定  ·  抬手繼續拖曳", "Locked · Lift to keep dragging");
        add("左键按下  ·  拖动中", "左鍵按下  ·  拖曳中", "Left held · Dragging");
        add("轻点选择  ·  长按拖动  ·  双指滚动", "輕點選取  ·  長按拖曳  ·  雙指捲動", "Tap · Hold to drag · 2-finger scroll");
        add("向上、下、左、右滑动", "向上、下、左、右滑動", "Swipe up, down, left or right");
        add("当前连接不支持滚轮，可在「手机遥控」中试用「手势滑动」。", "目前連線不支援滾輪，可在「手機遙控」中試用「手勢滑動」。", "This connection has no scroll wheel. Try Swipe in Remote.");
        add("上滑", "上滑", "Swipe up");
        add("下滑", "下滑", "Swipe down");
        add("左滑", "左滑", "Swipe left");
        add("右滑", "右滑", "Swipe right");
        add("双击", "點兩下", "Double tap");
        add("上滑中", "上滑中", "Swiping up");
        add("下滑中", "下滑中", "Swiping down");
        add("左滑中", "左滑中", "Swiping left");
        add("右滑中", "右滑中", "Swiping right");
        add("单击中", "點按中", "Tapping");
        add("双击中", "連點中", "Double tapping");
        add("长按中", "長按中", "Holding");
        add("Win 键，长按后可再按字母组成快捷键", "Win 鍵，長按後再按字母可組成快速鍵", "Hold Win, then press a letter for a shortcut.");
        add("Win 换语", "Win 切換", "Win 🌐");
        add("Windows 切换输入法，Win 加空格", "Windows 切換輸入法，Win 加空白鍵", "Switch Windows input language with Win + Space.");
        add("iPad / Mac 换语", "iPad / Mac 切換", "iPad / Mac 🌐");
        add("发送 Control 加空格，长按同时加 Option", "傳送 Control 加空白鍵，長按同時加 Option", "Send Control + Space. Hold to include Option.");
        add("显示", "顯示", "Show");
        add("隐藏", "隱藏", "Hide");
        add("重新开始本机预览", "重新開始本機預覽", "Resume local preview");
        add("隐藏并清空本机预览", "隱藏並清除本機預覽", "Hide and clear local preview");
        add("已隐藏 · 不记录输入", "已隱藏 · 不記錄輸入", "Hidden · No input saved");
        add("在此预览按键", "在此預覽按鍵", "Key preview");
        add("本机预览", "本機預覽", "Preview");
        add("预览", "預覽", "View");
        add("清空", "清除", "Clear");
        add("只清空本机预览", "只清除本機預覽", "Clear local preview only");

        add("正在准备蓝牙键鼠…", "正在準備藍牙鍵鼠…", "Preparing keyboard and mouse…");
        add("B2 · 手机的蓝牙键鼠服务没有响应，请重试。", "B2 · 手機的藍牙鍵鼠服務沒有回應，請重試。", "B2 · Keyboard and mouse service did not respond. Try again.");
        add("C1 · 无法启用蓝牙键鼠，请检查手机蓝牙后重试。", "C1 · 無法啟用藍牙鍵鼠，請檢查手機藍牙後重試。", "C1 · Cannot start keyboard and mouse. Check Bluetooth and try again.");
        add("B1 · 系统拒绝提供 HID Device 服务。请确认手机蓝牙已打开。", "B1 · 系統拒絕提供 HID Device 服務。請確認手機藍牙已開啟。", "B1 · HID Device service denied. Check that Bluetooth is on.");
        add("B3 · HID 服务不可用 · ", "B3 · HID 服務無法使用 · ", "B3 · HID service unavailable · ");
        add("B4 · 系统没有返回键鼠设备接口。", "B4 · 系統未提供鍵鼠裝置介面。", "B4 · No HID device interface.");
        add("C2 · 键鼠注册回调超时。保持应用在前台重试。", "C2 · 鍵鼠註冊逾時。請讓應用程式保持在前景並重試。", "C2 · Registration timed out. Keep PadPilot open and retry.");
        add("C3 · 注册失败 · ", "C3 · 註冊失敗 · ", "C3 · Registration failed · ");
        add("B5 · 蓝牙服务已断开，请重新检测。", "B5 · 藍牙服務已中斷，請重新檢查。", "B5 · Bluetooth service disconnected. Retry.");
        add("C4 · 键鼠未注册或注册已失效。保持应用在前台重试。", "C4 · 鍵鼠未註冊或註冊已失效。請讓應用程式保持在前景並重試。", "C4 · HID registration missing or expired. Keep PadPilot open and retry.");
        add("已断开，可以从已配对列表重连。", "已中斷連線，可從已配對清單重新連線。", "Disconnected. Reconnect from paired devices.");
        add("正在连接所选设备…", "正在連接所選裝置…", "Connecting to selected device…");
        add("无法响应设备的状态查询", "無法回應裝置的狀態查詢", "Cannot answer device status request.");
        add("未收到设备回应，请确认对方蓝牙已打开后重试。", "未收到裝置回應，請確認對方藍牙已開啟後重試。", "No response. Check that Bluetooth is on and try again.");
        add("D1 · 连接请求被拒，请在目标设备蓝牙页面点选手机。", "D1 · 連線要求遭拒，請在目標裝置的藍牙頁面點選手機。", "D1 · Connection refused. Select this phone in the other device’s Bluetooth settings.");
        add("D2 · 无法发起连接 · ", "D2 · 無法建立連線 · ", "D2 · Cannot connect · ");
        add("当前只注册了键盘。", "目前僅註冊了鍵盤。", "Only the keyboard is registered.");
        add("当前只注册了鼠标。", "目前僅註冊了滑鼠。", "Only the mouse is registered.");
        add("E1 · 系统未接受输入，请检查蓝牙连接。", "E1 · 系統未接受輸入，請檢查藍牙連線。", "E1 · Input rejected. Check Bluetooth.");
        add("E2 · 发送失败 · ", "E2 · 傳送失敗 · ", "E2 · Send failed · ");

        add("目标设备已暂停输入，请唤醒目标设备。", "目標裝置已暫停輸入，請喚醒目標裝置。", "Input paused. Wake the other device.");
        add("请在目标设备「设置 › 蓝牙」选择", "請在目標裝置的「設定 › 藍牙」選取", "On the other device, open Settings › Bluetooth and select ");
        add("，按提示确认配对。", "，依提示確認配對。", ". Confirm pairing when prompted.");
        add("请保持目标设备唤醒，按提示确认连接。", "請保持目標裝置喚醒，依提示確認連線。", "Keep the other device awake and confirm any connection prompt.");
        add("正在连接  ", "正在連線  ", "Connecting to  ");
    }
}
