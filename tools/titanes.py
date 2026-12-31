"""Los titanes: los jefes de cada era. Acá, los tres del Carbonífero.

No son el animal común agrandado: tienen la misma anatomía, con el doble de detalle, y encima lo que les hizo su guarida.
- Titan_Pholiderpeton: la laguna de barro. Costra seca en el lomo, cañas que le crecieron encima y un colmillo roto.
- Titan_Arthropleura: el cráter de turba. Brasas entre las placas y costras de carbón que se le pueden desprender.
- Titan_Meganeura: el árbol de los rayos. Marcas de rayo encendidas en el abdomen y en las venas de las alas, y alas rotas.
Los huesos que empiezan con "costra_" se pueden esconder de a uno desde el juego (setHidden) sin que quede un agujero.
Lo que se pinta con brillo() sale además en <nombre>_glowmask.png, que GeckoLib dibuja encendido.
Todos van a escala 1: un píxel del modelo es un píxel de bloque.
"""
import math, random
from PIL import Image
import anatomia as N_, artropodos as B_, acuaticos as A_
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import ruido, armazon
from acuaticos import par, onda, ciclo, cadena
from tetrapodos import curva, saltos
import titanes_ataques

s, c = math.sin, math.cos
m0 = (0, 0, 0)
FORMAS, ANIMACIONES = {}, {}
LADOS = (("r", 1), ("l", -1))
brillo = lambda col: (*col, 254)
NADA = ((0, 0, 0, 0), 0)


def grieta(px, py, pz, fino, semilla, ancho=.035):
    """Líneas quebradas en el espacio: siguen de largo entre una caja y otra."""
    return abs(ruido(px * fino, py * fino, pz * fino, semilla) - .5) < ancho


def tubo(w, h, l, dy=0, adelante=False):
    """Tramo redondeado: tres cajas que se cruzan."""
    z = -l - 1 if adelante else 0; r = []
    for j, (a, b) in enumerate(((0, max(2, h // 3)), (max(2, w // 7), max(1, h // 7)), (max(4, w // 3), 0))): r.append((-(w - 2 * (a // 2)) / 2, -(h - 2 * (b // 2)) / 2 + dy, z + .03 * j, w - 2 * (a // 2), h - 2 * (b // 2), l + 1))
    return r


def guardar(n, tam, p, pintor, anim):
    alto = {h: max(b[1] + b[4] for b in q[3]) - min(b[1] for b in q[3]) for h, q in p.items() if q[3]}
    def f(i): i["caja0"] = p[i["hueso"]][3][0]; i["dim"] = p[i["hueso"]][3][i["caja"]]; i["alto_h"] = alto[i["hueso"]]; return pintor(i)
    FORMAS[n] = dict(tam=tam, escala=1.0, partes=p, piel=f, zonas={}); ANIMACIONES[n] = anim


def musgo(i, px, py, pz):
    g = ruido(px * .5, py * .5, pz * .5, 31); return ((86, 112, 48) if g > .5 else (62, 86, 40)), (g - .5) * .3


# ================================================================ Pholiderpeton
class pie_grande:
    """El kit de patas usa un tobillo de 2 px; acá mide 6."""
    def __enter__(self): self.v = N_.TOBILLO, N_.NUDILLO; N_.TOBILLO, N_.NUDILLO = 6.0, (0, 4, -4)
    def __exit__(self, *a): N_.TOBILLO, N_.NUDILLO = self.v


def pataza(n, padre, piv, L1, L2, g1, g2, dedos):
    r = {}; a = len(dedos); k = -a * 1.5
    for l, sg in LADOS:
        q = f"{l}_{n}"; largo = [(-k - 3 - 3 * i if sg > 0 else k + 3 * i, d) for i, d in enumerate(dedos)]
        r[q] = (padre, (sg * piv[0], *piv[1:]), m0, [(-g1 / 2, -g1 / 2 + 1, -g1 / 2, g1, L1 + 3, g1), (-g1 / 2 - 1, -1, -g1 / 2 + 1, g1 + 2, L1 - 3, g1 - 2), (-g1 / 2 + 1, 0, -g1 / 2 - 1, g1 - 2, L1 - 3, g1 + 2)], "pata")
        r[q + "2"] = (q, (0, L1, 0), m0, [(-g2 / 2, -2, -g2 / 2, g2, L2 + 3, g2), (-g2 / 2 - 1, 0, -g2 / 2 + 1, g2 + 2, L2 // 2, g2 - 2), (-g2 / 2 + 1, 0, -g2 / 2 - 1, g2 - 2, L2 // 2, g2 + 2)], "pata")
        r[q + "3"] = (q + "2", (0, L2, 0), m0, [(k + 1, -1, -5, 3 * a - 2, 7, 10)], "pie")
        r[q + "4"] = (q + "3", N_.NUDILLO, m0, [(x, -2 - .05 * (j % 2), -d, 3, 4, d + 2) for j, (x, d) in enumerate(largo)], "pie")
        r[q + "5"] = (q + "4", m0, m0, [(x + .5, -.5, -d - 3, 2, 2, 4) for x, d in largo], "garra")
    return r


def bloques(ancho, y, z0, z1, semilla, alto=(3, 7), tam=(5, 11)):
    """Costra: lajas desparejas que tapan una franja del lomo."""
    r = random.Random(semilla); hechas = []; z = z0
    while z < z1 - 2:
        l = min(r.randint(*tam), int(z1 - z)); x = -ancho / 2 + r.randint(0, 3)
        while x < ancho / 2 - 2:
            w = min(r.randint(*tam), int(ancho / 2 - x)); borde = abs(x + w / 2) / (ancho / 2); h = r.randint(*alto) + round(4 * (1 - borde))
            if w > 1 and r.random() > .1: hechas.append((x, y - h + 1.5 + 4.5 * borde ** 2 + r.random() * .4, z + r.randint(0, 1), w, h + (2 if borde > .6 else 0), max(2, l - r.randint(0, 1))))
            x += w
        z += l
    return hechas


def pholiderpeton():
    p = {"body": ("root", (0, 6, -58), m0, [(a, b, z - 15, w, h, 30) for a, b, z, w, h, _ in tubo(34, 29, 30)], "cuerpo")}
    padre, z = "body", 14.5
    for i, (w, h, l, dy) in enumerate(((34, 29, 20, 0), (33, 28, 20, 0), (30, 26, 20, 0), (24, 25, 20, -.5), (19, 24, 20, -.5), (14, 22, 20, -.5), (9, 18, 20, 0), (5, 12, 18, 0))): p[f"b{i + 1}"] = (padre, (0, dy, z), ((0, 0, 0, .05, .04, 0, -.03, 0)[i], 0, 0), tubo(w, h, l), "cuerpo"); padre, z = f"b{i + 1}", l
    p["f1"] = ("body", (0, -.6, -14.5), m0, tubo(31, 27, 12, 0, True), "cuerpo")
    # Cráneo hondo y angosto, con la mesa del cráneo marcada, arcos sobre los ojos y la mejilla hinchada por el músculo de la mordida.
    p["head"] = ("f1", (0, -2, -11), m0, [(-14, -12, -18, 28, 16, 20), (-12, -14, -17, 24, 4, 19), (-12, -10, -33, 24, 14, 17), (-10, -11.4, -31, 20, 3, 16), (-9.5, -8, -46, 19, 12, 15), (-7.5, -9.2, -45, 15, 3, 15), (-7, -6, -51, 14, 10, 6), (-16, -5, -15, 32, 9, 17), (-14.5, -17.4, -23.5, 8, 3, 10), (6.5, -17.4, -23.5, 8, 3, 10), (-13, -16, -15, 5, 6, 5), (8, -16, -15, 5, 6, 5), (-3, -12.6, -40, 2, 3, 8), (1, -12.6, -40, 2, 3, 8)], "cabeza")
    p["eyes"] = ("head", m0, m0, [(-14.6, -14.6, -22, 6, 6, 6), (8.6, -14.6, -22, 6, 6, 6)], "ojo"); p["lids"] = ("head", m0, m0, [(-15, -8.4, -22.4, 7, 6, 7), (8, -8.4, -22.4, 7, 6, 7)], "cabeza")
    p |= A_.boca(17, 6, 48, 4, 0, 27); p["tongue"] = ("jaw", (0, -.8, -6), m0, [(-5, 0, -26, 10, 2, 26), (-3.5, .2, -32, 7, 2, 7)], "lengua"); p["throat"] = ("jaw", (0, 6, -2), m0, [(-10, -2, -24, 20, 6, 25), (-7, 2, -20, 14, 4, 18)], "mandibula")
    # Adentro del cuello y de la cabeza, escondidos: salen cuando infla el buche o los cachetes.
    p["buche"] = ("f1", (0, 0, 0), m0, [(-13, -10, -12, 26, 22, 13), (-10, -8, -14, 20, 20, 16)], "mandibula")
    for l, g in (("r", -1), ("l", 1)): p[f"{l}_cheek"] = ("head", (g * 5, 0, -12), m0, [(-7 if g > 0 else -6, -10, -7, 13, 13, 16), (-6 if g > 0 else -7, -8, -9, 13, 9, 20)], "mandibula")
    t = lambda x, zs, y, sube=False: [(q * x - 1, y - (l if sube else 0), z, 2, l, 2) for z, l in zs for q in (-1, 1)]
    p["teeth"] = ("head", (0, 3, 0), m0, t(8.6, ((-45, 4), (-41, 6), (-37.5, 3), (-34, 4)), 0) + t(11, ((-31, 7), (-27, 4), (-23.5, 5), (-20, 3)), 0) + [(-6.5, 0, -50, 3, 9, 3), (3.5, 0, -50, 3, 4, 3), (-2.5, 0, -51, 2, 3, 2), (.5, 0, -51, 2, 3, 2)], "diente")
    p["teeth2"] = ("jaw", m0, m0, t(7.4, ((-46, 9), (-42, 3), (-38.5, 5), (-35, 3), (-31.5, 4), (-28, 3)), .3, True), "diente")
    # Aletas de la cola
    lam = lambda h, y, z, a, l, ar=True: (h, (0, y, z), m0, [(-.5, -a if ar else 0 if ar is not None else -a / 2, 0, 1, a, l)], "aleta")
    for i, (h, y, a, l) in enumerate((("b4", -11, 9, 20), ("b5", -11, 14, 20), ("b6", -10, 17, 20), ("b7", -8, 16, 20), ("b8", -5, 14, 18))): p[f"fu{i}"] = lam(h, y, 0, a, l)
    for i, (h, y, a, l) in enumerate((("b5", 11, 5, 20), ("b6", 10, 8, 20), ("b7", 8, 10, 20), ("b8", 5, 9, 18))): p[f"fd{i}"] = lam(h, y, 0, a, l, False)
    p["caudal"] = lam("b8", 0, 16, 28, 24, None)
    # Escudos de hueso en dos hileras, que van de la nuca a la cadera.
    for h, y, zs, w in (("f1", -13, (-11, -5), 0), ("body", -14, (-13, -6, 1, 8), 0), ("b1", -14, (1, 7, 13), 0), ("b2", -13.6, (0, 7, 13), 0), ("b3", -12.6, (0, 7, 13), 0), ("b4", -12, (0, 7, 13), 1)): p[f"scutes_{h}"] = (h, m0, m0, [(q * 5 - 2.5 + w * -q * 1.5, y - 2.5 + .3 * (j % 2), z, 5, 5, 5) for j, z in enumerate(zs) for q in (-1, 1)] + [(q * 5 - 1 + w * -q * 1.5, y - 4.6, z + 2.4, 2, 4, 3) for z in zs for q in (-1, 1)], "escudo")
    # La costra: cinco pedazos, cada uno en su hueso.
    for j, (h, w, y, a, b) in enumerate((("f1", 24, -13, -12, 0), ("body", 29, -14, -15, 15), ("b1", 29, -14, 0, 20), ("b2", 27, -13.6, 0, 20), ("b3", 23, -12.6, 0, 18))): p[f"costra_{h}"] = (h, m0, m0, bloques(w, y, a, b, 40 + j), "costra")
    r = random.Random(8); k = 0
    for h, x, y, z, a in (("body", -7, -17, -6, 34), ("body", 5, -17, 4, 24), ("b1", -3, -17, 6, 40), ("b1", 8, -15, 13, 18), ("b2", 4, -16, 8, 28), ("b2", -8, -15, 3, 16)):      # cañas: tallo con nudos y coronas de hojitas
        k += 1; q = f"reed{k}"; m = a // 2; p[q] = (f"costra_{h}", (x, y, z), (r.uniform(-.12, .2), 0, r.uniform(-.16, .16)), [(-1.5, -m, -1.5, 3, m + 2, 3)] + [(-4.5, -v, -.5, 9, 1, 1) for v in range(8, m, 8)] + [(-.5, -v, -4.5, 1, 1, 9) for v in range(8, m, 8)], "cana")
        p[q + "b"] = (q, (0, -m, 0), (r.uniform(-.08, .14), 0, r.uniform(-.1, .1)), [(-1, -(a - m), -1, 2, a - m, 2)] + [(-3.5, -v, -.5, 7, 1, 1) for v in range(4, a - m, 6)] + [(-.5, -v, -3.5, 1, 1, 7) for v in range(4, a - m, 6)], "cana")
    for j, (h, x, y, z, a, l) in enumerate((("jaw", -9, 5, -34, 12, 18), ("jaw", 9, 5, -30, 9, 14), ("body", -17, 5, -8, 13, 20), ("body", 17, 4, -2, 14, 16), ("b1", -17, 4, 2, 11, 16), ("b2", 16.5, 5, 2, 12, 16), ("b4", -12, 2, 2, 13, 16))): p[f"weed{j}"] = (h, (x, y, z), (0, 0, -.12 * (1 if x > 0 else -1)), [(-.5, 0, 0, 1, a, l)], "alga")      # algas que cuelgan
    p |= pataza("arm", "body", (-14, 3, -8), 15, 14, 13, 10, (9, 11, 11, 9)); p |= pataza("leg", "b3", (-13, 2, 9), 15, 14, 14, 10, (9, 11, 12, 11, 9))
    P = {"arm": (-29, -68, .45, (-.75, -.1, .8)), "leg": (-28, 14, .55, (-.7, -.2, -.8))}
    return N_.quieto(p, P), P


BARRO, SECO = (92, 66, 46), (170, 140, 102)
def piel_pholi():
    base = A_.pintura(dict(base=(98, 104, 66), osc=(56, 64, 46), panza=(196, 178, 124), claro=(138, 138, 90), acento=(126, 124, 74), iris=(240, 200, 70), aleta=(88, 86, 56), borde=(48, 50, 36), ojo=(0, 0, 0, 6), nariz=(), escamas=2, linea=(), vientre=.76, semilla=4,
        dib=lambda k, z, g, r, x: "osc" if g > .56 and k < .6 else "acento" if g < .36 and k < .5 else None,
        formas={**{f"fu{i}": (lambda u, v, i=i: v <= (min(1, .25 + u) if i == 0 else 1) * (.84 + .12 * s(u * 9 + i)) and not (i == 2 and abs(u - .55) < .1 and v > .45) and not (i == 3 and abs(u - .3) < .07 and v > .6)) for i in range(5)}, **{f"fd{i}": (lambda u, v, i=i: v <= (min(1, .3 + u) if i == 0 else 1) * (.86 + .1 * s(u * 7 + i))) for i in range(4)}, "caudal": lambda u, v: abs(v) <= math.sqrt(max(0, 1 - u ** 2)) * (.9 + .06 * s(v * 14)) and not (abs(v - .35) < .07 and u > .45)}))
    def f(i):
        z, cara, x, y = i["zona"], i["cara"], i["x"], i["y"]; px, py, pz = i["p"]; lx, ly, lz = i["local"]; r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .13, py * .13, pz * .13, 21)
        if z == "ojo":
            if cara not in ("west", "east", "north"): return (50, 40, 24), 0
            cw, ch = i["cw"], i["ch"]
            if x in (0, cw - 1) or y in (0, ch - 1): return (62, 48, 26), 0
            if abs(x + .5 - cw / 2) < 1 and cara != "north": return (16, 12, 10, 255), 0
            return brillo((255, 226, 110) if y < ch / 2 else (232, 158, 44)), 0
        if z == "costra":
            if cara == "up" and grieta(px, py, pz, .34, 6, .05): return (62, 46, 36), 0
            if cara == "up" and g > .53: return musgo(i, px, py, pz)
            return (SECO if cara in ("up",) or y < 2 else BARRO), (r - .5) * .22 + (g - .5) * .2
        if z == "cana":
            if max(i["dim"][3], i["dim"][5]) > 3 and i["dim"][4] == 1: return ((112, 146, 62) if (x + y) % 2 else (84, 118, 52)), .04
            nudo = int(-ly) % 8 == 0; return ((74, 88, 44) if nudo else (146, 158, 84) if (x + int(ly)) % 3 else (118, 134, 68)), (r - .5) * .1
        if z == "alga":
            if cara not in ("west", "east"): return NADA
            u = int(lz - i["caja0"][2]); largo = i["dim"][4] * (.45 + .55 * ruido(u * .7, 3, pz * .01, 8))
            if u % 3 == 2 or ly > largo: return NADA
            return ((78, 104, 44) if u % 3 else (54, 78, 38)), -.25 * ly / i["dim"][4] + .1
        if z == "escudo": return ((134, 122, 88) if r > .4 else (96, 88, 64)), (.14 if cara == "up" else -.05)
        if z == "diente":
            q = i["k"]; return ((226, 212, 170) if q > .35 else (170, 140, 90)), (r - .5) * .1
        if z in ("cabeza", "mandibula") and cara in ("west", "east", "up", "north"):
            if z == "cabeza" and i["caja"] == 6 and cara in ("north",) and abs(abs(lx) - 4) < 1.2 and abs(ly + 3.6) < 1.1: return (14, 10, 12, 255), 0
            # Cicatrices viejas en el hocico, tres zarpazos en diagonal.
            if z == "cabeza" and px > -2 and -44 < lz < -24 and abs((lz * .6 + ly * 1.4 + 200) % 6) < 1 and -10 < ly < 1: return (186, 146, 116), .05
            if z == "cabeza" and grieta(px, py, pz, .3, 15, .03): return (36, 40, 32), 0           # surcos del hueso
        if (z == "cabeza" and cara == "down" or i["hueso"] == "jaw" and cara == "up") and abs(px) < 11: return ((176, 82, 88) if r > .28 else (142, 58, 68)), (r - .5) * .2 - (.14 if abs(px) < 1.2 else 0)      # el paladar: se ve cuando respira
        if z in ("cuerpo", "cabeza", "mandibula", "pata", "pie") and cara != "down":
            # El barro le llega hasta donde se hunde, y chorrea.
            nivel = 14 - 8 * (g - .3) - 5 * max(0, ruido(px * .5, 0, pz * .5, 12) - .55) * 4
            if z in ("pata", "pie") and py > 8 + 6 * g or z not in ("pata", "pie") and py > nivel: return (BARRO if r > .3 else (62, 46, 34)), (r - .5) * .2 + (.14 if abs(py - nivel) < 1 else 0)
            if cara == "up" and z == "cuerpo" and g > .6: return musgo(i, px, py, pz)
        return base(i)
    return f


def anim_pholi(p, P):
    dg = {"r_arm": 0, "l_leg": .08, "l_arm": .5, "r_leg": .58}; tras, _ = cadena(p); algas = [h for h in p if h.startswith("weed")]; canas = [h for h in p if h.startswith("reed")]
    def cosas(f, v, a):      # cañas y algas siguen al cuerpo con retraso
        return {**{f"{h}.r": (a * .5 * s(TAU * v * f - .7 * j), a * .7 * s(TAU * v * f - .5 * j - .6), 0) for j, h in enumerate(algas)}, **{f"{h}.r": (a * .35 * s(TAU * v * f - .4 * j), 0, a * .5 * s(TAU * v * f - .5 * j - 1)) for j, h in enumerate(canas)}}
    def andar(vel, viaje, apoyo, alza, a, sube, boca):
        def cuerpo(f):
            w = lambda q: s(TAU * (f - q)); golpe_ = max(0, c(2 * TAU * f)) ** 3; r = {"body.p": (0, sube + 1.1 * c(2 * TAU * f), 0), "body.r": (.02 * c(2 * TAU * f), -a * 1.4 * w(-.25), .035 * w(0)), "f1.r": (-.05, a * w(-.25), 0), "head.r": (-.04 + .035 * c(2 * TAU * f - .5), a * .45 * w(-.25), 0), "jaw.r": (boca + .04 * golpe_, 0, 0), "throat.p": (0, 1.4 * golpe_, 0), **cosas(f, 2, .1)}
            for i, h in enumerate(tras): r[f"{h}.r"] = (0, (a if i < 3 else -a * 1.15) * (w(-.25) if i < 3 else w(-.25 + .1 * i)), 0)
            return r
        while True:
            try: return N_.marcha(p, P, vel, round(viaje / vel / apoyo, 3), apoyo, alza, dg, cuerpo, .75, 32)
            except AssertionError: viaje *= .95
    def con_patas(cuadro, dur, n, pies, rema=.1):
        base = {h: v["r"][0][1] for h, v in N_.mover(p, P, 1, True, lambda f: {}, pies, 1)["huesos"].items()}
        def todo(f):
            q = {f"{h}.r": v for h, v in base.items()}
            for j, h in enumerate(("r_arm", "l_leg", "l_arm", "r_leg")): x, y, z = base[h]; q[f"{h}.r"] = (x, y, z + rema * s(TAU * f - 1.5 * j)); x, y, z = base[h + "2"]; q[f"{h}2.r"] = (x + rema * s(TAU * f - 1.5 * j - .8), y, z)
            return {**q, **cuadro(f)}
        return ciclo(p, dur, n, todo)
    recoge = lambda f, q, x, z, gi: (x * .74, z + 17, gi, 1.2, 13, .5)
    def nada(f):
        o = onda(p, f, .07, .5, 1.4, 1.0); return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "body.r": (0, o["body"], .03 * s(TAU * f)), "body.p": (2.5 * s(TAU * f + 1.2), 0, 0), "jaw.r": (.03, 0, 0), **cosas(f, 1, .22)}
    A = {"swim": con_patas(nada, 2.6, 32, recoge), "walk": andar(28, 42, .68, 7, .13, 0, .02), "run": andar(88, 56, .52, 10, .2, -3, .16)}
    D = 10.0; mira = saltos(((1.6, .3), (4.4, -.28), (7, 0)), .9) + [(D, 0)]
    def quieto_(f):
        t = f * D; m = curva(mira, t); q = max(0, s(TAU * 3 * f)); r = {"body.p": (0, .7 * s(TAU * 3 * f), 0), "f1.r": (-.04, m * .4, 0), "head.r": (-.05 + .02 * s(TAU * 3 * f), m * .5, 0), "throat.p": (0, 2.6 * q, 0), "jaw.r": (.03 + (.4 * max(0, s(math.pi * (t - 7.4) / 1.6)) if 7.4 < t < 9 else 0), 0, 0), "lids.p": (0, -5.6 * max(0, *(1 - abs(t - e) / .14 for e in (1.4, 4.2, 7.1))), 0), **cosas(f, 3, .05)}
        for i, h in enumerate(tras): r[f"{h}.r"] = (0, (.03 if i < 3 else .09) * s(TAU * f - .5 * i) + (.05 if i > 2 else .02), 0)
        return r
    A["idle"] = N_.mover(p, P, D, True, quieto_, None, 100)
    def acecha(f):       # hundido en el barro: solo asoman los ojos, la costra y las cañas
        o = onda(p, f, .015, .14, 1.2, .9); return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "f1.r": (-.08, 0, 0), "head.r": (-.05, .04 * s(TAU * f), 0), "body.p": (0, 1.2 * s(TAU * 2 * f), 0), **cosas(f, 1, .05)}
    A["lurk"] = con_patas(acecha, 6.0, 48, lambda f, q, x, z, gi: (x * .95, z + 4, gi, .5, 8, .2))
    # Rugido: se levanta sobre los brazos, hincha la garganta y sacude la costra.
    T = 3.2; K = lambda *k: [(a, b, SUAVE) for a, b in k]
    from animaciones import valor
    pistas = {"body.p": K((0, m0), (.7, (0, 4, 5)), (1.05, (0, -5, -4)), (2.4, (0, -4.4, -3)), (T, m0)), "body.r": K((0, m0), (.7, (.06, 0, 0)), (1.05, (-.17, 0, 0)), (2.4, (-.15, 0, 0)), (T, m0)), "b1.r": K((0, m0), (1.05, (.07, 0, 0)), (2.4, (.07, 0, 0)), (T, m0)), "b2.r": K((0, m0), (1.05, (.06, 0, 0)), (2.4, (.06, 0, 0)), (T, m0)),
        "f1.r": K((0, m0), (.7, (.12, 0, 0)), (1.05, (-.2, 0, 0)), (1.5, (-.2, .22, 0)), (2, (-.2, -.22, 0)), (2.4, (-.18, 0, 0)), (T, m0)), "head.r": K((0, m0), (.7, (.16, 0, 0)), (1.05, (-.26, 0, 0)), (1.5, (-.26, .16, .1)), (2, (-.26, -.16, -.1)), (2.4, (-.22, 0, 0)), (T, m0)), "jaw.r": K((0, m0), (.7, (.04, 0, 0)), (1.05, (.78, 0, 0)), (2.3, (.72, 0, 0)), (2.7, (.06, 0, 0)), (T, m0)), "throat.p": K((0, m0), (.7, (0, 5, 0)), (1.05, (0, 1, 0)), (2.3, (0, 3, 0)), (T, m0))}
    def ruge(f):
        t = f * T; tiembla = .03 * s(TAU * 9 * t) if 1.05 < t < 2.3 else 0; r = {k: valor(v, t) for k, v in pistas.items()}; x, y, z = r["head.r"]; r["head.r"] = (x + tiembla, y, z + tiembla); r |= cosas(f, 9, .25 if 1 < t < 2.5 else .02 * s(math.pi * f))
        for i, h in enumerate(tras[3:]): r[f"{h}.r"] = (0, .16 * s(math.pi * f) * s(TAU * 1.5 * f - .6 * i), 0)
        return r
    A["roar"] = N_.mover(p, P, T, False, ruge, None, 64)
    caer = {"body.p": K((0, m0), (.6, (0, -3, 3)), (1.5, (0, 3.6, 0)), (1.75, (0, 2.6, 0)), (2, (0, 3.6, 0))), "body.r": K((0, m0), (.6, (-.08, 0, .04)), (1.5, (0, 0, .05)), (2.6, (0, 0, .05))), "f1.r": K((0, m0), (.6, (-.25, .15, 0)), (1.5, (.1, .1, 0)), (2.6, (.1, .12, 0))), "head.r": K((0, m0), (.6, (-.3, .1, .1)), (1.55, (.0, .15, .12)), (1.8, (-.06, .15, .12)), (2.1, (.02, .15, .12))), "jaw.r": K((0, m0), (.6, (.7, 0, 0)), (1.6, (.12, 0, 0)), (2.6, (.22, 0, 0))), "lids.p": K((0, m0), (1.4, m0), (2.4, (0, -5.6, 0)))}
    def muere(f):
        t = f * 2.8; r = {k: valor(v, t) for k, v in caer.items()}
        for i, h in enumerate(tras): r[f"{h}.r"] = (0, .08 * i * .4 * f * (1 if i % 3 else -1) + .12 * s(TAU * f) * (1 - f) * (i > 2), 0)
        return r
    A["death"] = N_.mover(p, P, 2.8, False, muere, None, 48); return A | titanes_ataques.pholiderpeton(p, P, con_patas, recoge, cosas)


with pie_grande(): _p, _P = pholiderpeton()
def _anim_pholi(p):
    with pie_grande(): return anim_pholi(p, _P)
guardar("Titan_Pholiderpeton", (1024, 512), _p, piel_pholi(), _anim_pholi)


# ================================================================ Arthropleura
ORDEN = ["f5", "f4", "f3", "f2", "f1", "body"] + [f"b{i}" for i in range(1, 9)]
ANCHOS = [42, 52, 58, 62, 64, 64, 64, 64, 62, 60, 56, 50, 42, 32]


def arthropleura():
    p = {}; lista = {}; azar = random.Random(5)
    def placas(w):
        m = 24 if w > 40 else 18; l = (w - m) // 2; r = []
        for z in (-10, 0): r += [(-m / 2, -11, z, m, 15, 11), (-m / 2 + 3, -14, z + 1.5, m - 6, 4, 8), (-w / 2, -7, z + .3, l + 1, 5, 11), (m / 2 - 1, -7, z + .3, l + 1, 5, 11), (-w / 2 + 4, -9, z + 1.6, l - 4, 3, 8), (m / 2, -9, z + 1.6, l - 4, 3, 8), (-w / 2 - 3, -6, z + 4, 4, 4, 7), (w / 2 - 1, -6, z + 4, 4, 4, 7), (-w / 2 - 4, -5, z + 9, 3, 2, 5), (w / 2 + 1, -5, z + 9, 3, 2, 5)]
        return r
    def bultos(w): return [(x - 1.5, y, z + 6, 3, 3, 3) for z in (-10, 0) for x, y in ((-w / 2 + 6, -11), (-w / 2 + 13, -11), (-5, -16), (5, -16), (w / 2 - 13, -11), (w / 2 - 6, -11))]
    for n in ["body", "f1", "f2", "f3", "f4", "f5"] + [f"b{j}" for j in range(1, 9)]:
        padre = "root" if n == "body" else "body" if n[1] == "1" else n[0] + str(int(n[1]) - 1); w = ANCHOS[ORDEN.index(n)]; j = ORDEN.index(n)
        p[n] = (padre, (0, -4, -20) if n == "body" else (0, 0, -20 if n[0] == "f" else 20), m0, placas(w), "placa"); p["t_" + n] = (n, m0, m0, bultos(w), "pua")
        # Costra de carbón: tapa el lomo, y es lo que se le rompe cuando choca.
        lajas = []
        for z in (-10, 0):
            for x in range(-w // 2 + 2, w // 2 - 4, 8):
                if azar.random() < .8: h = azar.randint(3, 6); a = azar.randint(6, 9); alto = -14.5 if abs(x + 4) < 9 else -9.5; lajas.append((x + azar.randint(0, 1), alto - h + 2, z + azar.randint(0, 2), a, h, azar.randint(7, 10)))
        if j not in (0, 13): p["costra_" + n] = (n, m0, m0, lajas, "carbon")
    p["head"] = ("f5", (0, 1, -10), (.1, 0, 0), [(-15, -11, -5, 30, 13, 8), (-13, -9, -17, 26, 14, 13), (-10, -7.5, -21, 20, 12, 5), (-11, -11, -14, 22, 4, 10), (-6, -12.4, -10, 12, 3, 7)], "cabeza")
    for l, sg in LADOS:
        p[f"{l}_eye"] = ("head", (-sg * 10, -5, -13), (0, -sg * .1, sg * .3), [((-9 if sg > 0 else 0), -1.5, -1.5, 9, 3, 3)], "tallo"); p[f"{l}_eye2"] = (f"{l}_eye", (-sg * 9, 0, 0), m0, [(-3.5, -3.5, -3.5, 7, 7, 7), (-4, -2.5, -2.5, 8, 5, 5), (-2.5, -4, -2.5, 5, 8, 5), (-2.5, -2.5, -4, 5, 5, 8)], "ojo")
        p[f"{l}_antenna"] = ("head", (-sg * 6, -5, -20), (-.2, sg * .4, 0), [(-1.5, -1.5, -7, 3, 3, 7), (-1, -1, -14, 2, 2, 8)], "antena"); p[f"{l}_antenna2"] = (f"{l}_antenna", (0, 0, -13.5), (.35, 0, 0), [(-1.5, -1.5, -7, 3, 3, 7), (-2, -2, -13, 4, 4, 6)], "antena")
        # Mandíbula con dientes y, atrás, los dos pares de maxilas.
        p[f"{l}_jaw"] = ("head", (-sg * 9, 5, -15), (0, 0, 0), par("x", "", (0, 0, 0), m0, [(-5, -3, -13, 7, 6, 15), (-3, -2, -20, 6, 5, 9), (0, -1.5, -25, 5, 3, 7), (2, -1, -13, 4, 3, 3), (2, -1, -7, 3, 3, 3)], "")[f"{l}_x"][3], "garra")
        for k in (1, 2): p[f"{l}_palp{k}"] = ("head", (-sg * (7 + 2 * k), 5, -15 + 5 * k), (.35, -sg * .25, 0), [(-1.5, -1, -8, 3, 3, 9), (-1, -.5, -13, 2, 2, 6)], "pata")
    p["telson"] = ("b8", (0, -1, 10), m0, [(-11, -7, 0, 22, 10, 9), (-7, -5, 8, 14, 7, 5), (-9, -4, 11, 3, 3, 8), (6, -4, 11, 3, 3, 8)], "placa")
    R, P = armazon(p); i = 0
    for n, w in zip(ORDEN, ANCHOS):
        for j, z in (("A", -5), ("B", 5)): lista[f"leg_{n}{j}"] = dict(padre=n, cadera=(-w / 2 + 14, 2, z), tramos=(23, 24, 10), grosor=(7, 5, 3), pie=(-w / 2 - 19 + 2 * c(i * .9), P[n][2] + z + 3 * s(i * .9)), junta=True); i += 1
    ps = B_.patas(p, lista)
    for q, d in ps.items():      # púas del lado de abajo de cada pata
        h = d["huesos"][1]; sg = d["sg"]; v = p[h]; p[h] = (*v[:3], v[3] + [(-sg * 14 * k - 1, 1.5, -1, 2, 3, 2) for k in (.35, .75)], v[4])
    return B_.parar(p, ps), ps


BRASA = ((255, 214, 96), (255, 142, 38), (214, 66, 22))
def piel_arthro(i):
    z, cara, x, y, cw, ch = (i[q] for q in ("zona", "cara", "x", "y", "cw", "ch")); px, py, pz = i["p"]; lx, ly, lz = i["local"]; r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .16, py * .16, pz * .16, 9); luz = (r - .5) * .14 + (g - .5) * .22
    fuego = lambda k: (brillo(BRASA[0 if k > .62 else 1 if k > .42 else 2]), 0)
    if z == "placa":
        if cara == "down": return fuego(ruido(px * .3, 0, pz * .3, 4)) if grieta(px, 0, pz, .09, 13, .07) or grieta(px, 0, pz, .16, 29, .05) else ((112, 72, 52) if int(pz + 400) % 10 else (58, 34, 30), luz)      # la panza, agrietada por el calor
        if cara == "up" and grieta(px, 0, pz, .11, 3, .022) and g > .32: return fuego(ruido(px * .3, 0, pz * .3, 4))      # grietas encendidas
        if cara == "north" and i["caja"] % 10 in (0, 1, 2, 3) and y > 1: return fuego(ruido(px * .25, py * .25, pz * .1, 7)) if r > .34 else ((60, 26, 20), 0)       # la juntura entre placas
        if cara in ("west", "east") and x < 2 and r > .3 and i["caja"] % 10 in (0, 2, 3): return fuego(r)
        if cara == "up" and y >= ch - 2 or cara == "south": return (38, 22, 20), .05
        if cara == "up" and y == ch - 3: return (178, 98, 54), .06
        return ((132, 62, 38) if g > .5 else (98, 42, 30)), luz + (.12 if cara == "up" and abs(lx) < 1 else 0)
    if z == "carbon":
        if cara == "up" and grieta(px, 0, pz, .3, 14, .028): return fuego(r) if g > .45 else ((92, 40, 26), 0)
        if cara == "up" and g < .36: return (150, 142, 134), luz         # ceniza
        return ((44, 38, 40) if r > .42 else (28, 24, 28)), luz + (.16 if (x + 2 * y) % 7 == 0 else 0)       # carbón, con vetas que brillan
    if z == "pua": return ((206, 150, 84) if cara == "up" else (150, 92, 54)), luz
    if z == "cabeza": return ((70, 32, 28) if cara != "down" else (150, 98, 66)), luz + (.1 if grieta(px, py, pz, .25, 8, .04) else 0)
    if z == "tallo": return (150, 84, 50), (.1 if int(abs(lx)) % 3 == 0 else -.05)
    if z == "ojo": return brillo((255, 176, 66) if (x // 2 + y // 2) % 2 else (196, 74, 26)) if (x % 2 == 0 and y % 2 == 0) else (42, 18, 20, 255), 0
    if z == "antena": return ((214, 148, 78) if int(abs(lz)) % 4 else (120, 66, 38)), luz
    if z == "garra": return ((52, 30, 28) if lz > -12 else (222, 168, 100)), luz + .06
    if z in ("pata", "tarso"): u = int(abs(lx)); return ((112, 58, 36) if u > 12 else (198, 132, 70) if u % 7 else (124, 70, 40)) if z == "pata" else ((86, 44, 32) if u < 4 else (40, 24, 24)), luz
    return (100, 60, 40), luz


def anim_arthro(p, ps):
    def cola(f, v, a): return {f"{n}.p": (0, a * (s(TAU * (v * f + i * .11)) - (s(TAU * (v * f + (i + 1) * .11)) if n[0] == "f" else s(TAU * (v * f + (i - 1) * .11)) if n[1:].isdigit() else 0)), 0) for i, n in enumerate(ORDEN)}
    def cara(f, v, a=1): return {**{f"{l}_antenna.r": (a * .2 * s(TAU * (v * f + q)), a * g * .25 * s(TAU * (v * f + q + .3)), 0) for l, g, q in (("r", 1, 0), ("l", -1, .4))}, **{f"{l}_antenna2.r": (a * .25 * s(TAU * (v * f + q + .2)), 0, 0) for l, q in (("r", 0), ("l", .4))}, **{f"{l}_eye.r": (0, g * .12 * s(TAU * (v * f + q)), .06 * s(TAU * v * f + q)) for l, g, q in (("r", 1, .1), ("l", -1, .6))}, **{f"{l}_palp{k}.r": (.12 * s(TAU * (2 * v * f + .3 * k + q)), 0, 0) for l, q in (("r", 0), ("l", .5)) for k in (1, 2)}}
    fases = {}
    for q in ps: n = q.split("_")[2]; i = ORDEN.index(n[:-1]) + (.5 if n[-1] == "B" else 0); fases[q] = i * .17 + (.5 if q[0] == "l" else 0)
    # Dobla apenas el cuerpo hacia los costados mientras avanza, para que no parezca un tren.
    vibora = lambda f, a: {f"{n}.r": (0, a * s(TAU * f - .55 * i), 0) for i, n in enumerate(ORDEN) if n != "body"}
    A = {"walk": B_.marcha(p, ps, 44, 26, .64, 6, fases, lambda f: {**cola(f, 1, .8), **vibora(f, .012), **cara(f, 1), "head.r": (.04 * s(TAU * f), .05 * s(TAU * f), 0)}, 20),
         "run": B_.marcha(p, ps, 130, 30, .5, 7.5, fases, lambda f: {**cola(f, 1, 1.2), **vibora(f, .016), **cara(f, 1), "head.r": (.08 + .05 * s(TAU * f), .03 * s(TAU * f), 0), "r_jaw.r": (0, .3, 0), "l_jaw.r": (0, -.3, 0)}, 20)}
    d = 9.0; mira = saltos(((1, .3), (2.8, -.28), (4.4, 0), (6.4, .2), (8, 0)), .6) + [(d, 0)]
    def idle(f):
        t = f * d; m = curva(mira, t); masca = max(0, s(TAU * 1.5 * t)) if 4.6 < t < 7 else 0
        return {**{f"{n}.p": (0, -.5 * (s(TAU * 2 * f - i * .35) - s(TAU * 2 * f - (i + (1 if n[0] == "f" else -1)) * .35) if n != "body" else s(TAU * 2 * f - i * .35)), 0) for i, n in enumerate(ORDEN)}, **cara(f, 5), "head.r": (.05 * s(TAU * 2 * f), m, 0), "f5.r": (0, m * .3, 0), "f4.r": (0, m * .2, 0), **{f"{l}_jaw.r": (0, g * .4 * masca, 0) for l, g in LADOS}}
    def inquietas(f, q, x, z):
        t = f * d; i = ORDEN.index(q.split("_")[2][:-1]); e = 0
        for t0, lado in ((2, "r"), (5.4, "l")): k = t - t0 - i * .12; e = max(e, s(math.pi * k / .4) if 0 < k < .4 and q[0] == lado else 0)
        return x, z - 2.4 * e, 5 * e
    A["idle"] = B_.mover(p, ps, d, True, idle, inquietas, 60)
    # Se alza: levanta el tercio de adelante, abre las patas y muestra las brasas de la panza. Sirve para la presentación.
    sube = {"f1": -.2, "f2": -.34, "f3": -.34, "f4": -.22, "f5": .14, "head": .5}; T = 3.0; delante = [q for q in ps if q.split("_")[2][:-1] in ("f2", "f3", "f4", "f5")]
    A["roar"] = golpe(T, {**{f"{n}.r": [(0, m0), (.3, (-a * .2, 0, 0)), (.85, (a, 0, 0), REBOTE), (1.4, (a * .94, .08, 0)), (2.1, (a, -.08, 0)), (T, m0)] for n, a in sube.items()}, **{f"{q}.r": [(0, m0), (.4, m0)] + [(.7 + .12 * j, (0, (.35 if j % 2 else -.35) * (1 if q[0] == "r" else -1), .35 * (1 if q[0] == "r" else -1))) for j in range(13)] + [(T, m0)] for q in delante},
        **{f"{l}_jaw.r": [(0, m0), (.8, (0, g * .7, 0))] + [(.9 + .15 * j, (0, g * (.1 if j % 2 == 0 else .7), 0)) for j in range(9)] + [(T, m0)] for l, g in LADOS}, **{f"{l}_eye.r": [(0, m0), (.8, (-.2, 0, g * .4)), (2.2, (-.2, 0, g * .4)), (T, m0)] for l, g in LADOS}, **{f"{l}_antenna.r": [(0, m0), (.8, (-.7, g * .4, 0)), (1.4, (-.4, g * .7, 0)), (2.1, (-.7, g * .4, 0)), (T, m0)] for l, g in LADOS}})
    # Muerte: se retuerce, da una vuelta y queda patas arriba, con las patas cerrándose en ola.
    ola = lambda q: .9 + .06 * ORDEN.index(q.split("_")[2][:-1])
    A["death"] = golpe(2.6, {"body.p": [(0, m0), (.7, (0, -16, 0), SALE), (1.25, (0, 6, 0), ENTRA), (1.4, (0, 4, 0)), (1.55, (0, 6, 0))], "body.r": [(0, m0), (.35, (0, 0, -.15)), (1.25, (0, 0, math.pi), ENTRA)], **{f"{n}.r": [(0, m0), (.4, (0, .14 * (-1) ** (i // 2), 0)), (.8, (0, -.14 * (-1) ** (i // 2), 0)), (1.8, (0, .05 * (-1) ** (i // 3), 0))] for i, n in enumerate(ORDEN) if n != "body"},
        **{f"{q}.r": [(0, m0), (ola(q), (0, 0, (.5 if q[0] == "r" else -.5))), (ola(q) + .5, (0, 0, (.2 if q[0] == "r" else -.2)))] for q in ps}, **{f"{q}b.r": [(0, m0), (ola(q), m0), (ola(q) + .6, (0, 0, (-1.1 if q[0] == "r" else 1.1)))] for q in ps}, **{f"{l}_antenna.r": [(0, m0), (1.4, (.6, g * .5, 0))] for l, g in LADOS}})
    return A | titanes_ataques.arthropleura(p, ps)


_pa, _qa = arthropleura()
guardar("Titan_Arthropleura", (1024, 1024), _pa, piel_arthro, lambda p: anim_arthro(p, _qa))


# ================================================================ Meganeura
TRAMOS = (42, 38, 34); LARGO = sum(TRAMOS); CUERDA = {"wing": 26, "hind": 32}
FORMA = {"wing": lambda u: (.16 * max(0, u - .8) * 5 * u, min(1, .5 + .5 * s(math.pi * min(1, u * .75 + .2)) - 2.6 * max(0, u - .86))), "hind": lambda u: (.02 + .8 * max(0, u - .8), min(1, .62 + .42 * s(math.pi * min(1, u * 1.1 + .25)) - 2.4 * max(0, u - .84)))}


def meganeura():
    p = {"body": ("root", (0, -16, -14), (-.12, 0, 0), [(-8, -11, -14, 16, 22, 28), (-10, -8, -12, 20, 16, 24), (-6, -14, -11, 12, 5, 22), (-6, 9, -12, 12, 4, 18), (-4, -15.5, -6, 8, 3, 13)], "torax"), "neck": ("body", (0, -2, -14), (.1, 0, 0), [(-4, -5, -4, 8, 9, 6), (-6, -7, -2.5, 12, 6, 3)], "torax")}
    p["head"] = ("neck", (0, -1, -3.5), (.14, 0, 0), [(-7, -4, -9, 14, 13, 9), (-5, 6, -11, 10, 6, 8), (-4, 1, -12.4, 8, 7, 5)], "cabeza")
    p["eyes"] = ("head", m0, m0, [(-12, -9, -10, 11, 15, 11), (-13, -7, -9, 12, 11, 9), (-11, -10.4, -8.6, 9, 3, 8), (1, -9, -10, 11, 15, 11), (1, -7, -9, 12, 11, 9), (2, -10.4, -8.6, 9, 3, 8)], "ojo")
    p |= par("jaw", "head", (-3.5, 9, -9), m0, [(-3, 0, -5, 5, 5, 6), (-1, 4, -6, 4, 4, 3), (1, 1, -7, 2, 3, 3), (1, 6, -6.6, 2, 3, 2)], "garra") | par("horn", "head", (-2.5, -3, -11), (-.6, .35, 0), [(-1, -1, -5, 2, 2, 5), (-.5, -.5, -10, 1, 1, 6)], "garra")
    padre, z = "body", 12
    for i, (w, h, l) in enumerate(((13, 14, 12), (11, 11, 13), (9, 9, 13), (9, 9, 13), (9, 9, 13), (9, 9, 12), (10, 9, 11), (9, 8, 9))): p[f"b{i + 1}"] = (padre, (0, -2 if i == 0 else 0, z), ((.12 if i == 0 else -.015), 0, 0), [(-w / 2, -h / 2 + 1, 0, w, h - 2, l + 1), (-w / 2 + 1.5, -h / 2, .05, w - 3, h, l + 1)] + ([(-w / 2 - 1, -h / 2 + 1, l - 2, w + 2, h - 2, 2)] if i else []), "abdomen"); padre, z = f"b{i + 1}", l
    p |= par("clasp", "b8", (-2.5, 0, 9), (0, .22, 0), [(-1, -1, 0, 3, 3, 8), (0, -.5, 7, 2, 2, 5)], "garra")
    for n, z in (("wing", -6), ("hind", 7)):
        for l, sg in LADOS:
            A = CUERDA[n]; giro = -.1 if n == "wing" else .08; padre = "body"; piv = (sg * -5, -13 + (0 if n == "wing" else 1.5), z)
            for j, L in enumerate(TRAMOS):
                q = f"{l}_{n}" + ("" if j == 0 else str(j + 1)); p[q] = (padre, piv, (.12, sg * giro, sg * .1) if j == 0 else m0, [((-L if sg > 0 else 0), -.5, -A * .3, L, 1, A)], "ala"); padre, piv = q, (-sg * L, 0, 0)
            p[f"{l}_{n}_root"] = (f"{l}_{n}", m0, m0, [((-12 if sg > 0 else 0), -1.5, -6, 12, 3, 8), ((-26 if sg > 0 else 0), -1, -7, 26, 2, 3)], "torax")       # nervio grueso del borde de ataque
    lista = {f"leg{i + 1}": dict(padre="body", cadera=(-5, 10, z), tramos=(L, L, 14), grosor=(5, 4, 2), pie=(-x, pz), junta=True) for i, (z, x, pz, L) in enumerate(((-10, 25, -46, 22), (-3, 34, -20, 22), (4, 31, 10, 24)))}
    ps = B_.patas(p, lista)
    for q, d in ps.items():
        sg = d["sg"]; g = d["huesos"]; L = d["tramos"][0]
        for h, L_, w, n, a in ((g[0], L, 2.5, 3, 3), (g[1], L, 2, 5, 5), (g[2], 14, 1, 3, 3)): v = p[h]; p[h] = (*v[:3], v[3] + [(-sg * L_ * (k + .6) / n - 1, w - .5, -1 + .4 * (k % 2), 1, a, 1) for k in range(n)], v[4])       # la canasta de púas
    # Hombros de donde salen las patas
    p["hips"] = ("body", m0, m0, [(q * 5 - 4, 7, z - 4, 8, 7, 8) for z in (-10, -3, 4) for q in (-1, 1)], "torax")
    return B_.parar(p, ps), ps


RAYO = ((214, 250, 255), (120, 222, 255), (64, 150, 232))
def piel_mega(i):
    z, cara, x, y, cw, ch = (i[q] for q in ("zona", "cara", "x", "y", "cw", "ch")); px, py, pz = i["p"]; lx, ly, lz = i["local"]; h = i["hueso"]; r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .2, py * .2, pz * .2, 9); luz = (r - .5) * .1 + (g - .5) * .2
    if z == "ala":
        if cara not in ("up", "down"): return NADA
        n = "hind" if "hind" in h else "wing"; j = int(h[-1]) - 1 if h[-1].isdigit() else 0; sx = abs(lx) + sum(TRAMOS[:j]); A = CUERDA[n]; u = sx / LARGO; v = (lz + A * .3) / A; a, b = FORMA[n](min(1, u)); lado = 1 if h[0] == "r" else 2
        # Borde de atrás comido y quemado, distinto en cada ala.
        muerde = max(0, ruido(sx * .13, lado * 9.3, 5 if n == "wing" else 17, 3) - .52) * 1.5 * min(1, u * 1.6) * max(0, 1 - max(0, u - .62) * 3.4); b -= muerde
        if not a <= v <= b: return NADA
        hueco = ruido(sx * .11, v * A * .16, lado * 7 + (3 if n == "hind" else 0), 11)
        if hueco > .8 and .25 < u < .8: return NADA
        paso = 1 / A; w = (v - a) / max(.01, b - a); cx, cz = int(sx), int(lz + A * .3)
        if v - a < paso * 1.6: return ((40, 34, 40, 255), 0) if (cx % 5) else (brillo(RAYO[1]), 0)
        if b - v < paso * 1.1 or hueco > .765 and .25 < u < .8: return (34, 26, 28, 255), 0
        if .84 < u < .92 and w < .22: return (58, 34, 40, 255), 0          # mancha oscura cerca de la punta
        # Nervios largos que se abren hacia la punta; por tres de ellos corre el rayo.
        for k, base in enumerate((.12, .26, .42, .6, .78)):
            linea = base * (1 + .25 * s(3 * u + k)) + .035 * s(sx * .35 + k * 2) * (k in (0, 1, 3))
            if abs(w - linea) < .55 * paso / max(.2, b - a):
                if k in (0, 1, 3) and ruido(sx * .16, k * 5, lado, 6) > .36 + .24 * u: return brillo(RAYO[0] if ruido(sx * .4, k, lado, 2) > .55 else RAYO[1]), 0
                return (62, 52, 54, 255), 0
        if (cx + (cz // 4) * 2) % 5 == 0: return (92, 84, 82, 255), 0
        e = ruido((cx + (cz // 4) * 2) // 5 * 7.7, cz // 4 * 5.3, lado, 4)
        if e > .56 and u > .08: return NADA            # celdas vacías: el ala deja pasar la luz
        return (*((126, 140, 146) if e > .42 else (156, 150, 128) if e > .28 else (92, 108, 122)), 255), 0
    if z == "ojo":
        if cara == "down": return (34, 20, 40), 0
        if (x + y) % 2 == 0 and y < ch * .45 and x % 4 == 0: return brillo((150, 206, 255)), 0
        return ((84, 58, 122) if (x // 2 + y // 2) % 2 else (52, 40, 92)), (.25 if i["k"] < .25 else 0) + ((.1) if (x + y) % 2 else -.06)
    if z in ("torax", "abdomen", "cabeza"):
        if cara != "down" and grieta(px, py, pz, .1, 23, .02) and (z != "cabeza"): return brillo(RAYO[0 if r > .6 else 1 if r > .35 else 2]), 0       # marcas de rayo
        if z == "abdomen":
            fin = i["dim"][5]
            if i["caja"] == 2: return (26, 28, 36), luz + .08
            if lz < 2.4 and cara != "down": return (190, 160, 78), luz
            return ((40, 66, 74) if abs(lx) > 1.6 or cara != "up" else (24, 32, 42)), luz
        if z == "torax" and cara in ("west", "east") and (x + y) % 11 < 2: return (184, 156, 80), luz
        return ((42, 72, 74) if g > .42 else (28, 42, 52)), luz + (.08 if (x + y) % 3 == 0 else 0)          # aterciopelado
    if z == "garra": return ((44, 38, 44) if r > .4 else (26, 24, 30)), luz + (.14 if cara == "up" else 0)
    if min(i["dim"][3:]) == 1 and z in ("pata", "tarso"): return (176, 150, 96), .05
    return ((36, 40, 48) if int(abs(lx)) % 8 else (150, 126, 70)) if z == "pata" else (28, 28, 34), luz


def anim_mega(p, ps):
    g = {"r": 1, "l": -1}; cola = [f"b{i}" for i in range(1, 9)]
    def vuelo(amp, incl, colgada, ciclos=1, vaiven=2.0):
        def f_(f0):
            f = f0 * ciclos; r = {"body.p": (0, vaiven * s(TAU * f + .5), 0), "body.r": (incl + .02 * s(TAU * f), 0, .03 * s(TAU * f0)), "head.r": (-incl * .8, 0, 0)}
            for a, q in (("wing", 0), ("hind", .27)):
                for l, v in g.items(): r[f"{l}_{a}.r"] = (.2 * c(TAU * (f - q)), v * .08 * c(TAU * (f - q)), v * (amp * s(TAU * (f - q)) + .08)); r[f"{l}_{a}2.r"] = (.08 * c(TAU * (f - q - .1)), 0, v * -.22 * c(TAU * (f - q))); r[f"{l}_{a}3.r"] = (.1 * c(TAU * (f - q - .18)), 0, v * -.26 * c(TAU * (f - q - .08)))
            for i, h in enumerate(cola): r[f"{h}.r"] = (colgada / 8 + .02 * s(TAU * f - .5 * i - .4), .015 * s(TAU * f0 - .4 * i), 0)
            return r
        return f_
    cesta = lambda f, q, x, z: (x * .5, z * .3 - 26, 12)
    A = {"fly": B_.mover(p, ps, .4, True, vuelo(.5, .1, 0), cesta, 20), "hover": B_.mover(p, ps, 1.6, True, vuelo(.42, -.22, -.35, 4, 1.4), cesta, 64)}
    def planea(f):
        r = {"body.p": (0, 2 * s(TAU * f), 0), "body.r": (.04 + .03 * s(TAU * f), 0, .06 * s(TAU * f)), "head.r": (-.04, .1 * s(TAU * f), 0)}
        for a in ("wing", "hind"):
            for l, v in g.items(): r[f"{l}_{a}.r"] = (.03, 0, v * (.1 + .03 * s(TAU * 2 * f))); r[f"{l}_{a}2.r"] = (0, 0, v * (.04 + .02 * s(TAU * 2 * f - .6))); r[f"{l}_{a}3.r"] = (0, 0, v * (.05 + .03 * s(TAU * 4 * f)))
        for i, h in enumerate(cola): r[f"{h}.r"] = (.01 * s(TAU * f - .4 * i), .02 * s(TAU * f - .4 * i), 0)
        return r
    A["glide"] = B_.mover(p, ps, 3.0, True, planea, cesta, 36)
    d = 9.0; mira = saltos(((1, .5), (2.2, -.45), (4, 0), (6.4, .35), (7.8, 0)), .14) + [(d, 0)]
    def idle(f):
        t = f * d; tiembla = s(TAU * 9 * t) if 4.8 < t < 5.6 else 0; h = curva(mira, t); r = {"body.p": (0, .7 * s(TAU * 2 * f), 0), "head.r": (0, h, h * .3)}
        for a, q in (("wing", 0), ("hind", .12)):
            for l, v in g.items(): r[f"{l}_{a}.r"] = (0, 0, v * (.05 * s(TAU * (f + q)) + .05 * tiembla)); r[f"{l}_{a}2.r"] = (0, 0, v * (-.05 + .03 * s(TAU * (f + q) - .6))); r[f"{l}_{a}3.r"] = (0, 0, v * (-.05 + .03 * s(TAU * (f + q) - 1.1)))
        for i, n in enumerate(cola): r[f"{n}.r"] = (.02 * s(TAU * 4 * f - .5 * i), .02 * s(TAU * f - .3 * i), 0)
        for l, v in g.items(): r[f"{l}_jaw.r"] = (0, v * .25 * (max(0, s(TAU * 2 * t)) if 6.6 < t < 7.6 else 0), 0)
        return r
    def limpia(f, q, x, z):
        t = f * d
        if q == "r_leg1" and 2.6 < t < 3.9: k = s(math.pi * (t - 2.6) / 1.3); return x * (1 - .6 * k), z - 3 * k, (18 + 4 * s(TAU * 3 * t)) * k
        return x, z, 0
    A["idle"] = B_.mover(p, ps, d, True, idle, limpia, 100)
    # Amenaza, posada o en vuelo: abre las alas hacia arriba, arquea el abdomen y chasquea las mandíbulas.
    T = 2.4; K = {"body.r": [(0, m0), (.5, (-.28, 0, 0), REBOTE), (1.9, (-.26, 0, 0)), (T, m0)], "head.r": [(0, m0), (.5, (.2, 0, 0)), (1, (.2, .2, .15)), (1.5, (.2, -.2, -.15)), (T, m0)]}
    for a, sube in (("wing", .75), ("hind", .5)):
        for l, v in g.items(): K[f"{l}_{a}.r"] = [(0, m0), (.5, (0, v * -.15, v * sube), REBOTE)] + [(.6 + .1 * j, (0, v * -.15, v * (sube + (.07 if j % 2 else -.07)))) for j in range(13)] + [(T, m0)]; K[f"{l}_{a}3.r"] = [(0, m0), (.55, (0, 0, v * .16)), (1.9, (0, 0, v * .12)), (T, m0)]
    for i, h in enumerate(cola): K[f"{h}.r"] = [(0, m0), (.6, (.11, 0, 0)), (1.2, (.11, .05, 0)), (1.8, (.11, -.05, 0)), (T, m0)]
    for l, v in g.items(): K[f"{l}_jaw.r"] = [(0, m0)] + [(.5 + .15 * j, (0, v * (.6 if j % 2 == 0 else 0), 0)) for j in range(10)] + [(T, m0)]
    A["roar"] = golpe(T, K)
    # Muerte en el suelo: se le vencen las patas, cae de costado y las alas quedan tendidas.
    K = {"body.p": [(0, m0), (.35, (0, -5, 0), SALE), (.9, (0, 26, 0), ENTRA), (1.05, (0, 23.5, 0)), (1.2, (0, 26, 0))], "body.r": [(0, m0), (.35, (-.15, 0, .1)), (.9, (.1, 0, -.12), ENTRA), (2, (.12, 0, -.1))], "head.r": [(0, m0), (.9, (.1, .2, 0)), (1.6, (.3, .3, .2))]}
    for a in ("wing", "hind"):
        for l, v in g.items(): K[f"{l}_{a}.r"] = [(0, m0), (.2, (0, 0, v * .5)), (.4, (0, 0, v * -.2)), (.6, (0, 0, v * .4)), (1.1, (0, 0, v * (-.05 if l == "r" else .1))), (1.5, (0, 0, v * (-.03 if l == "r" else .08)))]
    for i, h in enumerate(cola): K[f"{h}.r"] = [(0, m0), (.4, (-.05, 0, 0)), (1.0, (.0, .06, 0)), (2.0, (-.012, .07, 0))]
    for l, v in g.items():
        for i in (1, 2, 3): K[f"{l}_leg{i}.r"] = [(0, m0), (.4, m0), (.9, (0, 0, v * .75)), (2.0, (0, v * -.2, v * .7))]; K[f"{l}_leg{i}b.r"] = [(0, m0), (.9, (0, 0, v * -.55)), (2.2, (0, 0, v * -1.1))]
    A["death"] = golpe(2.4, K); return A | titanes_ataques.meganeura(p, ps)


_pm, _qm = meganeura()
guardar("Titan_Meganeura", (1024, 512), _pm, piel_mega, lambda p: anim_mega(p, _qm))


# ================================================================ lo que hay que pegarle
# Una textura aparte que el juego suma encima, latiendo, solo mientras se lo puede lastimar.
def _panza(c, uv, luz, caras):
    """La parte de abajo del tercio de adelante, al rojo vivo."""
    W, H = c["tam"]; im = Image.new("RGBA", (W, H))
    for h in ("f1", "f2", "f3", "f4", "f5"):
        for i, b in enumerate(c["partes"][h][3]):
            if i % 10 not in (0, 2, 3): continue
            w, a, l = (math.ceil(v) for v in b[3:]); x0, y0, cw, ch = caras(*uv[h, i], w, a, l)["down"]
            for y in range(ch):
                for x in range(cw):
                    k = ruido(x * .22 + i * 9, y * .22, ord(h[1]) * 7, 6); lejos = abs(b[0] + x) / 34; k = max(0, min(1, .35 + .9 * k - .45 * lejos)); viva = luz[y0 + y, x0 + x, 3] > 0
                    im.putpixel((x0 + x, y0 + y), (255, 214, 96, 255) if viva else (int(90 + 150 * k), int(24 + 84 * k * k), int(6 + 18 * k), 255))
    return im


def _grietas(c, uv, luz, caras):
    """Lo que brilla, partido en cuatro: así se enciende de abajo hacia arriba, de la cola a la cabeza."""
    de = lambda h: next((k for k, ns in enumerate((("b8", "b7", "b6", "b5", "telson"), ("b4", "b3", "b2", "b1"), ("body", "f1", "f2"))) if any(q.startswith(ns) for q in h.split("_"))), 3); r = [luz * 0 for _ in range(4)]
    for (h, i), (x, y) in uv.items():
        for x, y, w, a in caras(x, y, *(math.ceil(v) for v in c["partes"][h][3][i][3:])).values(): r[de(h)][y:y + a, x:x + w] = luz[y:y + a, x:x + w]
    return {f"_kindle{k + 1}": Image.fromarray(q) for k, q in enumerate(r)}


def _abdomen(c, uv, luz, caras):
    """El abdomen entero, con las marcas de rayo al máximo."""
    W, H = c["tam"]; im = Image.new("RGBA", (W, H))
    for n in range(1, 9):
        for i, b in enumerate(c["partes"][f"b{n}"][3]):
            for cara, (x0, y0, cw, ch) in caras(*uv[f"b{n}", i], *(math.ceil(v) for v in b[3:])).items():
                for y in range(ch):
                    for x in range(cw):
                        k = ruido(x * .3 + i * 5, y * .3, n * 4, 8); viva = luz[y0 + y, x0 + x, 3] > 0
                        im.putpixel((x0 + x, y0 + y), (190, 246, 255, 255) if viva else (int(20 + 30 * k), int(80 + 90 * k), int(110 + 110 * k), 255))
    return im


EXPUESTO = {"Titan_Arthropleura": _panza, "Titan_Meganeura": _abdomen}
POR_PARTES = {"Titan_Arthropleura": _grietas}
