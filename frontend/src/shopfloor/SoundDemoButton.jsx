import useSoundDemo from './useSoundDemo.js'
import './SoundDemoButton.css'

/**
 * A pixel-styled button that plays a section's sound demo, or stops it while it plays (T72).
 * Renders nothing for a section without a demo. Use it inside a .pixel-theme page.
 *
 * @param {{ slug: string, sectionLabel?: string, compact?: boolean, className?: string }} props
 *   sectionLabel: the section's name for screen readers, e.g. "Guitars"
 *   compact: show only the ♪ / ■ icon (the label is still read out), e.g. next to a section button
 */
export default function SoundDemoButton({ slug, sectionLabel, compact = false, className = '' }) {
  const { hasDemo, isPlaying, toggle, label } = useSoundDemo(slug)
  if (!hasDemo) return null

  const name = sectionLabel ?? slug
  const classes = ['sound-demo', compact && 'sound-demo--compact', isPlaying && 'sound-demo--playing', className]
  return (
    <button
      type="button"
      className={classes.filter(Boolean).join(' ')}
      onClick={(event) => {
        event.preventDefault() // in case it sits inside a link
        event.stopPropagation()
        toggle()
      }}
      aria-pressed={isPlaying}
      aria-label={isPlaying ? `Stop the ${name} sound demo` : `Play the ${name} sound demo: ${label}`}
      title={isPlaying ? 'Stop' : `Hear it: ${label}`}
    >
      <span className="sound-demo__icon" aria-hidden="true">
        {isPlaying ? '■' : '♪'}
      </span>
      {!compact && <span>{isPlaying ? 'Stop' : 'Hear it'}</span>}
    </button>
  )
}
