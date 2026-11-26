import { useState } from 'react'
import { Link } from 'react-router'
import { formatMoney } from '../../format.js'
import { findSection } from '../../shopfloor/sections.js'

/** Below this many in stock, the card says how few are left (the "almost gone" bonus, B08). */
const LOW_STOCK = 5

/**
 * One product in the catalog grid (C09, C10): picture, brand, name, price and stock. The whole
 * card links to the product page (C18).
 *
 * @param {{ item: { id: number, name: string, brand: string, price: number, quantity: number,
 *           imageUrl: string, category: { slug: string, name: string } } }} props
 */
export default function ProductCard({ item }) {
  return (
    <li className="product-card">
      <Link to={`/items/${item.id}`} className="product-card__link">
        <ProductImage item={item} />
        <span className="product-card__brand">{item.brand}</span>
        <span className="product-card__name">{item.name}</span>
        <span className="product-card__price">{formatMoney(item.price)}</span>
        <StockLabel quantity={item.quantity} />
      </Link>
    </li>
  )
}

/**
 * The product photo. If it is missing (product photos are still being sourced, T16), a pixel-art
 * tile with the section's name stands in, so the grid never shows a broken image.
 */
function ProductImage({ item }) {
  const [missing, setMissing] = useState(!item.imageUrl)
  const section = findSection(item.category?.slug)

  if (missing) {
    return (
      <span className="product-card__image product-card__image--missing" aria-hidden="true">
        {section?.short ?? item.category?.name ?? 'Item'}
      </span>
    )
  }
  return (
    <img
      className="product-card__image"
      src={item.imageUrl}
      alt=""
      width="200"
      height="200"
      loading="lazy"
      onError={() => setMissing(true)}
    />
  )
}

function StockLabel({ quantity }) {
  if (quantity <= 0) return <span className="product-card__stock product-card__stock--out">Out of stock</span>
  if (quantity < LOW_STOCK) return <span className="product-card__stock product-card__stock--low">Only {quantity} left</span>
  return <span className="product-card__stock">{quantity} in stock</span>
}
