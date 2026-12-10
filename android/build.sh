#!/usr/bin/env bash
# Build the Kana Quiz APK from source.
#
# Requires (Termux): openjdk (java/javac/keytool), and the packages aapt2, aapt
# (bundles zipalign) and apksigner. It also needs the Android SDK build-tools
# (for d8) and an android-34 platform android.jar.
#
# Env overrides:
#   ANDROID_HOME  default $HOME/android-sdk
#   APP_HTML      default ../app/index.html
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
# NOTE: use d8 from build-tools 35. 34's R8 throws an NPE on our inner classes.
D8="$ANDROID_HOME/build-tools/35.0.0/d8"
PLATFORM="$ANDROID_HOME/platforms/android-34/android.jar"
APP_HTML="${APP_HTML:-../app/index.html}"
OUT="kana.apk"

echo "==> 1/4 Compile MainActivity.java -> classes.dex"
rm -rf build && mkdir -p build/classes
javac -source 8 -target 8 -classpath "$PLATFORM" -d build/classes \
  src/com/example/kana/MainActivity.java
"$D8" --release --min-api 21 --lib "$PLATFORM" \
  --output build $(find build/classes -name '*.class')

echo "==> 2/4 Build resources.arsc + binary manifest with aapt2"
if [ -f res/mipmap/ic_launcher.png ]; then
  aapt2 compile --dir res -o build/res.flata
  RESARG=build/res.flata
else
  RESARG=""
fi
aapt2 link -o build/base.apk \
  --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code 1 --version-name "1.0" \
  -I "$PLATFORM" $RESARG

echo "==> 3/4 Add classes.dex + assets, zipalign"
mkdir -p build/assets
cp "$APP_HTML" build/assets/index.html
( cd build && cp base.apk full.apk && zip -q -u full.apk classes.dex assets/index.html )
zipalign -f 4 build/full.apk build/aligned.apk

echo "==> 4/4 Sign APK"
keytool -genkeypair -keystore kana.keystore -alias kana \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass kanapass -storetype PKCS12 -noprompt \
  -dname "CN=KanaQuiz,O=Kana,C=IN" 2>/dev/null || true
apksigner sign --ks kana.keystore --ks-pass pass:kanapass \
  --key-pass pass:kanapass --out "$OUT" build/aligned.apk
apksigner verify "$OUT" && echo "SIGNED & VERIFIED -> $(pwd)/$OUT"
