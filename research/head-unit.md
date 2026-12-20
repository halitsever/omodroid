# Omoda 5 head unit

What is known about the Omoda 5 (2023) infotainment head unit, collected over ADB. Every fact comes from a run in [runs/](runs/); the source run is linked at the end of each section.

Firmware inspected: Chery version `03.09.03`, built 2023-12-18.

## Platform

| Item             | Value                                                                                       |
| ---------------- | ------------------------------------------------------------------------------------------- |
| SoC platform     | SemiDrive X9 (`ro.board.platform=x9`, `ro.hardware=x9m_ref`)                                |
| Manufacturer     | `SEMIDRIVE` (`ro.product.manufacturer`)                                                     |
| Brand            | `yfve`, the same prefix as the supplier's packages (`com.yfve.*`)                           |
| Model            | `x9 for arm64`                                                                              |
| Product / device | `chery_t19c`                                                                                |
| CPU ABIs         | `arm64-v8a`, `armeabi-v7a`, `armeabi`                                                       |
| Storage          | Not encrypted (`ro.crypto.state=unsupported`)                                               |
| Users            | One user, user 0                                                                            |
| Google services  | None: no Play Store (`com.android.vending`) and no Play services (`com.google.android.gms`) |

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## Display

| Item         | Value                                                                                                    |
| ------------ | -------------------------------------------------------------------------------------------------------- |
| Displays     | One, the built-in screen                                                                                 |
| Size         | 1920 x 720 px (`wm size`)                                                                                |
| Density      | 160 dpi, mdpi (`wm density`)                                                                             |
| Refresh rate | About 50.6 Hz, one supported mode                                                                        |
| Rotation     | `ro.sf.hwrotation=90`: the panel's native orientation is turned 90 degrees from the screen Android draws |

A launcher for this screen works at 1920 x 720 dp: wide and short, with no tablet or phone layout that fits as is.

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## Software

| Item                | Value                                                              |
| ------------------- | ------------------------------------------------------------------ |
| Android             | 10 (API 29), AOSP build `QQ1C.191205.016.A1`                       |
| Security patch      | 2019-12-05                                                         |
| Build type          | `userdebug`, signed with `test-keys`                               |
| Build date          | 2023-12-18                                                         |
| Chery version       | `ro.build.chery.version=03.09.03`                                  |
| X9 software version | `ro.build.x9.version=SWI10-00647-120RR82`                          |
| Chery apps          | `T19C.020300.58.231216` on every `com.chery.*` app and on SystemUI |
| Region              | `ro.build.region=Internation`                                      |
| Verified boot       | `orange`: the bootloader reports an unlocked state                 |
| WebView             | `74.0.3729.186`                                                    |

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## Launcher

The only activity that answers the HOME intent is `com.chery.launcher/.view.activity.MainActivity`, installed at `/system/priv-app/launcher/launcher.apk`. With a single candidate there is no chooser, so it is the default home screen.

Its app grid shows five icons in each of two rows and has two pages. The first page holds Medya, Telefon, Yerel Ayarlar, Araba Ayarları, Görseller, Video, Elektronik Kullanım Kılavuzu, Android Auto, Apple CarPlay and Sistem Güncellemesi (the unit runs in Turkish). A narrow bar on the left holds the voice assistant's avatar and shortcuts to music, phone and home. Wi-Fi, Bluetooth audio and charging icons sit in the bottom right corner.

Most Chery apps, the launcher included, come with two resource overlays under `/vendor/overlay`: `<package>thdoverlay` and `<package>twooverlay` (for example `com.chery.launcherthdoverlay`). What turns one or the other on is not known yet.

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## Installed packages

84 packages: 83 system packages and 1 third-party package. None is disabled.

| Group                 | Packages                                                                                                                                                                                                                         |
| --------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Chery apps            | `com.chery.launcher`, `com.chery.settings`, `com.chery.media`, `com.chery.hvac`, `com.chery.icm`, `com.chery.dialer`, `com.chery.cerence`, `com.chery.help`, `com.chery.upgrade`                                                 |
| Supplier (YFVE) apps  | `com.yfve.car.carplay`, `com.yfve.t19c.projection.carplay.service`, `com.yfve.car.androidauto`, `vendor.yfvet.projection.androidauto`, `com.yfve.t19c.projection.devicemanager`, `com.yfve.engineeringmode`, `com.yfve.t19c_eol` |
| Other preinstalled    | `com.astrob.turbodog` (TurboDog navigation `V9.1.19`), `com.neusoft.ssp.ces.c4.car.assistant` (QDLink `0.9.2`), `sw.com.dabdrmradio` (DAB/DRM radio service `V1.22`)                                                             |
| Keyboard              | `com.android.inputmethod.latin`, built as `T19CLatinIME`                                                                                                                                                                         |
| AOSP and car services | `com.android.car` (CarService), SystemUI, Bluetooth, Telecom, DocumentsUI, PackageInstaller and the usual AOSP providers                                                                                                         |
| Third party           | `org.mozilla.firefox` `151.0.4`, under `/data/app`                                                                                                                                                                               |

The Firefox package shows that an APK installed outside the system image runs on this unit.

The launcher category lists 23 activities, including `com.yfve.engineeringmode/.MainActivity` and `com.yfve.t19c_eol/.MainActivity`. Both are factory and service tools; they were not opened.

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## ADB and shell access

| Item            | Value                                                                                                                |
| --------------- | -------------------------------------------------------------------------------------------------------------------- |
| ADB over TCP    | Listening on port 5555 (`service.adb.tcp.port=5555`)                                                                 |
| ADB key check   | Off (`ro.adb.secure=0`): a host connects without the RSA prompt on the screen                                        |
| USB mode        | `adb` (`sys.usb.config`)                                                                                             |
| Shell user      | `uid=2000(shell)`, SELinux context `u:r:shell:s0`                                                                    |
| Shell groups    | `input`, `log`, `adb`, `sdcard_rw`, `sdcard_r`, `net_bt_admin`, `net_bt`, `inet`, `net_bw_stats`, `readproc`, `uhid` |
| SELinux         | Enforcing                                                                                                            |
| Debuggable      | `ro.debuggable=1`, `ro.secure=1`                                                                                     |
| `su`            | `/system/xbin/su`, owner `root`, group `shell`, mode `rwsr-x---`, label `su_exec`                                    |
| Device policy   | No device owner or profile owner, no restrictions in effect for user 0                                               |
| Unknown sources | Allowed (`install_non_market_apps=1`), package verifier on                                                           |

The shell user holds the usual AOSP shell permissions, among them `INSTALL_PACKAGES`, `DELETE_PACKAGES`, `CHANGE_COMPONENT_ENABLED_STATE`, `WRITE_SECURE_SETTINGS`, `GRANT_RUNTIME_PERMISSIONS`, `INJECT_EVENTS` and `READ_FRAME_BUFFER`. That is enough for `pm install`, for setting a different home activity and for screenshots without root.

With a `userdebug` build and `ro.debuggable=1`, `adb root` is expected to work, and the `su` binary can be run by the shell group. Neither was tried: `adb root` restarts adbd, and both give root on a system the car depends on.

ADB without the key check on a TCP port means any device on the same network as the head unit can open a shell on it.

Source: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md).

## Open questions

- What selects the `thd` or the `two` overlay of each Chery app.
- Whether a third-party launcher set as home stays the default after a reboot, or the Chery launcher takes the role back.
- What `com.chery.icm` does.
- Whether ADB over TCP stays on after the car is switched off and on again.
