import { useRef, useState } from 'react'
import { useAuth } from '../../auth/useAuth.js'
import AccountFields from '../AccountFields.jsx'
import { EMPTY_ACCOUNT, toAccountInput, validateAccount } from '../accountHelpers.js'
import AddressFields from '../AddressFields.jsx'
import { EMPTY_ADDRESS, toAddressInput, validateAddress } from '../addressHelpers.js'
import CardFields from '../CardFields.jsx'
import { EMPTY_CARD, isCardEmpty, toCardInput, validateCard } from '../cardHelpers.js'
import FormSummary from '../FormSummary.jsx'
import { addPrefixed, errorsWithPrefix } from '../../formErrors.js'
import { useFormValidation } from '../../forms/useFormValidation.js'

/**
 * "Create an account" on the checkout page (spec "I. Checkout View" 2; C31, C32): account name
 * and password plus the default shipping and billing information. The cart picked while signed
 * out moves into the new account, which is then signed in; the checkout page notices the
 * signed-in user and carries on to the order itself.
 */
export default function CheckoutSignUp() {
  const { registerAtCheckout } = useAuth()
  const formRef = useRef(null)

  const [account, setAccount] = useState(EMPTY_ACCOUNT)
  const [shipping, setShipping] = useState(EMPTY_ADDRESS)
  const [billingSame, setBillingSame] = useState(true)
  const [billing, setBilling] = useState(EMPTY_ADDRESS)
  const [card, setCard] = useState(EMPTY_CARD)
  const [submitting, setSubmitting] = useState(false)

  const form = useFormValidation(() => {
    const found = validateAccount(account)
    addPrefixed(found, 'shipping', validateAddress(shipping, { required: true }))
    if (!billingSame) addPrefixed(found, 'billing', validateAddress(billing, { required: true }))
    addPrefixed(found, 'card', validateCard(card))
    return found
  })
  const { errors } = form

  async function handleSubmit(event) {
    event.preventDefault()
    if (!form.check(event.currentTarget)) return

    const details = toAccountInput(account)
    details.shippingAddress = toAddressInput(shipping)
    details.billingAddress = toAddressInput(billingSame ? shipping : billing)
    if (!isCardEmpty(card)) details.paymentMethod = toCardInput(card)

    setSubmitting(true)
    try {
      // On success the user is signed in and the checkout page replaces this form.
      await registerAtCheckout(details)
    } catch (error) {
      setSubmitting(false)
      form.fail(error, formRef.current, {
        EMAIL_TAKEN: { email: 'An account with this email already exists. Sign in above instead.' },
      })
    }
  }

  return (
    <form ref={formRef} onSubmit={handleSubmit} noValidate aria-labelledby="checkout-signup-title">
      <h2 id="checkout-signup-title">New here? Create an account</h2>
      <p className="muted">Your cart comes with you, and these details are saved for next time.</p>

      <FormSummary {...form.summaryProps} />

      <AccountFields
        prefix="checkout"
        value={account}
        errors={errors}
        onChange={form.track('', setAccount, account)}
        disabled={submitting}
      />

      <fieldset className="panel" disabled={submitting}>
        <legend>Shipping address</legend>
        <AddressFields
          prefix="signup-shipping"
          value={shipping}
          errors={errorsWithPrefix(errors, 'shipping')}
          onChange={form.track('shipping', setShipping, shipping)}
        />
      </fieldset>

      <fieldset className="panel" disabled={submitting}>
        <legend>Billing address</legend>
        <label className="choice">
          <input type="checkbox" checked={billingSame} onChange={(event) => setBillingSame(event.target.checked)} />
          <span>Same as my shipping address</span>
        </label>
        {!billingSame && (
          <div className="choice__fields">
            <AddressFields
              prefix="signup-billing"
              value={billing}
              errors={errorsWithPrefix(errors, 'billing')}
              onChange={form.track('billing', setBilling, billing)}
            />
          </div>
        )}
      </fieldset>

      <fieldset className="panel" disabled={submitting}>
        <legend>Credit card (optional)</legend>
        <p className="muted">
          Save it as your default card, or leave it blank and enter one on the next step. We keep only the last 4
          digits, never the full number.
        </p>
        <CardFields
          prefix="signup-card"
          value={card}
          errors={errorsWithPrefix(errors, 'card')}
          onChange={form.track('card', setCard, card)}
        />
      </fieldset>

      <button type="submit" className="button button--primary" disabled={submitting}>
        {submitting ? 'Creating account…' : 'Create account and continue'}
      </button>
    </form>
  )
}
