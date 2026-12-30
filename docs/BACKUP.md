# Back up and restore the firmware

Do this before anything is unlocked or flashed. It is written for MediaTek devices and uses
[mtkclient](https://github.com/bkerler/mtkclient), which you install from its own repository.

**Status:** on 2026-12-30 a full backup of the first tablet passed the check, and a second read of
everything except `vendor` and `system` matched it byte for byte. **Restoring has not been tried.**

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

Afterwards unplug the cable and turn the device on again.

## If reads fail

On the first tablet (Windows, run with `--serialport DETECT --stock`) three things went wrong inside
the tool's serial handling, not on the device:

- **The download agent changed USB port** (`0e8d:2000` to `0e8d:2001`) a little after it started,
  while mtkclient kept writing to the old one. It did not do this every time.
- **`Cannot configure port`:** pyserial reconfigures the whole port whenever a read timeout changes,
  and the agent does not answer that while it is sending. Setting only the timeouts
  (`SetCommTimeouts`) avoids it.
- **`USB read failed mid-packet`, and files cut short at 64 KB:** `seriallib.py` waits only 0.25 s for
  the data of a packet. Letting it wait 10 s read every remaining partition.

A failed partition does not need a restart: the agent keeps running, and the partition can be read
again with `python mtk.py r <name> <file>`.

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
