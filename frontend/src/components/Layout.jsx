import { Outlet } from 'react-router'
import ApiStatus from './ApiStatus.jsx'
import Header from './Header.jsx'

/** The frame around every page: the header (see Header.jsx), the page itself, and a footer. */
export default function Layout() {
  return (
    <div className="layout">
      <Header />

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
