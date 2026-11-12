import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import AddressFields from '../components/AddressFields.jsx'
import { EMPTY_ADDRESS, isAddressEmpty, validateAddress } from '../components/addressHelpers.js'
import Field from '../components/Field.jsx'
import { useAuth } from '../auth/useAuth.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const MIN_PASSWORD_LENGTH = 8

/** Spec: J. Registration View (register). Creates the account, signs in, and goes to the account page. */
export default function RegisterPage() {
  const { user, loading, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const redirectTo = location.state?.from ?? '/account'

  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [shipping, setShipping] = useState(EMPTY_ADDRESS)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (!loading && user) return <Navigate to={redirectTo} replace />

  function validate() {
    const found = {}
    if (firstName.trim() === '') found.firstName = 'First name is required.'
    if (lastName.trim() === '') found.lastName = 'Last name is required.'
    if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Enter a valid email address.'
    if (password.length < MIN_PASSWORD_LENGTH) {
      found.password = `Use at least ${MIN_PASSWORD_LENGTH} characters.`
    }
    if (confirmPassword !== password) found.confirmPassword = 'The passwords do not match.'
    for (const [key, message] of Object.entries(validateAddress(shipping))) found[`shipping.${key}`] = message
    return found
  }

  /** Errors for the shipping address, with the "shipping." prefix removed. */
  function shippingErrors() {
    const result = {}
    for (const [key, message] of Object.entries(errors)) {
      if (key.startsWith('shipping.')) result[key.slice('shipping.'.length)] = message
    }
    return result
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    const details = {
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      email: email.trim(),
      password,
    }
    if (!isAddressEmpty(shipping)) details.shippingAddress = shipping

    setSubmitting(true)
    try {
      await register(details)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      if (error.status === 409) {
        setErrors({ email: 'An account with this email already exists.' })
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
            value={firstName}
            error={errors.firstName}
            disabled={submitting}
            onChange={(event) => setFirstName(event.target.value)}
          />
          <Field
            id="register-last-name"
            label="Last name"
            autoComplete="family-name"
            value={lastName}
            error={errors.lastName}
            disabled={submitting}
            onChange={(event) => setLastName(event.target.value)}
          />
        </div>
        <Field
          id="register-email"
          label="Email"
          type="email"
          autoComplete="email"
          value={email}
          error={errors.email}
          disabled={submitting}
          onChange={(event) => setEmail(event.target.value)}
        />
        <div className="form-grid">
          <Field
            id="register-password"
            label="Password"
            type="password"
            autoComplete="new-password"
            hint={`At least ${MIN_PASSWORD_LENGTH} characters.`}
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
          <p className="muted">
            Save it now to speed up checkout, or add it later from your account page.
          </p>
          <AddressFields prefix="shipping" value={shipping} errors={shippingErrors()} onChange={setShipping} />
        </fieldset>

        <button type="submit" className="button" disabled={submitting}>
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
