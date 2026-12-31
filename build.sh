#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${PAD_SDK:-$PWD/../.pad-sdk}"
export JAVA_HOME="${JAVA_HOME:-$sdk/jdk/Contents/Home}"
export PATH="$JAVA_HOME/bin:$PATH"
bt="${BUILD_TOOLS:-$sdk/android-16}"
platform="${ANDROID_JAR:-$sdk/android-36/android.jar}"
[[ -r "$platform" && -x "$bt/d8" ]] || { echo 'Set JAVA_HOME, ANDROID_JAR, BUILD_TOOLS (see README)'; exit 1; }
mkdir -p build
out="$(mktemp -d "$PWD/build/compile.XXXXXXXX")"
mkdir -p "$out"/{classes,gen,dex}
"$bt/aapt2" compile --dir res -o "$out/res.zip"
"$bt/aapt2" link --manifest AndroidManifest.xml -I "$platform" --java "$out/gen" -o "$out/base.apk" "$out/res.zip"
find src "$out/gen" -name '*.java' -print > "$out/sources"
javac -encoding UTF-8 --release 8 -classpath "$platform" -d "$out/classes" @"$out/sources"
jar cf "$out/app.jar" -C "$out/classes" .
"$bt/d8" --min-api 28 --lib "$platform" --output "$out/dex" "$out/app.jar"
(cd "$out/dex"; zip -q -0 ../base.apk classes.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
sign="${PAD_SIGNING_DIR:-$PWD/.signing}"
(
 umask 077
 mkdir -p "$sign"
 if [[ ! -f "$sign/key.p12" ]]; then
    openssl rand -hex 24 > "$sign/key.pass"
    keytool -genkeypair -keystore "$sign/key.p12" -storepass:file "$sign/key.pass" -storetype PKCS12 -alias pilot -keyalg RSA -keysize 3072 -validity 3650 -dname "CN=PadPilot Local Test"
 fi
)
"$bt/apksigner" sign --ks "$sign/key.p12" --ks-pass "file:$sign/key.pass" --out "$out/signed.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose "$out/signed.apk"
"$bt/zipalign" -c 4 "$out/signed.apk"
cp "$out/signed.apk" build/PadPilot-Android.apk
shasum -a 256 build/PadPilot-Android.apk
