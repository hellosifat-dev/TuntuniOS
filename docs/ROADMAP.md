# Roadmap

## Goals

- **For children.** A parent decides what is there; nothing else gets in the way.
- **Clean and minimal.** One calm theme, large targets, little text.
- **Private.** Device storage encrypted, no tracking, no bundled ad apps.
- **Honest about hardware.** Fast on 2 GB of memory, and it shows real numbers.
- **Reusable.** Anyone can use it on their own device or computer. Android comes first; see the [design](DESIGN.md).

## Approach for the first device

Keep the vendor's kernel and drivers, and replace what sits on top. A ROM built from source is not
planned: there is no kernel source or device tree for this tablet.

A generic system image (GSI) of Android 12 or newer is unlikely to run (kernel 3.18 without the BPF
syscall). An Android 10 `arm32_binder64` A-only GSI may be worth a try later.

## Steps

- [x] Identify the hardware and what the stock system does
- [x] Tuntuni Home 0.1: allowed apps, parent PIN, real specs
- [x] The [theme](THEME.md), applied to the home screen
- [x] [Back up](BACKUP.md) the stock firmware and check the backup (restoring not tried)
- [ ] Test Tuntuni Home on the tablet
- [x] Daily time limit (tried on an emulator)
- [x] Child lock for any Android device: allowed apps only, no notification panel, no installing
- [ ] A signed release that others can install without building
- [ ] A build script for Linux and macOS
- [ ] Clean system image: remove the data-collecting updater, ad and factory apps and the faked specs
- [x] Parent screen shows whether storage is encrypted
- [ ] [Storage encryption](ENCRYPTION.md) in that image, and check what it costs in speed
- [ ] Boot animation and wallpaper
- [ ] Unlock and flash, only after the backup has been checked
- [x] Guides for installing, contributing and adding a device
- [ ] Computers: try the app on an Android PC system, then decide about a Linux edition
