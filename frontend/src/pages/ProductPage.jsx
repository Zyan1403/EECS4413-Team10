import { useParams } from 'react-router'
import PagePlaceholder from '../components/PagePlaceholder.jsx'

/** Product detail page at /items/:id. Load the product with getItem(id) from api/items.js. */
export default function ProductPage() {
  const { id } = useParams()

  return (
    <PagePlaceholder title="Product details" spec="G. Catalog View (item details)">
      <p>Item id from the URL: {id}</p>
    </PagePlaceholder>
  )
}
