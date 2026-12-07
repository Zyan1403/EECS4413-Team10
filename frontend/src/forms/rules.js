/**
 * Format and length rules shared by the forms. The lengths are the backend's (its request DTOs
 * and the database columns behind them), so a form refuses what the backend would refuse. The
 * postal code and phone rules are stricter than the backend's on purpose: they catch typos
 * before checkout, while still accepting addresses outside Canada as typed.
 */

/** Longest value the backend accepts for each field. */
export const MAX = {
  name: 100, // firstName, lastName
  email: 255,
  phone: 20,
  fullName: 200,
  street: 200,
  city: 100,
  province: 50,
  country: 50,
  postalCode: 20,
  cardHolder: 200,
}

/** "Use at most 100 characters." when the value is too long, otherwise ''. */
export function checkLength(value, max) {
  return value.trim().length > max ? `Use at most ${max} characters.` : ''
}

const PHONE_CHARACTERS = /^[\d\s+().-]+$/
const MIN_PHONE_DIGITS = 7
const MAX_PHONE_DIGITS = 15 // the international maximum (E.164)

/**
 * Why a phone number can't be right, or '' when it looks fine. A blank phone is fine here:
 * every phone field is optional, so the caller decides whether blank is allowed.
 */
export function checkPhone(value) {
  const phone = value.trim()
  if (phone === '') return ''
  if (!PHONE_CHARACTERS.test(phone)) return 'Use only digits, spaces, +, -, ( and ).'
  const digits = phone.replace(/\D/g, '').length
  if (digits < MIN_PHONE_DIGITS || digits > MAX_PHONE_DIGITS) {
    return `Enter a phone number with ${MIN_PHONE_DIGITS} to ${MAX_PHONE_DIGITS} digits.`
  }
  return checkLength(phone, MAX.phone)
}

const CANADIAN_POSTAL_CODE = /^([A-Za-z]\d[A-Za-z])[ -]?(\d[A-Za-z]\d)$/

/** True when the address is in Canada: the country is blank (the backend fills in Canada) or says so. */
export function isCanada(country) {
  const name = (country ?? '').trim().toLowerCase()
  return name === '' || name === 'canada' || name === 'ca'
}

/**
 * Why a postal code can't be right, or '' when it looks fine. In Canada it must look like
 * "M3J 1P3" (the space is optional); elsewhere any code up to the backend's length is accepted.
 * A blank code is left to the caller's "required" check.
 */
export function checkPostalCode(value, country) {
  const code = value.trim()
  if (code === '') return ''
  if (isCanada(country) && !CANADIAN_POSTAL_CODE.test(code)) return 'Enter a postal code like M3J 1P3.'
  return checkLength(code, MAX.postalCode)
}

/** A Canadian postal code in the usual form, "m3j1p3" -> "M3J 1P3"; anything else just trimmed. */
export function normalizePostalCode(value, country) {
  const code = value.trim()
  const match = isCanada(country) ? CANADIAN_POSTAL_CODE.exec(code) : null
  return match ? `${match[1]} ${match[2]}`.toUpperCase() : code
}
