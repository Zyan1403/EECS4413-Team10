import { api } from './client.js'

// Admin endpoints (backend: AdminOrderController, AdminCustomerController, AdminInventoryController).
// All of them need an admin's login cookie: signed out the backend answers 401, a customer gets 403.

/**
 * GET /api/admin/orders: the sales history, newest first, one page at a time (A01-A04).
 * Every filter is optional and empty ones are left out.
 *
 * @param {{ customerId?: number|string, itemId?: number|string, from?: string, to?: string,
 *           page?: number, size?: number }} filters
 *   from and to are "YYYY-MM-DD", inclusive, read as UTC days. page counts from 0.
 * @returns {Promise<{ content: Sale[], page: number, size: number, totalElements: number,
 *                     totalPages: number }>}
 *   Sale = an Order (see api/account.js) plus customer: { id, email, firstName, lastName }.
 * @throws {ApiError} 400 if a date is malformed or from is after to
 */
export function listSales(filters = {}, options) {
  return api.get('/admin/orders' + queryString(filters), options)
}

/**
 * GET /api/admin/customers: customers (never admins) whose name or email contains q, by id (A06).
 * Returns { content: Customer[], page, size, totalElements, totalPages } where
 * Customer = { id, email, firstName, lastName, phone, role, createdAt }.
 */
export function searchCustomers({ q, page = 0, size = 20 } = {}, options) {
  return api.get('/admin/customers' + queryString({ q, page, size }), options)
}

/**
 * GET /api/admin/customers/{id}: one customer with their saved addresses and card, the same
 * shape as GET /api/account (A07). 404 for a missing id or an admin's id.
 */
export function getCustomer(id, options) {
  return api.get(`/admin/customers/${encodeURIComponent(id)}`, options)
}

/**
 * PUT /api/admin/customers/{id}: changes { firstName, lastName, phone } and returns the
 * customer as saved (A08). A null or blank phone removes it. The email can't be changed.
 */
export function updateCustomer(id, changes, options) {
  return api.put(`/admin/customers/${encodeURIComponent(id)}`, changes, options)
}

/** GET /api/admin/customers/{id}/orders: one customer's purchase history, newest first (A07). */
export function listCustomerOrders(id, { page = 0, size = 20 } = {}, options) {
  return api.get(`/admin/customers/${encodeURIComponent(id)}/orders` + queryString({ page, size }), options)
}

/**
 * POST /api/admin/items: adds a product and returns it (A12).
 * item: { sku, name, description, categoryId, brand, model?, price, quantity, imageUrl? }
 * Without an image URL the backend uses /images/<sku>.jpg.
 *
 * @throws {ApiError} 409 SKU_TAKEN if the SKU is in use, 400 with per-field details otherwise
 */
export function addItem(item, options) {
  return api.post('/admin/items', item, options)
}

/**
 * POST /api/admin/items/{id}/stock: adds (change > 0) or removes (change < 0) units and returns
 * the item with its new stock (A11). Each change is logged with the admin and the optional note.
 *
 * @throws {ApiError} 400 on 'change' if it is 0, over a million either way, or would take the
 *   stock below 0
 */
export function adjustStock(id, { change, note }, options) {
  return api.post(`/admin/items/${encodeURIComponent(id)}/stock`, { change, note }, options)
}

/**
 * GET /api/admin/items/{id}/stock-history: every change to one product's stock, newest first (A10).
 * Returns { content: StockChange[], page, size, totalElements, totalPages } where
 * StockChange = { id, createdAt, change, quantityAfter, reason, orderId, changedBy, note },
 * reason is INITIAL, RESTOCK, ADJUSTMENT or SALE, orderId is set for sales, and changedBy is
 * { id, firstName, lastName, email } for the admin who made the change, or null.
 *
 * @throws {ApiError} 404 if there is no such product
 */
export function getStockHistory(id, { page = 0, size = 10 } = {}, options) {
  return api.get(`/admin/items/${encodeURIComponent(id)}/stock-history` + queryString({ page, size }), options)
}

/** { customerId: 2, from: "" } -> "?customerId=2". Leaves out empty values. */
function queryString(values) {
  const params = new URLSearchParams()
  for (const [name, value] of Object.entries(values)) {
    if (value !== undefined && value !== null && value !== '') params.set(name, value)
  }
  const text = params.toString()
  return text ? `?${text}` : ''
}
