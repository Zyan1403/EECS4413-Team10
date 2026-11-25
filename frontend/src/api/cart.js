import { api } from './client.js'

// Cart endpoints (backend: CartController). The page-level functions (add, change quantity,
// remove, merge, guest pricing) arrive with the cart page (T50); the header only needs the count.

/**
 * GET /api/cart: the signed-in customer's saved cart. 401 if not signed in.
 * Returns { lines: [...], itemCount, total } where itemCount is the units across all lines.
 */
export function getCart(options) {
  return api.get('/cart', options)
}
