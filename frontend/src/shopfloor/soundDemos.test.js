import { describe, expect, it, vi } from 'vitest'
import { SECTIONS } from './sections.js'
import { SOUND_DEMOS, createDemoPlayer, findSoundDemo } from './soundDemos.js'

/** A stand-in for the browser's Audio: records play/pause and lets a test end the clip. */
function fakeAudioFactory({ refusePlay = false } = {}) {
  const made = []
  const createAudio = (src) => {
    const listeners = {}
    const audio = {
      src,
      currentTime: 0,
      paused: true,
      play: vi.fn(() => {
        if (refusePlay) return Promise.reject(new Error('NotAllowedError'))
        audio.paused = false
        return Promise.resolve()
      }),
      pause: vi.fn(() => {
        audio.paused = true
      }),
      addEventListener: (type, fn) => {
        listeners[type] = fn
      },
      finish: () => {
        audio.paused = true
        listeners.ended?.()
      },
    }
    made.push(audio)
    return audio
  }
  return { createAudio, made }
}

describe('SOUND_DEMOS', () => {
  it('has a demo for every store section', () => {
    expect(Object.keys(SOUND_DEMOS).sort()).toEqual(SECTIONS.map((s) => s.slug).sort())
  })

  it('finds a demo by slug in any case', () => {
    expect(findSoundDemo('Drums')).toBe(SOUND_DEMOS.drums)
    expect(findSoundDemo('kazoos')).toBeUndefined()
    expect(findSoundDemo(undefined)).toBeUndefined()
  })
})

describe('createDemoPlayer', () => {
  it('plays a section demo and reports it as playing', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.play('guitars')

    expect(made).toHaveLength(1)
    expect(made[0].src).toBe(SOUND_DEMOS.guitars.src)
    expect(made[0].play).toHaveBeenCalled()
    expect(player.getPlaying()).toBe('guitars')
  })

  it('plays only one demo at a time', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.play('guitars')
    player.play('drums')

    expect(made[0].pause).toHaveBeenCalled()
    expect(made[0].currentTime).toBe(0)
    expect(player.getPlaying()).toBe('drums')
  })

  it('toggles: a second press stops the demo', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.toggle('keys')
    player.toggle('keys')

    expect(made[0].pause).toHaveBeenCalled()
    expect(player.getPlaying()).toBeNull()
  })

  it('reuses the audio element when a demo is played again', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.play('amps')
    player.stop()
    player.play('amps')

    expect(made).toHaveLength(1)
    expect(made[0].play).toHaveBeenCalledTimes(2)
  })

  it('clears the state when the clip ends, and tells subscribers', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)
    const seen = []
    player.subscribe((slug) => seen.push(slug))

    player.play('basses')
    made[0].finish()

    expect(player.getPlaying()).toBeNull()
    expect(seen).toEqual(['basses', null])
  })

  it('ignores the end of a clip that was already replaced by another', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.play('basses')
    player.play('drums')
    made[0].finish()

    expect(player.getPlaying()).toBe('drums')
  })

  it('resets when the browser refuses to play', async () => {
    const { createAudio } = fakeAudioFactory({ refusePlay: true })
    const player = createDemoPlayer(createAudio)

    player.play('accessories')
    await Promise.resolve()

    expect(player.getPlaying()).toBeNull()
  })

  it('does nothing for a section without a demo', () => {
    const { createAudio, made } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)

    player.play('kazoos')

    expect(made).toHaveLength(0)
    expect(player.getPlaying()).toBeNull()
  })

  it('stops calling a listener after it unsubscribes', () => {
    const { createAudio } = fakeAudioFactory()
    const player = createDemoPlayer(createAudio)
    const listener = vi.fn()
    const unsubscribe = player.subscribe(listener)

    unsubscribe()
    player.play('guitars')

    expect(listener).not.toHaveBeenCalled()
  })
})
