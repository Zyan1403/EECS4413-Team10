/** How each order status reads on the admin pages. */
export const STATUS_LABELS = { PAID: 'Paid', CANCELLED: 'Cancelled', DENIED: 'Payment denied' }

/** "Sam Lee" from a customer record, falling back to the email. */
export function customerName(customer) {
  const name = [customer.firstName, customer.lastName].filter(Boolean).join(' ')
  return name || customer.email
}

/** The backend refuses a bigger stock change than this either way (StockAdjustmentRequest.MAX_CHANGE). */
export const MAX_STOCK_CHANGE = 1_000_000

/**
 * Why a typed stock change ("+5", "-2") can't be sent, or '' when it is fine.
 *
 * @param {string} text    what the admin typed
 * @param {number} inStock the stock level shown, so removing more than that is caught here
 */
export function checkStockChange(text, inStock) {
  const value = text.trim()
  if (value === '') return 'Enter how many units to add (e.g. 5) or remove (e.g. -2).'
  if (!/^[+-]?\d+$/.test(value)) return 'Enter a whole number of units.'
  const amount = Number(value)
  if (amount === 0) return 'The change can’t be 0.'
  if (Math.abs(amount) > MAX_STOCK_CHANGE) {
    return `Change at most ${MAX_STOCK_CHANGE.toLocaleString('en-CA')} units at a time.`
  }
  if (inStock + amount < 0) return `Only ${inStock} in stock, so at most ${inStock} can be removed.`
  return ''
}

/** A whole number of 0 or more from a URL parameter, or `fallback` for anything else. */
export function wholeNumberParam(value, fallback = 0) {
  return /^\d+$/.test(value ?? '') ? Number(value) : fallback
}
