import { api } from './client.js'

// Catalog endpoints (backend: ItemController). Filters, search and sort get added here
// once the backend supports them.

/** GET /api/items: every item in the catalog. */
export function listItems(options) {
  return api.get('/items', options)
}

/** GET /api/items/{id}: one product, including the quantity in stock. */
export function getItem(id, options) {
  return api.get(`/items/${encodeURIComponent(id)}`, options)
}
