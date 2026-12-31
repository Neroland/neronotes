#!/usr/bin/env python3
"""Synthesise the NeroNotes voices: every .ogg under assets/neronotes/sounds, sounds.json and the sample lists in
voices/default.json. Everything is computed here; no recording and nobody else's sound goes in.

Each voice has a few samples, each with a known root note (MIDI: 60 = middle C, A4 = 440 Hz). The game plays a note from
the sample with the nearest root and shifts it by less than an octave, so all voices are in tune with each other over
their whole band.

    python3 tools/gen_sounds.py            write everything (needs numpy and oggenc from vorbis-tools)
    python3 tools/gen_sounds.py --check    fail when a file is missing, stale in the JSON, or out of tune (needs oggdec)
    python3 tools/gen_sounds.py --json     write only the JSON
"""
import io
import json
import subprocess
import sys
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common/src/main/resources/assets/neronotes"
RATE = 44100

# voice: (family, lowest pitch, highest pitch, roots)
VOICES = {
    "void_bass": ("deep_bass", 24, 48, (30, 42)),
    "grav_pad": ("sub_pad", 36, 72, (42, 54, 66)),
    "reactor_drone": ("low_drone", 24, 60, (30, 42, 54)),
    "pulse_lead": ("high_lead", 60, 96, (66, 78, 90)),
    "crystal_pluck": ("glassy_pluck", 66, 102, (72, 84, 96)),
    "plasma_kick": ("percussion", 24, 60, (36, 47, 56)),  # a kit: kick, snare, hat
    "nebula_texture": ("synth_texture", 48, 90, (54, 66, 78)),
}
# Extra sounds that are not a voice: name -> subtitle key part.
EXTRAS = ("crowd.cheer", "crowd.clap", "stage.count")


def hz(note):
    return 440.0 * 2 ** ((note - 69) / 12)


def synth(name, root):
    import numpy as np
    rng = np.random.default_rng(sum(name.encode()) * 1000 + root)

    def t(seconds):
        return np.arange(int(RATE * seconds)) / RATE

    def additive(x, f, amps, phase=0.0):
        """Harmonics with amplitudes per time or fixed, kept under 16 kHz so no shift can alias badly."""
        out = np.zeros_like(x)
        for i, a in enumerate(amps, 1):
            if f * i < 16000:
                out += a * np.sin(2 * np.pi * f * i * x + phase * i)
        return out

    def env(x, attack, decay, release=0.05):
        e = np.minimum(x / attack, 1.0) * np.exp(-x / decay)
        return e * np.minimum((x[-1] - x) / release, 1.0)

    def noise(n, low, high):
        spec = np.fft.rfft(rng.standard_normal(n))
        fr = np.fft.rfftfreq(n, 1 / RATE)
        spec *= 1 / (1 + (low / np.maximum(fr, 1)) ** 4) / (1 + (fr / high) ** 4)
        y = np.fft.irfft(spec, n)
        return y / np.abs(y).max()

    f = hz(root)
    if name == "void_bass":
        x = t(1.3)
        n = min(24, int(16000 / f))
        y = np.zeros_like(x)
        cutoff = 5 * f + 1500 * np.exp(-x / 0.09)
        for i in range(1, n + 1):
            y += np.sin(2 * np.pi * f * i * x) / i / (1 + (f * i / cutoff) ** 3)
        y = np.tanh(1.6 * y) * env(x, 0.004, 0.5)
    elif name == "grav_pad":
        x = t(2.6)
        y = sum(additive(x, f * d, [1 / i ** 1.7 for i in range(1, 10)], p)
                for d, p in ((1.0, 0.0), (1.0023, 1.1), (0.9977, 2.3)))
        y *= np.minimum(x / 0.07, 1) * np.minimum((x[-1] - x) / 1.4, 1) * (1 + 0.12 * np.sin(2 * np.pi * 1.6 * x))
    elif name == "reactor_drone":
        x = t(1.9)
        y = np.zeros_like(x)
        swell = np.minimum(x / 0.09, 1) * (0.55 + 0.45 * np.exp(-x / 0.4))
        for i in range(1, min(22, int(14000 / f))):
            y += np.sin(2 * np.pi * f * i * x + 0.4 * i) * swell ** (0.5 + i * 0.22) / i ** 0.9
        y = np.tanh(0.9 * y) * np.minimum(x / 0.02, 1) * np.exp(-x / 1.4) * np.minimum((x[-1] - x) / 0.7, 1)
    elif name == "pulse_lead":
        x = t(1.0)
        amps = [np.sin(np.pi * i * 0.25) / i / (1 + (i / 9) ** 2) for i in range(1, 40)]
        y = (additive(x, f, amps) + 0.55 * additive(x, f * 1.002, amps, 0.7)) * env(x, 0.004, 0.42)
    elif name == "crystal_pluck":
        x = t(1.7)
        y = np.sin(2 * np.pi * f * x + 1.4 * np.exp(-x / 0.12) * np.sin(2 * np.pi * f * 3.5 * x))
        y += 0.35 * np.sin(2 * np.pi * f * 2 * x) * np.exp(-x / 0.25)
        if f * 4.2 < 16000:
            y += 0.18 * np.sin(2 * np.pi * f * 4.2 * x) * np.exp(-x / 0.08)
        y *= env(x, 0.002, 0.45)
    elif name == "nebula_texture":
        x = t(2.0)
        index = 2.2 * np.exp(-x / 0.6) + 0.5
        y = np.sin(2 * np.pi * f * x + index * np.sin(2 * np.pi * f * 2.0 * x + 0.6 * np.sin(2 * np.pi * 5 * x)))
        y += 0.5 * np.sin(2 * np.pi * f * 1.003 * x + 0.8 * np.sin(2 * np.pi * f * 3 * x))
        y += 0.05 * noise(len(x), 2500, 9000) * np.exp(-x / 0.3)
        y *= np.minimum(x / 0.03, 1) * np.exp(-x / 0.9) * np.minimum((x[-1] - x) / 0.8, 1)
    elif name == "plasma_kick" and root == 36:
        x = t(0.45)
        sweep = 52 + 190 * np.exp(-x / 0.028)
        y = np.sin(2 * np.pi * np.cumsum(sweep) / RATE) * env(x, 0.001, 0.14)
        y += 0.25 * noise(len(x), 1500, 7000) * np.exp(-x / 0.004)
        y = np.tanh(1.8 * y)
    elif name == "plasma_kick" and root == 47:
        x = t(0.4)
        body = np.sin(2 * np.pi * np.cumsum(185 + 90 * np.exp(-x / 0.02)) / RATE) * np.exp(-x / 0.07)
        y = np.tanh(1.4 * (0.8 * body + 0.9 * noise(len(x), 1200, 9000) * np.exp(-x / 0.09)))
        y *= env(x, 0.001, 1.0)
    elif name == "plasma_kick":
        x = t(0.16)
        metal = sum(np.sign(np.sin(2 * np.pi * h * x)) for h in (3170, 4210, 5390, 6840, 8230)) / 5
        y = (0.35 * metal + noise(len(x), 6500, 15000)) * env(x, 0.001, 0.032, 0.02)
    elif name == "stage.count":
        x = t(0.09)
        y = np.sin(2 * np.pi * 1760 * x) * env(x, 0.001, 0.02)
    elif name == "crowd.clap":
        x = t(1.6)
        y = np.zeros_like(x)
        hit = noise(1400, 900, 5000) * np.exp(-np.arange(1400) / 260)
        for _ in range(60):
            at = int(rng.integers(0, len(x) - 1400) * 0.92)
            y[at:at + 1400] += hit * rng.uniform(0.3, 1.0)
        y *= np.minimum(x / 0.1, 1) * np.minimum((x[-1] - x) / 0.7, 1)
    elif name == "crowd.cheer":
        x = t(2.2)
        y = np.zeros_like(x)
        for _ in range(26):
            base = rng.uniform(170, 420)
            glide = base * (1 + 0.18 * np.sin(np.pi * np.minimum(x / rng.uniform(0.9, 2.0), 1)))
            ph = 2 * np.pi * np.cumsum(glide * (1 + 0.01 * np.sin(2 * np.pi * rng.uniform(4, 7) * x))) / RATE
            for i in range(1, 14):  # an open "aah": formants near 800, 1200 and 2600 Hz
                h = base * i
                a = sum(g / (1 + ((h - c) / w) ** 2) for c, w, g in ((800, 130, 1), (1200, 160, .6), (2600, 300, .25)))
                y += a * np.sin(i * ph + rng.uniform(0, 6))
        y = y / np.abs(y).max() + 0.12 * noise(len(x), 700, 4000)
        y *= np.minimum(x / 0.2, 1) * np.minimum((x[-1] - x) / 1.0, 1)
    else:
        raise SystemExit("no synth for " + name)
    y = y - y.mean()
    # Equal loudness: the loudest 200 ms of every sample at the same RMS, peaks under full scale.
    win = min(len(y), RATE // 5)
    power = np.convolve(y ** 2, np.ones(win) / win, "valid").max() ** 0.5
    target = {"crowd.cheer": 0.10, "crowd.clap": 0.08, "stage.count": 0.12}.get(name, 0.17)
    y = y * target / power
    peak = np.abs(y).max()
    if peak > 0.9:
        y *= 0.9 / peak
    return y


def file_of(name, root=None):
    if root is None:
        return ASSETS / "sounds" / (name.replace(".", "/") + ".ogg")
    return ASSETS / "sounds/voice" / f"{name}_{root}.ogg"


def write(path, y):
    import numpy as np
    raw = io.BytesIO()
    with wave.open(raw, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((np.clip(y, -1, 1) * 32767).astype("<i2").tobytes())
    path.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["oggenc", "-Q", "-q", "3", "--serial", "1", "-o", str(path), "-"], input=raw.getvalue(), check=True)


def sounds_json():
    out = {}
    for name, (_, _, _, roots) in VOICES.items():
        middle = roots[0] if name == "plasma_kick" else roots[len(roots) // 2]
        sub = f"subtitles.neronotes.voice.{name}"
        out[f"voice.{name}"] = {"subtitle": sub, "sounds": [f"neronotes:voice/{name}_{middle}"]}
        for root in roots:
            out[f"voice.{name}.{root}"] = {"subtitle": sub, "sounds": [f"neronotes:voice/{name}_{root}"]}
    for name in EXTRAS:
        out[name] = {"subtitle": f"subtitles.neronotes.{name}", "sounds": ["neronotes:" + name.replace(".", "/")]}
    return out


def voices_json():
    def entry(voice, family, low, high):
        return {"sound_event": f"neronotes:voice.{voice}", "family": family, "min_pitch": low, "max_pitch": high,
                "samples": [{"sound_event": f"neronotes:voice.{voice}.{r}", "root": r} for r in VOICES[voice][3]]}
    out = {f"neronotes:{n}": entry(n, v[0], v[1], v[2]) for n, v in VOICES.items()}
    out["neronotes:fallback"] = entry("pulse_lead", "high_lead", 0, 127)
    return {"format_version": 1, "voices": out}


def dump(data):
    return json.dumps(data, indent=2) + "\n"


def cents_off(path, root):
    """How far the strongest partial near the root (or its octave) is from where it belongs."""
    import numpy as np
    raw = subprocess.run(["oggdec", "-Q", "-R", "-o", "-", str(path)], capture_output=True, check=True).stdout
    y = np.frombuffer(raw, "<i2").astype(float)
    spec = np.abs(np.fft.rfft(y * np.hanning(len(y)), 1 << 20))
    fr = np.fft.rfftfreq(1 << 20, 1 / RATE)
    f = hz(root)
    band = (fr > f * 0.94) & (fr < f * 1.06)
    found = fr[band][spec[band].argmax()]
    return 1200 * np.log2(found / f)


def main(args):
    texts = {ASSETS / "sounds.json": dump(sounds_json()), ASSETS / "voices/default.json": dump(voices_json())}
    files = [(n, r, file_of(n, r)) for n, v in VOICES.items() for r in v[3]] + [(n, None, file_of(n)) for n in EXTRAS]
    if "--check" in args:
        bad = [str(p) for p, text in texts.items() if not p.is_file() or p.read_text() != text]
        for name, root, path in files:
            if not path.is_file():
                bad.append(f"{path} is missing")
            elif root is not None and name != "plasma_kick" and abs(cents_off(path, root)) > 6:
                bad.append(f"{path} is {cents_off(path, root):.1f} cents off")
        extra = set((ASSETS / "sounds").rglob("*.ogg")) - {p for _, _, p in files}
        bad += [f"{p} is not generated here" for p in extra]
        print("\n".join(bad) or f"{len(files)} sounds in tune and up to date")
        return 1 if bad else 0
    for path, text in texts.items():
        path.write_text(text)
    if "--json" not in args:
        for name, root, path in files:
            write(path, synth(name, root or 0))
        print(f"{len(files)} sounds, {sum(p.stat().st_size for _, _, p in files) // 1024} KiB")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
