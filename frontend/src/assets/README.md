# Frontend assets

Images and other files that are part of the site's look: the pixel-art shop floor, sprites, icons and UI art.

Product photos are **not** here. They belong to the catalog data and are served by the backend from `backend/src/main/resources/static/images/`.

## Folders

| Folder | What goes in it |
| --- | --- |
| `shopfloor/` | The shop-floor scene: background, furniture, instrument sprites |
| `characters/` | People: the player and the shopkeeper |
| `sounds/` | Sound demos for the shop-floor sections (T72): one short MP3 per section, named by its slug |
| `source/` | Editable project files (`.pixil`, `.aseprite`, ...). Edit these, then export a PNG. The site never loads them |
| `licenses/` | License files that came with third-party art |

Add more folders when they're needed, e.g. `ui/` for buttons and icons, or `fonts/`.

## What's here

All sizes are at 1×. The scene is 384×192, and everything else is drawn at the same pixel scale.

| File | Size | What it is | Made by |
| --- | --- | --- | --- |
| `shopfloor/store-background.png` | 384×192 | Empty store: walls, windows, floor, rug, entrance mat | Us (source in `source/store-background.pixil`; drawn at 320×192 and widened to 2:1 by `source/widen_background.py`) |
| `shopfloor/bench-short.png` | 84×20 | Wooden bench the pedals stand on | Us (drawn by `source/benches.py`) |
| `shopfloor/frame-side.png` | 128×192 | The wooden frame carried on past the room's sides, for wide screens | Us (built from the background's own frame by `source/frame_side.py`) |
| `shopfloor/counter.png` | 104×58 | Checkout counter with till, bell and price list | ⚠ Source not recorded yet |
| `shopfloor/instruments.png` | 368×304 | Sprite sheet: guitars, basses, keytars, drum kits, keyboards, amps, accessories, posters | LullabyJazz, free with credit; no redistribution (see `licenses/`) |
| `characters/player-idle.png` | 64×96 | The customer the user plays: Kid01, idle | Franuka, CC BY 4.0 |
| `characters/shopkeeper-idle.png` | 64×96 | The shopkeeper: Merchant, idle | Franuka, CC BY 4.0 |
| `sounds/<slug>.mp3` | ~5 s, mono, 96 kbps | Sound demos, one per section in `shopfloor/sections.js` (the pedals clip is `accessories.mp3`); played by `shopfloor/soundDemos.js` | Us: synthesized from scratch by `source/make_sound_demos.py`, no samples |

**Character sheets** are 4×4 grids of 16×24 frames. Each row is one direction, in the order **down, left, right, up**. The 4 frames in a row are the idle animation. The pack also has walk sheets (`*_walk.png`), which we'd need for a walkable character (bonus).

**`instruments.png`** is a sheet with sprites of different sizes, not a regular grid. The shop floor cuts each sprite out with CSS `background-position`; which sprites each store section uses, and where they stand, is listed in [`../shopfloor/scene.js`](../shopfloor/scene.js).

## Rules

- **Use PNG** for pixel art. JPG blurs the edges and adds noise. Use SVG for simple icons.
- **Store art at 1×**, its real pixel size, and scale it up in CSS:
  ```css
  image-rendering: pixelated; /* keeps pixels sharp instead of blurring them */
  ```
- **Import images in code** so Vite checks the path at build time and adds a cache-busting hash:
  ```jsx
  import storeBackground from '../assets/shopfloor/store-background.png'

  <img src={storeBackground} alt="" className="shopfloor-bg" />
  ```
- **Keep the source file with its PNG**: same name, `source/<name>.pixil` → `shopfloor/<name>.png`. After editing the source, export the PNG again and commit both.
- **Names** are lowercase-with-dashes: `guitar-section.png`, not `Guitar Section.PNG`.
- **Third-party art** needs its license checked before it's committed. Put its license file in `licenses/`, add it to the table above, and credit it in the root README's Credits section.
