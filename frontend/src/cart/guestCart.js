/**
 * The cart a signed-out shopper keeps in the browser (C22-C27 work without signing in).
 * Stored in localStorage as { "items": [{ "itemId": 1, "quantity": 2 }] }, which is exactly the
 * body that POST /api/cart/guest (pricing) and POST /api/cart/merge (after sign-in) expect.
 *
 * After changing it, call refreshCart() from useCart() so the header badge updates.
 */
const KEY = 'guestCart'

/** @returns {{ items: { itemId: number, quantity: number }[] }} an empty cart if nothing valid is stored */
export function readGuestCart() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY))
    const items = Array.isArray(parsed?.items) ? parsed.items : []
    return {
      items: items.filter(
        (line) => Number.isInteger(line?.itemId) && Number.isInteger(line?.quantity) && line.quantity > 0,
      ),
    }
  } catch {
    return { items: [] } // storage blocked (private window) or the value is not JSON
  }
}

/** Saves the guest cart. Silently does nothing if the browser blocks storage. */
export function writeGuestCart(items) {
  try {
    localStorage.setItem(KEY, JSON.stringify({ items }))
  } catch {
    // The cart just won't survive a reload.
  }
}

/** Empties the guest cart, e.g. once it has been merged into the saved cart after sign-in. */
export function clearGuestCart() {
  try {
    localStorage.removeItem(KEY)
  } catch {
    // Nothing to clear if storage is blocked.
  }
}

/** Units across every line, the same number the cart badge shows. */
export function countGuestItems(cart = readGuestCart()) {
  return cart.items.reduce((sum, line) => sum + line.quantity, 0)
}

export const GUEST_CART_KEY = KEY
