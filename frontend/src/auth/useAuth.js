import { useContext } from 'react'
import { AuthContext } from './AuthContext.js'

/** The current user and the sign in / register / sign out functions. Use it under <AuthProvider>. */
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>')
  return context
}
