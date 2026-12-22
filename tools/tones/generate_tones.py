"""Generates the Alarm's built-in tones (original sounds, no licence needed).

Each tone is a short phrase that loops cleanly: soft bell-like notes made from a few partials with a slow
decay, then a pause. Output: engine/disturb/src/main/res/raw/tone_*.m4a (AAC: plays on every supported Android version) (needs numpy and ffmpeg).
Run: python3 tools/tones/generate_tones.py
"""
import pathlib
import subprocess
import tempfile
import wave

import numpy as np

RATE = 32000
ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "engine/disturb/src/main/res/raw"


def bell(freq: float, seconds: float, partials=((1, 1.0), (2.0, 0.35), (3.01, 0.12), (4.2, 0.05)), decay=2.6):
    """A soft struck note: a few partials, quick attack, exponential decay (higher partials fade faster)."""
    t = np.arange(int(RATE * seconds)) / RATE
    attack = np.minimum(1, t / 0.012)
    note = sum(a * np.sin(2 * np.pi * freq * m * t) * np.exp(-t * decay * (0.6 + 0.4 * m)) for m, a in partials)
    return note * attack


def place(track: np.ndarray, sound: np.ndarray, at: float, gain: float = 1.0) -> None:
    start = int(at * RATE)
    end = min(len(track), start + len(sound))
    track[start:end] += sound[: end - start] * gain


def dawn() -> np.ndarray:
    """A rising pentatonic phrase, like light coming up."""
    track = np.zeros(int(RATE * 6.0))
    notes = [392.0, 440.0, 523.25, 587.33, 659.25]  # G A C D E
    for i, f in enumerate(notes):
        place(track, bell(f, 2.4), i * 0.42, 0.55 + 0.08 * i)
    place(track, bell(783.99, 3.0, decay=1.8), 2.3, 0.6)
    return track


def bell_tone() -> np.ndarray:
    """One warm, low bell twice, with room to breathe."""
    warm = ((1, 1.0), (2.0, 0.5), (2.76, 0.25), (5.4, 0.08))
    track = np.zeros(int(RATE * 5.0))
    place(track, bell(293.66, 4.0, warm, decay=1.2), 0.0, 0.9)
    place(track, bell(293.66, 2.6, warm, decay=1.2), 2.2, 0.6)
    return track


def chime() -> np.ndarray:
    """Two light chimes answering each other."""
    track = np.zeros(int(RATE * 4.0))
    for at, f in [(0.0, 880.0), (0.28, 1174.66), (1.4, 987.77), (1.68, 1318.51)]:
        place(track, bell(f, 2.0, decay=3.2), at, 0.5)
    return track


def write(name: str, samples: np.ndarray) -> None:
    samples = samples / np.max(np.abs(samples)) * 0.85
    fade = int(0.05 * RATE)
    samples[-fade:] *= np.linspace(1, 0, fade)
    pcm = (samples * 32767).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = pathlib.Path(tmp) / f"{name}.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm.tobytes())
        out = OUT / f"{name}.m4a"
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "aac", "-b:a", "64k", str(out)],
            check=True,
        )
        print(f"{out.relative_to(ROOT)}  {out.stat().st_size // 1024} KB")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    write("tone_dawn", dawn())
    write("tone_bell", bell_tone())
    write("tone_chime", chime())
