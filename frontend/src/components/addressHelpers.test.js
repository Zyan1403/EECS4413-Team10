import { describe, expect, it } from 'vitest'
import { EMPTY_ADDRESS, toAddressInput, validateAddress } from './addressHelpers.js'

const address = (changes = {}) => ({
  ...EMPTY_ADDRESS,
  street: '4700 Keele St',
  city: 'Toronto',
  province: 'ON',
  postalCode: 'M3J 1P3',
  ...changes,
})

describe('validateAddress', () => {
  it('accepts a complete Canadian address', () => {
    expect(validateAddress(address())).toEqual({})
  })

  it('leaves a blank optional address alone, but requires one when asked', () => {
    expect(validateAddress(EMPTY_ADDRESS)).toEqual({})
    expect(validateAddress(EMPTY_ADDRESS, { required: true })).toMatchObject({
      street: 'Street is required.',
      city: 'City is required.',
      province: 'Province is required.',
      postalCode: 'Postal code is required.',
    })
  })

  it('flags the missing fields of a half-filled address', () => {
    expect(validateAddress({ ...EMPTY_ADDRESS, city: 'Toronto' })).toEqual({
      street: 'Street is required.',
      province: 'Province is required.',
      postalCode: 'Postal code is required.',
    })
  })

  it.each(['M3J 1P3', 'm3j1p3', 'M3J-1P3'])('accepts the Canadian postal code %s', (postalCode) => {
    expect(validateAddress(address({ postalCode }))).toEqual({})
  })

  it.each(['12345', 'M3J 1P', '3MJ 1P3'])('refuses %s in Canada', (postalCode) => {
    expect(validateAddress(address({ postalCode })).postalCode).toBe('Enter a postal code like M3J 1P3.')
    expect(validateAddress(address({ postalCode, country: 'Canada' })).postalCode).toBeDefined()
  })

  it('accepts other countries’ postal codes as typed', () => {
    expect(validateAddress(address({ postalCode: '10001', country: 'USA' }))).toEqual({})
  })

  it('checks the delivery phone', () => {
    expect(validateAddress(address({ phone: '416-555-0101' }))).toEqual({})
    expect(validateAddress(address({ phone: '+1 (416) 555 0101' }))).toEqual({})
    expect(validateAddress(address({ phone: 'call me' })).phone).toBe('Use only digits, spaces, +, -, ( and ).')
    expect(validateAddress(address({ phone: '555' })).phone).toBe('Enter a phone number with 7 to 15 digits.')
  })

  it('refuses values longer than the backend allows', () => {
    expect(validateAddress(address({ street: 'x'.repeat(201) })).street).toBe('Use at most 200 characters.')
    expect(validateAddress(address({ province: 'x'.repeat(51) })).province).toBe('Use at most 50 characters.')
  })
})

describe('toAddressInput', () => {
  it('trims, leaves out blank fields and writes the postal code the usual way', () => {
    expect(toAddressInput(address({ street: ' 4700 Keele St ', postalCode: 'm3j1p3' }))).toEqual({
      street: '4700 Keele St',
      city: 'Toronto',
      province: 'ON',
      postalCode: 'M3J 1P3',
    })
  })

  it('keeps a foreign postal code as typed', () => {
    expect(toAddressInput(address({ postalCode: 'sw1a 1aa', country: 'UK' })).postalCode).toBe('sw1a 1aa')
  })
})
