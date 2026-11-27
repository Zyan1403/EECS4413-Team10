import { useEffect, useRef } from 'react'
import { Link } from 'react-router'

/**
 * What checkout shows when the payment service denies the card (spec "I. Checkout View" note;
 * C43, C44): exactly "Credit Card Authorization Failed.", then a choice to enter the payment
 * details again or quit. Nothing was charged or saved, and the cart is kept either way.
 *
 * @param {{ message: string, onRetry: () => void }} props
 *   message: the backend's message, which is exactly "Credit Card Authorization Failed."
 *   onRetry: goes back to the checkout form with what was entered still filled in
 */
export default function PaymentFailed({ message, onRetry }) {
  const heading = useRef(null)

  // Move focus here so a screen reader announces the result, as it would a new page.
  useEffect(() => {
    heading.current?.focus()
  }, [])

  return (
    <section className="payment-failed" aria-labelledby="payment-failed-title">
      <h2 id="payment-failed-title" ref={heading} tabIndex={-1}>
        Payment failed
      </h2>
      <p className="alert alert--error" role="alert">
        <strong>{message}</strong>
      </p>
      <p>Your card was not charged and your cart has not changed.</p>
      <div className="payment-failed__actions">
        <button type="button" className="button button--primary" onClick={onRetry}>
          Enter payment details again
        </button>
        <Link className="button" to="/cart">
          Quit checkout
        </Link>
      </div>
    </section>
  )
}
