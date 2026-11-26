import { SORTS } from '../../catalog/catalogFilters.js'

/**
 * The filter row: brand and model menus (C12, C13), the sort menu (C15-C17), and a chip for
 * the search words (C14) that removes them. Every change goes to onChange, which updates the URL.
 *
 * @param {{ filters: object, facets: { brands: string[], models: string[] },
 *           onChange: (changes: object) => void, onClearAll: () => void }} props
 */
export default function CatalogFilters({ filters, facets, onChange, onClearAll }) {
  const sort = SORTS.some((option) => option.value === filters.sort) ? filters.sort : ''
  const anyFilter = Boolean(filters.brand || filters.model || filters.q)

  return (
    <div className="catalog-filters">
      <FilterMenu
        label="Brand"
        allLabel="All brands"
        value={filters.brand}
        options={facets.brands}
        onChange={(brand) => onChange({ brand })}
      />
      <FilterMenu
        label="Model"
        allLabel="All models"
        value={filters.model}
        options={facets.models}
        onChange={(model) => onChange({ model })}
      />
      <label className="catalog-filter">
        <span>Sort</span>
        <select value={sort} onChange={(event) => onChange({ sort: event.target.value })}>
          <option value="">Name: A to Z</option>
          {SORTS.filter((option) => option.value !== 'name_asc').map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </label>

      {filters.q && (
        <button
          type="button"
          className="catalog-chip"
          onClick={() => onChange({ q: '' })}
          aria-label={`Remove search for “${filters.q}”`}
        >
          “{filters.q}” <span aria-hidden="true">✕</span>
        </button>
      )}
      {anyFilter && (
        // "Clear all", not "Clear filters": in the pixel font "fi" reads like an "A".
        <button type="button" className="catalog-link-button" onClick={onClearAll}>
          Clear all
        </button>
      )}
    </div>
  )
}

/**
 * A labelled menu with an "All …" choice. If the URL holds a value the menu doesn't list (e.g. a
 * brand typed into the address bar), it is added so the menu still shows what is applied.
 */
function FilterMenu({ label, allLabel, value, options, onChange }) {
  const choices = value && !options.some((option) => option.toLowerCase() === value.toLowerCase())
    ? [value, ...options]
    : options
  const selected = choices.find((option) => option.toLowerCase() === value.toLowerCase()) ?? ''

  return (
    <label className="catalog-filter">
      <span>{label}</span>
      <select value={selected} onChange={(event) => onChange(event.target.value)}>
        <option value="">{allLabel}</option>
        {choices.map((option) => (
          <option key={option} value={option}>
            {option}
          </option>
        ))}
      </select>
    </label>
  )
}
