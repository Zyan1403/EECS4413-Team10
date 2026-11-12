import { NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import ApiStatus from './ApiStatus.jsx'

const BASE_LINKS = [
  { to: '/', label: 'Shop floor', end: true },
  { to: '/catalog', label: 'Catalog' },
  { to: '/cart', label: 'Cart' },
]

/** The frame around every page: header with navigation, the page itself, and a footer. */
export default function Layout() {
  const { user, loading, signOut } = useAuth()
  const navigate = useNavigate()

  async function handleSignOut() {
    // Leave the page first: if the user were cleared while still on /account, RequireAuth
    // would redirect to /login instead of home.
    navigate('/')
    await signOut()
  }

  return (
    <div className="layout">
      <header className="site-header">
        <NavLink to="/" className="brand">
          ZyansSmallDIHH
        </NavLink>
        <nav aria-label="Main">
          {BASE_LINKS.map(({ to, label, end }) => (
            <NavLink key={to} to={to} end={end}>
              {label}
            </NavLink>
          ))}
          {user && <NavLink to="/account">Account</NavLink>}
          {user?.role === 'admin' && <NavLink to="/admin">Admin</NavLink>}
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

      <main className="site-main">
        <Outlet />
      </main>

      <footer className="site-footer">
        <span>EECS 4413 Team 10</span>
        <ApiStatus />
      </footer>
    </div>
  )
}
