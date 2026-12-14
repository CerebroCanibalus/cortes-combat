"""Sintetiza el zumbido del haz del Colimador: un vacio con ruido alienigena. (o_o)

Reemplaza el ogg anterior (que estaba a -30 dB, casi inaudible) por un loop de 6 s con:
- un drone sub-grave que late lento (el peso del vacio),
- ruido marron filtrado como viento lejano,
- dos voces alienigenas con portamento y modulacion en anillo (lamentos metalicos),
- estatica/ruido de radio en rafagas moduladas (susurros),
- pulsos sub-bajos irregulares.

El loop se cierra con un crossfade circular de 0.35 s. Se corre con
`python tools/gen-colimador-sound.py` desde la raiz del repo. (^_^)
"""
import os
import subprocess
import tempfile

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat", "sounds",
                   "weapons", "colimador_beam.ogg")

SR = 44100
LOOP_SECONDS = 6.0
FADE_SECONDS = 0.35


def envelope(t, center, width):
    return np.exp(-((t - center) / width) ** 2)


def synthesize():
    total = LOOP_SECONDS + FADE_SECONDS
    n = int(total * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(20261214)

    # --- Drone sub-grave con latido lento (el pozo). (o_o)
    drone = (0.55 * np.sin(2 * np.pi * 43.0 * t + 0.6 * np.sin(2 * np.pi * 0.21 * t))
             + 0.35 * np.sin(2 * np.pi * 57.5 * t + 0.4 * np.sin(2 * np.pi * 0.13 * t + 1.0))
             + 0.25 * np.sin(2 * np.pi * 28.5 * t))
    drone *= 0.62 + 0.38 * np.sin(2 * np.pi * 0.5 * t - 1.2)

    # --- Ruido marron filtrado (viento de vacio). (o_o)
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    white = rng.standard_normal(n)
    low = np.fft.irfft(np.fft.rfft(white) * np.exp(-(freqs / 85.0) ** 2), n)
    low /= np.max(np.abs(low)) + 1e-9
    rumble = low * (0.55 + 0.45 * np.sin(2 * np.pi * 0.33 * t + 0.4))

    # --- Voz alienigena 1: portamento lento + anillo (lamento metalico). (o_o)
    pitch = (0.5 * np.sin(2 * np.pi * 0.17 * t)
             + 0.35 * np.sin(2 * np.pi * 0.41 * t + 1.3)
             + 0.2 * np.sin(2 * np.pi * 0.73 * t + 0.2))
    f1 = 640.0 * (1.0 + 0.55 * pitch)
    phase1 = 2 * np.pi * np.cumsum(f1) / SR
    whine = np.sin(phase1 + 1.2 * np.sin(2 * np.pi * 0.9 * t))
    whine *= 0.35 + 0.65 * np.sin(2 * np.pi * 0.29 * t + 2.0) ** 2
    alien = whine * np.sin(2 * np.pi * 83.0 * t + 0.5 * np.sin(2 * np.pi * 0.6 * t))

    # --- Voz alienigena 2: mas aguda y disonante, en oleadas. (o_o)
    f2 = 1180.0 * (1.0 + 0.3 * np.sin(2 * np.pi * 0.23 * t + 0.7)
                   + 0.1 * np.sin(2 * np.pi * 0.9 * t))
    phase2 = 2 * np.pi * np.cumsum(f2) / SR
    voice2 = np.sin(phase2) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.37 * t + 0.5)) ** 2

    # --- Estatica / susurros de radio en rafagas con flutter rapido. (o_o)
    static = np.fft.irfft(
        np.fft.rfft(rng.standard_normal(n))
        * ((freqs > 1400) & (freqs < 4200))
        * np.exp(-((freqs - 2600) / 900.0) ** 2),
        n)
    static /= np.max(np.abs(static)) + 1e-9
    gate = np.clip(np.sin(2 * np.pi * 0.83 * t) * np.sin(2 * np.pi * 0.31 * t + 1.1)
                   - 0.35, 0, 1) * 3.0
    gate = np.clip(gate, 0, 1)
    flutter = 0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 17.0 * t + 2.0 * np.sin(2 * np.pi * 1.3 * t)))
    whispers = static * gate * (0.4 + 0.6 * flutter)

    # --- Pulsos sub-bajos irregulares (algo que golpea desde abajo). (o_o)
    pulse = np.zeros(n)
    for start in (0.15, 1.05, 1.93, 2.71, 3.64, 4.52, 5.37):
        pulse += np.sin(2 * np.pi * 48.0 * (t - start)) * envelope(t, start, 0.085)

    mix = (0.50 * drone + 0.30 * rumble + 0.28 * alien + 0.16 * voice2
           + 0.22 * whispers + 0.35 * pulse)
    mix = np.tanh(mix * 1.8) / np.tanh(1.8)

    # Normalizar a RMS audible (-12 dB) sin pasar el pico de -1.5 dB. (o_o)
    target_rms = 10 ** (-12.0 / 20.0)
    mix *= target_rms / (np.sqrt(np.mean(mix ** 2)) + 1e-9)
    peak = np.max(np.abs(mix))
    ceiling = 10 ** (-1.5 / 20.0)
    if peak > ceiling:
        mix *= ceiling / peak

    # Crossfade circular: el final del buffer empalma con el principio. (o_o)
    fade = int(FADE_SECONDS * SR)
    loop = int(LOOP_SECONDS * SR)
    out = mix[:loop].copy()
    ramp = np.linspace(0.0, 1.0, fade, endpoint=False)
    out[:fade] = mix[:fade] * ramp + mix[loop:loop + fade] * (1.0 - ramp)
    return out


def main():
    samples = synthesize()
    peak = np.max(np.abs(samples))
    rms = np.sqrt(np.mean(samples ** 2))
    print("muestras=%d duracion=%.2fs pico=%.1f dB rms=%.1f dB"
          % (len(samples), len(samples) / SR, 20 * np.log10(peak + 1e-9),
             20 * np.log10(rms + 1e-9)))
    pcm = (np.clip(samples, -1.0, 1.0) * 32767.0).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "colimador_beam.wav")
        import wave
        with wave.open(wav, "wb") as handle:
            handle.setnchannels(1)
            handle.setsampwidth(2)
            handle.setframerate(SR)
            handle.writeframes(pcm.tobytes())
        os.makedirs(os.path.dirname(OUT), exist_ok=True)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav,
                        "-c:a", "libvorbis", "-q:a", "5", "-ar", str(SR), "-ac", "1", OUT],
                       check=True)
    print("generado:", os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
