import { formatMoney } from '../../format.js'
import './OrderSummary.css'

/**
 * The products and the cost: each line, then subtotal, tax, shipping and total. Takes the
 * checkout preview or a placed order, since both have these fields.
 *
 * @param {{ order: { lines: { itemId: number, name: string, unitPrice: number, quantity: number, lineTotal: number }[],
 *                    subtotal: number, tax: number, shippingCost: number, total: number },
 *           title?: string }} props
 */
export default function OrderSummary({ order, title = 'Order summary' }) {
  return (
    <section className="order-summary" aria-label={title}>
      <h2>{title}</h2>
      <ul className="order-summary__lines">
        {order.lines.map((line) => (
          <li key={line.itemId}>
            <span>
              {line.name}
              <span className="muted">
                {' '}
                {line.quantity} × {formatMoney(line.unitPrice)}
              </span>
            </span>
            <span>{formatMoney(line.lineTotal)}</span>
          </li>
        ))}
      </ul>
      <dl className="order-summary__totals">
        <dt>Subtotal</dt>
        <dd>{formatMoney(order.subtotal)}</dd>
        <dt>Tax</dt>
        <dd>{formatMoney(order.tax)}</dd>
        <dt>Shipping</dt>
        <dd>{Number(order.shippingCost) === 0 ? 'Free' : formatMoney(order.shippingCost)}</dd>
        <dt className="order-summary__total">Total</dt>
        <dd className="order-summary__total">{formatMoney(order.total)}</dd>
      </dl>
    </section>
  )
}
