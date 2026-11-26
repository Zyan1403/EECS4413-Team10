import { Link } from 'react-router'

/**
 * "Previous / Page 2 of 3 / Next" under the grid. The arrows are links (so the back button
 * and bookmarks work); at either end the arrow is shown greyed out instead of as a link.
 *
 * @param {{ page: number, totalPages: number, hrefFor: (page: number) => string }} props
 *   page counts from 1.
 */
export default function Pagination({ page, totalPages, hrefFor }) {
  if (totalPages <= 1) return null

  return (
    <nav className="catalog-pages" aria-label="Pages">
      {page > 1 ? (
        <Link to={hrefFor(page - 1)} rel="prev">
          ◀ Previous
        </Link>
      ) : (
        <span aria-disabled="true">◀ Previous</span>
      )}
      <span aria-current="page">
        Page {page} of {totalPages}
      </span>
      {page < totalPages ? (
        <Link to={hrefFor(page + 1)} rel="next">
          Next ▶
        </Link>
      ) : (
        <span aria-disabled="true">Next ▶</span>
      )}
    </nav>
  )
}
