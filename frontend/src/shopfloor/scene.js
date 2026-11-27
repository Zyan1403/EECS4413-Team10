import benchImage from '../assets/shopfloor/bench-short.png'
import counterImage from '../assets/shopfloor/counter.png'
import frameSide from '../assets/shopfloor/frame-side.png'
import instrumentsSheet from '../assets/shopfloor/instruments.png'
import playerSheet from '../assets/characters/player-idle.png'
import shopkeeperSheet from '../assets/characters/shopkeeper-idle.png'
import storeBackground from '../assets/shopfloor/store-background.png'

/**
 * The shop-floor scene (T60), laid out like the "Pixel Shop Floor Mockup" design: guitars and
 * basses on the back wall, the front desk between them, keys and drums mid-floor, amps and pedals
 * at the front, and the visitor's character on the rug.
 *
 * Every number is in scene pixels: the background is 384×192 (2:1, the shape of most screens
 * under the header) and everything is drawn at its real pixel size on top of it, so instruments
 * and room share one pixel size. ShopFloor.jsx scales the whole scene up. To move something,
 * change its numbers here; nothing else needs to change.
 *
 * Coordinates are measured from the top-left of the background. A sprite is a rectangle cut out of
 * a sheet: (sx, sy) is its top-left in the sheet, w × h its size, and (x, y) where it goes.
 */

export const SCENE = { width: 384, height: 192, background: storeBackground }

/** The wooden frame carried on past the room's left and right edges, for screens wider than 2:1. */
export const FRAME_SIDE = { src: frameSide, width: 128 } // drawn by assets/source/frame_side.py

/** The images sprites are cut from, with their full size (needed to scale them). */
const SHEETS = {
  instruments: { src: instrumentsSheet, width: 368, height: 304 }, // LullabyJazz, see assets/README.md
  counter: { src: counterImage, width: 104, height: 58 },
  bench: { src: benchImage, width: 84, height: 20 }, // ours, drawn by assets/source/benches.py
  shopkeeper: { src: shopkeeperSheet, width: 64, height: 96 }, // Franuka: 4×4 frames of 16×24
  player: { src: playerSheet, width: 64, height: 96 },
}

/** A sprite from `sheet` at (sx, sy), w × h, placed at scene (x, y). */
function sprite(sheet, sx, sy, w, h, x, y) {
  return { sheet: SHEETS[sheet], sx, sy, w, h, x, y }
}

// Character sheets: one row per direction (down, left, right, up), 16×24 frames.
const FACING_DOWN = 0
const FACING_UP = 72

/** An instrument from the LullabyJazz sheet. */
const item = (sx, sy, w, h, x, y) => sprite('instruments', sx, sy, w, h, x, y)

/**
 * Hangs instruments side by side, `step` pixels apart, starting at (x, y). Each cut is
 * [sx, sy, w, h]; a cut that starts a pixel lower in the sheet hangs a pixel lower, so the
 * instruments' tops line up the way they do in the sheet.
 */
function hang(cuts, x, y, step) {
  const top = cuts[0][1]
  return cuts.map(([sx, sy, w, h], i) => item(sx, sy, w, h, x + i * step, y + sy - top))
}

/** The pedals: a back row and a front row, each six pedals 12 pixels apart; the back row sits a pixel to the right. */
const PEDALS = [195, 204, 213, 227, 236, 245]
function pedalRows(x, y) {
  return [
    ...PEDALS.map((sx, i) => item(sx, 210, 8, 13, x + 1 + i * 12, y)), // back row, a pixel to the right
    ...PEDALS.map((sx, i) => item(sx, 226, 8, 13, x + i * 12, y + 12)), // front row
  ]
}

/**
 * The clickable areas, in drawing order (later ones are drawn on top). Each has:
 *   section: the store section it opens (see sections.js for its name and blurb), or
 *   link: { to, label, blurb } for the front desk and the visitor's own character
 *   area: the clickable rectangle { x, y, w, h }
 *   tip: show the tooltip 'below' the area (things on the back wall) or 'above' it
 *   sprites: what is drawn inside the area, back to front
 */
export const ZONES = [
  {
    id: 'guitars',
    section: 'guitars',
    area: { x: 12, y: 2, w: 111, h: 58 },
    tip: 'below',
    sprites: hang(
      [
        [9, 6, 15, 51],
        [32, 7, 17, 52],
        [57, 6, 15, 51],
        [80, 7, 17, 51],
        [104, 7, 17, 53],
        [128, 7, 17, 52],
      ],
      14,
      4,
      18,
    ),
  },
  {
    id: 'basses',
    section: 'basses',
    area: { x: 256, y: 2, w: 111, h: 59 },
    tip: 'below',
    sprites: hang(
      [
        [8, 70, 15, 55],
        [33, 70, 15, 56],
        [56, 70, 15, 55],
        [80, 70, 15, 55],
        [103, 71, 17, 54],
        [127, 70, 17, 54],
      ],
      258,
      3,
      18,
    ),
  },
  {
    id: 'counter',
    link: { to: '/cart', label: 'Front desk', blurb: 'Your cart and checkout' },
    area: { x: 140, y: 32, w: 104, h: 70 },
    tip: 'below',
    sprites: [
      sprite('shopkeeper', 0, FACING_DOWN, 16, 24, 184, 34), // behind the counter, so drawn first
      sprite('counter', 0, 0, 104, 58, 140, 44),
    ],
  },
  {
    id: 'keys',
    section: 'keys',
    area: { x: 20, y: 68, w: 87, h: 56 },
    tip: 'below',
    sprites: [item(144, 251, 83, 52, 22, 70)],
  },
  {
    id: 'drums',
    section: 'drums',
    area: { x: 262, y: 56, w: 101, h: 72 },
    tip: 'below',
    sprites: [item(160, 8, 97, 71, 264, 58)],
  },
  {
    id: 'amps',
    section: 'amps',
    area: { x: 14, y: 126, w: 66, h: 47 },
    tip: 'above',
    sprites: [item(8, 260, 32, 43, 16, 128), item(50, 272, 28, 31, 50, 140)],
  },
  {
    id: 'pedals',
    section: 'accessories',
    area: { x: 256, y: 126, w: 114, h: 48 },
    tip: 'above',
    sprites: [
      sprite('bench', 0, 0, 84, 20, 258, 152),
      ...pedalRows(262, 140),
      item(352, 160, 16, 48, 352, 126), // mic stand
    ],
  },
  {
    // The customer standing on the rug is the visitor: their account, or signing in.
    id: 'you',
    link: { to: '/login', label: 'You', blurb: 'Sign in or create an account' },
    linkSignedIn: { to: '/account', label: 'You', blurb: 'Your account and purchase history' },
    area: { x: 184, y: 150, w: 16, h: 24 },
    tip: 'above',
    sprites: [sprite('player', 0, FACING_UP, 16, 24, 184, 150)],
  },
]

/** Drawn but not clickable. Nothing at the moment; posters or plants would go here. */
export const DECOR = []
