import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import AccountFields from '../components/AccountFields.jsx'
import { EMPTY_ACCOUNT, toAccountInput, validateAccount } from '../components/accountHelpers.js'
import AddressFields from '../components/AddressFields.jsx'
import { EMPTY_ADDRESS, isAddressEmpty, toAddressInput, validateAddress } from '../components/addressHelpers.js'
import CardFields from '../components/CardFields.jsx'
import { EMPTY_CARD, isCardEmpty, toCardInput, validateCard } from '../components/cardHelpers.js'
import { addPrefixed, errorsWithPrefix, fieldErrorsFrom } from '../formErrors.js'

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

  const [account, setAccount] = useState(EMPTY_ACCOUNT)
  const [shipping, setShipping] = useState(EMPTY_ADDRESS)
  const [card, setCard] = useState(EMPTY_CARD)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (!loading && user) return <Navigate to={redirectTo} replace />

  function validate() {
    const found = validateAccount(account)
    addPrefixed(found, 'shipping', validateAddress(shipping))
    addPrefixed(found, 'card', validateCard(card))
    return found
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    const details = toAccountInput(account)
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

        <AccountFields prefix="register" value={account} errors={errors} onChange={setAccount} disabled={submitting} />

        <fieldset className="panel" disabled={submitting}>
          <legend>Shipping address (optional)</legend>
          <p className="muted">Save it now to speed up checkout, or add it later from your account page.</p>
          <AddressFields
            prefix="shipping"
            value={shipping}
            errors={errorsWithPrefix(errors, 'shipping')}
            onChange={setShipping}
          />
        </fieldset>

        <fieldset className="panel" disabled={submitting}>
          <legend>Credit card (optional)</legend>
          <p className="muted">
            Save a card to pay faster at checkout. We keep only the last 4 digits and a token, never the full number.
          </p>
          <CardFields prefix="card" value={card} errors={errorsWithPrefix(errors, 'card')} onChange={setCard} />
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
