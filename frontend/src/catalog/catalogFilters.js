/**
 * The catalog keeps its filters in the URL (/catalog?category=amps&brand=Fender&sort=price_asc&page=2),
 * so a view can be bookmarked or shared, the back button works, and the shop floor and the
 * header search can link straight to a filtered view. These helpers read and change them.
 *
 * In the URL, `page` counts from 1 (what people see); the API counts from 0.
 */

/** Products per page: a 4 x 3 grid on a wide screen. */
export const PAGE_SIZE = 12

/** The sort orders the API accepts (T26), in the order the menu shows them. */
export const SORTS = [
  { value: 'name_asc', label: 'Name: A to Z' },
  { value: 'name_desc', label: 'Name: Z to A' },
  { value: 'price_asc', label: 'Price: low to high' },
  { value: 'price_desc', label: 'Price: high to low' },
]

const FILTER_NAMES = ['category', 'brand', 'model', 'q', 'sort']

/**
 * The filters in the URL. Missing ones are ''. A page that isn't a whole number of 1 or more
 * (e.g. ?page=abc) is treated as page 1.
 *
 * @param {URLSearchParams} params
 */
export function readFilters(params) {
  const filters = {}
  for (const name of FILTER_NAMES) filters[name] = (params.get(name) ?? '').trim()
  const page = Number(params.get('page'))
  filters.page = Number.isInteger(page) && page >= 1 ? page : 1
  return filters
}

/** True if any filter (not counting the sort or the page) narrows the list. */
export function hasFilters(filters) {
  return Boolean(filters.category || filters.brand || filters.model || filters.q)
}

/**
 * The URL search params after a change. Empty values are removed. Any change other than the
 * page goes back to page 1. A new category clears the brand and model (they may not exist in
 * it), and a new brand clears the model.
 *
 * @param {URLSearchParams} params the current ones (not modified)
 * @param {{ category?: string, brand?: string, model?: string, q?: string, sort?: string, page?: number }} changes
 * @returns {URLSearchParams}
 */
export function withChanges(params, changes) {
  const next = new URLSearchParams(params)
  if ('category' in changes && changes.category !== next.get('category')) {
    next.delete('brand')
    next.delete('model')
  }
  if ('brand' in changes && changes.brand !== next.get('brand')) next.delete('model')
  if (!('page' in changes)) next.delete('page')

  for (const [name, value] of Object.entries(changes)) {
    const empty = value === undefined || value === null || value === '' || (name === 'page' && value <= 1)
    if (empty) next.delete(name)
    else next.set(name, String(value))
  }
  return next
}

/** "?category=amps" for a link, or "" when there are no params left. */
export function toSearch(params) {
  const text = params.toString()
  return text ? `?${text}` : ''
}
