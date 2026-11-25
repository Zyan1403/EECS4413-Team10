import { getCart, mergeGuestCart } from '../api/cart.js'
import { clearGuestCart, readGuestCart } from './guestCart.js'

let inFlight = null

/**
 * Loads the signed-in user's saved cart. If this browser still holds a guest cart, it is merged
 * into the saved one first (items picked before signing in or registering are kept, C32) and
 * then cleared, but only once the backend has accepted it.
 *
 * Callers that ask at the same moment (the header badge and the cart page both do, right after
 * sign-in) share one request. That matters: the backend ADDS merged quantities, so merging the
 * same guest cart twice would double it.
 *
 * @throws {ApiError} if the request fails
 */
export function loadSavedCart() {
  if (!inFlight) {
    inFlight = (async () => {
      const guest = readGuestCart()
      if (guest.items.length === 0) return getCart()
      const cart = await mergeGuestCart(guest.items)
      clearGuestCart()
      return cart
    })().finally(() => {
      inFlight = null
    })
  }
  return inFlight
}
