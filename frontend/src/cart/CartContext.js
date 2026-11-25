import { createContext } from 'react'

/**
 * How many units are in the cart, for the header badge. Read it with useCart() (useCart.js);
 * CartProvider.jsx fills it in.
 * Value: { itemCount, refreshCart() }
 *   itemCount     units across all lines of the signed-in user's saved cart, or of the guest cart
 *   refreshCart() re-reads the count; call it after anything changes the cart
 */
export const CartContext = createContext(null)
