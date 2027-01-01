<p align="center">
  <img src="res/drawable-nodpi/padpilot.png" width="84" alt="PadPilot">
</p>

<h1 align="center">PadPilot for Android</h1>

<p align="center">
  <a href="https://github.com/bunnyf/PadPilot-Android/releases/latest/download/PadPilot-Android.apk"><strong>Download APK</strong></a> · Android 9+ · <a href="LICENSE">MIT License</a>
</p>

<p align="center">
  Turn an Android phone into a Bluetooth keyboard and trackpad for your iPad.<br>
  <a href="README.md">简体中文</a> · <a href="README.ja.md">日本語</a> · <a href="README.th.md">ภาษาไทย</a> · <a href="#pair-your-ipad">Pair your iPad</a> · <a href="#build-from-source">Build from source</a>
</p>

Leave your iPad on its stand with the app in full screen. Hold the phone sideways, press the left mouse button with one thumb and drag with the other. Switch to the split keyboard to type, or put your favorite shortcuts on a 12-key panel.

PadPilot sends standard Bluetooth HID input straight to the paired device. **You can use it without a computer, network, account, USB cable or companion app on the iPad.**

![Split keyboard with shortcuts and cursor keys between the two halves.](docs/images/keyboard-abc.png)

**Keyboard only. PadPilot has no built-in input method editor (IME).** Set the input source on the receiving device. Changing the keycaps on the phone leaves that device’s language unchanged.

## Pair your iPad

Open **Settings** (设置) on the connection screen or the control panel to choose English, Simplified Chinese, Traditional Chinese or the system default.

1. Install `PadPilot-Android.apk` on an Android 9+ phone with Bluetooth peripheral support. You can [build the APK locally](#build-from-source).
2. Enable Bluetooth on both devices. For a paired device, tap **Connect** next to its name on the home screen. For first-time pairing, tap **Start keyboard & mouse**. Allow access to nearby devices if prompted and keep PadPilot in the foreground.
3. On your iPad, open **Settings → Bluetooth**, choose the phone and confirm pairing. If the phone is missing, tap **Make discoverable · 120 s** when it appears and follow the system prompt.
4. Open Notes on the iPad. Check that you can move the pointer, click and type before returning to your full-screen app.

## Controls

| Tab | How to use it |
| --- | --- |
| 触控板 · Trackpad | Tap to click. Hold the left button with one thumb and move the other, or long-press the pad to drag. Tap **Lock** to keep dragging across lifts and **Release** to drop. Scroll with two fingers or one thumb on the side strip. **Fine** reduces sensitivity and **Swap** swaps sides in landscape. |
| 键盘 · Keyboard | Type with a split layout in landscape. Both sides have a space bar. Use the Win key, macOS and Windows input source shortcuts, or ⌘ H and ⌘ Tab. |
| 手机遥控 · Remote | Move the pointer over a list. Tap Scroll up or Scroll down, or select Scroll and slide one finger. Select Swipe for a mouse drag. The bottom row has Android Back, Home and Recents. If Back or Home has no effect, press and hold it to choose another shortcut. |
| 自定义 · Custom keys | Tap an empty slot to add a key, chord, gesture or macro. Long-press a key to edit, swap or clear it. All 12 slots persist locally across rotations and restarts. |

All tabs control the device named at the top. To control another phone, pair with that phone first. The heart button sends two clicks at the pointer. The receiving app decides whether a double click counts as a like. PadPilot cannot read the remote screen or send native multi-touch gestures.

## Japanese and Thai keyboards

<p align="center">
  <a href="docs/images/keyboard-ja.png"><img src="docs/images/keyboard-ja.png" width="49%" alt="日本語 · ありがとう"></a>
  <a href="docs/images/keyboard-th.png"><img src="docs/images/keyboard-th.png" width="49%" alt="ไทย · สวัสดี"></a>
</p>

Open **Keys** and select **ABC**, **日本語** or **ไทย** near the preview. The app remembers your layout and splits the keys for two thumbs in landscape.

- **日本語** uses the receiving device’s Japanese Romaji input source in Hiragana mode. Tapping か and な sends `ka` and `na`. Tap **が・ゃ** for voiced kana, small kana and digits. **あ・か** returns to the main layer. **空白** sends Space and **確定 ↵** sends Enter. The receiving IME handles conversion and confirmation.
- **ไทย** uses the Thai Kedmanee (เกษมณี) hardware layout. Tap ไ, ท and ย to try typing ไทย. Tap **⇧** for one shifted key. The dotted circles on combining marks are visual guides only.

On iPad, add the language under **Settings → General → Keyboard → Keyboards → Add New Keyboard**. The **iPad / Mac** shortcut sends Control + Space. **Win 🌐** sends Win + Space. If you see Latin letters, check the active input source and hardware layout on the receiver. The phone previews tapped keys, while conversion and the final text stay on the receiver. See [iPad keyboard settings](https://support.apple.com/guide/ipad/ipad1aa5a19a/ipados), [Romaji mappings](https://support.apple.com/guide/japanese-input-method/jpim10277/mac) and [Thai Kedmanee](https://learn.microsoft.com/en-us/globalization/keyboards/kbdth0).

## Macros and backgrounds

In **Custom**, tap an empty slot or hold a button to edit it. Use **Add step** to choose a key, chord or gesture, then tap **Done**. Add up to 12 steps, reorder them with the arrows and choose 1–99 cycles. The delay of 50–60,000 ms starts after each action and applies between cycles too. Save, then tap the button to run it.

For example, set Right Arrow to three cycles with a 5,000 ms delay. It sends once immediately, then twice more at five-second intervals. Tap **Stop** to cancel. Switching tabs, rotating the layout, losing focus or disconnecting also cancels the run.

**Settings** offers six background colors and a system image picker. Tap **Google Drive** to pick an image directly in the Drive app when available. Drive needs a connection for files that are not cached. Settings shows a preview after import, and the saved background works offline. Choosing a color removes that copy and leaves the original intact. Opening the picker can interrupt Bluetooth, so consider choosing a background before pairing.

## Compatibility and privacy

- Version 0.12 was tested on a Samsung Galaxy A35 for keyboard and mouse connectivity and navigation key handling. A user reported that Back and Home worked again on a Huawei phone after the update. Version 0.8 reconnected to a physical iPad over classic Bluetooth and was checked in both orientations. Version 0.6 connected to a Mac. Results may vary by device and app.
- PadPilot tries Bluetooth LE first. If startup fails or the receiver does not enable both keyboard and mouse input in time, it automatically switches to the classic Bluetooth [HID Device profile](https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice) and keeps the selected target.
- The [manifest](AndroidManifest.xml) requests only Bluetooth permissions. Preferences and key assignments stay on the phone. The preview shows local key presses and is never saved to disk. Tap **Hide** to clear and hide it before entering a password. Leaving the keyboard clears the preview. Moving the app to the background releases the connection.

## Build from source

The scripts use Bash, JDK 17, Android SDK Platform 36, Build Tools 36.0.0, `zip`, `openssl` and `shasum`. Set `JAVA_HOME` and `ANDROID_HOME` to your JDK and Android SDK directories. From the repository root, run the following commands.

```sh
export BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
bash test.sh
bash build.sh
```

The JVM tests need only Bash and JDK 17. The build produces `build/PadPilot-Android.apk`. With one authorized phone connected, install it with `"$ANDROID_HOME/platform-tools/adb" install -r build/PadPilot-Android.apk`.

The first build creates a local test signing key under `.signing/`. Keep the key and password private and reuse the same key for upgrades. Set `PAD_SIGNING_DIR` before building to store them outside the repository.

## Related projects

[KeysJoy](https://github.com/iFeel-is-a-mouse/KeysJoy) places a trackpad between two keyboard halves. [BTHID](https://github.com/weijia/BTHID) supports scripted keyboard and mouse actions. The [comparison in Chinese](docs/同类项目.md) covers seven Android Bluetooth input tools.

When reporting a problem, include the phone model, both OS versions, on-screen status and steps to reproduce it. Remove device names, Bluetooth addresses and typed text from any screenshots.
