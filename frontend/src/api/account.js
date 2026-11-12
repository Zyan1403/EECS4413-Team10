import { api } from './client.js'

// Account endpoints for the signed-in customer. The backend does not have these yet; this file
// is the contract it should implement. All of them need the login cookie (401 otherwise).
//
// GET /api/account returns:
//   {
//     id, email, firstName, lastName,
//     shippingAddress: Address | null,
//     billingAddress:  Address | null,
//     paymentMethod:   { cardHolder, cardBrand, last4, expiry } | null
//   }
//   where Address = { street, city, province, country, postalCode, phone }
//
// PUT /api/account takes { firstName, lastName, shippingAddress, billingAddress, paymentMethod }
// and returns the updated account. paymentMethod is { cardHolder, cardNumber, expiry } and is only
// sent when the customer typed a new card number. The backend must keep just the last 4 digits
// (never store the full number) and omit it from every response. Leaving it out keeps the saved card.
//
// GET /api/account/orders returns the customer's purchase history, newest first:
//   [{ id, createdAt, status, total, items: [{ name, quantity, unitPrice }] }]

/** GET /api/account: profile, saved addresses and saved card. */
export function getAccount(options) {
  return api.get('/account', options)
}

/** PUT /api/account: update name, addresses and (optionally) the saved card. */
export function updateAccount(changes, options) {
  return api.put('/account', changes, options)
}

/** GET /api/account/orders: purchase history, newest first. */
export function listOrders(options) {
  return api.get('/account/orders', options)
}
