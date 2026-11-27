/**
 * "Previous / Page 2 of 5 / Next" under an admin list. Hidden when everything fits on one page.
 *
 * @param {{ page: number, totalPages: number, onChange: (page: number) => void, label?: string }} props
 *   page counts from 0, like the backend.
 */
export default function Pager({ page, totalPages, onChange, label = 'Pages' }) {
  if (totalPages <= 1) return null

  return (
    <nav className="admin-pager" aria-label={label}>
      <button type="button" className="button" disabled={page <= 0} onClick={() => onChange(page - 1)}>
        Previous
      </button>
      <span aria-current="page">
        Page {page + 1} of {totalPages}
      </span>
      <button
        type="button"
        className="button"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        Next
      </button>
    </nav>
  )
}
