# 2026-12-20: overlay feasibility

Can an app of our own draw over the stock screen, open other apps and list the apps installed on the unit? This run looked at the overlay permission, the car's driving restrictions and how the Chery launcher builds its grid. The findings are summed up in [head-unit.md](../head-unit.md).

## Setup

Same as the [read-only ADB survey](2026-12-20-read-only-adb-survey.md): ADB over TCP through an iPhone hotspot. The car was parked.

## Changes made on the unit

None. Every command read state, and the launcher APK was copied to the host with `adb pull`.

## What was run

### Features and shell rights

```sh
adb shell pm list features
adb shell dumpsys package com.android.shell | grep 'granted=true'
```

The unit reports `android.hardware.type.automotive`, so it runs Android Automotive. The shell holds `MANAGE_APP_OPS_MODES`, `UPDATE_APP_OPS_STATS`, `START_ACTIVITIES_FROM_BACKGROUND` and `MANAGE_ACTIVITY_STACKS`.

### Overlay permission

```sh
adb shell cmd package query-activities --brief -a android.settings.action.MANAGE_OVERLAY_PERMISSION
adb shell cmd package query-activities --brief -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:org.mozilla.firefox
adb shell appops get <package> SYSTEM_ALERT_WINDOW
adb shell dumpsys window windows | grep -B3 'ty=APPLICATION_OVERLAY'
```

Neither settings screen exists, so the owner cannot grant the overlay permission from the screen. One overlay window was on screen, owned by `vendor.yfvet.projection.androidauto`. The Chery launcher, Chery Media and both Android Auto packages have used the overlay app op before.

### Driving restrictions

```sh
adb shell dumpsys car_service
```

Read from the CarDrivingStateService, CarUxRestrictionsManagerService, CarPackageManagerService and vehicle HAL sections. The driving state was parked (`0`), activity blocking is on, the baseline configuration asks for distraction optimization while moving, and the HAL exposes speed, gear, parking brake and ignition.

### How the launcher fills its grid

```sh
adb pull /system/priv-app/launcher/launcher.apk
aapt2 dump xmltree --file AndroidManifest.xml launcher.apk
```

The manifest declares `android.uid.system`, one activity (`MAIN` with `HOME`, `LAUNCHER`, `DEFAULT` and `MONKEY`), `LauncherService` and a lifecycle provider. The APK was then decompiled locally with jadx to see where the grid comes from. The decompiled code stays out of this repo. The launcher's own classes never query installed apps: every tile starts a named package, and a few entries follow the car's configuration.

## Next

- Build a small test app with an overlay button and a list of installed apps, install it with `adb install`, grant the overlay op with `appops`, and check that it survives a reboot. This changes state on the unit and needs the owner's go-ahead first.
- Check whether its `distractionOptimized` flag is honoured while the car moves.
