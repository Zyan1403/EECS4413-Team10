import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'
import { getCustomer, listSales, searchCustomers } from '../../api/admin.js'
import { getItem, listItems } from '../../api/items.js'
import { customerName, wholeNumberParam } from '../../components/admin/adminHelpers.js'
import LookupPicker from '../../components/admin/LookupPicker.jsx'
import Pager from '../../components/admin/Pager.jsx'
import SaleRow from '../../components/admin/SaleRow.jsx'
import Field from '../../components/Field.jsx'
import FormSummary from '../../components/FormSummary.jsx'
import { fieldErrorsFrom, formMessageFrom } from '../../formErrors.js'
import { useFormValidation } from '../../forms/useFormValidation.js'

const PAGE_SIZE = 20
const MATCHES_SHOWN = 8
const DATE = /^\d{4}-\d{2}-\d{2}$/

/** Customers whose name or email contains `text`, for the customer filter. */
function findCustomers(text, signal) {
  return searchCustomers({ q: text, size: MATCHES_SHOWN }, { signal }).then((found) =>
    found.content.map((c) => ({ id: c.id, label: customerName(c), detail: c.email })),
  )
}

/** Products matching `text`, for the product filter. */
function findProducts(text, signal) {
  return listItems({ q: text, size: MATCHES_SHOWN }, { signal }).then((found) =>
    found.content.map((item) => ({ id: item.id, label: item.name, detail: item.sku })),
  )
}

/**
 * The sales history (A01-A05): every order, newest first, filtered by customer, by a product the
 * order contains, and by date range. The filters and page are kept in the URL
 * (/admin?customerId=2&itemId=9&from=2026-11-01&to=2026-11-30&page=2) so the back button,
 * reloads and links from the customer pages all work.
 */
export default function SalesHistoryPage() {
  const [params, setParams] = useSearchParams()
  const customerId = digitsOrEmpty(params.get('customerId'))
  const itemId = digitsOrEmpty(params.get('itemId'))
  const from = DATE.test(params.get('from') ?? '') ? params.get('from') : ''
  const to = DATE.test(params.get('to') ?? '') ? params.get('to') : ''
  const page = Math.max(wholeNumberParam(params.get('page'), 1), 1) - 1 // the URL counts from 1

  const queryKey = [customerId, itemId, from, to, page].join('|')
  const [result, setResult] = useState(null) // { key, data } so a stale page can be marked as loading
  const [error, setError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listSales({ customerId, itemId, from, to, page, size: PAGE_SIZE }, { signal: controller.signal })
      .then((data) => {
        setResult({ key: queryKey, data })
        setError(null)
      })
      .catch((failure) => {
        // e.g. a link whose dates are the wrong way round: "Start date must be on or before 'to'."
        if (!controller.signal.aborted) setError(Object.values(fieldErrorsFrom(failure))[0] ?? formMessageFrom(failure))
      })
    return () => controller.abort()
  }, [queryKey, customerId, itemId, from, to, page])

  // Names for the picked customer and product, so the filter shows "Sam Lee", not "#2".
  // A pick remembers its name; one that only came from the URL is looked up.
  const [names, setNames] = useState({})
  const remember = (key, label) => setNames((known) => ({ ...known, [key]: label }))

  useEffect(() => {
    if (!customerId || names[`customer:${customerId}`]) return undefined
    const controller = new AbortController()
    getCustomer(customerId, { signal: controller.signal })
      .then((c) => remember(`customer:${customerId}`, `${customerName(c)} (${c.email})`))
      .catch(() => {
        if (!controller.signal.aborted) remember(`customer:${customerId}`, `Customer #${customerId}`)
      })
    return () => controller.abort()
  }, [customerId, names])

  useEffect(() => {
    if (!itemId || names[`item:${itemId}`]) return undefined
    const controller = new AbortController()
    getItem(itemId, { signal: controller.signal })
      .then((item) => remember(`item:${itemId}`, `${item.name} (${item.sku})`))
      .catch(() => {
        // A product taken out of the catalog can still be in old orders.
        if (!controller.signal.aborted) remember(`item:${itemId}`, `Product #${itemId}`)
      })
    return () => controller.abort()
  }, [itemId, names])

  function applyFilters(next) {
    const search = new URLSearchParams()
    for (const [name, value] of Object.entries(next)) if (value) search.set(name, value)
    setParams(search) // a new filter starts again from page 1
  }

  function goToPage(next) {
    const search = new URLSearchParams(params)
    if (next === 0) search.delete('page')
    else search.set('page', String(next + 1))
    setParams(search)
  }

  const filtered = Boolean(customerId || itemId || from || to)
  const data = result?.data
  const loading = !error && result?.key !== queryKey

  let body
  if (error) {
    body = (
      <p className="alert alert--error" role="alert">
        Could not load the sales history: {error}
      </p>
    )
  } else if (!data) {
    body = <p role="status">Loading orders…</p>
  } else if (data.totalElements === 0) {
    body = <p>{filtered ? 'No orders match these filters.' : 'No orders have been placed yet.'}</p>
  } else {
    body = (
      <>
        <ul className="order-history" aria-busy={loading}>
          {data.content.map((sale) => (
            <li key={sale.id}>
              <SaleRow sale={sale} />
            </li>
          ))}
        </ul>
        <Pager page={data.page} totalPages={data.totalPages} onChange={goToPage} label="Order pages" />
      </>
    )
  }

  return (
    <section aria-labelledby="sales-title">
      <h2 id="sales-title">Sales history</h2>

      <SalesFilters
        key={queryKey}
        initial={{ customerId, itemId, from, to }}
        names={names}
        onRemember={remember}
        onApply={applyFilters}
      />

      {data && !error && (
        <p className="admin__count" role="status">
          {loading
            ? 'Loading…'
            : `${data.totalElements} ${data.totalElements === 1 ? 'order' : 'orders'}${filtered ? ' match' : ''}.`}
        </p>
      )}
      {body}
    </section>
  )
}

/**
 * The filter form. Changes stay here until "Apply filters"; the page remounts it (by key) whenever
 * the URL's filters change, so it always starts from what is shown.
 */
function SalesFilters({ initial, names, onRemember, onApply }) {
  const [draft, setDraft] = useState(initial)
  const form = useFormValidation(() =>
    draft.from && draft.to && draft.from > draft.to ? { from: 'The start date must be on or before the end date.' } : {},
  )

  function handleSubmit(event) {
    event.preventDefault()
    if (form.check(event.currentTarget)) onApply(draft)
  }

  return (
    <form className="panel admin-filters" onSubmit={handleSubmit} noValidate aria-label="Filter orders">
      <FormSummary {...form.summaryProps} />
      <div className="form-grid">
        <LookupPicker
          id="sales-customer"
          label="Customer"
          placeholder="Name or email"
          value={draft.customerId}
          selectedLabel={names[`customer:${draft.customerId}`] ?? `Customer #${draft.customerId}`}
          search={findCustomers}
          onChange={(id, label) => {
            if (id) onRemember(`customer:${id}`, label)
            setDraft({ ...draft, customerId: id })
          }}
        />
        <LookupPicker
          id="sales-product"
          label="Product"
          placeholder="Name, brand or SKU"
          value={draft.itemId}
          selectedLabel={names[`item:${draft.itemId}`] ?? `Product #${draft.itemId}`}
          search={findProducts}
          onChange={(id, label) => {
            if (id) onRemember(`item:${id}`, label)
            setDraft({ ...draft, itemId: id })
          }}
        />
        <Field
          id="sales-from"
          label="From"
          type="date"
          value={draft.from}
          error={form.errors.from}
          onChange={(event) => setDraft({ ...draft, from: event.target.value })}
        />
        <Field
          id="sales-to"
          label="To"
          type="date"
          value={draft.to}
          hint="Both dates are included. Days are counted in UTC."
          onChange={(event) => setDraft({ ...draft, to: event.target.value })}
        />
      </div>
      <div className="admin-filters__actions">
        <button type="submit" className="button button--primary">
          Apply filters
        </button>
        <button
          type="button"
          className="button"
          onClick={() => {
            form.reset()
            onApply({})
          }}
        >
          Clear
        </button>
      </div>
    </form>
  )
}

/** The value if it is a whole number (an id), otherwise ''. */
function digitsOrEmpty(value) {
  return /^\d+$/.test(value ?? '') ? value : ''
}
