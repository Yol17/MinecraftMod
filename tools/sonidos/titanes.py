"""Sonidos de los tres titanes del Carbonífero.
Arthropleura y Meganeura son sintetizados: los bichos no tienen voz. El Pholiderpeton usa además las grabaciones CC0 de ./fuentes (ver CREDITOS.txt).
Cada aviso tiene un ritmo y una altura que no se repiten, para reconocer el ataque sin mirar.
Uso: python3 tools/sonidos/titanes.py carpeta_de_salida [parte_del_nombre]"""
import subprocess, sys, zlib
from pathlib import Path
import numpy as np
import generar_sonidos as g
from generar_sonidos import SR, curva, filtro, lento, leer, tono, raspar, pecho, aire, saturar, bordes

r = np.random.default_rng(1)
N = lambda s: int(s * SR)
T = lambda s: np.arange(N(s)) / SR
ruido = lambda s: r.standard_normal(N(s))


# --- herramientas ---

def junta(*capas):
    """Cada capa es (sonido, cuándo entra, fuerza). Lleva cada una al mismo pico antes de mezclar."""
    y = np.zeros(max(N(d) + len(x) for x, d, _ in capas))
    for x, d, v in capas: y[N(d):N(d) + len(x)] += x / (abs(x).max() + 1e-9) * v
    return y


def barrido(x, f, ancho=.5):
    """Banda que se mueve: f son puntos (momento, Hz); ancho, en octavas."""
    n, h = 1024, 256; v = np.hanning(n); p = np.pad(x, n); y = np.zeros(len(p) + n); w = np.zeros(len(y)); hz = np.maximum(np.fft.rfftfreq(n, 1 / SR), 20)
    k = range(0, len(p) - n, h); fs = np.exp(np.interp(np.linspace(-n / len(x), 1 + n / len(x), len(k)), [a for a, _ in f], np.log([b for _, b in f])))
    for i, c in zip(k, fs):
        y[i:i + n] += np.fft.irfft(np.fft.rfft(p[i:i + n] * v) * np.exp(-(np.log2(hz / c) / ancho) ** 2), n) * v; w[i:i + n] += v * v
    return (y / np.maximum(w, .1))[n:n + len(x)]


def modos(f, cae, largo=.25):
    """Cómo suena un cuerpo duro al que le pegan: varias notas que no afinan entre sí."""
    t = T(largo); return sum(np.sin(2 * np.pi * a * t + r.uniform(0, 6)) * np.exp(-t * b) * v for a, b, v in zip(f, cae, (1, .75, .55, .4, .3)))


def placa(tam=1.):
    """Dos placas de quitina que se tocan: seco, hueco, sin campana."""
    q = r.uniform(.88, 1.14) / tam
    x = modos([310 * q, 720 * q, 1290 * q, 2350 * q, 3900 * q], [55, 80, 110, 160, 230], .14)
    x[:N(.006)] += filtro(ruido(.006), "high", 1200) * .8; return x


def golpe(f0, f1, dura, cae=9.):
    t = T(dura); f = f1 + (f0 - f1) * np.exp(-t * 28); x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * cae)
    return np.tanh(x * 1.8) + filtro(ruido(dura), "low", 420) * np.exp(-t * cae * 2.4) * 1.3


def suelta(dura, momentos, hacer, fuerza=lambda k: 1.):
    """Reparte muchos ruiditos en el tiempo."""
    y = np.zeros(N(dura) + N(.5))
    for m in momentos:
        x = hacer(); i = N(m)
        if i < N(dura): x = x[:len(y) - i]; y[i:i + len(x)] += x * fuerza(m / dura)
    return y[:N(dura)]


def ritmo(dura, puntos, azar=.0):
    """Momentos de golpes que se van apurando o frenando: puntos (momento, golpes por segundo)."""
    fase = np.cumsum(curva(puntos, N(dura))) / SR; m = np.searchsorted(fase, np.arange(0, fase[-1])) / SR
    return np.clip(m + r.normal(0, 1, len(m)) * azar, 0, dura)


def lluvia(dura, puntos):
    """Lo mismo pero al azar, como chispas o piedritas."""
    p = curva(puntos, N(dura)) / SR; return np.flatnonzero(r.random(N(dura)) < p) / SR


def rasqueta(dura, puntos, f=(620, 1150, 1900, 3100), cae=(130, 170, 220, 300)):
    """Estridular: una pata dentada que raspa contra la placa. Es la voz de un bicho."""
    d = np.zeros(N(dura)); m = ritmo(dura, puntos); d[np.clip((m * SR).astype(int), 0, len(d) - 1)] = r.uniform(.6, 1, len(m))
    return np.convolve(d, modos(f, cae, .06))[:len(d)] + np.convolve(d, filtro(ruido(.004), "high", 900))[:len(d)] * .35


def siseo(dura, f, env, tiembla=0.):
    x = barrido(ruido(dura), f, .75) * curva(env, N(dura))
    return x * (1 + tiembla * np.sign(np.sin(2 * np.pi * 31 * T(dura)))) if tiembla else x


def silaba(dura, k=1.):
    """Un chirrido de grillo: dientes muy seguidos y desparejos contra un borde duro. Todo agudo: abajo de 1500 Hz ya suena a garganta."""
    d = np.zeros(N(dura)); m = ritmo(dura, [(0, 210), (1, 330)], .0007); d[np.clip((m * SR).astype(int), 0, len(d) - 1)] = r.uniform(.4, 1, len(m)); q = k * r.uniform(.96, 1.04)
    x = np.convolve(d, modos([2300 * q, 3150 * q, 4400 * q, 6300 * q], [420, 500, 650, 900], .02))[:len(d)]
    return filtro(x, "high", 1500, 4) * curva([(0, 0), (.6, 1), (.85, .8), (1, 0)], N(dura))


def chirrin(dura, puntos, env):
    """Sílabas en fila, con su ritmo: es lo que hace que se escuche como un bicho."""
    m = list(ritmo(dura, puntos, .004)); y = np.zeros(N(dura) + N(.4))
    for i, a in enumerate(m):
        x = silaba(min(.13, max(.03, ((m[i + 1] if i + 1 < len(m) else dura) - a) * .72)), 1 + .06 * (i % 2)); y[N(a):N(a) + len(x)] += x
    return y[:N(dura)] * curva(env, N(dura))


def silbido(dura, k=1.):
    """Cucaracha silbadora: aire a presión por los agujeros del costado. Entra de golpe y se va."""
    x = barrido(ruido(dura), [(0, 3000 * k), (.25, 4300 * k), (1, 2300 * k)], .7); return x * curva([(0, 0), (.07, 1), (.5, .6), (1, 0)], N(dura)) * (1 + .3 * lento(N(dura), 70))


def boca(dura, a, b):
    """Aire que pasa por una boca enorme: dos resonancias, más un poco de moco."""
    n = N(dura); x = ruido(dura); y = junta((barrido(x, a, .4), 0, 1), (barrido(x, b, .3), 0, .5), (filtro(x, "band", (2400, 5200)), 0, .12)); return y * (1 + .4 * lento(n, 38))


def soplo(dura, a, b): return boca(dura, [(0, a[1]), (1, a[0])], [(0, b[1]), (1, b[0])]) * curva([(0, 0), (.06, 1), (.4, .5), (1, 0)], N(dura))


def jadeo(dura, k): return boca(dura, [(0, 620 * k), (.6, 760 * k), (1, 700 * k)], [(0, 1500 * k), (1, 1750 * k)]) * curva([(0, 0), (.25, .7), (.65, 1), (.9, .75), (1, 0)], N(dura))


def fuego(dura, env, chispas=45):
    n = N(dura); base = filtro(ruido(dura), "band", (45, 480)) * (1 + .5 * lento(n, 9)); alto = filtro(ruido(dura), "band", (700, 3600)) * (1 + .7 * lento(n, 16)) * .22
    c = suelta(dura, lluvia(dura, [(0, chispas), (1, chispas)]), lambda: filtro(ruido(.012), "band", (900, 6500)) * np.exp(-T(.012) * r.uniform(200, 700)) * r.pareto(2.2))
    return junta(((base + alto) * curva(env, n), 0, 1), (np.clip(c, -4, 4) * curva(env, n), 0, .55))


def tierra(dura, env, corte=170, piedras=30):
    """La turba que se mueve: grave, con terrones."""
    n = N(dura); x = filtro(ruido(dura), "band", (30, corte)) * (1 + .6 * lento(n, 13))
    c = suelta(dura, lluvia(dura, [(0, piedras), (1, piedras)]), lambda: filtro(ruido(.05), "band", (180, 1100)) * np.exp(-T(.05) * r.uniform(60, 160)) * r.uniform(.2, 1))
    return junta((x * curva(env, n), 0, 1), (c * curva(env, n), 0, .6))


def madera(dura=1.1, veces=9):
    y = suelta(dura, np.sort(np.abs(r.normal(0, .2, veces))), lambda: modos([170 * r.uniform(.8, 1.3), 390 * r.uniform(.8, 1.2), 840 * r.uniform(.8, 1.2), 1700], [30, 45, 70, 120], .2) + filtro(ruido(.2), "band", (500, 4500)) * np.exp(-T(.2) * 70) * 1.6, lambda k: np.exp(-k * 2.5))
    return y


def burbuja(tam=1.):
    d = r.uniform(.05, .12) * tam; t = T(d); f = r.uniform(130, 330) / tam * (1 + 1.3 * (t / d) ** 1.5)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * t / d) ** .7


def gorgoteo(dura, puntos, tam=1.): return suelta(dura, lluvia(dura, puntos), lambda: burbuja(tam * r.uniform(.7, 1.3)) * r.uniform(.4, 1))


def salpicon(dura=1., fuerte=1.):
    """Barro espeso: cae pesado y después gotea."""
    t = T(dura); x = barrido(ruido(dura), [(0, 1500), (.25, 700), (1, 380)], .95) * np.minimum(t / .012, 1) * np.exp(-t * 5 / dura)
    return junta((x, 0, 1), (gorgoteo(dura, [(0, 10), (.2, 60), (1, 6)], .8) * np.exp(-t * 2.4 / dura), .03, .5 * fuerte))


def latigo(dura, f, env): return barrido(ruido(dura), f, .55) * curva(env, N(dura))


def alas(dura, f, env, filo=1.):
    """Cuatro alas: dos pares que baten casi juntos. Cada batido empuja aire y hace vibrar la membrana."""
    n = N(dura); y = np.zeros(n); hz = curva(f, n)
    for par, d in ((1, 0), (1.018, .37)):
        fase = np.cumsum(hz * par * (1 + .012 * lento(n, 9))) / SR + d; k = fase % 1
        y += np.tanh((np.exp(-7 * k) - .14) * 2.2) * 1.0 + filtro(ruido(dura), "band", (260, 2600)) * np.exp(-5 * k) * .55 * filo + np.sin(2 * np.pi * fase * 11) * np.exp(-6 * k) * .35 * filo
    return filtro(filtro(y, "high", 45), "low", 5200) * curva(env, n)


def chispas(dura, puntos, env=((0, 1), (1, 1)), grueso=1.):
    """Arcos eléctricos: ráfagas cortas y ásperas."""
    c = suelta(dura, lluvia(dura, puntos), lambda: (lambda d: filtro(ruido(d), "band", (1100 / grueso, 8500)) * np.sign(np.sin(2 * np.pi * r.uniform(90, 230) * T(d))) * np.exp(-T(d) * 3 / d))(r.uniform(.006, .035)) * r.uniform(.3, 1))
    return c * curva(env, N(dura))


def electrico(dura, f, env):
    """El zumbido de algo que se carga: áspero y con nota."""
    n = N(dura); fase = np.cumsum(curva(f, n) * (1 + .01 * lento(n, 30))) / SR
    x = np.tanh(3 * np.sin(2 * np.pi * fase)) * .5 + np.sin(2 * np.pi * fase * 2.01) * .5 + np.sin(2 * np.pi * fase * 3.52) * .3
    return filtro(x * (1 + .35 * lento(n, 60)), "low", 6000) * curva(env, n)


def rayo(dura=1.6, cerca=1.):
    t = T(dura); seco = filtro(ruido(dura), "high", 700) * np.exp(-t * 34) * 2.2 * cerca + filtro(ruido(dura), "band", (200, 3500)) * np.exp(-t * 11) * (1 + .9 * lento(len(t), 55))
    return seco + filtro(ruido(dura), "band", (32, 210)) * np.minimum(t / .03, 1) * np.exp(-t * 3.2) * (1 + .7 * lento(len(t), 11)) * 2.6


def chirrido(dura, f, env, aspero=70.):
    """El grito de la Meganeura: el borde del ala raspando, muy apretado. Áspero, no un silbido."""
    n = N(dura); fase = np.cumsum(curva(f, n) * (1 + .03 * lento(n, 22))) / SR
    x = sum(np.sin(2 * np.pi * fase * k + p) / k ** .7 for k, p in ((1, 0), (2.03, 1), (2.98, 2), (4.1, 4), (5.3, 5)))
    p = np.exp(-3 * ((np.cumsum(aspero * (1 + .15 * lento(n, 18))) / SR) % 1)); return np.tanh(x * p * 1.5 + filtro(ruido(dura), "band", (1200, 5000)) * p * .5) * curva(env, n)


def garganta(vaca, a, b, v, hz, hondo=.75, chancho=.35, grave=1.2):
    """Bramido del anfibio: vaca y toro muy bajados, raspados y con el pecho lleno."""
    x = raspar(tono(leer(vaca, a, b), v), hz, hondo); t = raspar(tono(leer("toros", 3.05, 4.3), [(0, .42), (.3, .5), (1, .34)]), hz * .8, .6); c = tono(leer("chancho_a", .1, 2.0), [(0, .42), (1, .32)])
    y = pecho(junta((x, 0, 1), (t, .02, .6), (c, 0, chancho)), grave, 120); return saturar(y + aire(y, .4), 1.8)


def croar(dura, f, pulsos, env, seco=42):
    """Croar grandote: una garganta que se abre y se cierra. Distinto de un rugido porque se cuentan los golpes."""
    n = N(dura); fase = np.cumsum(curva(f, n)) / SR; m = ritmo(dura, pulsos); y = np.zeros(n)
    voz = sum(np.sin(2 * np.pi * fase * k) * v for k, v in ((1, 1), (2, .9), (3, .7), (5, .45), (7, .3), (11, .15)))
    p = np.zeros(n + N(.2)); q = np.minimum(T(.2) / .006, 1) * np.exp(-T(.2) * seco)
    for a in m: i = min(N(a), n - 1); p[i:i + len(q)] = np.maximum(p[i:i + len(q)], q)
    y = (voz + filtro(ruido(dura), "band", (150, 1500)) * .7) * p[:n]; return np.tanh(y * .9) * curva(env, n)


def afuera(x, cola=.5, nivel=.25, corte=1700):
    n = N(cola); e = filtro(r.standard_normal(n) * np.exp(-np.arange(n) / n * 5), "low", corte); e[:N(.018)] = 0; k = 2 ** int(np.ceil(np.log2(len(x) + n)))
    y = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(e, k), k)[:len(x) + n]; return np.pad(x, (0, n)) + y / (abs(y).max() + 1e-9) * abs(x).max() * nivel


def fin(x, rms, entra=.004, sale=.12):
    """Volumen parejo entre sonidos: mide lo que se escucha en un parlante chico (de 120 Hz para arriba) y la parte fuerte, no la cola."""
    x = filtro(x, "high", 34); o = filtro(x, "high", 120) ** 2; b = N(.05); o = o[:len(o) // b * b].reshape(-1, b).mean(1); o = np.sqrt(np.sort(o)[-max(3, len(o) // 3):].mean())
    x = x / (o + 1e-9) * 10 ** (rms / 20); x = np.where(abs(x) > .55, np.sign(x) * (.55 + .34 * np.tanh((abs(x) - .55) / .34)), x); return bordes(x, entra, min(sale, len(x) / SR / 2))


# --- Arthropleura: placas, patas, siseo y brasas ---

def patas(dura, puntos, tam=1.4, env=((0, 1), (1, 1))):
    """Treinta pares de patas que pisan en ola."""
    return suelta(dura, ritmo(dura, puntos, .006), lambda: junta((placa(tam), 0, .7), (filtro(ruido(.05), "band", (90, 700)) * np.exp(-T(.05) * 70), 0, 1)) * r.uniform(.5, 1)) * curva(env, N(dura))


def coraza(dura, puntos, tam=1., env=((0, 1), (1, 1))): return suelta(dura, ritmo(dura, puntos, .003), lambda: placa(tam) * r.uniform(.6, 1)) * curva(env, N(dura))


ARTRO = {
    # Se despierta: tres silbidos de aire por los costados y un chirrido de grillo que se apura. Nada de garganta.
    "roar": lambda: fin(afuera(junta(*[(silbido(d, k), a, .8) for a, d, k in ((0, .5, .8), (.55, .5, .95), (1.1, 1.3, 1.15))], (chirrin(2.4, [(0, 7), (.5, 13), (1, 9)], [(0, .2), (.45, 1), (.8, .8), (1, 0)]), .25, .85),
                                     (patas(2.3, [(0, 14), (.5, 44), (1, 16)], 1.1, [(0, .4), (.5, 1), (1, 0)]), .1, .6), (tierra(2., [(0, .3), (.3, 1), (1, 0)]), 0, .45)), .6, .18, 5000), -14, .02, .4),
    # Embestida: rasca el piso, tres veces y cada vez más seguido. Se cuenta: rrras, rrras, rras.
    "charge_warn": lambda: fin(junta(*[(patas(d, [(0, 30), (1, 85)], 1.5, [(0, .2), (.75, 1), (1, 0)]), a, v) for a, d, v in ((0, .5, .7), (.55, .42, .85), (1.0, .42, 1))],
                                     *[(siseo(d, [(0, 500), (1, 1700)], [(0, 0), (.8, 1), (1, 0)]), a, .4) for a, d in ((0, .5), (.55, .42), (1.0, .42))]), -17, .02, .05),
    "charge": lambda: fin(afuera(junta((patas(.9, [(0, 90), (1, 55)], 1.6, [(0, 1), (1, .1)]), 0, 1), (siseo(.8, [(0, 2600), (1, 700)], [(0, 1), (1, 0)]), 0, .7), (golpe(120, 44, .5), 0, .8))), -13),
    "step1": lambda: fin(patas(.24, [(0, 52), (1, 40)], 1.7, [(0, 1), (1, .2)]), -21), "step2": lambda: fin(patas(.24, [(0, 44), (1, 56)], 1.5, [(0, .7), (.4, 1), (1, .1)]), -21), "step3": lambda: fin(patas(.24, [(0, 60), (1, 34)], 1.9, [(0, 1), (1, .1)]), -21),
    "crash": lambda: fin(afuera(junta((golpe(150, 38, .8, 6), 0, 1), (madera(1.1, 12), 0, .95), (coraza(.7, [(0, 70), (1, 12)], 1.2, [(0, 1), (1, 0)]), .03, .5)), .8, .3), -11, .002, .4),
    # Mareado: las placas sueltas bajan de ritmo, como una moneda al revés.
    "stunned": lambda: fin(junta((coraza(1.6, [(0, 22), (1, 5)], .95, [(0, 1), (1, .3)]), 0, 1), (rasqueta(1.5, [(0, 40), (.5, 20), (1, 11)], (260, 540, 980, 1500)) * curva([(0, .8), (1, 0)], N(1.5)), .05, .7)), -18, .01, .3),
    "dig": lambda: fin(junta((tierra(1.3, [(0, .4), (.4, 1), (1, .1)], 260, 110), 0, 1), (patas(1.1, [(0, 60), (1, 35)], 1.8, [(0, 1), (1, 0)]), 0, .5)), -15, .02, .3),
    "tunnel1": lambda: fin(tierra(.55, [(0, .2), (.4, 1), (1, 0)], 210, 60), -20, .05, .2), "tunnel2": lambda: fin(tierra(.55, [(0, .1), (.6, 1), (1, 0)], 240, 75), -20, .05, .2),
    # Sale de abajo: el piso late y sube de tono hasta reventar.
    "erupt_warn": lambda: fin(junta((barrido(ruido(1.5), [(0, 75), (.6, 130), (1, 330)], .6) * curva([(0, .2), (1, 1)], N(1.5)), 0, 1), (suelta(1.5, ritmo(1.5, [(0, 4), (1, 15)]), lambda: golpe(95, 55, .18, 16), lambda k: .4 + .6 * k), 0, .8),
                                    (tierra(1.5, [(0, .1), (1, 1)], 300, 90), 0, .6)), -16, .05, .04),
    "siege_warn": lambda: fin(junta((barrido(ruido(.75), [(0, 110), (1, 420)], .6) * curva([(0, .4), (1, 1)], N(.75)), 0, 1), (suelta(.75, ritmo(.75, [(0, 9), (1, 21)]), lambda: golpe(110, 65, .12, 22)), 0, .8), (tierra(.75, [(0, .4), (1, 1)], 320, 120), 0, .6)), -16, .02, .03),
    "burst": lambda: fin(afuera(junta((golpe(170, 36, 1.0, 5), 0, 1), (tierra(1.3, [(0, 1), (.2, .8), (1, 0)], 500, 170), 0, .9), (siseo(1., [(0, 3000), (1, 900)], [(0, 1), (1, 0)]), .02, .45), (coraza(.8, [(0, 55), (1, 14)], 1.3, [(0, 1), (1, 0)]), .08, .45)), .9, .35), -11, .002, .4),
    # Sacudida: cascabel. Empieza de golpe, agudo y parejo: es para salir ya.
    "thrash_warn": lambda: fin(junta((coraza(.62, [(0, 46), (1, 58)], .55, [(0, .8), (1, 1)]), 0, 1), (siseo(.62, [(0, 3300), (1, 4600)], [(0, .7), (.2, 1), (1, .9)], .4), 0, .75)), -15, .003, .04),
    "thrash": lambda: fin(afuera(junta((latigo(.5, [(0, 350), (.35, 1500), (1, 260)], [(0, 0), (.3, 1), (1, 0)]), 0, 1), (coraza(.5, [(0, 95), (1, 20)], 1.1, [(0, 1), (1, 0)]), .1, .8), (golpe(130, 45, .5, 9), .12, .8)), .5), -12, .01, .2),
    # Rueda: trinquete. Cada placa que encastra sube un escalón y se apura; termina en un cierre.
    "curl_warn": lambda: fin(junta((suelta(1.72, m := ritmo(1.72, [(0, 5), (1, 17)]), (lambda it: lambda: placa(1.7 - .95 * next(it)))(iter(np.linspace(0, 1, 60)))), 0, 1), (chirrin(1.7, [(0, 6), (1, 20)], [(0, .2), (1, 1)]), 0, .35),
                                   (golpe(140, 60, .3, 14), 1.68, .9), (placa(1.8), 1.68, .9)), -16, .01, .15),
    "roll1": lambda: fin(junta((golpe(105, 48, .3, 13), 0, 1), (coraza(.3, [(0, 34), (1, 34)], 1.5), 0, .55), (fuego(.3, [(0, 1), (1, .4)], 60), 0, .4)), -17, .004, .08),
    "roll2": lambda: fin(junta((golpe(118, 52, .3, 13), 0, 1), (coraza(.3, [(0, 40), (1, 28)], 1.35), 0, .55), (fuego(.3, [(0, 1), (1, .4)], 60), 0, .4)), -17, .004, .08),
    "trapped": lambda: fin(afuera(junta((golpe(140, 34, .9, 5), 0, .9), (tierra(1.1, [(0, 1), (1, 0)], 420, 140), 0, .6), (chirrin(1.7, [(0, 19), (.5, 14), (1, 8)], [(0, 1), (.7, .8), (1, 0)]), .22, 1), (patas(1.7, [(0, 48), (1, 20)], .9, [(0, 1), (1, .2)]), .25, .65), (silbido(.6, 1.1), .2, .5)), .6, .2, 5000), -13, .002, .3),
    # Incendio: el único que no se esquiva. Un corazón que se apura adentro de un horno que se prende.
    "wildfire_warn": lambda: fin(junta((fuego(3.2, [(0, .1), (.6, .5), (1, 1)], 70), 0, .9), (suelta(3.2, sum(([a, a + .15] for a in ritmo(3.1, [(0, 1.3), (1, 4.2)])), []), lambda: golpe(105, 50, .22, 15), lambda k: .55 + .45 * k), 0, 1),
                                       (barrido(ruido(3.2), [(0, 220), (.7, 700), (1, 2400)], .4) * curva([(0, .05), (.8, .6), (1, 1)], N(3.2)), 0, .6), (rasqueta(3.2, [(0, 20), (1, 150)], (240, 500, 1000, 1900)) * curva([(0, 0), (.5, .3), (1, 1)], N(3.2)), 0, .4)), -15, .05, .03),
    "wildfire": lambda: fin(afuera(junta((golpe(160, 32, 1.4, 3.4), 0, .9), (fuego(3.3, [(0, 1), (.7, .8), (1, 0)], 120), 0, 1), (barrido(ruido(2.2), [(0, 2600), (.3, 900), (1, 300)], .8) * curva([(0, 1), (.3, .7), (1, 0)], N(2.2)), 0, .8)), .9, .3), -11, .002, .6),
    "crust": lambda: fin(afuera(junta((suelta(.7, np.sort(np.abs(r.normal(0, .12, 26))), lambda: placa(r.uniform(.35, 1.)), lambda k: np.exp(-k * 2)), 0, 1), (filtro(ruido(.25), "band", (1200, 7500)) * np.exp(-T(.25) * 30), 0, .9), (golpe(170, 80, .2, 20), 0, .55), (suelta(.8, lluvia(.8, [(0, 40), (1, 4)]), lambda: placa(.4) * r.uniform(.2, .8)), .1, .4)), .3, .15, 5000), -12, .001, .2),
    "clang": lambda: fin(junta((placa(.55), 0, 1), (placa(.4), .012, .7), (placa(.8), .03, .5), (filtro(ruido(.05), "high", 2200) * np.exp(-T(.05) * 130), 0, .8)), -17, .001, .05),
    "hurt1": lambda: fin(junta((silaba(.09, 1.1), 0, .8), (silaba(.2, 1.2), .1, 1), (suelta(.2, [0, .012, .03, .06], lambda: placa(.6)), 0, .8), (silbido(.35, 1.3), .03, .45)), -15, .001, .08),
    "hurt2": lambda: fin(junta((silaba(.07, 1.), 0, .9), (silaba(.07, 1.1), .08, .9), (silaba(.16, 1.25), .16, 1), (suelta(.2, [0, .02, .035], lambda: placa(.7)), 0, .8), (silbido(.32, 1.15), .05, .45)), -15, .001, .08),
    # Muere: el aire se le escapa, los chirridos se separan, cae y las patas se encogen solas.
    "death": lambda: fin(afuera(junta((silbido(2.2, 1.1), 0, .7), (chirrin(2.7, [(0, 17), (.4, 9), (1, 2.5)], [(0, 1), (.7, .7), (1, .35)]), 0, 1), (golpe(130, 34, 1., 5), 1.9, .9), (coraza(.7, [(0, 45), (1, 9)], 1.1, [(0, 1), (1, .1)]), 1.92, .7), (tierra(1., [(0, 1), (1, 0)], 300, 60), 1.9, .4),
                                      (coraza(1.7, [(0, 20), (.5, 8), (1, 2)], .6, [(0, 1), (1, .5)]), 2.6, .5), (silaba(.12, .8), 4.2, .3)), .6, .18, 5000), -13, .005, .4)}


# --- Pholiderpeton: garganta, barro y burbujas ---

POLI = {
    "roar": lambda: fin(afuera(junta((garganta("vaca_c", .75, 2.45, [(0, .42), (.2, .52), (.6, .45), (1, .3)], 24), 0, 1), (gorgoteo(3., [(0, 50), (1, 25)], 1.5), 0, .45)), .9, .3)[:N(3.6)], -13, .05, .7),
    # Mordisco: traqueteo de garganta que se acelera, como un cocodrilo.
    "bite_warn": lambda: fin(junta((croar(1.05, [(0, 118), (1, 150)], [(0, 5), (1, 19)], [(0, .7), (1, 1)], 95), 0, 1), (suelta(1.05, ritmo(1.05, [(0, 5), (1, 19)]), lambda: filtro(ruido(.03), "band", (500, 2600)) * np.exp(-T(.03) * 160)), 0, .5)), -16, .01, .05),
    "bite": lambda: fin(afuera(junta((g.mordida(1.9), 0, 1), (golpe(150, 55, .4, 11), .01, .8), (salpicon(.9), .05, .75)), .5), -12, .002, .2),
    # Salto: cuero y barro que se estiran, sube como un elástico y se corta.
    "leap_warn": lambda: fin(junta((croar(.88, [(0, 70), (1, 165)], [(0, 42), (1, 88)], [(0, .3), (1, 1)]), 0, 1), (barrido(ruido(.88), [(0, 260), (1, 1100)], .35) * curva([(0, .3), (1, 1)], N(.88)), 0, .55), (gorgoteo(.88, [(0, 50), (1, 10)], .8), 0, .4)), -16, .02, .02),
    "leap": lambda: fin(afuera(junta((garganta("vaca_d", .1, 1.0, [(0, .62), (.2, .78), (1, .5)], 38, .7, .3), 0, 1), (salpicon(1.1), 0, .8), (latigo(.8, [(0, 300), (.5, 1000), (1, 400)], [(0, 0), (.4, 1), (1, 0)]), .05, .4)), .5)[:N(1.6)], -12, .003, .4),
    "land": lambda: fin(afuera(junta((golpe(125, 30, 1., 5), 0, 1), (salpicon(1.2, 1.2), .01, .85), (tierra(.9, [(0, 1), (1, 0)], 260, 50), 0, .5)), .8, .3), -11, .002, .4),
    "stranded1": lambda: fin(junta((barrido(ruido(.42), [(0, 900), (.5, 380), (1, 800)], .5) * curva([(0, 0), (.2, 1), (.6, .3), (.8, .9), (1, 0)], N(.42)), 0, 1), (croar(.4, [(0, 120), (1, 80)], [(0, 34), (1, 20)], [(0, 1), (1, 0)]), 0, .7)), -18),
    "stranded2": lambda: fin(junta((barrido(ruido(.42), [(0, 600), (.5, 1000), (1, 420)], .5) * curva([(0, 0), (.3, 1), (1, 0)], N(.42)), 0, 1), (croar(.4, [(0, 105), (1, 72)], [(0, 30), (1, 18)], [(0, 1), (1, 0)]), 0, .7)), -18),
    # Coletazo: la cola sale del barro chorreando. No hay voz: es el aviso mojado.
    "tail_warn": lambda: fin(junta((barrido(ruido(.8), [(0, 1500), (1, 500)], .8) * curva([(0, .2), (.15, 1), (1, .35)], N(.8)), 0, .8), (gorgoteo(.8, [(0, 90), (1, 30)], .55), 0, 1), (latigo(.8, [(0, 120), (1, 260)], [(0, 0), (1, 1)]), 0, .6)), -16, .01, .04),
    "tail": lambda: fin(afuera(junta((latigo(.55, [(0, 240), (.4, 1300), (1, 220)], [(0, 0), (.35, 1), (1, 0)]), 0, 1), (golpe(140, 48, .5, 8), .14, .8), (salpicon(.9), .15, .8)), .5), -12, .008, .25),
    # Ola: se infla. Una sola nota larga y grave que baja, tipo sapo gigante.
    "wave_warn": lambda: fin(junta((croar(1.2, [(0, 84), (1, 42)], [(0, 60), (1, 44)], [(0, .2), (.7, 1), (1, .9)]), 0, 1), (aire(np.ones(N(1.2)), 1, (300, 1500)) * curva([(0, .2), (.9, 1), (1, 0)], N(1.2)), 0, .35)), -15, .06, .04),
    "wave": lambda: fin(afuera(junta((golpe(110, 28, 1.3, 3.6), 0, 1), (salpicon(1.8, 1.4), .02, 1), (barrido(ruido(2.), [(0, 260), (.4, 520), (1, 260)], .8) * curva([(0, .4), (.3, 1), (1, 0)], N(2.)), .1, .8)), .9, .3), -11, .002, .5),
    "wave_run": lambda: fin(junta((barrido(ruido(.6), [(0, 380), (.5, 560), (1, 380)], .8) * np.sin(np.pi * T(.6) / .6) ** 1.2, 0, 1), (gorgoteo(.6, [(0, 60), (1, 60)], 1.1), 0, .4)), -19, .1, .15),
    # Escupida: gárgaras, agudas y burbujeantes. Un glup por escupida que viene.
    "spit_warn": lambda: fin(junta((gorgoteo(.8, [(0, 70), (1, 160)], .5), 0, 1), (croar(.8, [(0, 150), (1, 215)], [(0, 18), (1, 24)], [(0, .5), (1, 1)]), 0, .7)), -16, .01, .04),
    "spit": lambda: fin(junta((barrido(ruido(.3), [(0, 2100), (.4, 800), (1, 400)], .7) * curva([(0, 0), (.06, 1), (1, 0)], N(.3)), 0, 1), (golpe(210, 90, .2, 20), 0, .8), (burbuja(1.6), .02, .6)), -13, .003, .08),
    "splat": lambda: fin(junta((salpicon(.45), 0, 1), (golpe(160, 80, .15, 25), 0, .6)), -16, .002, .1),
    "eat1": lambda: fin(junta((g.mordida(1.5), 0, .7), (barrido(ruido(.4), [(0, 700), (1, 350)], .7) * curva([(0, 0), (.3, 1), (1, 0)], N(.4)), .03, 1), (burbuja(1.7), .22, .9)), -17), "eat2": lambda: fin(junta((g.mordida(1.8), .02, .7), (barrido(ruido(.42), [(0, 500), (1, 900)], .6) * curva([(0, 0), (.5, 1), (1, 0)], N(.42)), .02, 1), (burbuja(1.9), .25, .9)), -17),
    # En el fondo: todo apagado, como con la cabeza abajo del barro.
    "drag": lambda: fin(filtro(junta((g.mordida(2.2), 0, 1), (golpe(120, 45, .6, 7), 0, 1), (gorgoteo(1.1, [(0, 110), (1, 20)], 1.3), .04, .9)), "low", 650), -14, .004, .2),
    "release": lambda: fin(afuera(junta((g.dolor(.0, .6, [(0, .36), (.2, .46), (1, .27)], 30, .95), 0, 1), (salpicon(.8), .05, .5)), .5), -13, .005, .3),
    # Toma aire: el momento del frasco. Sale y bufa, inspira, larga, inspira. No sube ni se apura, para que no parezca un ataque.
    "breathe": lambda: fin(junta((soplo(.36, (430, 1050), (760, 1900)), 0, 1), (salpicon(.5), 0, .45), (jadeo(.62, 1.), .42, 1), (soplo(.26, (380, 900), (700, 1700)), 1.08, .6), (jadeo(.42, 1.12), 1.36, .95), (burbuja(1.8), 1.8, .35)), -15, .004, .06),
    "swat": lambda: fin(junta((latigo(.35, [(0, 500), (.4, 1900), (1, 500)], [(0, 0), (.4, 1), (1, 0)]), 0, 1), (golpe(230, 110, .2, 22), .15, .8)), -14, .005, .1),
    "gas_burst": lambda: fin(afuera(junta((golpe(150, 30, 1.2, 4), 0, 1), (filtro(ruido(1.), "low", 1600) * np.exp(-T(1.) * 6), 0, .9), (salpicon(1.5, 1.3), .05, .9), (g.dolor(.7, 1.4, [(0, .38), (.15, .48), (1, .28)], 30, 1.1), .25, .8)), .9, .35), -11, .001, .5),
    "beached1": lambda: fin(junta((croar(.75, [(0, 92), (.3, 110), (1, 58)], [(0, 26), (1, 12)], [(0, .4), (.2, 1), (1, 0)]), 0, 1), (gorgoteo(.7, [(0, 30), (1, 20)]), 0, .4)), -17, .02, .15), "beached2": lambda: fin(junta((croar(.8, [(0, 80), (.4, 98), (1, 50)], [(0, 20), (1, 10)], [(0, .3), (.3, 1), (1, 0)]), 0, 1), (gorgoteo(.7, [(0, 30), (1, 20)]), 0, .4)), -17, .02, .15),
    # Remolino: cada vuelta es una chupada; el juego las repite cada vez más seguido y más agudas.
    "whirl": lambda: fin(junta((barrido(ruido(.85), [(0, 240), (.45, 760), (1, 240)], .4) * np.sin(np.pi * T(.85) / .85) ** 1.5, 0, 1), (gorgoteo(.85, [(0, 40), (.5, 110), (1, 40)], 1.3), 0, .6), (golpe(80, 42, .5, 6), .15, .6)), -15, .08, .2),
    "bubbles1": lambda: fin(gorgoteo(.6, [(0, 45), (1, 25)], 1.3), -20, .01, .15), "bubbles2": lambda: fin(gorgoteo(.6, [(0, 25), (1, 45)], 1.6), -20, .01, .15), "bubbles3": lambda: fin(gorgoteo(.6, [(0, 35), (1, 35)], 1.0), -20, .01, .15),
    "hurt1": lambda: fin(g.dolor(.0, .6, [(0, .4), (.2, .5), (1, .3)], 32, .75), -14), "hurt2": lambda: fin(g.dolor(.7, 1.4, [(0, .44), (.15, .53), (1, .32)], 36, .7), -14),
    "death": lambda: fin(afuera(junta((garganta("vaca_c", .75, 2.45, [(0, .55), (.25, .45), (.6, .32), (1, .2)], 20, .75, .4), 0, 1), (golpe(110, 28, 1.2, 4), 2.5, .9), (salpicon(1.4), 2.52, .8), (gorgoteo(2.2, [(0, 70), (1, 4)], 1.6), 2.6, .5)), 1.)[:N(5.)], -13, .01, 1.)}


# --- Meganeura: alas y electricidad ---

MEGA = {
    "roar": lambda: fin(afuera(junta((chirrido(2., [(0, 300), (.2, 560), (.6, 500), (1, 240)], [(0, .1), (.15, 1), (.6, .8), (1, 0)], 48), 0, 1), (alas(2.3, [(0, 20), (.4, 44), (1, 30)], [(0, .3), (.4, 1), (1, 0)]), 0, .9), (rayo(1.8, .5), .25, .5)), .9, .3), -13, .02, .5),
    # Volantazo: dos chasquidos de ala que suben, tic-tac.
    "swerve_warn": lambda: fin(junta((chirrido(.18, [(0, 620), (1, 900)], [(0, 1), (1, 0)], 95), 0, .9), (chirrido(.2, [(0, 850), (1, 1250)], [(0, 1), (1, 0)], 95), .22, 1), (alas(.5, [(0, 40), (1, 62)], [(0, .6), (1, 1)]), 0, .6)), -16, .004, .04),
    "swerve": lambda: fin(junta((latigo(.6, [(0, 400), (.4, 1700), (1, 500)], [(0, 0), (.35, 1), (1, 0)]), 0, 1), (alas(.6, [(0, 66), (1, 38)], [(0, 1), (1, .2)]), 0, .8)), -13, .01, .15),
    # Pasada: el zumbido sube sin parar, como un motor que toma vueltas.
    "dive_warn": lambda: fin(junta((alas(1.3, [(0, 26), (.6, 48), (1, 92)], [(0, .5), (1, 1)], 1.2), 0, 1), (chirrido(1.3, [(0, 210), (.6, 380), (1, 760)], [(0, .1), (1, .9)], 60), 0, .45)), -15, .03, .03),
    "dive": lambda: fin(junta((alas(1.1, [(0, 104), (.45, 92), (.6, 56), (1, 40)], [(0, .5), (.45, 1), (1, .05)], 1.3), 0, 1), (latigo(1.1, [(0, 900), (.45, 2100), (1, 350)], [(0, .1), (.45, 1), (1, 0)]), 0, .85)), -11, .01, .3),
    "snatch": lambda: fin(junta((suelta(.3, [0, .025, .045, .07, .1], lambda: placa(.8)), 0, 1), (golpe(170, 80, .25, 16), 0, .8), (latigo(.4, [(0, 1500), (1, 400)], [(0, 1), (1, 0)]), 0, .6)), -13, .002, .1),
    "perch": lambda: fin(junta((suelta(.45, [0, .05, .09, .16, .24], lambda: junta((placa(1.1), 0, .8), (modos([210, 480, 950], [40, 60, 90], .14), 0, 1))), 0, 1), (golpe(120, 60, .3, 14), 0, .7)), -16, .002, .1),
    "flap1": lambda: fin(alas(.42, [(0, 13), (1, 9)], [(0, 1), (1, .1)], 1.3), -16, .004, .1), "flap2": lambda: fin(alas(.42, [(0, 11), (.5, 14), (1, 10)], [(0, .9), (1, .1)], 1.3), -16, .004, .1),
    # Aletazo: tres batidos lentos y enormes, fuum, fuum, fuum. El viento viene después del tercero.
    "gust_warn": lambda: fin(junta(*[(barrido(ruido(.34), [(0, 170), (.4, 430 + 130 * i), (1, 170)], .8) * np.sin(np.pi * T(.34) / .34) ** 1.6, .29 * i, .6 + .2 * i) for i in range(3)], *[(golpe(80, 46, .25, 12), .29 * i + .1, .45 + .15 * i) for i in range(3)]), -15, .02, .06),
    "gust": lambda: fin(afuera(junta((barrido(ruido(1.2), [(0, 1500), (.2, 900), (1, 260)], .9) * curva([(0, .6), (.08, 1), (.4, .6), (1, 0)], N(1.2)), 0, 1), (golpe(100, 36, .8, 6), 0, .9)), .5), -11, .004, .3),
    # Descarga: chicharra que se acelera hasta ser una nota. Es la única que chispea.
    "discharge_warn": lambda: fin(junta((electrico(1., [(0, 160), (.6, 420), (1, 1150)], [(0, .3), (1, 1)]) * (.25 + .75 * (np.sin(2 * np.pi * np.cumsum(curva([(0, 7), (1, 42)], N(1.))) / SR) > 0)), 0, 1), (chispas(1., [(0, 25), (1, 130)], [(0, .4), (1, 1)]), 0, .8)), -16, .01, .02),
    "discharge": lambda: fin(afuera(junta((rayo(1., 1.3), 0, 1), (chispas(.9, [(0, 150), (1, 15)], [(0, 1), (1, 0)]), .02, .7), (electrico(.6, [(0, 1100), (1, 120)], [(0, 1), (1, 0)]), 0, .5)), .5), -11, .001, .3),
    "tip": lambda: fin(junta((electrico(.22, [(0, 500), (1, 620)], [(0, 1), (1, 0)]), 0, 1), (chispas(.2, [(0, 90), (1, 30)], [(0, 1), (1, 0)]), 0, .8)), -18, .002, .08),
    "bolt": lambda: fin(afuera(rayo(2.2, 1.6), 1., .3), -11, .001, .7),
    "charged": lambda: fin(junta((electrico(.9, [(0, 220), (.3, 660), (1, 520)], [(0, .6), (.3, 1), (1, 0)]), 0, 1), (chispas(.9, [(0, 120), (1, 25)], [(0, 1), (1, 0)]), 0, .8)), -15, .003, .3),
    "chase": lambda: fin(junta((chispas(.26, [(0, 60), (1, 160)], [(0, .4), (1, 1)]), 0, 1), (electrico(.26, [(0, 760), (1, 1400)], [(0, .5), (1, 1)]), 0, .7)), -17, .004, .02),
    "spark": lambda: fin(junta((rayo(.55, 1.8), 0, 1), (chispas(.4, [(0, 160), (1, 20)], [(0, 1), (1, 0)]), 0, .7)), -13, .001, .15),
    # Tempestad: no se esquiva. Un grito largo que trepa cuatro segundos con la tormenta atrás.
    "tempest_warn": lambda: fin(afuera(junta((chirrido(4.2, [(0, 170), (.3, 260), (.8, 520), (1, 860)], [(0, .2), (.5, .6), (1, 1)], 32), 0, .8), (alas(4.2, [(0, 22), (1, 70)], [(0, .3), (1, 1)]), 0, .8), (filtro(ruido(4.2), "band", (35, 260)) * (1 + .7 * lento(N(4.2), 5)) * curva([(0, .2), (1, 1)], N(4.2)), 0, .8),
                                             (chispas(4.2, [(0, 4), (.6, 25), (1, 150)], [(0, .3), (1, 1)]), 0, .6)), .5, .2), -14, .1, .3),
    "buck_warn": lambda: fin(junta((chirrido(.95, [(0, 700), (.25, 470), (.5, 740), (.75, 480), (1, 780)], [(0, .8), (.8, 1), (1, 0)], 58), 0, 1), (suelta(.95, ritmo(.95, [(0, 11), (1, 15)]), lambda: placa(.7)), 0, .6), (alas(.95, [(0, 30), (1, 40)], [(0, 1), (1, 1)]), 0, .6)), -15, .008, .06),
    "stunned1": lambda: fin(junta((alas(.95, [(0, 34), (.35, 17), (.5, 30), (1, 7)], [(0, .9), (.35, .3), (.5, .9), (1, 0)], 1.4), 0, 1), (chispas(.9, [(0, 25), (1, 5)]), 0, .4)), -16, .01, .2), "stunned2": lambda: fin(junta((alas(.9, [(0, 24), (.4, 36), (1, 8)], [(0, .3), (.3, 1), (1, 0)], 1.4), 0, 1), (chispas(.9, [(0, 12), (1, 12)]), 0, .4)), -16, .01, .2),
    "crash": lambda: fin(afuera(junta((golpe(140, 34, .9, 5), 0, 1), (madera(.9, 9), 0, .8), (alas(.8, [(0, 40), (1, 9)], [(0, 1), (1, 0)], 1.4), .06, .55)), .8, .3), -11, .002, .4),
    "scream": lambda: fin(afuera(junta((chirrido(1.3, [(0, 520), (.12, 980), (.5, 700), (1, 300)], [(0, .7), (.12, 1), (1, 0)], 72), 0, 1), (chispas(1.1, [(0, 90), (1, 10)], [(0, 1), (1, 0)]), 0, .4)), .6), -13, .004, .3),
    "hurt1": lambda: fin(junta((chirrido(.42, [(0, 640), (.2, 820), (1, 430)], [(0, 1), (1, 0)], 85), 0, 1), (suelta(.3, [0, .04, .1], lambda: placa(.75)), 0, .6)), -15), "hurt2": lambda: fin(junta((chirrido(.38, [(0, 760), (1, 460)], [(0, 1), (1, 0)], 92), 0, 1), (suelta(.3, [0, .05, .08], lambda: placa(.7)), 0, .6)), -15),
    "death": lambda: fin(afuera(junta((chirrido(2.4, [(0, 760), (.15, 900), (.6, 380), (1, 130)], [(0, 1), (.5, .7), (1, 0)], 44), 0, 1), (alas(3.2, [(0, 60), (.4, 30), (.55, 44), (1, 4)], [(0, 1), (.5, .7), (1, .1)], 1.3), 0, .8), (chispas(3., [(0, 80), (1, 3)], [(0, 1), (1, .2)]), 0, .45), (rayo(1.8, .4), 2.7, .6)), 1.), -13, .005, .8)}

TODOS = {"titan_arthropleura": ARTRO, "titan_pholiderpeton": POLI, "titan_meganeura": MEGA}

if __name__ == "__main__":
    busca = sys.argv[2] if len(sys.argv) > 2 else ""
    for titan, lista in TODOS.items():
        salida = Path(sys.argv[1]) / titan; salida.mkdir(parents=True, exist_ok=True)
        for nombre, hacer in lista.items():
            if busca not in f"{titan}/{nombre}": continue
            r = np.random.default_rng(zlib.crc32(f"{titan}.{nombre}".encode())); g.azar = r; x = hacer()
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "4", str(salida / f"{nombre}.ogg")],
                           input=x.astype(np.float32).tobytes(), check=True)
            e = np.abs(np.fft.rfft(x)) ** 2; print(f"{titan[6:]:14}{nombre:15}{len(x) / SR:5.2f} s  pico {abs(x).max():.2f}  centro {(e * np.fft.rfftfreq(len(x), 1 / SR)).sum() / e.sum():5.0f} Hz  rms {20 * np.log10(np.sqrt((x ** 2).mean())):6.1f}")
