/**
 * A labelled form input with an optional hint and error message.
 *
 * @param {{ id: string, label: string, error?: string, hint?: string } & React.InputHTMLAttributes<HTMLInputElement>} props
 *   Everything except id, label, error and hint goes straight to the <input>.
 */
export default function Field({ id, label, error, hint, ...inputProps }) {
  const hintId = hint ? `${id}-hint` : undefined
  const errorId = error ? `${id}-error` : undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={[hintId, errorId].filter(Boolean).join(' ') || undefined}
        {...inputProps}
      />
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
