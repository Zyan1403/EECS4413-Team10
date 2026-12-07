import { MAX } from '../forms/rules.js'

const MAX_CARD_HOLDER = MAX.cardHolder

/** Blank card form. The full number and CVV only ever live in this form and the request. */
export const EMPTY_CARD = { cardHolder: '', cardNumber: '', expiry: '', cvv: '' }

/** True when no field has been filled in, so the card can be left out entirely. */
export function isCardEmpty(card) {
  return Object.values(card).every((value) => value.trim() === '')
}

/**
 * Returns { fieldName: message } for a half-filled or invalid card, or {} when it is fine.
 * Mirrors the backend's rules (13-19 digits, MM/YY not in the past, 3-4 digit CVV) so most
 * mistakes are caught before sending; the backend still checks everything.
 *
 * @param {Date} [today] injectable for tests
 * @param {{ required?: boolean, requireCvv?: boolean }} [options]
 *   required: a blank card is an error too; requireCvv: the CVV must be given (paying with a
 *   typed card at checkout needs it, saving one does not)
 */
export function validateCard(card, today = new Date(), { required = false, requireCvv = false } = {}) {
  if (!required && isCardEmpty(card)) return {}
  const errors = {}
  if (card.cardHolder.trim() === '') errors.cardHolder = 'Name on the card is required.'
  else if (card.cardHolder.trim().length > MAX_CARD_HOLDER) errors.cardHolder = `Use at most ${MAX_CARD_HOLDER} characters.`
  if (!/^\d( ?\d){12,18}$/.test(card.cardNumber.trim())) errors.cardNumber = 'Enter 13 to 19 digits.'

  const match = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(card.expiry.trim())
  if (!match) {
    errors.expiry = 'Use the format MM/YY.'
  } else {
    const year = 2000 + Number(match[2])
    const month = Number(match[1])
    // A card is good through the end of its expiry month.
    if (year < today.getFullYear() || (year === today.getFullYear() && month < today.getMonth() + 1)) {
      errors.expiry = 'This card has expired.'
    }
  }
  if (card.cvv.trim() !== '' && !/^\d{3,4}$/.test(card.cvv.trim())) errors.cvv = 'Enter 3 or 4 digits.'
  else if (requireCvv && card.cvv.trim() === '') errors.cvv = 'Enter the 3 or 4 digits on the back of the card.'
  return errors
}

/** A saved card on one line, without its number: "Visa ending in 4242, expires 08/29". */
export function formatCard(card) {
  return `${card.cardBrand} ending in ${card.last4}, expires ${card.expiry}`
}

/** The card as the backend wants it: trimmed, with a blank CVV left out. */
export function toCardInput(card) {
  const result = {
    cardHolder: card.cardHolder.trim(),
    cardNumber: card.cardNumber.trim(),
    expiry: card.expiry.trim(),
  }
  if (card.cvv.trim() !== '') result.cvv = card.cvv.trim()
  return result
}
