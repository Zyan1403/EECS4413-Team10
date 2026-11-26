import { MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH } from './accountHelpers.js'
import Field from './Field.jsx'

/**
 * The inputs for a new account: name, email, phone and password (twice). The parent owns the
 * state; accountHelpers.js has the blank form, the checks and the request body.
 *
 * @param {{ prefix: string, value: typeof import('./accountHelpers.js').EMPTY_ACCOUNT,
 *           errors?: Record<string, string>, onChange: (next: typeof import('./accountHelpers.js').EMPTY_ACCOUNT) => void,
 *           disabled?: boolean }} props
 *   prefix: unique id prefix, e.g. "register", so the labels and inputs match up
 */
export default function AccountFields({ prefix, value, errors = {}, onChange, disabled }) {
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
    <>
      <div className="form-grid">
        {field('firstName', 'First name', { autoComplete: 'given-name', maxLength: 100 })}
        {field('lastName', 'Last name', { autoComplete: 'family-name', maxLength: 100 })}
      </div>
      <div className="form-grid">
        {field('email', 'Email', { type: 'email', autoComplete: 'email', maxLength: 255 })}
        {field('phone', 'Phone (optional)', { type: 'tel', autoComplete: 'tel', maxLength: 20 })}
      </div>
      <div className="form-grid">
        {field('password', 'Password', {
          type: 'password',
          autoComplete: 'new-password',
          hint: `${MIN_PASSWORD_LENGTH} to ${MAX_PASSWORD_LENGTH} characters.`,
        })}
        {field('confirmPassword', 'Confirm password', { type: 'password', autoComplete: 'new-password' })}
      </div>
    </>
  )
}
