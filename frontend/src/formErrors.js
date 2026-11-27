/**
 * Turns a failed request into messages for the form's fields.
 *
 * The backend names fields the way its request body does ("email", "shippingAddress.street",
 * "billingAddress.city", "paymentMethod.expiry"); the forms call them "email", "shipping.street",
 * "billing.city", "card.expiry".
 * It reports them either as a details list [{ field, message }] or, for the first problem only,
 * as one message "field: text". Both are understood here.
 *
 * @param {Error & { details?: { field: string, message: string }[] }} error
 * @returns {Record<string, string>} formKey -> message; empty when the error isn't about fields
 */
export function fieldErrorsFrom(error) {
  const found = {}
  const add = (field, message) => {
    const key = field
      .replace(/^shippingAddress\./, 'shipping.')
      .replace(/^billingAddress\./, 'billing.')
      .replace(/^paymentMethod\./, 'card.')
    found[key] ??= message
  }

  if (Array.isArray(error.details)) {
    for (const detail of error.details) {
      if (detail?.field && detail?.message) add(detail.field, detail.message)
    }
  }
  if (Object.keys(found).length === 0) {
    const single = /^([A-Za-z][\w.]*): (.+)$/.exec(error.message ?? '')
    if (single) add(single[1], single[2])
  }
  return found
}

/**
 * The errors whose key starts with `prefix.`, with the prefix removed: what AddressFields and
 * CardFields expect. errorsWithPrefix({ 'shipping.city': 'Required' }, 'shipping') -> { city: 'Required' }
 *
 * @param {Record<string, string>} errors
 * @param {string} prefix e.g. "shipping", "billing" or "card"
 */
export function errorsWithPrefix(errors, prefix) {
  const result = {}
  for (const [key, message] of Object.entries(errors)) {
    if (key.startsWith(`${prefix}.`)) result[key.slice(prefix.length + 1)] = message
  }
  return result
}

/**
 * Adds a sub-form's errors to `found` under `prefix.`, the reverse of errorsWithPrefix.
 * addPrefixed(found, 'card', { cvv: 'Required' }) sets found['card.cvv'].
 */
export function addPrefixed(found, prefix, errors) {
  for (const [key, message] of Object.entries(errors)) found[`${prefix}.${key}`] = message
}
