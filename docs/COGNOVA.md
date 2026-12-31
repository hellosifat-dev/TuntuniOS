# CogNova OS on a device

CogNova is a layer on a clean Android system, not a build from source. It has been put on one tablet, the
[XPad Air 6](devices/xpad-air-6.md): first on Android 9 (phhusson's treble v123 image), and since 2026-12-31 on
Android 11 (LineageOS 18.1), which is what it runs now. It needs `adb root`, so a `userdebug` system.

**It writes to the system partition.** [Back up](BACKUP.md) first.

## Android 9: install it on the running system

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

## Android 11: build one image instead

The system image of LineageOS 18.1 shares blocks between files, so the installer above cannot write to it. The layer
goes into the image on a computer, and the image is written to the device once:

1. `scripts/build_theme.py APPS OUT` builds the look against that system's own apps (`APPS` holds copies of them, named
   as in the script). Names that system does not have are left out and listed.
2. `scripts/build_image.sh BASE.raw.img OUT BOOTANIMATION.zip NEW.raw.img` (Linux or WSL) makes the copy larger, undoes
   the sharing, puts everything in, and checks the file system and every file it wrote.
3. After the first start, `scripts/check_device.sh`, run on the device as root, says what is there and what is missing.

The new image no longer shares blocks, so a later change to one file needs no new image: as root, `mount -o remount,rw /`,
copy the file beside the old one, give it the same owner, mode and `chcon` label, rename it over the old one, restart.

## What it changes

| Place | What |
|---|---|
| `/system/priv-app/CogNovaHome` | the home screen, chosen by its priority; the old one stays for the list of recent apps |
| `/system/product/overlay` | the look: colours for light and dark, names, and one set of icons for all built-in apps |
| `/system/bin/cognova-facts`, `/system/etc/init/cognova.rc` | read the real size of the storage and memory chips at start |
| `/system/media/bootanimation.zip` | the start animation |
| `/system/build.prop` | name, brand and version. The original is kept as `build.prop.before-cognova` |

## Browser, YouTube and learning

These apps are not in this repository. Get them from the place named, compare the SHA-256 with the one published there, and install with `adb install`:

| App | File | For |
| --- | --- | --- |
| Brave 1.101.68, needs Android 10 | `BraveMonoarm.apk`, github.com/brave/brave-browser releases | today's web, with ads blocked; the home screen shows it as Browser and hides the old one |
| Firefox, built by F-Droid (Fennec) 162.0.1 | `org.mozilla.fennec_fdroid_1620100.apk`, f-droid.org/repo | the same for older Android; used when Brave is not there |
| GCompris 26.2 | `net.gcompris.full_260200.apk`, f-droid.org/repo | learning games for ages 2 to 10, without internet |

The home app adds two entries: **YouTube**, which opens the site in Brave or Firefox, and **Learn**, a page with GCompris and free sites (Khan Academy in English and Bangla, PhET, Scratch, PBS Kids, NASA Space Place). Without either they open in whatever browser there is.
YouTube Kids is left out: in a mobile browser its address leads only to a page about the service.

GCompris asks for access to photos and files. Its games also work when the answer is no. It crashed once when the look was changed while it was still starting; changing it later did no harm.

## When you are done working on it

Switch **Rooted debugging** and **USB debugging** off in the developer options. These base systems let any computer in
over the cable while USB debugging is on, without asking on the screen. [Encrypt the storage](ENCRYPTION.md) and set a
screen password if anything private will be on it.

## Known limits

- Both base systems are signed with public test keys (Android 11 says so in a notice). An app signed with the same keys
  can get system powers, so install apps only from places you trust.

- Clock is dark in both looks, because it draws white signs itself. Notifications are dark in both too.
- The base's own technical names (`treble`, `alps`) remain in the build fingerprint. No screen seen so far shows them.
- In Bangla, the names the look gives to parts of Android itself stay as Android translated them. The home app has its own.
- Built against Android 9 and Android 11. Another version has other names inside; the build stops when a private name is missing.
- On Android 10 and newer only an app that comes with the system may change between light and dark. Installed as a
  normal app, the home app opens Android's own display settings instead.
- The browser, calendar and music apps of plain Android are old and keep their own look inside. The browser is from
  2018; for today's web, install a current one.
- Settings counts memory its own way and may show what the kernel claims.
