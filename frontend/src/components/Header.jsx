import { NavLink, useNavigate, useSearchParams } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import { useCart } from '../cart/useCart.js'

/**
 * The site header, as in the wireframe: brand, main links, a search box, then the cart (with
 * its item count) and the account links. Shown on every page.
 */
export default function Header() {
  const { user, loading, signOut } = useAuth()
  const { itemCount } = useCart()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const query = params.get('q') ?? ''

  function handleSearch(event) {
    event.preventDefault()
    const q = new FormData(event.currentTarget).get('q').trim()
    navigate(q ? `/catalog?q=${encodeURIComponent(q)}` : '/catalog')
  }

  async function handleSignOut() {
    // Leave the page first: clearing the user while still on /account would bounce to /login.
    navigate('/')
    await signOut()
  }

  return (
    <header className="site-header">
      <NavLink to="/" className="brand">
        ZYAN&amp;SONS
      </NavLink>

      <nav aria-label="Main">
        <NavLink to="/" end>
          Shop floor
        </NavLink>
        <NavLink to="/catalog">Catalog</NavLink>
      </nav>

      <form role="search" className="site-search" onSubmit={handleSearch}>
        {/* key: when the URL's search changes (or is cleared), the box shows it again */}
        <input
          key={query}
          type="search"
          name="q"
          defaultValue={query}
          aria-label="Search products"
          placeholder="Search guitars, keys, drums…"
          maxLength={100}
        />
      </form>

      <nav aria-label="Account">
        <NavLink to="/cart" aria-label={`Cart, ${itemCount} ${itemCount === 1 ? 'item' : 'items'}`}>
          Cart ({itemCount})
        </NavLink>
        {user && <NavLink to="/account">Account</NavLink>}
        {user?.role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}
        {!loading &&
          (user ? (
            <button type="button" className="link-button" onClick={handleSignOut}>
              Sign out
            </button>
          ) : (
            <NavLink to="/login">Sign in</NavLink>
          ))}
      </nav>
    </header>
  )
}
