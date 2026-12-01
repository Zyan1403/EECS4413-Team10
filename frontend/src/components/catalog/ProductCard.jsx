import { Link } from 'react-router'
import { formatMoney } from '../../format.js'
import ProductImage from './ProductImage.jsx'
import StockLabel, { AlmostGoneTag } from './StockLabel.jsx'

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
        <span className="product-card__media">
          <ProductImage item={item} className="product-card__image" size={200} />
          <AlmostGoneTag quantity={item.quantity} />
        </span>
        <span className="product-card__brand">{item.brand}</span>
        <span className="product-card__name">{item.name}</span>
        <span className="product-card__price">{formatMoney(item.price)}</span>
        <StockLabel quantity={item.quantity} className="product-card__stock" />
      </Link>
    </li>
  )
}
