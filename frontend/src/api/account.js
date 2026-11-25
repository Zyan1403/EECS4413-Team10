import { api } from './client.js'

// Account endpoints for the signed-in customer (backend: AccountController).
// All of them need the login cookie; without it the backend answers 401.

/**
 * GET /api/account: profile, default addresses and saved card.
 * Returns { id, email, firstName, lastName, phone,
 *           shippingAddress, billingAddress,   // Address or null
 *           paymentMethod }                    // { cardHolder, cardBrand, last4, expiry } or null
 * where Address = { id, fullName, street, city, province, country, postalCode, phone }.
 * The full card number is never returned.
 */
export function getAccount(options) {
  return api.get('/account', options)
}

/**
 * PUT /api/account: saves the whole profile and returns the updated account.
 * changes: { firstName, lastName, phone?, shippingAddress?, billingAddress?, paymentMethod? }
 * An address that is null or left out is removed. paymentMethod has three meanings:
 *   left out of the object -> keep the saved card
 *   null                   -> remove the saved card
 *   { cardHolder, cardNumber, expiry: "MM/YY", cvv? } -> replace it
 */
export function updateAccount(changes, options) {
  return api.put('/account', changes, options)
}

/**
 * GET /api/account/orders: purchase history, newest first, one page at a time.
 * Returns { content: Order[], page, size, totalElements, totalPages }.
 */
export function listOrders({ page = 0, size = 20 } = {}, options) {
  return api.get(`/account/orders?page=${page}&size=${size}`, options)
}

/**
 * GET /api/account/orders/{id}: one of the customer's orders (404 if it isn't theirs).
 * Order = { id, createdAt, status, lines: [{ itemId, name, unitPrice, quantity, lineTotal }],
 *           subtotal, tax, shippingCost, total, shippingAddress, payment: { cardBrand, last4, reference } }
 */
export function getOrder(id, options) {
  return api.get(`/account/orders/${encodeURIComponent(id)}`, options)
}
