import { api } from './client.js'

// Category endpoint (backend: CategoryController). Public.

/**
 * GET /api/categories: the store sections in display order, each with the number of products
 * it holds: [{ id, slug, name, itemCount, subcategories: [...] }].
 */
export function listCategories(options) {
  return api.get('/categories', options)
}
