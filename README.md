# Tuntuni OS

A clean, calm, open source system that turns a spare device into a children's device. Android first; [the design](docs/DESIGN.md) says how far it reaches.

The name is the tailorbird (টুনটুনি, *tuntuni*), the small, clever hero of Bengali children's stories.

**Status: early.** There is a home screen app with a child lock, and research on one tablet. There is no flashable system image yet, and computers are not supported yet.

বাংলায়: পড়ে থাকা বা সস্তা ডিভাইসকে বাচ্চাদের জন্য পরিষ্কার, সাধারণ আর নিরাপদ একটা ডিভাইস বানানোর ওপেন সোর্স প্রজেক্ট। আগে Android, পরে কম্পিউটার। কাজ সবে শুরু।

## CogNova OS

The grown-up edition: the same clean Android underneath, with its own start logo and animation, home screen, colours and name.

- `home/`: the home screen (clock, five apps, a list of all apps with search), a Learn page for children, and a page with the tablet's real figures
- `theme/`: a light and a dark look for Settings, the notification panel, dialogs, keyboard and built-in apps, with one set of icons
- `system/`: what is added to the system partition, and the script that puts it there
- `scripts/make_logo.py`, `scripts/make_animation.py`: the start logo and animation

[How to put it on a device](docs/COGNOVA.md)

## Tuntuni Home

A small home screen app (`launcher/`), in English and Bangla:

<p>
  <img src="docs/screenshots/home.png" width="300" alt="The home screen: a clock face, a greeting and four large app icons">
  <img src="docs/screenshots/home-bn.png" width="300" alt="The same home screen in Bangla">
</p>

- a clock face a child can learn to read, and large icons for only the apps a parent has allowed
- a parent screen behind a number pad PIN, stored as a salted PBKDF2 hash
- passwords only if you want them: the parent PIN and the screen password are both [optional](docs/INSTALL.md#passwords)
- the device's real memory and storage, read from the kernel, and whether storage is [encrypted](docs/ENCRYPTION.md)
- a child lock: only the allowed apps, no notification panel, no installing, also after a restart
- a [daily time limit](docs/INSTALL.md#daily-time-limit): the apps close when the day's minutes are used
- one plain [theme](docs/THEME.md), in portrait and landscape

**The lock has to be set up once from a computer**: see [install](docs/INSTALL.md), and read its warnings first. Version 0.1 has been tried on an Android 17 emulator, not yet on a real device or on Android 9.

### Build

Windows PowerShell, a JDK (11 or newer) and the Android SDK. No Gradle and no downloads.

```powershell
.\launcher\build.ps1
```

```powershell
adb install -r launcher\build\tuntuni-home.apk
```

Needs Android 9 (API 28) or newer.

## The first device

[XPad Air 6](docs/devices/xpad-air-6.md): it reports Android 15, 8 GB of memory and 512 GB of storage. It has Android 9, 1.5 GB and 32 GB.

## Firmware

[Back up before you change anything](docs/BACKUP.md), and never commit or share a firmware dump. It contains the device's IMEI and calibration data, and the vendor's code is not open source. `.gitignore` excludes `backup/` and image files.

## Help

[Contributing](CONTRIBUTING.md): try it on a device, add a language or add a device.

## License

[Apache 2.0](LICENSE)
