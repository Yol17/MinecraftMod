"""Los otros animales de la cordillera: Archaeothyris en el bosque, y los peces de río Elonichthys, Rhabdoderma, Megalichthys y Gnathorhiza.

Elonichthys: Mazon Creek, 309-307 millones de años; fósiles de 4 a 6 cm. El género de verdad es europeo y un poco más nuevo: al de Illinois se lo nombra entre comillas.
Rhabdoderma elegans: Linton, Ohio, unos 310 millones; casi todos de 10 a 15 cm, con restos sueltos de hasta medio metro. Vivía en un brazo de río abandonado.
Megalichthys hibberti: Gran Bretaña, 318 a 299 millones; un cráneo de 30 cm. Escamas en rombo, duras y brillantes. El largo del animal es una estimación.
Gnathorhiza: de 5 a 50 cm. Las cuevas de barro donde esperaba la lluvia son del Pérmico: que ya lo hiciera hace 305 millones de años es una suposición.
Archaeothyris florensis: Florence, Nueva Escocia, 306 millones; medio metro. De los colores no se sabe nada.
"""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import mover
from acuaticos import cuerpo, par, lamina, paleta, ojos, boca, dientes, nadar, ciclo, respirar, hoja, remera, vela_tiburon, m0, sumar as sumar_pez, FORMAS as _F, ANIMACIONES as _A
import tetrapodos as tt

s, c = math.sin, math.cos
FORMAS, ANIMACIONES = {}, {}


def pez(n, *resto):
    sumar_pez(n, *resto); FORMAS[n] = _F.pop(n); ANIMACIONES[n] = _A.pop(n)


# ---------- Elonichthys: el pez con aletas de rayos típico de la época: ojo enorme casi en la punta, boca larga, una sola dorsal y la cola con el lóbulo de arriba más largo ----------
p = cuerpo(15, -5, (5, 9, 10), [(5, 8, 5, 0), (4, 7, 5, 0), (3, 5, 5, -.2), (2, 3, 4, -.3)])
p |= {"head": ("body", (0, 0, -4.5), m0, [(-2.5, -4, -4, 5, 8, 5), (-2, -3.2, -6, 4, 6, 3), (-1.5, -2, -7, 3, 3, 2)], "cabeza"), "eyes": ojos(2.3, -2.6, -5.6, 3), "jaw": ("head", (0, 2.2, 0), (.03, 0, 0), [(-1.5, 0, -6, 3, 1, 6), (-2, -.2, -3, 4, 2, 4)], "mandibula"),
      "d1": lamina("b1", (0, -3.8, 1), 6, 7, True, -.1), "anal": lamina("b2", (0, 3, 0), 5, 6, False, .1), "caudal": lamina("b4", (0, -.4, 2.5), 13, 10, None, .12), **paleta("fin", "body", (-2.3, 3, -3), (0, .5, -.5), 6, 4), **paleta("pelvic", "body", (-1.8, 4, 3), (0, .5, -.7), 4, 4)}
ahorquillada = lambda u, v: (v < 0 and (u - .34) * 1.05 <= -v <= .24 + 1.2 * u) or (v >= 0 and (u - .3) * 1.35 <= v <= min(.8, .24 + 1.0 * u))
pez("Elonichthys", (128, 64), .21, p, dict(base=(150, 158, 128), osc=(74, 88, 84), panza=(236, 234, 214), claro=(196, 198, 164), acento=(214, 176, 92), iris=(236, 210, 120), aleta=(196, 142, 82), borde=(132, 84, 52), ojo=(0, 0, 0, 3), escamas=2, vientre=.72, linea=(.45,),
    dib=lambda k, z, g, r, x: "osc" if k < .26 else "acento" if .3 < k < .36 else None, formas={"d1": vela_tiburon(.9), "anal": vela_tiburon(.9), "caudal": ahorquillada, "fin": remera, "pelvic": remera}),
    lambda p: nadar(p, dict(dur=.55, a0=.03, a1=.55, exp=1.6, vueltas=.6, remo=.3, pliega=.7, vaiven=.3, mordida=(.3, .7, 1.2))))


# ---------- Rhabdoderma: celacanto. Dos dorsales, la segunda carnosa como las de abajo, y la cola en tres partes con un penacho en el medio ----------
p = cuerpo(15, -5, (7, 9, 11), [(7, 9, 6, 0), (6, 8, 5, 0), (5, 6, 5, 0), (3, 4, 4, 0)])
p |= {"head": ("body", (0, 0, -5), m0, [(-3.5, -4, -4, 7, 8, 5), (-3, -3.2, -7, 6, 6, 4), (-2, -1.8, -9, 4, 4, 3)], "cabeza"), "eyes": ojos(3.2, -2.6, -6.2, 2), "jaw": ("head", (0, 2.2, -1), (.03, 0, 0), [(-2, 0, -7, 4, 2, 7), (-3, -.2, -3, 6, 2, 4)], "mandibula"),
      "d1": lamina("body", (0, -4, 0), 7, 7, True, -.15), **par("arm", "body", (-3, 2.6, -3), (0, .5, -.6), [(-4, -1, -1, 5, 2, 3)], "extra"), **paleta("fin", "*arm", (-3.6, 0, -.6), m0, 6, 6),
      **par("hip", "b1", (-2.4, 3, 0), (0, .5, -.8), [(-3, -1, -1, 4, 2, 3)], "extra"), **paleta("pelvic", "*hip", (-2.6, 0, -.5), m0, 5, 5),
      "stalk": ("b1", (0, -3.6, 3), (-.5, 0, 0), [(-1, -3, -1, 2, 4, 3)], "extra"), "d2": lamina("stalk", (0, -2.4, -.6), 6, 6, True, .1), "stalk2": ("b2", (0, 2.8, 1.5), (.5, 0, 0), [(-1, -1, -1, 2, 4, 3)], "extra"), "anal": lamina("stalk2", (0, 2.4, -.6), 6, 6, False, -.1),
      "caudal": lamina("b3", (0, 0, 2), 15, 10, None), "tuft": lamina("b4", (0, 0, 3), 5, 7, None)}
abanico = lambda u, v: abs(u - .5) <= .5 * math.sqrt(max(0, 1 - (max(0, v - .55) / .47) ** 2)) * (.55 + .45 * min(1, v * 2))
def carne(i, g, r): return ((214, 196, 150) if i["cara"] == "down" else (64, 96, 112)), (r - .5) * .14
def anim_rhab(p):
    # Las aletas carnosas reman de a pares cruzados, como si trotara en el agua; se queda suspendido, medio cabeza abajo.
    remo = lambda f, a: {**{f"{l}_{h}.r": (.3 * a * c(TAU * f + q), v * .15 * c(TAU * f + q), v * .4 * a * s(TAU * f + q)) for l, v, q0 in (("r", 1, 0), ("l", -1, math.pi)) for h, q in (("arm", q0), ("hip", q0 + math.pi))}, "stalk.r": (0, .35 * a * s(TAU * f), 0), "stalk2.r": (0, .35 * a * s(TAU * f + .5), 0), "tuft.r": (0, .3 * s(TAU * f - 1), 0)}
    A = nadar(p, dict(dur=1.0, a0=.03, a1=.42, exp=2.0, vueltas=.5, remo=.1, pliega=.4, vaiven=.4, mordida=(.4, .7, 2)), remo)
    D = 5.0; A["hide"] = ciclo(p, D, 40, lambda f: {"body.r": (.3 + .04 * s(TAU * f), .05 * s(TAU * f), 0), "body.p": (0, .5 * s(TAU * f), 0), "jaw.r": (.06 + .05 * s(TAU * 5 * f), 0, 0), "head.r": (-.1, .1 * s(TAU * f + 1), 0), **{f"b{i}.r": (0, .05 * s(TAU * f - .5 * i), 0) for i in (1, 2, 3, 4)}, **remo(f * 3, .5)})
    return A
pez("Rhabdoderma", (128, 128), .22, p, dict(base=(70, 104, 122), osc=(38, 58, 76), panza=(222, 206, 160), claro=(124, 152, 158), acento=(232, 224, 196), iris=(238, 226, 150), aleta=(56, 84, 104), borde=(32, 48, 66), ojo=(0, 0, 0, 2), escamas=2, vientre=.74, extra=carne,
    dib=lambda k, z, g, r, x: "acento" if r > .84 and .12 < k < .7 else "osc" if g < .4 else "claro" if r > .7 and k < .7 else None, formas={"d1": hoja(.55), "fin": abanico, "pelvic": abanico, "d2": abanico, "anal": abanico, "caudal": lambda u, v: abs(v) <= math.sqrt(max(0, 1 - ((u - .45) / .56) ** 2)) and abs(v) > .1 or abs(v) <= .3 and u < .5, "tuft": lambda u, v: abs(v) <= 1 - u * .7}), anim_rhab)


# ---------- Megalichthys: cilindro acorazado. Cabeza chata y ancha, ojos chicos muy adelante, dorsales corridas para atrás ----------
p = cuerpo(13, -17, (13, 12, 14), [(13, 12, 9, 0), (12, 11, 9, 0), (11, 10, 8, 0), (9, 8, 8, 0), (6, 6, 7, -.2)])
p |= {"head": ("body", (0, .4, -6.5), m0, [(-6.5, -5, -7, 13, 8, 8), (-6, -4.2, -13, 12, 6, 7), (-5, -3.2, -16, 10, 4, 4), (-5.5, -5.6, -6, 11, 1, 7)], "cabeza"), "eyes": ojos(5.9, -3, -12.4, 2), **boca(10, 3, 15, 2.4, 0, 13),
      "teeth": ("head", (0, 1.8, 0), m0, dientes(4.6, [(-14.6 + 1.7 * i, 1) for i in range(7)], 0) + dientes(3.4, ((-15.2, 2), (-10.6, 2)), 0), "diente"), "tusk": ("jaw", (0, 0, 0), m0, dientes(3.6, ((-14.2, 3), (-9, 2)), .2, True), "diente"),
      "d1": lamina("b3", (0, -4.6, 0), 8, 7, True, .1), "d2": lamina("b4", (0, -3.6, 1), 9, 8, True, .1), "anal": lamina("b4", (0, 3.6, 1), 9, 8, False, -.1), "caudal": lamina("b5", (0, 0, 3), 21, 15, None, .06),
      **par("arm", "body", (-5.6, 4.4, -3), (0, .5, -.45), [(-4, -1.5, -2, 5, 3, 5)], "extra"), **paleta("fin", "*arm", (-3.6, 0, -1.6), m0, 8, 9), **par("hip", "b2", (-4.4, 4, 3), (0, .5, -.6), [(-3, -1, -1, 4, 2, 4)], "extra"), **paleta("pelvic", "*hip", (-2.6, 0, -.6), m0, 6, 7)}
def coraza(i, g, r): return (40, 50, 48), (r - .5) * .1 + (.12 if (i["x"] + i["y"]) % 4 == 0 else 0)
rombos = lambda k, z, g, r, x: "claro" if (int(z * 1.0) + int(k * 14)) % 4 == 0 and k < .62 else "osc" if (int(z) - int(k * 14)) % 4 == 0 and k < .62 else None      # el brillo de las escamas en diagonal
pez("Megalichthys", (256, 128), .4, p, dict(base=(62, 72, 62), osc=(34, 42, 42), panza=(198, 186, 140), claro=(126, 136, 104), acento=(92, 100, 76), iris=(226, 168, 60), aleta=(50, 58, 54), borde=(30, 36, 38), ojo=(0, 0, 0, 2), nariz=((-15, -1.6),), escamas=0, lisa=False, vientre=.72, linea=(.42,), extra=coraza, dib=rombos,
    formas={"d1": hoja(.5), "d2": hoja(.55), "anal": hoja(.55), "fin": abanico, "pelvic": abanico, "caudal": lambda u, v: abs(v) <= min(1, .34 + u * 1.7) * math.sqrt(max(0, 1 - (max(0, u - .4) / .62) ** 2)) * (1 if v < 0 else .9)}),
    lambda p: nadar(p, dict(dur=1.3, a0=.05, a1=.55, exp=2.0, vueltas=.65, remo=.16, pliega=.4, vaiven=.8, rapido=.42, mordida=(.5, .95, 4))) | {"breathe": respirar(None, .4, 1.8)})


# ---------- Gnathorhiza: pez pulmonado con cuerpo de anguila, aletas como cintas finas y una sola aleta que da la vuelta a la cola ----------
p = cuerpo(18, -12, (6, 7, 9), [(6, 7, 7, 0), (6, 7, 7, 0), (5, 6, 7, 0), (4, 5, 7, 0), (3, 4, 6, 0), (2, 3, 5, 0)])
p |= {"head": ("body", (0, 0, -4), m0, [(-3, -3, -5, 6, 6, 6), (-2.5, -2, -8, 5, 4, 4), (-2, -1.2, -9, 4, 3, 2)], "cabeza"), "eyes": ojos(2.6, -1.8, -6.2, 2), "jaw": ("head", (0, 1.6, -1), (.02, 0, 0), [(-2, 0, -7, 4, 1, 7), (-2.5, -.2, -3, 5, 2, 4)], "mandibula"),
      "tooth": ("head", (0, 1.4, 0), m0, [(-1.5, 0, -8, 1, 1, 3), (.5, 0, -8, 1, 1, 3)], "diente"), **paleta("fin", "body", (-2.8, 2, -3), (0, .9, -.4), 7, 3), **paleta("pelvic", "b3", (-1.8, 2.4, 2), (0, .9, -.4), 6, 3)}
for i, (h, y, l, a) in enumerate((("b2", 3.2, 7, 3), ("b3", 2.7, 7, 4), ("b4", 2.2, 7, 5), ("b5", 1.7, 6, 5))): p[f"cinta{i}"] = lamina(h, (0, -y, 0), a, l)
for i, (h, y, l, a) in enumerate((("b4", 2.2, 7, 3), ("b5", 1.7, 6, 4))): p[f"baja{i}"] = lamina(h, (0, y, 0), a, l, False)
p["caudal"] = lamina("b6", (0, 0, 0), 11, 12, None)
def anim_gnat(p):
    A = nadar(p, dict(dur=1.2, a0=.08, a1=.6, exp=1.0, vueltas=1.0, remo=.35, pliega=.8, mordida=(.4, .6, 1.5))) | {"breathe": respirar(None, .6, 1.6)}
    # Metido en el barro, doblado en U y con el hocico para arriba: asoma nada más que la punta.
    def barro(f):
        r = {"body.p": (0, 12.5 + .3 * s(TAU * f), 9), "body.r": (-1.35, 0, 0), "head.r": (.12 + .03 * s(TAU * f), 0, 0), "jaw.r": (.04 + .06 * max(0, s(TAU * f)), 0, 0)}
        for i, a in enumerate((.1, .5, .8, .8, .5, .2)): r[f"b{i + 1}.r"] = (a, 0, 0)
        return r
    A["hide"] = ciclo(p, 4.0, 24, barro); return A
borde_cinta = lambda i: (lambda u, v: v <= (min(1, .2 + u * 1.2) if i == 0 else 1) * (.9 + .1 * s(u * 8 + i)))
pez("Gnathorhiza", (128, 128), .25, p, dict(base=(124, 98, 66), osc=(74, 58, 44), panza=(222, 194, 142), claro=(160, 130, 88), acento=(56, 46, 40), iris=(212, 180, 96), aleta=(150, 104, 66), borde=(96, 62, 44), ojo=(0, 0, 0, 2), escamas=0, vientre=.7,
    dib=lambda k, z, g, r, x: "acento" if g > .62 and k < .66 else "osc" if g < .36 and k < .5 else None, formas={**{f"cinta{i}": borde_cinta(i) for i in range(4)}, "baja0": borde_cinta(0), "baja1": borde_cinta(1), "caudal": lambda u, v: abs(v) <= max(0, 1 - u) ** .6 * .96, "fin": lambda u, v: abs(u - .5) <= .5 * (1 - .75 * v), "pelvic": lambda u, v: abs(u - .5) <= .5 * (1 - .75 * v)}), anim_gnat)


# ---------- Archaeothyris: el sinápsido más antiguo del que no hay dudas. Hocico alto y angosto, como un Ophiacodon chico y más liviano ----------
MARCHA, ESCALA = .17, .25
forma = dict(y=13.6, W=6, H=8, LA=11, LB=12, lomo=2, cuello=[(5, 6, 3, -.24), (4, 5, 3, -.08)], cabeza=[(-2.5, -3.6, -5, 5, 6, 6), (-2, -3.2, -9, 4, 5, 5), (-1.5, -2.6, -12, 3, 4, 4), (-3, -.8, -4, 6, 3, 4)],
    ojo=(2.4, -2, -5, 2), yb=2, boca=(3, 1, 11), arriba=tt.filas(1.6, ((-4.6, 1), (-5.9, 1), (-7.2, 2), (-8.4, 1)), 0) + tt.filas(1.1, ((-9.8, 1), (-11, 1)), -.1), abajo=tt.filas(1, ((-5.4, 1), (-7, 1), (-8.8, 1), (-10.4, 1)), .3, True),
    cola=[(5, 5, 7, -.13), (4, 4, 7, -.07), (3, 3, 7, .02), (2, 3, 7, .05), (1, 2, 7, .06), (1, 1, 5, .04)], brazo=(7, 7, (3, 2), (2, 3, 4, 4, 2), 4, .3), pierna=(7, 8, (4, 2), (2, 3, 4, 5, 3), 4, .38))
K = dict(base=(120, 82, 58), osc=(58, 40, 40), panza=(234, 212, 164), claro=(168, 122, 82), acento=(92, 140, 128), iris=(240, 178, 60), pies=(74, 50, 44), papada=(218, 132, 78), semilla=14,
    dib=lambda k, z, g, r, x: "acento" if .2 < k < .27 else "osc" if s(z * .8) > .35 and k < .58 else None, cabeza=lambda x, y, z, g: "osc" if abs(y - .8) < .7 and z > -5 else "acento" if 1.8 < y < 2.5 and z > -2 else None)
M = dict(marcha=(.17, .42, .045, .18), paso=16, alza=3.2, apoyo=.56, dura=8.0, rapidez=.15, mordida=(.38, 2.4, .2, .9), latigo=(4.8,),
    quieto=dict(mira=((.9, .5), (2, -.1), (3, -.5), (4.4, 0), (6.2, .35), (7.2, 0)), alza=((.8, -.3), (3, -.1), (4.6, .1), (6.4, 0)), ladea=((2, .22), (3, 0)), olfatea=((4.6, 6.0),), pies=(("l_arm", 1.0, 2.6, "alza"),), aire=5, papada=.5, pestanea=(.8, 2.9, 4.4, 6.9)))
partes, PATAS = tt.armar(**forma); K |= dict(ojo=forma["ojo"], yb=forma["yb"], frente=min(b[2] for b in forma["cabeza"]))
FORMAS["Archaeothyris"] = dict(tam=(128, 128), escala=ESCALA, partes=partes, piel=tt.piel(K), zonas={})


def anim_archaeo(p):
    A = tt.animar(p, PATAS, 704 * MARCHA ** 2 / ESCALA, M); cola = [f"b{i}" for i in range(2, 8)]; BAJA = 5.4
    pies = lambda k: lambda f, q, x, z, g: (x * (1 + .1 * k), z, g)
    def echado(f, k=1.):
        a = s(TAU * 2 * f); return {"body.p": (0, (BAJA - .2 * a) * k, 0), "b1.p": (0, 0, 0), "f1.r": (.12 * k, .1 * k, 0), "f2.r": (.1 * k, .22 * k, 0), "head.r": (.1 * k, .25 * k, .05 * k), "jaw.r": (.02, 0, 0), "throat.p": (0, .3 * max(0, a), 0), **{f"{h}.r": (.05 * k if i < 3 else 0, .3 * k * min(1, .4 + i * .2), 0) for i, h in enumerate(cola)}}
    A["sleep"] = mover(p, PATAS, 5.0, True, echado, pies(1), n=30)
    suave = lambda f: f * f * (3 - 2 * f)
    A["lie"] = mover(p, PATAS, 1.3, False, lambda f: echado(0, suave(f)), lambda f, q, x, z, g: (x * (1 + .1 * suave(f)), z, g), n=16)
    A["sleep"]["huesos"]["lids"] = {"p": [(0, (0, 2, 0), RECTO), (5.0, (0, 2, 0), RECTO)]}; A["lie"]["huesos"]["lids"] = {"p": [(0, m0, SUAVE), (.9, m0, SUAVE), (1.3, (0, 2, 0), SUAVE)]}
    # Sentado: la cadera al suelo y el pecho en alto, mirando.
    mira = tt.saltos(((1, .4), (2.4, -.35), (4, .15), (5, 0)), .16) + [(6.0, 0)]
    def sit(f):
        m = tt.curva(mira, f * 6); a = s(TAU * 3 * f); return {"body.p": (0, 3.2 - .15 * a, 0), "body.r": (-.14, 0, 0), "b1.r": (.05, 0, 0), "b2.r": (.12, .1, 0), "f1.r": (0, m * .4, 0), "f2.r": (0, m * .3, 0), "head.r": (.12, m * .4, 0), "throat.p": (0, .4 * max(0, a), 0), **{f"{h}.r": (.02, .12 + .03 * s(TAU * f - .5 * i), 0) for i, h in enumerate(cola[1:])}}
    A["sit"] = mover(p, PATAS, 6.0, True, sit, pies(.5), n=60)
    A["death"] = golpe(.9, {"body.p": [(0, m0), (.2, (0, -1, 0)), (.55, (0, 5, 0), ENTRA), (.7, (0, 4.4, 0)), (.9, (0, 5, 0))], "body.r": [(0, m0), (.2, (-.15, .1, .1)), (.55, (0, .1, 1.45), ENTRA), (.9, (0, .1, 1.5))], "head.r": [(0, m0), (.3, (-.4, 0, 0)), (.9, (.25, .2, 0))], "jaw.r": [(0, m0), (.3, (.5, 0, 0)), (.9, (.25, 0, 0))],
        **{f"{q}.r": [(0, m0), (.5, (.3 * (1 if "arm" in q else -1), 0, .9 if q[0] == "l" else .5)), (.9, (.2 * (1 if "arm" in q else -1), 0, 1.1 if q[0] == "l" else .6))] for q in ("r_arm", "l_arm", "r_leg", "l_leg")}, "b3.r": [(0, m0), (.6, (0, .3, 0)), (.9, (0, .2, 0))]})
    return A
ANIMACIONES["Archaeothyris"] = anim_archaeo
