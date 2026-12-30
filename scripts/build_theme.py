"""Builds the look of CogNova for a system other than plain Android 9.

    python scripts/build_theme.py APPS OUT

APPS holds that system's own apps, named after the folders in theme/ (system.apk is framework-res.apk, panel.apk is
SystemUI). Only what exists in them is taken over: a missing name is left out, and so is a text whose blanks differ,
because the app would crash when it fills them in. OUT gets one signed theme-*.apk for each app.
"""
import os
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ANDROID = "{http://schemas.android.com/apk/res/android}"
SDK = Path(os.environ.get("ANDROID_HOME") or Path(os.environ["LOCALAPPDATA"], "Android/Sdk"))
TOOLS = sorted((SDK / "build-tools").iterdir())[-1]
AAPT = str(TOOLS / "aapt2.exe")

# Android 10 and newer have a dark look of their own, so the pieces that forced one on Android 9 stay out.
# Files allows only a short list of its names to be changed there, and none of ours is on it.
LEAVE_OUT = re.compile(
    r"system:(style/.*|layout/.*|drawable/toast_frame|color/notification_.*)|panel:color/notification_.*|files:.*")

BLANK = re.compile(r"%(?:\d+\$)?[a-zA-Z]|\^\d")


def run(*command):
    done = subprocess.run([str(part) for part in command], capture_output=True, text=True, encoding="utf-8", errors="replace")
    if done.returncode:
        raise SystemExit(f"{command[0]} failed:\n{done.stdout}{done.stderr}")
    return done.stdout


def names_in(apk):
    """Every resource of an app, with its first plain text if it has one."""
    names, current = {}, None
    for line in run(AAPT, "dump", "resources", apk).splitlines():
        found = re.match(r"\s+resource 0x[0-9a-f]+ (\S+)", line)
        if found:
            current = found.group(1)
            names[current] = None
        elif current and names[current] is None:
            text = re.match(r'\s+\(\) "(.*)"', line)
            if text:
                names[current] = text.group(1)
    return names


def build(part, apps, out):
    apk = apps / f"{part.name}.apk"
    if not apk.exists():
        return f"{part.name}: not in this system"
    have, work, left = names_in(apk), out / "work" / part.name, []
    target = re.search(r"^package: name='([^']+)'", run(AAPT, "dump", "badging", apk), re.M).group(1)

    def wanted(name, text=None):
        if name not in have or LEAVE_OUT.fullmatch(f"{part.name}:{name}"):
            left.append(name)
            return False
        if text is not None and have[name] is not None and sorted(BLANK.findall(text)) != sorted(BLANK.findall(have[name])):
            left.append(name + " (blanks differ)")
            return False
        return True

    kept = 0
    for file in sorted(path for path in (part / "res").rglob("*") if path.is_file()):
        place = work / "res" / file.parent.name / file.name
        if not file.parent.name.startswith("values"):
            if not wanted(f"{file.parent.name.split('-')[0]}/{file.name.split('.')[0]}"):
                continue
            place.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(file, place)
            kept += 1
            continue
        tree = ET.parse(file)
        for entry in list(tree.getroot()):
            kind = entry.get("type", entry.tag)
            if not wanted(f"{kind}/{entry.get('name')}", entry.text or "" if kind == "string" else None):
                tree.getroot().remove(entry)
        if len(tree.getroot()):
            place.parent.mkdir(parents=True, exist_ok=True)
            tree.write(place, encoding="utf-8", xml_declaration=True)
            kept += len(tree.getroot())
    if not kept:
        return f"{part.name}: nothing fits"

    manifest = ET.parse(part / "AndroidManifest.xml")
    manifest.getroot().find("overlay").set(ANDROID + "targetPackage", target)
    manifest.write(work / "AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
    run(AAPT, "compile", "--dir", work / "res", "-o", work / "res.zip")
    run(AAPT, "link", "-o", work / "raw.apk", "-I", apps / "system.apk", "--manifest", work / "AndroidManifest.xml",
        "--min-sdk-version", "21", "--target-sdk-version", "28", "--no-resource-deduping", work / "res.zip")
    run(TOOLS / "zipalign.exe", "-p", "-f", "4", work / "raw.apk", work / "aligned.apk")
    run(TOOLS / "apksigner.bat", "sign", "--ks", ROOT / "launcher/debug.keystore", "--ks-pass", "pass:android",
        "--v4-signing-enabled", "false", "--out", out / f"theme-{part.name}.apk", work / "aligned.apk")
    return f"{part.name}: {kept} for {target}" + (f"; left out: {', '.join(sorted(set(left)))}" if left else "")


if __name__ == "__main__":
    apps, out = Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve()
    if (out / "work").exists():
        shutil.rmtree(out / "work")
    out.mkdir(parents=True, exist_ok=True)
    for old in out.glob("theme-*.apk"):
        old.unlink()
    ET.register_namespace("android", ANDROID[1:-1])
    parts = [folder for folder in sorted((ROOT / "theme").iterdir()) if (folder / "AndroidManifest.xml").exists()]
    with ThreadPoolExecutor(4) as pool:
        for line in pool.map(lambda part: build(part, apps, out), parts):
            print(line)
