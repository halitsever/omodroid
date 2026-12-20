---
title: Install the omodroid apps on the Omoda 5 head unit
description: How to install omodroid's app tray and wallpaper app on the Omoda 5 (2023) head unit from a Windows, macOS or Linux computer over Wi-Fi, and how to remove them.
sheet: 2
---

# Install the omodroid apps on the Omoda 5 head unit

The omodroid launcher is still planned, but two prototype apps from the project's research can be installed today. They come as one package with an installer that runs on a computer and talks to the head unit over Wi-Fi.

<p class="download"><a class="btn primary" href="https://github.com/halitsever/omodroid/releases/latest/download/omodroid-apps.zip">Download omodroid-apps.zip</a></p>

::: warning Unofficial, at your own risk
Chery and Omoda do not make or support these apps. The app tray has run on one Omoda 5 (2023) head unit; the wallpaper setup and the installers have not been tried on a unit yet. Install them with the car parked. The wallpaper setup writes to the unit's system storage, which a dealer may treat as a modification.
:::

## What is in the package

| App          | What it does                                                                                                                                    |
| ------------ | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| App tray     | A floating button over every screen. It opens the home screen, lists the apps you installed yourself, closes them and removes one when you ask. |
| Wallpaper    | Puts a picture of yours behind the Chery home screen. You drag it into place and can dim it. Experimental, with a one-time setup.               |
| Installers   | `install.cmd` for Windows, `install.sh` for macOS and Linux.                                                                                    |
| Not included | The exhaust sound app. The engine recordings it plays may not be shared.                                                                        |

Both apps follow the unit's language: English, Turkish, German, Spanish, Italian, Polish, Portuguese, Russian, Ukrainian, Arabic, Hebrew, Indonesian, Thai or Chinese.

## What you need

- A Windows, macOS or Linux computer.
- Android SDK Platform-Tools, Google's free download that contains `adb`. Get it from the [Platform-Tools page](https://developer.android.com/tools/releases/platform-tools) and unzip it into the package folder, so that `platform-tools` sits next to the installer. If `adb` is already on your computer, the installer uses it.
- A Wi-Fi network that both the head unit and the computer can join. Your phone's hotspot is the simplest.

On the unit the project inspected, ADB over Wi-Fi was already listening on port 5555 and accepted a computer without asking. Other software versions may behave differently.

## Install

1. Unzip `omodroid-apps.zip`, and unzip Platform-Tools into the same folder.
2. Connect the head unit to your phone's hotspot from its Wi-Fi settings, and connect the computer to the same hotspot.
3. Find the unit's IP address in the hotspot's list of connected devices. On an iPhone hotspot it starts with `172.20.10.`.
4. Start the installer: double-click `install.cmd` on Windows, or run `./install.sh` in a terminal on macOS or Linux. You can also pass the address, as in `./install.sh 172.20.10.5`.
5. Answer its questions. It asks before each app and before the wallpaper setup, and it gives the apps the access they need.

The app tray's button appears once it is installed. Both apps are also in the unit's app list.

## The wallpaper setup

The Chery home screen only draws its own two pictures and has no setting for a file. The wallpaper app changes those pictures through a resource overlay, the same mechanism Chery's own themes use, and Android 10 accepts such an overlay for the home screen only when a first copy sits in the unit's vendor storage.

When you say yes to the setup, the installer:

1. switches ADB to root,
2. copies one file, `OmodroidWallpaper.apk`, into `/vendor/overlay/OmodroidWallpaper/`,
3. restarts the unit and waits for it to come back,
4. turns the overlay on.

From then on the wallpaper app works by itself. Open it, pick a picture from the unit's files, drag it into place, choose how much to dim it and press Apply. Android asks you to confirm each change. Default brings back Chery's picture.

This step has only been checked on a computer so far, not on the unit. If the unit does not come back after the restart, wait a few minutes and run the installer again.

## Remove the apps

Remove either app from the unit's app settings, or from the computer:

```sh
adb connect 172.20.10.5:5555
adb uninstall dev.omodroid.overlay
adb uninstall dev.omodroid.wallpaper
```

To remove the wallpaper layer as well, press Default in the wallpaper app first, then:

```sh
adb uninstall dev.omodroid.wallpaper.launcher
adb root
adb connect 172.20.10.5:5555
adb shell "mount -o rw,remount /vendor || mount -o rw,remount /"
adb shell rm -r /vendor/overlay/OmodroidWallpaper
adb reboot
```

Replace `172.20.10.5` with your unit's address.

## If something goes wrong

| Message or problem                          | What to do                                                                                                  |
| ------------------------------------------- | ----------------------------------------------------------------------------------------------------------- |
| adb was not found                           | Unzip Platform-Tools into the package folder, next to the installer.                                        |
| Could not reach the unit over ADB           | Check that the unit is on, that both devices are on the same hotspot and that the address is right.         |
| This does not look like the Omoda 5 (2023)  | The unit runs another Android version or home screen. Stop unless you know the apps fit it.                 |
| An install fails with UPDATE_INCOMPATIBLE   | An older build signed with another key is on the unit. Remove that app first, then run the installer again. |
| The wallpaper app says the setup is missing | Run the installer again and say yes to the wallpaper setup.                                                 |

Open an [issue](https://github.com/halitsever/omodroid/issues) for anything else. Leave out your car's serial numbers and addresses.

## Keep the unit on your own network

The unit's ADB accepts any computer on the same Wi-Fi without asking. Anyone who joins that network can install apps on it or read its data. Keep the unit on your own hotspot, and do not leave it on public or shared Wi-Fi.
