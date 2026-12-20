#!/usr/bin/env bash
# Builds and signs the APK with the SDK's command line tools, no Gradle needed.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/35.0.1"
JAR="$SDK/platforms/android-35/android.jar"
JDK="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

rm -rf build && mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 29 \
  --version-code 13 --version-name 0.8.1 --java build/gen -o build/unsigned.apk build/res.zip
"$JDK/bin/javac" -source 8 -target 8 -Xlint:-options -bootclasspath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --min-api 29 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f test.keystore ]; then
  "$JDK/bin/keytool" -genkeypair -keystore test.keystore -storepass android -keypass android -alias test \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=omodroid test" >/dev/null
fi
"$BT/apksigner" sign --ks test.keystore --ks-pass pass:android --key-pass pass:android --out build/omodroid-overlay.apk build/aligned.apk
"$BT/apksigner" verify build/omodroid-overlay.apk
echo "built build/omodroid-overlay.apk"
