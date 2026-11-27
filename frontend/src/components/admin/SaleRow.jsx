import { Link } from 'react-router'
import { formatDateTime, formatMoney } from '../../format.js'
import { formatAddress } from '../addressHelpers.js'
import OrderSummary from '../checkout/OrderSummary.jsx'
import { STATUS_LABELS, customerName } from './adminHelpers.js'
// The order-row styles are shared with the customer's own purchase history.
import '../../pages/AccountPage.css'

/**
 * One order in an admin list: a summary line (number, date, customer, items, total, status) that
 * opens to show the products, prices and quantities, the shipping address and the payment (A05).
 *
 * @param {{ sale: object, showCustomer?: boolean }} props
 *   sale: an order from /api/admin/orders (with `customer`) or from a customer's history (without).
 */
export default function SaleRow({ sale, showCustomer = true }) {
  const units = sale.lines.reduce((sum, line) => sum + line.quantity, 0)
  const { customer, payment, shippingAddress } = sale

  return (
    <details className="order-row">
      <summary>
        <span className="order-row__id">Order #{sale.id}</span>
        <span>{formatDateTime(sale.createdAt)}</span>
        {showCustomer && customer && <span>{customerName(customer)}</span>}
        <span>
          {units} {units === 1 ? 'item' : 'items'}
        </span>
        <span className="order-row__total">{formatMoney(sale.total)}</span>
        <span className={`order-row__status order-row__status--${sale.status.toLowerCase()}`}>
          {STATUS_LABELS[sale.status] ?? sale.status}
        </span>
      </summary>

      <div className="order-row__body">
        <OrderSummary order={sale} title={`Order #${sale.id}`} />
        {showCustomer && customer && (
          <p>
            <strong>Customer:</strong>{' '}
            <Link to={`/admin/customers/${customer.id}`}>{customerName(customer)}</Link> ({customer.email})
          </p>
        )}
        <p>
          <strong>Shipped to:</strong> {shippingAddress.fullName ? `${shippingAddress.fullName}, ` : ''}
          {formatAddress(shippingAddress)}
        </p>
        <p>
          <strong>Paid with:</strong> {payment.cardBrand} ending in {payment.last4}
          {payment.reference && <span className="muted"> (reference {payment.reference})</span>}
        </p>
      </div>
    </details>
  )
}
