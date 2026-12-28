"""Acantherpestes, el milpiés con púas de la cordillera.

Mazon Creek, Illinois, hace unos 309 millones de años (el género va de 318 a 307). Unos 30 cm; algunos autores le dan hasta 38.
De los fósiles: segmentos cilíndricos con púas paradas, cuatro por segmento (dos a los costados y dos más arriba, partidas en la punta),
dos pares de patas por segmento, poros de defensa en la base de las púas de los costados y ojos grandes de muchas lentes.
Tenía de 20 a 60 segmentos: acá van 24. Que se enroscara es una suposición, por los milpiés de hoy; el color tampoco se conoce.
"""
import math
from animaciones import SUAVE, SALE, ENTRA, TAU
from carbonifero import golpe
from anatomia import armazon
from artropodos import patas, parar, mover, marcha, lados, piel, ojo
from tetrapodos import curva, saltos

s, c = math.sin, math.cos
m0 = (0, 0, 0)
FORMAS, ANIMACIONES = {}, {}
MARCHA, ESCALA = .1, .16
V = 704 * MARCHA ** 2 / ESCALA
ORDEN = ["f4", "f3", "f2", "f1", "body"] + [f"b{i}" for i in range(1, 8)]
ANCHO = dict(zip(ORDEN, (6, 7, 8, 8, 8, 8, 8, 8, 8, 7, 6, 5)))
p, lista = {}, {}
for n in ["body", "f1", "f2", "f3", "f4"] + [f"b{i}" for i in range(1, 8)]:
    padre = "root" if n == "body" else "body" if n[1] == "1" else n[0] + str(int(n[1]) - 1); w = ANCHO[n]; h = w - 1; k = w / 8
    # Dos anillos por tramo, cada uno más angosto adelante, donde se mete debajo del anterior.
    p[n] = (padre, (0, 18.2, -7) if n == "body" else (0, 0, -7 if n[0] == "f" else 7), m0, [q for z in (-3.5, 0) for q in ((-w / 2 + .5, -h / 2 + .5, z, w - 1, h - 1, 1), (-w / 2, -h / 2 + .5, z + .8, w, h - 1, 3), (-w / 2 + 1, -h / 2, z + .85, w - 2, h, 3))], "anillo")
    for q, y, giro, L in (("lat", .2, .3, 5), ("dor", -1.9, .98, 6)):
        L = round(L * k); m = max(1, round(L * .4)); x = w / 2 - .6 if q == "lat" else w / 2 - 1.8
        cajas = [e for z in (-1.9, 1.6) for e in ((-L - 1, -.5, z - .5, L + 1, 1, 1), (-m, -1, z - 1, m, 2, 2), (-L - .4, .35, z - .1, 1, 1, 1))]
        p |= lados(f"{q}_{n}", (-x, y, 0), (0, .18, giro), cajas, "pua", n)
    for j, z in (("A", -2), ("B", 1.5)):
        lista[f"leg_{n}{j}"] = dict(padre=n, cadera=(-w / 2 + 2, h / 2 - .8, z), tramos=(4, 4), grosor=(1, 1), pie=(-w / 2 - 2.6, None), junta=True, copias=(-.8, .8))
p["head"] = ("f4", (0, .3, -3.6), (.12, 0, 0), [(-3, -2.6, -4, 6, 5, 4), (-2.5, -1.8, -5, 5, 4, 1), (-2, 2, -4, 4, 1, 3)], "cabeza")
p["eyes"] = ("head", m0, m0, [(-3.6, -2.2, -3.4, 1, 3, 2), (2.6, -2.2, -3.4, 1, 3, 2)], "ojo")
p |= lados("antenna", (-1.7, -1.4, -4.6), (-.1, .45, 0), [(-.5, -.5, -4, 1, 1, 4)], "antena", "head") | lados("antenna2", (0, 0, -4), (.5, -.1, 0), [(-.5, -.5, -3.6, 1, 1, 4)], "antena", "*antenna")
p |= lados("jaw", (-1.2, 2, -4.4), m0, [(-1, 0, -1, 2, 1, 2)], "pata", "head")
p["telson"] = ("b7", (0, 0, 3.6), m0, [(-2, -1.8, 0, 4, 4, 2), (-1, -1, 2, 2, 2, 1)], "anillo")
R, P = armazon(p)
for i, d in enumerate(lista.values()): d["pie"] = (d["pie"][0] + .4 * c(i * .9), P[d["padre"]][2] + d["cadera"][2] + .5 * s(i * .9))
ps = patas(p, lista); p = parar(p, ps)

CORTEZA, NOCHE, BRASA, HUESO = (92, 44, 40), (44, 24, 30), (196, 104, 48), (240, 214, 150)
def anillo(i, g, r):
    x, y, z = i["local"]
    if i["cara"] == "down": return "panza"
    if i["cara"] in ("up", "west", "east") and i["caja"] % 3 and (z % 3.5) > 2.6: return "borde"      # el filo de atrás de cada anillo
    if i["caja"] % 3 == 0: return "osc"
    if i["cara"] == "up" and abs(x) < .7: return "osc"
    return "claro" if r > .74 else None
def pua(i, g, r):
    n = i["hueso"].split("_"); L = round((5 if n[1] == "lat" else 6) * ANCHO[n[2]] / 8); x = abs(i["local"][0])
    return NOCHE if i["caja"] % 3 == 1 else HUESO if i["caja"] % 3 == 2 or x > L - .8 else BRASA
FORMAS["Acantherpestes"] = dict(tam=(256, 128), escala=ESCALA, partes=p, zonas={}, piel=piel({
    "anillo": dict(c=CORTEZA, osc=NOCHE, claro=(116, 58, 46), borde=BRASA, panza=(150, 104, 84), dib=anillo), "pua": dict(c=BRASA, dib=pua),
    "cabeza": dict(c=(108, 50, 42), osc=NOCHE, panza=(150, 104, 84), dib=lambda i, g, r: "osc" if i["cara"] == "up" and abs(i["local"][0]) < .7 else None, grano=.2),
    "antena": dict(c=BRASA, anillo=NOCHE), "pata": dict(c=(214, 150, 92), osc=(150, 92, 60), dib=lambda i, g, r: "osc" if r > .7 else None), "tarso": dict(c=(228, 176, 112)), "ojo": ojo((16, 12, 18))}))

ENROSCA = .62       # cuánto se dobla cada tramo hacia la panza


def anim(p):
    lado = (("r", 1, 0), ("l", -1, .4)); fases = {}
    for q in ps: n = q.split("_")[2]; fases[q] = (ORDEN.index(n[:-1]) + (.5 if n[-1] == "B" else 0)) * .21      # la ola de patas va pareja de los dos lados, como en los milpiés
    def antenas(f, v, a=.2): return {k: w for l, g, q in lado for k, w in {f"{l}_antenna.r": (a * s(TAU * (v * f + q)), g * a * s(TAU * (v * f + q + .3)), 0), f"{l}_antenna2.r": (a * 1.3 * s(TAU * (v * f + q + .2)), 0, 0)}.items()}
    def anda(a): return lambda f: {**{f"{n}.p": (0, a * (s(TAU * (f + i * .13)) - (s(TAU * (f + (i + (1 if n[0] == "f" else -1)) * .13)) if n != "body" else 0)), 0) for i, n in enumerate(ORDEN)}, "head.r": (.05 * s(TAU * f), .06 * s(TAU * f), 0), **antenas(f, 1)}
    A = {"walk": marcha(p, ps, V, 6.5, .62, 1.3, fases, anda(.16), 16), "run": marcha(p, ps, V * 2, 7, .54, 1.7, fases, anda(.24), 16)}
    d = 8.0; mira = saltos(((1, .4), (2.8, -.35), (4.4, 0), (6, .3), (7.2, 0)), .4) + [(d, 0)]
    def idle(f):
        m = curva(mira, f * d); mast = max(0, s(TAU * 2 * f * d)) if 4.6 < f * d < 5.8 else 0
        return {**antenas(f, 6, .25), "head.r": (.06 * s(TAU * 2 * f), m, 0), "f4.r": (0, m * .35, 0), "f3.r": (0, m * .2, 0), **{f"{l}_jaw.r": (0, 0, g * .4 * mast) for l, g, _ in lado}, **{f"{l}_dor_{n}.r": (0, 0, g * .03 * s(TAU * 2 * f - .4 * i)) for l, g, _ in lado for i, n in enumerate(ORDEN)}}
    def inquietas(f, q, x, z):
        k = f * d - 2 - ORDEN.index(q.split("_")[2][:-1]) * .1 - (3 if q[0] == "l" else 0); e = s(math.pi * k / .35) if 0 < k < .35 else 0; return x, z - .5 * e, e
    A["idle"] = mover(p, ps, d, True, idle, inquietas, 48)
    # Come con la cabeza baja, raspando la madera podrida.
    A["eat"] = golpe(2.4, {"f4.r": [(0, m0), (.35, (.2, 0, 0)), (2.05, (.2, 0, 0)), (2.4, m0)], "head.r": [(0, m0)] + [(.35 + .17 * i, (.42 if i % 2 else .2, .14 * (-1) ** (i // 2), 0)) for i in range(11)] + [(2.4, m0)],
        **{f"{l}_jaw.r": [(0, m0)] + [(.35 + .085 * i, (0, 0, g * (.5 if i % 2 else 0))) for i in range(21)] + [(2.4, m0)] for l, g, _ in lado}, **{f"{l}_antenna.r": [(0, m0), (.35, (.5, g * .3, 0)), (1.2, (.3, 0, 0)), (2.05, (.5, g * .3, 0)), (2.4, m0)] for l, g, _ in lado}})
    # Se tira de costado y se enrosca hacia la panza: las púas de arriba quedan para afuera y las de un costado, para arriba.
    D = .55; H = {"body.r": [(0, m0), (.2, (0, 0, .5)), (D, (0, 0, math.pi / 2), SALE)], "body.p": [(0, m0), (D, CENTRO, SALE)], "head.r": [(0, m0), (D * .6, (1.0, 0, 0))]}
    for i in range(1, 5): H[f"f{i}.r"] = [(0, m0), (D * (.5 + .1 * i), (ENROSCA * (1 + .1 * i), 0, 0), SALE)]
    for i in range(1, 8): H[f"b{i}.r"] = [(0, m0), (D * (.4 + .085 * i), (-ENROSCA * (.98 - .055 * i), 0, 0), SALE)]
    for q in ps:
        g = 1 if q[0] == "r" else -1; H[f"{q}.r"] = [(0, m0), (.35, (0, 0, -.9 * g))]; H[f"{q}b.r"] = [(0, m0), (.35, (0, 0, -.9 * g))]
    for l, g, _ in lado: H[f"{l}_antenna.r"] = [(0, m0), (.3, (1.1, g * .5, 0))]
    A["curl"] = golpe(D, H); return A


CENTRO = (13.5, -3.4, 5.4)      # la espiral queda centrada en el animal y apoyada en el suelo
ANIMACIONES["Acantherpestes"] = anim
