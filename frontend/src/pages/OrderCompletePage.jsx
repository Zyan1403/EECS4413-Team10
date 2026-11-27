import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { getOrder } from '../api/account.js'
import { formatAddress } from '../components/addressHelpers.js'
import OrderSummary from '../components/checkout/OrderSummary.jsx'
import { formatDateTime } from '../format.js'
import './OrderCompletePage.css'

/**
 * The order summary after an approved payment (spec "I. Checkout View" note; C39-C42): what was
 * bought, the cost, where it ships and the card charged. Checkout passes the order it just placed
 * in location.state, so nothing is fetched; after a reload or from a saved link the order is
 * loaded by the id in the URL instead (only the customer who placed it can see it).
 */
export default function OrderCompletePage() {
  const { orderId } = useParams()
  const passed = useLocation().state?.order
  const [order, setOrder] = useState(passed && String(passed.id) === orderId ? passed : null)
  const [error, setError] = useState(null)

  useEffect(() => {
    if (order) return undefined
    const controller = new AbortController()
    getOrder(orderId, { signal: controller.signal })
      .then(setOrder)
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure)
      })
    return () => controller.abort()
  }, [orderId, order])

  if (error?.status === 404 || error?.status === 400) {
    return (
      <section className="order-complete">
        <h1>Order not found</h1>
        <p>We could not find that order in your account.</p>
        <Link to="/catalog">Continue shopping</Link>
      </section>
    )
  }
  if (error) return <p role="alert">Could not load your order: {error.message}</p>
  if (!order) return <p role="status">Loading your order…</p>

  const address = order.shippingAddress
  const { payment } = order

  return (
    <section className="order-complete">
      <header className="order-complete__header">
        <h1>Thank you for your order!</h1>
        <p role="status">
          Order <strong>#{order.id}</strong> was placed on {formatDateTime(order.createdAt)} and has been added to your{' '}
          <Link to="/account">purchase history</Link>.
        </p>
      </header>

      <div className="order-complete__layout">
        <OrderSummary order={order} title="What you bought" />

        <div className="order-complete__details">
          <section className="panel" aria-labelledby="order-ship-to">
            <h2 id="order-ship-to">Shipping to</h2>
            <p>
              {address.fullName && (
                <>
                  {address.fullName}
                  <br />
                </>
              )}
              {formatAddress(address)}
            </p>
          </section>

          <section className="panel" aria-labelledby="order-payment">
            <h2 id="order-payment">Payment approved</h2>
            <p>
              {payment.cardBrand} ending in {payment.last4}
              {payment.reference && (
                <>
                  <br />
                  <span className="muted">Reference {payment.reference}</span>
                </>
              )}
            </p>
          </section>
        </div>
      </div>

      <div className="order-complete__actions">
        <Link className="button button--primary" to="/catalog">
          Continue shopping
        </Link>
        <Link className="button" to="/account">
          View purchase history
        </Link>
      </div>
    </section>
  )
}
