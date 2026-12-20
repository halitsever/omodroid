# 2026-12-20: speed tweaks

Two changes from the [performance run](2026-12-20-performance-and-play-store.md), asked for by the owner. The findings are summed up in [head-unit.md](../head-unit.md).

## Changes made on the unit

```sh
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
adb shell cmd package compile -m speed -f org.mozilla.firefox
adb shell cmd package compile -m speed -f dev.omodroid.overlay
```

To undo them:

```sh
adb shell settings put global window_animation_scale 1.0
adb shell settings put global transition_animation_scale 1.0
adb shell settings delete global animator_duration_scale
adb shell cmd package compile --reset org.mozilla.firefox
adb shell cmd package compile --reset dev.omodroid.overlay
```

## Results

| Item                        | Before          | After   |
| --------------------------- | --------------- | ------- |
| Window and transition scale | `1.0`           | `0.5`   |
| Animator duration scale     | not set (`1.0`) | `0.5`   |
| Firefox compiler filter     | `speed-profile` | `speed` |
| Test app compiler filter    | `speed-profile` | `speed` |

Compiling Firefox took 62 s on the unit and used about 86 MB of the data partition. The test app took 1 s. Firefox was in front during the compile and kept running. The new code takes effect when an app process starts again.

A sideloaded app gets `speed-profile` again when it is installed or updated, so the compile has to be repeated after each install.

## Not measured yet

- Firefox's cold start with the new code. The earlier cold start was 3.65 s.
