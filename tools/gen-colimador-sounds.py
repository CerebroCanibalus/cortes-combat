"""Sintetiza los sonidos del Colimador y del Residuo Astral. (o_o)

Cada sonido es un .ogg mono 44.1 kHz generado desde cero con numpy y exportado con
ffmpeg. El script es idempotente: se corre entero y reescribe los archivos.

- `colimador_charge.ogg`  cebado (1.0 s): succion de vacio + racimo de cristales subiendo.
- `colimador_fire.ogg`    disparo (2.6 s): la constelacion disparada, boom sub-grave,
                          coro de campanas disonantes con cola cavernosa y estallido de ruido.
- `colimador_hit1/2.ogg`  impacto en enemigo (0.7 s): chasquido sub, siseo granoso y ping astral.
- `colimador_shatter.ogg` rotura del cristal (1.4 s): vidrio en pedazos + implosion astral.
- `colimador_install.ogg` encaje de lente (0.65 s): clic mecanico + campana de amatista.
- `residuo_loop.ogg`      loop de 8 s al pisar Residuo Astral: drone sub opresivo, presion
                          de ruido marron, gemidos lejanos y latidos de presion.

Uso: `python tools/gen-colimador-sounds.py` desde la raiz del repo. (^_^)
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOUNDS = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat", "sounds")

SR = 44100


def save_ogg(samples, rel_path, title):
    peak = np.max(np.abs(samples))
    rms = np.sqrt(np.mean(samples ** 2))
    print("%-24s %.2fs pico=%.1f dB rms=%.1f dB"
          % (title, len(samples) / SR, 20 * np.log10(peak + 1e-9),
             20 * np.log10(rms + 1e-9)))
    out = os.path.join(SOUNDS, rel_path)
    pcm = (np.clip(samples, -1.0, 1.0) * 32767.0).astype(np.int16)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "out.wav")
        with wave.open(wav, "wb") as handle:
            handle.setnchannels(1)
            handle.setsampwidth(2)
            handle.setframerate(SR)
            handle.writeframes(pcm.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav,
                        "-c:a", "libvorbis", "-q:a", "5", "-ar", str(SR), "-ac", "1", out],
                       check=True)
    print("  ->", os.path.relpath(out, ROOT))


def normalize(samples, rms_db, peak_db):
    target_rms = 10 ** (rms_db / 20.0)
    ceiling = 10 ** (peak_db / 20.0)
    out = samples * (target_rms / (np.sqrt(np.mean(samples ** 2)) + 1e-9))
    peak = np.max(np.abs(out))
    if peak > ceiling:
        out *= ceiling / peak
    return out


def fade_edges(samples, seconds=0.012):
    n = min(len(samples) // 2, int(seconds * SR))
    if n <= 0:
        return samples
    ramp = np.linspace(0.0, 1.0, n, endpoint=False)
    out = samples.copy()
    out[:n] *= ramp
    out[-n:] *= ramp[::-1]
    return out


def bandpass_noise(rng, n, low, high):
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    spec = np.fft.rfft(rng.standard_normal(n))
    mask = np.exp(-((freqs - (low + high) * 0.5) / ((high - low) * 0.5 + 1e-9)) ** 2)
    out = np.fft.irfft(spec * mask, n)
    return out / (np.max(np.abs(out)) + 1e-9)


def lowpass_noise(rng, n, cutoff):
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    spec = np.fft.rfft(rng.standard_normal(n))
    out = np.fft.irfft(spec * np.exp(-(freqs / cutoff) ** 2), n)
    return out / (np.max(np.abs(out)) + 1e-9)


def fm_bell(t, base, ratio=2.0, index=2.0, mod_hz=5.0):
    modulator = np.sin(2 * np.pi * base * ratio * t + 0.7 * np.sin(2 * np.pi * mod_hz * t))
    return np.sin(2 * np.pi * base * t + index * modulator)


def comb(samples, delay_seconds, feedback):
    delay = int(delay_seconds * SR)
    out = samples.copy()
    for i in range(delay, len(out)):
        out[i] += feedback * out[i - delay]
    return out


def synthesize_charge():
    duration = 1.0
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(101)
    rise = t / duration

    # Sub que sube y acelera el temblor: el pozo se prepara. (o_o)
    f_sub = 44.0 + 42.0 * rise
    phase_sub = 2 * np.pi * np.cumsum(f_sub) / SR
    tremolo = 0.55 + 0.45 * np.sin(2 * np.pi * (3.0 + 13.0 * rise) * t)
    sub = np.sin(phase_sub) * (0.15 + 0.85 * rise ** 1.6) * tremolo

    # Racimo de cristales que asciende: parciales disonantes con portamento. (o_o)
    cluster = np.zeros(n)
    ratios = (1.0, 1.189, 1.498, 1.782, 2.378, 2.996)
    for i, ratio in enumerate(ratios):
        base = 330.0 * ratio * (1.0 + 0.42 * rise)
        phase = 2 * np.pi * np.cumsum(base) / SR
        cluster += np.sin(phase + 1.6 * np.sin(2 * np.pi * (base * 0.5) * t)) / (1.0 + i * 0.35)
    cluster *= (0.1 + 0.9 * rise ** 2.2)

    # Succion de vacio: ruido con banda que sube y se acerca. (o_o)
    centre = 0.15 + 0.65 * rise
    wash = rng.standard_normal(n)
    moved = np.zeros(n)
    chunk = 2048
    for start in range(0, n, chunk):
        end = min(n, start + chunk)
        c = centre[min(n - 1, (start + end) // 2)]
        length = end - start
        band = np.exp(-((np.fft.rfftfreq(length, 1.0 / SR) - (250.0 + 5200.0 * c))
                        / (180.0 + 1200.0 * c)) ** 2)
        seg = np.fft.irfft(np.fft.rfft(wash[start:end]) * band, length)
        seg /= np.max(np.abs(seg)) + 1e-9
        moved[start:end] = seg
    inhale = moved * rise ** 3.0

    mix = 0.55 * sub + 0.42 * cluster + 0.35 * inhale
    mix = np.tanh(mix * 1.4)
    mix = fade_edges(mix, 0.008)
    # El cebado termina en seco contra el disparo: ultimos 15 ms caen. (o_o)
    tail = int(0.015 * SR)
    mix[-tail:] *= np.linspace(1.0, 0.0, tail)
    return normalize(mix, -14.0, -1.5)


def synthesize_fire():
    duration = 2.6
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(202)

    # Boom sub-grave con caida de tono y cola. (o_o)
    f_boom = 78.0 * np.exp(-t / 0.35) + 24.0
    phase_boom = 2 * np.pi * np.cumsum(f_boom) / SR
    boom = np.sin(phase_boom) * np.exp(-t / 0.55) * (1.0 - np.exp(-t / 0.004))

    # Coro de constelacion: campanas FM disonantes, cada una con su vida. (o_o)
    choir = np.zeros(n)
    ratios = (1.0, 1.059, 1.414, 1.498, 2.0, 2.378, 2.828, 3.56, 4.19)
    for i, ratio in enumerate(ratios):
        base = 196.0 * ratio * (1.0 + 0.004 * rng.standard_normal())
        life = 0.9 + 0.24 * i
        env = np.exp(-t / life) * (1.0 - np.exp(-t / 0.012))
        detune = 1.0 + 0.006 * np.sin(2 * np.pi * (0.8 + 0.11 * i) * t + i)
        mod = np.sin(2 * np.pi * base * ratio * 1.37 * t + 1.9 * np.sin(2 * np.pi * (2.1 + i * 0.4) * t))
        voice = np.sin(2 * np.pi * base * t * detune + (1.5 + i * 0.35) * mod)
        choir += voice * env / (1.0 + 0.55 * i)

    # Estallido de ruido que barre de agudo a grave. (o_o)
    blast = np.zeros(n)
    chunk = 2048
    white = rng.standard_normal(n)
    for start in range(0, n, chunk):
        end = min(n, start + chunk)
        mid = (start + end) // 2 / SR
        sweep = 5200.0 * np.exp(-mid / 0.5) + 260.0
        length = end - start
        mask = np.exp(-((np.fft.rfftfreq(length, 1.0 / SR) - sweep)
                        / (sweep * 0.55 + 60.0)) ** 2)
        seg = np.fft.irfft(np.fft.rfft(white[start:end]) * mask, length)
        seg /= np.max(np.abs(seg)) + 1e-9
        blast[start:end] = seg
    blast *= np.exp(-t / 0.32) * (1.0 - np.exp(-t / 0.002))

    # Chillido alienigena que cae de agudo a grave con anillo. (o_o)
    f_scream = 2500.0 * np.exp(-t / 0.45) + 330.0
    phase_scream = 2 * np.pi * np.cumsum(f_scream) / SR
    scream = np.sin(phase_scream + 3.2 * np.sin(2 * np.pi * 148.0 * t))
    scream *= np.exp(-t / 0.6) * (1.0 - np.exp(-t / 0.01))

    # Grano astral: chispazos de alta frecuencia que decaen. (o_o)
    grain = bandpass_noise(rng, n, 2200.0, 7600.0) * np.exp(-t / 0.75)
    grain *= 0.35 + 0.65 * (np.sin(2 * np.pi * 23.0 * t) > 0.2)

    # Cola cavernosa: ecos del coro y del ruido. (o_o)
    hall = comb(comb(choir + blast, 0.137, 0.42), 0.263, 0.33)
    hall *= np.exp(-t / 1.6)

    mix = (0.95 * boom + 0.42 * choir + 0.55 * blast + 0.30 * scream
           + 0.22 * grain + 0.30 * hall)
    mix = np.tanh(mix * 1.5) / np.tanh(1.5)
    mix *= np.clip((duration - t) / 0.55, 0.0, 1.0)
    mix = fade_edges(mix, 0.006)
    return normalize(mix, -11.0, -1.0)


def synthesize_hit(seed, variation):
    duration = 0.7
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(seed)

    f_punch = (96.0 + variation * 8.0) * np.exp(-t / 0.08) + 44.0
    punch = np.sin(2 * np.pi * np.cumsum(f_punch) / SR) * np.exp(-t / 0.14)

    # Siseo granoso: ruido de banda con compuerta de chispazos. (o_o)
    sear = bandpass_noise(rng, n, 1300.0, 5200.0)
    crackle = (rng.random(n) > 0.985).astype(np.float64)
    crackle = np.convolve(crackle, np.exp(-np.arange(180) / 26.0), mode="same")
    crackle /= np.max(crackle) + 1e-9
    sear *= (0.35 + 0.65 * crackle) * np.exp(-t / 0.24)

    # Ping astral: campana FM corta que cae. (o_o)
    f_ping = (900.0 + variation * 140.0) * np.exp(-t / 0.5) + 380.0
    ping = fm_bell(np.cumsum(f_ping) / SR, 1.0, ratio=1.71, index=2.6, mod_hz=11.0)
    ping *= np.exp(-t / 0.2) * (1.0 - np.exp(-t / 0.003))

    sparkle = bandpass_noise(rng, n, 4200.0, 9000.0) * np.exp(-t / 0.1)

    mix = 0.75 * punch + 0.55 * sear + 0.5 * ping + 0.2 * sparkle
    mix = np.tanh(mix * 1.3)
    mix *= np.clip((duration - t) / 0.08, 0.0, 1.0)
    return fade_edges(normalize(mix, -15.0, -2.0), 0.004)


def synthesize_mark():
    duration = 0.55
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(707)
    rise = t / duration

    # Campana ascendente desafinada: la marca se clava. (o_o)
    f = 420.0 * (1.0 + 2.1 * rise)
    phase = 2 * np.pi * np.cumsum(f) / SR
    bell = np.sin(phase + 2.0 * np.sin(2 * np.pi * 9.0 * t))
    bell *= np.exp(-t / 0.28) * np.clip(t / 0.02, 0.0, 1.0)
    twin = np.sin(phase * 1.013 + 1.7 * np.sin(2 * np.pi * 5.3 * t))
    twin *= np.exp(-t / 0.22) * 0.35

    # Clic sub que la dispara. (o_o)
    click = bandpass_noise(rng, n, 500.0, 3600.0) * np.exp(-t / 0.018)
    sub = np.sin(2 * np.pi * 150.0 * t) * np.exp(-t / 0.07)

    mix = 0.55 * bell + 0.3 * twin + 0.5 * click + 0.45 * sub
    mix = np.tanh(mix * 1.2)
    mix *= np.clip((duration - t) / 0.12, 0.0, 1.0)
    return fade_edges(normalize(mix, -15.0, -2.5), 0.004)


def synthesize_shatter():
    duration = 1.4
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(303)

    shards = np.zeros(n)
    for _ in range(36):
        start = rng.uniform(0.0, 0.32)
        freq = rng.uniform(1700.0, 6800.0)
        decay = rng.uniform(0.05, 0.22)
        delay = int(start * SR)
        length = n - delay
        if length <= 0:
            continue
        tt = np.arange(length) / SR
        shards[delay:] += (np.sin(2 * np.pi * freq * tt)
                           * np.exp(-tt / decay) * rng.uniform(0.3, 1.0))

    glass_noise = bandpass_noise(rng, n, 2400.0, 9000.0) * np.exp(-t / 0.25)

    # Implosion: banda que baja de 3 kHz hacia el sub. (o_o)
    implode = np.zeros(n)
    chunk = 2048
    white = rng.standard_normal(n)
    for start in range(0, n, chunk):
        end = min(n, start + chunk)
        mid = (start + end) // 2 / SR
        sweep = 3400.0 * np.exp(-mid / 0.45) + 140.0
        length = end - start
        mask = np.exp(-((np.fft.rfftfreq(length, 1.0 / SR) - sweep)
                        / (sweep * 0.5 + 50.0)) ** 2)
        seg = np.fft.irfft(np.fft.rfft(white[start:end]) * mask, length)
        seg /= np.max(np.abs(seg)) + 1e-9
        implode[start:end] = seg
    implode *= np.exp(-t / 0.5) * (0.2 + 0.8 * np.exp(-((t - 0.05) / 0.25) ** 2))

    thump = np.sin(2 * np.pi * (66.0 * np.exp(-t / 0.2) + 32.0) * t) * np.exp(-t / 0.3)

    tail = fm_bell(t, 262.0, ratio=1.5, index=2.2, mod_hz=3.0) * np.exp(-t / 0.75)
    tail *= np.clip(t / 0.12, 0.0, 1.0)

    mix = 0.42 * shards + 0.38 * glass_noise + 0.45 * implode + 0.55 * thump + 0.25 * tail
    mix = np.tanh(mix * 1.4)
    mix *= np.clip((duration - t) / 0.3, 0.0, 1.0)
    return fade_edges(normalize(mix, -14.0, -1.5), 0.005)


def synthesize_install():
    duration = 0.65
    n = int(duration * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(404)

    # Dos clics mecanicos: ruido corto filtrado. (o_o)
    clicks = np.zeros(n)
    for start, gain in ((0.0, 1.0), (0.065, 0.7)):
        d = int(start * SR)
        length = n - d
        tt = np.arange(length) / SR
        burst = bandpass_noise(rng, length, 800.0, 4200.0) * np.exp(-tt / 0.012)
        clicks[d:] += burst * gain

    tok = (np.sin(2 * np.pi * 190.0 * t) + 0.4 * np.sin(2 * np.pi * 380.0 * t))
    tok *= np.exp(-t / 0.09)

    # Campana de amatista: parciales inarmonicos con dos notas. (o_o)
    chime = np.zeros(n)
    for freq, gain, life in ((880.0, 1.0, 0.34), (1320.0, 0.7, 0.28),
                             (1760.0 * 1.37, 0.22, 0.2), (2637.0, 0.12, 0.16)):
        chime += gain * np.sin(2 * np.pi * freq * t) * np.exp(-t / life)
    chime *= np.clip((t - 0.07) / 0.01, 0.0, 1.0)

    mix = 0.55 * clicks + 0.5 * tok + 0.45 * chime
    mix = np.tanh(mix * 1.2)
    mix *= np.clip((duration - t) / 0.15, 0.0, 1.0)
    return fade_edges(normalize(mix, -16.0, -2.0), 0.004)


def synthesize_residue_loop():
    duration = 8.0
    fade_seconds = 0.5
    total = duration + fade_seconds
    n = int(total * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(505)

    # Drone sub-grave que late despacio: el peso del vacio encima del jugador. (o_o)
    breathe = 0.55 + 0.45 * np.sin(2 * np.pi * (1.0 / 8.0) * t - 1.4)
    drone = (0.6 * np.sin(2 * np.pi * 31.0 * t)
             + 0.45 * np.sin(2 * np.pi * 38.0 * t + 0.7)
             + 0.35 * np.sin(2 * np.pi * 46.5 * t + 0.3 * np.sin(2 * np.pi * 0.125 * t))
             + 0.2 * np.sin(2 * np.pi * 23.0 * t))
    drone *= 0.45 + 0.55 * breathe

    # Presion: ruido marron muy filtrado, respirando en contrafase. (o_o)
    pressure = lowpass_noise(rng, n, 110.0) * (0.4 + 0.6 * (1.0 - breathe * 0.7))

    # Gemidos lejanos: voz con formante que sube y baja, muy filtrada. (o_o)
    moan = np.zeros(n)
    moan_pitch = 92.0 * (1.0 + 0.12 * np.sin(2 * np.pi * 0.09 * t)
                         + 0.05 * np.sin(2 * np.pi * 0.37 * t))
    phase_moan = 2 * np.pi * np.cumsum(moan_pitch) / SR
    raw_moan = (np.sin(phase_moan) + 0.4 * np.sin(2 * phase_moan)
                + 0.2 * np.sin(3 * phase_moan))
    # Dos ventanas lentas, separadas para que no suene como una sola nota. (o_o)
    window = (np.exp(-((t - 2.1) / 1.1) ** 2) + 0.7 * np.exp(-((t - 5.9) / 1.3) ** 2))
    moan = raw_moan * window
    # Filtro grave: pasa-bajos aplicado en frecuencia. (o_o)
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    moan = np.fft.irfft(np.fft.rfft(moan) * np.exp(-(freqs / 260.0) ** 2), n)
    moan /= np.max(np.abs(moan)) + 1e-9

    # Aire opresivo en la banda media-baja, con un batido lento. (o_o)
    air = bandpass_noise(rng, n, 260.0, 900.0) * (0.25 + 0.75 * np.exp(
        -((t - 4.0) / 2.6) ** 4)) * 0.5
    air *= 0.6 + 0.4 * np.sin(2 * np.pi * 0.125 * t + 0.9)

    # Latidos de presion: sub que empuja desde abajo cada tanto. (o_o)
    thumps = np.zeros(n)
    for start, gain in ((1.6, 0.8), (3.7, 0.55), (4.2, 0.45), (6.6, 0.75)):
        tt = np.arange(n) / SR - start
        alive = tt >= 0
        thump = np.zeros(n)
        thump[alive] = np.sin(2 * np.pi * 34.0 * tt[alive]) * np.exp(-tt[alive] / 0.28)
        thumps += thump * gain

    mix = (0.52 * drone + 0.42 * pressure + 0.30 * moan + 0.18 * air + 0.35 * thumps)
    mix = np.tanh(mix * 1.5) / np.tanh(1.5)

    target_rms = 10 ** (-14.0 / 20.0)
    mix *= target_rms / (np.sqrt(np.mean(mix ** 2)) + 1e-9)
    ceiling = 10 ** (-3.0 / 20.0)
    peak = np.max(np.abs(mix))
    if peak > ceiling:
        mix *= ceiling / peak

    # Crossfade circular para que el loop no tenga costura. (o_o)
    fade = int(fade_seconds * SR)
    loop = int(duration * SR)
    out = mix[:loop].copy()
    ramp = np.linspace(0.0, 1.0, fade, endpoint=False)
    out[:fade] = mix[:fade] * ramp + mix[loop:loop + fade] * (1.0 - ramp)
    return out


def main():
    save_ogg(synthesize_charge(), os.path.join("weapons", "colimador_charge.ogg"),
             "colimador_charge")
    save_ogg(synthesize_fire(), os.path.join("weapons", "colimador_fire.ogg"),
             "colimador_fire")
    save_ogg(synthesize_hit(606, 0), os.path.join("weapons", "colimador_hit1.ogg"),
             "colimador_hit1")
    save_ogg(synthesize_hit(607, 1), os.path.join("weapons", "colimador_hit2.ogg"),
             "colimador_hit2")
    save_ogg(synthesize_shatter(), os.path.join("weapons", "colimador_shatter.ogg"),
             "colimador_shatter")
    save_ogg(synthesize_mark(), os.path.join("weapons", "desfase_mark.ogg"),
             "desfase_mark")
    save_ogg(synthesize_install(), os.path.join("weapons", "colimador_install.ogg"),
             "colimador_install")
    save_ogg(synthesize_residue_loop(), os.path.join("block", "residuo_loop.ogg"),
             "residuo_loop")


if __name__ == "__main__":
    main()
