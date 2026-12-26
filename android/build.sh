#!/usr/bin/env bash
# 不用 Gradle，直接用 Android SDK 的工具打包。用法：build.sh 版本號 輸出檔
set -euo pipefail
cd "$(dirname "$0")"; CODE=${1:-1}; OUT=$(realpath -m "${2:-out/kuri-weather.apk}"); W=out/work
BT="$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | grep -E '^[0-9.]+$' | sort -V | tail -1)"; JAR="$ANDROID_HOME/platforms/android-35/android.jar"
rm -rf out; mkdir -p $W/assets/web $W/gen $W/cls $W/dex; cp ../web/* $W/assets/web/
"$BT/aapt2" compile --dir res -o $W/res.zip
"$BT/aapt2" link -o $W/base.apk -I "$JAR" --manifest AndroidManifest.xml -A $W/assets --java $W/gen --min-sdk-version 26 --target-sdk-version 34 --version-code "$CODE" --version-name "1.$CODE" --auto-add-overlay $W/res.zip
javac -encoding UTF-8 -nowarn -source 11 -target 11 -cp "$JAR" -d $W/cls $(find java $W/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$JAR" --output $W/dex $(find $W/cls -name '*.class')
(cd $W/dex && zip -q ../base.apk classes.dex)
"$BT/zipalign" -f -P 16 4 $W/base.apk $W/aligned.apk
if [ -n "${KURI_KEY:-}" ]; then
  echo "$KURI_KEY" | base64 -d > $W/key.p12; "$BT/apksigner" sign --ks $W/key.p12 --ks-pass pass:kuriweather --out "$OUT" $W/aligned.apk; rm $W/key.p12
else
  keytool -genkeypair -keystore $W/test.p12 -storepass kuriweather -alias test -keyalg RSA -validity 30 -dname CN=test 2>/dev/null; "$BT/apksigner" sign --ks $W/test.p12 --ks-pass pass:kuriweather --out "$OUT" $W/aligned.apk
fi
"$BT/apksigner" verify --print-certs "$OUT" | head -2; ls -la "$OUT"
