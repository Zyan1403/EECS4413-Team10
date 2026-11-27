import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import './AdminPage.css'

/**
 * The administrator area (spec "K. Administrator / Analytics View"): sales history, customer
 * accounts and inventory, one tab each. Admin only (the route is wrapped in RequireAdmin); the
 * tab's page renders in the <Outlet>.
 */
export default function AdminPage() {
  const { user } = useAuth()

  return (
    <section className="admin">
      <header className="admin__header">
        <h1>Store admin</h1>
        <p className="muted">Signed in as {user.email}.</p>
      </header>

      <nav className="admin__tabs" aria-label="Admin sections">
        <NavLink to="/admin" end>
          Sales history
        </NavLink>
        <NavLink to="/admin/customers">Customers</NavLink>
        <NavLink to="/admin/inventory">Inventory</NavLink>
      </nav>

      <Outlet />
    </section>
  )
}
