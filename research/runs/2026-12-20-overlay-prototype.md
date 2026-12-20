# 2026-12-20: overlay prototype on the unit

First code on the head unit: a small test app with a floating button that opens a list of sideloaded apps. It answers the main question of the [overlay feasibility](2026-12-20-overlay-feasibility.md) run. The findings are summed up in [head-unit.md](../head-unit.md).

## Setup

Same link as the earlier runs: ADB over TCP through an iPhone hotspot, car parked.

The test app (`dev.omodroid.overlay` 0.1.0, about 20 KB) is plain Java with no libraries, built with the SDK's `aapt2`, `javac`, `d8` and `apksigner`, no Gradle. Its code is not in this repository yet. It has three parts:

- `OverlayService`: a foreground service that adds a 72 px round button as a `TYPE_APPLICATION_OVERLAY` window. A tap opens the list, a drag moves the button and the position is saved.
- `AppsActivity`: a grid of launchable apps that are not system apps, sorted by label, with a Kapat button.
- `BootReceiver`: starts the service on `BOOT_COMPLETED` and after the app is updated.

## Changes made on the unit

The owner asked for these:

```sh
adb install omodroid-overlay.apk
adb shell appops set dev.omodroid.overlay SYSTEM_ALERT_WINDOW allow
adb shell am start -n dev.omodroid.overlay/.AppsActivity
adb shell input keyevent KEYCODE_HOME
adb shell input tap <x> <y>
```

The app was updated twice with `adb install -r` while fixing the layout. Nothing else changed. `adb uninstall dev.omodroid.overlay` removes the app, its overlay op and its saved button position.

## Results

- `appops set ... SYSTEM_ALERT_WINDOW allow` works from the ADB shell, and the op survives `adb install -r`.
- The button draws over the Chery launcher and over a sideloaded app (Firefox). Tapping it opens the list, and the list opens Firefox.
- The owner dragged the button on the screen during the run, and its saved position came back after an update.
- After each update the service came back without help, through `MY_PACKAGE_REPLACED`.
- The Chery side bars are their own windows: `LeftNavigationBar` (235 x 720, left edge) and `RightStatusBar` (100 x 720, right edge), both of type `STATUS_BAR_PANEL` and stacked above overlay windows. They report no insets, so an app window gets the full 1920 x 720 and the left bar covers its first 235 px. Chery apps leave that space free themselves. The test app pads its list the same way, but a sideloaded app such as Firefox draws under the bar.
- A service's display metrics give a width of 1685 px (1920 minus the left bar), while overlay coordinates start at the screen edge. The test app reads the real display size instead.
- Two more system windows sit on top: `QuickSetting` (40 px strip on the left edge) and `HAVC` (10 px strip along the top), both thin enough to look like gesture areas.

Screenshots were taken with `adb exec-out screencap` and kept out of the repo. One showed the owner's browser history and was deleted.

## How SystemUI hides the side bars

SystemUI (`/system/product/priv-app/systemui/systemui.apk`) was pulled with `adb pull` and decompiled locally to see whether the left bar can be hidden for a sideloaded app. The decompiled code stays out of this repo.

- SystemUI hides both bars for a fixed list of packages and activities when they come to the front: CarPlay, Android Auto, TurboDog, QDLink, the camera, the help app's picture view, the media app's video player and `com.iflytek.demo`, which is not installed on this unit. The list is in the code, with no setting to extend it.
- `com.android.systemui/.SystemUIService` is exported without a permission. Bound with the action `com.android.systemui.action.uivisibility`, it returns a binder for the interface `com.chery.window.IWindowUiVisibility`. Its `setUiVisibility(flag, visibility, ...)` call reaches the code that shows and hides the bars: flag `1` is the left bar, `2` the right bar, visibility `0` hides and `2` shows. The binder does not check who calls it.

So an app of our own could hide the bars while it opens a sideloaded app and show them again afterwards, without changing a display setting. Nothing was called yet.

## Not tested yet

- Whether the service starts when the car starts (`BOOT_COMPLETED`). That needs a restart of the unit.
- What happens to the overlay and to apps opened from it while the car moves.
- How to keep the left bar from covering sideloaded apps.
