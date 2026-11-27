import { useEffect, useState } from 'react'

const SEARCH_DELAY_MS = 250

/**
 * Picks one record (a customer, a product) by typing part of its name. While nothing is picked it
 * is a search box with matches listed under it; once something is picked it shows that choice
 * with a button to clear it.
 *
 * @param {{
 *   id: string,
 *   label: string,
 *   placeholder?: string,
 *   value: string,                      // the picked id, or '' for none
 *   selectedLabel: string,              // how to show the picked record
 *   onChange: (id: string, label: string) => void,
 *   search: (text: string, signal: AbortSignal) => Promise<{ id: number|string, label: string, detail?: string }[]>,
 * }} props
 */
export default function LookupPicker({ id, label, placeholder, value, selectedLabel, onChange, search }) {
  const [text, setText] = useState('')
  const [matches, setMatches] = useState(null) // null: nothing searched yet
  const [error, setError] = useState('')

  const query = text.trim()

  useEffect(() => {
    if (value || query === '') return undefined
    const controller = new AbortController()
    const timer = setTimeout(() => {
      search(query, controller.signal)
        .then((found) => {
          setMatches(found)
          setError('')
        })
        .catch((failure) => {
          if (!controller.signal.aborted) setError(failure.message)
        })
    }, SEARCH_DELAY_MS)
    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [query, value, search])

  function pick(match) {
    onChange(String(match.id), match.label)
    setText('')
    setMatches(null)
  }

  if (value) {
    return (
      <div className="field">
        <span className="field__label" id={`${id}-label`}>
          {label}
        </span>
        <div className="lookup__picked" role="group" aria-labelledby={`${id}-label`}>
          <span>{selectedLabel}</span>
          <button type="button" className="link-button" onClick={() => onChange('', '')}>
            Clear
          </button>
        </div>
      </div>
    )
  }

  const listId = `${id}-matches`
  const showList = query !== '' && (matches !== null || error)

  return (
    <div className="field lookup">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        type="search"
        value={text}
        placeholder={placeholder}
        maxLength={100}
        autoComplete="off"
        aria-controls={showList ? listId : undefined}
        onChange={(event) => {
          setText(event.target.value)
          if (event.target.value.trim() === '') setMatches(null)
        }}
      />
      {showList && (
        <div id={listId} className="lookup__matches">
          {error ? (
            <p className="field__error">{error}</p>
          ) : matches.length === 0 ? (
            <p className="muted">No matches.</p>
          ) : (
            <ul>
              {matches.map((match) => (
                <li key={match.id}>
                  <button type="button" onClick={() => pick(match)}>
                    {match.label}
                    {match.detail && <span className="muted"> {match.detail}</span>}
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}
