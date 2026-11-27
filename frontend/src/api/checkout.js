import { api } from './client.js'

// Checkout endpoints (backend: CheckoutController). getCheckoutPreview and placeOrder need the
// login cookie; registerAtCheckout is for signed-out shoppers.

/**
 * GET /api/checkout: what the checkout page shows before "Confirm order".
 * Returns { lines, itemCount, subtotal, tax, shippingCost, total,
 *           shippingAddress,   // the saved Address, or null
 *           paymentMethod }    // the saved { cardHolder, cardBrand, last4, expiry }, or null
 * where lines are the cart lines (see cart.js). 409 CART_EMPTY, or 409 OUT_OF_STOCK whose
 * error.details lists the short lines as { itemId, name, requested, available, discontinued }.
 */
export function getCheckoutPreview(options) {
  return api.get('/checkout', options)
}

/**
 * POST /api/checkout: "Confirm order". Leave shippingAddress or paymentMethod out to use the
 * saved one; send it to use a different one for this order only (a typed card needs its cvv).
 *
 * details: { shippingAddress?: AddressInput, paymentMethod?: { cardHolder, cardNumber, expiry, cvv } }
 * Returns the Order (see account.js getOrder) with status 201 when the payment is approved.
 * Otherwise nothing is saved and the cart is kept:
 *   402 PAYMENT_DENIED, message exactly "Credit Card Authorization Failed."
 *   409 OUT_OF_STOCK (details as above) or CART_EMPTY
 *   400 VALIDATION_FAILED with per-field details
 *   503 PAYMENT_UNAVAILABLE if the payment service is down
 */
export function placeOrder(details) {
  return api.post('/checkout', details)
}

/**
 * POST /api/checkout/register: creates an account on the way to checkout, moves the guest cart
 * into it and signs in (the backend sets the login cookie). Use AuthProvider's
 * registerAtCheckout, which also clears the guest cart, rather than calling this directly.
 *
 * details: { firstName, lastName, email, password, phone?,
 *            shippingAddress: AddressInput, billingAddress: AddressInput,   // both required
 *            paymentMethod?: CardInput, items: [{ itemId, quantity }] }
 * Returns { user, cart } (201). 409 EMAIL_TAKEN or 400 VALIDATION_FAILED; nothing is saved then.
 */
export function registerAtCheckout(details) {
  return api.post('/checkout/register', details)
}
