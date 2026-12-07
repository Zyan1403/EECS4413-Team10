/**
 * The box at the top of a form that says what went wrong: "Please fix the 2 highlighted fields.",
 * a problem that isn't about one field ("Could not reach the server…"), and any problem the form
 * has no field for. Renders nothing when there is nothing to say. It can take focus, so a failed
 * submit can move focus here when no field is marked (see forms/useFormValidation.js).
 *
 * @param {{ message: string, items?: string[] }} props
 */
export default function FormSummary({ message, items = [] }) {
  if (!message && items.length === 0) return null
  return (
    <div className="alert alert--error form-summary" role="alert" tabIndex={-1} data-form-summary>
      {message && <p>{message}</p>}
      {items.length > 0 && (
        <ul>
          {items.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      )}
    </div>
  )
}
