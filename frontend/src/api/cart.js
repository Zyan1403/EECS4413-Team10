import { api } from './client.js'

// Cart endpoints (backend: CartController). Every one returns the whole cart, so a page can
// redraw from a single response:
//   { lines: [{ itemId, sku, name, brand, imageUrl, unitPrice, quantity, available,
//               enoughStock, lineTotal }], itemCount, total }
// itemCount is the units across all lines (the header badge); total is before tax and shipping.
// The signed-in functions need the login cookie (401 without it). Signed-out shoppers keep their
// cart in the browser (cart/guestCart.js) and use priceGuestCart().

/** GET /api/cart: the signed-in customer's saved cart. */
export function getCart(options) {
  return api.get('/cart', options)
}

/** POST /api/cart/items: adds `quantity` on top of any already in the cart. 409 OUT_OF_STOCK if too many. */
export function addCartItem(itemId, quantity, options) {
  return api.post('/cart/items', { itemId, quantity }, options)
}

/** PUT /api/cart/items/{itemId}: sets the quantity (1-99). Use removeCartItem to take it out. */
export function setCartQuantity(itemId, quantity, options) {
  return api.put(`/cart/items/${encodeURIComponent(itemId)}`, { quantity }, options)
}

/** DELETE /api/cart/items/{itemId}: takes the product out of the cart. */
export function removeCartItem(itemId, options) {
  return api.delete(`/cart/items/${encodeURIComponent(itemId)}`, options)
}

/**
 * GET /api/cart/check: can the saved cart be checked out as it is? Returns the cart if so.
 * Otherwise 409 OUT_OF_STOCK, whose error.details lists every short line as
 * { itemId, name, requested, available, discontinued }, or 409 CART_EMPTY.
 */
export function checkCart(options) {
  return api.get('/cart/check', options)
}

/**
 * POST /api/cart/guest: prices a signed-out shopper's cart from the live catalog. Saves nothing.
 * `items` is [{ itemId, quantity }] (the guest cart's lines). Products that no longer exist are
 * left out; lines over the stock are kept with enoughStock false.
 */
export function priceGuestCart(items, options) {
  return api.post('/cart/guest', { items }, options)
}

/**
 * POST /api/cart/merge: moves the guest cart into the saved one after sign-in. Never fails
 * because of stock (it caps at what is available). Clear the guest cart once this succeeds.
 */
export function mergeGuestCart(items, options) {
  return api.post('/cart/merge', { items }, options)
}
