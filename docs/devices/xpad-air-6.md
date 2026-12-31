# XPad Air 6

Read from one unit with adb and the MediaTek preloader on 2026-12-30.

## Reported and real

| | Settings shows | Actually |
|---|---|---|
| Android | 15.0 | 9 (API 28) |
| Memory | 8 GB | 1.5 GB, of which Android can use 1.3 GB |
| Storage | 512 GB | 31.3 GB eMMC; `/data` 25.1 GB |

The kernel is part of it: `MemTotal` in `/proc/meminfo` says 1,785,856 kB, more than the chip holds. The
true figures are in the start log (`Memory: 1353480K/1557056K available`), in `/proc/iomem` (RAM from
`0x40000000` to `0xa0000000`) and in the sum of `LowTotal` and `HighTotal`. CogNova shows those, also on a
clean system, because the kernel stays the vendor's.

## Hardware

- MediaTek MT6750 (platform MT6755), 8 Cortex-A53 cores, Mali-T860
- 32-bit kernel and userspace (`armeabi-v7a`), 64-bit binder
- Kernel 3.18.119, `CONFIG_BPF_SYSCALL` off
- 800 x 1280 screen, 240 dpi
- Two SIM slots, Wi-Fi

## Software

- Build `XPad Air 6_APK_20250306-193916`, signed with `test-keys`
- Security patch 2020-11-05 (vendor 2019-01-05)
- `/data` is not encrypted in the stock system
- dm-verity is enforcing (verified boot state `green`), so a changed `system` needs it turned off
- Treble on, vendor API 28, separate `system` and `vendor`, no A/B, no `vbmeta`
- Bootloader locked, OEM unlocking supported
- Secure boot, serial link auth and download agent auth are all off in the preloader

## Things to remove

The list for `scripts/remove_apps.py`: [xpad-air-6.apps.txt](xpad-air-6.apps.txt).

- `com.adups.fota` 5.28 ("Wireless Update"). Adups' updater was
  [caught in 2016](https://www.malwarebytes.com/blog/news/2016/11/mobile-menace-monday-adups-old-and-new)
  sending SMS, contacts and call logs away. What this version sends has not been checked.
- `com.baidu.map.location`, a `com.example` auto dialer and several factory test apps
- Preloaded TikTok, Facebook, Instagram and games
- The `test-keys` signature: apps signed with those public keys can get system powers

## What has been tried

- [ ] Home app
- [ ] Child lock
- [x] Firmware backup, 2026-12-30 ([how](../BACKUP.md)); restoring not tried
- [x] Clean Android 9 system with [CogNova](../COGNOVA.md) on top, 2026-12-30
- [x] [Encrypted storage](../ENCRYPTION.md): on Android 9, 2026-12-30; on Android 11, 2026-12-31
- [x] 720p video at 30 frames, H.264 and VP9, in the hardware decoder: no frame lost in 250
- [x] Clean Android 11 system (LineageOS 18.1 GSI), 2026-12-30, and the whole CogNova layer on it, 2026-12-31
- [x] Wi-Fi joined and internet used, a picture taken with the back camera, screen turned (all on Android 11)
- [x] The front camera opens; the tablet sleeps and wakes (Android 11)
- [ ] Sound heard, a restart with a screen password set
