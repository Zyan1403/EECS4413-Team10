/**
 * Turns a failed request into messages for the form's fields.
 *
 * The backend names fields the way its request body does ("email", "shippingAddress.street",
 * "billingAddress.city", "paymentMethod.expiry"); the forms call them "email", "shipping.street",
 * "billing.city", "card.expiry".
 * It reports them either as a details list [{ field, message }] or, for the first problem only,
 * as one message "field: text". Both are understood here. Messages are reworded with
 * friendlyMessage(), so "must not be blank" reaches the customer as "Street is required."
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
    found[key] ??= friendlyMessage(field, message)
  }

  if (Array.isArray(error.details)) {
    for (const detail of error.details) {
      if (detail?.field && detail?.message) add(detail.field, detail.message)
    }
  }
  if (Object.keys(found).length === 0) {
    const single = /^([A-Za-z][\w.[\]]*): (.+)$/.exec(error.message ?? '')
    if (single) add(single[1], single[2])
  }
  return found
}

/** What each backend field is called on screen, by the last part of its name. */
const FIELD_LABELS = {
  firstName: 'First name',
  lastName: 'Last name',
  email: 'Email',
  password: 'Password',
  phone: 'Phone',
  fullName: 'Full name',
  street: 'Street',
  city: 'City',
  province: 'Province',
  country: 'Country',
  postalCode: 'Postal code',
  cardHolder: 'Name on card',
  cardNumber: 'Card number',
  expiry: 'Expiry',
  cvv: 'CVV',
  sku: 'SKU',
  name: 'Name',
  description: 'Description',
  categoryId: 'Category',
  brand: 'Brand',
  model: 'Model',
  price: 'Price',
  quantity: 'Quantity',
  imageUrl: 'Image URL',
  change: 'Change',
  note: 'Note',
  items: 'Cart',
  shippingAddress: 'Shipping address',
  billingAddress: 'Billing address',
  paymentMethod: 'Card',
  from: 'Start date',
  to: 'End date',
}

/**
 * The on-screen name of a backend field: "shippingAddress.postalCode" -> "Postal code",
 * "items[0].quantity" -> "Quantity". Unknown names are split from camelCase.
 */
export function fieldLabel(field) {
  const last = field.split('.').pop().replace(/\[\d+\]$/, '')
  if (FIELD_LABELS[last]) return FIELD_LABELS[last]
  const words = last.replace(/([a-z])([A-Z])/g, '$1 $2').toLowerCase()
  return words.charAt(0).toUpperCase() + words.slice(1)
}

/**
 * Rewords one of the backend's field messages as a sentence a customer can act on. The backend
 * uses Bean Validation's defaults ("must not be blank", "size must be between 0 and 200") and its
 * own short phrases ("must be MM/YY"); both read oddly on their own under a field.
 *
 * @param {string} field   the backend's field name, e.g. "shippingAddress.street"
 * @param {string} message the backend's message for it
 */
export function friendlyMessage(field, message) {
  const text = String(message ?? '').trim()
  const label = fieldLabel(field)

  if (/^must not be (blank|null|empty)$/i.test(text)) return `${label} is required.`
  const size = /^size must be between (\d+) and (\d+)$/i.exec(text)
  if (size) {
    return size[1] === '0' ? `Use at most ${size[2]} characters.` : `Use ${size[1]} to ${size[2]} characters.`
  }
  if (/well-formed email/i.test(text)) return 'Enter a valid email address.'
  const min = /^must be greater than or equal to (-?[\d.]+)$/i.exec(text)
  if (min) return `${label} must be ${min[1]} or more.`
  const max = /^must be less than or equal to (-?[\d.]+)$/i.exec(text)
  if (max) return `${label} must be ${max[1]} or less.`
  if (/^must be greater than 0$/i.test(text)) return `${label} must be more than 0.`
  if (/^numeric value out of bounds/i.test(text)) return `${label} has too many digits.`

  if (text === '') return `${label} is not valid.`
  // The backend's own short phrases: "must be MM/YY" -> "Expiry must be MM/YY."
  const sentence = /^(must|is|has|would|cannot|can't|should)\b/i.test(text) ? `${label} ${text}` : text
  const capitalised = sentence.charAt(0).toUpperCase() + sentence.slice(1)
  return /[.!?]$/.test(capitalised) ? capitalised : `${capitalised}.`
}

/**
 * The message to show at the top of a form when a request failed for a reason that isn't one
 * field: the server can't be reached, the sign-in expired, the server broke, and so on.
 *
 * @param {Error & { status?: number }} error usually an ApiError
 */
export function formMessageFrom(error) {
  const status = error?.status
  if (status === 0) return 'Could not reach the server. Check your connection and try again.'
  if (status === 401) return 'Your session has expired. Please sign in again.'
  if (status === 403) return 'You are not allowed to do that.'
  if (status >= 500) return 'Something went wrong on our side. Please try again.'
  return error?.message || 'Something went wrong. Please try again.'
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
