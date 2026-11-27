import { Link, Navigate, useLocation } from 'react-router'
import { useAuth } from './useAuth.js'

/**
 * Wrap a page in this to keep it for admins. Signed-out visitors go to /login and come back
 * here once they sign in; a signed-in customer is told the page is for staff. The backend checks
 * the role on every /api/admin call as well, so this only saves a page of errors.
 */
export default function RequireAdmin({ children }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) return <p role="status">Loading…</p>
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  if (user.role !== 'ADMIN') {
    return (
      <section>
        <h1>Staff only</h1>
        <p>
          This page is for store administrators. <Link to="/catalog">Back to the catalog</Link>.
        </p>
      </section>
    )
  }
  return children
}
