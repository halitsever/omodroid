# 2026-12-20: hiding the side bars for sideloaded apps

The Chery left bar covers the first 235 px of any sideloaded app (see [the prototype run](2026-12-20-overlay-prototype.md)). This run taught the test app to hide both side bars while a sideloaded app is in front, through the SystemUI service found in that run. The findings are summed up in [head-unit.md](../head-unit.md).

## Setup

Same link as the earlier runs, car parked. The test app went from 0.1.0 to 0.2.0:

- `SystemBars` binds to `com.android.systemui/.SystemUIService` with the action `com.android.systemui.action.uivisibility` and sends transaction 2 of `com.chery.window.IWindowUiVisibility`, `setUiVisibility(bar, visibility, tag, package)`: bar `1` left, `2` right, visibility `0` hidden, `2` shown.
- Opening an app from the list hides both bars. The app then reads `ACTIVITY_RESUMED` usage events once a second and shows the bars again as soon as a system app comes to the front. A tap on the floating button also shows them.
- It only hides bars it can bring back: without usage access it leaves them alone, it shows only bars it hid itself, and a restarted service shows bars that an earlier run left hidden.

## Changes made on the unit

The owner asked for these:

```sh
adb install -r omodroid-overlay.apk
adb shell appops set dev.omodroid.overlay GET_USAGE_STATS allow
adb shell input tap <x> <y>
adb shell input keyevent KEYCODE_HOME
```

The side bars were hidden and shown several times during the test and were visible at the end. `adb uninstall dev.omodroid.overlay` still removes everything.

## Results

| Step                                | Left bar | Right bar | Front app             |
| ----------------------------------- | -------- | --------- | --------------------- |
| Chery launcher                      | shown    | shown     | `com.chery.launcher`  |
| Floating button tapped              | shown    | shown     | the test app's list   |
| Firefox opened from the list        | hidden   | hidden    | `org.mozilla.firefox` |
| HOME key pressed                    | shown    | shown     | `com.chery.launcher`  |
| Firefox opened again, button tapped | shown    | shown     | the test app's list   |

Bar state was read from `dumpsys window windows` (`mViewVisibility` `0x0` shown, `0x8` gone), not from screenshots, so no browser content was captured. SystemUI logged every change as `setUiVisibility:<bar>:<visibility> by dev.omodroid.overlay:omodroid`. After the HOME key the test app showed the bars about one second later, which matches its polling interval. Nothing crashed.

## Not tested yet

- Whether the service and its bar handling come up when the car starts.
- Behaviour while the car moves.
- Leaving a sideloaded app with a steering wheel button instead of the HOME key.
