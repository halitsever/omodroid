# Head unit apps

Two prototype apps from the [head unit research](../research/README.md), built for the Omoda 5 head unit (Android Automotive 10, 1920 x 720, mdpi). Both copy the look of the Chery launcher.

| App                             | Package                       | What it does                                                                                                                                                                                                           |
| ------------------------------- | ----------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [overlay](overlay/)             | `dev.omodroid.overlay`        | A floating button over every app with Ana sayfa and Uygulamalar. Uygulamalar lists sideloaded apps, opens them with the Chery side bars hidden, closes them, and uninstalls one after a long press and a confirmation. |
| [exhaust-sound](exhaust-sound/) | `com.halitsever.exhaustsound` | Plays an engine through the cabin speakers, following speed from GPS and the accelerometer through a virtual gearbox.                                                                                                  |

## Build

Each app has a `build.sh` that uses the Android SDK's command line tools, no Gradle: build-tools 35.0.1, the android-35 platform and a JDK (Android Studio's by default). It writes `build/<app>.apk`, signed with a local test key that the script creates on the first run. Keep that key: an update only installs over an APK signed with the same one.

```sh
bash apps/overlay/build.sh
adb install -r apps/overlay/build/omodroid-overlay.apk
```

The overlay needs the overlay and usage access app ops, set over ADB once per install, as the [overlay prototype run](../research/runs/2026-12-20-overlay-prototype.md) describes. Install the exhaust app with `adb install -r -g` so it gets location access.

## Recordings

The exhaust app plays recorded engines, and those recordings are not in this repo: their use was allowed for one car only. Without them the app builds and runs, but stays silent. A recording goes into `exhaust-sound/res/raw/` as two files named after the profile, `rs6_audio.pcm` (16-bit little-endian mono PCM) and `rs6_index.txt` (the revs at each 10 ms, per part of the drive). `tools/prep_rs6.py` and `tools/prep_m4.py` make both from a 44.1 kHz mono WAV; their part boundaries fit one clip each. `tools/Preview.java` renders a simulated drive to a WAV to hear the result without the car.
