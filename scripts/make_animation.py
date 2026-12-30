"""Draws the CogNova OS start animation and packs it as an Android bootanimation.zip.

Usage: make_animation.py OUT.zip INTER_BOLD.woff2 MONO.woff2 [--turn 0|90|270] [--sheet FOLDER]

It takes over from the start picture of make_logo.py: the cog begins to turn where that picture left
it and moves aside, the name is typed, "by Sifat" slides in and the headline rises line by line. Then
two seconds repeat until Android is ready: the cog turns by one tooth, a light runs along the rule.

The pictures are drawn lying down, 1280 x 800. On a tablet whose panel is upright, --turn turns them
into 800 x 1280. --sheet also writes a few of them, not turned, to look at.
Draws with a headless Chromium browser (Edge or Chrome; set BROWSER to choose).
"""
import argparse
import base64
import os
import re
import subprocess
import tempfile
import zipfile

from make_logo import browser

FPS, INTRO, LOOP = 15, 78, 30  # frames
# the loop keeps every frame in graphics memory, 4 MB each, so it stays short

SCRIPT = r"""
const W = 1280, H = 800, FPS = %(fps)d, INTRO = %(intro)d, LOOP = %(loop)d, TURN = %(turn)d;
const INK = [20, 20, 20], PAPER = [246, 244, 238], RUST = [204, 70, 40], MUTED = [139, 136, 128], RULE = [46, 45, 42];
const TEETH = 10, NAME = 'CogNova', LEFT = 96, RIGHT = 700;
const HEADLINE = [['A calm home', ''], ['for everything', ''], ['you ', 'create']];
const ease = x => 1 - (1 - Math.min(1, Math.max(0, x))) ** 3;
const smooth = x => { x = Math.min(1, Math.max(0, x)); return x * x * (3 - 2 * x); };
const mix = (a, b, t) => { t = Math.min(1, Math.max(0, t)); return `rgb(${a.map((v, i) => Math.round(v + (b[i] - v) * t))})`; };
const canvas = document.createElement('canvas'); canvas.width = W; canvas.height = H;
const c = canvas.getContext('2d');
const turned = document.createElement('canvas');
turned.width = TURN ? H : W; turned.height = TURN ? W : H;
const t2 = turned.getContext('2d');

function text(s, x, y, font, colour, track = 0) {
  c.font = font; c.fillStyle = colour; c.letterSpacing = track + 'px'; c.fillText(s, x, y);
  return x + c.measureText(s).width;
}
function star(x, y, radius, turn, width, colour, arms = 6) {
  c.strokeStyle = colour; c.lineWidth = width; c.lineCap = 'round'; c.beginPath();
  for (let k = 0; k < arms / 2; k++) {
    const a = (turn + 360 / arms * k) * Math.PI / 180;
    c.moveTo(x - radius * Math.cos(a), y - radius * Math.sin(a));
    c.lineTo(x + radius * Math.cos(a), y + radius * Math.sin(a));
  }
  c.stroke();
}
function mark(x, y, size, turn) {      // the cog of the logo, in a field of 100 x 100
  const u = size / 100;
  c.fillStyle = mix(PAPER, PAPER, 0); c.beginPath();
  for (let k = 0; k < TEETH; k++)
    for (const [share, r] of [[.16, 38], [.30, 46], [.62, 46], [.76, 38]]) {
      const a = ((k + share) * 360 / TEETH + turn) * Math.PI / 180;
      c.lineTo(x + r * u * Math.cos(a), y + r * u * Math.sin(a));
    }
  c.closePath(); c.moveTo(x + 26 * u, y); c.arc(x, y, 26 * u, 0, 2 * Math.PI, true); c.fill('evenodd');
  star(x, y, 17 * u, -90 - 5 * turn, 6.8 * u, mix(RUST, RUST, 0));   // 5 x 36 = 180: the star meets itself
}
function draw(f) {
  const now = f / FPS, loop = Math.max(0, f - INTRO) / LOOP, end = INTRO / FPS;
  const settle = smooth((now - .45) / .8);               // the mark goes from the middle to its place
  c.setTransform(1, 0, 0, 1, 0, 0); c.globalAlpha = 1;
  c.fillStyle = mix(INK, INK, 0); c.fillRect(0, 0, W, H);
  const mx = 640 + (LEFT + 74 - 640) * settle, my = 336 + (262 - 336) * settle, ms = 236 + (160 - 236) * settle;
  const glow = c.createRadialGradient(mx, my, 0, mx, my, 420);
  for (let k = 0; k <= 10; k++) glow.addColorStop(k / 10, `rgba(204,70,40,${.13 * settle * (1 - k / 10) ** 2.2})`);
  c.fillStyle = glow; c.fillRect(0, 0, W, H);
  c.fillStyle = `rgba(255,255,255,${.05 * settle})`;
  for (let y = 16; y < H; y += 32) for (let x = 16; x < W; x += 32) c.fillRect(x, y, 1.5, 1.5);

  // the words of the start picture fade while the mark sets off
  const old = 1 - smooth(now / .5);
  if (old > 0) {
    c.globalAlpha = old; c.font = '700 76px Inter'; c.letterSpacing = '-2.28px';
    const w = c.measureText('CogNova OS').width, x = text('CogNova ', 640 - w / 2, 570, '700 76px Inter', mix(PAPER, PAPER, 0), -2.28);
    text('OS', x, 570, '700 76px Inter', mix(RUST, RUST, 0), -2.28); c.globalAlpha = 1;
  }
  // slow at first, then one tooth in each loop; the intro ends on a whole tooth
  const speed = 36 / (LOOP / FPS), spin = 144 - speed * end;
  mark(mx, my, ms, now < end ? speed * now + spin * smooth(now / 1.6) : 36 * loop);

  const typeAt = 1.2, letter = .1, typed = typeAt + letter * NAME.length;
  let x = LEFT - 4;
  for (let i = 0; i < NAME.length; i++) {
    const age = now - typeAt - letter * i;
    if (age < 0) break;
    x = text(NAME[i], x, 462, '700 108px Inter', mix(RUST, PAPER, age / .4), -4);
  }
  const dot = ease((now - typed) / .3);
  if (dot > 0) { c.fillStyle = mix(RUST, RUST, 0); c.beginPath(); c.arc(x + 17, 451, 11 * dot, 0, 7); c.fill(); }
  if (now > typeAt - .2 && now < typed + .2) { c.fillStyle = mix(RUST, RUST, 0); c.fillRect(x + 6, 384, 7, 82); }

  const by = ease((now - typed - .15) / .45);
  if (by > 0) {
    const colour = mix(INK, RUST, by), shift = -20 * (1 - by);
    star(LEFT + 10 + shift, 515, 9, 90 * (1 - by), 2.4, colour, 8);
    text('BY SIFAT', LEFT + 34 + shift, 523, '400 24px Mono', colour, 9);
  }
  const later = now - typed - .35, brow = ease(later / .4);
  if (brow > 0) {
    c.fillStyle = mix(RUST, RUST, 0); c.fillRect(RIGHT, 245, 34 * brow, 2.5);
    text('01 / TABLET OS', RIGHT + 50, 254, '400 20px Mono', mix(INK, MUTED, brow), .5);
  }
  HEADLINE.forEach(([words, accent], i) => {
    const up = ease((later - .2 - i * .2) / .45), base = 342 + i * 82;
    if (up <= 0) return;
    c.save(); c.beginPath(); c.rect(RIGHT - 10, base - 66, W, 88); c.clip();
    const y = base + 76 * (1 - up);
    const from = text(words, RIGHT - 3, y, '700 68px Inter', mix(PAPER, PAPER, 0), -2);
    if (accent) text('.', text(accent, from, y, '700 68px Inter', mix(RUST, RUST, 0), -2), y, '700 68px Inter', mix(PAPER, PAPER, 0), -2);
    c.restore();
    const line = accent ? ease((later - 1.05) / .5) : 0;   // a line drawn by hand under the last word
    if (line > 0) {
      c.font = '700 68px Inter'; c.letterSpacing = '-2px';
      const w = c.measureText(accent).width - 6;
      c.strokeStyle = mix(RUST, RUST, 0); c.lineWidth = 5; c.lineCap = 'round'; c.beginPath();
      for (let s = 0; s <= 40 * line; s++) c.lineTo(from + 3 + s / 40 * w, base + 24 + 6 * (s / 20 - 1) ** 2 - 4 * s / 40);
      c.stroke();
    }
  });
  const foot = ease((now - typed) / .6);
  if (foot > 0) {
    const x0 = LEFT, x1 = W - LEFT, span = 220;
    c.fillStyle = mix(INK, RULE, foot); c.fillRect(x0, 668, x1 - x0, 2);
    text('COGNOVA OS 1.0', x0, 710, '400 20px Mono', mix(INK, MUTED, foot), .5);
    if (f >= INTRO) {                                      // a light with a fading tail
      const head = x0 - span + loop * (x1 - x0 + span);
      const tail = c.createLinearGradient(head, 0, head + span, 0);
      tail.addColorStop(0, 'rgba(204,70,40,0)'); tail.addColorStop(1, 'rgba(204,70,40,1)');
      c.save(); c.beginPath(); c.rect(x0, 660, x1 - x0, 20); c.clip();
      c.fillStyle = tail; c.fillRect(head, 668, span, 2); c.restore();
    }
  }
}
(async () => {
  await Promise.all([document.fonts.load('700 76px Inter'), document.fonts.load('400 20px Mono')]);
  const out = [];
  for (let f = %(first)d; f < INTRO + LOOP; f += %(step)d) {
    draw(f);
    t2.setTransform(1, 0, 0, 1, 0, 0);
    if (TURN === 90) t2.setTransform(0, 1, -1, 0, H, 0);
    if (TURN === 270) t2.setTransform(0, -1, 1, 0, 0, W);
    t2.drawImage(canvas, 0, 0);
    out.push(f + ':' + turned.toDataURL('image/png').split(',')[1]);
  }
  document.body.textContent = out.join(' ');
})();
"""


def frames(inter, mono, turn, first=0, step=1):
    """{frame number: PNG bytes}, all drawn in one run of the browser."""
    faces = "".join(
        f"@font-face{{font-family:{name};font-weight:{weight};src:url(data:font/woff2;base64,"
        f"{base64.b64encode(open(path, 'rb').read()).decode()})}}"
        for name, weight, path in (("Inter", 700, inter), ("Mono", 400, mono)))
    script = SCRIPT % dict(fps=FPS, intro=INTRO, loop=LOOP, turn=turn, first=first, step=step)
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        html = os.path.join(folder, "animation.html")
        with open(html, "w", encoding="utf-8") as file:
            file.write(f"<!doctype html><meta charset=utf-8><style>{faces}</style><body><script>{script}</script>")
        dom = subprocess.run([browser(), "--headless=new", "--disable-gpu", f"--user-data-dir={folder}/profile",
                              "--virtual-time-budget=60000", "--dump-dom", "file:///" + html.replace("\\", "/")],
                             check=True, capture_output=True, timeout=110).stdout.decode()
    found = {int(n): base64.b64decode(data) for n, data in re.findall(r"(\d+):([A-Za-z0-9+/=]{100,})", dom)}
    want = len(range(first, INTRO + LOOP, step))
    if len(found) != want:
        raise SystemExit(f"the browser drew {len(found)} of {want} pictures")
    return found


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out")
    parser.add_argument("inter")
    parser.add_argument("mono")
    parser.add_argument("--turn", type=int, choices=(0, 90, 270), default=0)
    parser.add_argument("--sheet")
    args = parser.parse_args()
    if args.sheet:
        os.makedirs(args.sheet, exist_ok=True)
        for number, data in frames(args.inter, args.mono, 0, 0, 9).items():
            with open(os.path.join(args.sheet, f"{number:03d}.png"), "wb") as file:
                file.write(data)
    drawn = frames(args.inter, args.mono, args.turn)
    size = (800, 1280) if args.turn else (1280, 800)
    # c: play to the end even when Android is ready; p 0: repeat until it is
    desc = f"{size[0]} {size[1]} {FPS}\nc 1 0 part0\np 0 0 part1\n"
    with zipfile.ZipFile(args.out, "w", zipfile.ZIP_STORED) as pack:  # Android wants it uncompressed
        pack.writestr("desc.txt", desc)
        for number, data in sorted(drawn.items()):
            part, index = ("part0", number) if number < INTRO else ("part1", number - INTRO)
            pack.writestr(f"{part}/{index:03d}.png", data)
    print(f"{len(drawn)} pictures of {size[0]} x {size[1]}, {os.path.getsize(args.out) / 1e6:.1f} MB: {args.out}")


if __name__ == "__main__":
    main()
