import { useState } from 'react'
import { flushSync } from 'react-dom'
import { fieldErrorsFrom, formMessageFrom } from '../formErrors.js'

/**
 * How every form in the app checks its fields and shows what is wrong, so they all behave alike:
 *
 * - Nothing is marked while the form is first filled in. After the first submit, the form's own
 *   checks run on every change, so a field's message disappears as soon as it is fixed.
 * - A field the server rejected keeps the server's message until that field is edited.
 * - After a failed submit, focus moves to the first field with a problem (or to the summary when
 *   no field on screen has one), so keyboard and screen-reader users land on it.
 * - The summary at the top (<FormSummary {...form.summaryProps} />) counts the marked fields and
 *   lists any problem the form has no field for, such as a server error on "fullName".
 *
 * @param {() => Record<string, string>} validate the form's own checks on its current values:
 *   key -> message, {} when everything is fine. Keys match the form's `errors` keys
 *   ("email", "shipping.city", ...).
 *
 * Usage:
 *   const form = useFormValidation(validate)
 *   async function handleSubmit(event) {
 *     event.preventDefault()
 *     if (!form.check(event.currentTarget)) return
 *     try { await save() ; form.reset() }
 *     catch (error) { form.fail(error, formElement, { EMAIL_TAKEN: { email: 'Already used.' } }) }
 *   }
 */
export function useFormValidation(validate) {
  const [attempted, setAttempted] = useState(false)
  const [serverErrors, setServerErrors] = useState({})
  const [message, setMessage] = useState('') // a problem that isn't about one field
  const [unshownKeys, setUnshownKeys] = useState([]) // errors no field on the form displays

  const errors = { ...serverErrors, ...(attempted ? validate() : {}) }

  const unshown = unshownKeys.filter((key) => errors[key]).map((key) => errors[key])
  const marked = Object.keys(errors).length - unshown.length
  let summary = message
  if (!summary && marked > 0) {
    summary = marked === 1 ? 'Please fix the highlighted field.' : `Please fix the ${marked} highlighted fields.`
  } else if (!summary && unshown.length > 0) {
    summary = 'Please fix the following:'
  }

  /** Notes which errors no field shows, then focuses the first marked field, or the summary. */
  function showProblems(formElement, current) {
    if (!formElement) return
    const shownTexts = new Set(
      Array.from(formElement.querySelectorAll('.field__error'), (element) => element.textContent),
    )
    flushSync(() => setUnshownKeys(Object.keys(current).filter((key) => !shownTexts.has(current[key]))))
    const target =
      formElement.querySelector('[aria-invalid="true"]') ?? formElement.querySelector('[data-form-summary]')
    target?.focus()
  }

  /**
   * Runs the form's checks for a submit. Returns true when the form can be sent; otherwise marks
   * the problems and moves focus to the first one.
   *
   * @param {HTMLFormElement} formElement usually event.currentTarget
   */
  function check(formElement) {
    const found = validate()
    if (Object.keys(found).length === 0) {
      setAttempted(true)
      setServerErrors({})
      setMessage('')
      setUnshownKeys([])
      return true
    }
    flushSync(() => {
      setAttempted(true)
      setMessage('')
    })
    showProblems(formElement, { ...serverErrors, ...found })
    return false
  }

  /**
   * Shows why a request failed: per-field messages when the server named fields, otherwise one
   * message at the top. Focus moves to the problem.
   *
   * @param {Error & { code?: string, status?: number }} error usually an ApiError
   * @param {HTMLFormElement | null} formElement the form (keep a ref: after an await,
   *   event.currentTarget is null)
   * @param {Record<string, Record<string, string> | string>} [byCode] what to show for particular
   *   error codes instead: field messages ({ email: "…" }) or one message for the top
   */
  function fail(error, formElement, byCode = {}) {
    const special = byCode[error?.code]
    let fields = {}
    let top = ''
    if (typeof special === 'string') top = special
    else if (special) fields = special
    else fields = fieldErrorsFrom(error)
    if (!top && Object.keys(fields).length === 0) top = formMessageFrom(error)

    flushSync(() => {
      setServerErrors(fields)
      setMessage(top)
    })
    showProblems(formElement, fields)
  }

  /**
   * Wraps a change handler so that editing a field clears the server's message for it.
   *
   * - track('email', setEmail): any change clears the "email" error.
   * - track('shipping', setShipping, shipping): for a group of fields kept in one object, only
   *   the fields that changed are cleared ("shipping.city" when the city is edited). Use '' as the
   *   key when the group's errors aren't prefixed (the account fields: "email", "firstName").
   */
  function track(key, onChange, currentValue) {
    return (next) => {
      let edited
      if (currentValue && typeof currentValue === 'object') {
        edited = Object.keys(next)
          .filter((field) => next[field] !== currentValue[field])
          .map((field) => (key ? `${key}.${field}` : field))
      } else {
        edited = [key]
      }
      setServerErrors((errorsNow) => {
        const kept = Object.fromEntries(
          Object.entries(errorsNow).filter(
            ([name]) => !edited.some((field) => name === field || name.startsWith(`${field}.`)),
          ),
        )
        return Object.keys(kept).length === Object.keys(errorsNow).length ? errorsNow : kept
      })
      onChange(next)
    }
  }

  /** Back to a fresh form (after a successful save): no marks, no summary. */
  function reset() {
    setAttempted(false)
    setServerErrors({})
    setMessage('')
    setUnshownKeys([])
  }

  return { errors, check, fail, track, reset, summaryProps: { message: summary, items: unshown } }
}
