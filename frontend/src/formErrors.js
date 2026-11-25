/**
 * Turns a failed request into messages for the form's fields.
 *
 * The backend names fields the way its request body does ("email", "shippingAddress.street",
 * "paymentMethod.expiry"); the register form calls them "email", "shipping.street", "card.expiry".
 * It reports them either as a details list [{ field, message }] or, for the first problem only,
 * as one message "field: text". Both are understood here.
 *
 * @param {Error & { details?: { field: string, message: string }[] }} error
 * @returns {Record<string, string>} formKey -> message; empty when the error isn't about fields
 */
export function fieldErrorsFrom(error) {
  const found = {}
  const add = (field, message) => {
    const key = field.replace(/^shippingAddress\./, 'shipping.').replace(/^paymentMethod\./, 'card.')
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
