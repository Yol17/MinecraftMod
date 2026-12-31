"""Música de las tres peleas. Todo sintetizado, compuesto acá.
Cada tema son tres capas del mismo largo que suenan a la vez: la 1 siempre, la 2 desde la fase 2 y la 3 en la última. El juego les mueve el volumen.
Los instrumentos no usan placas sueltas, burbujas ni zumbidos, que son los sonidos de los avisos.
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


def pata(m, d, v):
    """Una pata sola: toque de hueso, corto y con nota. De a doce hacen la ola."""
    t = T(.16); f = hz(m); return (np.sin(2 * np.pi * f * t) * np.exp(-t * 34) + .5 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-t * 60) + filtro(r.standard_normal(len(t)), "band", (700, 3200)) * np.exp(-t * 170) * .5) * v


def repta(m, d, v):
    """Cello que se arrastra de una nota a la otra sin levantar el arco. m = (desde, hasta)."""
    n = int((d + .12) * SR); t = np.linspace(0, 1, n); f = hz(m[0] + (m[1] - m[0]) * np.clip((t - .25) / .5, 0, 1)); y = np.zeros(n)
    for _ in range(5): y += 2 * ((np.cumsum(f * 2 ** (r.normal(0, .08) / 12)) / SR + r.random()) % 1) - 1
    return np.tanh(filtro(filtro(y / 5, "low", 380 + 1300 * v), "high", 45) * 1.6) * adsr(n, .03, .5, .12) * v


def raspa(m, d, v):
    """Costilla de hueso raspada, tipo güiro. Grave y a compás, para que no se confunda con el cascabel de la sacudida."""
    n = int(d * SR); k = np.cumsum(np.linspace(34, 22, n)) / SR % 1; return filtro(r.standard_normal(n) * np.exp(-k * 7), "band", (380, 1500)) * adsr(n, .02, .8, .06) * v * 1.6


def horno(m, d, v):
    """La turba que arde abajo: un soplido hondo que se aviva y se apaga."""
    n = int(d * SR); x = filtro(r.standard_normal(n), "band", (48, 260)); return x * np.sin(np.pi * np.arange(n) / n) ** 1.4 * v * 1.8


def brasa(m, d, v): t = T(.03); return filtro(r.standard_normal(len(t)), "band", (900, 4200)) * np.exp(-t * r.uniform(150, 500)) * v


def hierro(m, d, v):
    """Golpe de carbón y hierro: opaco, sin campana."""
    t = T(.9); f = hz(m); return (sum(np.sin(2 * np.pi * f * q * t + q) * np.exp(-t * c) * g for q, c, g in ((1, 5, 1), (1.47, 7, .8), (2.09, 10, .6), (3.41, 16, .4))) * .5 + filtro(r.standard_normal(len(t)), "band", (200, 1800)) * np.exp(-t * 40)) * v


def trino(m, d, v):
    """Dos notas pegadas que se alternan rapidísimo: el hormigueo."""
    n = int((d + .15) * SR); t = np.arange(n) / SR; k = np.sin(2 * np.pi * 11 * t) > 0; k = np.convolve(k.astype(float), np.ones(300) / 300, "same")
    return filtro(filtro(sierra(m, n, 4) * k + sierra(m + 1, n, 4) * (1 - k), "low", 2300), "high", 220) * adsr(n, .12, .05, .15) * v


def ola(capa, s, t, arriba, fuerza, ida=1, pasos=12, cada=1.):
    """Las patas de un ciempiés pisan en ola, de la cola a la cabeza: acá corre de un parlante al otro y baja por la escala."""
    escala = (0, 1, 3, 4, 6, 7, 9, 10)
    for i in range(pasos):
        x = i / (pasos - 1); j = pasos - 1 - i; m = arriba - 24 + 12 * (j // 8) + escala[j % 8]
        capa.pon(pata(m, 0, fuerza * (.35 + .65 * np.sin(np.pi * x) ** .8) * r.uniform(.8, 1.1)), max(0, t + i * cada * s + r.normal(0, .003)), ida * (1.7 * x - .85), .16)


def arthropleura():
    """Algo larguísimo que repta por un cráter encendido. No hay marcha ni melodía de héroe: olas de patas, un bajo que se arrastra
    de a medio tono, raspones de hueso y la turba que respira abajo. Avanza, se frena de golpe y vuelve a arrancar, como los bichos."""
    s = 60 / 126 / 6; compas = 24 * s; C = [Capa(28 * compas) for _ in range(3)]
    raiz = [38, 38, 39, 38, 38, 40, 39, 37] * 2 + [38, 39, 40, 41, 42, 43, 44, 45] + [38, 38, 38, 37]
    for k in range(28):
        t, b, quieto, sube = k * compas, raiz[k], k >= 24, 16 <= k < 24
        # 1: la turba, las patas y el cuerpo que se arrastra
        if k % 2 == 0: toca(C[0], horno, [(0, 0, 48, 1)], s, t, .5, 0, .1)
        for q in r.uniform(0, 24, 9): C[0].pon(brasa(0, 0, .1 * r.pareto(2.5) + .05), t + q * s, r.uniform(-.9, .9), .3)
        ola(C[0], s, t, 74 + b - 38, .95, 1); ola(C[0], s, t + 12 * s, 74 + b - 38, .8 if not quieto else .4, 1)
        if not quieto:
            toca(C[0], repta, [(0, (b, b), 5, 1), (6, (b, b + 1), 5, .75), (12, (b + 1, b), 5, .9), (18, (b - 2 if k % 2 else b + 3, b), 5.5, .8)], s, t, .62, -.1, .15)
            toca(C[0], tambor, [(0, 30, 1, 1), (9, 30, 1, .45), (12, 30, 1, .7)] + ([(18, 33, 1, .5), (21, 33, 1, .65)] if k % 4 == 3 else []), s, t, .62)
        else: toca(C[0], repta, [(0, (b, b - 1), 22, .55)], s, t, .6, 0, .3)
        # 2: hueso, hierro y una segunda ola que cruza al revés
        toca(C[1], raspa, [(p, 0, d, v) for p, d, v in (((0, 5, 1), (9, 2.5, .6), (12, 5, .9), (18, 2.5, .6), (21, 2.5, .8)) if not quieto else ((0, 10, .6),))], s, t, .5, .45, .25)
        toca(C[1], hierro, [(6, 45, 1, .8), (18, 44, 1, 1)] if not quieto else [(0, 38, 1, .7)], s, t, .5, -.3, .45)
        ola(C[1], s, t + 6 * s, 79 + b - 38, .62, -1); ola(C[1], s, t + 18 * s, 79 + b - 38, .62, -1)
        if not quieto:
            c = b + 12; toca(C[1], repta, [(0, (c, c + 1), 8, .8), (9, (c + 1, c - 1), 5, .7), (15, (c + 3, c), 8, 1)] if k % 2 == 0 else [(0, (c + 6, c + 3), 11, 1), (12, (c + 1, c), 11, .8)], s, t, .5, .2, .35)
        # 3: el enjambre; el cuerpo entero encima
        for q in range(4): ola(C[2], s, t + q * 6 * s, 86 + b - 38, .5, 1 if q % 2 else -1, 12, .5)
        toca(C[2], tambor, [(p, 36 if p % 6 else 31, 1, .95 if p % 12 == 0 else .5 if p % 6 == 0 else .34) for p in range(0, 24, 3)], s, t, .6 if not quieto else .35, .1)
        toca(C[2], trino, [(0, b + 36, 11.5, .7), (12, b + 37 if k % 2 else b + 36, 11.5, .95)], s, t, .3, -.35, .4)
        if sube or k % 4 == 3: toca(C[2], bronce, [(0, b, 10, 1), (0, b + 6, 10, .8), (12, b + 1, 10, 1), (12, b + 7, 10, .8)], s, t, .42, .1, .4)
        elif not quieto: toca(C[2], bronce, [(0, b, 3, 1), (0, b + 1, 3, .7), (15, b, 2, .8), (15, b + 1, 2, .6)], s, t, .42, .1, .4)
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


def ala(m, d, v):
    """Un batido: arco cortísimo y con aire. Van de a dos pares que no coinciden."""
    t = T(.24); n = len(t); return (filtro(filtro(sierra(m, n, 4, .07), "low", 900 + 2600 * v), "high", 200) + filtro(r.standard_normal(n), "band", (500, 2400)) * .22) * np.minimum(t / .012, 1) * np.exp(-t * 15) * v * 1.3


def tubo(m, d, v):
    """El árbol hueco cuando le pega el viento: una botella soplada del tamaño de una torre."""
    n = int((d + .9) * SR); t = np.arange(n) / SR; k = 1 + .25 * np.interp(t, np.arange(0, d + 2, .23), r.uniform(-1, 1, len(np.arange(0, d + 2, .23)))); f = hz(m) * (1 + .004 * np.sin(2 * np.pi * .7 * t))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) + .3 * np.sin(4 * np.pi * np.cumsum(f) / SR) + .12 * np.sin(6 * np.pi * np.cumsum(f) / SR)
    return (x * .7 + filtro(r.standard_normal(n), "band", (hz(m) * .94, hz(m) * 1.06)) * 2.2) * k * adsr(n, .45, 0, .9) * v


def planeo(m, d, v):
    """Cuerdas que caen o suben sin parar de una nota a otra: el vacío en la panza."""
    n = int((d + .3) * SR); t = np.linspace(0, 1, n); f = hz(m[0] + (m[1] - m[0]) * t ** 1.5); y = np.zeros(n)
    for _ in range(6): y += 2 * ((np.cumsum(f * 2 ** (r.normal(0, .13) / 12)) / SR + r.random()) % 1) - 1
    return filtro(filtro(y / 6, "low", 1000 + 1900 * v), "high", 160) * adsr(n, .15, 0, .3) * v


def cuerda_metal(m, d, v):
    """Alambre golpeado, como un címbalo húngaro: la electricidad hecha nota."""
    t = T(1.3); f = hz(m); return (sum(np.sin(2 * np.pi * f * k * (1 + .0007 * k * k) * t + k) * np.exp(-t * (2.6 + 1.7 * k)) / k ** .8 for k in (1, 2, 3, 4, 6)) * .6 + filtro(r.standard_normal(len(t)), "high", 2500) * np.exp(-t * 180) * .5) * v


def trueno(m, d, v):
    """Redoble lejano que rueda; no el chasquido del rayo, que es del juego."""
    n = int((d + 1.2) * SR); t = np.arange(n) / SR; k = np.interp(t, np.arange(0, d + 3, .11), r.uniform(.25, 1, len(np.arange(0, d + 3, .11)))); return filtro(r.standard_normal(n), "band", (34, 170)) * k * np.minimum(t / .06, 1) * np.exp(-t * 1.5) * v * 2.4


def flecha(capa, s, t, desde, notas, fuerza, ida=1, ins=None):
    """Sale disparada: una corrida que cruza de un parlante al otro en un suspiro."""
    for i, m in enumerate(notas): capa.pon((ins or cuerda_metal)(desde + m, 0, fuerza * (.45 + .55 * i / len(notas))), t + i * .5 * s, ida * (1.7 * i / (len(notas) - 1) - .85), .4)


def batido(m, d, v):
    """Un ala de verdad grande: el mismo arco corto, pero grave, con golpe de aire y rasposo."""
    t = T(.2); n = len(t); return np.tanh(((filtro(sierra(m, n, 4, .1), "low", 500 + 1500 * v) * 1.5 + filtro(r.standard_normal(n), "band", (120, 900)) * .5) * np.minimum(t / .006, 1) * np.exp(-t * 17)) * 2.2) * v * .7


def gruñido(m, d, v):
    """Metales graves apretados: el bicho te vio."""
    n = int((d + .25) * SR); t = np.arange(n) / SR; x = sierra(m, n, 5, .07) + sierra(m + 1, n, 3, .07) * .6; return np.tanh(filtro(x, "low", 260 + 1300 * v) * (1 + .5 * np.sin(2 * np.pi * 23 * t)) * 1.8) * adsr(n, .03, .5, .25) * v


def organo(m, d, v):
    """El árbol hueco con el viento a toda: ya no silba, brama."""
    n = int((d + .6) * SR); t = np.arange(n) / SR; y = sum(np.sin(2 * np.pi * hz(m + r.normal(0, .03)) * k * t + k) / k ** .7 for k in (.5, 1, 1.5, 2, 3, 4, 6)); return np.tanh((y * .5 + filtro(r.standard_normal(n), "band", (hz(m), hz(m) * 4)) * .3) * 1.1) * adsr(n, .02, .15, .6) * v


PASO_MEGA = .092


def meganeura():
    """Un cazador que vuela. Las alas siguen batiendo a destiempo, pero graves y encima tuyo; el bajo son dos notas pegadas que se acercan.
    Nada de campanas ni de escala luminosa: todo gira alrededor de medio tono y del tritono."""
    s = PASO_MEGA; compas = 12 * s; C = [Capa(48 * compas) for _ in range(3)]
    # acecha (0-7), se tira (8-15), acecha más cerca (16-23), la picada (24-35), la perdés de vista (36-41), vuelve (42-47)
    raiz = [40] * 6 + [41, 41] + [40, 40, 41, 41, 46, 46, 45, 43] + [43] * 6 + [44, 44] + [52, 51, 50, 49, 48, 47, 46, 45, 44, 43, 42, 41] + [40] * 6 + [40, 41, 42, 43, 44, 46]
    corrida = [0, 1, 3, 4, 6, 7, 9, 10, 12, 13, 15, 16]
    for k in range(48):
        t, b = k * compas, raiz[k]; acecha, tira, cae, lejos, vuelve = k < 8 or 16 <= k < 24, 8 <= k < 16, 24 <= k < 36, 36 <= k < 42, k >= 42; f = .5 if lejos else 1.
        # 1: alas graves que giran alrededor tuyo, y el bajo que se acerca
        giro = np.sin(2 * np.pi * k / 8)
        toca(C[0], batido, [(p, b + 12 + q, 1, v) for p, q, v in ((0, 0, 1), (3, 0, .7), (6, 1, .9), (9, 0, .7))], s, t, .95 * f, -.7 * giro, .2)
        toca(C[0], batido, [(p, b + 18 + q, 1, v) for p, q, v in ((0, 0, .8), (4, 1, .8), (8, 0, .8))], s, t, .8 * f, .7 * giro, .2)
        toca(C[0], batido, [(p, b + 12, 1, .3) for p in range(12) if p % 3 and p % 4], s, t, .8 * f, 0, .2)
        if not lejos:
            toca(C[0], cello, [(p, b - 12 + q, d, v) for p, q, d, v in (((0, 0, 2.6, 1), (3, 1, 2.6, .8), (6, 0, 2.6, 1), (9, 1, 1.2, .8), (10.5, 1, 1.2, .9)) if not acecha or k % 2 else ((0, 0, 4, 1), (6, 1, 4, .85)))], s, t, 1.0, 0, .15)
            toca(C[0], tambor, [(0, 28, 1, 1), (6, 28, 1, .75)] + ([(9, 31, 1, .6), (10, 31, 1, .7), (11, 31, 1, .8)] if k % 4 == 3 else []), s, t, .8)
        if k % 2 == 0: toca(C[0], pedal, [(0, b - 12, 11, 1), (12, raiz[k + 1] - 12, 11, 1)], s, t, .4)
        # 2: gruñidos, corridas que te pasan por arriba y golpes secos en el contratiempo
        if not lejos:
            toca(C[1], marco, [(p, 43, 1, v) for p, v in ((2, .5), (3, 1), (5, .5), (8, .6), (9, 1), (11, .7))], s, t, .7, .35)
            toca(C[1], cello, [(p, b + (0, 1, 0, 6, 0, 1, 0, 0, 6, 7, 6, 1)[p], .8, .95 if p % 3 == 0 else .55) for p in range(12)], s, t, .6, -.3, .15)
        if acecha and k % 4 in (1, 3): toca(C[1], gruñido, [(0, b - 12, 7, .8 if k % 4 == 1 else 1)], s, t, .8, .1, .35)
        if tira or vuelve: toca(C[1], gruñido, [(0, b, 2, 1), (4.5, b, 2, .8), (9, b + 1, 2.5, 1)], s, t, .75, .1, .3)
        if tira or k % 8 == 7: flecha(C[1], s, t + 3 * s, b + 12, corrida if k % 2 else corrida[::-1], .75, 1 if k % 2 else -1, batido)
        if cae and k % 4 == 0: toca(C[1], planeo, [(0, (b + 31, b + 8), 46, 1), (0, (b + 30, b + 2), 46, .9), (0, (b + 25, b + 1), 46, .8)], s, t, .85, 0, .45)
        if lejos and k % 2 == 0: toca(C[1], trino, [(0, 64, 22, .6)], s, t, .42, .8 if k % 4 else -.8, .6)
        # 3: ya la tenés encima
        toca(C[2], tambor, [(p, 36 if p % 3 else 31, 1, v) for p, v in ((0, 1), (1, .35), (2, .4), (3, .8), (5, .5), (6, .95), (7, .35), (8, .45), (9, .85), (10, .55), (11, .65))], s, t, .62 if not lejos else .3, -.1)
        toca(C[2], batido, [(p + .5, b + 24 + (0, 1, 0)[p % 3], 1, .8 if p % 3 == 0 else .45) for p in range(12)], s, t, .75 * f, .6 if k % 2 else -.6, .3)
        toca(C[2], tremolo, [(0, b + 24 + (12 if b < 43 else 0), 11.5, .8), (0, b + 25 + (12 if b < 43 else 0), 11.5, .7)], s, t, .3 if not lejos else .18, -.3, .4)
        if k % 2 == 0: toca(C[2], planeo, [(0, (b + 18, b + 31), 9, .9), (10, (b + 31, b + 12), 13, 1)], s, t, .5, .5 if k % 4 else -.5, .45)
        if not lejos and k % 4 in (0, 2): toca(C[2], bronce, [(0, b, 5, 1), (0, b + 6, 5, .85), (6, b + 1, 5, .9), (6, b + 7, 5, .75)], s, t, .5, 0, .35)
    return C


def junta():
    """Ella sube y junta la tormenta. Se callan las alas: queda un golpe que se apura, el trueno que crece y cuerdas que trepan.
    El juego avisa 4,2 segundos; si algún día avisa más, las cuerdas se quedan arriba temblando."""
    C = Capa(13.5); t = 0
    while t < 4.15: k = t / 4.2; C.pon(tambor(26 + 5 * k, 0, .45 + .55 * k), t, 0, .3); t += .62 - .5 * k
    for q in range(30): t = 4.2 + q * .11; C.pon(tambor(31, 0, .5), t, 0, .3)
    env = lambda x, a, b: x * np.linspace(a, b, len(x)) ** 1.5
    for i in range(3): C.pon(env(trueno(0, 2.2, 1) * 1.2, .5 + .25 * i, 1), i * 1.4, (-.5, .5, 0)[i], .4)
    C.pon(trueno(0, 4, .9), 4.2, 0, .4)
    for a, b, l in ((40, 64, -.4), (41, 70, .4), (34, 58, 0)): C.pon(env(planeo((a, b), 4.2, 1), .25, 1), 0, l, .4); C.pon(tremolo(b, 5, .7), 4.15, l, .4)
    C.pon(env(gruñido(28, 4.1, 1), .3, 1), 0, 0, .3); C.pon(env(organo(28, 3.2, 1), .1, 1) * .6, 1, 0, .4)
    return [C]


def tormenta():
    """El árbol brama como un órgano y cada golpe es un rayo. Es otro tema: el de volar era nervioso; este es enorme y se te viene encima."""
    s = PASO_MEGA; compas = 12 * s; C = Capa(16 * compas); raiz = [28, 28, 29, 29, 34, 34, 33, 31, 28, 28, 29, 32, 35, 35, 34, 29]
    rayos = [(0, 1), (7.6, .8), (15.2, 1), (22.8, .75), (30.4, 1), (38, .9)]
    for k in range(16):
        t, b = k * compas, raiz[k]
        toca(C, organo, [(0, b, 11.5, 1), (0, b + 12, 11.5, .9), (0, b + 18, 11.5, .7), (0, b + 24, 6, .7), (6, b + 25, 5.5, .8)], s, t, .42, 0, .4)
        toca(C, tambor, [(p, 38 if p % 3 else 33, 1, .9 if p % 3 == 0 else .5) for p in range(12)], s, t, .6, .15)
        toca(C, cello, [(p, b + 12 + (0, 1, 0, 6, 7, 6, 1, 0, 1, 10, 7, 6)[p], .85, 1 if p % 3 == 0 else .7) for p in range(12)], s, t, .75, -.3)
        toca(C, tremolo, [(0, b + 36, 5.8, 1), (0, b + 42, 5.8, .9), (6, b + 37, 5.8, 1), (6, b + 43, 5.8, .9)], s, t, .42, .3, .4)
        if k % 2 == 0: toca(C, planeo, [(0, (b + 30, b + 49), 10, 1), (11, (b + 49, b + 24), 12, 1)], s, t, .5, .6 if k % 4 else -.6, .5)
        if k % 4 == 0:
            toca(C, coro, [(0, b + 24, 22, 1), (0, b + 30, 22, .9), (24, b + 25, 22, 1), (24, b + 32, 22, .9)], s, t, .6, 0, .6)
            for p, v in rayos: # un golpe cada siete décimas, el ritmo con el que caen los rayos
                toca(C, tambor, [(p, 24, 1, v), (p + .3, 26, 1, v * .8)], s, t, 1.3, 0, .5); toca(C, gruñido, [(p, b, 3, v)], s, t, .9, 0, .4); toca(C, hierro, [(p, 33, 1, v)], s, t, .7, .2, .5)
            toca(C, trueno, [(0, 0, 20, 1), (24, 0, 20, .9)], s, t, .45, .3, .5)
    return [C]


TEMAS = {"arthropleura": arthropleura, "pholiderpeton": pholiderpeton, "meganeura": meganeura, "meganeura_gather": junta, "meganeura_tempest": tormenta}

if __name__ == "__main__":
    salida = Path(sys.argv[1]); salida.mkdir(parents=True, exist_ok=True)
    for i, (nombre, hacer) in enumerate(TEMAS.items()):
        r = np.random.default_rng(310 + i); L = [c.lista() for c in hacer()]; L = [np.array([filtro(np.tile(c, 2), "high", 32)[len(c):] for c in x]) for x in L]
        # El mismo ajuste para las tres, así se suman bien. La fase 3 entera queda pareja entre temas.
        k = {'meganeura_gather': .11, 'meganeura_tempest': .2}.get(nombre, .15) / np.sqrt((sum(L) ** 2).mean())
        for j, x in enumerate(L):
            y = np.tanh(x * k * 1.05) / 1.05
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(salida / (f"{nombre}_{j + 1}.ogg" if len(L) > 1 else f"{nombre}.ogg"))],
                           input=y.T.astype(np.float32).tobytes(), check=True)
            print(f"{nombre:18} capa {j + 1}  {x.shape[1] / SR:.1f} s  pico {abs(y).max():.2f}  rms {20 * np.log10(np.sqrt((y ** 2).mean())):.1f} dB")
        print("   todo junto, pico", round(float(abs(sum(L) * k).max()), 2))
