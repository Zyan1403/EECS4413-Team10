import { useEffect, useState } from 'react'
import { getStockHistory } from '../../api/admin.js'
import { formatDateTime } from '../../format.js'
import { customerName } from './adminHelpers.js'
import Pager from './Pager.jsx'

const PAGE_SIZE = 10

/** How each log reason reads. */
const REASON_LABELS = { INITIAL: 'Initial stock', RESTOCK: 'Restock', ADJUSTMENT: 'Adjustment', SALE: 'Sale' }

/**
 * One product's inventory history (A10): every stock change, newest first, ten at a time.
 *
 * @param {{ itemId: number, version: number }} props
 *   version: the product's current stock level, so the list reloads after a stock change.
 */
export default function StockHistory({ itemId, version }) {
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    getStockHistory(itemId, { page, size: PAGE_SIZE }, { signal: controller.signal })
      .then((result) => {
        setData(result)
        setError(null)
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure.message)
      })
    return () => controller.abort()
  }, [itemId, page, version])

  if (error) {
    return (
      <p className="alert alert--error" role="alert">
        Could not load the stock history: {error}
      </p>
    )
  }
  if (!data) return <p role="status">Loading history…</p>
  if (data.totalElements === 0) return <p>No stock changes yet.</p>

  return (
    <div className="stock-history">
      <table className="admin-table">
        <caption className="visually-hidden">Stock history, newest first</caption>
        <thead>
          <tr>
            <th scope="col">Date</th>
            <th scope="col" className="admin-table__number">
              Change
            </th>
            <th scope="col" className="admin-table__number">
              Stock after
            </th>
            <th scope="col">Reason</th>
            <th scope="col">By</th>
            <th scope="col">Note</th>
          </tr>
        </thead>
        <tbody>
          {data.content.map((entry) => (
            <tr key={entry.id}>
              <td>{formatDateTime(entry.createdAt)}</td>
              <td className="admin-table__number">{entry.change > 0 ? `+${entry.change}` : entry.change}</td>
              <td className="admin-table__number">{entry.quantityAfter}</td>
              <td>
                {REASON_LABELS[entry.reason] ?? entry.reason}
                {entry.orderId != null && <span className="muted"> · Order #{entry.orderId}</span>}
              </td>
              <td>{entry.changedBy ? customerName(entry.changedBy) : <span className="muted">—</span>}</td>
              <td>{entry.note ?? ''}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <Pager page={data.page} totalPages={data.totalPages} onChange={setPage} label="Stock history pages" />
    </div>
  )
}
