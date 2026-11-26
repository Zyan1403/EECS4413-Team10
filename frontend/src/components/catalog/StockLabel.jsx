/** Below this many in stock, the label says how few are left (the "almost gone" bonus, B08). */
export const LOW_STOCK = 5

/**
 * How many are left (C20): "12 in stock", "Only 3 left" or "Out of stock".
 *
 * @param {{ quantity: number, className: string }} props
 *   className: the CSS class; `--low` or `--out` is added for few or none left.
 */
export default function StockLabel({ quantity, className }) {
  if (quantity <= 0) return <span className={`${className} ${className}--out`}>Out of stock</span>
  if (quantity < LOW_STOCK) return <span className={`${className} ${className}--low`}>Only {quantity} left</span>
  return <span className={className}>{quantity} in stock</span>
}
