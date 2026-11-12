import { api } from './client.js'

// Identity endpoints (backend: auth controller, see week1.md). The login cookie is set and
// cleared by the backend; the browser sends it automatically (see credentials in client.js).

/** GET /api/auth/me: the signed-in user, or an ApiError with status 401. */
export function getCurrentUser(options) {
  return api.get('/auth/me', options)
}

/** POST /api/auth/login: 401 for a wrong email or password (the message never says which). */
export function login(email, password) {
  return api.post('/auth/login', { email, password })
}

/**
 * POST /api/auth/register: creates a customer account.
 * Body: { firstName, lastName, email, password, shippingAddress? }.
 * 409 if the email is already registered; 400 if the backend rejects a field.
 */
export function register(details) {
  return api.post('/auth/register', details)
}

/** POST /api/auth/logout: clears the login cookie. */
export function logout() {
  return api.post('/auth/logout')
}
