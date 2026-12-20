# Installs the omodroid apps on an Omoda 5 (2023) head unit over ADB. Usage: install.cmd [unit IP address]
param([string]$Address = "")
$ErrorActionPreference = "Continue"
Set-Location -LiteralPath $PSScriptRoot

$Tray = "dev.omodroid.overlay"
$Wallpaper = "dev.omodroid.wallpaper"
$Layer = "dev.omodroid.wallpaper.launcher"
$LayerDir = "/vendor/overlay/OmodroidWallpaper"

function Say($text) { Write-Host ""; Write-Host "== $text" }
function Fail($text) { Write-Host ""; Write-Host "Error: $text" -ForegroundColor Red; exit 1 }
function YesNo($question) { $answer = Read-Host "$question [Y/n]"; return -not ($answer -match '^[Nn]') }

$Adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $Adb -and (Test-Path "platform-tools\adb.exe")) { $Adb = (Resolve-Path "platform-tools\adb.exe").Path }
if (-not $Adb) { Fail "adb was not found. Download Android SDK Platform-Tools from https://developer.android.com/tools/releases/platform-tools, unzip it next to this script and run it again." }

if (-not $Address) {
  Write-Host "Connect the head unit and this computer to the same Wi-Fi, for example your phone's hotspot."
  Write-Host "On an iPhone hotspot its address starts with 172.20.10."
  $Address = Read-Host "Head unit IP address"
}
if (-not $Address) { Fail "No address given." }
if ($Address -notmatch ':') { $Address = "${Address}:5555" }

function AdbUnit { & $Adb -s $Address @args }
function Unit {
  $out = & $Adb -s $Address shell @args 2>$null
  if ($out) { return ($out -join "`n").Trim() }
  return ""
}
function Check($what) { if ($LASTEXITCODE -ne 0) { Fail $what } }

function Connect([int]$tries = 1) {
  for ($i = 0; $i -lt $tries; $i++) {
    & $Adb connect $Address *> $null
    $state = & $Adb -s $Address get-state 2>$null
    if ("$state".Trim() -eq "device") { return $true }
    Start-Sleep -Seconds 3
  }
  return $false
}

function WaitForBoot {
  Write-Host "Waiting for the unit to start again. This takes about a minute."
  Start-Sleep -Seconds 20
  for ($i = 0; $i -lt 60; $i++) {
    if ((Connect 1) -and ((Unit getprop sys.boot_completed) -eq "1")) { return }
    Start-Sleep -Seconds 3
  }
  Fail "The unit did not come back within four minutes. Once it is up, run this script again to finish."
}

Say "Connecting to $Address"
if (-not (Connect 3)) { Fail "Could not reach $Address over ADB. Check that the unit is on and on the same Wi-Fi, and the address." }
if ((Unit getprop ro.build.version.sdk) -ne "29" -or -not (Unit pm path com.chery.launcher)) {
  Write-Host "This does not look like the Omoda 5 (2023) head unit: Android 10 with the Chery launcher."
  if (-not (YesNo "Install anyway?")) { exit 1 }
}

if (YesNo "Install the app tray, a floating button that shows the apps you installed?") {
  Say "Installing the app tray"
  AdbUnit install -r apks\omodroid-overlay.apk; Check "The app tray did not install."
  Unit appops set $Tray GET_USAGE_STATS allow | Out-Null
  Unit appops set $Tray SYSTEM_ALERT_WINDOW allow | Out-Null
  Unit am start -n "$Tray/.AppsActivity" | Out-Null
}

function SetupLayer {
  Say "Setting up the wallpaper layer"
  AdbUnit root *> $null
  Start-Sleep -Seconds 3
  if (-not (Connect 10)) { Fail "The unit did not come back after adb root." }
  if ((Unit id -u) -ne "0") { Fail "adb root did not give root on this unit, so the wallpaper layer cannot be set up." }
  Unit mount -o 'rw,remount' /vendor | Out-Null
  if ($LASTEXITCODE -ne 0) { Unit mount -o 'rw,remount' / | Out-Null; Check "The vendor partition could not be made writable." }
  $label = ((Unit ls -Zd /vendor/overlay) -split '\s+')[0]
  Unit mkdir -p $LayerDir | Out-Null
  AdbUnit push apks\omodroid-wallpaper-overlay.apk "$LayerDir/OmodroidWallpaper.apk"; Check "The wallpaper layer could not be copied."
  Unit chmod 755 $LayerDir | Out-Null
  Unit chmod 644 "$LayerDir/OmodroidWallpaper.apk" | Out-Null
  if ($label) { Unit chcon -R $label $LayerDir | Out-Null }
  Unit sync | Out-Null
  Unit mount -o 'ro,remount' /vendor | Out-Null
  if ($LASTEXITCODE -ne 0) { Unit mount -o 'ro,remount' / | Out-Null }
  Say "Restarting the unit"
  AdbUnit reboot
  WaitForBoot
}

if (YesNo "Install the wallpaper app, which sets a picture of yours as the home screen background?") {
  Say "Installing the wallpaper app"
  AdbUnit install -r apks\omodroid-wallpaper.apk; Check "The wallpaper app did not install."
  Unit appops set $Wallpaper REQUEST_INSTALL_PACKAGES allow | Out-Null
  if (-not (Unit pm path $Layer)) {
    Write-Host "The wallpaper app needs a layer in the unit's vendor partition. Setting it up needs root over ADB, writes one file there and restarts the unit."
    Write-Host "This step is experimental. Do it only with the car parked."
    if (YesNo "Set up the wallpaper layer now?") { SetupLayer } else { Write-Host "Skipped. Run this script again to set it up later." }
  }
  if (Unit pm path $Layer) {
    Unit cmd overlay enable $Layer | Out-Null
    Unit cmd overlay set-priority $Layer highest | Out-Null
  }
}

Say "Done"
Write-Host "Open the apps from the unit's app list. To remove them, see the install guide."
