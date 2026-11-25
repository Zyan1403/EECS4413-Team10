/** Blank address in the shape the backend uses. */
export const EMPTY_ADDRESS = { street: '', city: '', province: '', country: '', postalCode: '', phone: '' }

/**
 * Address fields that must be filled in once any field in the address has been started.
 * Country is not here: the backend fills in Canada when it is left blank.
 */
const REQUIRED = [
  ['street', 'Street'],
  ['city', 'City'],
  ['province', 'Province'],
  ['postalCode', 'Postal code'],
]

/** True when no field has been filled in, so the address can be left out entirely. */
export function isAddressEmpty(address) {
  return Object.values(address).every((value) => value.trim() === '')
}

/** Returns { fieldName: message } for a half-filled address, or {} when it is fine. */
export function validateAddress(address) {
  if (isAddressEmpty(address)) return {}
  const errors = {}
  for (const [key, label] of REQUIRED) {
    if (address[key].trim() === '') errors[key] = `${label} is required.`
  }
  return errors
}

/** The address as the backend wants it: trimmed, with blank optional fields left out. */
export function toAddressInput(address) {
  const result = {}
  for (const [key, value] of Object.entries(address)) {
    if (value.trim() !== '') result[key] = value.trim()
  }
  return result
}
