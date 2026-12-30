# PadForge

A clean, calm, child-friendly system for cheap Android tablets, built around what the hardware really has.

**Status: early.** There is a first home screen app and research on one tablet. There is no flashable system image yet.

বাংলায়: সস্তা Android ট্যাবকে বাচ্চাদের জন্য পরিষ্কার, সাধারণ আর নিরাপদ একটা ডিভাইস বানানোর ওপেন সোর্স প্রজেক্ট। কাজ সবে শুরু।

## PadForge Home

A small home screen app (`launcher/`), in English and Bangla:

- a clock and large tiles, showing only the apps a parent has allowed
- a parent screen behind a PIN, stored as a salted PBKDF2 hash
- the device's real memory and storage, read from the kernel

**It is not a lock yet.** A child can still reach Android settings from the notification shade, and there is no time limit. Both are on the [roadmap](docs/ROADMAP.md). Version 0.1 compiles; it has not been tested on a device.

### Build

Windows PowerShell, a JDK (11 or newer) and the Android SDK. No Gradle and no downloads.

```powershell
.\launcher\build.ps1
```

```powershell
adb install -r launcher\build\padforge-home.apk
```

Runs on Android 9 (API 28) and newer.

## The first device

[XPad Air 6](docs/DEVICE.md): it reports Android 15, 8 GB of memory and 512 GB of storage. It has Android 9, about 2 GB and 32 GB.

## Firmware

Never commit or share a firmware dump. It contains the device's IMEI and calibration data, and the vendor's code is not open source. `.gitignore` excludes `backup/` and image files.

## License

[Apache 2.0](LICENSE)
