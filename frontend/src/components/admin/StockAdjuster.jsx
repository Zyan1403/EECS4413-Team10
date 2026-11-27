import { useRef, useState } from 'react'
import { adjustStock } from '../../api/admin.js'
import { fieldErrorsFrom, formMessageFrom } from '../../formErrors.js'
import { checkStockChange } from './adminHelpers.js'

/**
 * Adds or removes units of one product (A11): "+5" after a delivery, "-2" for damaged stock, with
 * an optional note for the inventory log.
 *
 * @param {{ item: { id: number, name: string, quantity: number }, onAdjusted: (item: object) => void }} props
 *   onAdjusted gets the item as the backend returns it, with the new stock level.
 */
export default function StockAdjuster({ item, onAdjusted }) {
  const [change, setChange] = useState('')
  const [note, setNote] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)
  const changeRef = useRef(null)

  const changeId = `stock-change-${item.id}`
  const noteId = `stock-note-${item.id}`
  const statusId = `stock-status-${item.id}`

  async function handleSubmit(event) {
    event.preventDefault()
    setMessage('')
    const problem = checkStockChange(change, item.quantity)
    setError(problem)
    if (problem) {
      changeRef.current?.focus()
      return
    }

    const amount = Number(change)
    setSaving(true)
    try {
      const updated = await adjustStock(item.id, { change: amount, note: note.trim() || undefined })
      onAdjusted(updated)
      setChange('')
      setNote('')
      setMessage(`${amount > 0 ? 'Added' : 'Removed'} ${Math.abs(amount)}. Stock is now ${updated.quantity}.`)
    } catch (failure) {
      // e.g. "Change would take the stock below 0 (3 in stock)." if another admin removed stock meanwhile.
      const fields = fieldErrorsFrom(failure)
      setError(fields.change ?? fields.note ?? formMessageFrom(failure))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="stock-adjuster" onSubmit={handleSubmit} noValidate aria-label={`Adjust stock of ${item.name}`}>
      <label htmlFor={changeId} className="visually-hidden">
        Units to add or remove
      </label>
      {/* text, not number: a number input reads "+5" as empty in some browsers */}
      <input
        ref={changeRef}
        id={changeId}
        type="text"
        autoComplete="off"
        maxLength={9}
        placeholder="+5 or -2"
        value={change}
        disabled={saving}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={statusId}
        onChange={(event) => setChange(event.target.value)}
      />
      <label htmlFor={noteId} className="visually-hidden">
        Note (optional)
      </label>
      <input
        id={noteId}
        type="text"
        maxLength={255}
        placeholder="Note (optional)"
        value={note}
        disabled={saving}
        onChange={(event) => setNote(event.target.value)}
      />
      <button type="submit" className="button" disabled={saving}>
        {saving ? 'Saving…' : 'Apply'}
      </button>
      <p id={statusId} className={error ? 'field__error' : 'stock-adjuster__ok'} role={error ? 'alert' : 'status'}>
        {error || message}
      </p>
    </form>
  )
}
