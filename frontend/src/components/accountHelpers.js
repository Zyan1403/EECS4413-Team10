/**
 * The account part of a sign-up form (name, email, phone, password), shared by the register page
 * and creating an account at checkout. The fields themselves are in AccountFields.jsx.
 */

import { MAX, checkLength, checkPhone } from '../forms/rules.js'

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const MIN_PASSWORD_LENGTH = 8
export const MAX_PASSWORD_LENGTH = 72 // the backend hashes with BCrypt, which ignores anything longer

/** Blank account form. confirmPassword is only checked here and never sent. */
export const EMPTY_ACCOUNT = { firstName: '', lastName: '', email: '', phone: '', password: '', confirmPassword: '' }

/**
 * Checks the first name, last name and (optional) phone: what the register, checkout sign-up,
 * account and admin customer forms all ask for. Returns { fieldName: message }, {} when fine.
 *
 * @param {{ firstName: string, lastName: string, phone: string }} details
 */
export function validateNameAndPhone({ firstName, lastName, phone }) {
  const found = {}
  if (firstName.trim() === '') found.firstName = 'First name is required.'
  else if (checkLength(firstName, MAX.name)) found.firstName = checkLength(firstName, MAX.name)
  if (lastName.trim() === '') found.lastName = 'Last name is required.'
  else if (checkLength(lastName, MAX.name)) found.lastName = checkLength(lastName, MAX.name)
  const phoneProblem = checkPhone(phone)
  if (phoneProblem) found.phone = phoneProblem
  return found
}

/** Returns { fieldName: message } for every problem, or {} when the account details are fine. */
export function validateAccount(account) {
  const { email, password, confirmPassword } = account
  const found = {}
  Object.assign(found, validateNameAndPhone(account))
  if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Enter a valid email address.'
  else if (email.trim().length > MAX.email) found.email = `Use at most ${MAX.email} characters.`
  if (password.length >= MIN_PASSWORD_LENGTH && password.trim() === '') {
    // Registering would work, but signing in refuses a blank password.
    found.password = 'The password cannot be only spaces.'
  } else if (password.length < MIN_PASSWORD_LENGTH) {
    found.password = `Use at least ${MIN_PASSWORD_LENGTH} characters.`
  } else if (password.length > MAX_PASSWORD_LENGTH) {
    found.password = `Use at most ${MAX_PASSWORD_LENGTH} characters.`
  }
  if (confirmPassword !== password) found.confirmPassword = 'The passwords do not match.'
  return found
}

/** The account details as the backend wants them: trimmed, with a blank phone left out. */
export function toAccountInput(account) {
  const result = {
    firstName: account.firstName.trim(),
    lastName: account.lastName.trim(),
    email: account.email.trim(),
    password: account.password,
  }
  if (account.phone.trim() !== '') result.phone = account.phone.trim()
  return result
}
