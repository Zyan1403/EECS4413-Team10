import { Outlet, useLocation } from 'react-router'
import ApiStatus from './ApiStatus.jsx'
import Header from './Header.jsx'

/**
 * The frame around every page: the header (see Header.jsx), the page itself, and a footer.
 *
 * The home page (the shop floor) is the exception: it fills exactly the window under the header,
 * with no footer and no scrolling, so the whole store is in view at once.
 */
export default function Layout() {
  const fullScreen = useLocation().pathname === '/'

  return (
    <div className={fullScreen ? 'layout layout--full-screen' : 'layout'}>
      <Header />

      <main className="site-main">
        <Outlet />
      </main>

      {!fullScreen && (
        <footer className="site-footer">
          <span>EECS 4413 Team 10</span>
          <ApiStatus />
        </footer>
      )}
    </div>
  )
}
