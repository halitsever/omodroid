# 2026-12-20: exhaust sound through the cabin speakers

The owner asked for an exhaust sound from the car that can be switched on and off. The head unit only drives the cabin speakers, so the sound plays inside the car. The findings are summed up in [head-unit.md](../head-unit.md).

## Changes made on the unit

```sh
adb install -r omodroid-overlay.apk    # test app 0.4.0
adb shell pm grant dev.omodroid.overlay android.car.permission.CAR_SPEED
adb shell cmd package compile -m speed -f dev.omodroid.overlay
```

To undo the permission: `adb shell pm revoke dev.omodroid.overlay android.car.permission.CAR_SPEED`.

## Vehicle data an app can read

```sh
adb shell dumpsys car_service get-property-value <property id in hex, without 0x>
adb shell pm list permissions -f
adb shell dumpsys package com.android.car
```

| Property             | ID           | Value while parked | Permission            | Protection level        |
| -------------------- | ------------ | ------------------ | --------------------- | ----------------------- |
| `PERF_VEHICLE_SPEED` | `0x11600207` | `0.0` (m/s)        | `CAR_SPEED`           | `dangerous`             |
| `ENGINE_RPM`         | `0x11600305` | `0.0`              | `CAR_ENGINE_DETAILED` | `signature\|privileged` |
| `GEAR_SELECTION`     | `0x11400400` | `4` (park)         | `CAR_POWERTRAIN`      | `normal`                |
| `CURRENT_GEAR`       | `0x11400401` | `4` (park)         | `CAR_POWERTRAIN`      | `normal`                |
| `IGNITION_STATE`     | `0x11400409` | `4` (on)           | `CAR_POWERTRAIN`      | `normal`                |

- A sideloaded app cannot read the engine speed: `CAR_ENGINE_DETAILED` is only for platform-signed or privileged apps. Speed is a runtime permission that `pm grant` sets over ADB.
- Every value above had timestamp `0` in the dump, so whether they move while driving is not confirmed yet.
- `android.car.jar` is on the boot classpath (`$BOOTCLASSPATH`), not a declared shared library, so an app reaches `android.car.Car` without `<uses-library>`. The test app compiles against small stubs of the three classes it uses. Their method signatures were checked with `dexdump` against the unit's own `android.car.jar`.

## Audio routing

`dumpsys car_service` shows `CarAudioService` with dynamic routing: one primary zone with output buses such as `bus0_media_out`, `bus1_voice_command_out` and `bus2_phone_out`. An `AudioTrack` with `USAGE_MEDIA` goes to the media bus and follows the media volume.

## What the test app does

- An "Egzoz sesi" (exhaust sound) button in the app list switches the sound on and off. The choice is saved and comes back after a restart.
- The floating button's service listens to speed, gear lever and ignition, and turns speed into engine speed with a virtual seven-speed gearbox: idle at 800 rpm in park or neutral, a slipping clutch in first gear, upshifts later under load, no upshifts while slowing down.
- The sound is synthesized, no recordings: one pulse per firing of a four-cylinder engine, two resonators for the pipe and the muffler, a low-pass filter that opens with revs and throttle, soft clipping, and occasional pops on a closed throttle above 1800 rpm. It fades out when the ignition goes off.
- It does not ask for audio focus, so music keeps playing under it.
- `tools/Preview.java` in the test app renders a simulated drive to a WAV file on a computer.

## Results

The owner switched the sound on from the list. Read with `dumpsys audio`, `dumpsys media.audio_flinger` and `dumpsys media.audio_policy`:

- The app's `AudioTrack` (`USAGE_MEDIA`) is in state `started`.
- It plays on the primary mixer output, device `AUDIO_DEVICE_OUT_BUS` with address `bus0_media_out`, which runs at 48 kHz and resamples the 44.1 kHz track. The mixer was out of standby and the track's frame count kept rising.
- `STREAM_MUSIC` was not muted, and the app logged no errors, so registering for speed, gear and ignition went through.

## Not tested yet

- Speed values while driving, and so how the virtual gearbox sounds on the road.
