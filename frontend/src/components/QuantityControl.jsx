import { useState } from 'react'
import { MAX_QUANTITY } from '../cart/guestCart.js'

/**
 * A "- 2 +" stepper for one cart line. The buttons change the quantity straight away; typing
 * a number applies when the box loses focus or Enter is pressed. onChange(quantity) is only
 * called with a whole number from 1 up, and not at all when nothing changed. Anything else typed
 * (0, blank, 2.5) puts the old quantity back and calls onInvalid(message), if given, so the page
 * can say why.
 */
export default function QuantityControl({ name, quantity, available, disabled, onChange, onInvalid }) {
  const [draft, setDraft] = useState(null) // text being typed, or null to show `quantity`

  function commit() {
    if (draft === null) return
    const typed = draft.trim() === '' ? NaN : Number(draft)
    setDraft(null)
    if (!Number.isInteger(typed) || typed < 1) {
      const limit = Math.min(available, MAX_QUANTITY)
      onInvalid?.(limit >= 1 ? `Enter a whole number from 1 to ${limit}.` : 'Enter a whole number of 1 or more.')
      return
    }
    if (typed !== quantity) onChange(Math.min(typed, MAX_QUANTITY))
  }

  return (
    <div className="quantity" role="group" aria-label={`Quantity of ${name}`}>
      <button
        type="button"
        aria-label={`Decrease quantity of ${name}`}
        disabled={disabled || quantity <= 1}
        onClick={() => onChange(quantity - 1)}
      >
        −
      </button>
      <input
        type="number"
        inputMode="numeric"
        min="1"
        max={MAX_QUANTITY}
        aria-label={`Quantity of ${name}`}
        value={draft ?? quantity}
        disabled={disabled}
        onChange={(event) => setDraft(event.target.value)}
        onBlur={commit}
        onKeyDown={(event) => {
          if (event.key === 'Enter') commit()
        }}
      />
      <button
        type="button"
        aria-label={`Increase quantity of ${name}`}
        disabled={disabled || quantity >= Math.min(available, MAX_QUANTITY)}
        onClick={() => onChange(quantity + 1)}
      >
        +
      </button>
    </div>
  )
}
