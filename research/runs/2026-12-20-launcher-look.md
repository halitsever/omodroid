# 2026-12-20: launcher look for our apps

The owner asked for every app made for the unit to look like the built-in Chery launcher, so that nothing in the car looks out of place. They also asked for a home button on the overlay, then for the overlay to be a single floating button that opens a small menu with Ana sayfa and Uygulamalar.

## Where the look comes from

The launcher's resources were decoded with jadx. The values below come from its layouts, styles and tile images.

```sh
adb pull /system/priv-app/launcher/launcher.apk
jadx --no-src -d launcher-res launcher.apk
```

| Item           | Value                                                                                                                                                                                                                                                                                                                                     |
| -------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Window         | The theme asks for the system wallpaper behind a transparent window, but the unit has no wallpaper service (`dumpsys wallpaper`: `Can't find service`). `MainActivity` sets its own picture instead: `bg_1` or `bg_2`, 1920 × 720, chosen by the system setting `com.chery.launcher.wallpaper` (`bg_right_*` on right-hand-drive layouts) |
| Grid           | `DraggableViewPager`, 1520 dp wide, 300 dp from the left (past the 235 dp left bar), 94 dp from the top, 34 dp left padding, 5 × 2                                                                                                                                                                                                        |
| Tile cell      | 180 dp high: a 160 px image, then the label 12 dp below                                                                                                                                                                                                                                                                                   |
| Tile image     | A 140 px rounded square inset 10 px in a 160 px image, about 31 px corners, a vertical gradient and a white glyph                                                                                                                                                                                                                         |
| Tile states    | Separate images for normal, pressed and activated                                                                                                                                                                                                                                                                                         |
| Label          | 36 sp white, at most two lines and 270 dp wide, line spacing −4 dp; 60% white when pressed, `#666666` when activated                                                                                                                                                                                                                      |
| Popup          | Solid `#20222E` panel                                                                                                                                                                                                                                                                                                                     |
| Popup buttons  | 220 × 64 px with a 50% white outline, filled 50% white when pressed; the long accent button is cyan `#01F0E0`                                                                                                                                                                                                                             |
| Page indicator | 20 dp high, 40 dp above the bottom                                                                                                                                                                                                                                                                                                        |

Tile gradients, sampled near the top and bottom of each image:

| Tile                         | Top       | Bottom    |
| ---------------------------- | --------- | --------- |
| Medya                        | `#E9464A` | `#F8605E` |
| Yerel Ayarlar                | `#4D76BA` | `#7D8AA4` |
| Araba Ayarları               | `#3099FF` | `#0246FF` |
| Görseller                    | `#6EDCFF` | `#315EFF` |
| Elektronik Kullanım Kılavuzu | `#8554D3` | `#9E6DEC` |
| Sistem Güncellemesi          | `#FA900F` | `#FFD079` |

## Changes made on the unit

```sh
adb install -r omodroid-overlay.apk    # overlay test app 0.5.0, 0.6.0, then 0.7.0 to 0.9.1
adb install -r -g exhaust-sound.apk    # Egzoz Sesi 1.2.0, then 1.4.1 to 1.7.2
```

### Overlay test app

- The app list uses the launcher's grid position and five columns. Each app is drawn as a launcher tile: an adaptive icon fills the rounded square, any other icon sits on the Yerel Ayarlar gradient. Uygulamaları kapat (Hepsini kapat until 0.7.2) and Kapat are outline buttons like the launcher's popup buttons. From 0.7.2 they grow past 220 dp to keep their text on one line. The red ✕ badge for closing an app stays.
- The app's own icon is a tile with the Araba Ayarları gradient.
- 0.7.0 renames the app and its list from Diğer uygulamalar to Kullanıcı Uygulamaları, at the owner's request.
- 0.8.0 adds uninstalling: a long press on an app opens a popup with Kaldır under its tile, then a dialog asks "… kaldırılsın mı?" with İptal and a red Kaldır. Android then shows its own uninstall confirmation, since only a privileged app may remove another without it.
- 0.8.1 lines the list title up with the first tile's icon and sets it at 40 sp. After a restart the overlay came up about 13 seconds after the launcher: boot completed reaches its receivers one at a time and about 38 apps wait for it. The overlay's receiver now asks for priority 999 to be among the first. After the next restart its process started right after the launcher's, judged by process start order.
- 0.9.0 adds the owner's recently used apps to the menu, right of Ana sayfa and Uygulamalar behind a thin divider, as up to five launcher tiles in the same 120 dp size. They come from usage events since boot, newest first, and leave out the launcher and apps closed from the overlay since. A tile opens the app where it was; a red ✕ in a 56 dp touch area closes it, going home first when that app is in front, since an app in front cannot be killed. The menu then narrows and stays centred on the button, and its timeout is 8 seconds. 0.9.1 leaves Chery's apps out, at the owner's request: they come to the front on their own and filled the row. Not seen on screen yet.
- 0.5.0 put a home button above the list button. 0.6.0 replaces both with one round button, styled like the round buttons on the Chery left bar. A tap opens a menu over it with Ana sayfa and Uygulamalar as launcher tiles on the popup colour. A touch anywhere else, or 6 s without one, closes it. The button still drags and keeps its place, and starts at the middle of the right edge, clear of the list's buttons.
- Ana sayfa shows both side bars again, whoever hid them (0.7.1), and sends the HOME intent, which only the Chery launcher answers.
- The menu is a second overlay window with `FLAG_NOT_TOUCH_MODAL` and `FLAG_WATCH_OUTSIDE_TOUCH`, so a touch outside it reaches the app underneath and arrives at the menu as `ACTION_OUTSIDE`.

### Background

0.5.0 and 1.2.0 asked for the wallpaper like the launcher's theme does and got black, since there is no wallpaper service. Overlay 0.7.0 and Egzoz Sesi 1.4.1 read `com.chery.launcher.wallpaper` from `Settings.System` and load the matching `bg_1` or `bg_2` from the launcher's own resources at runtime (`getResourcesForApplication`), so the picture is not copied into either app and follows the setting. The window background is the picture's dark navy, `#10121D`, until it loads.

### Egzoz Sesi

- The on/off switch is a launcher tile with the exhaust glyph: the Sistem Güncellemesi gradient when on, Yerel Ayarlar when off, with "Egzoz sesi açık" or "kapalı" under it at 36 sp.
- Beside it: the speed at 96 sp, and the engine speed and virtual gear below it, or a note while GPS has no fix.
- The app icon is the same orange tile. From 1.7.1, at the owner's request, both are a rev counter over a sound level, drawn as bold white shapes with a faded red zone like the launcher's own icons, on an orange to red gradient (`#FF6B3D` to `#D91E3C`) that no launcher tile uses. 1.7.2 draws it at 80% for the margin the launcher's icons keep around their shapes.
- 1.5.0 hides the left bar while the app is in front and shows it again when it leaves, through the same SystemUI binder as the overlay. Hiding sets the bar's view to `GONE` and its window's width to 0, so the app's window takes the full 1,920 px.
- With the left bar gone, the launcher picture's lit planet edge, drawn to sit under the bar at about 140 to 280 px, looked like a bar still on screen. 1.5.1 draws the picture from 300 px in, cropped to fill the screen.

## Results

- After each install the overlay service came back on its own, its window was on screen and the crash buffer stayed empty.
- With 0.5.0 the two round buttons sat in the top right corner over the launcher, next to the launcher's own tiles.
- Egzoz Sesi 1.2.0 started its foreground service, requested GPS updates and took audio focus.

## Not tested yet

- The cropped background and the wider outline buttons as seen on the unit.
- The 0.6.0 menu, the restyled app list, the borrowed background and the Egzoz Sesi screen as seen on the unit.
