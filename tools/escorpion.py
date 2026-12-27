"""Eoscorpius carbonarius, el escorpión de las cuevas del Carbonífero.

Mazon Creek, Illinois, hace unos 309 millones de años. Las proporciones salen del ejemplar de Piesberg (Dunlop y otros, 2008), a 0,66 px por milímetro:
escudo casi cuadrado, dos ojos juntos en un bultito y otros en las esquinas, pinzas finas de dedos largos y una cola larga y delgada con quillas.
El aguijón no se conservó: se copia de los escorpiones de hoy. El color tampoco se conoce.
"""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, TAU
from carbonifero import golpe
from artropodos import patas, parar, mover, marcha, lados, piel, ojo

s, c = math.sin, math.cos
m0 = (0, 0, 0)
FORMAS, ANIMACIONES = {}, {}
V = 704 * .15 ** 2 / .16

p = {"body": ("root", (0, 17, -9), m0, [(-4.5, -2.4, -5, 9, 4, 9), (-3.5, -2.9, -4.5, 7, 1, 8), (-2.5, -3.4, -3.4, 5, 1, 6), (-1, -2.2, -5.8, 2, 2, 1), (-3.5, 1.4, -3.5, 7, 1, 7)], "escudo"), "head": ("body", (0, 0, -4), m0, [], "escudo"),
     "tubercle": ("body", m0, m0, [(-1, -4.2, -2.6, 2, 1, 3)], "escudo"), "eyes": ("body", m0, m0, [(-1.7, -4.5, -2.4, 1, 1, 1), (.7, -4.5, -2.4, 1, 1, 1), (-4.6, -2.9, -4.7, 1, 1, 1), (3.6, -2.9, -4.7, 1, 1, 1)], "ojo"),
     # Lomo: siete placas, cada una más larga que la anterior.
     "b1": ("body", (0, 0, 4), m0, [(-5, -2.2, 0, 10, 4, 2), (-5.5, -2.5, 1.5, 11, 5, 2), (-6, -2.7, 3, 12, 5, 3), (-6.5, -2.9, 5.5, 13, 5, 3), (-4.5, 2, 1, 9, 1, 7)], "lomo"),
     "b2": ("b1", (0, 0, 8.3), m0, [(-6.5, -3, 0, 13, 5, 4), (-6.5, -2.8, 3.9, 13, 5, 4), (-5.5, -2.5, 7.8, 11, 5, 3), (-4, -2.3, 10.7, 8, 4, 3), (-5, 1.8, 0, 10, 1, 9)], "lomo")}
# Peines de abajo, con los que tantean el suelo.
p |= lados("comb", (-1.2, 2.6, 2), (.1, .5, 0), [(-5, 0, 0, 5, 1, 1), (-4.6, .4, .8, 1, 1, 1), (-2.8, .4, .8, 1, 1, 1), (-1, .4, .8, 1, 1, 1)], "peine", "b1")
CURVA = (.42, .4, .42, .46, .5, .55)
padre, piv = "b2", (0, -.4, 13)
for i, (g, L) in enumerate(((5, 7), (4, 7), (4, 8), (4, 7), (4, 9))):
    p[f"t{i + 1}"] = (padre, piv, (CURVA[i], 0, 0), [(-g / 2, -g / 2, 0, g, g, L), (-g / 2 - .4, -g / 2 - .4, L - 2, 1, 1, 2), (g / 2 - .6, -g / 2 - .4, L - 2, 1, 1, 2), (-g / 2 - .4, g / 2 - .6, L - 2, 1, 1, 2), (g / 2 - .6, g / 2 - .6, L - 2, 1, 1, 2)], "cola"); padre, piv = f"t{i + 1}", (0, 0, L - .3)
p["telson"] = (padre, piv, (CURVA[5], 0, 0), [(-1.5, -1.5, 0, 3, 3, 4), (-2, -1, .6, 4, 2, 3), (-1, -2, .6, 2, 4, 3)], "bulbo"); p["sting"] = ("telson", (0, -.2, 3.8), (.45, 0, 0), [(-1, -1, -.2, 2, 2, 2)], "puntazo"); p["sting2"] = ("sting", (0, 0, 1.7), (.5, 0, 0), [(-.5, -.5, -.2, 1, 1, 3)], "puntazo")
# Quelíceros y pinzas.
p |= lados("jaw", (-1.4, -.4, -4.8), (.12, .08, 0), [(-1, -1, -2.6, 2, 2, 3), (-.9, -.6, -3.8, 1, 1, 2)], "escudo", "body")
p |= lados("palp", (-3.4, .3, -4.2), (0, 1.0, 0), [(-1.5, -1.5, -2.6, 3, 3, 3), (-1, -1, -9.4, 2, 2, 8)], "brazo", "body") | lados("palp2", (0, 0, -9), (.05, -.85, 0), [(-1, -1, -8, 2, 2, 8), (-1.5, -1.2, -7.6, 3, 2, 3)], "brazo", "*palp")
p |= lados("claw", (0, 0, -7.8), (-.05, -.4, 0), [(-1.5, -1.5, -6, 3, 3, 6), (-2, -1, -5, 4, 2, 4), (-1.6, -.6, -12, 1, 1, 7), (-1.2, -.6, -15, 1, 1, 4)], "pinza", "*palp2") | lados("finger", (.8, 0, -5.6), (0, .1, 0), [(-.5, -.5, -6, 1, 1, 6), (-.9, -.5, -9.2, 1, 1, 4)], "pinza", "*claw")
ps = patas(p, {k: dict(padre="body", **v) for k, v in {
    "leg1": dict(cadera=(-3.8, 1, -3), tramos=(8, 7, 5), grosor=(2, 1, 1), pie=(-13, -20)), "leg2": dict(cadera=(-4.2, 1, -1.2), tramos=(9, 9, 5), grosor=(2, 1, 1), pie=(-18, -13)),
    "leg3": dict(cadera=(-4.2, 1, .8), tramos=(10, 10, 6), grosor=(2, 1, 1), pie=(-19, -3)), "leg4": dict(cadera=(-3.8, 1, 2.8), tramos=(12, 12, 6), grosor=(2, 1, 1), pie=(-17, 10))}.items()})
p = parar(p, ps)

TOSTADO, HONDO, MIEL, OXIDO, CREMA = (112, 66, 36), (48, 28, 24), (206, 148, 72), (170, 88, 40), (222, 184, 122)
def escudo(i, g, r):
    x, y, z = i["local"]
    if i["cara"] != "up" or i["hueso"] != "body": return None
    return "osc" if abs(x) < .6 and z > 0 or abs(abs(x) - 3.6) < .5 and z > -3 else "claro" if r > .7 else None      # surco del medio y granitos
def lomo(i, g, r):
    x, y, z = i["local"]
    if i["cara"] != "up": return None
    if i["y"] == i["ch"] - 1: return "claro"
    return "osc" if abs(x) < .6 or i["hueso"] == "b2" and z > 7.6 and abs(abs(x) - 2.6 + (z - 8) * .15) < .5 else "acento" if r > .72 else None
def cola(i, g, r):
    x, y, z = i["local"]; n = int(i["hueso"][1])
    if i["caja"]: return HONDO
    borde = min(i["x"], i["cw"] - 1 - i["x"]) == 0 if i["cara"] in ("up", "down") else min(i["y"], i["ch"] - 1 - i["y"]) == 0       # quillas
    return "osc" if borde or n == 5 and r > .4 else "claro" if z < 1 else None
FORMAS["Eoscorpius"] = dict(tam=(128, 128), escala=.16, partes=p, zonas={}, piel=piel({
    "escudo": dict(c=TOSTADO, osc=HONDO, claro=OXIDO, panza=CREMA, dib=escudo), "lomo": dict(c=TOSTADO, osc=HONDO, claro=MIEL, acento=OXIDO, panza=CREMA, dib=lomo), "cola": dict(c=(132, 80, 42), osc=(66, 38, 28), claro=MIEL, dib=cola),
    "bulbo": dict(c=OXIDO, panza=MIEL, grano=.3), "puntazo": dict(c=(30, 18, 18)), "brazo": dict(c=(150, 92, 46), anillo=(86, 50, 32), grano=.15), "peine": dict(c=CREMA),
    "pinza": dict(c=(134, 72, 36), osc=(46, 26, 24), dib=lambda i, g, r: "osc" if i["hueso"][2:] == "finger" or i["caja"] > 1 else None, grano=.15),
    "pata": dict(c=MIEL, osc=(150, 98, 48), anillo=(136, 84, 42), dib=lambda i, g, r: "osc" if r > .66 else None), "tarso": dict(c=(228, 178, 104)), "ojo": ojo((14, 10, 12))}))


def anim(p):
    g = {"r": 1, "l": -1}; T = [f"t{i}" for i in range(1, 6)] + ["telson"]
    fases = {f"{l}_leg{i}": ((i % 2) * .5 + (0 if l == "r" else .5) + i * .06) % 1 for l in "rl" for i in range(1, 5)}
    def brazos(f, abre, sube, v=1, a=.05, dedo=.0): return {k: w for l, q in g.items() for k, w in {f"{l}_palp.r": (sube + a * s(TAU * (v * f + .25 * q)), q * abre, 0), f"{l}_palp2.r": (0, q * (-.3 * abre + a * s(TAU * (v * f + .25 * q) + 1)), 0), f"{l}_finger.r": (0, -q * dedo, 0)}.items()}
    def anda(a, sube): return lambda f: {"body.p": (0, -.3 * a * abs(s(TAU * f)), 0), "body.r": (.02 * a * s(2 * TAU * f), .03 * a * s(TAU * f), 0), "b1.r": (0, -.03 * a * s(TAU * f), 0), "b2.r": (0, -.04 * a * s(TAU * f - .5), 0), **{f"{h}.r": (sube / 6 + .02 * a * s(2 * TAU * f - .5 * i), .035 * a * s(TAU * f - .6 * i), 0) for i, h in enumerate(T)}, **brazos(f, 0, -.05, 1, .05)}
    A = {"walk": marcha(p, ps, V, 18, .58, 3.4, fases, anda(1, 0)), "run": marcha(p, ps, V * 2, 19, .48, 4, fases, anda(1.5, .35))}
    d = 9.0
    def idle(f):
        t = f * d; tic = lambda a, b: s(math.pi * (t - a) / (b - a)) if a < t < b else 0; barre = s(TAU * 3 * t) if 3.4 < t < 5 else 0
        r = {"body.p": (0, .25 * s(TAU * 2 * f), 0), "b1.r": (.015 * s(TAU * 2 * f), 0, 0), "b2.r": (.015 * s(TAU * 2 * f - .5), 0, 0), **{f"{h}.r": (.03 * s(TAU * 2 * f - .4 * i) + .05 * tic(6, 7.4), .05 * s(TAU * f - .5 * i), 0) for i, h in enumerate(T)}, **brazos(f, .04, 0, 1, .04)}
        for l, q in g.items(): r[f"{l}_comb.r"] = (0, q * .25 * barre, 0); r[f"{l}_jaw.r"] = (0, q * .2 * max(0, s(TAU * 2 * t + q)) * (7.4 < t < 8.6), 0); r[f"{l}_finger.r"] = (0, -q * .4 * (tic(1, 1.6) if l == "r" else tic(2, 2.6)), 0)
        return r
    def tantea(f, q, x, z):
        t = f * d
        for n, a in (("r_leg1", 5), ("l_leg2", 7.6)):
            if q == n and a < t < a + .8: k = s(math.pi * (t - a) / .8); return x, z - 2 * k, 3 * k
        return x, z, 0
    A["idle"] = mover(p, ps, d, True, idle, tantea, 72)
    # Aviso: se planta, abre las pinzas y levanta la cola con el aguijón apuntando para adelante.
    ALTA = (.62, .3, .12, .1, .1, .25)
    A["warn"] = mover(p, ps, 1.2, True, lambda f: {"body.p": (0, -1.6 + .2 * s(TAU * 2 * f), 0), "body.r": (-.13, .03 * s(TAU * f), 0), "b1.r": (.05, 0, 0), "b2.r": (.05, 0, 0), **{f"{h}.r": (a + .025 * s(TAU * 4 * f - .5 * i), .05 * s(TAU * f - .3 * i), 0) for i, (h, a) in enumerate(zip(T, ALTA))}, **brazos(f, .3, -.3, 1, .06, .45)}, lambda f, q, x, z: (x * 1.05, z, 0), 36)
    # Picadura: la cola pasa por encima de la cabeza en un pestañeo.
    atras, pega = (.45, .3, .2, .15, .1, .1), (1.4, .5, -.28, -.42, -.42, -.05)
    H = {f"{h}.r": [(0, m0), (.08, (a, 0, 0), SALE), (.17, (b, 0, 0), ENTRA), (.27, (b * .95, 0, 0)), (.6, m0)] for h, a, b in zip(T, atras, pega)} | {"body.r": [(0, m0), (.08, (-.08, 0, 0)), (.17, (.1, 0, 0), ENTRA), (.6, m0)], "body.p": [(0, m0), (.17, (0, .4, -2.5), ENTRA), (.3, (0, .3, -2)), (.6, m0)]}
    for l, q in g.items(): H |= {f"{l}_palp.r": [(0, m0), (.08, (-.1, q * .3, 0)), (.17, (0, q * -.25, 0), ENTRA), (.6, m0)], f"{l}_finger.r": [(0, m0), (.08, (0, -q * .6, 0)), (.18, m0, ENTRA), (.6, m0)]}
    A["attack"] = golpe(.6, H); return A


ANIMACIONES["Eoscorpius"] = anim
