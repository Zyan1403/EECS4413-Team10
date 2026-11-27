import ShopFloor from '../shopfloor/ShopFloor.jsx'
import '../styles/pixel-theme.css'

/**
 * Home page: the pixel-art shop floor (spec home view; T60, T61). Each section of the store opens
 * the catalog filtered to it. The scene's layout is in shopfloor/scene.js.
 */
export default function ShopFloorPage() {
  return (
    <section className="pixel-theme shopfloor-page" aria-labelledby="shopfloor-title">
      {/* The scene speaks for itself on screen; the heading is for screen readers and the page outline. */}
      <h1 id="shopfloor-title" className="visually-hidden">
        Welcome to ZYAN&amp;SONS
      </h1>
      <ShopFloor />
    </section>
  )
}
