import { useEffect, useState } from 'react'
import { flushSync } from 'react-dom'
import { Link, useNavigate } from 'react-router'
import { getCheckoutPreview, placeOrder } from '../api/checkout.js'
import { useAuth } from '../auth/useAuth.js'
import { loadSavedCart } from '../cart/loadSavedCart.js'
import { useCart } from '../cart/useCart.js'
import AddressFields from '../components/AddressFields.jsx'
import { EMPTY_ADDRESS, formatAddress, toAddressInput, validateAddress } from '../components/addressHelpers.js'
import CardFields from '../components/CardFields.jsx'
import { EMPTY_CARD, formatCard, toCardInput, validateCard } from '../components/cardHelpers.js'
import CheckoutSignUp from '../components/checkout/CheckoutSignUp.jsx'
import OrderSummary from '../components/checkout/OrderSummary.jsx'
import PaymentFailed from '../components/checkout/PaymentFailed.jsx'
import SavedOrNew from '../components/checkout/SavedOrNew.jsx'
import { addPrefixed, errorsWithPrefix, fieldErrorsFrom } from '../formErrors.js'
import './CheckoutPage.css'

/**
 * Checkout (spec "I. Checkout View"; C29-C37, C43, C44). Signed out: sign in, or create an
 * account right here, keeping the cart either way. Signed in: review the order, choose the saved
 * or a different shipping address and card, and "Confirm order". An approved order goes to its
 * summary page (OrderCompletePage); a denied card shows PaymentFailed, with retry or quit.
 */
export default function CheckoutPage() {
  const { user, loading } = useAuth()

  if (loading) return <p role="status">Loading…</p>
  return user ? <SignedInCheckout /> : <SignedOutCheckout />
}

/** C30-C32: sign in, or create an account with the default billing and shipping details. */
function SignedOutCheckout() {
  const { itemCount } = useCart()

  if (itemCount === 0) return <EmptyCart />

  return (
    <section className="checkout">
      <h1>Checkout</h1>
      <p>
        Sign in or create an account to check out. The {itemCount} {itemCount === 1 ? 'item' : 'items'} in your{' '}
        <Link to="/cart">cart</Link> stay in it either way.
      </p>

      <section className="panel checkout__sign-in" aria-labelledby="checkout-sign-in-title">
        <h2 id="checkout-sign-in-title">Have an account?</h2>
        <Link className="button button--primary" to="/login" state={{ from: '/checkout' }}>
          Sign in to check out
        </Link>
      </section>

      <CheckoutSignUp />
    </section>
  )
}

/** C33-C37: the order, the saved or a different address and card, and "Confirm order" (C43, C44 on denial). */
function SignedInCheckout() {
  const { setItemCount } = useCart()
  const navigate = useNavigate()

  const [preview, setPreview] = useState(null) // null until loaded
  const [loadError, setLoadError] = useState(null)
  const [useSavedAddress, setUseSavedAddress] = useState(true)
  const [address, setAddress] = useState(EMPTY_ADDRESS)
  const [useSavedCard, setUseSavedCard] = useState(true)
  const [card, setCard] = useState(EMPTY_CARD)
  const [errors, setErrors] = useState({})
  const [orderError, setOrderError] = useState(null) // the ApiError from "Confirm order"
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    // Right after signing in, the guest cart may still be moving into the saved one. Waiting for
    // that (loadSavedCart shares the request already running) keeps the preview from missing it.
    loadSavedCart()
      .then(() => getCheckoutPreview({ signal: controller.signal }))
      .then((loaded) => {
        setPreview(loaded)
        setItemCount(loaded.itemCount)
      })
      .catch((error) => {
        if (!controller.signal.aborted) setLoadError(error)
      })
    return () => controller.abort()
  }, [setItemCount])

  if (loadError?.code === 'CART_EMPTY') return <EmptyCart />
  if (loadError?.code === 'OUT_OF_STOCK') {
    return (
      <section className="checkout">
        <h1>Checkout</h1>
        <StockProblems error={loadError} />
      </section>
    )
  }
  if (loadError) return <p role="alert">Could not load checkout: {loadError.message}</p>
  if (!preview) return <p role="status">Loading checkout…</p>

  // Only a saved one can be used; with nothing saved the fields are the only choice.
  const savedAddress = useSavedAddress && Boolean(preview.shippingAddress)
  const savedCard = useSavedCard && Boolean(preview.paymentMethod)

  function validate() {
    const found = {}
    if (!savedAddress) addPrefixed(found, 'shipping', validateAddress(address, { required: true }))
    if (!savedCard) addPrefixed(found, 'card', validateCard(card, new Date(), { required: true, requireCvv: true }))
    return found
  }

  async function confirmOrder(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setOrderError(null)
    if (Object.keys(found).length > 0) return

    // Left out means "use the saved one" (C35); sent means "this order only" (C36).
    const details = {}
    if (!savedAddress) details.shippingAddress = toAddressInput(address)
    if (!savedCard) details.paymentMethod = toCardInput(card)

    // The button stays disabled until the answer comes back, so one click is one payment request.
    setSubmitting(true)
    try {
      const order = await placeOrder(details)
      setItemCount(0) // the backend emptied the cart (C41)
      // replace: Back from the summary should not return to a checkout whose cart is gone.
      navigate(`/checkout/complete/${order.id}`, { replace: true, state: { order } })
    } catch (error) {
      setSubmitting(false)
      setErrors(fieldErrorsFrom(error))
      setOrderError(error)
    }
  }

  /** "Enter payment details again" (C44): back to the form, still filled in, at the payment part. */
  function retry() {
    flushSync(() => setOrderError(null)) // draw the form again before moving focus into it
    document.getElementById('checkout-payment')?.focus()
  }

  const denied = orderError?.code === 'PAYMENT_DENIED'

  return (
    <section className="checkout">
      <h1>Checkout</h1>

      <div className="checkout__layout">
        {denied ? (
          <PaymentFailed message={orderError.message} onRetry={retry} />
        ) : (
          <form onSubmit={confirmOrder} noValidate className="checkout__form">
            <SavedOrNew
              name="shipping-choice"
              legend="Shipping address"
              saved={preview.shippingAddress && formatAddress(preview.shippingAddress)}
              savedLabel="Ship to my saved address"
              otherLabel="Ship to a different address for this order"
              emptyNote="You have no saved address. Enter where to ship this order."
              useSaved={useSavedAddress}
              onUseSavedChange={setUseSavedAddress}
              disabled={submitting}
            >
              <AddressFields
                prefix="checkout-shipping"
                value={address}
                errors={errorsWithPrefix(errors, 'shipping')}
                onChange={setAddress}
              />
            </SavedOrNew>

            <SavedOrNew
              id="checkout-payment"
              name="card-choice"
              legend="Payment"
              saved={preview.paymentMethod && formatCard(preview.paymentMethod)}
              savedLabel="Pay with my saved card"
              otherLabel="Pay with a different card for this order"
              emptyNote="You have no saved card. Enter the card to pay with."
              useSaved={useSavedCard}
              onUseSavedChange={setUseSavedCard}
              disabled={submitting}
            >
              <CardFields
                prefix="checkout-card"
                value={card}
                errors={errorsWithPrefix(errors, 'card')}
                onChange={setCard}
                cvvRequired
              />
            </SavedOrNew>

            {orderError && <OrderError error={orderError} />}

            <button type="submit" className="button button--primary" disabled={submitting}>
              {submitting ? 'Placing order…' : 'Confirm order'}
            </button>
          </form>
        )}

        <OrderSummary order={preview} />
      </div>
    </section>
  )
}

/**
 * Why "Confirm order" did not go through, other than a denied card (that is PaymentFailed).
 * Nothing was charged or saved, and the cart is kept.
 */
function OrderError({ error }) {
  if (error.code === 'OUT_OF_STOCK' || error.code === 'CART_EMPTY') return <StockProblems error={error} />
  const message = error.code === 'VALIDATION_FAILED' ? 'Please fix the highlighted fields.' : error.message
  return (
    <p className="alert alert--error" role="alert">
      {message}
    </p>
  )
}

/** C29: the cart asks for more than is in stock (or is empty); it has to be fixed in the cart. */
function StockProblems({ error }) {
  const problems = error.details ?? []
  return (
    <div className="alert alert--error" role="alert">
      <p>{error.message}</p>
      {problems.length > 0 && (
        <ul>
          {problems.map((problem) => (
            <li key={problem.itemId}>
              {problem.name}:{' '}
              {problem.discontinued
                ? 'no longer sold'
                : `you asked for ${problem.requested}, only ${problem.available} left`}
            </li>
          ))}
        </ul>
      )}
      <p>
        <Link to="/cart">Back to your cart</Link> to change it.
      </p>
    </div>
  )
}

function EmptyCart() {
  return (
    <section className="checkout">
      <h1>Checkout</h1>
      <p>Your cart is empty.</p>
      <Link className="button" to="/catalog">
        Continue shopping
      </Link>
    </section>
  )
}
