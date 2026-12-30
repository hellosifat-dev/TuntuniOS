# Install on an Android device

For Android 9 or newer. No root and no unlocked bootloader.

It has only been tried on an Android 17 emulator. If you try it on a real device, please report the model
and what happened.

## Read this first

- **Do not forget a PIN or password you set.** With the child lock on and the parent PIN lost, or with the
  screen password lost, the way out is a factory reset from the recovery menu, which erases the device.
- **Keep `launcher/debug.keystore`.** Android only accepts an update signed with the same key. Without it
  you have to give up device control, uninstall and start again.

## 1. Build and install

[Build the app](../README.md#build) on a computer. On the device, turn on Developer options and USB
debugging, connect it, and run:

```powershell
adb install -r launcher\build\padforge-home.apk
```

## 2. Choose the apps

Open PadForge Home, tap **Parents**, make a PIN (or choose **Without a PIN**) and switch on the apps a child
may open. Press the Home button and choose PadForge Home as the home app.

## 3. Turn on the child lock

Without it a child can still leave PadForge.

Android only lets an app take control of a device that has **no accounts** on it. Remove them in
Settings > Accounts, or do this right after a factory reset, before signing in anywhere. Then:

```powershell
adb shell dpm set-device-owner org.padforge.home/.AdminReceiver
```

Open **Parents** and switch on **Child lock**. Then turn USB debugging off.

With the lock on:

- only the allowed apps open
- the notification panel stays shut
- apps cannot be installed or removed, and safe mode and new users are blocked
- the date and time cannot be changed
- it is still locked after a restart

## Daily time limit

**Parents** > **Daily time**: no limit, or 15 minutes to 3 hours. It works only while the child lock is on.

- counted: time with the screen on; not the parent screen or the lock screen
- counting starts when a limit is set, and starts over each day
- with 5 minutes left a message says so; at zero the apps close and the home screen says the day is done
- **Parents** > **15 more minutes today** opens them again

The day is judged by the device's date, so a device that forgets the date when its battery runs out
starts the count again.

## Switch off preinstalled apps

Optional. Cheap devices often come with updaters that send data home, factory test tools and games.
Make a list of packages like [the one for the XPad Air 6](devices/xpad-air-6.apps.txt), then, with the
child lock off and Python on the computer:

```powershell
python scripts/remove_apps.py docs/devices/xpad-air-6.apps.txt
```

Nothing is deleted. Add `--restore` to switch them back on.

## Passwords

Both are optional.

| | Asked when | Set or remove it | Without it |
|---|---|---|---|
| Screen password (Android's own) | the screen is woken, and after a restart | **Parents** > **Screen password** | anyone can pick the device up and use it; the child lock still applies |
| Parent PIN | **Parents** is opened | **Parents** > **Set a PIN**, **Change PIN** or **Remove PIN** | a child can open **Parents** and switch the lock off |

## Update

Switch the child lock off first: it blocks installing, from the computer too.

## Undo

In **Parents**, switch the child lock off, then tap **Give up device control**. The app can now be
uninstalled like any other.
