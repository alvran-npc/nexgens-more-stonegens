#!/usr/bin/env python3
"""Synthesises the overheat and cooling sounds and encodes them to .ogg (needs numpy + ffmpeg)."""
import subprocess, wave
from pathlib import Path
import numpy as np

OUT = Path(__file__).resolve().parent.parent / "neoforge/src/main/resources/assets/nexgens/sounds"
OUT.mkdir(parents=True, exist_ok=True)
SR = 44100
rng = np.random.default_rng(7)


def lowpass(x, a):
    y = np.empty_like(x); acc = 0.0
    for i, v in enumerate(x):
        acc += a * (v - acc); y[i] = acc
    return y


def highpass(x, a):
    return x - lowpass(x, a)


def fade(x, fin=0.05, fout=0.15):
    n = len(x); fi = int(fin * SR); fo = int(fout * SR)
    x[:fi] *= np.linspace(0, 1, fi); x[-fo:] *= np.linspace(1, 0, fo)
    return x


def save(name, x, peak=0.7):
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    wav = OUT / f"{name}.wav"
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "4",
                    str(OUT / f"{name}.ogg")], check=True)
    wav.unlink()


def work():
    """Electric motor whir with a steady gear tick."""
    t = np.arange(int(2.4 * SR)) / SR
    wobble = 1 + 0.18 * np.sin(2 * np.pi * 6.0 * t)
    motor = sum(a * np.sin(2 * np.pi * f * t + p) for f, a, p in
                ((58, 1.0, 0), (116, 0.55, 1.1), (174, 0.35, 2.0), (232, 0.18, 0.4)))
    motor *= wobble
    whine = 0.12 * np.sin(2 * np.pi * (640 + 25 * np.sin(2 * np.pi * 1.5 * t)) * t)
    ticks = np.zeros_like(t)
    for k in range(int(2.4 * 8)):
        i = int(k / 8 * SR)
        n = int(0.012 * SR)
        click = lowpass(rng.standard_normal(n), 0.35) * np.linspace(1, 0, n) ** 2
        ticks[i:i + n] += click[: len(ticks) - i] * (0.9 if k % 2 == 0 else 0.55)
    x = motor * 0.5 + whine + ticks * 1.2 + lowpass(rng.standard_normal(len(t)), 0.05) * 0.25
    save("generator_work", fade(x, 0.12, 0.35), 0.55)


def overheat():
    """Crackling fire with a low rumble."""
    n = int(1.4 * SR)
    t = np.arange(n) / SR
    x = lowpass(rng.standard_normal(n), 0.03) * 0.7
    pops = np.zeros(n)
    for _ in range(34):
        i = rng.integers(0, n - 2000); m = int(rng.uniform(0.002, 0.012) * SR)
        pops[i:i + m] += highpass(rng.standard_normal(m), 0.2) * np.linspace(1, 0, m) ** 2 * rng.uniform(0.4, 1.2)
    x += pops * 0.9 + highpass(rng.standard_normal(n), 0.4) * 0.05 * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t))
    save("generator_overheat", fade(x, 0.04, 0.3), 0.7)


def cool():
    """Fizzing hiss of hot metal meeting ice."""
    n = int(1.1 * SR)
    t = np.arange(n) / SR
    hiss = highpass(rng.standard_normal(n), 0.25) * np.exp(-t * 3.2)
    for _ in range(9):
        i = rng.integers(0, int(0.6 * SR)); m = int(0.03 * SR)
        f = rng.uniform(500, 1400)
        seg = np.sin(2 * np.pi * f * np.arange(m) / SR) * np.linspace(1, 0, m) ** 2 * 0.25
        hiss[i:i + m] += seg
    save("generator_cool", fade(hiss, 0.01, 0.25), 0.6)


if __name__ == "__main__":
    # generator_work reuses the vanilla beacon hum (see sounds.json); only the other two are synthesised.
    overheat(); cool()
    print("sounds written to", OUT)
