import { useCallback, useEffect, useMemo, useState } from 'react'
import * as authApi from '../api/auth.js'
import { AuthContext } from './AuthContext.js'

/** Checks once on load whether the browser already has a login cookie, then tracks sign in / out. */
export default function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const controller = new AbortController()
    authApi
      .getCurrentUser({ signal: controller.signal })
      .then(setUser)
      .catch((error) => {
        if (error.name !== 'AbortError') setUser(null) // 401 or server down: treat as signed out
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  /** @throws {ApiError} 401 for a wrong email or password */
  const signIn = useCallback(async (email, password) => {
    await authApi.login(email, password)
    setUser(await authApi.getCurrentUser())
  }, [])

  /**
   * Creates the account, then signs in with the same details.
   * @throws {ApiError} 409 if the email is already registered
   */
  const register = useCallback(async (details) => {
    await authApi.register(details)
    await authApi.login(details.email, details.password)
    setUser(await authApi.getCurrentUser())
  }, [])

  const signOut = useCallback(async () => {
    try {
      await authApi.logout()
    } catch {
      // Even if the server can't be reached, drop the user locally; the cookie expires on its own.
    }
    setUser(null)
  }, [])

  const value = useMemo(
    () => ({ user, loading, signIn, register, signOut }),
    [user, loading, signIn, register, signOut],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
