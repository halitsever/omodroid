#!/usr/bin/env bash
# Builds the apps that can be shared and zips them with the installers into dist/omodroid-apps.zip.
set -euo pipefail
cd "$(dirname "$0")"

# The exhaust app stays out: its recordings may not be shared.
bash overlay/build.sh
bash wallpaper/build.sh

rm -rf dist && mkdir -p dist/omodroid-apps/apks
cp overlay/build/omodroid-overlay.apk wallpaper/build/omodroid-wallpaper.apk wallpaper/build/omodroid-wallpaper-overlay.apk dist/omodroid-apps/apks/
cp install/README.txt install/install.sh install/install.ps1 install/install.cmd dist/omodroid-apps/
chmod +x dist/omodroid-apps/install.sh
(cd dist && zip -qrX omodroid-apps.zip omodroid-apps)
echo "built dist/omodroid-apps.zip"
shasum -a 256 dist/omodroid-apps.zip
