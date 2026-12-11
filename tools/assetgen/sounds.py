"""Synthesizes the mod's sounds (original, procedurally generated) as mono OGG Vorbis."""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

SR = 44100
OUT = sys.argv[1]
rng = np.random.default_rng(7)


def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR)
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc = (1 - a) * v + a * acc
        y[i] = acc
    return y


def bandpass(x, lo, hi):
    return lowpass(x, hi) - lowpass(x, lo)


def write_ogg(name, signal):
    signal = signal / (np.max(np.abs(signal)) + 1e-9) * 0.89
    pcm = (signal * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
        path = tmp.name
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    out = os.path.join(OUT, name + '.ogg')
    os.makedirs(OUT, exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', out], check=True)
    os.remove(path)
    print('wrote', out)


def envelope(n, attack, release, total):
    t = np.arange(n) / SR
    env = np.ones(n)
    env = np.minimum(env, t / attack)
    env = np.minimum(env, np.clip((total - t) / release, 0, 1))
    return env


def whistle():
    """Three-chime steam whistle: an F# minor chord with a breathy, slightly scooped start."""
    dur = 1.9
    n = int(SR * dur)
    t = np.arange(n) / SR
    scoop = 1.0 - 0.045 * np.exp(-t / 0.09)          # pitch rises into tune as the valve opens
    vibrato = 1.0 + 0.0025 * np.sin(2 * np.pi * 5.2 * t)
    sig = np.zeros(n)
    for f, amp in ((369.99, 1.0), (440.0, 0.85), (554.37, 0.7)):
        phase = 2 * np.pi * np.cumsum(f * scoop * vibrato) / SR
        # a few harmonics give the reedy, hollow whistle timbre
        sig += amp * (np.sin(phase) + 0.35 * np.sin(2 * phase) + 0.18 * np.sin(3 * phase) + 0.08 * np.sin(5 * phase))
    breath = bandpass(rng.standard_normal(n), 900, 4200) * 1.6
    sig = sig + breath * (0.35 + 0.65 * np.exp(-t / 0.15))
    env = envelope(n, 0.06, 0.45, dur)
    return sig * env


def chuff(seed):
    """One exhaust beat: a puff of filtered noise over a low thump."""
    local = np.random.default_rng(seed)
    dur = 0.32
    n = int(SR * dur)
    t = np.arange(n) / SR
    noise = local.standard_normal(n)
    puff = lowpass(noise, 1400 + 300 * seed) - 0.6 * lowpass(noise, 180)
    puff *= np.exp(-t / 0.07) * np.minimum(1, t / 0.004)
    thump = np.sin(2 * np.pi * (70 + 8 * seed) * t) * np.exp(-t / 0.05) * 0.9
    hiss = bandpass(noise, 2500, 7000) * np.exp(-t / 0.12) * 0.25
    return puff * 2.2 + thump + hiss


def bell():
    """Crossing bell strike: bright, inharmonic partials that ring and fade."""
    dur = 0.9
    n = int(SR * dur)
    t = np.arange(n) / SR
    f0 = 1180.0
    sig = np.zeros(n)
    for ratio, amp, decay in ((1.0, 1.0, 0.45), (2.32, 0.55, 0.25), (3.94, 0.35, 0.16), (5.41, 0.22, 0.1), (0.5, 0.25, 0.6)):
        sig += amp * np.sin(2 * np.pi * f0 * ratio * t) * np.exp(-t / decay)
    click = rng.standard_normal(n) * np.exp(-t / 0.004) * 0.6
    return (sig + click) * np.minimum(1, t / 0.0015)


def chime():
    """Station 'ding-dong': two soft vibraphone-like notes, high then low."""
    note_len = 0.75
    total = int(SR * (note_len + 1.1))
    sig = np.zeros(total)
    for start, f0 in ((0.0, 659.26), (note_len, 523.25)):
        n = total - int(SR * start)
        t = np.arange(n) / SR
        tone = (np.sin(2 * np.pi * f0 * t) + 0.3 * np.sin(2 * np.pi * f0 * 4 * t) * np.exp(-t / 0.15)
                + 0.15 * np.sin(2 * np.pi * f0 * 2 * t)) * np.exp(-t / 0.55) * np.minimum(1, t / 0.003)
        sig[int(SR * start):] += tone
    return sig


def diesel_horn():
    """Two-tone air horn: a bright, slightly detuned minor third, square-ish reeds, quick attack."""
    dur = 1.5
    n = int(SR * dur)
    t = np.arange(n) / SR
    sig = np.zeros(n)
    for f, amp in ((311.13, 1.0), (369.99, 0.9)):
        for detune in (0.997, 1.0, 1.003):
            phase = 2 * np.pi * f * detune * t
            # odd harmonics: the brassy buzz of a horn reed
            sig += amp * sum(np.sin(k * phase) / k for k in (1, 3, 5, 7, 9))
    sig = lowpass(sig, 3200)
    env = envelope(n, 0.03, 0.25, dur)
    return sig * env


def diesel_engine():
    """One second of a diesel ticking over: low firing pulses with a rough exhaust note."""
    dur = 1.0
    n = int(SR * dur)
    t = np.arange(n) / SR
    firing = 26.0
    pulse = np.maximum(0, np.sin(2 * np.pi * firing * t)) ** 6
    body = np.sin(2 * np.pi * 52 * t) * 0.5 + np.sin(2 * np.pi * 104 * t) * 0.25
    noise = lowpass(rng.standard_normal(n), 600)
    sig = pulse * (body + noise * 0.8) + 0.15 * body
    env = envelope(n, 0.05, 0.1, dur)
    return lowpass(sig, 1500) * env


def electric_hum():
    """One second of traction-motor hum: mains-like 100 Hz with harmonics and a faint rising whine."""
    dur = 1.0
    n = int(SR * dur)
    t = np.arange(n) / SR
    sig = np.sin(2 * np.pi * 100 * t) + 0.5 * np.sin(2 * np.pi * 200 * t) + 0.3 * np.sin(2 * np.pi * 300 * t)
    whine = 0.25 * np.sin(2 * np.pi * np.cumsum(np.full(n, 780.0) + 60 * t) / SR)
    hiss = bandpass(rng.standard_normal(n), 2000, 6000) * 0.08
    env = envelope(n, 0.08, 0.12, dur)
    return (sig + whine + hiss) * env


if __name__ == '__main__':
    write_ogg('locomotive_whistle', whistle())
    for i in (1, 2, 3):
        write_ogg(f'locomotive_chuff_{i}', chuff(i))
    write_ogg('crossing_bell', bell())
    write_ogg('station_chime', chime())
    write_ogg('diesel_horn', diesel_horn())
    write_ogg('diesel_engine', diesel_engine())
    write_ogg('electric_hum', electric_hum())
