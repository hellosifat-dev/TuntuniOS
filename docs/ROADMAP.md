# Roadmap

## Goals

- **For children.** A parent decides what is there; nothing else gets in the way.
- **Clean and minimal.** One calm theme, large targets, little text.
- **Private.** Device storage encrypted, no tracking, no bundled ad apps.
- **Honest about hardware.** Fast on 1.5 GB of memory, and it shows real numbers.
- **Reusable.** Anyone can use it on their own device or computer. Android comes first; see the [design](DESIGN.md).

## Approach for the first device

Keep the vendor's kernel and drivers, and replace what sits on top. A ROM built from source is not
planned: there is no kernel source or device tree for this tablet.

A generic system image (GSI) of Android 12 or newer is unlikely to run well (kernel 3.18 without the BPF
syscall). Android 11 still has a path for such kernels. The kernel mounts `system` as the root folder, so the
image has to be the `ab` kind for 32-bit with a 64-bit binder (`arm32_binder64-ab`, or `a64_b` in other
projects), not `A-only`. LineageOS 18.1 (Android 11) GSI, build 20240121 `a64_bvS`, starts on the tablet (2026-12-30).

## Steps

- [x] Identify the hardware and what the stock system does
- [x] Tuntuni Home 0.1: allowed apps, parent PIN, real specs
- [x] The [theme](THEME.md), applied to the home screen
- [x] [Back up](BACKUP.md) the stock firmware and check the backup (restoring not tried)
- [ ] Test Tuntuni Home on the tablet
- [x] Daily time limit (tried on an emulator)
- [x] Child lock for any Android device: allowed apps only, no notification panel, no installing
- [ ] A signed release that others can install without building
- [x] A build script for Linux and macOS (run in Git Bash so far, not on those two)
- [x] The CogNova home in Bangla as well; English stays the first language
- [ ] Clean system image: remove the data-collecting updater, ad and factory apps and the faked specs
- [x] Parent screen shows whether storage is encrypted
- [x] [Storage encryption](ENCRYPTION.md) on the clean system, and what it costs in speed
- [x] A clean Android 9 system (phhusson treble v123, no Google apps) starts on the tablet
- [x] An Android 11 system (LineageOS 18.1 GSI) starts on the tablet; Wi-Fi, the back camera and rotation work
- [x] On Android 11 the front camera opens
- [ ] On Android 11: sleep
- [x] The whole [CogNova](COGNOVA.md) layer on Android 11: written to the tablet with the data kept, it starts, and `scripts/check_device.sh` passes
- [x] Mended after that and running on the tablet: home 1.5 ("This tablet" did not open from the list of all apps) and the colours of the Privacy and Location signs in Settings
- [ ] The new image with both in it, started on a tablet
- [ ] Storage encryption on Android 11: two tries stopped before writing anything, because the shared storage and four system services kept the data partition busy; both mended and rehearsed, to be tried again
- [x] A current browser (Brave, or Firefox) and learning apps for children (GCompris, and a Learn page with free sites)
- [x] YouTube and the learning sites tried in Firefox, with the internet of a computer over USB
- [x] YouTube in Brave on Android 11 over the tablet's own Wi-Fi: the picture plays and sound goes to the output
- [ ] The sound by ear
- [x] Its own identity on top of that system, in the manner of
  [Pocket Linux](https://github.com/hellosifat-dev/pocketlinux-m13): boot logo, start animation, name and
  version, wallpaper, and a page with the real state of the device. Grown-up in look, simple to use by touch.
  See [CogNova](COGNOVA.md)
- [x] A light and a dark look
- [x] Guides for installing, contributing and adding a device
- [ ] Computers: try the app on an Android PC system, then decide about a Linux edition
