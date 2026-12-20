# Head unit apps

Prototype apps from the [head unit research](../research/README.md), built for the Omoda 5 head unit (Android Automotive 10, 1920 x 720, mdpi). All of them copy the look of the Chery launcher. Their text follows the unit's language, in the languages Chery's own apps ship: English (the default), Turkish, German, Spanish, Italian, Polish, Portuguese, Russian, Ukrainian, Arabic, Hebrew, Indonesian, Thai and Chinese. Turkish is the original; the other translations have not been read by native speakers yet.

| App                             | Package                       | What it does                                                                                                                                                                                                           |
| ------------------------------- | ----------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [overlay](overlay/)             | `dev.omodroid.overlay`        | A floating button over every app with Ana sayfa and Uygulamalar. Uygulamalar lists sideloaded apps, opens them with the Chery side bars hidden, closes them, and uninstalls one after a long press and a confirmation. |
| [exhaust-sound](exhaust-sound/) | `com.halitsever.exhaustsound` | Plays an engine through the cabin speakers, following speed from GPS and the accelerometer through a virtual gearbox.                                                                                                  |
| [wallpaper](wallpaper/)         | `dev.omodroid.wallpaper`      | Sets a picture picked from the unit's files as the Chery launcher's background, cut to the screen and optionally dimmed.                                                                                               |

## Build

Each app has a `build.sh` that uses the Android SDK's command line tools, no Gradle: build-tools 35.0.1, the android-35 platform and a JDK (Android Studio's by default). It writes `build/<app>.apk`, signed with a local test key that the script creates on the first run. Keep that key: an update only installs over an APK signed with the same one.

```sh
bash apps/overlay/build.sh
adb install -r apps/overlay/build/omodroid-overlay.apk
```

The overlay needs the overlay and usage access app ops, set over ADB once per install, as the [overlay prototype run](../research/runs/2026-12-20-overlay-prototype.md) describes. Install the exhaust app with `adb install -r -g` so it gets location access.

## Package

`bash apps/package.sh` builds the overlay and wallpaper apps and zips them with the installers in [install/](install/) into `apps/dist/omodroid-apps.zip`, the file a release carries. The exhaust app stays out because its recordings may not be shared. The installers connect over Wi-Fi ADB, check that the unit runs Android 10 with the Chery launcher, install each app the owner says yes to with the app ops it needs, and set up the wallpaper layer below when asked: `install.sh` for macOS and Linux, `install.cmd` (which runs `install.ps1`) for Windows. Users follow the [install guide](https://projects.halit.org/omodroid/install).

`install.sh` has been run against a stand-in adb that answers like the unit; neither installer has been run against the unit itself, and `install.ps1` has not been run on Windows yet.

## Wallpaper

The Chery launcher draws one of its own two pictures and cannot load a file, so the app replaces both through a runtime resource overlay, the way Chery's own themes in `/vendor/overlay` change it. Android 10 accepts an overlay for another vendor's app only from a system partition or as an update of one there. So `build.sh` also writes `build/omodroid-wallpaper-overlay.apk`, an overlay that changes nothing, to preinstall once; after that the app rebuilds the overlay with the picked picture, signs it with APK Signature Scheme v2 on the unit and installs it as an update. The overlay key, `wallpaper/overlay.key.pem`, stays out of the repo like the test keys: the preinstalled overlay and every update must carry the same one.

`build.sh` checks the signing by running the app's own rewrite and signer on the build machine and verifying the result with apksigner. The setup on the unit is not tried yet. It needs root over ADB:

```sh
adb root && adb remount    # or mount -o rw,remount for the partition that holds /vendor/overlay
adb shell mkdir -p /vendor/overlay/OmodroidWallpaper
adb push apps/wallpaper/build/omodroid-wallpaper-overlay.apk /vendor/overlay/OmodroidWallpaper/OmodroidWallpaper.apk
adb reboot
adb shell cmd overlay enable dev.omodroid.wallpaper.launcher
adb shell cmd overlay set-priority dev.omodroid.wallpaper.launcher highest
adb install -r apps/wallpaper/build/omodroid-wallpaper.apk
adb shell appops set dev.omodroid.wallpaper REQUEST_INSTALL_PACKAGES allow
```

Until the overlay is preinstalled the app shows the current background and says the setup is missing.

## Recordings

The exhaust app plays recorded engines, and those recordings are not in this repo: their use was allowed for one car only. Without them the app builds and runs, but stays silent. A recording goes into `exhaust-sound/res/raw/` as two files named after the profile, `rs6_audio.pcm` (16-bit little-endian mono PCM) and `rs6_index.txt` (the revs at each 10 ms, per part of the drive). `tools/prep_rs6.py` and `tools/prep_m4.py` make both from a 44.1 kHz mono WAV; their part boundaries fit one clip each. `tools/Preview.java` renders a simulated drive to a WAV to hear the result without the car.
