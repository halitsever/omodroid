# 2026-12-20: video in the browser

The owner reported that YouTube stutters and freezes in Firefox and asked for a fix or a better browser. The findings are summed up in [head-unit.md](../head-unit.md).

## What decodes video

```sh
adb shell dumpsys media.player
adb shell dumpsys media.resource_manager
adb shell cat /proc/cpuinfo
adb shell ls /vendor/lib64/mediadrm
```

- Hardware decoders `OMX.vpu.video_decoder.*` for AVC, HEVC, VP8, VP9, MPEG-2, MPEG-4, H.263, RealVideo and WMV. None for AV1.
- The CPU is four Cortex-A55 cores, with about 1.1 GB of the 2.9 GB of RAM free.
- `media.resource_manager` lists only the CarPlay service as ever holding a hardware video codec. Firefox (151) had not used one, so it decoded YouTube in software. YouTube tends to send AV1 to browsers that accept it, and the A55 cores cannot keep up with that.
- The only DRM plugin is ClearKey, with no Widevine, so services that need Widevine, Netflix among them, will not play.

## Options

- In Firefox, the enhanced-h264ify add-on (MIT, on addons.mozilla.org, marked compatible with Firefox for Android 120 and later) can block AV1, VP9 and VP8, so YouTube sends H.264, which the hardware decoder handles. Firefox Beta and Nightly can turn off `media.av1.enabled` in `about:config` instead.
- A Chromium browser, which plays video through Android's `MediaCodec` and so through the hardware decoders.

## Changes made on the unit

The owner chose a browser. Cromite, an open source Chromium build without Google services:

```sh
adb install arm64_ChromePublic.apk    # org.cromite.cromite 153.0.8010.37
```

- Taken from the project's GitHub release. Its SHA-256 matched the digest GitHub publishes for the asset, the signer is `CN=CromiteOrg` and the minimum SDK is 29.
- The APK is 324 MB, and the install over the hotspot took about 6.5 minutes.
- To remove it: `adb uninstall org.cromite.cromite`.
- About 15 minutes later Cromite was removed through Android's uninstall screen, the path the overlay's new Kaldır takes (0.8.0), so that flow ran end to end on the unit.

## 64-bit Firefox

The installed Firefox 151.0.4 runs as 32-bit code (`primaryCpuAbi=armeabi-v7a`) on the 64-bit cores. Mozilla publishes a build per ABI:

- `fenix-151.0.4.multi.android-arm64-v8a.apk` from `archive.mozilla.org/pub/fenix/releases/151.0.4/`, 129,579,659 bytes, SHA-256 `bc75c0496b04eff55121ff08f974ad2f7f9c603ec7d3f376f4e2f3d3e158d11b`.
- Signed by `CN=Release Engineering, O=Mozilla Corporation`, certificate SHA-256 `a78b62a5165b4494b2fead9e76a280d22d937fee6251aece599446b2ea319b04`, `native-code: 'arm64-v8a'`, version code 2016165786.
- Downloaded, not installed yet. With the same signer it installs over the 32-bit build as an update and keeps the profile.

## Not tested yet

- Whether YouTube plays smoothly in Cromite, and whether it takes a hardware decoder (`dumpsys media.resource_manager` while a video plays).
- The add-on in Firefox.
