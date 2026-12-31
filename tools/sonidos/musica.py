"""Música de las tres peleas. Todo sintetizado, compuesto acá.
Cada tema son tres capas del mismo largo que suenan a la vez: la 1 siempre, la 2 desde la fase 2 y la 3 en la última. El juego les mueve el volumen.
Los instrumentos no usan placas, burbujas ni zumbidos, que son los sonidos de los avisos.
Uso: python3 tools/sonidos/musica.py src/main/resources/assets/finalera/sounds/music"""
import subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
r = np.random.default_rng(77)
hz = lambda m: 440 * 2 ** ((m - 69) / 12)
T = lambda s: np.arange(int(s * SR)) / SR


def filtro(x, tipo, f, orden=2): return sosfilt(butter(orden, f, tipo, fs=SR, output="sos"), x)


def adsr(n, a, s, d):
    """Entra en a segundos, se mantiene con caída suave y se apaga en d."""
    t = np.arange(n) / SR; return np.minimum(t / a, 1) * np.exp(-t * s) * np.clip((n / SR - t) / d, 0, 1) ** 1.3


def sierra(m, n, voces=5, ancho=.09, vib=0.):
    """Varios arcos a la vez, apenas desafinados entre sí."""
    t = np.arange(n) / SR; y = np.zeros(n)
    for _ in range(voces):
        f = hz(m + r.normal(0, ancho)) * (1 + vib * .006 * np.sin(2 * np.pi * r.uniform(4.6, 5.6) * t + r.uniform(0, 6)) * np.minimum(t / .5, 1)); k = (np.cumsum(f) / SR + r.random()) % 1
        y += 2 * k - 1
    return y / voces


# --- instrumentos: (nota, duración, fuerza) -> sonido mono ---

def tambor(m, d, v):
    """Parche enorme. La nota afina el golpe."""
    t = T(1.5); f = hz(m) * (1 + 1.5 * np.exp(-t * 32)); x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 4.2) + .45 * np.sin(2 * np.pi * np.cumsum(f * 1.59) / SR) * np.exp(-t * 8)
    return np.tanh((x + filtro(r.standard_normal(len(t)), "band", (90, 1600 + 1800 * v)) * np.exp(-t * 34) * .9 * v) * 1.5) * v


def marco(m, d, v):
    t = T(.45); f = hz(m) * (1 + .5 * np.exp(-t * 60)); return (np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 13) + filtro(r.standard_normal(len(t)), "band", (300, 2600)) * np.exp(-t * 48) * .6) * v


def tronco(m, d, v):
    """Tronco hueco golpeado, afinado: entre marimba y tambor de madera."""
    t = T(.8); f = hz(m); return (np.sin(2 * np.pi * f * t) * np.exp(-t * 7) + .4 * np.sin(2 * np.pi * f * 3.93 * t) * np.exp(-t * 22) + .15 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-t * 50) + filtro(r.standard_normal(len(t)), "band", (400, 2000)) * np.exp(-t * 90) * .35) * v


def cuero(m, d, v): t = T(.16); return filtro(r.standard_normal(len(t)), "band", (1500, 5200)) * np.minimum(t / .02, 1) * np.exp(-t * 38) * v


def cello(m, d, v):
    n = int((d + .12) * SR); return filtro(sierra(m, n), "low", 420 + 1500 * v) * adsr(n, .014, 1.6, .1) * v


def cuerdas(m, d, v):
    n = int((d + .5) * SR); return filtro(sierra(m, n, 7, .1, 1), "low", 700 + 1700 * v) * adsr(n, .28, .05, .5) * v


def tremolo(m, d, v):
    n = int((d + .3) * SR); t = np.arange(n) / SR; k = .5 + .5 * np.abs(np.sin(np.pi * 12.5 * t + .4 * np.sin(2 * np.pi * 2.3 * t))); return filtro(filtro(sierra(m, n, 6, .12), "low", 2600), "high", 180) * k * adsr(n, .2, .03, .3) * v


def bronce(m, d, v):
    """Corno de guerra: se abre al entrar."""
    n = int((d + .3) * SR); t = np.arange(n) / SR; x = sierra(m, n, 4, .05, .6); k = np.clip(t / .16, 0, 1) * np.exp(-t * .35)
    y = filtro(x, "low", 330) * (1 - k * .5) + filtro(x, "low", 900 + 1500 * v) * k * .9; return np.tanh(y * 1.7) * adsr(n, .05, .1, .3) * v


def coro(m, d, v):
    n = int((d + .7) * SR); x = sierra(m, n, 8, .14, 1.2); y = sum(filtro(x, "band", (f * .9, f * 1.1)) * g for f, g in ((420, 1), (760, .7), (2500, .16)))
    return (y + filtro(x, "low", 300) * .3) * adsr(n, .35, 0, .7) * v * 2


def pedal(m, d, v):
    """Nota grave que no se va: respira despacio."""
    n = int((d + .8) * SR); t = np.arange(n) / SR; x = sierra(m, n, 4, .04) * .6 + np.sin(2 * np.pi * hz(m) * t) * .8
    return filtro(x, "low", 240) * (1 + .3 * np.sin(2 * np.pi * .21 * t + r.uniform(0, 6))) * adsr(n, .5, 0, .8) * v


def caverna(m, d, v):
    """Tubo soplado, tipo didgeridoo: el pantano que respira a ritmo."""
    n = int((d + .2) * SR); t = np.arange(n) / SR; x = sierra(m, n, 2, .02); k = .5 - .5 * np.cos(2 * np.pi * t / max(d, .1) * 2)
    return (filtro(x, "band", (60, 320)) + filtro(x, "band", (480, 780)) * k * .9) * adsr(n, .05, .2, .2) * v


# --- mezcla circular: lo que se pasa del final sigue en el principio, así el bucle no se nota ---

class Capa:
    def __init__(self, largo): self.n = int(round(largo * SR)); self.y = np.zeros((2, self.n)); self.eco = np.zeros((2, self.n))

    def pon(self, x, t, lado=0., sala=.25):
        i = (int(t * SR) + np.arange(len(x))) % self.n; a = (lado + 1) * np.pi / 4
        for c, g in ((0, np.cos(a)), (1, np.sin(a))): np.add.at(self.y[c], i, x * g); np.add.at(self.eco[c], i, x * g * sala)

    def lista(self):
        t = T(2.6); s = []
        for c in (0, 1):
            e = filtro(r.standard_normal(len(t)), "band", (160, 3600)) * np.exp(-t * 2.5) * np.minimum(t / .02, 1); e /= np.sqrt((e ** 2).sum())
            s.append(self.y[c] + np.fft.irfft(np.fft.rfft(self.eco[c]) * np.fft.rfft(e, self.n), self.n) * 1.5)
        return np.array(s)


def toca(capa, ins, golpes, paso, desde, fuerza, lado=0., sala=.25, flojo=.006):
    """golpes: (en qué paso, nota, cuántos pasos dura, fuerza)."""
    for p, m, d, v in golpes: capa.pon(ins(m, d * paso, v * fuerza * r.uniform(.92, 1.05)), max(0, desde + p * paso + r.normal(0, flojo)), lado + r.normal(0, .04), sala)


def golpes(dibujo, nota, fuerte=1., flojo=.5): return [(i, nota, 1, fuerte if c == "X" else flojo) for i, c in enumerate(dibujo) if c in "Xx"]


def arthropleura():
    """Marcha en re frigio, 104 pulsos. Algo larguísimo que avanza y no para: las semicorcheas son las patas."""
    s = 60 / 104 / 4; compas = 16 * s; C = [Capa(24 * compas) for _ in range(3)]
    bajo = [38, 38, 39, 38, 38, 41, 39, 38] * 2 + [34, 34, 36, 36, 39, 39, 38, 38]
    tema = [(0, 50, 6), (6, 51, 2), (8, 53, 8), (16, 51, 6), (22, 50, 2), (24, 46, 8), (32, 50, 6), (38, 53, 2), (40, 57, 8), (48, 56, 4), (52, 53, 4), (56, 51, 8), (64, 50, 14)]
    otro = [(0, 58, 12), (12, 57, 4), (16, 53, 16), (32, 60, 12), (44, 58, 4), (48, 55, 16), (64, 58, 8), (72, 63, 8), (80, 62, 8), (88, 58, 8), (96, 57, 28)]
    for k in range(24):
        t, b = k * compas, bajo[k]
        toca(C[0], pedal, [(0, b - 12, 16, 1)], s, t, .5)
        toca(C[0], tambor, golpes("X.....x.X..x...." if k % 4 < 3 else "X.....x.X.x.X.xx", 31), s, t, .95)
        toca(C[0], cello, [(i, b + (1 if i in (6, 14) else 0) + (12 if i == 10 else 0), 1.6, 1 if i % 8 == 0 else .62) for i in range(0, 16, 2)], s, t, .62, -.25)
        toca(C[0], cuero, golpes("..x...x...x...x.", 0), s, t, .22, .4)
        toca(C[1], cello, [(i, b + 12 + (0, 0, 1, 0, 3, 1, 0, 0)[i // 2 % 8] * (i % 2 == 0), .8, .9 if i % 4 == 0 else .5) for i in range(16)], s, t, .42, .35)
        toca(C[1], marco, golpes("..x.X..x..x.X.x.", 45), s, t, .5, .3)
        toca(C[2], tambor, golpes("X.xxX.xxX.xxXxxx", 38, .9, .45), s, t, .62, .2)
        toca(C[2], tremolo, [(0, b + 36, 8, .8), (8, b + 37 if k % 2 else b + 36, 8, 1)], s, t, .3, -.4, .4)
    for j, desde in ((0, 0), (1, 8)):
        toca(C[1], bronce, [(p, m, d, .95) for p, m, d in tema], s, desde * compas, .55, .1, .4)
        toca(C[2], coro, [(p, m + 12, d, .9) for p, m, d in tema], s, desde * compas, .5, -.1, .55)
    toca(C[1], bronce, [(p, m - 12 if m > 60 else m, d, 1) for p, m, d in otro], s, 16 * compas, .6, .1, .4); toca(C[1], cuerdas, [(p, m, d, .9) for p, m, d in otro], s, 16 * compas, .5, -.3, .45)
    toca(C[2], coro, [(p, m + 7 if m < 58 else m, d, 1) for p, m, d in otro], s, 16 * compas, .55, 0, .55); toca(C[2], bronce, [(p, m, d, .8) for p, m, d in otro], s, 16 * compas, .35, -.3, .4)
    return C


def pholiderpeton():
    """Lento y pesado, 72 pulsos en tresillos, do menor con la quinta rota. El pantano respira y algo se arrastra abajo."""
    s = 60 / 72 / 6; compas = 24 * s; C = [Capa(16 * compas) for _ in range(3)]
    bajo = [36, 36, 39, 37, 36, 36, 42, 41] + [32, 32, 34, 34, 41, 42, 43, 43]
    riff = [(0, 48), (4, 51), (6, 54), (10, 53), (12, 48), (16, 51), (18, 49), (22, 48)]
    canto = [(0, 48, 16), (16, 51, 8), (24, 54, 20), (44, 53, 4), (48, 51, 18), (66, 49, 6), (72, 48, 24)]
    medio = [(0, 56, 18), (18, 55, 6), (24, 51, 24), (48, 58, 18), (66, 56, 6), (72, 53, 24), (96, 60, 18), (114, 58, 6), (120, 57, 24), (144, 55, 24), (168, 59, 22)]
    for k in range(16):
        t, b = k * compas, bajo[k]
        toca(C[0], caverna, [(0, b, 12, 1), (12, b, 11, .85)], s, t, .75, 0, .2)
        toca(C[0], tambor, [(0, 28, 1, 1), (10, 28, 1, .5), (12, 29, 1, .85), (22, 28, 1, .55)] + ([(18, 33, 1, .7), (20, 33, 1, .8)] if k % 4 == 3 else []), s, t, 1.05)
        toca(C[0], tronco, [(p, m + (b - 36 if k < 8 else b - 36 + (12 if b < 36 else 0)), 1, .9 if p % 12 == 0 else .6) for p, m in riff if (k + p) % 5], s, t, .5, .35, .4)
        toca(C[0], cuero, [(p, 0, 1, .7) for p in (6, 16, 18)], s, t, .2, -.4)
        toca(C[1], cello, [(p, b + (0 if p % 6 == 0 else 1 if p == 22 else 0), 1.8, 1 if p % 12 == 0 else .6) for p in (0, 4, 6, 10, 12, 16, 18, 22)], s, t, .66, -.25)
        toca(C[1], marco, [(p, 43, 1, v) for p, v in ((6, 1), (10, .5), (18, 1), (20, .4), (22, .6))], s, t, .55, .3)
        toca(C[2], tambor, [(p, 35 if p % 6 else 31, 1, .9 if p % 6 == 0 else .42) for p in range(0, 24, 2)], s, t, .62, .15)
        toca(C[2], tremolo, [(0, b + 24, 12, .8), (12, b + 30 if k % 2 else b + 27, 12, 1)], s, t, .34, -.35, .4)
    for desde in (0, 4):
        toca(C[1], bronce, [(p, m - 12 * (desde == 0 and m > 50), d, 1) for p, m, d in canto], s, desde * compas, .62, .1, .45); toca(C[2], coro, [(p, m + 12, d, .9) for p, m, d in canto], s, desde * compas, .55, -.1, .6)
    toca(C[1], cuerdas, [(p, m, d, 1) for p, m, d in medio], s, 8 * compas, .6, -.2, .5); toca(C[1], bronce, [(p, m - 12, d, .9) for p, m, d in medio], s, 8 * compas, .5, .2, .4)
    toca(C[2], coro, [(p, m, d, 1) for p, m, d in medio], s, 8 * compas, .6, 0, .6); toca(C[2], bronce, [(p, m, d, .75) for p, m, d in medio], s, 8 * compas, .35, -.2, .4)
    return C


def meganeura():
    """Siete octavos, rápido, en mi menor: nunca termina de apoyar, como volar. La tormenta son los tambores."""
    s = .098; compas = 14 * s; C = [Capa(40 * compas) for _ in range(3)]
    raiz = ([40] * 4 + [36] * 4 + [43] * 2 + [38] * 2 + [40] * 4) * 2 + [45, 45, 41, 41, 43, 43, 47, 47]
    menor = {40: (0, 7, 12, 15, 19), 36: (0, 7, 12, 16, 19), 43: (0, 7, 12, 16, 19), 38: (0, 7, 12, 16, 21), 45: (0, 7, 12, 15, 19), 41: (0, 7, 12, 16, 19), 47: (0, 7, 12, 16, 22)}
    vuelo = [(0, 64, 20), (20, 67, 8), (28, 71, 28), (56, 72, 20), (76, 71, 8), (84, 67, 28), (112, 74, 14), (126, 71, 14), (140, 69, 14), (154, 66, 14), (168, 64, 50)]
    alto = [(0, 72, 28), (28, 69, 28), (56, 74, 28), (84, 78, 26)]
    for k in range(40):
        t, b = k * compas, raiz[k]; ac = menor[b]
        toca(C[0], cello, [(p, b + ac[n], 1.7, .95 if p in (0, 4, 8) else .55) for p, n in ((0, 0), (2, 1), (4, 2), (6, 1), (8, 0), (10, 2), (12, 1))], s, t, .6, -.2)
        toca(C[0], tambor, [(0, 33, 1, 1), (8, 33, 1, .7)] + ([(12, 36, 1, .6), (13, 36, 1, .7)] if k % 4 == 3 else []), s, t, .85)
        toca(C[0], tronco, [(p, b + 24 + ac[n], 1, v) for p, n, v in ((0, 2, .8), (4, 3, .7), (8, 4, .8), (11, 3, .5))], s, t, .27, .4, .5)
        if k % 2 == 0: toca(C[0], pedal, [(0, b - 12, 28, 1)], s, t, .42); toca(C[0], cuerdas, [(0, b + 24 + ac[3] - 12, 28, .6)], s, t, .26, .2, .6)
        toca(C[1], marco, [(p, 48, 1, v) for p, v in ((2, .5), (4, 1), (6, .4), (10, .5), (12, 1))], s, t, .5, .3)
        toca(C[1], cello, [(p, b + 12 + ac[(0, 2, 3, 2, 4, 3, 2, 0, 3, 4, 3, 2, 3, 2)[p]], .8, .85 if p in (0, 4, 8) else .5) for p in range(14)], s, t, .36, .35)
        toca(C[2], tambor, [(p, 40 if p % 4 else 33, 1, 1 if p in (0, 4, 8, 12) else .4) for p in range(14)], s, t, .55, -.1)
        toca(C[2], tremolo, [(0, b + 24 + ac[2], 8, .8), (8, b + 24 + ac[3], 6, 1)], s, t, .3, -.4, .45)
    for desde in (0, 16):
        toca(C[1], cuerdas, [(p, m, d, 1) for p, m, d in vuelo], s, desde * compas, .62, -.1, .5); toca(C[1], bronce, [(p, m - 12, d, .8) for p, m, d in vuelo], s, desde * compas, .42, .2, .4)
        toca(C[2], coro, [(p, m, d, 1) for p, m, d in vuelo], s, desde * compas, .6, 0, .6)
    toca(C[1], bronce, [(p, m - 12, d, 1) for p, m, d in alto], s, 32 * compas, .58, .15, .4); toca(C[1], cuerdas, [(p, m, d, 1) for p, m, d in alto], s, 32 * compas, .6, -.2, .5)
    toca(C[2], coro, [(p, m, d, 1) for p, m, d in alto] + [(p, m - 5, d, .7) for p, m, d in alto], s, 32 * compas, .6, 0, .6)
    return C


TEMAS = {"arthropleura": arthropleura, "pholiderpeton": pholiderpeton, "meganeura": meganeura}

if __name__ == "__main__":
    salida = Path(sys.argv[1]); salida.mkdir(parents=True, exist_ok=True)
    for i, (nombre, hacer) in enumerate(TEMAS.items()):
        r = np.random.default_rng(310 + i); L = [c.lista() for c in hacer()]; L = [np.array([filtro(np.tile(c, 2), "high", 32)[len(c):] for c in x]) for x in L]
        # El mismo ajuste para las tres, así se suman bien. La fase 3 entera queda pareja entre temas.
        k = .15 / np.sqrt((sum(L) ** 2).mean())
        for j, x in enumerate(L):
            y = np.tanh(x * k * 1.05) / 1.05
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(salida / f"{nombre}_{j + 1}.ogg")],
                           input=y.T.astype(np.float32).tobytes(), check=True)
            print(f"{nombre:14} capa {j + 1}  {x.shape[1] / SR:.1f} s  pico {abs(y).max():.2f}  rms {20 * np.log10(np.sqrt((y ** 2).mean())):.1f} dB")
        print("   todo junto, pico", round(float(abs(sum(L) * k).max()), 2))
