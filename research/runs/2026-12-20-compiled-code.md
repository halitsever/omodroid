# 2026-12-20: compiled code

The owner found Aurora Store slow and asked for other slow apps to be fixed too. The earlier [performance run](2026-12-20-performance-and-play-store.md) found that JIT is off on this unit (`dalvik.vm.usejit=false`), so code that is not compiled ahead of time runs in the interpreter for good.

## What was not compiled

```sh
adb shell dumpsys package dexopt
```

Of 68 packages, 59 were at `speed` and 2 at `speed-profile`. Seven were at `verify`, which here means interpreted:

- Play services and Services Framework, put under `/system/priv-app` the same day without compiled code. Play services runs all the time and used 20 to 40 % of the CPU after the restart.
- The Play Store, disabled by then.
- Chery's CarPlay service and both Android Auto packages.
- `com.android.modulemetadata`, which has no code to speak of.

The overlay and Egzoz Sesi were at `speed-profile` from `adb install`, which compiles only what a profile lists. With no JIT, no profile is collected and the idle compile job that would use one needs the unit idle and charging, which a head unit rarely is.

## Changes made on the unit

Full compiles, each with `cmd package compile -m speed -f <package>`, run on the unit with `nohup` so a dropped connection would not stop them:

| Package                                              | Time           |
| ---------------------------------------------------- | -------------- |
| Aurora Store                                         | 51 s           |
| Play services, 32-bit and 64-bit code                | about 13 min   |
| Services Framework                                   | 1 s            |
| The overlay, Egzoz Sesi                              | under 1 s each |
| CarPlay service                                      | 9 s            |
| Android Auto (`vendor.yfvet.projection.androidauto`) | 63 s           |
| Android Auto (`com.yfve.car.androidauto`)            | 13 s           |

Compiling Play services took about 390 MB, pushed the unit into swap (`kswapd0` at 44 % CPU, load average above 10) and held the package manager's install lock, so installs waited behind it. A later compile of the same size is better run while nothing is being installed.

Every new install now compiles fully. `/default.prop` sets `pm.dexopt.install=speed-profile`; `/system/build.prop` is read after it, so one line there overrides it:

```sh
cp /system/build.prop /data/local/tmp/build.prop.orig    # a copy also kept off the unit
printf '\n# Head units never run the idle charging compile job, so compile apps fully at install\npm.dexopt.install=speed\n' >> /system/build.prop
setprop pm.dexopt.install speed                          # the package manager reads it per install
```

Overlay 0.9.0 installed right after came out at `speed` with reason `install`. To undo, put the copy back and restart; `cmd package compile --reset <package>` returns a package to its install state.

## Not tested yet

- How much faster Aurora, Play services and CarPlay feel. Aurora drew no frames and used no CPU while idle; its slow moments are page loads, with frames up to 1.5 s and a garbage collection about every 2 s.
- Whether the property survives a restart. Until the next restart `/` stays writable, see [Google apps](2026-12-20-google-apps.md).
