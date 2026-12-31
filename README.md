# Tuntuni OS

A clean, calm, open source system that turns a spare device into a children's device. Android first; [the design](docs/DESIGN.md) says how far it reaches.

The name is the tailorbird (টুনটুনি, *tuntuni*), the small, clever hero of Bengali children's stories.

**Status: early.** Two editions share this repository: **CogNova OS**, a grown-up layer that runs on one tablet, on Android 11 and with encrypted storage, and **Tuntuni Home**, a home screen for children with a child lock. There is no ready image to download, only the scripts that build one. Computers are not supported yet.

বাংলায়: পড়ে থাকা বা সস্তা ডিভাইসকে বাচ্চাদের জন্য পরিষ্কার, সাধারণ আর নিরাপদ একটা ডিভাইস বানানোর ওপেন সোর্স প্রজেক্ট। আগে Android, পরে কম্পিউটার। কাজ সবে শুরু।

## CogNova OS

The grown-up edition: the same clean Android underneath, with its own start logo and animation, home screen, colours and name.

<p>
  <img src="docs/screenshots/cognova-home.png" width="200" alt="The home screen in the light look: the time, five apps and all apps">
  <img src="docs/screenshots/cognova-dark.png" width="200" alt="The same home screen in the dark look">
  <img src="docs/screenshots/cognova-tablet.png" width="200" alt="This tablet: the real size of storage and memory, and what fills them">
  <img src="docs/screenshots/cognova-bn.png" width="200" alt="The home screen in Bangla">
</p>

The home app is in English, and in Bangla when that is the language of the device.

- `home/`: the home screen (clock, five apps, a list of all apps with search), a Learn page for children, and a page with the tablet's real figures
- `theme/`: a light and a dark look for Settings, the notification panel, dialogs, keyboard and built-in apps, with one set of icons
- `system/`: what is added to the system partition, and the script that puts it there
- `scripts/build_image.sh`: puts all of it into one system image
- `scripts/check_device.sh`: looks on the device whether everything is there and working
- `scripts/encrypt_data.sh`: [encrypts](docs/ENCRYPTION.md#android-11) the storage of a running Android 11 system and keeps what is on it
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

On Linux, macOS or Git Bash, with `ANDROID_HOME` set:

```bash
TARGET=34 scripts/build_apk.sh launcher tuntuni-home
```

So far this script has only been run in Git Bash on Windows.

Needs Android 9 (API 28) or newer.

## The first device

[XPad Air 6](docs/devices/xpad-air-6.md): as sold it reports Android 15, 8 GB of memory and 512 GB of storage. It had Android 9, 1.5 GB and 32 GB. Now it runs Android 11 and shows its real numbers.

## Firmware

[Back up before you change anything](docs/BACKUP.md), and never commit or share a firmware dump. It contains the device's IMEI and calibration data, and the vendor's code is not open source. `.gitignore` excludes `backup/` and image files.

## Help

[Contributing](CONTRIBUTING.md): try it on a device, add a language or add a device.

## License

[Apache 2.0](LICENSE)
