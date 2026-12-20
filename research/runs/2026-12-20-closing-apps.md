# 2026-12-20: closing apps from the list

The owner asked for a way to close running apps from the overlay's app list. The findings are summed up in [head-unit.md](../head-unit.md).

## Changes made on the unit

- Installed versions 0.3.0 and then 0.3.1 of the test app over the earlier one (`adb install -r`), then compiled each with `cmd package compile -m speed -f`. The app ops from the earlier install stayed granted.

## What the test app does

A normal app cannot force-stop another app: `ActivityManager.forceStopPackage` needs a system permission. It can hold `KILL_BACKGROUND_PROCESSES`, a normal permission granted at install, and call `ActivityManager.killBackgroundProcesses(package)`. That ends the package's processes once Android ranks them as background. A process with a foreground service, such as an app playing music, is not ended.

- Each app in the list gets a round close badge when it was resumed since boot and not closed from the list since. The app reads that from usage events, because Android 10 does not let an app list other apps' processes.
- A "Hepsini kapat" (close all) button sits next to "Kapat".
- The floating button's service sends the kill request three times: at once, after 2 s and after 5 s.

## Results

Read with `ps -A`, `cat /proc/<pid>/oom_score_adj`, `dumpsys activity processes org.mozilla.firefox` and `logcat`.

| Case                                                     | Firefox processes before | After                                       |
| -------------------------------------------------------- | ------------------------ | ------------------------------------------- |
| Firefox in the background for minutes, badge tapped once | 4                        | 0                                           |
| Badge tapped about 1 s after leaving Firefox (0.3.0)     | 4                        | 3: only the GPU process (adj 900) was ended |
| Badge tapped about 1 s after leaving Firefox (0.3.1)     | 4                        | 0                                           |

In the second case the main process was still ranked as recently visible when the request came. Half a minute later all three Firefox processes sat at adj 900 and would have been ended.

With the retries in 0.3.1 the first request again ended only the GPU process. The retry 2 s later found the main, tab and crash helper processes at adj 700 and ended them.

## Not tested yet

- An app that plays media in a foreground service.
