import { Link, Navigate, useLocation } from 'react-router'
import PagePlaceholder from '../components/PagePlaceholder.jsx'
import { formatMoney } from '../format.js'

/**
 * Where checkout goes once the payment is approved, with the order in location.state.order.
 * Placeholder: the full order summary page is T52.
 */
export default function OrderCompletePage() {
  const order = useLocation().state?.order
  if (!order) return <Navigate to="/" replace /> // opened directly, not from checkout

  return (
    <PagePlaceholder title="Order placed" spec="I. Checkout View (order summary)">
      <p role="status">
        Thank you! Order #{order.id} was placed for {formatMoney(order.total)}.
      </p>
      <Link to="/catalog">Continue shopping</Link>
    </PagePlaceholder>
  )
}
