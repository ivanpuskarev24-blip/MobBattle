#!/usr/bin/env python3
"""Synthesises the original instrumental rap loops (no vocals, no samples, no third-party material).

8 styles x 5 levels = 40 four-bar loops at the level's base tempo -> OGG Vorbis (mono, 22.05 kHz).
Usage: python3 tools/gen_rap_loops.py <output_dir>
Base tempo must match ru.mobbattle.game.mode.RapGroove (BASE_BPM + STYLE_SHIFT).
"""
import os, subprocess, sys, tempfile, wave
import numpy as np
from scipy.signal import lfilter

SR = 22050
LEVEL_BPM = [80, 84, 88, 92, 96]
STYLES = {  # style -> tempo shift (must equal RapGroove.STYLE_SHIFT)
    "boombap": 0, "trap": -4, "spooky": -6, "playful": 4,
    "heavy": -2, "aquatic": -4, "desert": 0, "chill": 2,
}
NOTE = lambda n: 440.0 * 2 ** ((n - 69) / 12)
MINOR = [0, 3, 5, 7, 10]; MAJOR = [0, 2, 4, 7, 9]; PHRYG = [0, 1, 4, 5, 7, 8, 10]; HARM = [0, 2, 3, 6, 7, 8, 11]

def lp(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR)
    return lfilter([1 - a], [1, -a], x)

def hp(x, cutoff):
    return x - lp(x, cutoff)

def env(n, decay):
    return np.exp(-np.arange(n) / (decay * SR))

def kick(n=int(0.28 * SR), deep=1.0):
    t = np.arange(n) / SR
    f = 45 + 110 * np.exp(-t * 28)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(n, 0.11 * deep) * 0.95

def snare(rng, n=int(0.22 * SR)):
    noise = hp(rng.standard_normal(n), 1500) * env(n, 0.07)
    tone = np.sin(2 * np.pi * 190 * np.arange(n) / SR) * env(n, 0.05)
    return (noise * 0.6 + tone * 0.5) * 0.8

def clap(rng):
    n = int(0.2 * SR); x = np.zeros(n)
    for off in (0, 0.012, 0.025):
        s = int(off * SR); m = n - s
        x[s:] += hp(rng.standard_normal(m), 1200) * env(m, 0.05)
    return x * 0.5

def hat(rng, open_=False):
    n = int((0.18 if open_ else 0.05) * SR)
    return hp(rng.standard_normal(n), 6000) * env(n, 0.08 if open_ else 0.015) * 0.35

def tone(freq, dur, kind="sine", decay=0.25, vib=0.0):
    n = int(dur * SR); t = np.arange(n) / SR
    ph = 2 * np.pi * freq * t + (vib * np.sin(2 * np.pi * 5 * t) if vib else 0)
    if kind == "sine":
        x = np.sin(ph)
    elif kind == "tri":
        x = 2 / np.pi * np.arcsin(np.sin(ph))
    elif kind == "saw":
        x = lp(2 * ((freq * t) % 1) - 1, 1800)
    else:  # bell
        x = np.sin(ph) + 0.5 * np.sin(2.76 * ph) * env(n, decay * 0.5)
    return x * env(n, decay) * np.minimum(1, t * 400)

def place(buf, snd, pos, gain=1.0):
    pos = int(pos)
    if pos >= len(buf): return
    end = min(len(buf), pos + len(snd))
    buf[pos:end] += snd[: end - pos] * gain

def build(style, level, seed):
    rng = np.random.default_rng(seed)
    bpm = LEVEL_BPM[level - 1] + STYLES[style]
    step = 60.0 / bpm / 4 * SR            # sixteenth in samples
    bars = 4; total = int(step * 16 * bars)
    out = np.zeros(total)
    dens = level                           # more notes at higher levels
    root = {"boombap": 45, "trap": 41, "spooky": 40, "playful": 48, "heavy": 38,
            "aquatic": 43, "desert": 45, "chill": 46}[style]
    scale = {"boombap": MINOR, "trap": MINOR, "spooky": HARM, "playful": MAJOR,
             "heavy": PHRYG, "aquatic": MAJOR, "desert": HARM, "chill": MAJOR}[style]
    swing = 0.18 if style in ("boombap", "chill") else 0.0
    prog = [0, 3, 2, 4] if style not in ("spooky", "heavy") else [0, 1, 0, 5]
    for bar in range(bars):
        for s in range(16):
            pos = (bar * 16 + s) * step + (step * swing if s % 2 else 0)
            # drums
            kicks = {"boombap": [0, 7, 10], "trap": [0, 6, 11], "spooky": [0, 10], "playful": [0, 4, 8, 12],
                     "heavy": [0, 3, 8, 11], "aquatic": [0, 8], "desert": [0, 6, 10], "chill": [0, 9]}[style]
            if s in kicks or (dens >= 4 and s == 14 and bar % 2): place(out, kick(deep=1.4 if style in ("trap", "heavy") else 1), pos, 0.9)
            if s in (4, 12): place(out, clap(rng) if style in ("trap", "playful") else snare(rng), pos, 0.8)
            if style == "trap":
                if s % 2 == 0 or (dens >= 3 and s % 4 == 3): place(out, hat(rng), pos, 0.5)
                if dens >= 4 and bar % 2 and s in (13, 14, 15): place(out, hat(rng), pos, 0.45)
            elif style in ("aquatic", "chill"):
                if s % 4 == 2: place(out, hat(rng), pos, 0.45)
            else:
                if s % 2 == 0 or dens >= 3: place(out, hat(rng, open_=(s == 14 and dens >= 2)), pos, 0.45)
            # bass: root of the bar's chord on the kick grid + passing notes at higher levels
            chord = scale[prog[bar] % len(scale)]
            if s in kicks or (dens >= 3 and s in (3, 14)):
                note = root + chord + (12 if (dens >= 5 and s == 14) else 0)
                place(out, tone(NOTE(note), step * 3 / SR, "sine", 0.28) * 0.55
                      + tone(NOTE(note + 12), step * 3 / SR, "tri", 0.15) * 0.12, pos, 0.8)
        # pad / harmony per bar
        for i, deg in enumerate((0, 2, 4)):
            nn = root + 24 + scale[(prog[bar] + deg) % len(scale)]
            kind = "bell" if style in ("playful", "aquatic") else ("saw" if style in ("heavy", "trap") else "tri")
            place(out, tone(NOTE(nn), 60.0 / bpm * 4, kind, 1.6, vib=0.6 if style in ("spooky", "desert") else 0) * 0.12, bar * 16 * step)
        # lead pluck motif
        motif = {"boombap": [0, 2, 4, 2], "trap": [4, 3, 2, 0], "spooky": [0, 1, 3, 1], "playful": [0, 2, 4, 5],
                 "heavy": [0, 0, 2, 1], "aquatic": [4, 5, 4, 2], "desert": [0, 1, 4, 1], "chill": [2, 4, 5, 4]}[style]
        for k, m in enumerate(motif[: 2 + (dens >= 3) + (dens >= 5)]):
            p = (bar * 16 + (2 + k * 4 + (1 if style == "chill" else 0))) * step
            nn = root + 24 + scale[(m + prog[bar]) % len(scale)]
            place(out, tone(NOTE(nn), 0.35, "bell" if style != "heavy" else "saw", 0.22) * 0.22, p)
    out = lp(out, 7000)
    out /= max(1e-6, np.abs(out).max()) * 1.08
    # short fade-in/out at the seam so the loop never clicks
    f = int(0.004 * SR); out[:f] *= np.linspace(0, 1, f); out[-f:] *= np.linspace(1, 0, f)
    return out, bpm

def main(dest):
    os.makedirs(dest, exist_ok=True)
    for si, style in enumerate(sorted(STYLES)):
        for level in range(1, 6):
            x, bpm = build(style, level, seed=1000 * si + level)
            with tempfile.TemporaryDirectory() as td:
                wav = os.path.join(td, "t.wav")
                with wave.open(wav, "wb") as w:
                    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
                    w.writeframes((x * 32000).astype("<i2").tobytes())
                out = os.path.join(dest, f"{style}_{level}.ogg")
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "2", out], check=True)
            print(style, level, bpm, os.path.getsize(out))

if __name__ == "__main__":
    main(sys.argv[1])
