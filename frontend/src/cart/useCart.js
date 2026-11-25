import { useContext } from 'react'
import { CartContext } from './CartContext.js'

/** The cart item count and refreshCart(). Must be used under <CartProvider>. */
export function useCart() {
  const context = useContext(CartContext)
  if (!context) throw new Error('useCart must be used inside <CartProvider>')
  return context
}
