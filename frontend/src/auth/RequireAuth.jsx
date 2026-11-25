import { Navigate, useLocation } from 'react-router'
import { useAuth } from './useAuth.js'

/** Wrap a page in this to send signed-out visitors to /login, then back here once they sign in. */
export default function RequireAuth({ children }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) return <p role="status">Loading…</p>
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return children
}
