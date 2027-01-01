<p align="center">
  <img src="res/drawable-nodpi/padpilot.png" width="84" alt="PadPilot">
</p>

<h1 align="center">PadPilot for Android</h1>

<p align="center">
  <a href="https://github.com/bunnyf/PadPilot-Android/releases/latest/download/PadPilot-Android.apk"><strong>下载 APK</strong></a> · Android 9+ · <a href="LICENSE">MIT 许可证</a>
</p>

<p align="center">
  用 Android 手机当蓝牙键盘和触控板，双手横握，直接控制 iPad。<br>
  <a href="README.en.md">English</a> · <a href="README.ja.md">日本語</a> · <a href="README.th.md">ภาษาไทย</a> · <a href="docs/使用指南.md">使用指南</a> · <a href="docs/构建说明.md">构建与安装</a> · <a href="docs/同类项目.md">同类项目</a>
</p>

iPad 放在支架上全屏显示应用，双手留在手机上。左拇指按住鼠标左键，右拇指移动指针，抬起再滑也能继续拖动。要打字时切到分体键盘，常用组合键可以放进自己的 12 键面板。

PadPilot 通过蓝牙 HID 直接发送键鼠输入。**iPad 无需安装应用，使用时无需电脑、网络、账号或 USB 线。**

![PadPilot 横屏分体键盘，两侧为按键区，中间为方向键和系统快捷键。](docs/images/keyboard-abc.png)

**PadPilot 只提供键盘布局和蓝牙按键，不内置输入法。** 请在 iPad、手机或电脑上启用对应输入法。切换手机键盘布局不会自动改变目标设备的语言。

## 第一次连接

1. 在具备蓝牙外设能力的 **Android 9 或更高版本**手机上安装 `PadPilot-Android.apk`。可按[构建说明](docs/构建说明.md)从源码生成安装包。
2. 打开两端蓝牙。若首页已有目标设备，直接点设备名所在的 **连接** 按钮。首次配对点 **开启蓝牙键鼠**，按提示允许访问附近设备，保持应用在前台。
3. 首次连接时，在 iPad「设置 → 蓝牙」里选择手机名称并确认配对。若列表中没看到手机，等应用出现 **让其他设备发现本机 · 120 秒**，点它并按系统提示操作。
4. 手机显示触控板后，在 iPad 的备忘录中试试移动指针、点击和输入字母。确认两种输入都生效，再切回全屏应用。

## 四个操作页

| 页面 | 可以做什么 |
| --- | --- |
| **触控板** | 左右换手、长按拖动、锁住左键。用双指或外侧的单指滚动区翻页。拖细滚动条时打开「精细」。 |
| **键盘** | 横屏分体键盘，两侧都有空格键。支持本机输入预览、Win 键、Mac 和 Windows 换语，以及 ⌘ H、⌘ Tab 等快捷键。 |
| **手机遥控** | 把指针移进列表，点上下滚动键或切到「列表滚动」单指滑动。「手势滑动」保留四向拖动。底部提供 Android 返回、主页和最近任务。返回或主页无效时，长按对应键选择备用快捷键。 |
| **自定义** | 12 个键位，横竖屏共用。点空位添加，长按编辑、换位或清空。可把单键、组合键和手势编成简单宏。 |

**切换页面会继续控制顶部显示的设备。** 要控制另一部手机，请先与它连接。「双击点赞」向指针所在处发送两次鼠标点击，效果取决于目标应用。PadPilot 无法读取目标画面或模拟多点触屏。

## 日文与泰文键盘

<p align="center">
  <a href="docs/images/keyboard-ja.png"><img src="docs/images/keyboard-ja.png" width="49%" alt="日本語 · ありがとう"></a>
  <a href="docs/images/keyboard-th.png"><img src="docs/images/keyboard-th.png" width="49%" alt="ไทย · สวัสดี"></a>
</p>

打开 **键盘**，在预览区旁选择 **ABC / 日本語 / ไทย**。横屏时键盘左右分开，竖屏时合并。应用会记住上次选择的布局。

| 手机键盘 | 目标设备设置 | 操作示例 |
| --- | --- | --- |
| **日本語** | 日文罗马字输入，选择平假名模式 | 点「か」「な」发送 `ka`、`na`。点「が・ゃ」切到浊音、半浊音、小假名和数字，点「あ・か」返回。「空白」和「確定 ↵」发送空格和回车，由目标输入法处理转换与确认。 |
| **ไทย** | 泰文 Kedmanee（เกษมณี）硬件键盘 | 点「ไ」「ท」「ย」发送对应的三个键位。点 ⇧ 后下一键使用上层字符。声调和组合元音键上的虚线圆圈只标示位置。 |

首次使用可在 iPad「设置 → 通用 → 键盘 → 键盘 → 添加新键盘」添加对应语言。用 **iPad / Mac 换语** 发送 Control + 空格，或用 **Win 换语** 发送 Win + 空格。若打出英文字母，请先检查目标设备的输入法和硬件键盘布局。参阅 [iPad 键盘设置](https://support.apple.com/guide/ipad/ipad1aa5a19a/ipados)、[日文罗马字对照表](https://support.apple.com/guide/japanese-input-method/jpim10277/mac)和[泰文键位表](https://learn.microsoft.com/en-us/globalization/keyboards/kbdth0)。

**日本語**　PadPilot は Bluetooth キーボードとして動作します。日本語入力には接続先の IME を使います。[日本語の使い方](README.ja.md)

**ภาษาไทย**　PadPilot ทำหน้าที่เป็นแป้นพิมพ์เท่านั้น โปรดเลือกแป้นพิมพ์ไทยเกษมณีบนอุปกรณ์ปลายทาง [คู่มือภาษาไทย](README.th.md)

## 自定义宏

打开「自定义」，点 **＋** 或长按一个已有键。点 **添加步骤** 选择按键、组合键或手势，点「完成」，按需要继续添加。每个键最多 12 步，支持排序。执行轮数可设为 1–99，间隔为 50–60000 毫秒。保存后点按该键才会执行。

例如，在阅读器支持方向键翻页时，添加一步「→」，设为 3 轮、间隔 5000 毫秒。点按后立即翻一页，再分别于约 5 秒和 10 秒后翻页。运行中可点红色 **停止**，切页或离开应用也会停止。详见[宏编辑与使用示例](docs/使用指南.md#自定义键盘与简单宏)。

## 语言和背景

点首页或控制页顶部的 **设置**，可选跟随系统、简体中文、繁體中文或 English。提供六种纯色背景，也可以用系统选择器导入一张图片。若手机已安装 Google Drive，可点 **Google Drive** 直接在该应用里选图。未缓存的云端文件需要 Drive 联网下载，成功导入后设置页会显示预览，离线也能使用背景。切换纯色会移除应用内的背景副本，原图保留。

## 兼容性与隐私

- **实机范围**　0.12 已在三星 Galaxy A35 上验证键鼠连接和导航按键。用户反馈，升级后华为接收端的返回和主页恢复正常。0.8 已连接和重连实体 iPad，检查了横竖屏触控板布局。0.6 曾连接 Mac。其他机型和具体应用的表现可能不同。详见[验收记录](docs/验收记录.md)。
- **连接方式**　应用自动优先尝试低功耗蓝牙（BLE）。若启动失败或未能同时启用键盘和鼠标，就自动切换到经典蓝牙 [HID Device](https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice)，继续连接所选设备。用户无需选择协议。
- **输入预览**　预览显示本机点过的键帽。组词、候选、转换和最终文字由目标设备处理。输入密码前请点「隐藏」。切出键盘会清空预览。
- **数据与权限**　应用在[清单](AndroidManifest.xml)中只声明蓝牙相关权限。偏好、宏配置和背景图片副本保存在手机上，预览内容不写入文件。应用退到后台会释放连接。

## 从源码构建

使用原生 Java 和 Android SDK 命令行工具。准备 JDK 17、Android SDK Platform 36 和 Build Tools 36.0.0，将 `JAVA_HOME` 和 `ANDROID_HOME` 指向本机安装目录，在仓库根目录运行以下命令。

```sh
export BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
bash test.sh
bash build.sh
```

输出为 `build/PadPilot-Android.apk`。离线测试只需要 JDK 17 和 Bash。首次构建会创建本地测试签名，后续覆盖安装请沿用同一密钥。详见[构建与安装](docs/构建说明.md)。

## 相关项目

[KeysJoy](https://github.com/iFeel-is-a-mouse/KeysJoy) 将触控板放在两半键盘之间。[BTHID](https://github.com/weijia/BTHID) 支持编排键鼠脚本。PadPilot 把拖动和打字分成两个横屏布局，给持握手机的两只拇指留出更大的操作区。更多方案见[同类项目对照](docs/同类项目.md)。

反馈兼容性问题时，请附手机型号、Android 版本、目标设备与系统、PadPilot 页面提示和复现步骤。请遮住设备名称、蓝牙地址和输入内容。
