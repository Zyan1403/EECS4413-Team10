/**
 * Sound demos for the shop floor (T72, bonus B17): one short clip per store section, played when
 * the user asks to hear a section's instruments.
 *
 * Only one demo plays at a time: starting a demo stops the one that was playing. Components
 * follow along with useSoundDemo() / usePlayingDemo() (useSoundDemo.js) or <SoundDemoButton>.
 *
 * The clips are synthesized by assets/source/make_sound_demos.py, so they need no credit or
 * licence. Each is about 5 s, mono MP3, loudness-matched so switching between them isn't jarring.
 */
import guitars from '../assets/sounds/guitars.mp3'
import basses from '../assets/sounds/basses.mp3'
import keys from '../assets/sounds/keys.mp3'
import drums from '../assets/sounds/drums.mp3'
import amps from '../assets/sounds/amps.mp3'
import pedals from '../assets/sounds/accessories.mp3'

/**
 * Section slug (see sections.js) -> clip URL and what the clip is, for the button's label.
 * The accessories section's demo is its effects pedals: strings and picks don't make a sound.
 */
export const SOUND_DEMOS = {
  guitars: { src: guitars, label: 'strummed electric guitar' },
  basses: { src: basses, label: 'fingerstyle bass groove' },
  keys: { src: keys, label: 'piano arpeggios' },
  drums: { src: drums, label: 'rock drum beat' },
  amps: { src: amps, label: 'crunchy amp riff' },
  accessories: { src: pedals, label: 'fuzz pedal lead' },
}

/** The demo for this section slug (any case), or undefined if the section has none. */
export function findSoundDemo(slug) {
  return slug ? SOUND_DEMOS[slug.toLowerCase()] : undefined
}

/**
 * Makes a player that plays one demo at a time.
 *
 * @param {(src: string) => HTMLAudioElement} createAudio  how to make an audio element; tests
 *   pass a fake, the app uses the browser's Audio.
 */
export function createDemoPlayer(createAudio = (src) => new Audio(src)) {
  const audios = new Map() // slug -> audio element, made on first play and then reused
  const listeners = new Set()
  let playing = null // slug of the demo playing now, or null

  function setPlaying(slug) {
    if (playing === slug) return
    playing = slug
    listeners.forEach((listener) => listener(playing))
  }

  function stop() {
    if (playing) {
      const audio = audios.get(playing)
      audio.pause()
      audio.currentTime = 0
    }
    setPlaying(null)
  }

  /** Plays the section's demo from the start, stopping any other. Does nothing for an unknown slug. */
  function play(slug) {
    const demo = findSoundDemo(slug)
    if (!demo) return
    const key = slug.toLowerCase()
    stop()

    let audio = audios.get(key)
    if (!audio) {
      audio = createAudio(demo.src)
      audio.preload = 'auto'
      // Only clear the state if this clip is still the one playing (another may have started).
      audio.addEventListener('ended', () => playing === key && setPlaying(null))
      audios.set(key, audio)
    }
    audio.currentTime = 0
    setPlaying(key)
    // Browsers refuse to play before the user has interacted with the page; then just reset.
    const result = audio.play()
    if (result && typeof result.catch === 'function') {
      result.catch(() => playing === key && setPlaying(null))
    }
  }

  /** Plays the demo, or stops it if it's the one already playing. */
  function toggle(slug) {
    if (slug && playing === slug.toLowerCase()) stop()
    else play(slug)
  }

  return {
    play,
    stop,
    toggle,
    /** Slug of the demo playing now, or null. */
    getPlaying: () => playing,
    /** Calls listener(slug | null) whenever the playing demo changes. Returns an unsubscribe function. */
    subscribe(listener) {
      listeners.add(listener)
      return () => listeners.delete(listener)
    },
  }
}

/** The app's one player, so two buttons can never play over each other. */
export const demoPlayer = createDemoPlayer()
