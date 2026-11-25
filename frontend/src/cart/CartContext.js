import { createContext } from 'react'

/**
 * The cart item count, for the header badge. Read it with useCart() (useCart.js);
 * CartProvider.jsx fills it in.
 * Value: { itemCount, refreshCart(), setItemCount(n) }
 *   itemCount       units across all lines of the signed-in user's saved cart, or of the guest cart
 *   refreshCart()   re-reads the count; call it after anything changes the cart
 *   setItemCount(n) when a page already has the new cart in hand, use its itemCount directly
 */
export const CartContext = createContext(null)
