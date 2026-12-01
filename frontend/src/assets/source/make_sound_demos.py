"""
Synthesizes the shop-floor sound demos (T72): one ~5 s clip per store section, named by the
section's slug. Everything is generated from scratch (no samples), so there are no licences.
Needs numpy and scipy.

    python make_sound_demos.py wav/
    # then, for each clip, match loudness and encode to the MP3 the site loads:
    for f in wav/*.wav; do
      ffmpeg -y -i "$f" -af loudnorm=I=-18:TP=-1.5:LRA=11 -ac 1 -c:a libmp3lame -b:a 96k \
        ../sounds/$(basename "$f" .wav).mp3
    done

The random generator is seeded, so running it again gives the same clips.
"""
import sys, os
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 44100
rng = np.random.default_rng(4413)


def note(name):
    """'E2' -> Hz."""
    names = {'C': -9, 'C#': -8, 'D': -7, 'D#': -6, 'E': -5, 'F': -4, 'F#': -3,
             'G': -2, 'G#': -1, 'A': 0, 'A#': 1, 'B': 2}
    pitch, octave = name[:-1], int(name[-1])
    return 440.0 * 2 ** ((names[pitch] + 12 * (octave - 4)) / 12)


def lp(x, hz, order=2):
    return sosfilt(butter(order, hz, 'low', fs=SR, output='sos'), x)


def hp(x, hz, order=2):
    return sosfilt(butter(order, hz, 'high', fs=SR, output='sos'), x)


def bp(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], 'band', fs=SR, output='sos'), x)


def pluck(freq, dur, bright=0.5, decay=0.996):
    """Karplus-Strong plucked string."""
    n = int(SR * dur)
    period = int(round(SR / freq))
    buf = rng.uniform(-1, 1, period)
    buf = lp(buf, 1500 + 6000 * bright, 1)  # softer pick for lower brightness
    out = np.zeros(n)
    for i in range(n):
        j = i % period
        out[i] = buf[j]
        buf[j] = decay * 0.5 * (buf[j] + buf[(j + 1) % period])
    return out


def place(track, sound, t, gain=1.0):
    start = int(t * SR)
    end = min(len(track), start + len(sound))
    track[start:end] += gain * sound[: end - start]


def fade(x, fin=0.005, fout=0.4):
    x = x.copy()
    a, b = int(fin * SR), int(fout * SR)
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b) ** 2
    return x


def norm(x, peak=0.9):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def strum(track, t, notes, dur, down=True, gap=0.012, bright=0.55, gain=1.0, decay=0.996):
    seq = notes if down else notes[::-1]
    for k, n in enumerate(seq):
        place(track, pluck(note(n), dur, bright, decay), t + k * gap, gain * (0.85 + 0.15 * rng.random()))


# ---------------------------------------------------------------- guitars
def guitars():
    """Clean electric/acoustic strumming: G - Cadd9 - Dsus4 - G."""
    bpm = 100; beat = 60 / bpm
    total = 4.8
    tr = np.zeros(int(SR * total))
    chords = [
        ['G2', 'B2', 'D3', 'G3', 'D4', 'G4'],
        ['C3', 'E3', 'G3', 'D4', 'G4'],
        ['D3', 'A3', 'D4', 'G4', 'D5'],
        ['G2', 'B2', 'D3', 'G3', 'D4', 'G4'],
    ]
    pattern = [(0, True), (1, True), (1.5, False), (2.5, False), (3, True)]  # D D U U D
    for c, ch in enumerate(chords[:3]):
        for b, down in pattern:
            t = (c * 4 + b) * beat * 0.5  # each chord gets 2 beats; the pattern is in eighths
            strum(tr, 0.05 + t, ch, 1.6, down, bright=0.6 if down else 0.75, gain=1.0 if down else 0.6)
    strum(tr, 0.05 + 3 * 4 * beat * 0.5, chords[3], 3.0, True, gap=0.03, bright=0.55, decay=0.998)
    body = tr + 0.35 * bp(tr, 90, 400)  # a little wooden body resonance
    return fade(norm(lp(body, 7000)))


# ---------------------------------------------------------------- basses
def basses():
    """Fingerstyle groove in E."""
    bpm = 104; e = 60 / bpm / 2  # eighth note
    line = ['E1', 'E1', 'G1', 'A1', 'B1', 'A1', 'G1', 'E1',
            'A1', 'A1', 'C2', 'D2', 'E2', 'D2', 'B1', 'G1']
    tr = np.zeros(int(SR * 5.2))
    for i, n in enumerate(line):
        dur = e * (1.6 if i % 2 == 0 else 0.9)
        s = pluck(note(n), dur + 0.15, bright=0.25, decay=0.998)
        s[int(dur * SR):] *= np.linspace(1, 0, len(s) - int(dur * SR))  # fret hand releases
        place(tr, s, 0.05 + i * e, 1.0 if i % 4 == 0 else 0.8)
    place(tr, pluck(note('E1'), 1.6, 0.3, 0.999), 0.05 + 16 * e)
    sub = lp(tr, 900, 4)
    growl = np.tanh(3 * sub) * 0.4
    return fade(norm(sub + growl))


# ---------------------------------------------------------------- keys
def piano_note(freq, dur, vel=1.0):
    t = np.arange(int(SR * dur)) / SR
    B = 0.0004  # string inharmonicity
    x = np.zeros_like(t)
    for k in range(1, 14):
        fk = k * freq * np.sqrt(1 + B * k * k)
        if fk > 12000:
            break
        amp = (1 / k ** 1.1) * (vel ** (0.5 + k * 0.08))
        dec = 1.2 + 0.25 * k + freq / 400
        x += amp * np.sin(2 * np.pi * fk * t + rng.uniform(0, 6.28)) * np.exp(-dec * t)
    x += 0.15 * np.sin(2 * np.pi * freq * 1.002 * t) * np.exp(-1.0 * t)  # detuned unison string
    hammer = lp(rng.normal(0, 1, len(t)), 2500) * np.exp(-t * 120) * 0.2 * vel
    atk = np.minimum(1, t / 0.003)
    return (x + hammer) * atk


def keys():
    """Arpeggiated Cmaj7 -> Am9 -> Fmaj7 -> G, then a full chord."""
    tr = np.zeros(int(SR * 5.0))
    step = 0.16
    arps = [['C3', 'G3', 'C4', 'E4', 'B4', 'E4'], ['A2', 'E3', 'B3', 'C4', 'G4', 'C4'],
            ['F2', 'C3', 'A3', 'E4', 'A4', 'E4']]
    t = 0.05
    for arp in arps:
        for n in arp:
            place(tr, piano_note(note(n), 2.2, 0.7 + 0.2 * rng.random()), t, 0.8)
            t += step
    for n in ['G2', 'D3', 'G3', 'B3', 'D4', 'G4']:
        place(tr, piano_note(note(n), 2.0, 0.9), t + rng.uniform(0, 0.01), 0.6)
    return fade(norm(tr), fout=0.6)


# ---------------------------------------------------------------- drums
def kick():
    t = np.arange(int(SR * 0.5)) / SR
    f = 50 + 110 * np.exp(-t * 35)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 12)
    click = hp(rng.normal(0, 1, len(t)), 2000) * np.exp(-t * 300) * 0.3
    return np.tanh(1.5 * (body + click))


def snare():
    t = np.arange(int(SR * 0.35)) / SR
    tone = (np.sin(2 * np.pi * 185 * t) + 0.5 * np.sin(2 * np.pi * 330 * t)) * np.exp(-t * 25)
    wires = bp(rng.normal(0, 1, len(t)), 1500, 9000) * np.exp(-t * 14)
    return 0.6 * tone + 0.9 * wires


def hat(open_=False):
    t = np.arange(int(SR * (0.4 if open_ else 0.08))) / SR
    metal = sum(np.sign(np.sin(2 * np.pi * f * t)) for f in (205, 304, 369, 522, 540, 800))
    x = hp(metal + rng.normal(0, 2, len(t)), 7000, 4)
    return x * np.exp(-t * (8 if open_ else 60)) * 0.22


def crash():
    t = np.arange(int(SR * 2.5)) / SR
    return hp(rng.normal(0, 1, len(t)), 4000, 2) * np.exp(-t * 1.8) * 0.35


def drums():
    """Two bars of a rock groove with a tom-less fill on the snare, ending on a crash."""
    bpm = 108; s16 = 60 / bpm / 4
    tr = np.zeros(int(SR * 5.0))
    K = [0, 6, 8, 10]          # per bar, in 16ths
    S = [4, 12]
    t0 = 0.05
    for bar in range(2):
        base = t0 + bar * 16 * s16
        for i in range(0, 16, 2):
            place(tr, hat(open_=(bar == 0 and i == 14)), base + i * s16, 1.0 if i % 4 == 0 else 0.7)
        for k in K:
            place(tr, kick(), base + k * s16, 1.0)
        for s in S:
            if bar == 1 and s == 12:
                continue
            place(tr, snare(), base + s * s16)
    fill = t0 + 16 * s16 + 12 * s16
    for i, g in enumerate([0.55, 0.65, 0.8, 1.0]):
        place(tr, snare(), fill + i * s16, g)
    end = t0 + 32 * s16
    place(tr, kick(), end); place(tr, crash(), end)
    return fade(norm(np.tanh(1.2 * tr)), fout=0.8)


# ---------------------------------------------------------------- amps / pedals
def cab(x):
    """1x12 speaker cabinet: cut lows and fizz, small mid bump."""
    y = hp(x, 90, 2)
    y = lp(y, 4500, 4)
    return y + 0.4 * bp(y, 700, 1600)


def riff_dry(notes, step, sustain_last=1.8):
    tr = np.zeros(int(SR * 5.0))
    t = 0.05
    for i, (n, beats) in enumerate(notes):
        dur = step * beats
        last = i == len(notes) - 1
        for interval in (0, 7, 12):  # power chord: root, fifth, octave
            f = note(n) * 2 ** (interval / 12)
            s = pluck(f, (sustain_last if last else dur) + 0.05, 0.7, 0.9985)
            if not last:  # palm-mute-ish release
                cut = int(dur * 0.9 * SR)
                s[cut:] *= np.linspace(1, 0, len(s) - cut)
            place(tr, s, t + interval * 0.002)
        t += dur
    return tr


def amps():
    """Crunchy tube-amp rhythm riff (A5 - C5 - D5 ...)."""
    step = 60 / 120 / 2
    riff = [('A2', 1), ('A2', 1), ('C3', 2), ('A2', 1), ('A2', 1), ('D3', 2),
            ('A2', 1), ('A2', 1), ('C3', 1), ('A#2', 1), ('A2', 2)]
    x = riff_dry(riff, step)
    x = hp(x, 120)
    driven = np.tanh(6 * x / np.max(np.abs(x)))          # warm overdrive
    driven = 0.85 * driven + 0.15 * np.tanh(2 * driven)
    room = np.zeros_like(driven)
    for d, g in ((0.031, 0.25), (0.057, 0.18), (0.089, 0.12)):  # small room reflections
        k = int(d * SR); room[k:] += g * driven[:-k]
    return fade(norm(cab(driven + room)))


def pedals():
    """Fuzz/distortion pedal: single-note lead line, hard-clipped with a long sustain."""
    step = 60 / 96 / 2
    lead = [('E3', 1), ('G3', 1), ('A3', 2), ('G3', 1), ('A3', 1), ('C4', 1), ('B3', 1), ('A3', 4)]
    tr = np.zeros(int(SR * 5.0)); t = 0.05
    for i, (n, b) in enumerate(lead):
        dur = step * b
        last = i == len(lead) - 1
        s = pluck(note(n), (2.4 if last else dur + 0.05), 0.8, 0.9993)
        if last:  # finger vibrato on the final note
            tt = np.arange(len(s)) / SR
            idx = np.clip(np.arange(len(s)) + 18 * np.sin(2 * np.pi * 5.5 * tt) * np.minimum(1, tt / 0.6), 0, len(s) - 1)
            s = np.interp(idx, np.arange(len(s)), s)
        place(tr, s, t); t += dur
    x = hp(tr, 150)
    x = x / np.max(np.abs(x))
    fuzz = np.clip(25 * x, -1, 1)                      # transistor fuzz: hard clipping
    fuzz = lp(fuzz, 3500, 2) + 0.3 * bp(fuzz, 500, 1200)
    return fade(norm(cab(fuzz)))


DEMOS = {'guitars': guitars, 'basses': basses, 'keys': keys,
         'drums': drums, 'amps': amps, 'accessories': pedals}

if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for slug, fn in DEMOS.items():
        x = fn()
        wavfile.write(os.path.join(out, f'{slug}.wav'), SR, (x * 32767).astype(np.int16))
        print(slug, round(len(x) / SR, 2), 's')
