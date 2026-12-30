"""Puts the CogNova OS start picture into a copy of a MediaTek logo partition.

Usage: make_logo.py LOGO_IN LOGO_OUT INTER_BOLD.woff2 [picture.png]

The partition holds zlib-packed BGRA pictures behind a table of offsets. Every picture equal to the
first one, the start picture, is replaced. Nothing else moves: the new picture has to fit in the space
of the old one, so its soft edges are cut down to a few shades. Draws with a headless Chromium browser (Edge or Chrome; set BROWSER to choose).
"""
import base64
import math
import os
import struct
import subprocess
import sys
import tempfile
import zlib

WIDTH, HEIGHT = 1280, 800  # the tablet keeps its start pictures lying down
HEAD = 512
TEETH, TOP, ROOT, HOLE = 10, 46, 38, 26  # the cog of Pocket Linux, in a field of 100 x 100


def page(font):
    points = []
    for tooth in range(TEETH):
        for share, radius in ((0.16, ROOT), (0.30, TOP), (0.62, TOP), (0.76, ROOT)):
            angle = 2 * math.pi * (tooth + share) / TEETH
            points.append(f"{50 + radius * math.cos(angle):.2f},{50 + radius * math.sin(angle):.2f}")
    star = "".join(
        f"M{50 - 17 * math.cos(a):.2f},{50 - 17 * math.sin(a):.2f}L{50 + 17 * math.cos(a):.2f},{50 + 17 * math.sin(a):.2f}"
        for a in map(math.radians, (-90, -30, 30)))
    data = base64.b64encode(open(font, "rb").read()).decode()
    return f"""<!doctype html><meta charset=utf-8><style>
@font-face {{ font-family: Inter; font-weight: 700; src: url(data:font/woff2;base64,{data}) }}
html, body {{ margin: 0; background: #141414; overflow: hidden }}
body {{ width: {WIDTH}px; height: {HEIGHT}px; display: flex; flex-direction: column; align-items: center;
  justify-content: center; font: 700 76px/1 Inter; letter-spacing: -.03em; color: #f6f4ee }}
svg {{ width: 236px; margin-bottom: 52px }} b {{ color: #cc4628 }}
</style><svg viewBox="0 0 100 100"><polygon points="{' '.join(points)}" fill="#f6f4ee"/>
<circle cx="50" cy="50" r="{HOLE}" fill="#141414"/>
<path d="{star}" stroke="#cc4628" stroke-width="6.8" stroke-linecap="round" fill="none"/></svg>
<div>CogNova <b>OS</b></div>"""


def browser():
    places = [os.environ.get("BROWSER", ""),
              r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
              r"C:\Program Files\Google\Chrome\Application\chrome.exe",
              "/usr/bin/chromium", "/usr/bin/google-chrome"]
    for place in places:
        if place and os.path.exists(place):
            return place
    sys.exit("no Edge, Chrome or Chromium found; set BROWSER")


def pixels(png):
    """The rows of an 8-bit RGB or RGBA PNG as BGRA."""
    data = open(png, "rb").read()
    pos, packed = 8, b""
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        if kind == b"IHDR":
            width, height, depth, colour, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert (width, height, depth, interlace) == (WIDTH, HEIGHT, 8, 0) and colour in (2, 6)
        elif kind == b"IDAT":
            packed += body
        pos += length + 12
    step = 3 if colour == 2 else 4
    raw, line = zlib.decompress(packed), WIDTH * step
    above, out = bytearray(line), bytearray()
    for y in range(HEIGHT):
        start = y * (line + 1)
        kind, row = raw[start], bytearray(raw[start + 1:start + 1 + line])
        for x in range(line):
            a = row[x - step] if x >= step else 0
            b, c = above[x], above[x - step] if x >= step else 0
            if kind == 1:
                row[x] = (row[x] + a) & 255
            elif kind == 2:
                row[x] = (row[x] + b) & 255
            elif kind == 3:
                row[x] = (row[x] + (a + b) // 2) & 255
            elif kind == 4:
                p = a + b - c
                near = min((abs(p - a), 0, a), (abs(p - b), 1, b), (abs(p - c), 2, c))[2]
                row[x] = (row[x] + near) & 255
        for x in range(0, line, step):
            out += bytes((row[x + 2], row[x + 1], row[x], 255))
        above = row
    return bytes(out)


def fewer_shades(picture, steps=8):
    """Snaps every colour to one of a few steps between the ground and white or orange."""
    ground, seen = (0x14, 0x14, 0x14), {}

    def snap(colour):
        best = None
        for ink in ((0xEE, 0xF4, 0xF6), (0x28, 0x46, 0xCC)):  # BGR
            along = sum((c - g) * (i - g) for c, g, i in zip(colour, ground, ink))
            share = max(0, min(1, along / sum((i - g) ** 2 for g, i in zip(ground, ink))))
            share = round(share * steps) / steps
            near = tuple(round(g + (i - g) * share) for g, i in zip(ground, ink))
            miss = sum((a - b) ** 2 for a, b in zip(colour, near))
            if best is None or miss < best[0]:
                best = (miss, near)
        return bytes(best[1]) + b"\xff"

    out = bytearray()
    for i in range(0, len(picture), 4):
        colour = picture[i:i + 4]
        if colour not in seen:
            seen[colour] = snap(colour)
        out += seen[colour]
    return bytes(out)


def main(source, target, font, picture=None):
    picture = os.path.abspath(picture or target + ".png")
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        html = os.path.join(folder, "logo.html")
        with open(html, "w", encoding="utf-8") as file:
            file.write(page(font))
        subprocess.run([browser(), "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                        f"--user-data-dir={folder}/profile", f"--window-size={WIDTH},{HEIGHT}",
                        "--virtual-time-budget=2000", f"--screenshot={picture}", "file:///" + html.replace("\\", "/")],
                       check=True, capture_output=True, timeout=60)
    new = fewer_shades(pixels(picture))

    data = bytearray(open(source, "rb").read())
    magic, size, name = struct.unpack("<II32s", data[:40])
    assert magic == 0x58881688 and name.startswith(b"logo"), "not a MediaTek logo partition"
    count, total = struct.unpack("<II", data[HEAD:HEAD + 8])
    offsets = list(struct.unpack(f"<{count}I", data[HEAD + 8:HEAD + 8 + 4 * count])) + [total]
    old = [zlib.decompress(data[HEAD + offsets[i]:HEAD + offsets[i + 1]]) for i in range(count)]
    assert len(old[0]) == len(new), "the start picture has another size"
    blob, changed = zlib.compress(new, 9), []
    for i in range(count):
        if old[i] == old[0]:
            start, room = HEAD + offsets[i], offsets[i + 1] - offsets[i]
            if len(blob) > room:
                sys.exit(f"the new picture takes {len(blob)} bytes, there is room for {room}")
            data[start:start + room] = blob + bytes(room - len(blob))
            changed.append(i)
    check = [zlib.decompressobj().decompress(data[HEAD + offsets[i]:HEAD + offsets[i + 1]]) for i in range(count)]
    assert all(check[i] == (new if i in changed else old[i]) for i in range(count))
    with open(target, "wb") as file:
        file.write(data)
    print(f"replaced pictures {changed}: {len(blob)} bytes each; {len(data)} bytes written to {target}")


if __name__ == "__main__":
    main(*sys.argv[1:])
