#!/usr/bin/env bash
# Builds the wallpaper app, the overlay templates it carries and the overlay to preinstall, with the SDK's command line tools.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/35.0.1"
JAR="$SDK/platforms/android-35/android.jar"
JDK="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

rm -rf build && mkdir -p build/gen build/classes build/dex build/assets build/host build/overlay/image/mipmap-mdpi

# The overlay key signs both the preinstalled overlay and every update the app makes, so keep it like test.keystore.
if [ ! -f overlay.key.pem ]; then
  openssl req -x509 -newkey rsa:2048 -nodes -days 10000 -subj "/CN=omodroid wallpaper overlay" -keyout overlay.key.pem -out overlay.cert.pem 2>/dev/null
fi
openssl pkcs8 -topk8 -nocrypt -in overlay.key.pem -outform DER -out build/assets/overlay.pk8
openssl x509 -in overlay.cert.pem -outform DER -out build/assets/overlay.der

cp overlay/placeholder.png build/overlay/image/mipmap-mdpi/bg_1.png
cp overlay/placeholder.png build/overlay/image/mipmap-mdpi/bg_2.png
"$BT/aapt2" compile --dir build/overlay/image -o build/overlay/image.zip
"$BT/aapt2" compile --dir overlay/none -o build/overlay/none.zip
overlay() {
  "$BT/aapt2" link -I "$JAR" --manifest overlay/AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 29 \
    --version-code "$1" --version-name "$1" -o "$2" "$3"
}
# Updates carry a higher version than the preinstalled overlay, so a restart keeps the update.
overlay 2 build/assets/overlay-image.apk build/overlay/image.zip
overlay 2 build/assets/overlay-none.apk build/overlay/none.zip
overlay 1 build/overlay/base.apk build/overlay/none.zip
"$BT/zipalign" -f 4 build/overlay/base.apk build/overlay/base-aligned.apk
"$BT/apksigner" sign --key build/assets/overlay.pk8 --cert overlay.cert.pem --v1-signing-enabled false --v3-signing-enabled false \
  --out build/omodroid-wallpaper-overlay.apk build/overlay/base-aligned.apk

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 29 \
  --version-code 1 --version-name 0.1.0 -A build/assets --java build/gen -o build/unsigned.apk build/res.zip
"$JDK/bin/javac" -source 8 -target 8 -Xlint:-options -bootclasspath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --min-api 29 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f test.keystore ]; then
  "$JDK/bin/keytool" -genkeypair -keystore test.keystore -storepass android -keypass android -alias test \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=omodroid wallpaper test" >/dev/null
fi
"$BT/apksigner" sign --ks test.keystore --ks-pass pass:android --key-pass pass:android --out build/omodroid-wallpaper.apk build/aligned.apk
"$BT/apksigner" verify build/omodroid-wallpaper.apk

# Runs the app's own rewrite and signing here, then has apksigner check what the unit would get.
"$JDK/bin/javac" -d build/host src/dev/omodroid/wallpaper/OverlayApk.java src/dev/omodroid/wallpaper/V2Signer.java tools/SignCheck.java
"$JDK/bin/java" -cp build/host dev.omodroid.wallpaper.SignCheck build/assets/overlay-image.apk "${CHECK_PICTURE:-overlay/placeholder.png}" \
  build/assets/overlay.pk8 build/assets/overlay.der build/check-overlay.apk
"$BT/apksigner" verify --print-certs build/check-overlay.apk | grep -q "omodroid wallpaper overlay"
"$BT/apksigner" verify --print-certs build/omodroid-wallpaper-overlay.apk | grep -q "omodroid wallpaper overlay"
echo "built build/omodroid-wallpaper.apk and build/omodroid-wallpaper-overlay.apk"
