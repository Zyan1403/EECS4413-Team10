/**
 * One choice at checkout (C35, C36): use the saved shipping address or card, or type a different
 * one for this order only. The fields for a different one (children) show only when they are
 * needed. With nothing saved there is no choice to make, so only the fields are shown.
 *
 * @param {{ id?: string, name: string, legend: string, saved: string | null, savedLabel: string,
 *           otherLabel: string, emptyNote: string, useSaved: boolean,
 *           onUseSavedChange: (useSaved: boolean) => void, disabled?: boolean,
 *           children: React.ReactNode }} props
 *   name: groups the two radio buttons, e.g. "shipping-choice"
 *   saved: the saved address or card on one line, or null if none is saved
 *   emptyNote: shown above the fields when nothing is saved
 *   id: optional, so the page can move focus to this group (e.g. back to payment after a denial)
 */
export default function SavedOrNew({
  id,
  name,
  legend,
  saved,
  savedLabel,
  otherLabel,
  emptyNote,
  useSaved,
  onUseSavedChange,
  disabled,
  children,
}) {
  return (
    <fieldset id={id} tabIndex={id ? -1 : undefined} className="panel" disabled={disabled}>
      <legend>{legend}</legend>
      {saved ? (
        <>
          <label className="choice">
            <input type="radio" name={name} checked={useSaved} onChange={() => onUseSavedChange(true)} />
            <span>
              {savedLabel}
              <span className="choice__detail">{saved}</span>
            </span>
          </label>
          <label className="choice">
            <input type="radio" name={name} checked={!useSaved} onChange={() => onUseSavedChange(false)} />
            <span>{otherLabel}</span>
          </label>
        </>
      ) : (
        <p className="muted">{emptyNote}</p>
      )}
      {(!saved || !useSaved) && <div className="choice__fields">{children}</div>}
    </fieldset>
  )
}
