import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { getItem } from '../api/items.js'
import ProductImage from '../components/catalog/ProductImage.jsx'
import StockLabel from '../components/catalog/StockLabel.jsx'
import AddToCart from '../components/product/AddToCart.jsx'
import { formatMoney } from '../format.js'
import { findSection } from '../shopfloor/sections.js'
import '../styles/pixel-theme.css'
import './ProductPage.css'

/**
 * Product detail page at /items/:id (spec "G. Catalog View" item details, C18-C20, C22): photo,
 * description, brand, model, price, how many are left, and "Add to cart". Works signed out.
 * Styled like the catalog, in the shop-floor look.
 */
export default function ProductPage() {
  const { id } = useParams()
  const validId = /^\d+$/.test(id) // anything else can't be a product; don't ask the server
  const [retries, setRetries] = useState(0)
  // { key, item } or { key, error }; key says which request it answers (see CatalogPage).
  const [answer, setAnswer] = useState(null)
  const requestKey = `${id}:${retries}`

  useEffect(() => {
    if (!validId) return undefined
    const controller = new AbortController()
    getItem(id, { signal: controller.signal })
      .then((item) => setAnswer({ key: requestKey, item }))
      .catch((error) => {
        if (!controller.signal.aborted) setAnswer({ key: requestKey, error })
      })
    return () => controller.abort()
  }, [id, validId, requestKey])

  const current = answer?.key === requestKey ? answer : null
  const item = current?.item

  // The browser tab shows the product's name.
  useEffect(() => {
    if (!item) return undefined
    const previous = document.title
    document.title = `${item.name} | ZYAN&SONS Music`
    return () => {
      document.title = previous
    }
  }, [item])

  let body
  if (!validId || current?.error?.status === 404) {
    body = (
      <div className="product-message">
        <p>That product isn't in our store. It may have been taken off the shelves.</p>
        <Link className="pixel-button" to="/catalog">
          Browse the catalog
        </Link>
      </div>
    )
  } else if (current?.error) {
    body = (
      <div role="alert" className="product-message">
        <p>Couldn't load this product: {current.error.message}</p>
        <button type="button" className="pixel-button" onClick={() => setRetries((n) => n + 1)}>
          Try again
        </button>
      </div>
    )
  } else if (!item) {
    body = <p className="product-message">Fetching it from the stockroom…</p>
  } else {
    body = <ProductDetails item={item} />
  }

  return <section className="product pixel-theme">{body}</section>
}

function ProductDetails({ item }) {
  const section = findSection(item.category.slug)
  const sectionName = section?.label ?? item.category.name

  return (
    <>
      <Link className="product__back" to={`/catalog?category=${encodeURIComponent(item.category.slug)}`}>
        ◀ Back to {sectionName}
      </Link>

      <article className="product__layout">
        <ProductImage item={item} className="product__image" size={480} />

        <div className="product__info">
          <span className="product__brand">{item.brand}</span>
          <h1 className="product__name">{item.name}</h1>
          <dl className="product__facts">
            {item.model && (
              <div>
                <dt>Model</dt>
                <dd>{item.model}</dd>
              </div>
            )}
            <div>
              <dt>Section</dt>
              <dd>{sectionName}</dd>
            </div>
            <div>
              <dt>SKU</dt>
              <dd>{item.sku}</dd>
            </div>
          </dl>

          <p className="product__price">{formatMoney(item.price)}</p>
          <StockLabel quantity={item.quantity} className="product__stock" />

          <AddToCart item={item} />

          <h2 className="product__subheading">About this product</h2>
          <p className="product__description">{item.description}</p>
        </div>
      </article>
    </>
  )
}
