import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import AddressFields from '../components/AddressFields.jsx'
import { EMPTY_ADDRESS, isAddressEmpty, toAddressInput, validateAddress } from '../components/addressHelpers.js'
import CardFields from '../components/CardFields.jsx'
import { EMPTY_CARD, isCardEmpty, toCardInput, validateCard } from '../components/cardHelpers.js'
import Field from '../components/Field.jsx'
import { fieldErrorsFrom } from '../formErrors.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const MIN_PASSWORD_LENGTH = 8
const MAX_PASSWORD_LENGTH = 72 // the backend hashes with BCrypt, which ignores anything longer

/**
 * Create an account (spec "J. Registration View", register; C01-C03). Name, email and password
 * are required; a shipping address and a credit card can be saved now or later (each is all or
 * nothing). On success the visitor is signed in and sent back to where they came from, or home.
 */
export default function RegisterPage() {
  const { user, loading, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const redirectTo = location.state?.from ?? '/'

  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [shipping, setShipping] = useState(EMPTY_ADDRESS)
  const [card, setCard] = useState(EMPTY_CARD)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (!loading && user) return <Navigate to={redirectTo} replace />

  function validate() {
    const found = {}
    if (firstName.trim() === '') found.firstName = 'First name is required.'
    if (lastName.trim() === '') found.lastName = 'Last name is required.'
    if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Enter a valid email address.'
    if (password.length >= MIN_PASSWORD_LENGTH && password.trim() === '') {
      // Registering would work, but signing in refuses a blank password.
      found.password = 'The password cannot be only spaces.'
    } else if (password.length < MIN_PASSWORD_LENGTH) {
      found.password = `Use at least ${MIN_PASSWORD_LENGTH} characters.`
    } else if (password.length > MAX_PASSWORD_LENGTH) {
      found.password = `Use at most ${MAX_PASSWORD_LENGTH} characters.`
    }
    if (confirmPassword !== password) found.confirmPassword = 'The passwords do not match.'
    for (const [key, message] of Object.entries(validateAddress(shipping))) found[`shipping.${key}`] = message
    for (const [key, message] of Object.entries(validateCard(card))) found[`card.${key}`] = message
    return found
  }

  /** The errors that start with `prefix.`, with the prefix removed, for AddressFields / CardFields. */
  function errorsFor(prefix) {
    const result = {}
    for (const [key, message] of Object.entries(errors)) {
      if (key.startsWith(`${prefix}.`)) result[key.slice(prefix.length + 1)] = message
    }
    return result
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    const details = { firstName: firstName.trim(), lastName: lastName.trim(), email: email.trim(), password }
    if (phone.trim() !== '') details.phone = phone.trim()
    if (!isAddressEmpty(shipping)) details.shippingAddress = toAddressInput(shipping)
    if (!isCardEmpty(card)) details.paymentMethod = toCardInput(card)

    setSubmitting(true)
    try {
      await register(details)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      if (error.accountCreated) {
        // Sending the form again would only say the email is taken.
        navigate('/login', { replace: true, state: { ...location.state, registered: true } })
        return
      }
      const fields = fieldErrorsFrom(error)
      if (error.code === 'EMAIL_TAKEN') {
        setErrors({ email: 'An account with this email already exists.' })
      } else if (Object.keys(fields).length > 0) {
        setErrors(fields)
        setFormError('Please fix the highlighted fields.')
      } else {
        setFormError(error.message)
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-card auth-card--wide">
      <h1>Create an account</h1>

      <form onSubmit={handleSubmit} noValidate>
        {formError && (
          <p className="alert alert--error" role="alert">
            {formError}
          </p>
        )}

        <div className="form-grid">
          <Field
            id="register-first-name"
            label="First name"
            autoComplete="given-name"
            maxLength={100}
            value={firstName}
            error={errors.firstName}
            disabled={submitting}
            onChange={(event) => setFirstName(event.target.value)}
          />
          <Field
            id="register-last-name"
            label="Last name"
            autoComplete="family-name"
            maxLength={100}
            value={lastName}
            error={errors.lastName}
            disabled={submitting}
            onChange={(event) => setLastName(event.target.value)}
          />
        </div>
        <div className="form-grid">
          <Field
            id="register-email"
            label="Email"
            type="email"
            autoComplete="email"
            maxLength={255}
            value={email}
            error={errors.email}
            disabled={submitting}
            onChange={(event) => setEmail(event.target.value)}
          />
          <Field
            id="register-phone"
            label="Phone (optional)"
            type="tel"
            autoComplete="tel"
            maxLength={20}
            value={phone}
            error={errors.phone}
            disabled={submitting}
            onChange={(event) => setPhone(event.target.value)}
          />
        </div>
        <div className="form-grid">
          <Field
            id="register-password"
            label="Password"
            type="password"
            autoComplete="new-password"
            hint={`${MIN_PASSWORD_LENGTH} to ${MAX_PASSWORD_LENGTH} characters.`}
            value={password}
            error={errors.password}
            disabled={submitting}
            onChange={(event) => setPassword(event.target.value)}
          />
          <Field
            id="register-confirm-password"
            label="Confirm password"
            type="password"
            autoComplete="new-password"
            value={confirmPassword}
            error={errors.confirmPassword}
            disabled={submitting}
            onChange={(event) => setConfirmPassword(event.target.value)}
          />
        </div>

        <fieldset className="panel" disabled={submitting}>
          <legend>Shipping address (optional)</legend>
          <p className="muted">Save it now to speed up checkout, or add it later from your account page.</p>
          <AddressFields prefix="shipping" value={shipping} errors={errorsFor('shipping')} onChange={setShipping} />
        </fieldset>

        <fieldset className="panel" disabled={submitting}>
          <legend>Credit card (optional)</legend>
          <p className="muted">
            Save a card to pay faster at checkout. We keep only the last 4 digits and a token, never the full number.
          </p>
          <CardFields prefix="card" value={card} errors={errorsFor('card')} onChange={setCard} />
        </fieldset>

        <button type="submit" className="button button--primary" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Create account'}
        </button>
      </form>

      <p className="muted">
        Already have an account?{' '}
        <Link to="/login" state={location.state}>
          Sign in
        </Link>
      </p>
    </section>
  )
}
