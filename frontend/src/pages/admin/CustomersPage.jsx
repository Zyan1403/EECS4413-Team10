import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { searchCustomers } from '../../api/admin.js'
import { customerName, wholeNumberParam } from '../../components/admin/adminHelpers.js'
import Pager from '../../components/admin/Pager.jsx'

const PAGE_SIZE = 20
const joined = new Intl.DateTimeFormat('en-CA', { dateStyle: 'medium' })

/**
 * Customer accounts (A06): every customer, or those whose name or email contains the search text.
 * Each opens the customer's page, where their details can be corrected and their orders seen.
 * The search and page are kept in the URL (/admin/customers?q=sam&page=2).
 */
export default function CustomersPage() {
  const [params, setParams] = useSearchParams()
  const q = (params.get('q') ?? '').trim()
  const page = Math.max(wholeNumberParam(params.get('page'), 1), 1) - 1

  const queryKey = `${q}|${page}`
  const [result, setResult] = useState(null) // { key, data }
  const [error, setError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    searchCustomers({ q, page, size: PAGE_SIZE }, { signal: controller.signal })
      .then((data) => {
        setResult({ key: queryKey, data })
        setError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure.message)
      })
    return () => controller.abort()
  }, [queryKey, q, page])

  function handleSearch(event) {
    event.preventDefault()
    const text = new FormData(event.currentTarget).get('q').trim()
    setParams(text ? { q: text } : {})
  }

  function goToPage(next) {
    const search = new URLSearchParams(params)
    if (next === 0) search.delete('page')
    else search.set('page', String(next + 1))
    setParams(search)
  }

  const data = result?.data
  const loading = !error && result?.key !== queryKey

  let body
  if (error) {
    body = (
      <p className="alert alert--error" role="alert">
        Could not load customers: {error}
      </p>
    )
  } else if (!data) {
    body = <p role="status">Loading customers…</p>
  } else if (data.totalElements === 0) {
    body = <p>{q ? `No customers match “${q}”.` : 'No customers have signed up yet.'}</p>
  } else {
    body = (
      <>
        <div className="admin-table-wrap">
          <table className="admin-table" aria-busy={loading}>
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Email</th>
                <th scope="col">Phone</th>
                <th scope="col">Joined</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((customer) => (
                <tr key={customer.id}>
                  <td>
                    <Link to={`/admin/customers/${customer.id}`}>{customerName(customer)}</Link>
                  </td>
                  <td>{customer.email}</td>
                  <td>{customer.phone ?? <span className="muted">None</span>}</td>
                  <td>{joined.format(new Date(customer.createdAt))}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <Pager page={data.page} totalPages={data.totalPages} onChange={goToPage} label="Customer pages" />
      </>
    )
  }

  return (
    <section aria-labelledby="customers-title">
      <h2 id="customers-title">Customers</h2>

      <form role="search" className="admin-search" onSubmit={handleSearch}>
        <label htmlFor="customer-search" className="visually-hidden">
          Search customers
        </label>
        {/* key: going back to an earlier search shows that search's text again */}
        <input
          key={q}
          id="customer-search"
          type="search"
          name="q"
          defaultValue={q}
          maxLength={100}
          placeholder="Search by name or email"
        />
        <button type="submit" className="button">
          Search
        </button>
      </form>

      {data && !error && (
        <p className="admin__count" role="status">
          {loading
            ? 'Loading…'
            : `${data.totalElements} ${data.totalElements === 1 ? 'customer' : 'customers'}${q ? ' match' : ''}.`}
        </p>
      )}
      {body}
    </section>
  )
}
