# 2026-12-20: read-only ADB survey

First look at the head unit: manufacturer, software version, current launcher, screen size, installed packages and what the ADB shell may do. The findings are summed up in [head-unit.md](../head-unit.md).

## Setup

- Head unit: Omoda 5 (2023), Android 10, ADB model string `x9 for arm64`.
- Host: a Mac with Android platform-tools 35.0.2 (`adb` 1.0.41).
- Link: the head unit and the Mac on the same iPhone hotspot (`172.20.10.x`), ADB over TCP on port 5555.

## Changes made on the unit

None. Every command read state. Nothing was installed, started, stopped, enabled, disabled or written, and neither `adb root` nor `su` was run.

## What was run

Device-specific values (serial numbers, IDs, MAC and IP addresses, names) were read only to check that they stay out of these notes, and are not shown here.

### Connection

```sh
adb devices -l
```

The unit answered as `product:chery_t19c model:x9_for_arm64 device:chery_t19c`.

### Manufacturer and software version

```sh
adb shell getprop ro.product.manufacturer   # and the other ro.product.*, ro.build.* and ro.board.* keys
adb shell getprop | grep -iE 'version|chery|yfve|region'
```

Results are in [Platform](../head-unit.md#platform) and [Software](../head-unit.md#software).

### Launcher and screen

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity'
adb shell wm size
adb shell wm density
adb shell dumpsys display | grep 'DisplayDeviceInfo{'
```

One HOME candidate, `com.chery.launcher/.view.activity.MainActivity`. At the time of the run the Chery Settings app was in front. One display, 1920 x 720 at 160 dpi.

### Screenshot

```sh
adb exec-out screencap -p > screen.png
```

`exec-out` streams the PNG to the host, so nothing is written on the unit. The screen showed the first page of the launcher's app grid, described in [Launcher](../head-unit.md#launcher). The image stays out of the repo, since a screenshot can show names, numbers or places.

### Installed packages

```sh
adb shell pm list packages -f     # all, with APK paths
adb shell pm list packages -s     # system
adb shell pm list packages -3     # third party
adb shell pm list packages -d     # disabled
adb shell dumpsys package <package> | grep -E 'versionName=|versionCode='
adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
```

84 packages, 83 of them system, one third-party (Firefox), none disabled. The grouped list is in [Installed packages](../head-unit.md#installed-packages).

### Shell access

```sh
adb shell id
adb shell getenforce
adb shell getprop ro.debuggable    # and ro.secure, ro.adb.secure, ro.boot.verifiedbootstate, sys.usb.config, ro.crypto.state
adb shell 'ls -lZ /system/xbin/su'
adb shell ps -A -o USER,PID,LABEL,NAME | grep adbd
adb shell pm list users
adb shell dumpsys device_policy
adb shell dumpsys user | grep -A8 Restrictions
adb shell dumpsys package com.android.shell | grep 'granted=true'
adb shell settings get secure install_non_market_apps
adb shell settings get global package_verifier_enable
```

`adbd` runs as `shell`, not as root. The rest is in [ADB and shell access](../head-unit.md#adb-and-shell-access).

## Next

- Check whether a third-party launcher can be set as home and keep the role across a reboot. This changes state on the unit, so it needs the owner's go-ahead first.
- Pull the Chery launcher APK and read its manifest to see how it registers and what it depends on.
