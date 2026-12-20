# 2026-12-20: performance and Google Play

Two questions from the owner: can Google Play run on the unit, and what makes the screen slow. The findings are summed up in [head-unit.md](../head-unit.md).

## Changes made on the unit

None. Every command read state.

## Google Play

```sh
adb shell pm list packages | grep -iE 'google|gsf|vending|gms|microg'
adb shell cmd package query-activities --brief -a android.settings.MANAGE_UNKNOWN_APP_SOURCES
adb shell cmd package query-activities --brief -a android.content.pm.action.CONFIRM_INSTALL
adb shell getprop ro.control_privapp_permissions
adb shell df -h /system /vendor /data
```

- No Google package is installed: no Play Store, Play services or Google Services Framework.
- Play services and the framework need privileged permissions, and the unit enforces the privileged permission allowlist (`ro.control_privapp_permissions=enforce`). They would have to go into the system partition, which has 433 MB free, through root and a remount.
- The unit reports `android.hardware.type.automotive`, so the Play catalogue it gets would be the one for Android Automotive, not the phone catalogue. Google certifies that build only for carmakers.
- The package installer is there (`com.android.packageinstaller/.InstallStart` answers `CONFIRM_INSTALL`), but the "install unknown apps" screen is a stub from `com.android.car.frameworkpackagestubs`. An app store app needs `REQUEST_INSTALL_PACKAGES` set over ADB, like the overlay op.

## Performance

```sh
adb shell cat /proc/cpuinfo /proc/loadavg /proc/meminfo
adb shell cat /sys/devices/system/cpu/cpu*/cpufreq/{scaling_governor,scaling_cur_freq,cpuinfo_max_freq}
adb shell top -b -n 1 -o %CPU,NAME -s 1
adb shell dumpsys package dexopt
adb shell getprop | grep -E 'pm.dexopt|dalvik.vm'
adb shell settings get global window_animation_scale    # and transition_animation_scale, animator_duration_scale
adb logcat -d -b events,main | grep 'Displayed'
adb shell dumpsys gfxinfo <package>
```

| Item           | Value                                                                                          |
| -------------- | ---------------------------------------------------------------------------------------------- |
| CPU            | 4 x Cortex-A55 (`0xd05`), 1.6 GHz max, `ondemand` governor, all four at 1.6 GHz during the run |
| Load average   | 3.73, 3.33, 2.62 after 27 minutes up                                                           |
| Memory         | 2.9 GB, about 850 MB available, 1.4 GB swap with about 100 MB used                             |
| Data partition | 8.5 GB, 7.9 GB free                                                                            |
| Animations     | Window and transition scale `1.0`                                                              |

Three samples of `top` gave the same picture:

| Process                                            | CPU (of 400 %) |
| -------------------------------------------------- | -------------- |
| `natp` (Cerence speech engine, `/vendor/bin/natp`) | 61 to 77 %     |
| `avm` (surround view camera, `/system/bin/avm`)    | 23 to 27 %     |
| SurfaceFlinger and the hardware composer           | 6 to 22 % each |
| Firefox, in the background or in front             | 6 to 19 %      |

`natp` runs as the `start_natp` init service with a Cerence config, and voice wake-up is on (`cerence_vr_wakeup=1`). Whether turning wake-up off makes it idle is not tested.

How apps are compiled:

- JIT is off (`dalvik.vm.usejit=false`, `usejitprofiles=false`).
- Every Chery app, SystemUI and TurboDog are compiled with the `speed` filter.
- Sideloaded apps get `speed-profile` (Firefox and the test app). With JIT and its profiles off, no profile is ever collected, so their code outside the APK's own baseline runs in the interpreter. `cmd package compile -m speed -f <package>` would compile them fully.

Launch times from the log: the Chery media app 463 ms, the test app's list 157 to 350 ms, Firefox 3.65 s on a cold start. No Chery app drew a frame in five idle seconds.
