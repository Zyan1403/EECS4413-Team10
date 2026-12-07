import { MAX, checkLength, checkPhone, checkPostalCode, normalizePostalCode } from '../forms/rules.js'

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

/**
 * Returns { fieldName: message } for a half-filled or mistyped address, or {} when it is fine.
 * Lengths are the backend's; in Canada (country blank or "Canada") the postal code must look like
 * "M3J 1P3", and a phone may only use digits, spaces, +, -, ( and ).
 *
 * @param {{ required?: boolean }} [options] required: a blank address is an error too
 *   (checkout needs one); otherwise a blank address is fine and simply left out
 */
export function validateAddress(address, { required = false } = {}) {
  if (!required && isAddressEmpty(address)) return {}
  const errors = {}
  for (const key of ['street', 'city', 'province', 'country']) {
    const tooLong = checkLength(address[key], MAX[key])
    if (tooLong) errors[key] = tooLong
  }
  const postalCode = checkPostalCode(address.postalCode, address.country)
  if (postalCode) errors.postalCode = postalCode
  const phone = checkPhone(address.phone)
  if (phone) errors.phone = phone
  for (const [key, label] of REQUIRED) {
    if (address[key].trim() === '') errors[key] = `${label} is required.`
  }
  return errors
}

/**
 * A saved address (from the backend, or null) as form values, for editing it. Missing values
 * become '' and the backend-only fields (id, fullName) are left out: the backend fills in the
 * customer's own name when an address is saved without one.
 */
export function fromSavedAddress(saved) {
  const form = { ...EMPTY_ADDRESS }
  for (const key of Object.keys(EMPTY_ADDRESS)) form[key] = saved?.[key] ?? ''
  return form
}

/** A saved address on one line: "4700 Keele St, Toronto, ON M3J 1P3, Canada". */
export function formatAddress(address) {
  const place = [address.province, address.postalCode].filter(Boolean).join(' ')
  return [address.street, address.city, place, address.country].filter(Boolean).join(', ')
}

/**
 * The address as the backend wants it: trimmed, with blank optional fields left out, and a
 * Canadian postal code written the usual way ("m3j1p3" -> "M3J 1P3").
 */
export function toAddressInput(address) {
  const result = {}
  for (const [key, value] of Object.entries(address)) {
    if (value.trim() !== '') result[key] = value.trim()
  }
  if (result.postalCode) result.postalCode = normalizePostalCode(result.postalCode, address.country)
  return result
}
