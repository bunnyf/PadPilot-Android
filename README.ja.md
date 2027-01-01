<p align="center">
  <img src="res/drawable-nodpi/padpilot.png" width="84" alt="PadPilot">
</p>

<h1 align="center">PadPilot for Android</h1>

<p align="center">
  <a href="https://github.com/bunnyf/PadPilot-Android/releases/latest/download/PadPilot-Android.apk"><strong>APK をダウンロード</strong></a> · Android 9+ · <a href="LICENSE">MIT ライセンス</a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="README.en.md">English</a> · 日本語 · <a href="README.th.md">ภาษาไทย</a>
</p>

Android スマートフォンを Bluetooth キーボードとトラックパッドとして使い、iPad を直接操作できます。横向きに持てば、両手の親指で入力できます。iPad 側にアプリをインストールする必要はありません。接続後はパソコンや USB ケーブル、ネット接続がなくても使えます。

**PadPilot はキー操作を送信するアプリです。日本語入力システム（IME）は内蔵していません。** かな漢字変換や候補の選択には接続先の IME を使います。スマートフォンで「日本語」を選んでも、iPad の入力ソースは切り替わりません。

## iPad に接続する

1. Bluetooth 周辺機器として動作できる Android 9 以降のスマートフォンに `PadPilot-Android.apk` をインストールし、両方の端末で Bluetooth をオンにします。
2. ペアリング済みの場合は、ホーム画面で接続先の名前をタップします。初めての場合は **Start keyboard & mouse** をタップし、付近のデバイスへのアクセスを許可します。
3. iPad の「設定」→「Bluetooth」でスマートフォンの名前を選びます。表示されない場合は、PadPilot に **Make discoverable · 120 s** が表示されたらタップし、ペアリングを確認します。接続方式は自動で選ばれます。
4. 操作中は PadPilot を前面に表示してください。画面上部の接続先を確認してから入力します。

## 日本語キーボード

![横向きの日本語キーボード。プレビューに「ありがとう」と表示されています。](docs/images/keyboard-ja.png)

1. iPad の「設定」→「一般」→「キーボード」→「キーボード」→「新しいキーボードを追加」で「日本語」を追加し、**ローマ字入力**を選びます。
2. iPad の「メモ」で入力欄を開き、日本語のひらがな入力に切り替えます。PadPilot の **iPad / Mac** キーは Control ＋ スペースを送信します。
3. スマートフォンで **Keys → 日本語** をタップします。例えば「か」は `k` と `a`、「し」は `s`、`h`、`i` の順に送信されます。アルファベットがそのまま表示される場合は、接続先の入力ソースを確認してください。
4. **が・ゃ** で濁音、半濁音、小さいかな、数字に切り替え、**あ・か** で戻ります。「ありがとう」を入力するには「あ」「り」→ **が・ゃ** →「が」→ **あ・か** →「と」「う」の順にタップします。

**空白** はスペースキー、**確定 ↵** は Enter キーです。変換中は接続先の IME で候補を選んで確定できます。入力を確定した後に Enter を押すと、アプリによっては改行や送信になります。

参考資料は [iPad のキーボード設定](https://support.apple.com/ja-jp/guide/ipad/ipad1aa5a19a/ipados)と [Apple のローマ字・かな対応表](https://support.apple.com/ja-jp/guide/japanese-input-method/jpim10277/mac)です。

## タイ語と英字の配列

**ไทย** はタイ語の Kedmanee（เกษมณี）配列に対応します。接続先でも同じハードウェアキーボード配列を選んでください。**⇧** は次のキーにだけ適用されます。声調記号などの点線の丸は位置を示すための表示です。**ABC** で英字配列に戻ります。最後に選んだ配列はスマートフォンに保存されます。

## 操作とプライバシー

- **Pad** でポインタを移動し、タップでクリックします。長押しでドラッグし、左ボタンを固定すると指を離してもドラッグを続けられます。スクロールには 2 本指か端のスクロール領域を使います。
- **Remote** でポインタをリストの上に移動し、上下のスクロールボタンを押します。「Scroll」では指 1 本でスクロールでき、「Swipe」ではドラッグできます。下段に Android の「戻る」「ホーム」「最近使ったアプリ」があります。「戻る」や「ホーム」が反応しない場合は、そのボタンを長押しして別のショートカットを選んでください。
- **Custom** には 12 個のキーがあります。空き枠をタップするか、登録済みのキーを長押しして編集します。1 件につき最大 12 ステップ、繰り返しは 1～99 回、間隔は 50～60,000 ミリ秒です。**Stop** で中止できます。
- キーのプレビューは手元で押したキーだけを表示します。接続先の変換結果は読み取りません。パスワードを入力する前に **Hide** をタップしてください。配列を切り替えるとプレビューは消去されます。
- **Settings** から背景色や画像を変更できます。表示言語は簡体字中国語、繁体字中国語、英語です。日本語とタイ語はキーボード配列として選べます。

## ビルド

Bash、JDK 17、Android SDK Platform 36、Build Tools 36.0.0、`zip`、`openssl`、`shasum` を用意します。`JAVA_HOME` と `ANDROID_HOME` を設定し、プロジェクトのルートで実行します。

```sh
export BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
bash test.sh
bash build.sh
```

生成されるファイルは `build/PadPilot-Android.apk` です。更新時には初回と同じ署名鍵を使用してください。鍵とパスワードは公開しないでください。
