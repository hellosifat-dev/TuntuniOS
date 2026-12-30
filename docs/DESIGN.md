# One system for many devices

The goal: anyone can turn a spare device or computer into a children's device. Tuntuni OS is built in
layers, so that most of it does not depend on the hardware.

| Layer | What it does | What it needs | State |
|---|---|---|---|
| Home app | clock, large icons, parent PIN, real specs | Android 9 or newer | tried on an emulator |
| [Child lock](INSTALL.md) | only allowed apps, no notification panel, no installing | the home app, given control once from a computer | tried on an emulator |
| System image | removes vendor apps, turns on encryption, boot animation | a build for each model, an unlocked bootloader | planned, first for the [XPad Air 6](devices/xpad-air-6.md) |

For most people the first two layers are the whole product: no root, no flashing. An image is extra, for
models that someone has done the work for.

## Computers

**Not supported yet.** Windows, macOS, ordinary Linux and iPad cannot run this app.

An Android system for PCs, such as [Bliss OS](https://blissos.org), should be able to run it. Nobody has
tried. A Linux edition would be a separate program that shares the theme and the rules, not this code.

## Rules that keep it portable

- The app has no code for any particular device. What is true about the hardware is asked of Android.
- Anything specific to one model goes in [devices/](devices/).
- No Google services, no libraries, no internet permission. It builds with the SDK command-line tools.
- Words shown on screen live in resources. A new language is one new `strings.xml`.
- Colours live in `colors.xml`, explained in [THEME.md](THEME.md).

## What stands in the way today

- People have to build the app themselves. There is no signed release to download.
- The build script is for Windows PowerShell only.
- Giving the app control needs a computer and a device with no accounts on it.
- Some makers change Android. Which devices refuse device control, or behave differently, is unknown.
