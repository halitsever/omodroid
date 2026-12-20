#!/usr/bin/env bash
# Installs the omodroid apps on an Omoda 5 (2023) head unit over ADB. Usage: ./install.sh [unit IP address]
set -euo pipefail
cd "$(dirname "$0")"

TRAY=dev.omodroid.overlay
WALLPAPER=dev.omodroid.wallpaper
LAYER=dev.omodroid.wallpaper.launcher
LAYER_DIR=/vendor/overlay/OmodroidWallpaper

say() { printf '\n== %s\n' "$1"; }
die() { printf '\nError: %s\n' "$1" >&2; exit 1; }
yes_no() {
  local answer
  read -r -p "$1 [Y/n] " answer || true
  [[ ! "$answer" =~ ^[Nn] ]]
}

ADB=$(command -v adb || true)
if [ -z "$ADB" ] && [ -x platform-tools/adb ]; then ADB=platform-tools/adb; fi
[ -n "$ADB" ] || die "adb was not found. Download Android SDK Platform-Tools from https://developer.android.com/tools/releases/platform-tools, unzip it next to this script and run it again."

HOST=${1:-}
if [ -z "$HOST" ]; then
  echo "Connect the head unit and this computer to the same Wi-Fi, for example your phone's hotspot."
  echo "On an iPhone hotspot its address starts with 172.20.10."
  read -r -p "Head unit IP address: " HOST
fi
[ -n "$HOST" ] || die "No address given."
[[ "$HOST" == *:* ]] || HOST="$HOST:5555"

adb_unit() { "$ADB" -s "$HOST" "$@"; }
unit() { "$ADB" -s "$HOST" shell "$@" | tr -d '\r'; }

connect() {
  local i
  for i in $(seq 1 "${1:-1}"); do
    "$ADB" connect "$HOST" >/dev/null 2>&1 || true
    if [ "$(adb_unit get-state 2>/dev/null || true)" = device ]; then return 0; fi
    sleep 3
  done
  return 1
}

wait_for_boot() {
  echo "Waiting for the unit to start again. This takes about a minute."
  sleep 20
  local i
  for i in $(seq 1 60); do
    if connect 1 && [ "$(unit getprop sys.boot_completed 2>/dev/null || true)" = 1 ]; then return 0; fi
    sleep 3
  done
  die "The unit did not come back within four minutes. Once it is up, run this script again to finish."
}

say "Connecting to $HOST"
connect 3 || die "Could not reach $HOST over ADB. Check that the unit is on and on the same Wi-Fi, and the address."
if [ "$(unit getprop ro.build.version.sdk)" != 29 ] || [ -z "$(unit pm path com.chery.launcher 2>/dev/null || true)" ]; then
  echo "This does not look like the Omoda 5 (2023) head unit: Android 10 with the Chery launcher."
  yes_no "Install anyway?" || exit 1
fi

if yes_no "Install the app tray, a floating button that shows the apps you installed?"; then
  say "Installing the app tray"
  adb_unit install -r apks/omodroid-overlay.apk
  unit appops set "$TRAY" GET_USAGE_STATS allow
  unit appops set "$TRAY" SYSTEM_ALERT_WINDOW allow
  unit am start -n "$TRAY/.AppsActivity" >/dev/null
fi

setup_layer() {
  say "Setting up the wallpaper layer"
  adb_unit root >/dev/null 2>&1 || true
  sleep 3
  connect 10 || die "The unit did not come back after adb root."
  [ "$(unit id -u)" = 0 ] || die "adb root did not give root on this unit, so the wallpaper layer cannot be set up."
  unit mount -o rw,remount /vendor 2>/dev/null || unit mount -o rw,remount / || die "The vendor partition could not be made writable."
  local label
  label=$(unit ls -Zd /vendor/overlay | awk '{print $1}')
  unit mkdir -p "$LAYER_DIR"
  adb_unit push apks/omodroid-wallpaper-overlay.apk "$LAYER_DIR/OmodroidWallpaper.apk"
  unit chmod 755 "$LAYER_DIR"
  unit chmod 644 "$LAYER_DIR/OmodroidWallpaper.apk"
  [ -z "$label" ] || unit chcon -R "$label" "$LAYER_DIR"
  unit sync
  unit mount -o ro,remount /vendor 2>/dev/null || unit mount -o ro,remount / 2>/dev/null || true
  say "Restarting the unit"
  adb_unit reboot
  wait_for_boot
}

if yes_no "Install the wallpaper app, which sets a picture of yours as the home screen background?"; then
  say "Installing the wallpaper app"
  adb_unit install -r apks/omodroid-wallpaper.apk
  unit appops set "$WALLPAPER" REQUEST_INSTALL_PACKAGES allow
  if [ -z "$(unit pm path "$LAYER" 2>/dev/null || true)" ]; then
    echo "The wallpaper app needs a layer in the unit's vendor partition. Setting it up needs root over ADB, writes one file there and restarts the unit."
    echo "This step is experimental. Do it only with the car parked."
    if yes_no "Set up the wallpaper layer now?"; then setup_layer; else echo "Skipped. Run this script again to set it up later."; fi
  fi
  if [ -n "$(unit pm path "$LAYER" 2>/dev/null || true)" ]; then
    unit cmd overlay enable "$LAYER"
    unit cmd overlay set-priority "$LAYER" highest
  fi
fi

say "Done"
echo "Open the apps from the unit's app list. To remove them, see the install guide."
