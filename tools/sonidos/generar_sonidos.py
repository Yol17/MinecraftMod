"""Sonidos del Carnotaurus: grabaciones CC0 de toros, vacas, chanchos y un cuervo, bajadas de tono, mezcladas y raspadas.
Uso: python3 generar_sonidos.py carpeta_de_salida   (necesita ffmpeg, numpy y scipy; lee ./fuentes)"""
import subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt, sosfiltfilt

SR = 44100
AQUI = Path(__file__).resolve().parent
azar = np.random.default_rng(7)


def leer(nombre, a, b):
    crudo = subprocess.run(["ffmpeg", "-v", "error", "-i", str(AQUI / f"fuentes/{nombre}.flac"), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                           capture_output=True, check=True).stdout
    x = np.frombuffer(crudo, np.float32).astype(float)[int(a * SR):int(b * SR)]
    return bordes(x / (abs(x).max() + 1e-9), .015, .03)


def bordes(x, entra, sale):
    x = x.copy(); n, m = max(int(entra * SR), 1), max(int(sale * SR), 1)
    x[:n] *= np.sin(np.linspace(0, np.pi / 2, n)) ** 2; x[-m:] *= np.cos(np.linspace(0, np.pi / 2, m)) ** 2
    return x


def curva(puntos, n):
    t, v = zip(*puntos)
    return np.interp(np.linspace(0, 1, n), t, v)


def tono(x, puntos):
    """Cambia la velocidad de la cinta a lo largo del sonido: 0.5 = una octava más grave y el doble de largo."""
    v = curva(puntos, len(x)); t = np.concatenate([[0], np.cumsum(1 / v)[:-1]])
    return np.interp(np.arange(int(t[-1])), t, x)


def filtro(x, tipo, f, orden=2):
    return sosfilt(butter(orden, f, tipo, fs=SR, output="sos"), x)


def lento(n, hz):
    """Ruido que varía suave, entre -1 y 1."""
    k = max(int(n / SR * hz) + 4, 4)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), azar.uniform(-1, 1, k))


def raspar(x, hz, hondo):
    """Aspereza de garganta: pulsos irregulares, no un trémolo parejo."""
    n = len(x); f = hz * (1 + .22 * lento(n, 14)); fase = np.cumsum(f) / SR
    fuerza = 1 + .4 * lento(n, hz * .9)
    pulso = np.exp(-3.2 * (fase % 1)) * fuerza
    pulso = sosfiltfilt(butter(2, 700, "low", fs=SR, output="sos"), pulso)
    return x * (1 - hondo + hondo * pulso * 1.7)


def aire(x, nivel, banda=(500, 5000)):
    """Soplido que acompaña la fuerza de la voz."""
    env = sosfiltfilt(butter(2, 12, "low", fs=SR, output="sos"), abs(x))
    return filtro(azar.normal(0, 1, len(x)), "band", banda) * np.clip(env, 0, None) * nivel


def pecho(x, nivel, corte=140):
    """Refuerza lo grave con una octava de abajo sacada de la misma voz."""
    b = filtro(x, "low", corte * 2); signo = np.sign(b); cruces = np.cumsum(np.diff(signo, prepend=signo[0]) > 0)
    return x + filtro(b * np.where(cruces % 2, 1, -1), "band", (32, corte)) * nivel


def mezclar(*capas):
    n = max(int(d * SR) + len(x) for x, d, g in capas); y = np.zeros(n)
    for x, d, g in capas:
        x = x / (np.sqrt((x ** 2).mean()) + 1e-9); i = int(d * SR); y[i:i + len(x)] += x * g
    return y


def saturar(x, g):
    x = x / (np.sqrt((x ** 2).mean()) * 3 + 1e-9)
    return np.tanh(x * g)


def ambiente(x, nivel):
    """Un eco corto y apagado, para que suene a animal grande al aire libre."""
    n = int(.35 * SR); cola = azar.normal(0, 1, n) * np.exp(-np.arange(n) / SR * 14); cola = filtro(cola, "low", 1800); cola[:int(.012 * SR)] = 0
    y = np.convolve(np.pad(x, (0, n // 2)), cola)[:len(x) + n // 2]
    return np.pad(x, (0, n // 2)) + y / (abs(y).max() + 1e-9) * abs(x).max() * nivel


def terminar(x, dur, env, rms, entra=.012, sale=.12):
    n = int(dur * SR); x = np.pad(x, (0, max(0, n - len(x))))[:n] * curva(env, n)
    x = sosfiltfilt(butter(2, 38, "high", fs=SR, output="sos"), x)
    x = x / np.sqrt((x ** 2).mean()) * 10 ** (rms / 20)
    techo = .89; x = np.where(abs(x) > .6, np.sign(x) * (.6 + (techo - .6) * np.tanh((abs(x) - .6) / (techo - .6))), x)
    return bordes(x, entra, sale)


def rugido(vaca, a, b, v, grito, dur, env, hz):
    base = tono(leer(vaca, a, b), v)
    n = len(base) / SR
    toro = tono(leer("toros", 3.05, 4.3), [(0, .5), (.3, .62), (1, .42)])
    chancho = tono(leer("chancho_grito", 0, 1.6), [(0, grito), (.35, grito * 1.15), (1, grito * .7)])
    grun = tono(leer("chancho_a", .1, 2.0), [(0, .5), (1, .38)])
    y = mezclar((raspar(base, hz, .75), 0, 1), (raspar(toro, hz * .8, .6), .03, .6), (raspar(chancho, hz * 1.3, .5), .05, .42), (grun, .0, .55))
    y = pecho(y, 1.1); y = saturar(y + aire(y, .5), 2.0); y = filtro(y, "low", 7500)
    return terminar(ambiente(y, .22), dur, env, -15, sale=.3)


def grunido(fuente, a, b, v, dur, hz, rms=-20):
    x = tono(leer(fuente, a, b), v); t = tono(leer("toros", .65, 1.95), [(0, .4), (1, .33)])
    y = mezclar((raspar(x, hz, .6), 0, 1), (raspar(t, hz * .8, .8), 0, .55)); y = saturar(pecho(y, 1.0) + aire(y, .25, (400, 3000)), 1.4)
    return terminar(ambiente(filtro(y, "low", 4200), .15), dur, [(0, .35), (.18, 1), (.6, .85), (1, .1)], rms, .03, .25)


def dolor(a, b, v, hz, dur):
    x = tono(leer("chancho_grito", a, b), v); c = tono(leer("vaca_b", .15, 1.3), [(0, .8), (.3, .85), (1, .5)])
    y = saturar(pecho(mezclar((raspar(x, hz, .6), 0, .7), (raspar(c, hz * .8, .6), 0, 1)), .7), 2.0)
    return terminar(ambiente(filtro(y, "low", 7000), .15), dur, [(0, .9), (.1, 1), (.5, .6), (1, 0)], -15, .006, .15)


def resoplido(a, b, v, dur):
    x = tono(leer("chancho_resoplido", a, b), v); d = tono(leer("chancho_d", .7, 1.35), [(0, .7), (1, .6)])
    n = int(dur * SR); s = filtro(azar.normal(0, 1, n), "band", (250, 3200)) * curva([(0, 0), (.08, 1), (.4, .5), (1, 0)], n) * (1 + .5 * lento(n, 45))
    y = saturar(mezclar((x, 0, 1), (d, .02, .6), (s, 0, .7)), 1.3)
    return terminar(filtro(y, "low", 6000), dur, [(0, .8), (.12, 1), (.55, .5), (1, 0)], -20, .01, .12)


def mordida(tam):
    """Cierre de mandíbula: golpe seco de dientes, cuerpo hueco y un poco de aire. Sintetizado."""
    n = int(.32 * SR); t = np.arange(n) / SR; y = np.zeros(n)
    for d, g in ((.012, 1), (.019, .7), (.031, .45), (.052, .2)):
        i = int(d * SR); m = n - i; y[i:] += filtro(azar.normal(0, 1, m), "band", (900 / tam, 6500 / tam)) * np.exp(-t[:m] * 190) * g
    for f, k, g in ((165, 60, .5), (290, 70, .4), (610, 85, .4), (1130, 120, .25)):
        i = int(.012 * SR); m = n - i; y[i:] += np.sin(2 * np.pi * f / tam * (1 + .25 * np.exp(-t[:m] * 60)) * t[:m] + azar.uniform(0, 6)) * np.exp(-t[:m] * k) * g
    y += filtro(azar.normal(0, 1, n), "band", (300, 1800)) * np.exp(-((t - .03) / .035) ** 2) * .15
    y = np.tanh(y * 1.6); y = y / abs(y).max() * .75
    return bordes(y, .002, .1)


def cria(a, b, v, dur):
    x = tono(leer("cuervo", a, b), v); g = tono(leer("chancho_grito", .1, .7), [(0, .9), (.3, 1.1), (1, .75)])
    y = saturar(mezclar((raspar(x, 75, .3), 0, 1), (g, 0, .3)), 1.2)
    return terminar(filtro(y, "high", 250), dur, [(0, .7), (.15, 1), (.6, .7), (1, 0)], -19, .008, .1)


def todos():
    return {
        "roar1": rugido("vaca_c", .75, 2.45, [(0, .72), (.2, .86), (.6, .74), (1, .5)], .62, 2.2, [(0, .75), (.08, 1), (.6, .95), (.82, .5), (1, 0)], 34),
        "roar2": rugido("vaca_d", .1, 2.1, [(0, .82), (.15, 1.0), (.5, .85), (1, .55)], .7, 2.1, [(0, .8), (.1, 1), (.4, .8), (.55, 1), (.8, .6), (1, 0)], 39),
        "ambient1": grunido("chancho_a", 2.45, 3.75, [(0, .55), (.4, .62), (1, .48)], 1.5, 26),
        "ambient2": grunido("chancho_b", 1.95, 2.85, [(0, .5), (1, .42)], 1.3, 23),
        "ambient3": grunido("chancho_a", .2, 1.6, [(0, .6), (.5, .5), (1, .44)], 1.7, 29),
        "hurt1": dolor(.0, .6, [(0, .5), (.2, .64), (1, .38)], 44, .7),
        "hurt2": dolor(.7, 1.4, [(0, .58), (.15, .7), (1, .42)], 50, .6),
        "death1": terminar(ambiente(saturar(pecho(mezclar(
            (raspar(tono(leer("vaca_c", .75, 2.45), [(0, 1.0), (.25, .8), (.6, .55), (1, .32)]), 30, .7), 0, 1),
            (tono(leer("chancho_grito", 0, 1.3), [(0, .8), (1, .4)]), 0, .4),
            (tono(leer("chancho_d", 3.05, 3.6), [(0, .5), (1, .4)]), 1.0, .5)), 1.0), 1.8), .2), 1.9,
            [(0, .9), (.08, 1), (.45, .6), (.75, .3), (1, 0)], -16, sale=.35),
        "stunned1": terminar(ambiente(saturar(pecho(mezclar(
            (raspar(tono(leer("toros", .65, 1.95), [(0, .7), (.3, .85), (.6, .7), (1, .6)]), 21, .55), 0, 1),
            (raspar(tono(leer("vaca_d", .1, 2.1), [(0, .75), (.3, .88), (1, .6)]), 24, .5), 0, .6),
            (tono(leer("chancho_d", .7, 1.35), [(0, .6), (1, .5)]), .0, .28)), .6), 1.2), .15), 1.5,
            [(0, .3), (.2, 1), (.5, .6), (.7, .75), (1, 0)], -19, .03, .3),
        "snort1": resoplido(.72, 1.02, [(0, .62), (1, .5)], .55),
        "snort2": resoplido(3.42, 3.77, [(0, .7), (1, .52)], .6),
        "snap1": mordida(1.0), "snap2": mordida(1.18),
        "baby1": cria(.05, .9, [(0, .85), (.3, 1.0), (1, .75)], .65),
        "baby2": cria(1.15, 1.75, [(0, .95), (.5, 1.15), (1, .9)], .45)}


if __name__ == "__main__":
    salida = Path(sys.argv[1]); salida.mkdir(parents=True, exist_ok=True)
    for nombre, x in todos().items():
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact",
                        "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "5", str(salida / f"{nombre}.ogg")], input=x.astype(np.float32).tobytes(), check=True)
        print(f"{nombre:9} {len(x) / SR:.2f} s  pico {abs(x).max():.2f}  rms {20 * np.log10(np.sqrt((x ** 2).mean())):.1f} dB")
