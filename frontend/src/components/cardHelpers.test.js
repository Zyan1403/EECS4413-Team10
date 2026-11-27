import { describe, expect, it } from 'vitest'
import { EMPTY_CARD, toCardInput, validateCard } from './cardHelpers.js'

const today = new Date(2026, 10, 27) // November 27, 2026
const card = (changes = {}) => ({
  cardHolder: 'Sam Lee',
  cardNumber: '4242 4242 4242 4242',
  expiry: '08/29',
  cvv: '123',
  ...changes,
})

describe('validateCard', () => {
  it('accepts a good card', () => {
    expect(validateCard(card(), today)).toEqual({})
  })

  it('leaves a blank optional card alone, but requires one when asked', () => {
    expect(validateCard(EMPTY_CARD, today)).toEqual({})
    expect(Object.keys(validateCard(EMPTY_CARD, today, { required: true }))).toEqual([
      'cardHolder',
      'cardNumber',
      'expiry',
    ])
  })

  it('wants 13 to 19 digits', () => {
    expect(validateCard(card({ cardNumber: '4242' }), today).cardNumber).toBe('Enter 13 to 19 digits.')
    expect(validateCard(card({ cardNumber: '4242-4242-4242-4242' }), today).cardNumber).toBeDefined()
    expect(validateCard(card({ cardNumber: '4242424242424' }), today)).toEqual({})
  })

  it('treats a card as good through the end of its expiry month', () => {
    expect(validateCard(card({ expiry: '11/26' }), today)).toEqual({})
    expect(validateCard(card({ expiry: '10/26' }), today).expiry).toBe('This card has expired.')
    expect(validateCard(card({ expiry: '13/27' }), today).expiry).toBe('Use the format MM/YY.')
  })

  it('checks the CVV, and requires it only when paying', () => {
    expect(validateCard(card({ cvv: '12' }), today).cvv).toBe('Enter 3 or 4 digits.')
    expect(validateCard(card({ cvv: '' }), today)).toEqual({})
    expect(validateCard(card({ cvv: '' }), today, { requireCvv: true }).cvv).toBeDefined()
  })

  it('refuses a name on card longer than the backend allows', () => {
    expect(validateCard(card({ cardHolder: 'x'.repeat(201) }), today).cardHolder).toBe('Use at most 200 characters.')
  })
})

describe('toCardInput', () => {
  it('trims and leaves out a blank CVV', () => {
    expect(toCardInput(card({ cardHolder: ' Sam Lee ', cvv: ' ' }))).toEqual({
      cardHolder: 'Sam Lee',
      cardNumber: '4242 4242 4242 4242',
      expiry: '08/29',
    })
  })
})
