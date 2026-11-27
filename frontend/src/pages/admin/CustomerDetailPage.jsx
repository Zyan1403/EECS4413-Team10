import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { getCustomer, listCustomerOrders, updateCustomer } from '../../api/admin.js'
import { customerName } from '../../components/admin/adminHelpers.js'
import Pager from '../../components/admin/Pager.jsx'
import SaleRow from '../../components/admin/SaleRow.jsx'
import { formatAddress } from '../../components/addressHelpers.js'
import { formatCard } from '../../components/cardHelpers.js'
import Field from '../../components/Field.jsx'
import { fieldErrorsFrom } from '../../formErrors.js'

const ORDERS_PER_PAGE = 5

/**
 * One customer's account (A07, A08): their name and phone, which an admin can correct; their
 * saved addresses and card, shown read-only; and their purchase history.
 */
export default function CustomerDetailPage() {
  const { id } = useParams()
  const [customer, setCustomer] = useState(null) // { id, ... } as last loaded or saved
  const [loadError, setLoadError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    getCustomer(id, { signal: controller.signal })
      .then((loaded) => {
        setCustomer(loaded)
        setLoadError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setLoadError(failure.status === 404 ? 'There is no such customer.' : failure.message)
      })
    return () => controller.abort()
  }, [id])

  const back = (
    <p>
      <Link to="/admin/customers">← All customers</Link>
    </p>
  )

  if (loadError) {
    return (
      <section>
        {back}
        <p className="alert alert--error" role="alert">
          Could not load this customer: {loadError}
        </p>
      </section>
    )
  }
  if (!customer || String(customer.id) !== id) return <p role="status">Loading customer…</p>

  return (
    <section aria-labelledby="customer-title">
      {back}
      <h2 id="customer-title">{customerName(customer)}</h2>
      <p className="muted">
        Customer #{customer.id} · {customer.email} ·{' '}
        <Link to={`/admin?customerId=${customer.id}`}>See their orders in the sales history</Link>
      </p>

      <div className="admin-columns">
        <div>
          {/* key: a different customer starts with a fresh form */}
          <CustomerForm key={customer.id} customer={customer} onSaved={setCustomer} />
          <SavedDetails customer={customer} />
        </div>
        <CustomerOrders key={customer.id} customerId={customer.id} />
      </div>
    </section>
  )
}

/** Name and phone, the parts of an account an admin can change (A08). */
function CustomerForm({ customer, onSaved }) {
  const [values, setValues] = useState({
    firstName: customer.firstName,
    lastName: customer.lastName,
    phone: customer.phone ?? '',
  })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [savedMessage, setSavedMessage] = useState('')
  const [saving, setSaving] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    const found = {}
    if (values.firstName.trim() === '') found.firstName = 'First name is required.'
    if (values.lastName.trim() === '') found.lastName = 'Last name is required.'
    setErrors(found)
    setSavedMessage('')
    setFormError(Object.keys(found).length > 0 ? 'Please fix the highlighted fields.' : '')
    if (Object.keys(found).length > 0) return

    setSaving(true)
    try {
      const saved = await updateCustomer(customer.id, {
        firstName: values.firstName.trim(),
        lastName: values.lastName.trim(),
        phone: values.phone.trim() === '' ? null : values.phone.trim(),
      })
      setValues({ firstName: saved.firstName, lastName: saved.lastName, phone: saved.phone ?? '' })
      onSaved(saved)
      setSavedMessage('The customer’s details were saved.')
    } catch (error) {
      const fields = fieldErrorsFrom(error)
      setErrors(fields)
      setFormError(Object.keys(fields).length > 0 ? 'Please fix the highlighted fields.' : error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-labelledby="customer-form-title">
      <fieldset className="panel" disabled={saving}>
        <legend id="customer-form-title">Name and contact</legend>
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
        <div className="form-grid">
          <Field
            id="customer-first-name"
            label="First name"
            maxLength={100}
            value={values.firstName}
            error={errors.firstName}
            onChange={(event) => setValues({ ...values, firstName: event.target.value })}
          />
          <Field
            id="customer-last-name"
            label="Last name"
            maxLength={100}
            value={values.lastName}
            error={errors.lastName}
            onChange={(event) => setValues({ ...values, lastName: event.target.value })}
          />
          <Field
            id="customer-email"
            label="Email"
            value={customer.email}
            readOnly
            hint="The customer signs in with it, so it can't be changed."
          />
          <Field
            id="customer-phone"
            label="Phone (optional)"
            type="tel"
            maxLength={20}
            value={values.phone}
            error={errors.phone}
            onChange={(event) => setValues({ ...values, phone: event.target.value })}
          />
        </div>
        <button type="submit" className="button button--primary">
          {saving ? 'Saving…' : 'Save changes'}
        </button>
      </fieldset>
    </form>
  )
}

/** The saved addresses and card, read-only: only the customer changes those. */
function SavedDetails({ customer }) {
  const { shippingAddress, billingAddress, paymentMethod } = customer
  return (
    <section className="panel" aria-labelledby="saved-title">
      <h3 id="saved-title">Saved at checkout</h3>
      <dl className="admin-details">
        <dt>Shipping address</dt>
        <dd>{shippingAddress ? formatAddress(shippingAddress) : <span className="muted">None</span>}</dd>
        <dt>Billing address</dt>
        <dd>{billingAddress ? formatAddress(billingAddress) : <span className="muted">None</span>}</dd>
        <dt>Card</dt>
        <dd>{paymentMethod ? formatCard(paymentMethod) : <span className="muted">None</span>}</dd>
      </dl>
      <p className="muted">Only the customer can change these, from their account page.</p>
    </section>
  )
}

/** The customer's purchase history, newest first (A07). */
function CustomerOrders({ customerId }) {
  const [page, setPage] = useState(0)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listCustomerOrders(customerId, { page, size: ORDERS_PER_PAGE }, { signal: controller.signal })
      .then((loaded) => {
        setResult(loaded)
        setError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure.message)
      })
    return () => controller.abort()
  }, [customerId, page])

  let body
  if (error) {
    body = <p role="alert">Could not load their orders: {error}</p>
  } else if (!result) {
    body = <p role="status">Loading orders…</p>
  } else if (result.totalElements === 0) {
    body = <p>This customer hasn’t ordered anything yet.</p>
  } else {
    body = (
      <>
        <ul className="order-history">
          {result.content.map((order) => (
            <li key={order.id}>
              <SaleRow sale={order} showCustomer={false} />
            </li>
          ))}
        </ul>
        <Pager page={page} totalPages={result.totalPages} onChange={setPage} label="Order pages" />
      </>
    )
  }

  return (
    <section aria-labelledby="customer-orders-title">
      <h3 id="customer-orders-title">
        Purchase history
        {result && result.totalElements > 0 && <span className="muted"> ({result.totalElements})</span>}
      </h3>
      {body}
    </section>
  )
}
