# XPad Air 6

Read from one unit with adb and the MediaTek preloader on 2026-12-30.

## Reported and real

| | Settings shows | Actually |
|---|---|---|
| Android | 15.0 | 9 (API 28) |
| Memory | 8 GB | about 1.7 GB (MemTotal 1,785,856 kB) |
| Storage | 512 GB | 32 GB eMMC; `/data` 23 GB |

## Hardware

- MediaTek MT6750 (platform MT6755), 8 Cortex-A53 cores, Mali-T860
- 32-bit kernel and userspace (`armeabi-v7a`), 64-bit binder
- Kernel 3.18.119, `CONFIG_BPF_SYSCALL` off
- 800 x 1280 screen, 240 dpi
- Two SIM slots, Wi-Fi

## Software

- Build `XPad Air 6_APK_20250306-193916`, signed with `test-keys`
- Security patch 2020-11-05 (vendor 2019-01-05)
- `/data` is not encrypted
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
- [ ] System image
