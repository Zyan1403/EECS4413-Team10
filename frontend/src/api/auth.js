import { api } from './client.js'

// Identity endpoints (backend: AuthController). The login cookie is set and cleared by the
// backend and sent by the browser automatically (see credentials in client.js).
// A signed-in user looks like: { id, email, firstName, lastName, role } with role "CUSTOMER" or "ADMIN".

/** GET /api/auth/me: the signed-in user, or an ApiError with status 401. */
export function getCurrentUser(options) {
  return api.get('/auth/me', options)
}

/**
 * POST /api/auth/login: signs in and returns the user. The backend sets the login cookie.
 * 401 INVALID_CREDENTIALS for a wrong email or password (the message never says which).
 */
export function login(email, password) {
  return api.post('/auth/login', { email, password })
}

/**
 * POST /api/auth/register: creates a customer account (201) and returns the user.
 * It does NOT sign in; call login() afterwards (AuthProvider.register does both).
 *
 * details: { firstName, lastName, email, password (8-72 chars), phone?,
 *            shippingAddress?: { fullName?, street, city, province, country?, postalCode, phone? },
 *            paymentMethod?:   { cardHolder, cardNumber, expiry: "MM/YY", cvv? } }
 * 409 if the email is already registered; 400 VALIDATION_FAILED with per-field details otherwise.
 */
export function register(details) {
  return api.post('/auth/register', details)
}

/** POST /api/auth/logout: clears the login cookie. Always succeeds, even when already signed out. */
export function logout() {
  return api.post('/auth/logout')
}
