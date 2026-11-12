import { createContext } from 'react'

/**
 * Holds who is signed in. Read it with useAuth() (useAuth.js); AuthProvider.jsx fills it in.
 * Value: { user, loading, signIn(email, password), register(details), signOut() }
 *   user     the signed-in user from GET /api/auth/me, or null
 *   loading  true until the first /me check has finished
 */
export const AuthContext = createContext(null)
