import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { listCategories } from '../api/categories.js'
import { getFacets, listItems } from '../api/items.js'
import { hasFilters, PAGE_SIZE, readFilters, toSearch, withChanges } from '../catalog/catalogFilters.js'
import CatalogFilters from '../components/catalog/CatalogFilters.jsx'
import Pagination from '../components/catalog/Pagination.jsx'
import ProductCard from '../components/catalog/ProductCard.jsx'
import SectionBar from '../components/catalog/SectionBar.jsx'
import { findSection } from '../shopfloor/sections.js'
import '../styles/pixel-theme.css'
import './CatalogPage.css'

const NO_FACETS = { brands: [], models: [] }

/**
 * The catalog (spec "G. Catalog View", C09-C17, C21), styled like the shop floor. Works signed out.
 *
 * Everything the shopper picks lives in the URL (see catalog/catalogFilters.js), so the shop
 * floor's sections (/catalog?category=keys) and the header search (/catalog?q=strat) open the
 * right view, and the back button steps through earlier ones. Changing a filter changes the URL,
 * and the page reloads the products whenever the URL changes.
 */
export default function CatalogPage() {
  const [params, setParams] = useSearchParams()
  const filters = readFilters(params)
  const section = findSection(filters.category)

  // The last answer: { key, status: 'ok', page } or { key, status: 'error', error }, where key says
  // which request it answers. While it answers an older request, the page shows "loading".
  const [answer, setAnswer] = useState(null)
  const [facets, setFacets] = useState(NO_FACETS)
  const [counts, setCounts] = useState(null) // slug -> number of products, once loaded
  const [retries, setRetries] = useState(0) // bumped by "Try again" to reload

  // Section counts, once. If they fail the buttons just show no numbers.
  useEffect(() => {
    const controller = new AbortController()
    listCategories({ signal: controller.signal })
      .then((categories) => setCounts(Object.fromEntries(categories.map((c) => [c.slug, c.itemCount]))))
      .catch(() => {})
    return () => controller.abort()
  }, [])

  // Menu options, whenever the section or brand changes. If they fail the menus offer "All" only.
  useEffect(() => {
    const controller = new AbortController()
    getFacets({ category: filters.category, brand: filters.brand }, { signal: controller.signal })
      .then(setFacets)
      .catch(() => {
        if (!controller.signal.aborted) setFacets(NO_FACETS)
      })
    return () => controller.abort()
  }, [filters.category, filters.brand])

  // The products, whenever anything in the URL changes. Aborting the previous request means a
  // slow answer for old filters can never replace the answer for the new ones.
  const { category, brand, model, q, sort, page } = filters
  const requestKey = JSON.stringify([category, brand, model, q, sort, page, retries])
  useEffect(() => {
    const controller = new AbortController()
    listItems({ category, brand, model, q, sort, page: page - 1, size: PAGE_SIZE }, { signal: controller.signal })
      .then((loaded) => setAnswer({ key: requestKey, status: 'ok', page: loaded }))
      .catch((error) => {
        if (!controller.signal.aborted) setAnswer({ key: requestKey, status: 'error', error })
      })
    return () => controller.abort()
  }, [category, brand, model, q, sort, page, retries, requestKey])
  const result = answer?.key === requestKey ? answer : { status: 'loading' }

  /** Applies filter changes by updating the URL (which reloads the products). */
  function change(changes) {
    setParams(withChanges(params, changes))
  }

  /** Keeps the section and sort, drops the brand, model and search. */
  function clearFilters() {
    change({ brand: '', model: '', q: '' })
  }

  const sectionHref = (slug) => '/catalog' + toSearch(withChanges(params, { category: slug }))
  const pageHref = (number) => '/catalog' + toSearch(withChanges(params, { page: number }))

  return (
    <section className="catalog pixel-theme">
      <header className="catalog-banner">
        <h1>{title(filters, section)}</h1>
        <p>{subtitle(filters, section)}</p>
        <p className="catalog-banner__count" aria-live="polite">
          {result.status === 'ok' && countText(result.page.totalElements)}
        </p>
      </header>

      <SectionBar active={filters.category} counts={counts} hrefFor={sectionHref} />
      <CatalogFilters filters={filters} facets={facets} onChange={change} onClearAll={clearFilters} />

      <CatalogResults
        result={result}
        filters={filters}
        unknownSection={Boolean(filters.category && !section)}
        onRetry={() => setRetries((n) => n + 1)}
        onReset={() => setParams(new URLSearchParams())}
        onClearFilters={clearFilters}
        pageHref={pageHref}
      />
    </section>
  )
}

/** The grid, or the message for loading, an error, an unknown section or no matches. */
function CatalogResults({ result, filters, unknownSection, onRetry, onReset, onClearFilters, pageHref }) {
  if (result.status === 'loading') {
    return <p className="catalog-message">Loading the shelves…</p>
  }

  if (result.status === 'error') {
    const { error } = result
    // 400: the URL holds something the API rejects, e.g. ?sort=cheapest. Offer a clean slate.
    const badLink = error.status === 400
    return (
      <div role="alert" className="catalog-message">
        <p>{badLink ? `That link has a setting we don't understand. ${error.message}` : `Couldn't load the catalog: ${error.message}`}</p>
        <button type="button" className="pixel-button" onClick={badLink ? onReset : onRetry}>
          {badLink ? 'Show all products' : 'Try again'}
        </button>
      </div>
    )
  }

  const { content, totalPages, totalElements } = result.page
  if (unknownSection) {
    return (
      <div className="catalog-message">
        <p>We don't have a section called “{filters.category}”.</p>
        <Link className="pixel-button" to="/catalog">
          Browse all products
        </Link>
      </div>
    )
  }
  if (content.length === 0) {
    // Past the last page (e.g. an old bookmark) vs. filters that match nothing.
    const pastTheEnd = totalElements > 0
    return (
      <div className="catalog-message">
        <p>{pastTheEnd ? 'There is nothing on this page.' : 'Nothing on this shelf matches.'}</p>
        {pastTheEnd ? (
          <Link className="pixel-button" to={pageHref(1)}>
            Go to page 1
          </Link>
        ) : (
          hasFilters(filters) && (
            <button type="button" className="pixel-button" onClick={onClearFilters}>
              Clear all
            </button>
          )
        )}
      </div>
    )
  }

  return (
    <>
      <ul className="catalog-grid">
        {content.map((item) => (
          <ProductCard key={item.id} item={item} />
        ))}
      </ul>
      <Pagination page={filters.page} totalPages={totalPages} hrefFor={pageHref} />
    </>
  )
}

function title(filters, section) {
  if (section) return section.label
  if (filters.q && !filters.category) return 'Search results'
  return 'All products'
}

function subtitle(filters, section) {
  if (filters.q) return `Matching “${filters.q}”` + (section ? ` in ${section.label}` : '')
  if (section) return section.blurb
  return 'Everything in the store, from guitars to picks'
}

function countText(total) {
  return total === 1 ? '1 product' : `${total} products`
}
