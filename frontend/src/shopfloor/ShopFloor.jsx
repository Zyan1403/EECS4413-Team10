import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { listCategories } from '../api/categories.js'
import { useAuth } from '../auth/useAuth.js'
import BestsellersShelf from './BestsellersShelf.jsx'
import { DECOR, FRAME_SIDE, SCENE, ZONES } from './scene.js'
import { SECTIONS, findSection } from './sections.js'
import SoundDemoButton from './SoundDemoButton.jsx'
import { usePlayingDemo } from './useSoundDemo.js'
import './ShopFloor.css'

/**
 * The pixel-art shop floor on the home page (T61), following the "Pixel Shop Floor Mockup"
 * design. Hovering or focusing a section lights it up and shows a tooltip with its name, what is
 * in it and how many products it has; clicking opens the catalog filtered to it
 * (/catalog?category=<slug>). The front desk opens the cart, and the visitor's own character
 * ("You") signs in, or opens the account page when signed in.
 *
 * Every hotspot is a real link, so the scene works with the keyboard (Tab, Enter) and screen
 * readers. The status bar underneath repeats the sections as buttons, each with a ♪ button that
 * plays the section's sound demo (T72); the section's instruments bob in the scene while it plays.
 * The "★ Bestsellers" button there opens the bestsellers shelf (T64, BestsellersShelf.jsx).
 * The layout itself is in scene.js; this file only draws it.
 */
export default function ShopFloor() {
  const { user } = useAuth()
  const [hoveredId, setHoveredId] = useState(null)
  const [counts, setCounts] = useState({}) // section slug -> number of products
  const playingSection = usePlayingDemo() // slug of the section whose sound demo is playing

  useEffect(() => {
    const controller = new AbortController()
    listCategories({ signal: controller.signal })
      .then((categories) => setCounts(Object.fromEntries(categories.map((c) => [c.slug, c.itemCount]))))
      .catch(() => {}) // the counts are a nice extra; the scene works without them
    return () => controller.abort()
  }, [])

  const zones = ZONES.map((zone) => ({ ...zone, ...describe(zone, user, counts) }))
  const hovered = zones.find((zone) => zone.id === hoveredId)

  /** Mouse and keyboard handlers that light up a zone while it is pointed at or focused. */
  const pointAt = (id) => ({
    onMouseEnter: () => setHoveredId(id),
    onMouseLeave: () => setHoveredId(null),
    onFocus: () => setHoveredId(id),
    onBlur: () => setHoveredId(null),
  })

  return (
    <div className="shopfloor">
      <div className="shopfloor__scene" style={{ '--scene-w': SCENE.width, '--scene-h': SCENE.height }}>
        <div className="shopfloor__stage">
          {/* The wooden frame carried on past both sides of the room, into any space it doesn't fill. */}
          {['left', 'right'].map((side) => (
            <img
              key={side}
              className={`shopfloor__frame-side shopfloor__frame-side--${side}`}
              src={FRAME_SIDE.src}
              alt=""
              style={{ '--frame-w': FRAME_SIDE.width }}
            />
          ))}
          <img className="shopfloor__background" src={SCENE.background} alt="" />

          {DECOR.map((decor, i) => (
            <Sprite key={i} sprite={decor} originX={0} originY={0} />
          ))}

          {zones.map((zone) => {
            const { x, y, w, h } = zone.area
            return (
              <Link
                key={zone.id}
                to={zone.to}
                aria-label={`${zone.label}: ${zone.blurb}`}
                className={[
                  'shopfloor__zone',
                  zone.id === hoveredId && 'shopfloor__zone--lit',
                  zone.section && zone.section === playingSection && 'shopfloor__zone--playing',
                ]
                  .filter(Boolean)
                  .join(' ')}
                // Lower on the floor = nearer the viewer = drawn on top; a lit zone goes above all.
                style={{ '--x': x, '--y': y, '--w': w, '--h': h, zIndex: zone.id === hoveredId ? 500 : y + h }}
                {...pointAt(zone.id)}
              >
                {zone.sprites.map((s, i) => (
                  <Sprite key={i} sprite={s} originX={x} originY={y} />
                ))}
              </Link>
            )
          })}

          {hovered && <Tooltip zone={hovered} />}
        </div>
      </div>

      <div className="shopfloor__status">
        <p className="shopfloor__status-text" aria-live="polite">
          <span className="shopfloor__status-title">{hovered ? hovered.label : 'Welcome in! Have a look around.'}</span>
          <span>{hovered ? hovered.blurb : 'Point at a section of the shop to see what is there, then click to browse.'}</span>
        </p>
        <BestsellersShelf />
        <nav aria-label="Store sections" className="shopfloor__sections">
          {SECTIONS.map((section) => {
            const zone = zones.find((z) => z.section === section.slug)
            return (
              <span key={section.slug} className="shopfloor__section-group" {...(zone ? pointAt(zone.id) : {})}>
                <Link
                  to={`/catalog?category=${section.slug}`}
                  className={`shopfloor__section-button${zone?.id === hoveredId ? ' shopfloor__section-button--lit' : ''}`}
                >
                  {section.short}
                </Link>
                <SoundDemoButton slug={section.slug} sectionLabel={section.label} compact />
              </span>
            )
          })}
        </nav>
      </div>
    </div>
  )
}

/** A zone's label, blurb, link and tooltip line, which depend on the section and on who is signed in. */
function describe(zone, user, counts) {
  if (zone.section) {
    const section = findSection(zone.section)
    const count = counts[zone.section]
    return {
      label: section.label,
      blurb: section.blurb,
      to: `/catalog?category=${zone.section}`,
      cta: count === undefined ? 'Click to browse' : `${count} ${count === 1 ? 'product' : 'products'} · click to browse`,
    }
  }
  const link = user && zone.linkSignedIn ? zone.linkSignedIn : zone.link
  return { label: link.label, blurb: link.blurb, to: link.to, cta: 'Click to open' }
}

/**
 * One sprite, cut out of its sheet with CSS background-position and scaled with the scene.
 * (originX, originY) is where its parent sits in the scene, since the sprite is placed inside it.
 */
function Sprite({ sprite, originX, originY }) {
  const { sheet, sx, sy, w, h, x, y } = sprite
  return (
    <span
      className="shopfloor__sprite"
      aria-hidden="true"
      style={{
        '--x': x - originX,
        '--y': y - originY,
        '--w': w,
        '--h': h,
        '--sx': sx,
        '--sy': sy,
        '--sheet-w': sheet.width,
        '--sheet-h': sheet.height,
        backgroundImage: `url(${sheet.src})`,
      }}
    />
  )
}

/** The gold-bordered box next to the zone being pointed at (decorative: the link has the same text). */
function Tooltip({ zone }) {
  const { x, y, w, h } = zone.area
  const below = zone.tip === 'below'
  return (
    <div
      className={`shopfloor__tooltip shopfloor__tooltip--${below ? 'below' : 'above'}`}
      aria-hidden="true"
      style={{ '--anchor-x': x + w / 2, '--anchor-y': below ? y + h : y }}
    >
      <span className="shopfloor__tooltip-title">{zone.label}</span>
      <span>{zone.blurb}</span>
      <span className="shopfloor__tooltip-cta">{zone.cta}</span>
    </div>
  )
}
