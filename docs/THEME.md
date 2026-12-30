# Theme

One look for the whole system: the home screen first, later the boot animation, wallpaper and settings.

## Colour

| Name | Value | Use |
|---|---|---|
| Paper | `#F6F8FB` | every background |
| Surface | `#FFFFFF` | the clock face and keys |
| Ink | `#14213D` | text |
| Quiet | `#5C667A` | secondary text |
| Line | `#E3E8F0` | hairlines and rings |
| Blue | `#2F5BEA` | actions and the minute hand |
| Marigold | `#F5A300` | the hour hand, nowhere else |

## Type

The system sans (Roboto, Noto Sans Bengali). Child-facing text is 18 sp or larger. Sentence case.

## Rules

- The clock is the one thing that stands out. Children learn to read it: two hands, two colours.
- App icons sit directly on the paper. No cards, no shadows, no gradients.
- Touch targets are at least 64 dp for children.
- Motion only answers a touch.
- Bangla and English are both first-class.

## CogNova

The grown-up edition has a dark and a light look. Dark is the default. The "Dark look" tile in the notification
panel and the button on "This tablet" change it for the whole system. On Android 10 and newer that needs the home app to be part of the system;
otherwise both open the display settings. The values are in `home/res/values-night`
(dark) and `home/res/values` (light); `theme/` follows the same split.

| Name | Dark | Light | Use |
|---|---|---|---|
| Ground | `#141414` | `#F4F3F0` | every background |
| Surface | `#1F1E1C` | `#FFFFFF` | bars and cards |
| Tile | `#282724` | `#E8E6E0` | app tiles and buttons |
| Text | `#F6F4EE` | `#1C1B19` | text and signs |
| Quiet | `#A5A198` | `#66625A` | secondary text |
| Rust | `#D9512F` | `#C4452A` | one accent in each sign, what is on |

- A colour given in `values` must be in `values-night` too, or the light one counts at night.

- Signs are 1.6 wide lines on a 24 grid, in the text colour, with one part in rust.
- `scripts/make_icons.py` turns the same signs into the icons of the built-in apps.
- Every app sits in the same rounded tile; other makers' icons are cut to it.
- Only true figures. What cannot be read from the hardware is not shown.
