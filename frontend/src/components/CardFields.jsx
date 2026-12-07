import Field from './Field.jsx'

/**
 * The inputs for a credit card. The parent owns the state (see cardHelpers.js for the shape,
 * validation and the request body). The card number and CVV are never stored in the browser.
 *
 * @param {{ prefix: string, value: typeof import('./cardHelpers.js').EMPTY_CARD, errors?: Record<string, string>,
 *           onChange: (next: typeof import('./cardHelpers.js').EMPTY_CARD) => void, disabled?: boolean,
 *           cvvRequired?: boolean }} props
 *   cvvRequired: label the CVV as required (paying at checkout) instead of optional (saving a card)
 */
export default function CardFields({ prefix, value, errors = {}, onChange, disabled, cvvRequired = false }) {
  const field = (key, label, extra = {}) => (
    <Field
      id={`${prefix}-${key}`}
      label={label}
      value={value[key]}
      error={errors[key]}
      disabled={disabled}
      onChange={(event) => onChange({ ...value, [key]: event.target.value })}
      {...extra}
    />
  )

  return (
    <div className="form-grid">
      <div className="form-grid__wide">{field('cardHolder', 'Name on card', { autoComplete: 'cc-name', maxLength: 200 })}</div>
      <div className="form-grid__wide">
        {field('cardNumber', 'Card number', { autoComplete: 'cc-number', inputMode: 'numeric', maxLength: 23 })}
      </div>
      {field('expiry', 'Expiry (MM/YY)', { autoComplete: 'cc-exp', inputMode: 'numeric', placeholder: 'MM/YY', maxLength: 5 })}
      {field('cvv', cvvRequired ? 'CVV' : 'CVV (optional)', {
        autoComplete: 'cc-csc',
        inputMode: 'numeric',
        maxLength: 4,
        hint: 'Used to charge the card only. It is never saved.',
      })}
    </div>
  )
}
