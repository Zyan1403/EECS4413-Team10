/**
 * The cart a signed-out shopper keeps in the browser (C22-C27 work without signing in).
 * Stored in localStorage as { "items": [{ "itemId": 1, "quantity": 2 }] }, which is exactly the
 * body that POST /api/cart/guest (pricing) and POST /api/cart/merge (after sign-in) expect.
 *
 * After changing it, call refreshCart() from useCart() so the header badge updates.
 */
const KEY = 'guestCart'

/**
 * Reads the stored cart, keeping only what the backend will accept: one line per product, at most
 * MAX_QUANTITY units each and MAX_LINES lines. One bad line would otherwise get every pricing and
 * merge request rejected.
 *
 * @returns {{ items: { itemId: number, quantity: number }[] }} an empty cart if nothing valid is stored
 */
export function readGuestCart() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY))
    const items = Array.isArray(parsed?.items) ? parsed.items : []
    const quantities = new Map()
    for (const line of items) {
      const { itemId, quantity } = line ?? {}
      if (!Number.isSafeInteger(itemId) || itemId < 1 || !Number.isInteger(quantity) || quantity < 1) continue
      quantities.set(itemId, Math.min((quantities.get(itemId) ?? 0) + quantity, MAX_QUANTITY))
    }
    return {
      items: [...quantities].slice(0, MAX_LINES).map(([itemId, quantity]) => ({ itemId, quantity })),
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

/** Most products the backend accepts in one guest cart. */
const MAX_LINES = 100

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
