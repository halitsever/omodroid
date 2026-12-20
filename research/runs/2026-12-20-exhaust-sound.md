# 2026-12-20: exhaust sound through the cabin speakers

The owner asked for an exhaust sound from the car that can be switched on and off, then for it to be a separate app. The head unit only drives the cabin speakers, so the sound plays inside the car. The findings are summed up in [head-unit.md](../head-unit.md).

## Changes made on the unit

The sound first lived in the overlay test app (0.4.0), with `CAR_SPEED` granted to it. It then moved to a separate app, and the overlay app went back to no sound (0.4.1, without the car permissions).

```sh
adb install -r omodroid-overlay.apk    # overlay test app 0.4.1
adb install -r exhaust-sound.apk       # com.halitsever.exhaustsound 1.1.0
adb shell pm grant com.halitsever.exhaustsound android.car.permission.CAR_SPEED
adb shell cmd package compile -m speed -f com.halitsever.exhaustsound
```

1.2.0 reads speed from GPS and asks for no car permission. `install -g` grants its location permission before the package-replaced broadcast restarts the service:

```sh
adb install -r -g exhaust-sound.apk    # com.halitsever.exhaustsound 1.2.0
```

To remove it: `adb uninstall com.halitsever.exhaustsound`.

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
- These standard properties never change on this unit. See [The standard properties never update](#the-standard-properties-never-update).
- `android.car.jar` is on the boot classpath (`$BOOTCLASSPATH`), not a declared shared library, so an app reaches `android.car.Car` without `<uses-library>`. The test app compiles against small stubs of the three classes it uses. Their method signatures were checked with `dexdump` against the unit's own `android.car.jar`.

## Audio routing

`dumpsys car_service` shows `CarAudioService` with dynamic routing: one primary zone with output buses such as `bus0_media_out`, `bus1_voice_command_out` and `bus2_phone_out`. An `AudioTrack` with `USAGE_MEDIA` goes to the media bus and follows the media volume.

## What the exhaust app does

- `com.halitsever.exhaustsound`, labelled "Egzoz Sesi", has one screen with a large on/off button and the live speed, engine speed and gear. The choice is saved and a boot receiver brings the sound back after a restart. The Chery launcher's grid is fixed, so the app opens from the overlay's app list.
- A foreground service takes the speed from GPS (since 1.2.0; before that from `PERF_VEHICLE_SPEED`, gear lever and ignition) and turns it into engine speed with a virtual seven-speed gearbox: idle at 800 rpm in park or neutral, a slipping clutch in first gear, upshifts later under load, no upshifts while slowing down.
- The sound is synthesized, no recordings: one pulse per firing of a four-cylinder engine, two resonators for the pipe and the muffler, a low-pass filter that opens with revs and throttle, soft clipping, and occasional pops on a closed throttle above 1800 rpm. It fades out when the ignition goes off.
- It takes audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) only while no other media player is playing; see below for why.
- 1.1.0 was silent in park, at the owner's request. In park the track faded out and paused, and the app released audio focus 2.5 s later, which closed the DSP channel again. 1.2.0 drops this, also at the owner's request, because the gear lever always reads park: the sound plays whenever it is switched on and idles at a standstill.
- GPS speeds under 2 km/h count as standing still, since a parked fix wanders by about that much. Ten seconds after the last fix the engine falls back to idle: a short tunnel keeps its speed, a car parked indoors stops sounding as if it moved.
- Since 1.2.0 the screen copies the Chery launcher: the on/off switch is a launcher tile (orange when on, grey blue when off), with the live speed, engine speed and virtual gear beside it. See [launcher look](2026-12-20-launcher-look.md).
- `tools/Preview.java` in the exhaust app renders a simulated drive to a WAV file on a computer.

## Results

### Without audio focus: silent

The first version played without audio focus, so that music would keep running. The owner heard nothing, even after turning the media volume to its maximum (31 of 31, bus gain 3100). Read with `dumpsys audio`, `dumpsys media.audio_flinger`, `dumpsys media.audio_policy`, `dumpsys car_service` and `logcat`:

- The app's `AudioTrack` (`USAGE_MEDIA`) was in state `started`, on the primary mixer output with address `bus0_media_out` (48 kHz, resampling the 44.1 kHz track). The frame count kept rising.
- The audio HAL (`audio_hw_x9`) opened `bus0_media_out` on card 0, device 0 when the track started. The volume group was not muted.
- Nothing held audio focus.

The media bus feeds a DSP managed by the head unit maker's own HAL, `vendor.yfve.hardware.audiocontrol@1.0::IAudioControl` (`requestAudioSource`, `releaseAudioSource`, `setSourceMute`, `setHMIMute`, `setVolume`). In the car service (`CarService.apk`), only `CarAudioFocus` calls `CarAudioService.requestAudioDSPSource`, from `dispatchFocusGained` and `evaluateFocusRequestT19C`. So the DSP opens the media channel for the app that holds audio focus, and a player without focus stays muted at the DSP.

### With audio focus: heard

The exhaust app requests focus while no other media player is playing. Android 10 has no public player state, so the app reads `state:started` from `AudioPlaybackConfiguration.toString()`, and tells its own player apart by `CONTENT_TYPE_SONIFICATION`. When another app plays music, it holds focus, the channel is open and the exhaust mixes in.

The owner heard the sound. The log showed the chain:

```text
CarAudioFocus      focus granted to the exhaust app (USAGE_MEDIA, GAIN_TRANSIENT_MAY_DUCK)
AudioControlImpl   requestSource: bus[0] source[4]
AudioDSP.HAL       open: Bus[0] DSPSource[4], Channel[PRIMARY]
...                switched off from the app
CAR.AUDIO          releaseAudioDSPSource
AudioControlImpl   releaseSource: bus[0] source[4]
```

Taking focus also sends an `onSourceChanged` with the exhaust app's package to the Chery media app, the instrument cluster's `ICM.SourceManager`, the voice assistant and the CarPlay helper.

### Silent in park (1.1.0)

The owner switched 1.1.0 on with the gear lever in park (`GEAR_SELECTION` 4, speed 0, ignition on). The service ran in the foreground, its `AudioTrack` sat in state `paused`, the focus stack was empty and the app logged no focus request. The preview renderer gives zero output in park and a fade-in after leaving it.

### Silent while creeping in drive (1.1.0)

The owner drove off at 1 to 2 km/h in drive and heard nothing. For the app the car was still parked:

- In every dump of the session, `GEAR_SELECTION` and `CURRENT_GEAR` read `4` (park), `PERF_VEHICLE_SPEED` `0.0`, `PARKING_BRAKE_ON` `1` and `IGNITION_STATE` `4`, all with timestamp `0`.
- A dump of every property (`dumpsys car_service get-property-value` with no ID), taken twice 3 s apart, showed no change. Only `0x11e00d00` and `0x11e00d02` carry a nonzero timestamp.
- `dumpsys car_service` shows that `CarDrivingStateService` has logged a single change since boot, to parked (`0`), and lists no supported gears.

  1.1.0 used 3 km/h as a fallback for a gear lever that never updates, but the speed property never updates either.

### The standard properties never update

The vehicle HAL fills the standard speed, gear and ignition properties once and leaves them. Chery's own apps read vendor properties instead. The decompiled SystemUI has a `com.chery.caradapter.carapi` package that goes through `CarPropertyManager`:

| What                 | Vendor ID    | Type  | Read while parked |
| -------------------- | ------------ | ----- | ----------------- |
| Vehicle speed        | `0x21602023` | float | `0.0`             |
| Speed valid flag     | `0x21402024` | int   | `0` (valid)       |
| Gear position        | `0x21402006` | int   | `1`               |
| Manual gear position | `0x2140203f` | int   | `0`               |

- The vendor properties also show timestamp `0`, so on this HAL a zero timestamp does not mean a value is stale.
- Vendor properties fall under `CAR_VENDOR_EXTENSION`, which is `signature|privileged`. No sideloaded app was tried against them.
- The gear position's values other than `1` are not mapped yet.

### GPS

- Location mode is `3` (high accuracy) and the GPS provider is on. The Chery settings app and the Cerence voice assistant (`com.chery.cerence`) already request it.
- A fix carries a speed (`0.0` while parked), so an app with `ACCESS_FINE_LOCATION` gets the road speed without any car permission.
- The unit also has a Bosch accelerometer and gyroscope.

  1.2.0 reads `LocationManager.GPS_PROVIDER` every 500 ms from its foreground service, which declares the `location` service type so it keeps the updates in the background. After the install it requested GPS and took audio focus.

## Not tested yet

- GPS speed on the road, and so how the virtual gearbox sounds while driving.
- Whether a sideloaded app can read the vendor speed and gear properties.
- Mixing with music from the Chery media app or Bluetooth, and with the radio, whose tuner may not show up as an Android player.
- What the instrument cluster shows as the source while the exhaust app holds focus.
