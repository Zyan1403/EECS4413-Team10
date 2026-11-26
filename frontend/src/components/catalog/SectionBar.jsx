import { Link } from 'react-router'
import { SECTIONS } from '../../shopfloor/sections.js'

/**
 * "All" plus one button per store section, like the section buttons along the bottom of the
 * shop floor (C21: browse by all or by category). Each is a link, so it can be opened in a new
 * tab or bookmarked. The current one is gold.
 *
 * @param {{ active: string, counts: Record<string, number> | null,
 *           hrefFor: (slug: string) => string }} props
 *   active: the current category slug ('' for all). counts: slug -> number of products, or null
 *   while they load (the buttons then show no numbers). hrefFor: the link for a category.
 */
export default function SectionBar({ active, counts, hrefFor }) {
  const total = counts ? Object.values(counts).reduce((sum, n) => sum + n, 0) : null
  const choices = [{ slug: '', short: 'All' }, ...SECTIONS]

  return (
    <nav className="catalog-sections" aria-label="Store sections">
      {choices.map((section) => {
        const current = section.slug === active.toLowerCase()
        const count = section.slug ? counts?.[section.slug] : total
        return (
          <Link
            key={section.slug || 'all'}
            to={hrefFor(section.slug)}
            className={current ? 'catalog-section catalog-section--current' : 'catalog-section'}
            aria-current={current ? 'page' : undefined}
          >
            {section.short}
            {count != null && <span className="catalog-section__count">{count}</span>}
          </Link>
        )
      })}
    </nav>
  )
}
