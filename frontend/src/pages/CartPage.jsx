import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { checkCart, priceGuestCart, removeCartItem, setCartQuantity } from '../api/cart.js'
import { ApiError } from '../api/client.js'
import { useAuth } from '../auth/useAuth.js'
import QuantityControl from '../components/QuantityControl.jsx'
import { useCart } from '../cart/useCart.js'
import { readGuestCart, removeFromGuestCart, setGuestQuantity, writeGuestCart } from '../cart/guestCart.js'
import { loadSavedCart } from '../cart/loadSavedCart.js'
import { formatMoney } from '../format.js'

const EMPTY_CART = { lines: [], itemCount: 0, total: 0 }

/**
 * The shopping cart (spec "H. Shopping Cart View", C22-C28): change quantities, remove items, a
 * total that updates at once, "Continue shopping" and "Checkout". Works signed out too: the cart
 * then lives in the browser (cart/guestCart.js) and is priced by the backend.
 */
export default function CartPage() {
  const { user, loading: authLoading } = useAuth()
  const { setItemCount } = useCart()
  const navigate = useNavigate()

  const [cart, setCart] = useState(null) // null until the first load finishes
  const [loadError, setLoadError] = useState(null)
  const [busyId, setBusyId] = useState(null) // the line being changed, so it can't be changed twice
  const [lineErrors, setLineErrors] = useState({}) // itemId -> message shown under that line
  const [notice, setNotice] = useState(null) // { message, problems } from the checkout check
  const [checking, setChecking] = useState(false)

  const show = useCallback(
    (next) => {
      setCart(next)
      setItemCount(next.itemCount) // keeps the header badge in step
    },
    [setItemCount],
  )

  /** Prices the guest cart. Drops lines for products that no longer exist, so the badge stays true. */
  const priceGuest = useCallback(async (options) => {
    const { items } = readGuestCart()
    if (items.length === 0) return EMPTY_CART
    const priced = await priceGuestCart(items, options)
    const known = new Set(priced.lines.map((line) => line.itemId))
    if (items.some((line) => !known.has(line.itemId))) writeGuestCart(items.filter((l) => known.has(l.itemId)))
    return priced
  }, [])

  useEffect(() => {
    if (authLoading) return undefined
    const controller = new AbortController()
    const load = user ? loadSavedCart() : priceGuest({ signal: controller.signal })
    load
      .then((loaded) => {
        if (controller.signal.aborted) return
        setLoadError(null)
        show(loaded)
      })
      .catch((error) => {
        if (error.name !== 'AbortError') setLoadError(error.message)
      })
    return () => controller.abort()
  }, [user, authLoading, show, priceGuest])

  /** Runs one change to a line, then redraws from the backend's answer. */
  async function change(line, run) {
    setBusyId(line.itemId)
    setNotice(null)
    setLineErrors((errors) => ({ ...errors, [line.itemId]: undefined }))
    try {
      show(await run())
    } catch (error) {
      setLineErrors((errors) => ({ ...errors, [line.itemId]: error.message }))
    } finally {
      setBusyId(null)
    }
  }

  function setQuantity(line, requested) {
    let quantity = requested
    if (requested > line.available) {
      // Lowering a line that is over the stock goes straight to what is left. Anything else
      // over the stock is refused.
      if (requested < line.quantity && line.available > 0) {
        quantity = line.available
      } else {
        setLineErrors((errors) => ({
          ...errors,
          [line.itemId]: `Only ${line.available} in stock.`,
        }))
        return
      }
    }
    change(line, async () => {
      if (user) return setCartQuantity(line.itemId, quantity)
      const before = line.quantity
      setGuestQuantity(line.itemId, quantity)
      try {
        return await priceGuest()
      } catch (error) {
        setGuestQuantity(line.itemId, before) // pricing failed: keep the cart as it was
        throw error
      }
    })
  }

  function remove(line) {
    change(line, async () => {
      if (user) return removeCartItem(line.itemId)
      removeFromGuestCart(line.itemId)
      return priceGuest()
    })
  }

  async function checkout() {
    setNotice(null)
    if (!user) {
      navigate('/checkout') // the checkout page asks them to sign in or register (C30)
      return
    }
    setChecking(true)
    try {
      await checkCart()
      navigate('/checkout')
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      setNotice({ message: error.message, problems: error.details })
      if (error.status === 409) {
        // Stock or the cart changed under us: show what is true now.
        loadSavedCart().then(show).catch(() => {})
      }
    } finally {
      setChecking(false)
    }
  }

  if (authLoading || (!cart && !loadError)) return <p role="status">Loading your cart…</p>
  if (loadError) return <p role="alert">Could not load your cart: {loadError}</p>

  const lines = cart.lines
  if (lines.length === 0) {
    return (
      <section className="cart">
        <h1>Shopping cart</h1>
        <p>Your cart is empty.</p>
        <Link className="button" to="/catalog">
          Continue shopping
        </Link>
      </section>
    )
  }

  const short = lines.filter((line) => !line.enoughStock)

  return (
    <section className="cart">
      <h1>Shopping cart</h1>

      {notice && (
        <div role="alert" className="cart-notice">
          <p>{notice.message}</p>
          {notice.problems.length > 0 && (
            <ul>
              {notice.problems.map((problem) => (
                <li key={problem.itemId}>
                  {problem.name}:{' '}
                  {problem.discontinued ? 'no longer sold' : `you asked for ${problem.requested}, only ${problem.available} left`}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      <ul className="cart-lines">
        {lines.map((line) => (
          <li key={line.itemId} className="cart-line">
            {line.imageUrl && (
              <img
                src={line.imageUrl}
                alt=""
                width="80"
                height="80"
                onError={(event) => {
                  event.currentTarget.style.visibility = 'hidden' // picture missing: keep the layout
                }}
              />
            )}
            <div className="cart-line__info">
              <Link to={`/items/${line.itemId}`}>{line.name}</Link>
              <span className="muted">{line.brand}</span>
              <span>{formatMoney(line.unitPrice)} each</span>
              {!line.enoughStock && (
                <span className="cart-line__warn">
                  {line.available === 0 ? 'Sold out.' : `Only ${line.available} in stock.`} Lower the quantity or remove it.
                </span>
              )}
            </div>
            <QuantityControl
              name={line.name}
              quantity={line.quantity}
              available={line.available}
              disabled={busyId === line.itemId}
              onChange={(quantity) => setQuantity(line, quantity)}
            />
            <span className="cart-line__total">{formatMoney(line.lineTotal)}</span>
            <button
              type="button"
              className="link-button"
              aria-label={`Remove ${line.name} from the cart`}
              disabled={busyId === line.itemId}
              onClick={() => remove(line)}
            >
              Remove
            </button>
            {lineErrors[line.itemId] && (
              <p role="alert" className="cart-line__error">
                {lineErrors[line.itemId]}
              </p>
            )}
          </li>
        ))}
      </ul>

      <div className="cart-summary" aria-live="polite">
        <p>
          <span>
            Subtotal ({cart.itemCount} {cart.itemCount === 1 ? 'item' : 'items'})
          </span>
          <strong>{formatMoney(cart.total)}</strong>
        </p>
        <p className="muted">Tax and shipping are added at checkout.</p>
        <div className="cart-actions">
          <Link className="button" to="/catalog">
            Continue shopping
          </Link>
          <button
            type="button"
            className="button button--primary"
            disabled={short.length > 0 || checking}
            onClick={checkout}
          >
            {checking ? 'Checking…' : 'Checkout'}
          </button>
        </div>
        {short.length > 0 && <p className="cart-line__warn">Fix the items marked above before checking out.</p>}
      </div>
    </section>
  )
}
