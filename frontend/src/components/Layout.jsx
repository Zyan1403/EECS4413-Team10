import { NavLink, Outlet } from 'react-router'
import ApiStatus from './ApiStatus.jsx'

const NAV_LINKS = [
  { to: '/', label: 'Shop floor', end: true },
  { to: '/catalog', label: 'Catalog' },
  { to: '/cart', label: 'Cart' },
  { to: '/account', label: 'Account' },
  { to: '/admin', label: 'Admin' },
  { to: '/login', label: 'Sign in' },
]

/** The frame around every page: header with navigation, the page itself, and a footer. */
export default function Layout() {
  return (
    <div className="layout">
      <header className="site-header">
        <NavLink to="/" className="brand">
          ZYAN&amp;SONS
        </NavLink>
        <nav aria-label="Main">
          {NAV_LINKS.map(({ to, label, end }) => (
            <NavLink key={to} to={to} end={end}>
              {label}
            </NavLink>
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
