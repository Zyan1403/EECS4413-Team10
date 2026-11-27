import { describe, expect, it } from 'vitest'
import { errorsWithPrefix, fieldErrorsFrom, fieldLabel, formMessageFrom, friendlyMessage } from './formErrors.js'

describe('friendlyMessage', () => {
  it.each([
    ['shippingAddress.street', 'must not be blank', 'Street is required.'],
    ['firstName', 'must not be null', 'First name is required.'],
    ['shippingAddress.city', 'size must be between 0 and 100', 'Use at most 100 characters.'],
    ['password', 'size must be between 8 and 72', 'Use 8 to 72 characters.'],
    ['email', 'must be a well-formed email address', 'Enter a valid email address.'],
    ['paymentMethod.expiry', 'must be MM/YY', 'Expiry must be MM/YY.'],
    ['change', 'would take the stock below 0 (3 in stock)', 'Change would take the stock below 0 (3 in stock).'],
    ['categoryId', 'no category has id 99', 'No category has id 99.'],
    ['quantity', 'must be greater than or equal to 0', 'Quantity must be 0 or more.'],
    ['paymentMethod', 'your saved card has expired; enter a new card', 'Your saved card has expired; enter a new card.'],
  ])('%s: "%s" -> "%s"', (field, message, expected) => {
    expect(friendlyMessage(field, message)).toBe(expected)
  })
})

describe('fieldLabel', () => {
  it('names nested and listed fields by their last part', () => {
    expect(fieldLabel('billingAddress.postalCode')).toBe('Postal code')
    expect(fieldLabel('items[0].quantity')).toBe('Quantity')
    expect(fieldLabel('somethingNew')).toBe('Something new')
  })
})

describe('fieldErrorsFrom', () => {
  it('maps the backend field names to the form keys', () => {
    const error = {
      details: [
        { field: 'shippingAddress.street', message: 'must not be blank' },
        { field: 'paymentMethod.cvv', message: 'is required at checkout' },
        { field: 'email', message: 'must be a well-formed email address' },
      ],
    }
    expect(fieldErrorsFrom(error)).toEqual({
      'shipping.street': 'Street is required.',
      'card.cvv': 'CVV is required at checkout.',
      email: 'Enter a valid email address.',
    })
  })

  it('keeps the first message when a field is named twice', () => {
    const error = {
      details: [
        { field: 'email', message: 'must not be blank' },
        { field: 'email', message: 'size must be between 0 and 255' },
      ],
    }
    expect(fieldErrorsFrom(error)).toEqual({ email: 'Email is required.' })
  })

  it('falls back to a "field: message" message', () => {
    expect(fieldErrorsFrom({ message: 'billingAddress.city: must not be blank' })).toEqual({
      'billing.city': 'City is required.',
    })
  })

  it('returns nothing for an error that is not about fields', () => {
    expect(fieldErrorsFrom({ message: 'Item 99 not found' })).toEqual({})
  })
})

describe('formMessageFrom', () => {
  it.each([
    [0, 'Could not reach the server. Check your connection and try again.'],
    [401, 'Your session has expired. Please sign in again.'],
    [403, 'You are not allowed to do that.'],
    [503, 'Something went wrong on our side. Please try again.'],
  ])('status %i', (status, expected) => {
    expect(formMessageFrom({ status, message: 'raw' })).toBe(expected)
  })

  it('uses the backend message for other failures', () => {
    expect(formMessageFrom({ status: 409, message: 'An item with SKU X already exists' })).toBe(
      'An item with SKU X already exists',
    )
  })
})

describe('errorsWithPrefix', () => {
  it('picks one group and drops its prefix', () => {
    expect(errorsWithPrefix({ 'shipping.city': 'a', 'billing.city': 'b', email: 'c' }, 'shipping')).toEqual({ city: 'a' })
  })
})
