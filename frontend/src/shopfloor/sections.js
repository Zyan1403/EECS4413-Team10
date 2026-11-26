/**
 * The six sections of the store, as drawn on the shop floor (design: "Shop floor — home").
 * The slug is what the hotspots link to (/catalog?category=<slug>) and what the API filters by,
 * so it must match the categories in the database seed (V2__seed.sql).
 *
 * Shared by the catalog page and the shop-floor scene (T61), so their names and blurbs never differ.
 *
 * label: full name, e.g. on the catalog banner and the shop-floor tooltip
 * short: name on the small section buttons
 * blurb: one line saying what is in the section
 */
export const SECTIONS = [
  { slug: 'guitars', label: 'Guitars', short: 'Guitars', blurb: 'Electric & acoustic guitars' },
  { slug: 'basses', label: 'Basses', short: 'Basses', blurb: '4- and 5-string bass guitars' },
  { slug: 'keys', label: 'Keys & Pianos', short: 'Keys', blurb: 'Pianos, synths & MIDI keyboards' },
  { slug: 'drums', label: 'Drums', short: 'Drums', blurb: 'Kits, cymbals & sticks' },
  { slug: 'amps', label: 'Amps', short: 'Amps', blurb: 'Heads, cabinets & combos' },
  { slug: 'accessories', label: 'Pedals & Accessories', short: 'Pedals', blurb: 'Effects, strings, picks & cables' },
]

/** The section with this slug (any case), or undefined if there is none. */
export function findSection(slug) {
  if (!slug) return undefined
  const wanted = slug.toLowerCase()
  return SECTIONS.find((section) => section.slug === wanted)
}
