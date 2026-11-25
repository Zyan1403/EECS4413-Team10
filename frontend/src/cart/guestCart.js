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

/** Most units of one product the backend accepts in a single request. */
export const MAX_QUANTITY = 99

/** Adds `quantity` to a product's line, creating it if needed (like POST /api/cart/items). */
export function addToGuestCart(itemId, quantity) {
  const { items } = readGuestCart()
  const line = items.find((l) => l.itemId === itemId)
  if (line) line.quantity = Math.min(line.quantity + quantity, MAX_QUANTITY)
  else items.push({ itemId, quantity: Math.min(quantity, MAX_QUANTITY) })
  writeGuestCart(items)
}

/** Sets a product's quantity (1-99) in the guest cart. */
export function setGuestQuantity(itemId, quantity) {
  const { items } = readGuestCart()
  writeGuestCart(items.map((l) => (l.itemId === itemId ? { ...l, quantity } : l)))
}

/** Takes a product out of the guest cart. */
export function removeFromGuestCart(itemId) {
  writeGuestCart(readGuestCart().items.filter((l) => l.itemId !== itemId))
}
