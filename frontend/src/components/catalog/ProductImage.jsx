import { useState } from 'react'
import { findSection } from '../../shopfloor/sections.js'

/**
 * A product photo. If it is missing (product photos are still being sourced, T16), a pixel-art
 * tile with the section's name stands in, so a page never shows a broken image.
 *
 * @param {{ item: { imageUrl: string, category?: { slug: string, name: string } },
 *           className: string, size: number }} props
 *   className: the CSS class for the photo; the stand-in tile gets `${className}--missing` too.
 *   size: the width and height to reserve, in pixels, so the layout doesn't jump while loading.
 */
export default function ProductImage({ item, className, size }) {
  const [missing, setMissing] = useState(!item.imageUrl)
  const section = findSection(item.category?.slug)

  if (missing) {
    return (
      <span className={`${className} ${className}--missing`} aria-hidden="true">
        {section?.short ?? item.category?.name ?? 'Item'}
      </span>
    )
  }
  return (
    <img
      className={className}
      src={item.imageUrl}
      alt=""
      width={size}
      height={size}
      loading="lazy"
      onError={() => setMissing(true)}
    />
  )
}
