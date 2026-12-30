# Storage encryption

A requirement: what is stored on the device is encrypted.

## What that covers

- **`/data`**: apps and their data, photos, downloads and accounts. This is what Android encrypts.
- **Not `system`, `vendor` or `boot`.** They hold the operating system, not personal data.
- An SD card is only covered if it is formatted as internal storage.

## The first tablet

The stock system is **not encrypted** (`ro.crypto.state` is `unencrypted`). Android 9 has full-disk
encryption, and file-based encryption where the kernel and vendor partition support it. Which one this
tablet's `fstab` allows is not known yet; it will be read from the firmware backup.

The plan is to turn it on in the PadForge image, at first boot, with `forceencrypt=` or `fileencryption=`
on the `userdata` line of `fstab`. Turning it on in the stock system now would be lost, because unlocking
the bootloader erases `/data`.

## The password is the owner's choice

As on any Android device: set a screen password and it is asked for, leave it unset and nothing is asked.
Encryption stays on either way.

A password is what makes encryption count. This tablet's preloader accepts new firmware over USB without
authentication, so without a password someone holding the tablet may be able to load a changed system
that opens the data with the default key. With one they also need the password. A short PIN can still be
guessed by someone determined.

## Still open

- Full-disk or file-based, decided by what the tablet supports
- How much slower storage gets on this processor: to be measured

PadForge Home shows the current state on the parent screen.
