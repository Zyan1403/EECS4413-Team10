import PagePlaceholder from '../components/PagePlaceholder.jsx'

/**
 * Catalog page. Load items with listItems() from api/items.js.
 * Filters, search and sort will be read from the URL query string (?category=guitars&sort=price_asc)
 * so a filtered view can be bookmarked and the shop floor can link straight to a section.
 */
export default function CatalogPage() {
  return <PagePlaceholder title="Catalog" spec="G. Catalog View" />
}
