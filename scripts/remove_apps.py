"""Switch off the preinstalled apps named in a list, or switch them back on.

    python scripts/remove_apps.py docs/devices/xpad-air-6.apps.txt
    python scripts/remove_apps.py docs/devices/xpad-air-6.apps.txt --restore

Nothing is deleted and no root is needed: each app is disabled for the main user with Android's
own `pm disable-user`. Needs adb, with USB debugging on.
"""
import argparse
import os
import shutil
import subprocess
import sys


def find_adb():
    sdk = os.environ.get("ANDROID_HOME")
    local = os.environ.get("LOCALAPPDATA")
    if not sdk and local:
        sdk = os.path.join(local, "Android", "Sdk")
    name = "adb.exe" if os.name == "nt" else "adb"
    bundled = os.path.join(sdk or "", "platform-tools", name)
    return shutil.which("adb") or (bundled if os.path.isfile(bundled) else None)


def main():
    parser = argparse.ArgumentParser(description="Switch preinstalled apps off, or back on.")
    parser.add_argument("list", help="file with one package name per line; # starts a comment")
    parser.add_argument("--restore", action="store_true", help="switch the listed apps back on")
    parser.add_argument("--serial", help="which device, if more than one is connected")
    parser.add_argument("--adb", default=find_adb(), help="path of adb")
    args = parser.parse_args()
    if not args.adb:
        parser.error("adb was not found; pass its path with --adb")

    def shell(*command):
        device = ["-s", args.serial] if args.serial else []
        done = subprocess.run([args.adb, *device, "shell", *command], capture_output=True, text=True)
        return done.returncode, (done.stdout + done.stderr).strip()

    def packages(*flags):
        code, output = shell("pm", "list", "packages", *flags)
        if code:
            sys.exit("adb did not answer: " + output)
        return {line.split(":", 1)[1].strip() for line in output.splitlines() if ":" in line}

    with open(args.list, encoding="utf-8") as file:
        wanted = [line.split("#")[0].strip() for line in file]
    installed, off = packages(), packages("-d")

    failed = 0
    for name in filter(None, wanted):
        if name not in installed:
            print("not here     " + name)
        elif (name in off) != args.restore:
            print("already %s  %s" % ("on " if args.restore else "off", name))
        else:
            command = ("pm", "enable", name) if args.restore else ("pm", "disable-user", "--user", "0", name)
            code, output = shell(*command)
            if code == 0 and "new state:" in output:
                print("%s          %s" % ("on " if args.restore else "off", name))
            else:
                failed += 1
                print("FAILED       %s: %s" % (name, output.splitlines()[0] if output else code))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
