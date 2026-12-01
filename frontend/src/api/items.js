import { api } from './client.js'

// Catalog endpoints (backend: ItemController). Public: they work signed out.

/**
 * GET /api/items: one page of the catalog. Every filter is optional; empty ones are left out.
 *
 * @param {{ category?: string, brand?: string, model?: string, q?: string, sort?: string,
 *           page?: number, size?: number }} filters
 *   category: a section slug, e.g. "guitars". sort: name_asc (default), name_desc, price_asc or
 *   price_desc. page counts from 0.
 * @returns {Promise<{ content: object[], page: number, size: number, totalElements: number,
 *                     totalPages: number }>} each item is { id, sku, name, brand, model,
 *   category: { id, slug, name }, price, quantity, imageUrl }
 */
export function listItems(filters = {}, options) {
  return api.get('/items' + queryString(filters), options)
}

/**
 * GET /api/items/facets: the brands and models to offer in the filter menus.
 * Brands follow the category; models follow the category and the brand.
 *
 * @returns {Promise<{ brands: string[], models: string[] }>}
 */
export function getFacets({ category, brand } = {}, options) {
  return api.get('/items/facets' + queryString({ category, brand }), options)
}

/**
 * GET /api/items/bestsellers: the shop floor's bestsellers shelf (bonus B07). In-stock products,
 * most units sold first; products that never sold fill any places left, with unitsSold 0.
 *
 * @param {{ limit?: number }} [params] limit: 1 to 12, default 6
 * @returns {Promise<object[]>} ItemSummary objects (see listItems) with a `unitsSold` number
 */
export function listBestsellers({ limit } = {}, options) {
  return api.get('/items/bestsellers' + queryString({ limit }), options)
}

/** GET /api/items/{id}: one product, including the quantity in stock. */
export function getItem(id, options) {
  return api.get(`/items/${encodeURIComponent(id)}`, options)
}

/** { category: "amps", brand: "" } -> "?category=amps". Leaves out empty values. */
function queryString(values) {
  const params = new URLSearchParams()
  for (const [name, value] of Object.entries(values)) {
    if (value !== undefined && value !== null && value !== '') params.set(name, value)
  }
  const text = params.toString()
  return text ? `?${text}` : ''
}
