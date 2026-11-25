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

  /** @throws {ApiError} 401 INVALID_CREDENTIALS for a wrong email or password */
  const signIn = useCallback(async (email, password) => {
    setUser(await authApi.login(email, password))
  }, [])

  /**
   * Creates the account, then signs in with the same details (register does not sign in).
   * @throws {ApiError} 409 if the email is already registered, 400 if a field is rejected. If the
   *   account was created and only the sign-in after it failed, the error has accountCreated true.
   */
  const register = useCallback(async (details) => {
    await authApi.register(details)
    try {
      setUser(await authApi.login(details.email, details.password))
    } catch (error) {
      error.accountCreated = true
      throw error
    }
  }, [])

  const signOut = useCallback(async () => {
    try {
      await authApi.logout()
    } catch {
      // Even if the server can't be reached, drop the user here; the cookie expires on its own.
    }
    setUser(null)
  }, [])

  const value = useMemo(
    () => ({ user, loading, signIn, register, signOut }),
    [user, loading, signIn, register, signOut],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
