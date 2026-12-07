/**
 * A labelled form control with an optional hint and error message. The error is linked to the
 * control (aria-describedby) and marks it aria-invalid, which is how forms/useFormValidation.js
 * finds the first field to focus after a failed submit.
 *
 * @param {{ id: string, label: string, error?: string, hint?: string, as?: 'input' | 'select' | 'textarea',
 *           children?: React.ReactNode } & React.InputHTMLAttributes<HTMLInputElement>} props
 *   as: which element to render (default input); a select's <option>s go in children.
 *   Everything else goes straight to that element.
 */
export default function Field({ id, label, error, hint, as: Control = 'input', children, ...controlProps }) {
  const hintId = hint ? `${id}-hint` : undefined
  const errorId = error ? `${id}-error` : undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <Control
        id={id}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={[hintId, errorId].filter(Boolean).join(' ') || undefined}
        {...controlProps}
      >
        {children}
      </Control>
      {hint && (
        <p id={hintId} className="field__hint">
          {hint}
        </p>
      )}
      {error && (
        <p id={errorId} className="field__error">
          {error}
        </p>
      )}
    </div>
  )
}
