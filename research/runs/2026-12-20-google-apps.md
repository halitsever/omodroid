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

## After the restart

- The unit was back in about 30 seconds. Android lists the Play Store as a system app from `/system/app/Phonesky` with its v1 signature.
- Play services runs (`com.google.android.gms.persistent`) and has not crashed.
- The Play Store crashes as it starts: `SecurityException: You either need MANAGE_USERS or CREATE_USERS permission to: query users`. `MANAGE_USERS` is `signature|privileged`, so only an app under `/system/priv-app` can hold it.

## Moving it to priv-app

The unit has `ro.control_privapp_permissions=enforce`: a privileged app that asks for a privileged permission the platform defines, without an allowlist entry, stops the boot. Android 10 checks only permissions whose source package is `android`; the car service's and the Google apps' own permissions are not checked. A script compared each app's requested permissions with `dumpsys package permissions` from the unit and with OpenGApps' `privapp-permissions-google.xml`:

| App                | Privileged platform permissions asked for | Missing from the allowlist |
| ------------------ | ----------------------------------------- | -------------------------- |
| Play Store         | 29                                        | 0                          |
| Play services      | 57                                        | 0                          |
| Services Framework | 19                                        | 0                          |

## In priv-app

With the owner at the parked car, the user installs of Play services and Services Framework were removed and all three apps went under `/system/priv-app`, with the allowlist, OpenGApps' default permissions and sysconfig files (not the Pixel feature file), and `com.google.android.maps.jar` with its permissions file:

```sh
adb shell pm uninstall com.google.android.gms
adb shell pm uninstall com.google.android.gsf
adb shell mount -o rw,remount /
adb shell mv /system/app/Phonesky /system/priv-app/Phonesky
# Play Store's arm64 libraries into priv-app/Phonesky/lib/arm64: a system app's libraries are not extracted
adb push PrebuiltGmsCore.apk /system/priv-app/PrebuiltGmsCore/
adb push GoogleServicesFramework.apk /system/priv-app/GoogleServicesFramework/
# then the etc and framework files, chmod 755/644, chcon u:object_r:system_file:s0, read-only again
```

The MD5 of each APK matched. The unit booted normally in about 20 seconds, with all three apps privileged and no Google crashes.

The Play Store then opens to "This version of the app is not compatible with your device". It refuses devices with `android.hardware.type.automotive`, and Google Play offers such devices only apps built for Android Automotive. Removing the feature is not an option: `Car.createCar` returns null without it, which would break the Chery apps. At the owner's request the Play Store was disabled and `/system/priv-app/Phonesky` deleted. Processes still held the deleted APK open, so `/` could not go back to read-only until the next restart, which mounts it read-only again.

## Aurora Store

Apps come from Aurora Store instead, an open source Google Play client:

- 4.8.6 from the project's GitLab release, 10,003,920 bytes, SHA-256 `2d8af441…7e75045`.
- Signer CN=Rahul Patel, certificate SHA-256 `4c626157…41aa280f`, which matches the fingerprint in the project's README.
- `adb install`, then `appops set com.aurora.store REQUEST_INSTALL_PACKAGES allow`. Each install shows Android's own confirmation.

## Installing YouTube with Aurora

- With Aurora's own device profile, which reports the automotive feature, YouTube's page showed version 0 and "no version of this app for this device".
- With the Google Pixel Tablet profile (Android 13), Aurora downloaded YouTube 21.50.522 as a base APK and three splits (arm64, Turkish, xhdpi). Android's installer stopped with "Parse error when parsing manifest": the base declares `minSdkVersion` 32.
- With the Xiaomi Mi A1 profile (Android 10) and a new anonymous login, Aurora downloaded the same version code with a different base (69.8 MB, xxhdpi split) that declares `minSdkVersion` 29. The installer still stopped with the same message. The log lines before it were not read before the connection dropped.
- Aurora draws its phone layout at the unit's 160 dpi, so its text and buttons look much smaller than the launcher's. It has no size setting.

## Not tested yet

- Why the Android 10 build of YouTube fails to parse. Next: pull the four APKs from Aurora's cache and run `adb install-multiple`, which reports the package manager's own error.
- Whether Google Maps and YouTube for phones run on the unit.
