"""Sonidos de las cavernas grandes: gotas, ecos y derrumbes lejanos. Son sintetizados, no usan ninguna grabación.
Uso: python3 tools/sonidos/cavernas.py src/main/resources/assets/finalera/sounds/cavern"""
import subprocess, sys
from pathlib import Path
import numpy as np

SR = 44100
r = np.random.default_rng(310)


def t(s): return np.arange(int(SR * s)) / SR


def filtro(x, bajo, alto):
    f = np.fft.rfftfreq(len(x), 1 / SR); k = 1 / (1 + (f / alto) ** 4) * (1 - 1 / (1 + (f / max(bajo, 1)) ** 4))
    return np.fft.irfft(np.fft.rfft(x) * k, len(x))


def sala(x, largo=2.6, golpes=(.19, .33, .52, .78), nivel=.5):
    """La cola de una caverna: rebotes sueltos y después un fondo que se apaga y se vuelve opaco."""
    n = len(x) + int(SR * largo); y = np.zeros(n); y[:len(x)] = x
    for i, g in enumerate(golpes):
        a = int(g * SR); y[a:a + len(x)] += filtro(x, 80, 2600 / (1 + i * .5)) * .42 * .62 ** i
    tt = t(largo); cola = filtro(r.standard_normal(len(tt)), 200, 2300) * np.exp(-tt * 2.6) * np.minimum(tt / .04, 1)
    k = 2 ** int(np.ceil(np.log2(2 * n))); m = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(cola / np.sqrt((cola ** 2).sum()), k), k)[:n]
    return y + nivel * m


def gota(f0, f1, dura):
    """La gota pega y encierra una burbuja, que al achicarse suena más aguda."""
    tt = t(dura); f = f0 + (f1 - f0) * (tt / dura) ** .6
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 34) * np.minimum(tt / .0015, 1)
    x[:200] += filtro(r.standard_normal(200), 1500, 9000) * .25 * np.exp(-np.arange(200) / 40)
    return x


def eco(i):
    """Una piedrita que rueda lejos, o aire que pasa por una galería."""
    if i == 0:
        x = np.zeros(int(SR * 1.6))
        for a, v in ((0, 1), (.31, .7), (.52, .5), (.66, .36), (.75, .26), (.81, .2)):
            g = filtro(r.standard_normal(2200), 350, 1500) * np.exp(-np.arange(2200) / 260) * v; k = int(a * SR); x[k:k + 2200] += g
        return sala(x, 3.0, nivel=.9)
    tt = t(4.2); base = filtro(r.standard_normal(len(tt)), 60, 900); y = np.zeros(len(tt))
    for f, v in ((108, 1), (163, .55), (241, .3)): y += filtro(base, f * .93, f * 1.05) * v * (1 + .3 * np.sin(2 * np.pi * .23 * tt + f))
    return sala(y / abs(y).max() * np.sin(np.pi * tt / 4.2) ** 2, 1.6, nivel=.3)


def derrumbe(i):
    tt = t(4.6 + i * .8); golpe = np.zeros(len(tt))
    for _ in range(46):
        a = int(min(.96, abs(r.normal(.24, .17))) * (len(tt) - 9000)); d = r.integers(2500, 8500); v = r.uniform(.25, 1)
        golpe[a:a + d] += filtro(r.standard_normal(d), 35, r.uniform(90, 340)) * np.exp(-np.arange(d) / (d / 4)) * v
    fondo = filtro(r.standard_normal(len(tt)), 25, 85) * np.minimum(tt / .5, 1) * np.exp(-np.maximum(tt - .9, 0) * 1.1) * 1.7
    return filtro(sala(golpe * 1.2 + fondo, 2.2, (.27, .49, .8), .5), 25, 520)


SONIDOS = {"drip1": (lambda: sala(gota(820, 1500, .13)), -13), "drip2": (lambda: sala(gota(1050, 1900, .1)), -15), "drip3": (lambda: sala(gota(560, 1050, .17)), -13),
           "drip4": (lambda: sala(np.concatenate([gota(930, 1650, .11), np.zeros(5200), gota(1180, 2000, .08) * .5])), -15),
           "echo1": (lambda: eco(0), -15), "echo2": (lambda: eco(1), -17), "rumble1": (lambda: derrumbe(0), -7), "rumble2": (lambda: derrumbe(1), -7)}

if __name__ == "__main__":
    salida = Path(sys.argv[1]); salida.mkdir(parents=True, exist_ok=True)
    for n, (hacer, pico) in SONIDOS.items():
        x = hacer(); fin = int(.4 * SR); x[-fin:] *= np.linspace(1, 0, fin) ** 2; x = x / abs(x).max() * 10 ** (pico / 20)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact",
                        "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "4", str(salida / f"{n}.ogg")], input=x.astype(np.float32).tobytes(), check=True)
        e = np.abs(np.fft.rfft(x)); print(f"{n:8} {len(x) / SR:.2f} s  centro {(e * np.fft.rfftfreq(len(x), 1 / SR)).sum() / e.sum():.0f} Hz  rms {20 * np.log10(np.sqrt((x ** 2).mean())):.1f} dB")
