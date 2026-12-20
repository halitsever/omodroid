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
adb install -r -g exhaust-sound.apk    # com.halitsever.exhaustsound 1.2.0, later 1.3.0 to 1.7.0
```

1.2.1 was a one-off probe build that logged which vehicle properties the app may read, then 1.3.0 removed the probe.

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
- Vendor properties fall under `CAR_VENDOR_EXTENSION`, which is `signature|privileged`. A probe in the exhaust app (1.2.1, with `CAR_SPEED` granted) confirmed it: `getPropertyList()` returned 2 properties and no vendor ones, every read of the IDs above threw `SecurityException: requires android.car.permission.CAR_VENDOR_EXTENSION`, and `registerCallback` for the vendor speed returned `false`.
- The gear position's values other than `1` are not mapped yet.

### GPS

- Location mode is `3` (high accuracy) and the GPS provider is on. The Chery settings app and the Cerence voice assistant (`com.chery.cerence`) already request it.
- A fix carries a speed (`0.0` while parked), so an app with `ACCESS_FINE_LOCATION` gets the road speed without any car permission.
- The unit also has a Bosch accelerometer and gyroscope.
  - The GPS receiver is a u-blox chip running at 1 Hz: the driver logs `CFG-RATE rate=1000` and caps faster requests, so a 500 ms request still gets one fix a second.

- Sensors: Bosch accelerometer and gyroscope (5 to 200 Hz, no permission needed), and AOSP's fused gravity and game rotation vector sensors on top of them.

  1.2.0 reads `LocationManager.GPS_PROVIDER` from its foreground service, which declares the `location` service type so it keeps the updates in the background. After the install it requested GPS and took audio focus.

### Delay with GPS alone (1.2.0)

The owner found the sound late and artificial. With GPS alone the sound follows the pedal by about two seconds: the speed arrives once a second and lags inside the receiver, the app smoothed the steps over about a second more, and road speed only changes after the engine has already revved. The virtual gearbox also shifts at other moments than the car's own gearbox.

### Accelerometer (1.3.0)

1.3.0 adds the accelerometer, so the sound follows the car's acceleration within a fifth of a second:

- Horizontal acceleration is the accelerometer reading minus the fused gravity vector, with its vertical part removed.
- The head unit's mounting angle is unknown, so the app learns the car's forward axis: for each pair of GPS fixes, the mean horizontal acceleration between them is weighted by the GPS speed change. Sideways forces in bends average out. After a few firm starts or stops (a summed squared acceleration of 8 (m/s²)² with the vectors lined up) it trusts the axis and saves it for the next drive.
- Once the axis is known, the forward acceleration (filtered over 0.15 s against vibration) carries the speed between fixes. Each fix pulls the estimate halfway back to GPS, compared at the fix's own timestamp, and slowly corrects the accelerometer's bias. The speed snaps to zero when GPS reads standstill and the car is not accelerating.
- The engine load comes straight from that acceleration, and the revs now take 0.12 s to swing across a shift.
- Until the axis is learned, the app runs on GPS alone as in 1.2.0, and the screen says the accelerometer is still learning.

### Rev limit and a V8 profile (1.4.0)

The owner asked for a V8 sound like the big performance estates, and noted that their engines rev to 7,000 or 8,000 rpm while the Omoda 5 stays around 4,000 to 5,000 on the road. 1.4.0:

- caps the virtual engine at 4,800 rpm and upshifts between 1,800 rpm (light throttle) and 4,400 rpm (full throttle);
- adds a second profile, picked with two buttons styled like the launcher's popup buttons: "4 silindir", the turbocharged four from before, and "V8 biturbo";
- crossfades when the profile changes while the sound plays.

The V8 is synthesized like the four, with no recordings:

- Firing order 1-5-4-8-6-3-7-2, cylinders 1 to 4 on one bank. Each bank gets its own pulses, so each pipe sees uneven intervals (90°, 180°, 270° apart), the cross-plane pattern.
- The two banks have pipes tuned to 88 and 101 Hz, the second 1.6 ms later and a little quieter. That asymmetry is what turns even overall firing into the burble. In the preview's idle, energy at the cycle's harmonics between the firing harmonics is 27% of the firing harmonics, against 5% for the four.
- Idle at 650 rpm, a lower filter, a turbo whoosh that spools up with throttle and revs, clusters of crackles on a closed throttle, and a 60 ms ignition cut with a bark on full-throttle upshifts, like a dual-clutch box.

### A recorded engine (1.6.0)

The owner asked for the sound of an RS6 from a short demo clip (18.5 s), and its publisher allowed the use. The clip stays inside the app on the unit and is not in this repo. It is one drive, not a set of steady loops: a pull-away at 1,200 to 1,900 rpm, a full-throttle run from 3,500 to 6,600 rpm, a slow fall on a closed throttle down to 3,900 rpm, then about three seconds of idle near 900 rpm.

Preparing it, off the unit:

- The audio track becomes 44.1 kHz mono. The idle part is brought to a steady level, since the clip fades out there.
- The revs are measured every 10 ms by fitting a comb of half-order harmonics to the spectrum (a cross-plane V8 shows lines every half order, strongest at order 4, the firing frequency), with a 9-frame median against octave slips. The results go into an index of sample position and rpm for each of the three parts.

Playing it, in `RecordedEngine`:

- Three voices, one each for the full-throttle, overrun and idle parts, mixed by the virtual engine's load and revs. Below 2,400 rpm, coasting uses the idle part pitched up, since the overrun part starts near 3,900 rpm.
- Every 23 ms each voice reads a 46 ms grain from where the recording's revs match the wanted revs, resampled to the exact revs, and overlaps it by half under a Hann window. A voice plays on through the recording until the spot drifts 6% further from the wanted revs than the best match, then jumps to one of the closest matches at random, so a steady speed does not loop the same few milliseconds.
- Resampling is kept between 0.55 and 1.8 times. The full-throttle part has no revs between 1,700 and 3,500 rpm, so that range is the pull-away pitched up or the run pitched down.
- A third profile button, RS6, picks it. The synthesized profiles stay, and the V8 stands in if the recording cannot be read.

In the preview drive the heard pitch matched the virtual revs within a few percent at idle and from 3,000 rpm up.

### An M4 and no synthesized profiles (1.7.0)

The owner asked for an M4 next to the RS6, from a demo clip by the same publisher (22.5 s), and to drop the two synthesized profiles. 1.7.0 has two buttons, RS6 and M4, and an older saved choice plays the RS6.

The M4 clip is a better fit than the RS6 one: a pull-away from idle and four upshifts between about 2,400 and 3,800 rpm, then a closed throttle at 2,000 to 2,600 rpm with two blipped downshifts. Its engine is an inline six, so the strongest line is order 3, and the revs come from a comb at orders 3, 6 and 9 instead of every half order. The full-throttle part has five stretches between the shifts, the overrun three between the blips, and the idle is the first 0.35 s, lifted to about a third of the full-throttle level since the video fades in over it.

Where coasting switches from the idle part to the overrun part now follows each recording's lowest overrun revs. In the preview drive the M4's firing line sat within a few percent of the virtual revs, apart from moments around a shift.

## Not tested yet

- How the recorded RS6 and M4 sound in the car, the RS6 especially between 1,700 and 3,500 rpm.
- GPS speed on the road, and so how the virtual gearbox sounds while driving.
- How the V8 profile sounds through the car's speakers.
- How many starts and stops 1.3.0 needs to learn the forward axis, and how well the accelerometer then tracks GPS (the app logs the slope and correlation once a minute).
- Mixing with music from the Chery media app or Bluetooth, and with the radio, whose tuner may not show up as an Android player.
- What the instrument cluster shows as the source while the exhaust app holds focus.
