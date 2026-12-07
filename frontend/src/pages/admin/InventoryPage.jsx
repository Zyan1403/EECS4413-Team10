import { Fragment, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { listCategories } from '../../api/categories.js'
import { listItems } from '../../api/items.js'
import AddItemForm from '../../components/admin/AddItemForm.jsx'
import { wholeNumberParam } from '../../components/admin/adminHelpers.js'
import Pager from '../../components/admin/Pager.jsx'
import StockAdjuster from '../../components/admin/StockAdjuster.jsx'
import StockHistory from '../../components/admin/StockHistory.jsx'
import { formatMoney } from '../../format.js'

const PAGE_SIZE = 20
/** At or below this, the stock level is flagged as running low. */
const LOW_STOCK = 3

/**
 * Inventory (A10-A12): every product with its stock level, which can be raised or lowered in
 * place, its stock history, and a form to add a new product. Searchable by keyword and filterable by section; the
 * search, section and page are kept in the URL (/admin/inventory?q=fender&category=guitars).
 */
export default function InventoryPage() {
  const [params, setParams] = useSearchParams()
  const q = (params.get('q') ?? '').trim()
  const category = params.get('category') ?? ''
  const page = Math.max(wholeNumberParam(params.get('page'), 1), 1) - 1

  const [categories, setCategories] = useState([])
  const [reloads, setReloads] = useState(0) // bumped after adding a product, to fetch the list again
  const queryKey = `${q}|${category}|${page}|${reloads}`
  const [result, setResult] = useState(null) // { key, data }
  const [error, setError] = useState(null)

  const [adding, setAdding] = useState(false)
  const [added, setAdded] = useState(null) // the product just added, for the confirmation
  const [historyFor, setHistoryFor] = useState(null) // id of the product whose history is open
  const [stockChanges, setStockChanges] = useState(0) // bumped after each adjustment, to reload the history

  useEffect(() => {
    const controller = new AbortController()
    listCategories({ signal: controller.signal })
      .then(setCategories)
      .catch(() => {}) // the section filter just stays empty; the list itself still works
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    listItems({ q, category, page, size: PAGE_SIZE }, { signal: controller.signal })
      .then((data) => {
        setResult({ key: queryKey, data })
        setError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure.message)
      })
    return () => controller.abort()
  }, [queryKey, q, category, page])

  function handleFilter(event) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const search = new URLSearchParams()
    const text = form.get('q').trim()
    if (text) search.set('q', text)
    if (form.get('category')) search.set('category', form.get('category'))
    setParams(search)
  }

  function goToPage(next) {
    const search = new URLSearchParams(params)
    if (next === 0) search.delete('page')
    else search.set('page', String(next + 1))
    setParams(search)
  }

  /** Shows a product's new stock level without reloading the whole page. */
  function replaceItem(updated) {
    setStockChanges((count) => count + 1)
    setResult((current) => ({
      ...current,
      data: {
        ...current.data,
        content: current.data.content.map((item) => (item.id === updated.id ? { ...item, ...updated } : item)),
      },
    }))
  }

  function handleAdded(item) {
    setAdding(false)
    setAdded(item)
    setReloads((count) => count + 1)
  }

  const data = result?.data
  const loading = !error && result?.key !== queryKey
  const filtered = Boolean(q || category)

  let body
  if (error) {
    body = (
      <p className="alert alert--error" role="alert">
        Could not load the inventory: {error}
      </p>
    )
  } else if (!data) {
    body = <p role="status">Loading inventory…</p>
  } else if (data.totalElements === 0) {
    body = <p>{filtered ? 'No products match.' : 'There are no products yet.'}</p>
  } else {
    body = (
      <>
        <div className="admin-table-wrap">
          <table className="admin-table inventory-table" aria-busy={loading}>
            <thead>
              <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col">Category</th>
                <th scope="col" className="admin-table__number">
                  Price
                </th>
                <th scope="col" className="admin-table__number">
                  In stock
                </th>
                <th scope="col">Adjust stock</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((item) => (
                <Fragment key={item.id}>
                <tr>
                  <td className="inventory-table__sku">{item.sku}</td>
                  <td>
                    <Link to={`/items/${item.id}`}>{item.name}</Link>
                    <span className="muted inventory-table__brand">
                      {[item.brand, item.model].filter(Boolean).join(' · ')}
                    </span>
                  </td>
                  <td>{item.category.name}</td>
                  <td className="admin-table__number">{formatMoney(item.price)}</td>
                  <td className="admin-table__number">
                    <StockLevel quantity={item.quantity} />
                  </td>
                  <td>
                    <StockAdjuster item={item} onAdjusted={replaceItem} />
                    <button
                      type="button"
                      className="button stock-history__toggle"
                      aria-expanded={historyFor === item.id}
                      aria-controls={`stock-history-${item.id}`}
                      onClick={() => setHistoryFor(historyFor === item.id ? null : item.id)}
                    >
                      {historyFor === item.id ? 'Hide history' : 'History'}
                    </button>
                  </td>
                </tr>
                {historyFor === item.id && (
                  <tr id={`stock-history-${item.id}`} className="stock-history__row">
                    <td colSpan={6}>
                      <StockHistory itemId={item.id} version={stockChanges} />
                    </td>
                  </tr>
                )}
                </Fragment>
              ))}
            </tbody>
          </table>
        </div>
        <Pager page={data.page} totalPages={data.totalPages} onChange={goToPage} label="Inventory pages" />
      </>
    )
  }

  return (
    <section aria-labelledby="inventory-title">
      <div className="admin-heading">
        <h2 id="inventory-title">Inventory</h2>
        {!adding && (
          <button
            type="button"
            className="button button--primary"
            onClick={() => {
              setAdding(true)
              setAdded(null)
            }}
          >
            Add a product
          </button>
        )}
      </div>

      {adding && <AddItemForm categories={categories} onAdded={handleAdded} onCancel={() => setAdding(false)} />}
      {added && (
        <p className="alert alert--ok" role="status">
          Added <Link to={`/items/${added.id}`}>{added.name}</Link> ({added.sku}) with {added.quantity} in stock.
        </p>
      )}

      {/* key: going back to an earlier filter shows that filter's values again, and the section
          is selected again once the sections have loaded */}
      <form key={`${q}|${category}|${categories.length}`} role="search" className="admin-search" onSubmit={handleFilter}>
        <label htmlFor="inventory-search" className="visually-hidden">
          Search products
        </label>
        <input
          id="inventory-search"
          type="search"
          name="q"
          defaultValue={q}
          maxLength={100}
          placeholder="Name, brand, model or keyword"
        />
        <label htmlFor="inventory-category" className="visually-hidden">
          Section
        </label>
        <select id="inventory-category" name="category" defaultValue={category}>
          <option value="">All sections</option>
          {categories.map((section) => [
            <option key={section.slug} value={section.slug}>
              {section.name}
            </option>,
            ...section.subcategories.map((sub) => (
              <option key={sub.slug} value={sub.slug}>
                {section.name} › {sub.name}
              </option>
            )),
          ])}
        </select>
        <button type="submit" className="button">
          Search
        </button>
      </form>

      {data && !error && (
        <p className="admin__count" role="status">
          {loading
            ? 'Loading…'
            : `${data.totalElements} ${data.totalElements === 1 ? 'product' : 'products'}${filtered ? ' match' : ''}.`}
        </p>
      )}
      {body}
    </section>
  )
}

/** The stock level, flagged when it is out or running low. */
function StockLevel({ quantity }) {
  if (quantity === 0) return <span className="stock-level stock-level--out">0 · Out</span>
  if (quantity <= LOW_STOCK) return <span className="stock-level stock-level--low">{quantity} · Low</span>
  return <span className="stock-level">{quantity}</span>
}
