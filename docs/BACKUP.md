# Back up and restore the firmware

Do this before anything is unlocked or flashed. It is written for MediaTek devices and uses
[mtkclient](https://github.com/bkerler/mtkclient), which you install from its own repository.

**Status:** not finished on the first tablet yet, and restoring has not been tried. The check script
has been tested on made-up backups.

**The backup is private.** It holds the device's IMEI and calibration data. Never commit or share it.

## Take it

Charge the device first. It may not charge while the tool is reading it. Then, from the mtkclient
folder:

```powershell
python mtk.py rl backup --skip userdata,cache
```

```powershell
python mtk.py rf backup/boot1.bin --parttype boot1
```

```powershell
python mtk.py rf backup/boot2.bin --parttype boot2
```

`userdata` is left out: it is your files, and unlocking the bootloader erases it anyway. `boot1` holds
the preloader, the first code the device runs.

## Check it

The tool can report success after failing to read a partition. From this repository:

```powershell
python scripts/verify_backup.py path\to\backup
```

It compares every file with the partition table and records a SHA-256 hash of each. Go on only if it
says `PASS`. Copy the folder to a second disk.

## Restore

Write back only what was changed. For the system and boot partitions:

```powershell
python mtk.py w boot,vendor,system backup/boot.bin,backup/vendor.bin,backup/system.bin
```

Never write `nvram`, `nvdata`, `protect1`, `protect2` or `proinfo` from another device: they are what
makes this one itself.

After a restore, erase user data from the recovery menu.
