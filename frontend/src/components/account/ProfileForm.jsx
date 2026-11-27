import { useEffect, useState } from 'react'
import { getAccount, updateAccount } from '../../api/account.js'
import AddressFields from '../AddressFields.jsx'
import { fromSavedAddress, isAddressEmpty, toAddressInput, validateAddress } from '../addressHelpers.js'
import CardFields from '../CardFields.jsx'
import { EMPTY_CARD, formatCard, toCardInput, validateCard } from '../cardHelpers.js'
import Field from '../Field.jsx'
import { addPrefixed, errorsWithPrefix, fieldErrorsFrom } from '../../formErrors.js'

/**
 * The customer's details on the account page (C06, C07): name and phone, the default shipping
 * and billing addresses, and the saved card. Everything is shown filled in and saved together
 * with one button, because PUT /api/account takes the whole profile.
 *
 * The full card number is never sent back by the backend, so the card is not edited in place:
 * the customer keeps it, replaces it with a new one, or removes it.
 */
export default function ProfileForm() {
  const [account, setAccount] = useState(null) // as last loaded or saved; null until loaded
  const [loadError, setLoadError] = useState(null)

  const [details, setDetails] = useState({ firstName: '', lastName: '', phone: '' })
  const [shipping, setShipping] = useState(() => fromSavedAddress(null))
  const [billing, setBilling] = useState(() => fromSavedAddress(null))
  const [cardAction, setCardAction] = useState('keep') // 'keep' | 'replace' | 'remove'
  const [card, setCard] = useState(EMPTY_CARD)

  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [savedMessage, setSavedMessage] = useState('')
  const [saving, setSaving] = useState(false)

  /** Fills the form from the account as the backend has it now. */
  function showAccount(loaded) {
    setAccount(loaded)
    setDetails({ firstName: loaded.firstName, lastName: loaded.lastName, phone: loaded.phone ?? '' })
    setShipping(fromSavedAddress(loaded.shippingAddress))
    setBilling(fromSavedAddress(loaded.billingAddress))
    setCardAction('keep')
    setCard(EMPTY_CARD)
  }

  useEffect(() => {
    const controller = new AbortController()
    getAccount({ signal: controller.signal })
      .then(showAccount)
      .catch((error) => {
        if (!controller.signal.aborted) setLoadError(error.message)
      })
    return () => controller.abort()
  }, [])

  if (loadError) return <p role="alert">Could not load your details: {loadError}</p>
  if (!account) return <p role="status">Loading your details…</p>

  function validate() {
    const found = {}
    if (details.firstName.trim() === '') found.firstName = 'First name is required.'
    if (details.lastName.trim() === '') found.lastName = 'Last name is required.'
    addPrefixed(found, 'shipping', validateAddress(shipping))
    addPrefixed(found, 'billing', validateAddress(billing))
    if (cardAction === 'replace') addPrefixed(found, 'card', validateCard(card, new Date(), { required: true }))
    return found
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError(Object.keys(found).length > 0 ? 'Please fix the highlighted fields.' : '')
    setSavedMessage('')
    if (Object.keys(found).length > 0) return

    // The whole profile is sent: a blank address removes it. The card is left out to keep it,
    // null to remove it, or the new card to replace it.
    const changes = {
      firstName: details.firstName.trim(),
      lastName: details.lastName.trim(),
      phone: details.phone.trim() === '' ? null : details.phone.trim(),
      shippingAddress: isAddressEmpty(shipping) ? null : toAddressInput(shipping),
      billingAddress: isAddressEmpty(billing) ? null : toAddressInput(billing),
    }
    if (cardAction === 'remove') changes.paymentMethod = null
    if (cardAction === 'replace') changes.paymentMethod = toCardInput(card)

    setSaving(true)
    try {
      showAccount(await updateAccount(changes))
      setSavedMessage('Your changes were saved.')
    } catch (error) {
      const fields = fieldErrorsFrom(error)
      setErrors(fields)
      setFormError(Object.keys(fields).length > 0 ? 'Please fix the highlighted fields.' : error.message)
    } finally {
      setSaving(false)
    }
  }

  const savedCard = account.paymentMethod

  return (
    <form onSubmit={handleSubmit} noValidate aria-labelledby="profile-title">
      <h2 id="profile-title">Your details</h2>

      {formError && (
        <p className="alert alert--error" role="alert">
          {formError}
        </p>
      )}
      {savedMessage && (
        <p className="alert alert--ok" role="status">
          {savedMessage}
        </p>
      )}

      <fieldset className="panel" disabled={saving}>
        <legend>Name and contact</legend>
        <div className="form-grid">
          <Field
            id="profile-first-name"
            label="First name"
            autoComplete="given-name"
            maxLength={100}
            value={details.firstName}
            error={errors.firstName}
            onChange={(event) => setDetails({ ...details, firstName: event.target.value })}
          />
          <Field
            id="profile-last-name"
            label="Last name"
            autoComplete="family-name"
            maxLength={100}
            value={details.lastName}
            error={errors.lastName}
            onChange={(event) => setDetails({ ...details, lastName: event.target.value })}
          />
          <Field
            id="profile-email"
            label="Email"
            value={account.email}
            readOnly
            hint="Your email is how you sign in, so it can't be changed here."
          />
          <Field
            id="profile-phone"
            label="Phone (optional)"
            type="tel"
            autoComplete="tel"
            maxLength={20}
            value={details.phone}
            error={errors.phone}
            onChange={(event) => setDetails({ ...details, phone: event.target.value })}
          />
        </div>
      </fieldset>

      <fieldset className="panel" disabled={saving}>
        <legend>Default shipping address</legend>
        <p className="muted">Used at checkout. Clear every field to remove it.</p>
        <AddressFields
          prefix="profile-shipping"
          value={shipping}
          errors={errorsWithPrefix(errors, 'shipping')}
          onChange={setShipping}
        />
      </fieldset>

      <fieldset className="panel" disabled={saving}>
        <legend>Default billing address</legend>
        <p className="muted">
          Clear every field to remove it.{' '}
          <button type="button" className="link-button" onClick={() => setBilling({ ...shipping })}>
            Copy my shipping address
          </button>
        </p>
        <AddressFields
          prefix="profile-billing"
          value={billing}
          errors={errorsWithPrefix(errors, 'billing')}
          onChange={setBilling}
        />
      </fieldset>

      <fieldset className="panel" disabled={saving}>
        <legend>Credit card</legend>
        <p className="muted">
          {savedCard ? `Saved card: ${formatCard(savedCard)}.` : 'You have no saved card.'} We keep only the last 4
          digits, never the full number.
        </p>
        <label className="choice">
          <input
            type="radio"
            name="card-action"
            checked={cardAction === 'keep'}
            onChange={() => setCardAction('keep')}
          />
          <span>{savedCard ? 'Keep this card' : "Don't save a card"}</span>
        </label>
        <label className="choice">
          <input
            type="radio"
            name="card-action"
            checked={cardAction === 'replace'}
            onChange={() => setCardAction('replace')}
          />
          <span>{savedCard ? 'Replace it with a new card' : 'Add a card'}</span>
        </label>
        {savedCard && (
          <label className="choice">
            <input
              type="radio"
              name="card-action"
              checked={cardAction === 'remove'}
              onChange={() => setCardAction('remove')}
            />
            <span>Remove this card</span>
          </label>
        )}
        {cardAction === 'replace' && (
          <div className="choice__fields">
            <CardFields prefix="profile-card" value={card} errors={errorsWithPrefix(errors, 'card')} onChange={setCard} />
          </div>
        )}
      </fieldset>

      <button type="submit" className="button button--primary" disabled={saving}>
        {saving ? 'Saving…' : 'Save changes'}
      </button>
    </form>
  )
}
