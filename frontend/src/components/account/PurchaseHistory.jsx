import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { listOrders } from '../../api/account.js'
import { formatAddress } from '../addressHelpers.js'
import OrderSummary from '../checkout/OrderSummary.jsx'
import { formatDateTime, formatMoney } from '../../format.js'

const PAGE_SIZE = 5

/** How each order status reads to the customer. Denied payments are never listed (backend rule). */
const STATUS_LABELS = { PAID: 'Paid', CANCELLED: 'Cancelled' }

/**
 * The customer's purchase history on the account page (C08, C42): newest first, a few orders per
 * page. Each order is one line (number, date, items, total) that opens to show what was bought,
 * where it shipped and the card charged.
 */
export default function PurchaseHistory() {
  const [page, setPage] = useState(0) // counts from 0, like the backend
  const [result, setResult] = useState(null) // { content, page, totalPages, totalElements }
  const [error, setError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listOrders({ page, size: PAGE_SIZE }, { signal: controller.signal })
      .then((loaded) => {
        setResult(loaded)
        setError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure.message)
      })
    return () => controller.abort()
  }, [page])

  let body
  if (error) {
    body = <p role="alert">Could not load your orders: {error}</p>
  } else if (!result) {
    body = <p role="status">Loading your orders…</p>
  } else if (result.totalElements === 0) {
    body = (
      <p>
        You haven't ordered anything yet. <Link to="/catalog">Browse the catalog</Link>.
      </p>
    )
  } else {
    body = (
      <>
        <ul className="order-history">
          {result.content.map((order) => (
            <li key={order.id}>
              <OrderRow order={order} />
            </li>
          ))}
        </ul>
        {result.totalPages > 1 && (
          <nav className="order-history__pages" aria-label="Order pages">
            <button type="button" className="button" disabled={page === 0} onClick={() => setPage(page - 1)}>
              Newer orders
            </button>
            <span>
              Page {page + 1} of {result.totalPages}
            </span>
            <button
              type="button"
              className="button"
              disabled={page + 1 >= result.totalPages}
              onClick={() => setPage(page + 1)}
            >
              Older orders
            </button>
          </nav>
        )}
      </>
    )
  }

  return (
    <section aria-labelledby="history-title">
      <h2 id="history-title">Purchase history</h2>
      {body}
    </section>
  )
}

/** One order: a summary line that opens (a native <details>, so it works by keyboard too). */
function OrderRow({ order }) {
  const units = order.lines.reduce((sum, line) => sum + line.quantity, 0)
  const { payment, shippingAddress } = order

  return (
    <details className="order-row">
      <summary>
        <span className="order-row__id">Order #{order.id}</span>
        <span>{formatDateTime(order.createdAt)}</span>
        <span>
          {units} {units === 1 ? 'item' : 'items'}
        </span>
        <span className="order-row__total">{formatMoney(order.total)}</span>
        <span className="order-row__status">{STATUS_LABELS[order.status] ?? order.status}</span>
      </summary>

      <div className="order-row__body">
        <OrderSummary order={order} title={`Order #${order.id}`} />
        <p>
          <strong>Shipped to:</strong> {formatAddress(shippingAddress)}
        </p>
        <p>
          <strong>Paid with:</strong> {payment.cardBrand} ending in {payment.last4}
        </p>
      </div>
    </details>
  )
}
