import { useCallback, useEffect, useMemo, useState } from 'react'
import * as authApi from '../api/auth.js'
import * as checkoutApi from '../api/checkout.js'
import { clearGuestCart, readGuestCart } from '../cart/guestCart.js'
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

  /**
   * Creates an account at checkout (C31, C32): the backend saves it, moves this browser's guest
   * cart into it and signs in, all in one step.
   *
   * The guest cart is cleared BEFORE the user is set. Setting the user makes the cart code merge
   * any guest cart it still finds, and the backend adds merged quantities, so an uncleared cart
   * would be counted twice.
   *
   * @param details the account, both addresses and an optional card (see api/checkout.js); the
   *   guest cart's items are added here
   * @returns {Promise<object>} the account's cart after the move (stock may have capped a line)
   * @throws {ApiError} 409 EMAIL_TAKEN, or 400 with per-field details; nothing is saved then
   */
  const registerAtCheckout = useCallback(async (details) => {
    const { user: created, cart } = await checkoutApi.registerAtCheckout({ ...details, items: readGuestCart().items })
    clearGuestCart()
    setUser(created)
    return cart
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
    () => ({ user, loading, signIn, register, registerAtCheckout, signOut }),
    [user, loading, signIn, register, registerAtCheckout, signOut],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
