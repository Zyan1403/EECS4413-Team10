import { api } from './client.js'

/**
 * GET /api/health. Resolves when the backend and its database are up;
 * throws an ApiError otherwise (status 503 means the backend is up but the database is not).
 */
export function getHealth(options) {
  return api.get('/health', options)
}
