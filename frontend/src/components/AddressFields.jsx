import { MAX, isCanada } from '../forms/rules.js'
import Field from './Field.jsx'

/**
 * The inputs for one address. The parent owns the state. Helpers for blank and half-filled
 * addresses live in addressHelpers.js.
 *
 * @param {{ prefix: string, value: import('./addressHelpers.js').EMPTY_ADDRESS, errors?: Record<string, string>,
 *           onChange: (next: typeof EMPTY_ADDRESS) => void, disabled?: boolean }} props
 *   prefix: unique id prefix, e.g. "shipping", so the labels and inputs match up
 */
export default function AddressFields({ prefix, value, errors = {}, onChange, disabled }) {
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
      <div className="form-grid__wide">
        {field('street', 'Street', { autoComplete: `${prefix} street-address`, maxLength: MAX.street })}
      </div>
      {field('city', 'City', { autoComplete: `${prefix} address-level2`, maxLength: MAX.city })}
      {field('province', 'Province', { autoComplete: `${prefix} address-level1`, maxLength: MAX.province })}
      {field('country', 'Country (optional)', {
        autoComplete: `${prefix} country-name`,
        maxLength: MAX.country,
        hint: 'Defaults to Canada.',
      })}
      {field('postalCode', 'Postal code', {
        autoComplete: `${prefix} postal-code`,
        maxLength: MAX.postalCode,
        hint: isCanada(value.country) ? 'For example M3J 1P3.' : undefined,
      })}
      {field('phone', 'Delivery phone (optional)', { type: 'tel', autoComplete: `${prefix} tel`, maxLength: MAX.phone })}
    </div>
  )
}
