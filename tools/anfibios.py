"""Los dos anfibios del Último refugio: Diplocaulus, en el fondo del agua, y Actiobates, en la orilla.

Diplocaulus: el más viejo (D. salamandroides, Illinois, fines del Carbonífero) se conoce sobre todo por vértebras; la cabeza sale de sus parientes del Pérmico.
Vivía contra el fondo, quizás medio enterrado, y subía de golpe. Actiobates: un cráneo de 7 cm, ancho y de hocico cortado, con ojos enormes. Los colores no se conocen.
"""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, TAU
from carbonifero import golpe
from anatomia import mover, pata_completa, quieto
from acuaticos import cuerpo, ojos, boca, dientes, nadar, ciclo, respirar, lamina, lisa
from tetrapodos import armar, piel, animar, filas, curva, saltos
import acuaticos as A_

s, c = math.sin, math.cos
m0 = (0, 0, 0)
FORMAS, ANIMACIONES = {}, {}

# ---------- Diplocaulus ----------
ANCHO = 22
adelante = lambda x: -14 + 27 * (x / ANCHO) ** 1.4      # borde de adelante del búmeran, a "x" del centro
atras_ = lambda x: 14.5 * (x / ANCHO) ** 1.15
p = cuerpo(20.4, -4, (13, 6, 12), [(12, 6, 8, 0), (9, 5, 8, 0), (6, 5, 8, 0), (4, 4, 8, .2), (3, 3, 8, .1), (2, 2, 7, 0)], [(11, 5, 4, .2)])
cajas = []
for j in range(ANCHO // 2):
    x = 2 * j; a, b = adelante(x + .8), atras_(x + 1.2); alto = 5 if x < 4 else 4 if x < 8 else 3 if x < 13 else 2
    for q in (-1, 1): cajas.append((x if q > 0 else -x - 2, -alto * .62 + .02 * j, a, 2, alto, max(2, round(b - a))))
p |= {"head": ("f1", (0, -.3, -3.6), m0, cajas, "extra"), "eyes": ("head", m0, m0, [(-4.4, -4, -9.6, 2, 2, 2), (2.4, -4, -9.6, 2, 2, 2)], "extra"), "lids": ("head", m0, m0, [(-4.5, -2.4, -9.7, 2, 2, 2), (2.5, -2.4, -9.7, 2, 2, 2)], "extra"),
      "jaw": ("head", (0, 1.7, -1), (.02, 0, 0), [(-4, -.2, -11.4, 8, 1, 11), (-6, 0, -7, 12, 1, 7)], "mandibula"), "teeth": ("head", (0, 1.4, 0), m0, dientes(3.2, ((-10.4, 1), (-8.6, 1), (-6.8, 1)), 0) + [(x, 0, -11.8, 1, 1, 1) for x in (-1.8, -.5, .8)], "diente"),
      "ribbon": lamina("b4", (0, -1.6, 0), 2, 8), "ribbon2": lamina("b5", (0, -1.2, 0), 2, 8), "caudal": lamina("b6", (0, 0, 2), 5, 8, None)}
p |= pata_completa("arm", "body", (-5.6, .6, -3), 4, 4, (2, 2), (2, 3, 3, 2)); p |= pata_completa("leg", "b1", (-5.2, .6, 5), 4, 4, (2, 2), (2, 3, 3, 3, 2))
PATAS = {"arm": (-11.6, -6.4, .5, (-.7, -.3, .8)), "leg": (-11.2, 8.6, .7, (-.7, -.3, -.8))}; p = quieto(p, PATAS)
OLIVA, BARRO, ARENA, AMARILLO = (112, 100, 62), (66, 58, 42), (152, 136, 88), (206, 168, 78)
def cabezon(i, g, r):
    x, y, z = i["local"]; cara = i["cara"]; h = i["hueso"]
    if h == "eyes": return ((226, 188, 70) if cara == "up" and i["x"] == i["y"] or cara in ("west", "east") and i["y"] == 0 else (24, 20, 18)), 0
    if h == "lids": return BARRO, .05
    if cara == "down": return (214, 196, 146), (r - .5) * .1
    d = z - adelante(abs(x)); luz = (r - .5) * .1 + (g - .5) * .16
    if cara == "up" and abs(z + 11.4) < .8 and .9 < abs(x) < 2: return (20, 16, 16, 255), 0       # narinas
    if cara == "up" and d < 1.4 or abs(x) > ANCHO - 2 or cara != "up" and i["k"] < .3: return AMARILLO, luz
    if cara == "up" and (int(x + 60) * 2 + int(z + 60)) % 5 == 0: return BARRO, luz                  # hoyitos del hueso
    return (BARRO if g > .6 or 3 < d < 4.4 else ARENA if g < .36 else OLIVA), luz
def anim_diplo(p):
    g = {"r": 1, "l": -1}
    base = {h: v["r"][0][1] for h, v in mover(p, PATAS, 1, True, lambda f: {}, lambda f, q, x, z, gi: (x * .72, z + 5, gi, 1.0, 1.2, .3), 1)["huesos"].items()}
    def remos(f, a):      # patitas plegadas: apenas acompañan
        q = {}
        for j, h in enumerate(("r_arm", "l_leg", "l_arm", "r_leg")):
            for k in ("", "2", "3", "4"): q[f"{h}{k}.r"] = base[h + k]
            x, y, z = base[h]; q[f"{h}.r"] = (x, y, z + .12 * a * s(TAU * f - 1.5 * j))
        return q
    # La cola empuja y la cabeza planea: inclina apenas el búmeran para subir y bajar.
    A = nadar(p, dict(dur=1.25, a0=.03, a1=.75, exp=1.7, vueltas=.95, remo=0, vaiven=.7, mordida=(.45, .55, 2)), lambda f, a: {**remos(f, a), "head.r": (.05 * s(TAU * f), 0, .05 * s(TAU * f - .6))})
    D = 9.0; mira = saltos(((2, .16), (5, -.14), (7.4, 0)), .5) + [(D, 0)]
    def cola(f, a): return {f"b{i}.r": (0, a * (.05 + .05 * i) * s(TAU * f - .6 * i) + .03 * i, 0) for i in range(1, 7)}
    def quieto_(f):      # apoyado en el fondo
        t = f * D; m = curva(mira, t); return {"body.p": (0, .2 * s(TAU * 3 * f), 0), "head.r": (-.03 + .02 * s(TAU * 3 * f), m, m * .15), "jaw.r": (.03 + .03 * s(TAU * 3 * f), 0, 0), "lids.p": (0, -1.7 * max(0, *(1 - abs(t - e) / .13 for e in (1.5, 4.6, 8))), 0), **cola(f * 1, 1)}
    A["idle"] = mover(p, PATAS, D, True, quieto_, None, 72)
    def tapado(f):       # medio enterrado: solo se ven los ojos y el borde de la cabeza
        t = f * 6; return {**{f"{h}.r": v for h, v in base.items()}, "body.p": (0, 2.6 + .1 * s(TAU * 2 * f), 0), "head.r": (-.05, 0, 0), "lids.p": (0, -1.7 * max(0, 1 - abs(t - 3) / .13), 0), **cola(f, .25)}
    A["hide"] = ciclo(p, 6.0, 48, tapado)
    # Salta desde el fondo hacia arriba con la boca abierta.
    A["attack"] = golpe(.55, {"body.r": [(0, m0), (.12, (.12, 0, 0)), (.24, (-.5, 0, 0), SALE), (.55, m0)], "head.r": [(0, m0), (.12, (.1, 0, 0)), (.24, (-.3, 0, 0), SALE), (.34, (.15, 0, 0), ENTRA), (.55, m0)], "jaw.r": [(0, m0), (.22, (.75, 0, 0), SALE), (.33, m0, ENTRA), (.55, m0)], "b2.r": [(0, m0), (.12, (0, .3, 0)), (.24, (0, -.4, 0)), (.36, (0, .3, 0)), (.55, m0)], "b4.r": [(0, m0), (.12, (0, .4, 0)), (.24, (0, -.6, 0)), (.36, (0, .4, 0)), (.55, m0)]})
    return A | {"breathe": respirar(None, .35, 1.7)}
A_.sumar("Diplocaulus", (256, 128), .25, p, dict(base=OLIVA, osc=BARRO, panza=(214, 196, 146), claro=ARENA, acento=AMARILLO, iris=(226, 188, 70), aleta=(92, 82, 54), borde=(60, 52, 40), ojo=(0, 0, 0, 2), extra=cabezon, lisa=True, vientre=.72, semilla=6,
    dib=lambda k, z, g, r, x: "osc" if g > .58 or s(z * .7 + 2 * g) > .86 else "acento" if g < .3 and r > .5 else None, formas={"ribbon": lambda u, v: v <= .3 + .7 * u, "ribbon2": lisa(), "caudal": lambda u, v: abs(v) <= math.sqrt(max(0, 1 - u ** 2)) * .95}), anim_diplo)
FORMAS["Diplocaulus"], ANIMACIONES["Diplocaulus"] = A_.FORMAS.pop("Diplocaulus"), A_.ANIMACIONES.pop("Diplocaulus")

# ---------- Actiobates ----------
# Cuerpo corto y firme, patas de caminar en seco y una cabeza triangular casi tan ancha como larga.
forma = dict(y=14.4, W=9, H=7, LA=10, LB=10, lomo=3, cresta=1, cuello=[(9, 6, 3, -.06)], cabeza=[(-6, -3, -6, 12, 5, 7), (-5, -3.4, -5, 10, 1, 5), (-5, -2.6, -9, 10, 5, 4), (-4, -2.2, -12, 8, 4, 4), (-3.5, -1.8, -13, 7, 3, 2), (-6.6, -.4, -4, 13, 2, 5)],
    ojo=(4.6, -5, -7.4, 3), yb=1.9, boca=(8, 2, 12, 11), arriba=filas(4.4, ((-5.4, 1), (-6.8, 1), (-8.2, 1)), 0) + filas(3.4, ((-9.8, 2), (-11.2, 1)), 0) + [(x, 0, -13, 1, 1, 1) for x in (-2, -.5, 1)], abajo=filas(3, ((-10.6, 2), (-8.4, 1), (-6.6, 1)), .2, True),
    cola=[(6, 5, 5, -.12), (4, 4, 5, -.06), (3, 3, 5, .04), (2, 2, 5, .08), (1, 1, 4, .08)], brazo=(7, 6, (4, 3), (3, 4, 4, 3), 4.6, .35), pierna=(7, 7, (5, 3), (2, 3, 4, 5, 3), 4.6, .45))
partes, patas_ = armar(**forma)
K = dict(base=(146, 104, 72), osc=(76, 52, 46), panza=(234, 214, 172), claro=(184, 142, 98), acento=(214, 118, 58), iris=(246, 186, 60), pies=(104, 74, 58), papada=(226, 150, 92), parpado=(146, 104, 72), garra=(70, 52, 46), semilla=17, ojo=forma["ojo"], yb=forma["yb"], frente=-13,
    dib=lambda k, z, g, r, x: "acento" if abs(abs(x) - 2.6) < .7 and k < .3 and int(z + 40) % 4 < 2 else "osc" if g > .6 and k < .6 else None,       # dos hileras de manchas a los lados del lomo
    corona=lambda x, z, g: "osc" if g > .6 or (int(x + 40) * 2 + int(z + 40)) % 7 == 0 else "acento" if g < .32 else None,
    cabeza=lambda x, y, z, g: "osc" if 2.6 < y < 4.4 and z > -1.5 else None, pata=lambda y, g, l: "osc" if s(y * 1.3 + g * 3) > .6 else "pies" if l > .75 else None)
FORMAS["Actiobates"] = dict(tam=(256, 128), escala=.17, partes=partes, piel=piel(K), zonas={})
MOV = dict(marcha=(.15, .4, .05, .14), paso=15, alza=3.2, apoyo=.6, dura=9.0, rapidez=.16, mordida=(.4, 2.2, .1, .9), nada=True, ojos=3, come=.5,
    quieto=dict(mira=((1.2, .4), (3, 0), (4.4, -.45), (6.4, .1), (7.8, 0)), alza=((1.2, -.16), (4.4, -.05), (7.6, 0)), aire=4, papada=.9, flexiona=(5.4, 5.95), pies=(("r_arm", 2.0, 3.0, "alza"),), pestanea=(.8, 3.3, 3.6, 6.8)))
ANIMACIONES["Actiobates"] = lambda p: animar(p, patas_, 704 * .16 ** 2 / .17, MOV)
