import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useAuth } from '../auth/useAuth.js'
import { CartContext } from './CartContext.js'
import { GUEST_CART_KEY, countGuestItems } from './guestCart.js'
import { loadSavedCart } from './loadSavedCart.js'

/**
 * Keeps the cart item count for the header badge. Signed in: asks the backend for the saved
 * cart, first moving any guest cart into it (so items picked before signing in or registering
 * are kept, C32). Signed out: counts the guest cart in localStorage. Re-reads whenever the user
 * signs in or out, and when another browser tab changes the guest cart.
 */
export default function CartProvider({ children }) {
  const { user, loading } = useAuth()
  const [itemCount, setItemCount] = useState(() => countGuestItems())
  const latest = useRef(0) // only the newest request may set the count

  const refreshCart = useCallback(async () => {
    const mine = ++latest.current
    let count
    if (user) {
      try {
        count = (await loadSavedCart()).itemCount
      } catch {
        count = 0 // server down or session expired: don't show a stale number
      }
    } else {
      count = countGuestItems()
    }
    if (mine === latest.current) setItemCount(count)
  }, [user])

  useEffect(() => {
    if (!loading) refreshCart()
  }, [loading, refreshCart])

  useEffect(() => {
    if (user) return undefined
    const onStorage = (event) => {
      if (event.key === GUEST_CART_KEY || event.key === null) refreshCart()
    }
    window.addEventListener('storage', onStorage)
    return () => window.removeEventListener('storage', onStorage)
  }, [user, refreshCart])

  const value = useMemo(() => ({ itemCount, refreshCart, setItemCount }), [itemCount, refreshCart])
  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}
