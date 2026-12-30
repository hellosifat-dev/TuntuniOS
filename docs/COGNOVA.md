# CogNova OS on a device

CogNova is a layer on a clean Android 9 system, not a build from source. It has been put on one tablet, the
[XPad Air 6](devices/xpad-air-6.md), on phhusson's treble v123 image. It needs `adb root`, so a
`userdebug` system.

**It writes to the system partition.** [Back up](BACKUP.md) first.

## Steps

1. Start the clean system and connect the device with USB debugging on.
2. Fetch the device's own framework, which the colour packages are built against:

   ```powershell
   adb pull /system/framework/framework-res.apk
   ```

3. Build and install everything:

   ```powershell
   .\scripts\apply_system.ps1 -Framework framework-res.apk -Animation bootanimation.zip
   ```

4. Restart the device.

`-Animation` is optional; `scripts/make_animation.py` makes the file. The start logo is a separate step that
depends on the maker: `scripts/make_logo.py` is for MediaTek logo partitions.

## What it changes

| Place | What |
|---|---|
| `/system/priv-app/CogNovaHome` | the home screen, chosen by its priority; the old one stays for the list of recent apps |
| `/system/product/overlay` | the look: colours for light and dark, names, and one set of icons for all built-in apps |
| `/system/bin/cognova-facts`, `/system/etc/init/cognova.rc` | read the real size of the storage and memory chips at start |
| `/system/media/bootanimation.zip` | the start animation |
| `/system/build.prop` | name, brand and version. The original is kept as `build.prop.before-cognova` |

## Browser, YouTube and learning

These two apps are not in this repository. Get them from F-Droid, compare the SHA-256 with its index, and install with `adb install`:

| App | File on f-droid.org/repo | For |
| --- | --- | --- |
| Firefox, built by F-Droid (Fennec) 162.0.1 | `org.mozilla.fennec_fdroid_1620100.apk` | today's web; the home screen shows it as Browser and hides the old one |
| GCompris 26.2 | `net.gcompris.full_260200.apk` | learning games for ages 2 to 10, without internet |

The home app adds two entries: **YouTube**, which opens the site in Firefox, and **Learn**, a page with GCompris and free sites (Khan Academy in English and Bangla, PhET, Scratch, PBS Kids, NASA Space Place). Without Firefox they open in whatever browser there is.
YouTube Kids is left out: in a mobile browser its address leads only to a page about the service.

GCompris asks for access to photos and files. Its games also work when the answer is no. It crashed once when the look was changed while it was still starting; changing it later did no harm.

## Known limits

- Clock is dark in both looks, because it draws white signs itself. Notifications are dark in both too.
- The base's own technical names (`treble`, `alps`) remain in the build fingerprint. No screen seen so far shows them.
- Built against Android 9. Another version has other names inside; the build stops when a private name is missing.
- On Android 11 (LineageOS 18.1) only the home app has been tried. It works as a normal app: `adb install`, then
  `adb shell cmd package set-home-activity codes.sifat.cognova/.HomeActivity`. The colour packages do not fit yet, and
  that image shares blocks between files, so its system partition cannot simply be made writable.
- The browser, calendar and music apps of plain Android are old and keep their own look inside. The browser is from
  2018; for today's web, install a current one.
- Settings counts memory its own way and may show what the kernel claims.
