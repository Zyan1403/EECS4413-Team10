import { describe, expect, it } from 'vitest'
import { EMPTY_ACCOUNT, toAccountInput, validateAccount, validateNameAndPhone } from './accountHelpers.js'

const account = (changes = {}) => ({
  ...EMPTY_ACCOUNT,
  firstName: 'Sam',
  lastName: 'Lee',
  email: 'sam@example.com',
  password: 'Secret@4413',
  confirmPassword: 'Secret@4413',
  ...changes,
})

describe('validateAccount', () => {
  it('accepts a complete account', () => {
    expect(validateAccount(account())).toEqual({})
  })

  it('flags every problem of a blank form', () => {
    expect(validateAccount(EMPTY_ACCOUNT)).toEqual({
      firstName: 'First name is required.',
      lastName: 'Last name is required.',
      email: 'Enter a valid email address.',
      password: 'Use at least 8 characters.',
    })
  })

  it('checks the password length, spaces and confirmation', () => {
    expect(validateAccount(account({ password: 'x'.repeat(73), confirmPassword: 'x'.repeat(73) })).password).toBe(
      'Use at most 72 characters.',
    )
    expect(validateAccount(account({ password: '         ', confirmPassword: '         ' })).password).toBe(
      'The password cannot be only spaces.',
    )
    expect(validateAccount(account({ confirmPassword: 'Other@4413' })).confirmPassword).toBe(
      'The passwords do not match.',
    )
  })

  it('refuses an email longer than the backend allows', () => {
    expect(validateAccount(account({ email: `${'a'.repeat(250)}@example.com` })).email).toBe(
      'Use at most 255 characters.',
    )
  })
})

describe('validateNameAndPhone', () => {
  it('requires both names and accepts no phone', () => {
    expect(validateNameAndPhone({ firstName: 'Sam', lastName: 'Lee', phone: '' })).toEqual({})
    expect(validateNameAndPhone({ firstName: ' ', lastName: '', phone: '' })).toEqual({
      firstName: 'First name is required.',
      lastName: 'Last name is required.',
    })
  })

  it('checks the phone and name lengths', () => {
    expect(validateNameAndPhone({ firstName: 'Sam', lastName: 'Lee', phone: 'abc' }).phone).toBeDefined()
    expect(validateNameAndPhone({ firstName: 'x'.repeat(101), lastName: 'Lee', phone: '' }).firstName).toBe(
      'Use at most 100 characters.',
    )
  })
})

describe('toAccountInput', () => {
  it('trims, leaves out a blank phone and never sends the confirmation', () => {
    expect(toAccountInput(account({ firstName: ' Sam ', email: ' sam@example.com ' }))).toEqual({
      firstName: 'Sam',
      lastName: 'Lee',
      email: 'sam@example.com',
      password: 'Secret@4413',
    })
  })
})
