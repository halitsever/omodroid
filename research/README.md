# Head unit research

Notes from inspecting the Omoda 5 (2023) head unit over ADB. This folder is not part of the docs site.

- [head-unit.md](head-unit.md): what is known about the unit so far
- [runs/](runs/): one file per inspection session

| Date       | Run                                                                          |
| ---------- | ---------------------------------------------------------------------------- |
| 2026-12-20 | [Read-only ADB survey](runs/2026-12-20-read-only-adb-survey.md)              |
| 2026-12-20 | [Overlay feasibility](runs/2026-12-20-overlay-feasibility.md)                |
| 2026-12-20 | [Overlay prototype on the unit](runs/2026-12-20-overlay-prototype.md)        |
| 2026-12-20 | [Hiding the side bars](runs/2026-12-20-hiding-side-bars.md)                  |
| 2026-12-20 | [Performance and Google Play](runs/2026-12-20-performance-and-play-store.md) |
| 2026-12-20 | [Speed tweaks](runs/2026-12-20-speed-tweaks.md)                              |
| 2026-12-20 | [Closing apps from the list](runs/2026-12-20-closing-apps.md)                |
| 2026-12-20 | [Exhaust sound through the cabin speakers](runs/2026-12-20-exhaust-sound.md) |
| 2026-12-20 | [Launcher look for our apps](runs/2026-12-20-launcher-look.md)               |
| 2026-12-20 | [Video in the browser](runs/2026-12-20-browser-video.md)                     |
| 2026-12-20 | [Google apps](runs/2026-12-20-google-apps.md)                                |
| 2026-12-20 | [Compiled code](runs/2026-12-20-compiled-code.md)                            |

## Private data stays out

This repository is public. Nothing that identifies one car, one head unit or one person goes into it, in notes, command output, screenshots or commit messages:

- serial numbers (`ro.serialno`, `ro.boot.serialno`, part or board serials)
- the VIN and the licence plate
- MAC addresses (Wi-Fi, Bluetooth, Ethernet), IMEI and ICCID
- the Android ID, display unique IDs and any account or advertising ID
- names the owner set: Bluetooth name, device name, user name, paired phones, Wi-Fi networks
- IP addresses, phone numbers, contacts, call logs, locations and account names
- per-install paths such as `/data/app/<package>-<random>/`

Build-wide values are fine to record: the build fingerprint, software versions, package names and screen size are the same on every unit with that firmware.

Run `scripts/check-private-data.sh` before committing. CI runs it too. It only knows the common shapes (MAC, IMEI, VIN, Android ID, IPv4), so it cannot catch a serial number: read every pasted output before it goes in.

## Adding a run

Add `runs/YYYY-MM-DD-short-topic.md` with what was run, what it showed and what changed on the unit. Runs are read-only unless the owner asked for a change, and the file says so either way. Move lasting facts into `head-unit.md` and link back to the run.
