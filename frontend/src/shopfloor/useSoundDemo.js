import { useEffect, useSyncExternalStore } from 'react'
import { demoPlayer, findSoundDemo } from './soundDemos.js'

/** The slug of the section whose sound demo is playing now, or null. Re-renders when it changes. */
export function usePlayingDemo() {
  return useSyncExternalStore(demoPlayer.subscribe, demoPlayer.getPlaying)
}

/**
 * Follows one section's sound demo: whether it's playing, and a toggle for it.
 * The demo stops when the component using it goes away (e.g. the user leaves the shop floor).
 *
 * @param {string} slug  a section slug from sections.js
 * @returns {{ hasDemo: boolean, isPlaying: boolean, toggle: () => void, label?: string }}
 */
export default function useSoundDemo(slug) {
  const playing = usePlayingDemo()
  const demo = findSoundDemo(slug)
  const key = slug?.toLowerCase()

  useEffect(
    () => () => {
      if (demoPlayer.getPlaying() === key) demoPlayer.stop()
    },
    [key],
  )

  return {
    hasDemo: Boolean(demo),
    isPlaying: Boolean(demo) && playing === key,
    toggle: () => demoPlayer.toggle(slug),
    label: demo?.label,
  }
}
