import { useContext } from 'react'
import { AuthContext } from './AuthContext.js'

/** The current user and sign in / out functions. Must be used under <AuthProvider>. */
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>')
  return context
}
