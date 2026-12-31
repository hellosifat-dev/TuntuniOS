# Storage encryption

A requirement: what is stored on the device is encrypted.

## What that covers

- **`/data`**: apps and their data, photos, downloads and accounts. This is what Android encrypts.
- **Not `system`, `vendor` or `boot`.** They hold the operating system, not personal data.
- An SD card is only covered if it is formatted as internal storage.

## The first tablet

The stock system was not encrypted. On the clean Android 9 system it was on from 2026-12-30: full-disk
encryption (`aes-cbc-essiv:sha256`), which is what this kernel supports. The tablet starts by itself, and
`ro.crypto.state` is `encrypted`. The Android 11 system that replaced it on the same evening began unencrypted and
is **on since 2026-12-31** ([below](#android-11)).

| 400 MB, once each | Before | After |
|---|---|---|
| Write | 35 MB/s | 110 MB/s |
| Read | 142 MB/s | 118 MB/s |

Two single runs, so only good enough to say that it is not noticeably slower.

### How it was turned on

`fstab` has `encryptable=` with a separate `metadata` partition for the key, so `fstab` was not changed.

1. Check that the system can open the data at start: `/system/etc/init/vdc.rc` must have `on defaultcrypto`.
2. Copy anything you need from the device. A failure here can cost all of `/data`.
3. As root, on the cable: `stop`, then `umount /data` until it is no longer in `/proc/mounts`.
4. `vdc --wait cryptfs enablecrypto`. It returns at once and works on in the background; progress is in
   `vold.encrypt_progress` (its number passed 100 here). The tablet restarts when it is done, after about 2 minutes
   with an almost empty partition.

The first try skipped step 3. The kernel then answered `crypt: Device lookup failed`, because `/data` was still
mounted. Nothing had been written to `/data`; the half-made key in `metadata`, a partition that was empty before,
had to be set back to zeros.

A factory reset or a rewritten `userdata` may need these steps again; that has not been tried.

### Android 11

On since 2026-12-31, at the third try, with 0.9 GB in use and everything kept: apps, settings and Wi-Fi. The disk itself no longer
shows a file system, the opened one does, and `scripts/check_device.sh` passes. What was looked at beforehand: `vdc` still has `enablecrypto`,
`vdc.rc` has `on defaultcrypto`, `fstab` still names the `metadata` partition, and that partition was empty.

`scripts/encrypt_data.sh` does all of what follows, and has a rehearsal that changes nothing. It took about a minute.

Step 3 needs more than on Android 9. The data partition is mounted in six places there (`/data`, `/data/user/0` and four
under `/data_mirror`), and all of them have to go. A script that does this must not lie on `/data` itself.

Those six are not enough. The first try, on 2026-12-31, never got `/data` free: it gave up after a minute and a half,
restarted, and nothing had been written. The shared storage is an `sdcardfs` mount over `/data/media`, shown in a dozen
places under `/mnt` and `/storage`, and while one of them is left `/data` answers "Device or resource busy". Most of
them lie under a `fuse` mount whose program is gone once the apps are stopped. So, after `stop`:

1. `umount -l` every mount of the type `fuse`
2. `umount` every mount whose source is `/data/media`
3. `umount` the six from the data partition, the deepest first

The second try let go of all of that and still found `/data` busy. `stop` ends the apps, but `tombstoned`, `keystore`,
`credstore` and `gatekeeperd` keep running with files or their working folder in `/data`. Stop them by name
(`setprop ctl.stop keystore`): a service that is only killed is started again at once. To see who is in there use
`ls -l /proc/[0-9]*/fd` and `ls -ld /proc/[0-9]*/cwd`; `find /proc -lname` finds nothing on this system.

`vold` has to stay alive, because it does the encrypting. Try the order beforehand in a copy of the mounts
(`unshare -m`, then make each one private with `mount -o private none PLACE`): there it leaves nothing mounted.

## The password is the owner's choice

As on any Android device: set a screen password and it is asked for, leave it unset and nothing is asked.
Encryption stays on either way.

A password is what makes encryption count. This tablet's preloader accepts new firmware over USB without
authentication, so without a password someone holding the tablet may be able to load a changed system
that opens the data with the default key. With one they also need the password. A short PIN can still be
guessed by someone determined.

On this tablet the key is also held in software, not in a chip (`SoftwareKeymasterDevice`), and the base system
accepts any computer over the cable while USB debugging is on. So: set a screen password, and turn USB
debugging off when you are done working on it.

## Still open

- Starting with a password asked at start-up: setting and removing a PIN works, a restart with one was not tried

CogNova shows the current state on "This tablet", Tuntuni Home on the parent screen.
