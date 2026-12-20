omodroid apps for the Omoda 5 (2023) head unit
==============================================

Unofficial, not made or supported by Chery or Omoda. Install with the car parked.

What is inside
  apks/omodroid-overlay.apk            App tray: a floating button that lists the apps you installed.
  apks/omodroid-wallpaper.apk          Wallpaper: sets a picture of yours as the home screen background.
  apks/omodroid-wallpaper-overlay.apk  The layer the wallpaper app needs, set up once by the installer.
  install.cmd                          Installer for Windows (double-click it).
  install.sh                           Installer for macOS and Linux (./install.sh).

You need
  - A computer with adb. Get Android SDK Platform-Tools from
    https://developer.android.com/tools/releases/platform-tools and unzip it into
    this folder, so that platform-tools/adb sits next to the installer.
  - The head unit and the computer on the same Wi-Fi, for example your phone's hotspot.
    The unit answers ADB on port 5555 without asking, so only use a network you trust.

Install
  1. Connect the unit and the computer to the same hotspot.
  2. Find the unit's IP address in the hotspot's list of connected devices.
     On an iPhone hotspot it starts with 172.20.10.
  3. Run install.cmd (Windows) or ./install.sh (macOS, Linux) and answer its questions.

The wallpaper layer needs root over ADB, writes one file to /vendor/overlay and restarts
the unit. That step is experimental. The full guide, with how to remove everything:
https://projects.halit.org/omodroid/install
