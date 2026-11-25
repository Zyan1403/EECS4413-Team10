import { createContext } from 'react'

/**
 * Holds who is signed in. Read it with useAuth() (useAuth.js); AuthProvider.jsx fills it in.
 * Value: { user, loading, signIn(email, password), register(details), signOut() }
 *   user     { id, email, firstName, lastName, role } from the backend, or null when signed out
 *   loading  true until the first /api/auth/me check has finished
 */
export const AuthContext = createContext(null)
