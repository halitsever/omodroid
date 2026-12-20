# Omoda 5 head unit

What is known about the Omoda 5 (2023) infotainment head unit, collected over ADB. Every fact comes from a run in [runs/](runs/); the source run is linked at the end of each section.

Firmware inspected: Chery version `03.09.03`, built 2023-12-18.

## Platform

| Item             | Value                                                                                                                                              |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| SoC platform     | SemiDrive X9 (`ro.board.platform=x9`, `ro.hardware=x9m_ref`)                                                                                       |
| Manufacturer     | `SEMIDRIVE` (`ro.product.manufacturer`)                                                                                                            |
| Brand            | `yfve`, the same prefix as the supplier's packages (`com.yfve.*`)                                                                                  |
| Model            | `x9 for arm64`                                                                                                                                     |
| Product / device | `chery_t19c`                                                                                                                                       |
| OS flavour       | Android Automotive: `android.hardware.type.automotive`, CarService and vehicle HAL 2.0                                                             |
| CPU ABIs         | `arm64-v8a`, `armeabi-v7a`, `armeabi`                                                                                                              |
| Storage          | Not encrypted (`ro.crypto.state=unsupported`)                                                                                                      |
| Partitions       | A/B slots (`ro.build.ab_update=true`, slot `_b` active during the run), among them `system`, `safety_os`, `speech` and a separate `fota` partition |
| Users            | One user, user 0                                                                                                                                   |
| Google services  | None: no Play Store (`com.android.vending`) and no Play services (`com.google.android.gms`)                                                        |

Sources: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md), [2026-12-20 overlay feasibility](runs/2026-12-20-overlay-feasibility.md).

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

The grid is fixed in the launcher's code. Each tile starts one named package and activity, and the optional entries (TurboDog navigation, Android Auto, CarPlay, QDLink and the surround view camera) appear or hide according to the car's configuration. The launcher never asks the package manager for installed apps, so a sideloaded app gets no tile, and no setting adds one.

The launcher does more than draw the home screen. It runs as the system user (`android.uid.system`), its `LauncherService` starts services of the Upgrade, HVAC, Media, Settings, ICM and voice assistant apps, and it handles steering wheel buttons. Replacing it as home could stop some of those.

Apps meant for the car copy its look so they do not stand out: the launcher's own background picture (there is no wallpaper service), a five-column grid starting 300 dp from the left, 160 px tiles with a gradient rounded square, white 36 sp labels. The measurements are in [launcher look](runs/2026-12-20-launcher-look.md).

Sources: [2026-12-20 read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md), [2026-12-20 overlay feasibility](runs/2026-12-20-overlay-feasibility.md), [2026-12-20 launcher look](runs/2026-12-20-launcher-look.md).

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

## Overlays and driving restrictions

| Item                      | Value                                                                                                   |
| ------------------------- | ------------------------------------------------------------------------------------------------------- |
| Overlay permission screen | None: no activity handles `android.settings.action.MANAGE_OVERLAY_PERMISSION` or the app details screen |
| Granting it over ADB      | Works: `appops set <package> SYSTEM_ALERT_WINDOW allow`, and the op survives an app update              |
| Overlay windows in use    | Yes: the Android Auto projection app keeps a `TYPE_APPLICATION_OVERLAY` window ("Projection Panel")     |
| Activity blocking         | On (`mEnableActivityBlocking:true` in CarPackageManagerService)                                         |
| Vehicle signals           | The vehicle HAL exposes `PERF_VEHICLE_SPEED`, `GEAR_SELECTION`, `PARKING_BRAKE_ON` and `IGNITION_STATE` |
| UX restrictions, baseline | Parked and idling: none. Moving: distraction optimization required, all restrictions (`0x1ff`)          |

An app can draw over the Chery launcher and other apps once it holds the overlay app op: a test app's floating button did, and opened Firefox from a list. Since the unit has no settings screen for it, the op has to be set over ADB, once per install.

While the car moves, CarService replaces any activity that is not marked distraction optimized with a blocking screen. An overlay window is not an activity, but every app it opens is still subject to that rule. So a sideloaded browser or video app is expected to open only while the car is parked.

A sideloaded app can close other apps only as far as `killBackgroundProcesses` goes: it ends processes Android ranks as background, and an app that left the screen a second ago still has its main process protected.

Sources: [2026-12-20 overlay feasibility](runs/2026-12-20-overlay-feasibility.md), [2026-12-20 overlay prototype](runs/2026-12-20-overlay-prototype.md), [2026-12-20 closing apps](runs/2026-12-20-closing-apps.md).

## Video playback

The VPU decodes AVC, HEVC, VP8 and VP9 among others, but not AV1, and the four Cortex-A55 cores are too slow to decode YouTube's AV1 in software. Firefox did not use the hardware decoders, so YouTube stuttered there. Chromium browsers decode through `MediaCodec`; Cromite is installed for that. There is no Widevine, only ClearKey, so Widevine-protected services do not play.

Source: [2026-12-20 video in the browser](runs/2026-12-20-browser-video.md).

## Side bars

The Chery SystemUI draws its bars as separate windows of type `STATUS_BAR_PANEL`, stacked above apps and overlay windows:

| Window              | Frame                       |
| ------------------- | --------------------------- |
| `LeftNavigationBar` | 235 x 720 at the left edge  |
| `RightStatusBar`    | 100 x 720 at the right edge |
| `QuickSetting`      | 40 x 720 at the left edge   |
| `HAVC`              | 1920 x 10 along the top     |

None of them reports insets. Every app window is 1920 x 720, so the left bar covers the first 235 px of it. Chery apps keep that area empty on their own, while a sideloaded app such as Firefox draws under the bar. A service's display metrics give a width of 1685 px, the screen minus the left bar, but overlay coordinates start at the screen edge.

SystemUI hides both bars only for a fixed list of apps (CarPlay, Android Auto, TurboDog, QDLink, the camera, two media and help views, and `com.iflytek.demo`, which is not installed). It also exports `SystemUIService` without a permission: with the action `com.android.systemui.action.uivisibility` it returns a `com.chery.window.IWindowUiVisibility` binder whose `setUiVisibility` shows or hides each bar for any caller. A test app now uses it to hide both bars while a sideloaded app is in front and to show them again when a system app returns, with usage access granted over ADB to see which app is in front. Source: [2026-12-20 hiding the side bars](runs/2026-12-20-hiding-side-bars.md).

Source: [2026-12-20 overlay prototype](runs/2026-12-20-overlay-prototype.md).

## Vehicle data and audio for apps

| Item              | Value                                                                                                                                                                                           |
| ----------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Speed             | `PERF_VEHICLE_SPEED`, behind `CAR_SPEED` (`dangerous`), which `pm grant` sets over ADB                                                                                                          |
| Standard values   | Speed, gear, parking brake and ignition are set once and never update; Chery's apps read vendor IDs such as `0x21602023` (speed), which need `CAR_VENDOR_EXTENSION` and refuse a sideloaded app |
| GPS speed         | On by default, with speed in each fix; the one road speed a sideloaded app can rely on                                                                                                          |
| Motion sensors    | Bosch accelerometer and gyroscope, fused gravity sensor, no permission needed; the GPS receiver gives one fix a second                                                                          |
| Engine speed      | `ENGINE_RPM`, behind `CAR_ENGINE_DETAILED` (`signature\|privileged`): not readable for sideloaded apps                                                                                          |
| Gear and ignition | `GEAR_SELECTION`, `CURRENT_GEAR`, `IGNITION_STATE`, behind `CAR_POWERTRAIN` (`normal`)                                                                                                          |
| Car library       | `android.car.jar` on the boot classpath, not a declared shared library                                                                                                                          |
| Audio             | `CarAudioService` with dynamic routing; media plays on `bus0_media_out`                                                                                                                         |
| DSP channel       | The maker's `vendor.yfve.hardware.audiocontrol` HAL opens a bus's DSP source only for the app holding audio focus; a player without focus is muted                                              |

Source: [2026-12-20 exhaust sound](runs/2026-12-20-exhaust-sound.md).

## Performance

| Item             | Value                                                                                                   |
| ---------------- | ------------------------------------------------------------------------------------------------------- |
| CPU              | 4 x Cortex-A55 at up to 1.6 GHz, `ondemand` governor                                                    |
| Memory           | 2.9 GB, with 1.4 GB swap                                                                                |
| Steady CPU users | Cerence speech engine `natp` (61 to 77 % of one core), surround view `avm` (about 25 %)                 |
| JIT              | Off (`dalvik.vm.usejit=false`)                                                                          |
| Compiler filters | `speed` for system apps, `speed-profile` for sideloaded apps, which leaves them interpreted             |
| Sideloaded apps  | Firefox and the test app compiled with `speed` by hand; any new install starts at `speed-profile` again |
| Animation scales | `0.5` since the [speed tweaks](runs/2026-12-20-speed-tweaks.md), `1.0` before                           |

Sources: [2026-12-20 performance and Google Play](runs/2026-12-20-performance-and-play-store.md), [2026-12-20 speed tweaks](runs/2026-12-20-speed-tweaks.md).

## Google Play

No Google package is installed, and no GApps files are in the system image. Play services would need privileged permissions in the system partition (the allowlist is enforced, 433 MB free), and an automotive device gets the Android Automotive catalogue. The package installer works, but the unknown sources screen is a stub, so an app store app needs `REQUEST_INSTALL_PACKAGES` set over ADB.

Source: [2026-12-20 performance and Google Play](runs/2026-12-20-performance-and-play-store.md).

## Open questions

- What selects the `thd` or the `two` overlay of each Chery app.
- Whether a third-party launcher set as home stays the default after a reboot, or the Chery launcher takes the role back.
- Whether CarService honours the `distractionOptimized` flag of a sideloaded app on this `userdebug` build.
- Whether an overlay app started by `BOOT_COMPLETED` comes up every time the car starts.
- What `com.chery.icm` does.
- Whether ADB over TCP stays on after the car is switched off and on again.
- Whether turning voice wake-up off makes `natp` idle.
- What the vendor gear position values mean.
