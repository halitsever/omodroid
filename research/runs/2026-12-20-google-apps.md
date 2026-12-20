# 2026-12-20: Google apps

The owner asked for Google apps from OpenGApps, to use Google Maps, and then chose to put the Play Store into the system partition. An earlier read-only look is in [performance and Google Play](2026-12-20-performance-and-play-store.md).

## The package

```sh
# open_gapps-arm64-10.0-pico-20220503.zip from the project's SourceForge files, 150 MB
md5 -q open_gapps-arm64-10.0-pico-20220503.zip    # matched the published .md5
tar -xf Core/gsfcore-all.tar.lz                    # and gmscore-arm64, vending-arm64
apksigner verify --print-certs <apk>
```

- 20220503 is the project's last build. It holds Play services 22.09.20, Google Services Framework for Android 10 and Play Store 30.3.21.
- Services Framework and Play services verify, signed by Google (certificate SHA-256 `f0fd6c5b…60db83`).
- The Play Store's v1 signature is from the same certificate, but its v1 manifest says the APK also had v2 and v3 signatures, and those blocks are gone. Android 10 treats that as a stripped signature and refuses a normal install.

## Changes made on the unit

```sh
adb install GoogleServicesFramework.apk    # com.google.android.gsf
adb install PrebuiltGmsCore.apk            # com.google.android.gms 22.09.20, 144 MB
```

Both went in as normal apps, without privileged permissions. Afterwards Chery's package parser logged that Play services declares a home activity, but `HOME` still resolves only to the Chery launcher.

The Play Store went into the system partition as a plain system app. Under `/system/app` it gets no privileged permissions, so the privileged permission allowlist, which the unit enforces and which stops the boot when a privileged app lacks an entry, does not apply:

```sh
adb root                                   # the build is userdebug; adbd was already root
adb shell mount -o rw,remount /            # system is a plain ext4 partition, no dm-verity
adb shell mkdir -p /system/app/Phonesky
adb push Phonesky.apk /system/app/Phonesky/
adb shell chmod 644 /system/app/Phonesky/Phonesky.apk
adb shell chcon -R u:object_r:system_file:s0 /system/app/Phonesky
adb shell mount -o ro,remount /
```

The copy's MD5 matched. System has 387 MB free after it. Android scans `/system/app` only while booting, so the Play Store appears after a restart.

To undo: remount, `rm -r /system/app/Phonesky`, restart, then `adb uninstall com.google.android.gms` and `com.google.android.gsf`.

## Not tested yet

- Whether Android accepts the Play Store from the system partition after a restart.
- Whether Play services runs on this unit. No Google process had started by the end of the run.
- Signing in. The unit is not Google certified, so the account sign-in may need the device registered on Google's uncertified device page first.
- Which catalogue the Play Store shows on a device that reports `android.hardware.type.automotive`, and whether Google Maps for phones runs.
