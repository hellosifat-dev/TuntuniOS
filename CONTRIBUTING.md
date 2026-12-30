# Contributing

- **Try it on a device** and open an issue with the model, the Android version and what worked.
- **Add a language:** copy `home/res/values/strings.xml` (CogNova) or `launcher/res/values/strings.xml` (Tuntuni Home) to `values-<code>/` beside it and translate it.
- **Add a device:** copy [docs/devices/TEMPLATE.md](docs/devices/TEMPLATE.md).
- **Never commit** firmware dumps, system images, serial numbers, IMEI numbers or keys. `.gitignore`
  covers the usual ones; read `git diff --cached` anyway.

Build with `launcher/build.ps1`, and say in your pull request what you ran it on. The
[design notes](docs/DESIGN.md) explain what keeps the app portable.
