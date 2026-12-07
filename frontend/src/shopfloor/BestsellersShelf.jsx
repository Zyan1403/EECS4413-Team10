import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { listBestsellers } from '../api/items.js'
import ProductImage from '../components/catalog/ProductImage.jsx'
import StockLabel, { AlmostGoneTag } from '../components/catalog/StockLabel.jsx'
import { formatMoney } from '../format.js'
import './BestsellersShelf.css'

const SHELF_SIZE = 6

/**
 * The "★ Bestsellers" button in the shop floor's red bar and the shelf it opens (T64, bonus B07):
 * the products that sold the most, from GET /api/items/bestsellers. Before enough has sold, the
 * shelf is topped up with other products, labelled "Featured". Products almost out of stock get
 * the "Almost gone" tag (B08).
 *
 * The shelf is a modal <dialog>, so Esc closes it, focus stays inside while it is open and goes
 * back to the button afterwards. Clicking outside the panel closes it too.
 */
export default function BestsellersShelf() {
  const dialogRef = useRef(null)
  const [products, setProducts] = useState(null) // null until loaded
  const [failed, setFailed] = useState(false)
  const [attempt, setAttempt] = useState(0) // bumped by "Try again"

  useEffect(() => {
    const controller = new AbortController()
    listBestsellers({ limit: SHELF_SIZE }, { signal: controller.signal })
      .then((loaded) => {
        setProducts(loaded)
        setFailed(false)
      })
      .catch(() => {
        if (!controller.signal.aborted) setFailed(true)
      })
    return () => controller.abort()
  }, [attempt])

  const anySold = products?.some((p) => p.unitsSold > 0)
  const title = products && !anySold ? 'Featured' : 'Bestsellers'

  let body
  if (failed) {
    body = (
      <div className="bestsellers__message" role="alert">
        <p>Could not load the bestsellers.</p>
        <button type="button" className="pixel-button pixel-button--quiet" onClick={() => setAttempt((n) => n + 1)}>
          Try again
        </button>
      </div>
    )
  } else if (!products) {
    body = (
      <p className="bestsellers__message" role="status">
        Loading…
      </p>
    )
  } else if (products.length === 0) {
    body = <p className="bestsellers__message">Nothing is in stock right now. Check back soon!</p>
  } else {
    body = (
      <ol className="bestsellers__grid">
        {products.map((product, index) => (
          <li key={product.id}>
            <ShelfCard product={product} rank={index + 1} />
          </li>
        ))}
      </ol>
    )
  }

  return (
    <>
      <button
        type="button"
        className="bestsellers__open pixel-button"
        aria-haspopup="dialog"
        onClick={() => dialogRef.current?.showModal()}
      >
        <span aria-hidden="true">★</span> {title}
      </button>

      <dialog
        ref={dialogRef}
        className="bestsellers"
        aria-labelledby="bestsellers-title"
        // A click on the dialog itself (not the panel inside) is a click on the backdrop.
        onClick={(event) => event.target === event.currentTarget && dialogRef.current.close()}
      >
        <div className="bestsellers__panel">
          <header className="bestsellers__header">
            <h2 id="bestsellers-title">
              <span aria-hidden="true">★</span> {title}
            </h2>
            <button
              type="button"
              className="bestsellers__close pixel-button pixel-button--quiet"
              aria-label="Close"
              onClick={() => dialogRef.current.close()}
            >
              ✕
            </button>
          </header>
          <p className="bestsellers__intro">
            {anySold || !products ? 'What our customers are buying most right now.' : 'A few picks from the shop.'}
          </p>
          {body}
        </div>
      </dialog>
    </>
  )
}

/** One product on the shelf: picture, badge, brand, name, price and stock. Links to its page. */
function ShelfCard({ product, rank }) {
  let badge = 'Featured'
  if (product.unitsSold > 0) badge = rank === 1 ? '#1 Bestseller' : `${product.unitsSold} sold`

  return (
    <Link to={`/items/${product.id}`} className="bestsellers__card">
      <span className="bestsellers__media">
        <ProductImage item={product} className="bestsellers__image" size={140} />
        <AlmostGoneTag quantity={product.quantity} />
      </span>
      <span className={`bestsellers__badge${rank === 1 && product.unitsSold > 0 ? ' bestsellers__badge--top' : ''}`}>
        {badge}
      </span>
      <span className="bestsellers__brand">{product.brand}</span>
      <span className="bestsellers__name">{product.name}</span>
      <span className="bestsellers__price">{formatMoney(product.price)}</span>
      <StockLabel quantity={product.quantity} className="bestsellers__stock" />
    </Link>
  )
}
