import { useEffect, useState } from 'react'
import { getAccount, listOrders, updateAccount } from '../api/account.js'
import AddressFields from '../components/AddressFields.jsx'
import { EMPTY_ADDRESS, isAddressEmpty, validateAddress } from '../components/addressHelpers.js'
import Field from '../components/Field.jsx'

const money = new Intl.NumberFormat('en-CA', { style: 'currency', currency: 'CAD' })

/** Fills any missing address fields so the inputs stay controlled. */
function toAddressForm(address) {
  return { ...EMPTY_ADDRESS, ...(address ?? {}) }
}

/** Checks MM/YY and that the card has not expired. Returns an error message or ''. */
function checkExpiry(text) {
  const match = /^(0[1-9]|1[0-2])\s*\/\s*(\d{2})$/.exec(text.trim())
  if (!match) return 'Use the format MM/YY.'
  const lastDay = new Date(2000 + Number(match[2]), Number(match[1]), 0)
  return lastDay < new Date() ? 'This card has expired.' : ''
}

/** Spec: customer info and purchase history; the customer can update name, address and card. */
export default function AccountPage() {
  const [loadState, setLoadState] = useState({ status: 'loading', message: '' })
  const [account, setAccount] = useState(null)
  const [orders, setOrders] = useState([])

  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [shipping, setShipping] = useState(EMPTY_ADDRESS)
  const [billing, setBilling] = useState(EMPTY_ADDRESS)
  const [sameAsShipping, setSameAsShipping] = useState(false)
  const [card, setCard] = useState({ cardHolder: '', cardNumber: '', expiry: '' })

  const [errors, setErrors] = useState({})
  const [saveState, setSaveState] = useState({ status: 'idle', message: '' })

  useEffect(() => {
    const controller = new AbortController()
    const options = { signal: controller.signal }
    Promise.all([getAccount(options), listOrders(options)])
      .then(([loadedAccount, loadedOrders]) => {
        setAccount(loadedAccount)
        setOrders(loadedOrders ?? [])
        setFirstName(loadedAccount.firstName ?? '')
        setLastName(loadedAccount.lastName ?? '')
        setShipping(toAddressForm(loadedAccount.shippingAddress))
        setBilling(toAddressForm(loadedAccount.billingAddress))
        setCard({ cardHolder: loadedAccount.paymentMethod?.cardHolder ?? '', cardNumber: '', expiry: '' })
        setLoadState({ status: 'ready', message: '' })
      })
      .catch((error) => {
        if (error.name === 'AbortError') return
        setLoadState({ status: 'error', message: error.message })
      })
    return () => controller.abort()
  }, [])

  function validate() {
    const found = {}
    if (firstName.trim() === '') found.firstName = 'First name is required.'
    if (lastName.trim() === '') found.lastName = 'Last name is required.'
    for (const [key, message] of Object.entries(validateAddress(shipping))) found[`shipping.${key}`] = message
    if (!sameAsShipping) {
      for (const [key, message] of Object.entries(validateAddress(billing))) found[`billing.${key}`] = message
    }
    if (card.cardNumber.trim() !== '') {
      const digits = card.cardNumber.replace(/[\s-]/g, '')
      if (!/^\d{13,19}$/.test(digits)) found.cardNumber = 'Enter the card number using 13 to 19 digits.'
      if (card.cardHolder.trim() === '') found.cardHolder = 'Name on card is required.'
      const expiryProblem = checkExpiry(card.expiry)
      if (expiryProblem) found.expiry = expiryProblem
    }
    return found
  }

  /** Errors for one address, with the "shipping." / "billing." prefix removed. */
  function errorsFor(prefix) {
    const result = {}
    for (const [key, message] of Object.entries(errors)) {
      if (key.startsWith(`${prefix}.`)) result[key.slice(prefix.length + 1)] = message
    }
    return result
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setSaveState({ status: 'idle', message: '' })
    const found = validate()
    setErrors(found)
    if (Object.keys(found).length > 0) return

    const billingToSend = sameAsShipping ? shipping : billing
    const changes = {
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      shippingAddress: isAddressEmpty(shipping) ? null : shipping,
      billingAddress: isAddressEmpty(billingToSend) ? null : billingToSend,
    }
    // Only send a card when a new number was typed; otherwise the saved card stays as it is.
    if (card.cardNumber.trim() !== '') {
      changes.paymentMethod = {
        cardHolder: card.cardHolder.trim(),
        cardNumber: card.cardNumber.replace(/[\s-]/g, ''),
        expiry: card.expiry.trim(),
      }
    }

    setSaveState({ status: 'saving', message: '' })
    try {
      const saved = await updateAccount(changes)
      setAccount(saved)
      setCard({ cardHolder: saved.paymentMethod?.cardHolder ?? '', cardNumber: '', expiry: '' })
      setSaveState({ status: 'saved', message: 'Your changes were saved.' })
    } catch (error) {
      setSaveState({ status: 'error', message: error.message })
    }
  }

  if (loadState.status === 'loading') return <p role="status">Loading your account…</p>
  if (loadState.status === 'error') {
    return (
      <p className="alert alert--error" role="alert">
        Could not load your account. {loadState.message}
      </p>
    )
  }

  const saving = saveState.status === 'saving'
  const savedCard = account?.paymentMethod

  return (
    <div className="account">
      <h1>My account</h1>
      <p className="muted">Signed in as {account.email}</p>

      <form onSubmit={handleSubmit} noValidate>
        <fieldset className="panel" disabled={saving}>
          <legend>Profile</legend>
          <div className="form-grid">
            <Field
              id="account-first-name"
              label="First name"
              autoComplete="given-name"
              value={firstName}
              error={errors.firstName}
              onChange={(event) => setFirstName(event.target.value)}
            />
            <Field
              id="account-last-name"
              label="Last name"
              autoComplete="family-name"
              value={lastName}
              error={errors.lastName}
              onChange={(event) => setLastName(event.target.value)}
            />
          </div>
        </fieldset>

        <fieldset className="panel" disabled={saving}>
          <legend>Shipping address</legend>
          <AddressFields prefix="shipping" value={shipping} errors={errorsFor('shipping')} onChange={setShipping} />
        </fieldset>

        <fieldset className="panel" disabled={saving}>
          <legend>Billing address</legend>
          <label className="checkbox">
            <input type="checkbox" checked={sameAsShipping} onChange={(event) => setSameAsShipping(event.target.checked)} />
            Same as shipping address
          </label>
          {!sameAsShipping && (
            <AddressFields prefix="billing" value={billing} errors={errorsFor('billing')} onChange={setBilling} />
          )}
        </fieldset>

        <fieldset className="panel" disabled={saving}>
          <legend>Payment card</legend>
          <p className="muted">
            {savedCard
              ? `Saved card: ${savedCard.cardBrand ?? 'Card'} ending in ${savedCard.last4}, expires ${savedCard.expiry}.`
              : 'No card saved yet.'}{' '}
            Enter a new card number below to replace it; leave the number blank to keep your current card.
          </p>
          <div className="form-grid">
            <Field
              id="card-holder"
              label="Name on card"
              autoComplete="cc-name"
              value={card.cardHolder}
              error={errors.cardHolder}
              onChange={(event) => setCard({ ...card, cardHolder: event.target.value })}
            />
            <Field
              id="card-number"
              label="Card number"
              inputMode="numeric"
              autoComplete="cc-number"
              value={card.cardNumber}
              error={errors.cardNumber}
              onChange={(event) => setCard({ ...card, cardNumber: event.target.value })}
            />
            <Field
              id="card-expiry"
              label="Expiry (MM/YY)"
              placeholder="MM/YY"
              autoComplete="cc-exp"
              value={card.expiry}
              error={errors.expiry}
              onChange={(event) => setCard({ ...card, expiry: event.target.value })}
            />
          </div>
        </fieldset>

        {saveState.status === 'saved' && (
          <p className="alert alert--ok" role="status">
            {saveState.message}
          </p>
        )}
        {saveState.status === 'error' && (
          <p className="alert alert--error" role="alert">
            Could not save your changes. {saveState.message}
          </p>
        )}
        <button type="submit" className="button" disabled={saving}>
          {saving ? 'Saving…' : 'Save changes'}
        </button>
      </form>

      <section className="panel" aria-labelledby="history-heading">
        <h2 id="history-heading">Purchase history</h2>
        {orders.length === 0 ? (
          <p className="muted">You haven't placed any orders yet.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th scope="col">Order</th>
                <th scope="col">Date</th>
                <th scope="col">Items</th>
                <th scope="col">Status</th>
                <th scope="col" className="table__num">
                  Total
                </th>
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => (
                <tr key={order.id}>
                  <th scope="row">#{order.id}</th>
                  <td>{new Date(order.createdAt).toLocaleDateString('en-CA')}</td>
                  <td>{order.items.map((item) => `${item.quantity} × ${item.name}`).join(', ')}</td>
                  <td>{order.status}</td>
                  <td className="table__num">{money.format(order.total)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
