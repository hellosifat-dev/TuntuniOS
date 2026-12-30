"""Writes the icons of the built-in apps into the theme packages, from the signs of the home screen.

    python scripts/make_icons.py

Run it again after a sign in home/res/drawable changes. The result is kept in theme/*/res/*-anydpi-v26.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TILE, COLOURS = "#ff282724", {"@color/paper": "#fff6f4ee", "@color/rust": "#ffe4623f"}

# theme part: (package, priority, sign, names of the icon in that app; ic_launcher is the one in LineageOS 18.1)
APPS = {
    "browser": ("org.chromium.webview_shell", 18, "ic_browser", ["drawable/ic_launcher", "mipmap/ic_launcher"]),
    "camera": ("com.android.camera2", 19, "ic_camera", ["mipmap/logo_camera_color", "mipmap/ic_launcher"]),
    "photos": ("com.android.gallery3d", 20, "ic_photos", ["mipmap/ic_launcher_gallery", "mipmap/ic_launcher_camera", "mipmap/ic_launcher"]),
    "files": ("com.android.documentsui", 16, "ic_files", ["drawable/app_icon", "drawable/launcher_icon", "mipmap/ic_launcher"]),
    "music": ("com.android.music", 21, "ic_music", ["drawable/app_music", "mipmap/ic_launcher"]),
    "calendar": ("com.android.calendar", 22, "ic_calendar", ["mipmap/ic_launcher_calendar", "mipmap/ic_launcher"]),
    "clock": ("com.android.deskclock", 14, "ic_clock", ["mipmap/ic_launcher_alarmclock", "mipmap/ic_launcher"]),
    "settings": ("com.android.settings", 11, "ic_settings", ["drawable/ic_launcher_settings", "mipmap/ic_launcher"]),
    "calculator": ("com.android.calculator2", 15, "ic_calculator", ["mipmap/ic_launcher_calculator", "mipmap/ic_launcher"]),
    "contacts": ("com.android.contacts", 23, "ic_contacts", ["mipmap/ic_contacts_launcher", "mipmap/ic_launcher"]),
    "messages": ("com.android.messaging", 24, "ic_messages", ["drawable/ic_launcher", "mipmap/ic_launcher"]),
    "email": ("com.android.email", 25, "ic_email", ["mipmap/ic_launcher_mail"]),
    "phone": ("com.android.dialer", 26, "ic_phone", ["mipmap/ic_launcher_phone", "drawable/nui_launcher_icon", "mipmap/ic_launcher"]),
    "sim": ("com.android.stk", 27, "ic_sim", ["drawable/ic_launcher_sim_toolkit", "mipmap/ic_launcher"]),
    "search": ("com.android.quicksearchbox", 28, "ic_search", ["mipmap/search_app_icon"]),
    "keyboard": ("com.android.inputmethod.latin", 13, "ic_keyboard", ["drawable/ic_launcher_keyboard"]),
    "hardware": ("me.phh.treble.app", 17, "ic_settings", ["mipmap/ic_launcher", "mipmap/ic_launcher_round"]),
    "recorder": ("org.lineageos.recorder", 29, "ic_recorder", ["mipmap/ic_launcher"]),
    "audiofx": ("org.lineageos.audiofx", 30, "ic_sound", ["mipmap/ic_launcher"]),
}

MANIFEST = '''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="codes.sifat.cognova.theme.{part}"
    android:versionCode="1"
    android:versionName="1.0">
    <overlay android:targetPackage="{package}" android:isStatic="true" android:priority="{priority}" />
    <application android:hasCode="false" android:label="CogNova look: {part}" />
</manifest>
'''


def icon(sign):
    drawing = (ROOT / f"home/res/drawable/{sign}.xml").read_text(encoding="utf-8")
    drawing = re.sub(r"<\?xml.*?\?>\s*|<!--.*?-->\s*", "", drawing, flags=re.S)
    drawing = re.sub(r'\s+xmlns:android="[^"]+"', "", drawing)
    for name, value in COLOURS.items():
        drawing = drawing.replace(name, value)
    drawing = "\n".join("            " + line if line.strip() else line for line in drawing.strip().splitlines())
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Written by scripts/make_icons.py -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background>
        <shape android:shape="rectangle">
            <solid android:color="{TILE}" />
        </shape>
    </background>
    <foreground>
        <inset android:inset="32%">
{drawing}
        </inset>
    </foreground>
</adaptive-icon>
'''


for part, (package, priority, sign, names) in APPS.items():
    folder = ROOT / "theme" / part
    folder.mkdir(parents=True, exist_ok=True)
    manifest = folder / "AndroidManifest.xml"
    if not manifest.exists():
        manifest.write_text(MANIFEST.format(part=part, package=package, priority=priority), encoding="utf-8", newline="\n")
    for name in names:
        kind, file = name.split("/")
        place = folder / "res" / f"{kind}-anydpi-v26"
        place.mkdir(parents=True, exist_ok=True)
        (place / f"{file}.xml").write_text(icon(sign), encoding="utf-8", newline="\n")
print(len(APPS), "apps")
