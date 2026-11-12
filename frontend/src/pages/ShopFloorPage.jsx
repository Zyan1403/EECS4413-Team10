import { Link } from 'react-router'
import PagePlaceholder from '../components/PagePlaceholder.jsx'

/** Home page. The pixel-art shop floor (src/shopfloor/) will be rendered here. */
export default function ShopFloorPage() {
  return (
    <PagePlaceholder title="Shop floor" spec="Home: pixel-art store, click a section to browse it">
      <p>
        Until the shop floor is built, browse the <Link to="/catalog">catalog</Link>.
      </p>
    </PagePlaceholder>
  )
}
