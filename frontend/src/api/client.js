/**
 * The one place the frontend talks to the backend. Pages and components never call
 * fetch() directly; they use the functions in this folder (items.js, health.js, ...),
 * which use apiRequest() below.
 *
 * In development, Vite forwards /api to the Spring Boot backend (see vite.config.js).
 * Set VITE_API_BASE_URL only if the API lives on a different origin in production.
 */
const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '/api'

/**
 * Thrown for any failed request. Matches the backend's error body:
 * { "error": { "code": "NOT_FOUND", "message": "Item 99 not found" } }
 * Some errors also carry a list saying exactly what was wrong (a field, or a cart line that is
 * short of stock); it is available as `details`.
 */
export class ApiError extends Error {
  /**
   * @param {number} status  HTTP status, or 0 if the server could not be reached
   * @param {string} code    machine-readable code from the backend, e.g. "NOT_FOUND"
   * @param {string} message human-readable message, safe to show to the user
   * @param {any[]} [details] per-field or per-line problems from the backend, or []
   */
  constructor(status, code, message, details = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.details = details
  }
}

/**
 * Sends a request to the backend and returns the parsed JSON body.
 *
 * @param {string} path e.g. "/items/1" (BASE_URL is added in front)
 * @param {{ method?: string, body?: unknown, signal?: AbortSignal }} [options]
 * @returns {Promise<any>} the response body, or null if there is none
 * @throws {ApiError} if the server can't be reached or answers with an error status
 */
export async function apiRequest(path, { method = 'GET', body, signal } = {}) {
  const hasBody = body !== undefined
  let response
  try {
    response = await fetch(BASE_URL + path, {
      method,
      signal,
      credentials: 'include', // send the login cookie
      headers: hasBody ? { 'Content-Type': 'application/json' } : undefined,
      body: hasBody ? JSON.stringify(body) : undefined,
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error // the caller cancelled; not a server problem
    throw new ApiError(0, 'NETWORK_ERROR', 'Could not reach the server. Please try again.')
  }

  const data = await readJson(response)
  if (!response.ok) {
    throw new ApiError(
      response.status,
      data?.error?.code ?? `HTTP_${response.status}`,
      data?.error?.message ?? 'Something went wrong. Please try again.',
      data?.error?.details ?? [],
    )
  }
  return data
}

/** Parses the body as JSON, or returns null when it is empty or not JSON. */
async function readJson(response) {
  const text = await response.text()
  if (!text) return null
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

/** Shorthands: api.get('/items'), api.post('/auth/login', { email, password }), ... */
export const api = {
  get: (path, options) => apiRequest(path, { ...options, method: 'GET' }),
  post: (path, body, options) => apiRequest(path, { ...options, method: 'POST', body }),
  put: (path, body, options) => apiRequest(path, { ...options, method: 'PUT', body }),
  patch: (path, body, options) => apiRequest(path, { ...options, method: 'PATCH', body }),
  delete: (path, options) => apiRequest(path, { ...options, method: 'DELETE' }),
}
