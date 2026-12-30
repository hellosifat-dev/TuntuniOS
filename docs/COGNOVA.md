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

## Known limits

- Clock is dark in both looks, because it draws white signs itself. Notifications are dark in both too.
- The base's own technical names (`treble`, `alps`) remain in the build fingerprint. No screen seen so far shows them.
- Built against Android 9. Another version has other names inside; the build stops when a private name is missing.
- The browser, calendar and music apps of plain Android are old and keep their own look inside. The browser is from
  2018; for today's web, install a current one.
- Settings counts memory its own way and may show what the kernel claims.
