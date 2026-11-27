import { useState } from 'react'
import { Link } from 'react-router'
import { addCartItem } from '../../api/cart.js'
import { ApiError } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import { addToGuestCart, MAX_QUANTITY, readGuestCart } from '../../cart/guestCart.js'
import { useCart } from '../../cart/useCart.js'
import QuantityControl from '../QuantityControl.jsx'

/**
 * Quantity and "Add to cart" on the product page (C22). Signed in, the product goes into the
 * saved cart on the server; signed out, into the guest cart in this browser (it is moved into
 * the saved cart on sign-in). Asking for more than is in stock, counting what is already in the
 * cart, is refused with a message (C29). After adding, links to the cart and back to shopping (C27).
 *
 * @param {{ item: { id: number, name: string, quantity: number, category: { slug: string, name: string } } }} props
 */
export default function AddToCart({ item }) {
  const { user, loading: authLoading } = useAuth()
  const { setItemCount, refreshCart } = useCart()
  const [quantity, setQuantity] = useState(1)
  const [busy, setBusy] = useState(false)
  const [outcome, setOutcome] = useState(null) // { added: n } or { error: message }

  const available = item.quantity
  if (available <= 0) {
    return (
      <div className="add-to-cart">
        <button type="button" className="pixel-button" disabled>
          Out of stock
        </button>
      </div>
    )
  }

  async function add() {
    setBusy(true)
    setOutcome(null)
    try {
      if (user) {
        const cart = await addCartItem(item.id, quantity)
        setItemCount(cart.itemCount)
      } else {
        // The guest cart lives in this browser, so check the stock here (the server re-checks at checkout).
        const inCart = readGuestCart().items.find((line) => line.itemId === item.id)?.quantity ?? 0
        if (inCart + quantity > available) {
          setOutcome({ error: tooMany(inCart, available) })
          return
        }
        addToGuestCart(item.id, quantity)
        await refreshCart()
      }
      setOutcome({ added: quantity })
      setQuantity(1)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      // e.g. 409 OUT_OF_STOCK when the saved cart already holds most of the stock.
      setOutcome({ error: error.message })
    } finally {
      setBusy(false)
    }
  }

  const sectionLink = `/catalog?category=${encodeURIComponent(item.category.slug)}`

  return (
    <div className="add-to-cart">
      <div className="add-to-cart__row">
        <QuantityControl
          name={item.name}
          quantity={quantity}
          available={Math.min(available, MAX_QUANTITY)}
          disabled={busy}
          onChange={(next) => setQuantity(Math.min(next, available, MAX_QUANTITY))}
          onInvalid={(message) => setOutcome({ error: message })}
        />
        <button type="button" className="pixel-button" disabled={busy || authLoading} onClick={add}>
          {busy ? 'Adding…' : 'Add to cart'}
        </button>
      </div>

      <div aria-live="polite">
        {outcome?.added && (
          <div className="add-to-cart__done">
            <p>
              Added {outcome.added} to your cart.
            </p>
            <Link className="pixel-button" to="/cart">
              View cart
            </Link>
            <Link className="pixel-button pixel-button--quiet" to={sectionLink}>
              Continue shopping
            </Link>
          </div>
        )}
      </div>
      {outcome?.error && (
        <p role="alert" className="add-to-cart__error">
          {outcome.error}
        </p>
      )}
    </div>
  )
}

/** Why a guest can't add that many: what the cart already holds, and what is left. */
function tooMany(inCart, available) {
  if (inCart >= available) return `Your cart already has all ${available} we have in stock.`
  if (inCart > 0) return `Your cart already has ${inCart}, and only ${available} are in stock. You can add ${available - inCart} more.`
  return `Only ${available} in stock.`
}
