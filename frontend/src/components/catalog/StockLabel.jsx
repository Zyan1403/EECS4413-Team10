/** Below this many in stock, a product is "almost gone" (bonus B08). */
export const LOW_STOCK = 5

/**
 * How many are left (C20): "12 in stock", "Almost gone: only 3 left" or "Out of stock".
 *
 * @param {{ quantity: number, className: string }} props
 *   className: the CSS class; `--low` or `--out` is added for few or none left.
 */
export default function StockLabel({ quantity, className }) {
  if (quantity <= 0) return <span className={`${className} ${className}--out`}>Out of stock</span>
  if (quantity < LOW_STOCK) {
    return <span className={`${className} ${className}--low`}>Almost gone: only {quantity} left</span>
  }
  return <span className={className}>{quantity} in stock</span>
}

/**
 * The "Almost gone" tag pinned to a product's picture (B08), or nothing when there are plenty
 * or none. Hidden from screen readers: the StockLabel next to it already says so.
 *
 * @param {{ quantity: number, className?: string }} props
 */
export function AlmostGoneTag({ quantity, className = '' }) {
  if (quantity <= 0 || quantity >= LOW_STOCK) return null
  return (
    <span className={`almost-gone-tag ${className}`.trim()} aria-hidden="true">
      Almost gone
    </span>
  )
}
