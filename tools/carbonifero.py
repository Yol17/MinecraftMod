"""Los animales del Carbonífero: forma, colores y animaciones. generar_criaturas.py los exporta para GeckoLib.

Todos comparten nombres de huesos: "body" es el centro; "f1, f2..." y "head" van hacia adelante; "b1, b2..." hacia atrás.
El juego dobla esas cadenas solas al girar, así un animal largo acompaña la curva.
"""
import math, random
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from PIL import Image

s = math.sin
sig = lambda v: 1 if v > 0 else -1


def espejo(partes):
    """Duplica del otro lado (+x) lo que empieza con r_, que va del lado -x."""
    r = {}
    for n, (padre, piv, rot, cajas, z) in partes.items():
        rot = rot if isinstance(rot, tuple) else (rot, 0, 0)
        i = lambda t: "l_" + t[2:] if t.startswith("r_") else t
        r[n] = (padre, piv, rot, cajas, z)
        r[i(n)] = (i(padre), (-piv[0], *piv[1:]), (rot[0], -rot[1], -rot[2]), [(-c[0] - c[3], *c[1:]) for c in cajas], z)
    return r


def pata(n, x, z, L, H, t=2, pie=(2, 2), baja=.35, abre=.0, padre="body", py=0, zona="pata", giro=0):
    """Pata de reptil, abierta hacia el costado. py: altura del pivote del padre, para apoyar justo en el suelo."""
    y = 24 - H - L * s(baja) - py
    w, d = pie
    return espejo({f"r_{n}": (padre, (-x, y, z), (0, giro, -baja), [(-L, -t / 2, -t / 2, L, t, t)], zona),
                   f"r_{n}2": (f"r_{n}", (-L + t / 2, 0, 0), (0, 0, baja + abre), [(-t / 2, -t / 2, -t / 2, t, H, t), (-w / 2, H - t / 2, -d, w, 1, d + 1)], zona)})


def pata_arana(n, x, z, L, H, giro, py, sube=.6, abre=.35, t=1, zona="pata"):
    """Pata de arácnido: sube hasta la rodilla y baja abierta."""
    y = 24 - py + L * s(sube) - H * math.cos(abre)
    return espejo({f"r_{n}": ("body", (-x, y, z), (0, giro, sube), [(-L, -t / 2, -t / 2, L, t, t)], zona),
                   f"r_{n}2": (f"r_{n}", (-L + t / 2, 0, 0), (0, 0, abre - sube), [(-t / 2, 0, -t / 2, t, H, t)], zona)})


def cadena(letra, desde, datos, paso, zona, extra=None):
    """Tramos hacia atrás (b) o hacia adelante (f): (ancho, alto, caída del centro)."""
    r = {}; padre = "body"; z = desde; sg = 1 if letra == "b" else -1
    for i, (w, h, dy, rx) in enumerate(datos):
        n = f"{letra}{i + 1}"
        r[n] = (padre, (0, dy, z), rx, [(-w / 2, -h / 2, 0 if sg > 0 else -paso - 1, w, h, paso + 1)] + (extra(i, w, h) if extra else []), zona)
        padre, z = n, sg * paso
    return r


# ---------- formas ----------
def arthropleura():
    # Cada anillo: la placa del medio, más alta, y dos lóbulos a los costados.
    anillo = lambda k, largo: [(-3 * k - 0, -3, -1, 6 * k, 4, largo + 1)]
    def tramo(w, borde=1):
        m = 6 if w >= 14 else 4; l = (w - m) // 2
        return [(-m / 2, -3, -.5, m, 5, 6), (-w / 2, -2, 0, l, 3, 5), (m / 2, -2, 0, l, 3, 5)]
    p = {"body": ("root", (0, 19, -2.5), 0, tramo(14), "placa")}
    y = lambda cajas: [(a, b, -c - f, d, e, f) for a, b, c, d, e, f in cajas]
    padre = "body"
    for i, w in enumerate((14, 14, 12, 12)):
        p[f"f{i + 1}"] = (padre, (0, 0, 0 if i == 0 else -5), 0, y(tramo(w)), "placa"); padre = f"f{i + 1}"
    p["head"] = (padre, (0, .5, -5), .12, [(-4, -2, -4, 8, 4, 5), (-2, -.5, -5, 4, 2, 2)], "cabeza")
    p["eyes"] = ("head", (0, 0, 0), 0, [(-4.5, -1.5, -3.5, 1, 1, 1), (3.5, -1.5, -3.5, 1, 1, 1)], "ojo")
    p |= espejo({"r_antenna": ("head", (-2.5, -1, -4), (0, .45, .1), [(-.5, -.5, -8, 1, 1, 8)], "pata")})
    padre = "body"
    for i, w in enumerate((14, 14, 14, 12, 10, 8)):
        p[f"b{i + 1}"] = (padre, (0, 0, 5), 0, tramo(w), "placa"); padre = f"b{i + 1}"
    p["cola"] = (padre, (0, 0, 5), 0, [(-2, -2, 0, 4, 3, 3)], "placa")
    anchos = {"body": 14, "f1": 14, "f2": 14, "f3": 12, "f4": 12, "b1": 14, "b2": 14, "b3": 14, "b4": 12, "b5": 10, "b6": 8}
    for n, w in anchos.items():
        z = -2.5 if n[0] == "f" else 2.5
        p |= espejo({f"r_leg_{n}": (n, (-w / 2 + 2, 1, z), (0, 0, -.55), [(-6, -.5, -1, 6, 1, 1), (-6, -.5, 1, 6, 1, 1)], "pata")})
    return p


def lagarto(cuerpo, cuello, cabeza, cola, patas, alto, extra=None):
    w, h, d = cuerpo
    p = {"body": ("root", (0, alto, 0), 0, [(-w / 2, -h / 2, -d / 2, w, h, d)], "cuerpo")}
    p |= {"f1": ("body", (0, cuello[3], -d / 2 + 1), cuello[4], [(-cuello[0] / 2, -cuello[1] / 2, -cuello[2], *cuello[:3])], "cuerpo")}
    p["head"] = ("f1", (0, 0, -cuello[2] + .5), -cuello[4], cabeza, "cabeza")
    p |= cadena("b", d / 2 - .5, cola[1], cola[0], "cuerpo")
    for q in patas: p |= pata(*q[0], **{"py": alto, **q[1]})
    return p | (extra or {})


def ojos(x, y, z, t=1, saca=.4): return ("head", (0, 0, 0), 0, [(-x - saca, y, z, t, t, t), (x + saca - t, y, z, t, t, t)], "ojo")


def mandibula(w, h, d, y, z=0, rx=.0): return ("head", (0, y, z), rx, [(-w / 2, 0, -d, w, h, d)], "panza")


def aranas(abdomen, patas, extra):
    p = {"body": ("root", (0, 19, 0), 0, [(-3, -1.5, -4, 6, 3, 7)], "cuerpo"),
         "head": ("body", (0, 0, -3.5), 0, [(-2, -1.5, -2, 4, 3, 2)], "cabeza"),
         "b1": ("body", (0, -.5, 2.5), .06, abdomen, "placa"),
         "eyes": ("head", (0, 0, 0), 0, [(-1.5, -2, -1.5, 1, 1, 1), (.5, -2, -1.5, 1, 1, 1)], "ojo"),
         **espejo({"r_fang": ("head", (-1, 1, -1.5), .1, [(-.5, 0, -1, 1, 3, 1)], "pata"),
                   "r_palp": ("head", (-2, .5, -1), (-.5, .25, 0), [(-.5, 0, -1, 1, 4, 1)], "pata")}), **extra}
    for i, (z, L, H, g) in enumerate(patas): p |= pata_arana(f"leg{i + 1}", 2.5, z, L, H, g, 19)
    return p


def aleta(padre, piv, rot, *cajas): return (padre, piv, rot, list(cajas), "aleta")


FORMAS = {
"Arthropleura": dict(tam=(128, 128), escala=.8, partes=arthropleura(), zonas={
    "placa": dict(c=(116, 58, 34), panza=(196, 150, 92), borde=.6, banda=(6, 1, (58, 28, 20)), motas=(.05, (170, 96, 50))),
    "cabeza": dict(c=(86, 42, 28), panza=(150, 104, 66), borde=.75), "pata": dict(c=(206, 150, 74), motas=(.12, (150, 92, 42))), "ojo": dict(c=(16, 14, 14))}),
"Melanedaphodon": dict(tam=(128, 64), escala=1.0, partes=lagarto((8, 8, 14), (5, 5, 4, -1, -.05), [(-2.5, -2.5, -4, 5, 4, 5), (-2, -1.5, -6, 4, 3, 2)],
      (6, [(5, 5, -1, -.12), (4, 4, 0, -.1), (2, 2, 0, .1), (1, 1, 0, .1)]),
      [(("arm", 3.5, -4.5, 3, 5), dict(pie=(3, 3), baja=.3)), (("leg", 3.5, 4.5, 3, 5), dict(pie=(3, 3), baja=.3))], 16.5,
      {"jaw": mandibula(4, 2, 5, 1.5, -.5), "eyes": ojos(2.5, -1.5, -3), "tusks": ("head", (0, 1, 0), 0, [(-1.5, 0, -6.2, 1, 1, 1), (.5, 0, -6.2, 1, 1, 1)], "diente"),
       "ridge": ("body", (0, -4, 0), 0, [(-.5, -1, -6, 1, 1, 12)], "cresta")}), zonas={
    "cuerpo": dict(c=(108, 92, 58), panza=(198, 172, 118), banda=(6, 2, (74, 60, 38)), motas=(.08, (134, 118, 74))), "cabeza": dict(c=(100, 82, 50), panza=(200, 174, 120)),
    "pata": dict(c=(92, 78, 50), motas=(.08, (118, 102, 66))), "cresta": dict(c=(70, 52, 34)), "ojo": dict(c=(20, 16, 12)), "diente": dict(c=(236, 228, 204)), "panza": dict(c=(196, 168, 116))}),
"Carbonodraco": dict(tam=(64, 64), escala=0.6, partes=lagarto((7, 5, 12), (5, 4, 3, -.5, 0), [(-3, -2.5, -5, 6, 4, 6), (-2, -1.5, -7, 4, 3, 2)],
      (6, [(5, 4, 0, -.08), (3, 3, 0, -.03), (2, 2, 0, .06), (1, 1, 0, .06)]),
      [(("arm", 3, -4, 4, 4), dict(pie=(3, 3))), (("leg", 3, 4, 4, 4), dict(pie=(3, 3)))], 18.5,
      {"jaw": mandibula(4, 1, 6, 1.5), "eyes": ojos(3, -2, -3.5), "fangs": ("head", (0, 1.4, 0), 0, [(-2, 0, -6.8, 1, 2, 1), (1, 0, -6.8, 1, 2, 1)], "diente")}), zonas={
    "cuerpo": dict(c=(74, 88, 60), panza=(206, 192, 132), banda=(4, 1, (190, 146, 52)), motas=(.1, (54, 66, 46))), "cabeza": dict(c=(66, 78, 54), panza=(210, 196, 136), motas=(.1, (190, 146, 52))),
    "pata": dict(c=(66, 80, 54), motas=(.12, (190, 146, 52))), "ojo": dict(c=(226, 120, 30)), "diente": dict(c=(244, 238, 216)), "panza": dict(c=(206, 192, 132))}),
"Anthracodromeus": dict(tam=(64, 64), escala=0.52, partes=lagarto((5, 4, 12), (3, 3, 3, -.5, -.15), [(-2, -2, -4, 4, 3, 4), (-1.5, -1, -6, 3, 2, 2)],
      (6, [(3, 3, 0, -.05), (2, 2, 0, 0), (2, 2, 0, .04), (1, 1, 0, .04), (1, 1, 0, .04)]),
      [(("arm", 2, -4.5, 4, 3), dict(pie=(4, 4), t=1)), (("leg", 2, 4.5, 4, 3), dict(pie=(4, 4), t=1))], 19.5,
      {"jaw": mandibula(3, 1, 5, 1), "eyes": ojos(2, -1.5, -3)}), zonas={
    "cuerpo": dict(c=(122, 108, 78), panza=(214, 206, 168), banda=(4, 2, (76, 66, 48)), motas=(.14, (150, 138, 104))), "cabeza": dict(c=(116, 102, 72), panza=(214, 206, 168)),
    "pata": dict(c=(112, 98, 70), motas=(.14, (76, 66, 48))), "ojo": dict(c=(24, 18, 14)), "panza": dict(c=(214, 206, 168))}),
"Amphibamus": dict(tam=(64, 64), escala=0.52, partes=lagarto((6, 4, 9), (6, 3, 2, 0, 0), [(-4, -2, -5, 8, 3, 6), (-3, -1.5, -7, 6, 2, 2)],
      (4, [(3, 3, 0, -.05), (2, 2, 0, 0), (1, 1, 0, 0)]),
      [(("arm", 2.5, -3, 3, 2), dict(pie=(3, 2))), (("leg", 2.5, 3.5, 4, 2), dict(pie=(3, 3)))], 20.5,
      {"jaw": mandibula(6, 1, 7, 1), "eyes": ojos(3.4, -3, -4, 2, 0)}), zonas={
    "cuerpo": dict(c=(86, 112, 62), panza=(226, 214, 158), motas=(.22, (46, 60, 40)), brillo=.12), "cabeza": dict(c=(92, 120, 66), panza=(226, 214, 158), motas=(.18, (46, 60, 40)), brillo=.12),
    "pata": dict(c=(86, 110, 62), banda=(3, 1, (46, 60, 40))), "ojo": dict(c=(214, 150, 40), pupila=(20, 16, 12)), "panza": dict(c=(226, 214, 158))}),
"Phlegethontia": dict(tam=(64, 64), escala=0.5, partes={
      "body": ("root", (0, 22, 0), 0, [(-2, -2, -3, 4, 4, 6)], "cuerpo"),
      **cadena("f", -3, [(4, 4, 0, 0), (3, 3, .5, 0), (3, 3, 0, 0)], 5, "cuerpo"),
      "head": ("f3", (0, 0, -5.5), 0, [(-2, -1.5, -4, 4, 3, 4), (-1, -.5, -6, 2, 2, 2)], "cabeza"), "eyes": ojos(2, -1, -3), "jaw": mandibula(2, 1, 5, 1),
      **cadena("b", 3, [(4, 4, 0, 0), (4, 4, 0, 0), (3, 3, .5, 0), (3, 3, 0, 0), (2, 2, .5, 0), (2, 2, 0, 0), (1, 1, .5, 0)], 5, "cuerpo")}, zonas={
    "cuerpo": dict(c=(54, 50, 58), panza=(196, 118, 72), banda=(5, 1, (212, 172, 74)), brillo=.1), "cabeza": dict(c=(46, 42, 50), panza=(196, 118, 72)), "ojo": dict(c=(230, 200, 90)), "panza": dict(c=(196, 118, 72))}),
"Mazothairos": dict(tam=(128, 64), escala=0.44, partes={
      "body": ("root", (0, 18, 0), 0, [(-2.5, -2.5, -5, 5, 5, 10)], "cuerpo"),
      "head": ("body", (0, 0, -5), .1, [(-2, -2, -3, 4, 4, 3)], "cabeza"), "eyes": ("head", (0, 0, 0), 0, [(-3, -1.5, -2.5, 2, 2, 2), (1, -1.5, -2.5, 2, 2, 2)], "ojo"),
      "beak": ("head", (0, 1.5, -2), .5, [(-.5, 0, -1, 1, 6, 1)], "pata"),
      **cadena("b", 4.5, [(4, 4, 0, -.04), (4, 4, 0, -.03), (3, 3, 0, -.02), (2, 2, 0, 0)], 5, "cuerpo"),
      **espejo({"r_wing": ("body", (-2.5, -2, -2.5), (0, .08, .1), [(-22, -.5, -3, 22, 1, 7), (-18, -.4, 4, 15, 1, 2)], "ala"),
                "r_hind": ("body", (-2.5, -2, 3), (0, -.12, .06), [(-19, -.5, -2, 19, 1, 8), (-15, -.4, 6, 12, 1, 2)], "ala"),
                "r_lobe": ("body", (-2, -2, -4.5), (0, .5, .15), [(-5, -.5, -2, 5, 1, 4)], "ala"),
                "r_thread": ("b4", (-.5, 0, 5), (0, -.12, 0), [(-.5, -.5, 0, 1, 1, 14)], "pata"),
                **{f"r_leg{i}": ("body", (-1.5, 2, z), (0, g, -.6), [(-6, 0, -.5, 6, 1, 1)], "pata") for i, z, g in ((1, -3.5, -.5), (2, 0, 0), (3, 3, .5))}})}, zonas={
    "cuerpo": dict(c=(142, 88, 40), panza=(190, 140, 78), banda=(4, 1, (70, 42, 26)), borde=.85), "cabeza": dict(c=(96, 58, 32)), "ojo": dict(c=(150, 40, 30), brillo=.3), "pata": dict(c=(74, 48, 30)),
    "ala": dict(c=(214, 184, 126), ala=((112, 68, 40), (238, 216, 164)))}),
"Arthrolycosa": dict(tam=(64, 64), escala=0.44, partes=aranas([(-4, -3.5, 0, 8, 6, 9), (-3, -4.2, 1, 6, 1, 7), (-2.5, -2.5, 9, 5, 4, 1)],
      [(-2.5, 7, 9, -.75), (-1, 6, 8, -.25), (.5, 6, 8, .25), (1.8, 8, 10, .75)], {}), zonas={
    "cuerpo": dict(c=(92, 70, 50), panza=(130, 104, 74), borde=.8, motas=(.15, (62, 46, 34))), "cabeza": dict(c=(74, 56, 40)), "placa": dict(c=(106, 82, 58), panza=(140, 114, 84), banda=(3, 1, (58, 42, 32)), motas=(.1, (150, 122, 88))),
    "pata": dict(c=(86, 64, 46), banda=(4, 1, (150, 118, 80))), "ojo": dict(c=(12, 10, 12))}),
"Eophrynus": dict(tam=(64, 64), escala=0.38, partes=aranas([(-5, -3, 0, 10, 5, 10), (-3, -4, 1, 6, 1, 8)],
      [(-2.5, 5, 6, -.8), (-1, 5, 6, -.28), (.5, 5, 6, .28), (1.8, 6, 7, .8)],
      {"spikes": ("b1", (0, 0, 9), 0, [(-5, -1, 0, 1, 2, 4), (-2, -1, 0, 1, 2, 3), (1, -1, 0, 1, 2, 3), (4, -1, 0, 1, 2, 4)], "pua"),
       "bumps": ("b1", (0, -4, 0), 0, [(x, -1, z, 1, 1, 1) for x in (-2.5, 1.5) for z in (2, 4.5, 7)], "pua")}), zonas={
    "cuerpo": dict(c=(70, 62, 60), panza=(110, 96, 86), borde=.75), "cabeza": dict(c=(58, 50, 50)), "placa": dict(c=(82, 72, 68), panza=(116, 100, 90), banda=(3, 1, (40, 34, 36)), motas=(.14, (128, 108, 92))),
    "pua": dict(c=(150, 126, 100)), "pata": dict(c=(66, 56, 54), banda=(3, 1, (112, 92, 78))), "ojo": dict(c=(10, 10, 12))}),
"Orthacanthus": dict(tam=(128, 128), escala=1.0, partes={
      "body": ("root", (0, 16, -4), 0, [(-4, -4, -6, 8, 8, 11)], "cuerpo"),
      "head": ("body", (0, .5, -5.5), 0, [(-4, -3.5, -5, 8, 5, 6), (-3, -2.5, -8, 6, 4, 3)], "cabeza"), "eyes": ojos(4, -2.5, -4),
      "jaw": ("head", (0, 1.5, 0), .05, [(-3, 0, -7, 6, 2, 7)], "panza"), "teeth": ("head", (0, 1.2, 0), 0, [(-2.5, 0, -7.7, 5, 1, 5)], "diente"),
      "spine": ("head", (0, -3.5, 0), .38, [(-.5, -.5, 0, 1, 1, 10)], "diente"),
      **cadena("b", 4.5, [(7, 7, 0, 0), (5, 6, 0, 0), (3, 5, 0, 0), (2, 4, 0, 0), (1, 3, 0, 0)], 7, "cuerpo"),
      **{f"d{i}": aleta(q, (0, y, z), 0, (-.5, -h, 0, 1, h, l)) for i, q, y, z, h, l in ((0, "body", -3.8, -1, 3, 6), (1, "b1", -3.3, 0, 4, 7), (2, "b2", -2.8, 0, 4, 7), (3, "b3", -2.3, 0, 4, 7), (4, "b4", -1.8, 0, 3, 7))},
      "caudal": aleta("b5", (0, 0, 0), 0, (-.5, -4, 1, 1, 8, 8), (-.5, -2, 9, 1, 4, 3)), "anal": aleta("b2", (0, 2.5, 2), .3, (-.5, 0, 0, 1, 4, 3)),
      **espejo({"r_fin": ("body", (-3.5, 3, -3), (0, .35, -.35), [(-7, -.5, -1, 7, 1, 4)], "aleta"), "r_pelvic": ("b1", (-2.5, 3, 4), (0, .4, -.5), [(-4, -.5, -1, 4, 1, 3)], "aleta")})}, zonas={
    "cuerpo": dict(c=(82, 78, 58), panza=(196, 184, 146), motas=(.12, (54, 52, 40)), brillo=.08), "cabeza": dict(c=(76, 72, 54), panza=(196, 184, 146), motas=(.1, (54, 52, 40))),
    "aleta": dict(c=(66, 62, 46), rayas=.78), "diente": dict(c=(232, 224, 198)), "ojo": dict(c=(206, 176, 60)), "panza": dict(c=(196, 184, 146))}),
"Pholiderpeton": dict(tam=(256, 128), escala=.72, partes=lagarto((10, 8, 22), (9, 7, 5, 0, 0), [(-5, -3, -7, 10, 5, 8), (-4, -2, -13, 8, 4, 6)],
      (9, [(9, 8, 0, 0), (7, 8, 0, 0), (5, 8, 0, 0), (4, 7, 0, 0), (2, 6, 0, 0), (1, 4, 0, 0)]),
      [(("arm", 4.5, -8, 4, 3), dict(pie=(4, 4))), (("leg", 4.5, 8, 4, 3), dict(pie=(4, 4)))], 18.5,
      {"jaw": mandibula(8, 2, 12, 2), "eyes": ojos(4, -4.2, -6, 2, 0), "teeth": ("head", (0, 1.6, 0), 0, [(-3.5, 0, -12.6, 7, 1, 11)], "diente"),
       "fin1": aleta("b2", (0, -3.7, 0), 0, (-.5, -2, 0, 1, 2, 9)), "fin2": aleta("b3", (0, -3.7, 0), 0, (-.5, -3, 0, 1, 3, 9)), "fin3": aleta("b4", (0, -3.2, 0), 0, (-.5, -3, 0, 1, 3, 9)),
       "fin4": aleta("b5", (0, -2.7, 0), 0, (-.5, -3, 0, 1, 3, 9)), "fin5": aleta("b4", (0, 3.2, 0), 0, (-.5, 0, 0, 1, 2, 9)), "fin6": aleta("b5", (0, 2.7, 0), 0, (-.5, 0, 0, 1, 2, 9))}), zonas={
    "cuerpo": dict(c=(62, 70, 46), panza=(176, 158, 104), banda=(9, 2, (42, 48, 34)), motas=(.14, (92, 98, 58)), brillo=.1), "cabeza": dict(c=(56, 62, 42), panza=(176, 158, 104), motas=(.16, (92, 98, 58)), brillo=.1),
    "pata": dict(c=(60, 66, 44), motas=(.14, (92, 98, 58))), "aleta": dict(c=(48, 54, 38), rayas=.8), "ojo": dict(c=(222, 168, 40), pupila=(16, 14, 10)), "diente": dict(c=(236, 228, 200)), "panza": dict(c=(172, 152, 100))}),
"Strepsodus": dict(tam=(256, 128), escala=.95, partes={
      "body": ("root", (0, 15, -4), 0, [(-5, -5.5, -8, 10, 11, 16)], "cuerpo"),
      "head": ("body", (0, 0, -7.5), 0, [(-4.5, -4.5, -8, 9, 7, 9), (-3.5, -3, -12, 7, 5, 4)], "cabeza"), "eyes": ojos(4.5, -2.5, -8, 1),
      "jaw": ("head", (0, 2, 0), .06, [(-3.5, 0, -11.5, 7, 3, 12)], "panza"),
      "teeth": ("head", (0, 1.6, 0), 0, [(-3, 0, -11.8, 6, 1, 9)], "diente"), "fangs": ("head", (0, 1.6, 0), 0, [(-3.2, 0, -11.9, 1, 3, 1), (2.2, 0, -11.9, 1, 3, 1), (-3.3, 0, -7, 1, 2, 1), (2.3, 0, -7, 1, 2, 1)], "diente"),
      **cadena("b", 7.5, [(9, 10, 0, 0), (7, 8, 0, 0), (5, 6, 0, 0), (3, 5, 0, 0)], 8, "cuerpo"),
      "d1": aleta("b2", (0, -3.5, 1), .5, (-.5, -7, 0, 1, 7, 4)), "d2": aleta("b3", (0, -2.5, 1), .5, (-.5, -7, 0, 1, 7, 5)), "anal": aleta("b3", (0, 2.5, 1), -.5, (-.5, 0, 0, 1, 7, 5)),
      "caudal": aleta("b4", (0, 0, 5), 0, (-.5, -7, 0, 1, 14, 4), (-.5, -5, 4, 1, 10, 3), (-.5, -2, 7, 1, 4, 3)),
      **espejo({"r_fin": ("body", (-4.5, 3.5, -4), (0, .5, -.4), [(-4, -1, -2, 4, 2, 4), (-12, -.5, -3, 8, 1, 7)], "aleta"), "r_pelvic": ("b1", (-3.5, 4, 5), (0, .5, -.5), [(-5, -.5, -1, 5, 1, 4)], "aleta")})}, zonas={
    "cuerpo": dict(c=(96, 78, 52), panza=(188, 168, 122), escamas=.74, motas=(.08, (126, 104, 66)), brillo=.1), "cabeza": dict(c=(78, 64, 46), panza=(180, 160, 116), motas=(.14, (54, 44, 34))),
    "aleta": dict(c=(72, 58, 42), rayas=.78), "ojo": dict(c=(196, 60, 34)), "diente": dict(c=(240, 232, 206)), "panza": dict(c=(184, 162, 116))}),
"Hibbertopterus": dict(tam=(256, 128), escala=.8, partes={
      "body": ("root", (0, 16, -4), 0, [(-11, -3, -8, 22, 5, 14), (-8, -4.5, -6, 16, 2, 11), (-9, -2.5, -11, 18, 4, 3)], "placa"),
      "head": ("body", (0, 0, -6), 0, [(-5, -5.2, -3, 10, 2, 5)], "placa"), "eyes": ("head", (0, 0, 0), 0, [(-4.4, -5.8, -2, 2, 2, 3), (2.4, -5.8, -2, 2, 2, 3)], "ojo"),
      **cadena("b", 5.5, [(20, 5, -.5, 0), (18, 5, 0, .02), (15, 4, .5, .03), (12, 4, 0, .03), (9, 4, 0, .02), (6, 3, .5, 0)], 5, "placa"),
      "telson": ("b6", (0, 0, 5), .05, [(-1.5, -1.5, 0, 3, 3, 14), (-.5, -2.5, 2, 1, 1, 10)], "placa"),
      **{k: v for i, (z, L, H, g) in enumerate([(-3, 7, 8, -.3), (0, 8, 9, .1), (3, 9, 10, .5)]) for k, v in pata_arana(f"leg{i + 1}", 8, z, L, H, g, 16, .45, .3, 2).items()},
      **espejo({f"r_blade{i}": ("body", (-x, 1.5, -9), (.5, g, 0), [(-1, 0, -1, 2, 6, 2), (-2, 5, -2, 4, 1, 1), (-2, 3, -2, 4, 1, 1)], "pata") for i, x, g in ((1, 2.5, .1), (2, 6, .3))})}, zonas={
    "placa": dict(c=(108, 74, 44), panza=(170, 132, 84), borde=.66, banda=(5, 1, (66, 42, 28)), motas=(.16, (76, 50, 32))), "pata": dict(c=(140, 98, 56), motas=(.14, (98, 64, 38))), "ojo": dict(c=(18, 16, 18), brillo=.4)}),
"Tullimonstrum": dict(tam=(64, 64), escala=0.55, partes={
      "body": ("root", (0, 17, 0), 0, [(-2.5, -2, -6, 5, 4, 12)], "cuerpo"),
      "f1": ("body", (0, 0, -5.5), .1, [(-1, -1, -7, 2, 2, 7)], "trompa"), "head": ("f1", (0, 0, -6.5), -.15, [(-1, -1, -6, 2, 2, 6)], "trompa"),
      "claw": ("head", (0, 0, -6), 0, [(-1.5, -1, -3, 3, 1, 3)], "pinza"), "jaw": ("head", (0, 0, -6), .1, [(-1.5, 0, -3, 3, 1, 3)], "pinza"),
      "bar": ("body", (0, -2, -3), 0, [(-5, -.5, -.5, 10, 1, 1)], "trompa"), "eyes": ("bar", (0, 0, 0), 0, [(-7, -1, -1, 2, 2, 2), (5, -1, -1, 2, 2, 2)], "ojo"),
      **cadena("b", 5.5, [(4, 3, 0, 0), (2, 2, 0, 0)], 5, "cuerpo"),
      "caudal": aleta("b2", (0, 0, 2), 0, (-.5, -4, 0, 1, 8, 5), (-.5, -2, 5, 1, 4, 3))}, zonas={
    "cuerpo": dict(c=(124, 86, 92), panza=(206, 168, 152), banda=(3, 1, (92, 60, 70)), brillo=.12), "trompa": dict(c=(142, 100, 100), banda=(4, 1, (104, 70, 76))), "pinza": dict(c=(222, 186, 150)),
    "ojo": dict(c=(20, 18, 24), brillo=.5), "aleta": dict(c=(160, 112, 108), rayas=.8)}),
"Bandringa": dict(tam=(64, 64), escala=0.65, partes={
      "body": ("root", (0, 18, 0), 0, [(-2.5, -2.5, -5, 5, 5, 10)], "cuerpo"),
      "head": ("body", (0, 0, -4.5), 0, [(-2, -2, -4, 4, 4, 4), (-1, -1, -13, 2, 1, 9), (-2, -1, -17, 4, 1, 5)], "cabeza"), "eyes": ojos(2, -1.5, -2.5),
      "jaw": ("head", (0, 1.2, 0), .1, [(-1.5, 0, -3, 3, 1, 3)], "panza"),
      **cadena("b", 4.5, [(4, 4, 0, 0), (3, 3, 0, 0), (1, 2, 0, 0)], 5, "cuerpo"),
      "d1": aleta("body", (0, -2.3, -1), .35, (-.5, -5, 0, 1, 5, 3)), "d2": aleta("b1", (0, -1.8, 2), .35, (-.5, -4, 0, 1, 4, 3)),
      "caudal": aleta("b3", (0, 0, 3), .5, (-.5, -1, 0, 1, 2, 9)), "caudal2": aleta("b3", (0, 0, 3), -.9, (-.5, -1, 0, 1, 2, 5)),
      **espejo({"r_fin": ("body", (-2.2, 2, -2.5), (0, .3, -.3), [(-6, -.5, -1, 6, 1, 3)], "aleta"), "r_pelvic": ("b1", (-1.5, 1.7, 2), (0, .3, -.4), [(-3, -.5, -1, 3, 1, 2)], "aleta")})}, zonas={
    "cuerpo": dict(c=(104, 118, 116), panza=(220, 220, 200), motas=(.1, (72, 86, 86)), brillo=.08), "cabeza": dict(c=(110, 122, 116), panza=(222, 220, 200), motas=(.08, (72, 86, 86))),
    "aleta": dict(c=(84, 98, 98), rayas=.8), "ojo": dict(c=(18, 20, 20)), "panza": dict(c=(220, 216, 196))}),
}


def pintar(c, uv, caras):
    """Color por zona, con panza clara, bandas a lo largo, motas, bordes de placa, nervaduras en alas y aletas."""
    img = Image.new("RGBA", c["tam"]); r = random.Random(11)
    for n, p in c["partes"].items():
        for i, b in enumerate(p[3]):
            w, h, d = (int(t) for t in b[3:]); z = c["zonas"][p[4]]; ancha = p[4] in ("pata", "ala") or w > 2 * d and w > h
            for cara, (x0, y0, cw, ch) in caras(*uv[n, i], w, h, d).items():
                for y in range(ch):
                    for x in range(cw):
                        # "largo": a lo largo del hueso; "k": de arriba (0) a abajo (1).
                        if ancha and w >= d and h <= 2: largo = x if cara in ("up", "north", "down") else cw - 1 - x
                        elif ch > cw and h > max(w, d): largo = y
                        else: largo = {"up": y, "down": y, "west": x, "east": cw - 1 - x}.get(cara, 0)
                        k = 0 if cara == "up" else 1 if cara == "down" else (y + .5) / ch
                        col = z["c"]
                        if "banda" in z and k < .75 and largo % z["banda"][0] < z["banda"][1] and (cara not in ("north", "south") or p[4] == "pata"): col = z["banda"][2]
                        elif "motas" in z and k < .8 and r.random() < z["motas"][0]: col = z["motas"][1]
                        if "panza" in z and h > 1:
                            if k > .72 or k == 1: col = z["panza"]
                            elif k > .5: col = tuple((p1 + 2 * p2) // 3 for p1, p2 in zip(z["panza"], col))
                        if "ala" in z:
                            nervio, claro = z["ala"]; u, v = x if b[0] > -10 or b[0] >= 0 else cw - 1 - x, y
                            col = nervio if v % 3 == 0 or (u + v * 2) % 6 == 0 else claro if (u // 4 + v // 3) % 3 == 0 else z["c"]
                            if 6 <= u % 9 <= 7 and v % 5 in (1, 2): col = tuple(int(t * .8) for t in nervio)
                        if "dibujo" in z:
                            # Un dibujo que sigue de una caja a otra: recibe el lugar dentro del hueso.
                            X = b[0] + (w / 2 if cara in ("east", "west") else x + .5); Y = b[1] + (y + .5 if cara not in ("up", "down") else 0 if cara == "up" else h)
                            Z = b[2] + (y + .5 if cara in ("up", "down") else d - x - .5 if cara == "west" else x + .5 if cara == "east" else 0 if cara == "north" else d)
                            col = z["dibujo"](cara, X, Y, Z)
                        f = 1 + (r.random() - .5) * .13
                        if "rayas" in z and (y if cara in ("up", "down") else x) % 2: f *= z["rayas"]
                        if "escamas" in z and (y + (x // 3) % 2) % 3 == 0 and k < .8: f *= z["escamas"]
                        if "borde" in z and (largo == 0 or cara == "up" and x in (0, cw - 1)): f *= z["borde"]
                        if "brillo" in z and cara == "up" and x == cw // 2: f += z["brillo"]
                        if cara != "up": f *= .94
                        if cara in ("east", "west") and h > 3 and y == ch - 1: f *= .88
                        if "pupila" in z and cara in ("east", "west") and x == cw // 2 and y == ch - 1: col, f = z["pupila"], 1
                        img.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, int(t * f))) for t in col) + (255,))
    return img


# ---------- animaciones ----------
def ciclo(dur, pistas, n=16, **mas):
    """pistas: {"hueso.r": f(fase 0..1) -> (x, y, z)}"""
    h = {}
    for k, fn in pistas.items():
        b, c = k.split("."); h.setdefault(b, {})[c] = [(round(dur * i / n, 4), tuple(fn(i / n)), RECTO) for i in range(n + 1)]
    return {"dur": dur, "loop": True, "huesos": h, **mas}


def golpe(dur, pistas, loop=False):
    h = {}
    for k, claves in pistas.items():
        b, c = k.split("."); h.setdefault(b, {})[c] = [(q[0], q[1], q[2] if len(q) > 2 else SUAVE) for q in claves]
    return {"dur": dur, "loop": loop, "huesos": h}


def ola(partes, amp, ondas_, vueltas=1, eje=1, crece=0.0, frente=True):
    """Una onda que recorre el cuerpo de la cabeza a la cola."""
    back = [n for n in partes if n[0] == "b" and n[1:].isdigit()]; front = [n for n in partes if n[0] == "f" and n[1:].isdigit()]
    r = {}
    def pista(fase, a): return lambda f: tuple(a * s(TAU * (vueltas * f - fase)) if e == eje else 0 for e in range(3))
    for i, n in enumerate(back): r[f"{n}.r"] = pista(ondas_ * (i + 1) / max(1, len(back)), amp * (1 + crece * i))
    if frente:
        for i, n in enumerate(front): r[f"{n}.r"] = pista(-ondas_ * (i + 1) / max(1, len(back)) + .5, amp * .8)
    return r


def paso(partes, amp, alza, dur, agita=.0, cadera=.12, cola=.16):
    """Marcha de lagartija: patas cruzadas y el lomo en zigzag."""
    r = {}
    for n, fase in (("r_arm", 0), ("l_arm", .5), ("r_leg", .5), ("l_leg", 0)):
        sg = 1 if n[0] == "r" else -1
        # Apoyada retrocede (60 % del ciclo); en el aire vuelve adelante y levantada.
        def giro(f, fase=fase, sg=sg):
            f = (f + fase) % 1
            k, alto = (f / .6, 0) if f < .6 else (1 - (f - .6) / .4, s(math.pi * (f - .6) / .4))
            return (0, sg * amp * (2 * k - 1), sg * alza * alto)
        r[f"{n}.r"] = giro
    r["body.r"] = lambda f: (0, cadera * s(TAU * f + 1.2), agita * s(TAU * f)); r["body.p"] = lambda f: (0, -.25 * abs(s(TAU * f)), 0)
    r["f1.r"] = lambda f: (0, -cadera * .8 * s(TAU * f + 1.2), 0); r["head.r"] = lambda f: (0, -cadera * .3 * s(TAU * f + 1), 0)
    colas = [n for n in partes if n[0] == "b" and n[1:].isdigit()]
    for i, n in enumerate(colas): r[f"{n}.r"] = lambda f, i=i: (0, -cola * s(TAU * f + 1.2 - .7 * i), 0)
    return ciclo(dur, r)


def quieto_lagarto(partes, dur=6.0, aire=.02, mira=.35, cola=.07):
    colas = [n for n in partes if n[0] == "b" and n[1:].isdigit()]
    m = [(0, 0), (.2, 0), (.28, mira), (.5, mira * .9), (.57, -mira * .7), (.8, -mira * .7), (.87, 0), (1, 0)]
    return golpe(dur, {"body.r": [(dur * i / 8, (aire * (i % 2), 0, 0)) for i in range(9)],
                       "head.r": [(dur * t, (-.05 if y else 0, y, 0), SALE) for t, y in m],
                       **{f"{n}.r": [(dur * j / 8, (0, cola * s(TAU * j / 4 - .8 * i), 0)) for j in range(9)] for i, n in enumerate(colas)}}, True)


def mordida(dur=.45, abre=.7, estira=1.5, hueso="f1"):
    return golpe(dur, {f"{hueso}.p": [(0, (0, 0, 0)), (.12, (0, 0, .8)), (.22, (0, 0, -estira), SALE), (dur, (0, 0, 0))],
                       "head.r": [(0, (0, 0, 0)), (.12, (-.35, 0, 0)), (.24, (.15, 0, 0), ENTRA), (dur, (0, 0, 0))],
                       "jaw.r": [(0, (0, 0, 0)), (.14, (abre, 0, 0), SALE), (.24, (0, 0, 0), ENTRA), (dur, (0, 0, 0))]})


def pastar(dur=2.4, baja=.55):
    return golpe(dur, {"f1.r": [(0, (0, 0, 0)), (.5, (baja, 0, 0)), (1.9, (baja, .1, 0)), (dur, (0, 0, 0))], "head.r": [(0, (0, 0, 0)), (.5, (baja * .6, 0, 0)), (1.2, (baja * .5, .2, 0)), (1.9, (baja * .6, -.1, 0)), (dur, (0, 0, 0))],
                       "jaw.r": [(0, (0, 0, 0)), (.5, (.05, 0, 0))] + [(.6 + .15 * i, (.3 if i % 2 else .02, 0, 0)) for i in range(9)] + [(dur, (0, 0, 0))]})


def lagartija(p, dur, amp, corre=.55, alza=.5, abre=.7, pasta=False):
    A = {"walk": paso(p, amp, alza, dur), "run": paso(p, amp * 1.25, alza, dur * corre, .04, .2, .26), "idle": quieto_lagarto(p), "attack": mordida(abre=abre)}
    if pasta: A["eat"] = pastar()
    return A


def animar_arthropleura(p):
    segs = ["f4", "f3", "f2", "f1", "body", "b1", "b2", "b3", "b4", "b5", "b6"]
    def patitas(vueltas, amp, quietas=False):
        r = {}
        for i, n in enumerate(segs):
            for lado, sg in (("r", 1), ("l", -1)):
                r[f"{lado}_leg_{n}.r"] = lambda f, i=i, sg=sg: (0, sg * amp * s(TAU * (vueltas * f + i * .19)), sg * max(0, amp * .9 * math.cos(TAU * (vueltas * f + i * .19))))
        return r
    onda = lambda a: {f"{n}.p": (lambda f, i=i: (0, a * s(TAU * (f + i * .13)), 0)) for i, n in enumerate(segs)}
    antenas = lambda v: {f"{l}_antenna.r": (lambda f, g=g, q=q: (.15 * s(TAU * (v * f + q)), g * .2 * s(TAU * (v * f + q + .3)), 0)) for l, g, q in (("r", 1, 0), ("l", -1, .4))}
    A = {"walk": ciclo(1.0, {**patitas(1, .42), **onda(.18), **antenas(2)}), "run": ciclo(.55, {**patitas(1, .6), **onda(.3), **antenas(2)}),
         "idle": ciclo(4.0, {**patitas(1, .05), **antenas(3), "head.r": lambda f: (.08 * s(TAU * 2 * f), .2 * s(TAU * f), 0)}, 32)}
    # Se alza con medio cuerpo en el aire y las patas de adelante abiertas.
    alza = {"f1": -.3, "f2": -.42, "f3": -.38, "f4": .1, "head": .5}
    A["warn"] = golpe(1.8, {**{f"{n}.r": [(0, (0, 0, 0)), (.35, (a, 0, 0), REBOTE), (.8, (a * .94, .06, 0)), (1.2, (a, -.06, 0)), (1.8, (0, 0, 0))] for n, a in alza.items()},
        **{f"{l}_leg_{n}.r": [(0, (0, 0, 0))] + [(.3 + .1 * j, (0, g * (.35 if j % 2 else -.35), g * .7)) for j in range(12)] + [(1.8, (0, 0, 0))] for n in ("f2", "f3", "f4") for l, g in (("r", 1), ("l", -1))}})
    A["attack"] = golpe(.7, {**{f"{n}.r": [(0, (0, 0, 0)), (.25, (a * .8, 0, 0)), (.4, (.12, 0, 0), ENTRA), (.7, (0, 0, 0))] for n, a in alza.items() if n != "head"}, "head.r": [(0, (0, 0, 0)), (.25, (.3, 0, 0)), (.4, (.2, 0, 0), ENTRA), (.7, (0, 0, 0))]})
    A["eat"] = golpe(2.4, {"f4.r": [(0, (0, 0, 0)), (.4, (.12, 0, 0)), (2, (.12, 0, 0)), (2.4, (0, 0, 0))], "head.r": [(0, (0, 0, 0))] + [(.4 + .2 * i, (.3 if i % 2 else .15, .1 * (-1) ** (i // 2), 0)) for i in range(9)] + [(2.4, (0, 0, 0))]})
    # Se enrosca sobre sí misma, con el lomo hacia afuera.
    A["curl"] = golpe(.6, {**{f"b{i}.r": [(0, (0, 0, 0)), (.6, (0, .5, 0))] for i in range(1, 7)}, **{f"f{i}.r": [(0, (0, 0, 0)), (.6, (0, -.55, 0))] for i in range(1, 5)}, "body.p": [(0, (0, 0, 0)), (.6, (0, 1.5, 0))],
        **{f"{l}_leg_{n}.r": [(0, (0, 0, 0)), (.6, (0, 0, g * -.75))] for n in segs for l, g in (("r", 1), ("l", -1))}})
    return A


def animar_arana(p):
    def patas_(amp, alza, dur, tiembla=0):
        r = {}
        for i in range(4):
            for lado, sg in (("r", 1), ("l", -1)):
                fase = (i % 2) * .5 + (0 if sg > 0 else .5) + i * .06
                r[f"{lado}_leg{i + 1}.r"] = lambda f, fase=fase, sg=sg: (0, sg * amp * s(TAU * (f + fase)), sg * alza * max(0, math.cos(TAU * (f + fase))))
        r["b1.r"] = lambda f: (.03 * s(TAU * 2 * f), .05 * s(TAU * f), 0); r["body.p"] = lambda f: (0, -.2 * abs(s(TAU * f)), 0)
        return ciclo(dur, r)
    A = {"walk": patas_(.35, .35, .6), "run": patas_(.5, .45, .32), "idle": ciclo(5.0, {"body.p": lambda f: (0, .3 * s(TAU * f), 0), "b1.r": lambda f: (.04 * s(TAU * f), 0, 0),
         **{f"{l}_palp.r": (lambda f, q=q: (.25 * max(0, s(TAU * (3 * f + q))), 0, 0)) for l, q in (("r", 0), ("l", .5))}}, 32)}
    # Emboscada: aplastada contra el suelo, con las patas de adelante listas.
    baja = {"body.p": (0, 2.2, 0), **{f"{l}_leg{i}.r": (0, 0, g * (.42 if i > 1 else .75)) for i in range(1, 5) for l, g in (("r", 1), ("l", -1))}}
    A["hide"] = golpe(1.0, {k: [(0, v)] for k, v in baja.items()}, True)
    A["attack"] = golpe(.5, {"body.r": [(0, (0, 0, 0)), (.15, (-.45, 0, 0), SALE), (.28, (.2, 0, 0), ENTRA), (.5, (0, 0, 0))],
        **{f"{l}_leg1.r": [(0, (0, 0, 0)), (.15, (0, g * -.3, g * 1.0), SALE), (.28, (0, 0, 0), ENTRA), (.5, (0, 0, 0))] for l, g in (("r", 1), ("l", -1))},
        **{f"{l}_fang.r": [(0, (0, 0, 0)), (.15, (-.9, 0, 0)), (.28, (.3, 0, 0), ENTRA), (.5, (0, 0, 0))] for l in "rl"}})
    return A


def animar_mazothairos(p):
    def vuelo(dur, amp):
        return ciclo(dur, {**{f"{l}_wing.r": (lambda f, g=g: (.12 * math.cos(TAU * f), 0, g * amp * s(TAU * f))) for l, g in (("r", 1), ("l", -1))},
                           **{f"{l}_hind.r": (lambda f, g=g: (.12 * math.cos(TAU * f - .9), 0, g * amp * .85 * s(TAU * f - .9))) for l, g in (("r", 1), ("l", -1))},
                           "body.p": lambda f: (0, .5 * s(TAU * f + .4), 0), "b1.r": lambda f: (.05 * s(TAU * f), 0, 0), "b2.r": lambda f: (.04 * s(TAU * f - .6), 0, 0),
                           **{f"{l}_leg{i}.r": (lambda f, g=g, i=i: (0, g * (.9 if i > 1 else .6), g * .15)) for i in (1, 2, 3) for l, g in (("r", 1), ("l", -1))}})
    A = {"fly": vuelo(.24, .75), "idle": ciclo(5.0, {**{f"{l}_{a}.r": (lambda f, g=g, q=q: (0, 0, g * (.05 + .05 * s(TAU * (f + q))))) for a, q in (("wing", 0), ("hind", .1)) for l, g in (("r", 1), ("l", -1))},
        "b1.r": lambda f: (.04 * s(TAU * 2 * f), .03 * s(TAU * f), 0), "head.r": lambda f: (0, .15 * s(TAU * f), 0), **{f"{l}_thread.r": (lambda f, g=g: (.05 * s(TAU * 2 * f), g * .1 * s(TAU * f), 0)) for l, g in (("r", 1), ("l", -1))}}, 32)}
    A["eat"] = golpe(1.6, {"beak.r": [(0, (0, 0, 0)), (.3, (.3, 0, 0)), (.6, (.05, 0, 0)), (.9, (.3, 0, 0)), (1.2, (.05, 0, 0)), (1.6, (0, 0, 0))], "head.r": [(0, (0, 0, 0)), (.3, (.2, 0, 0)), (1.3, (.2, 0, 0)), (1.6, (0, 0, 0))]})
    return A


def animar_phlegethontia(p):
    def rep(dur, amp): return ciclo(dur, {**ola(p, amp, 1.15), "body.r": lambda f: (0, amp * s(TAU * f), 0), "head.r": lambda f: (0, -amp * 1.4 * s(TAU * f + 3.6), 0)})
    A = {"walk": rep(1.2, .38), "run": rep(.6, .45), "swim": rep(.8, .4), "idle": ciclo(5.0, {**{k: (lambda f, i=i: (0, .3 * s(1.1 * i + .5) + .03 * s(TAU * f + i), 0)) for i, k in enumerate(ola(p, 0, 1))}, "head.r": lambda f: (-.1, .2 * s(TAU * f), 0)}, 24)}
    A["attack"] = mordida(.4, .6, 2.5, "f3")
    return A


def nadador(p, amp, dur, ondas_=.7, aletas=.2, crece=.35, trompa=False):
    def nado(dur, amp):
        r = {**ola(p, amp, ondas_, crece=crece, frente=False), "body.r": lambda f: (0, -amp * .45 * s(TAU * f + .5), 0), "head.r": lambda f: (0, amp * .3 * s(TAU * f + .5), 0)}
        for l, g in (("r", 1), ("l", -1)):
            if "r_fin" in p: r[f"{l}_fin.r"] = lambda f, g=g: (0, 0, g * aletas * s(TAU * f)); r[f"{l}_pelvic.r"] = lambda f, g=g: (0, 0, g * aletas * s(TAU * f + 1))
        if "caudal" in p: r["caudal.r"] = lambda f: (0, amp * 1.5 * s(TAU * (f - ondas_) - .6), 0)
        if trompa: r["f1.r"] = lambda f: (.12 * s(TAU * f), .15 * s(TAU * f + 1), 0); r["claw.r"] = lambda f: (-.12 - .1 * s(TAU * f), 0, 0)
        return ciclo(dur, r)
    return {"swim": nado(dur, amp), "run": nado(dur * .5, amp * 1.25), "idle": nado(dur * 2, amp * .5), "attack": mordida(.45, .65, 1.5 if not trompa else 3, "head" if not trompa else "f1")}


def animar_pholiderpeton(p):
    A = lagartija(p, .9, .5, .6, abre=.75)
    def nado(dur, amp):
        r = {**ola(p, amp, .9, crece=.12, frente=False), "body.r": lambda f: (0, -amp * .5 * s(TAU * f + .5), 0), "f1.r": lambda f: (0, amp * .3 * s(TAU * f + .5), 0), "head.r": lambda f: (0, amp * .3 * s(TAU * f + .5), 0)}
        # Nada con la cola; las patas van pegadas al cuerpo.
        for l, g in (("r", 1), ("l", -1)):
            for q in ("arm", "leg"): r[f"{l}_{q}.r"] = lambda f, g=g: (0, g * .9 + .1 * s(TAU * f), g * -.25)
        return ciclo(dur, r)
    return {**A, "swim": nado(1.5, .2), "run": nado(.7, .26),
            "lurk": ciclo(6.0, {**ola(p, .05, .9, frente=False), "body.r": lambda f: (.02 * s(TAU * f), 0, 0), "f1.r": lambda f: (-.05, 0, 0), "head.r": lambda f: (-.06, .06 * s(TAU * f), 0),
                                **{f"{l}_{q}.r": (lambda f, g=g: (0, g * .3, g * -.3)) for l, g in (("r", 1), ("l", -1)) for q in ("arm", "leg")}}, 24),
            # Sacude la presa de lado a lado.
            "grab": ciclo(.6, {**ola(p, .22, .8, frente=False), "body.r": lambda f: (0, .15 * s(TAU * f), .35 * s(TAU * f)), "f1.r": lambda f: (0, -.35 * s(TAU * f), 0), "head.r": lambda f: (0, -.45 * s(TAU * f + .4), .2 * s(TAU * f)), "jaw.r": lambda f: (.3, 0, 0)})}


def animar_hibbertopterus(p):
    def marcha(dur, amp, alza):
        r = {}
        for i in range(3):
            for l, g in (("r", 1), ("l", -1)):
                q = (i % 2) * .5 + (0 if g > 0 else .5)
                r[f"{l}_leg{i + 1}.r"] = lambda f, q=q, g=g: (0, g * amp * s(TAU * (f + q)), g * alza * max(0, math.cos(TAU * (f + q))))
        for i in (1, 2):
            for l, q in (("r", 0), ("l", .5)): r[f"{l}_blade{i}.r"] = lambda f, q=q, i=i: (.25 * s(TAU * (f + q + i * .2)), 0, 0)
        # Avanza a los tirones, arrastrando la cola.
        r["body.r"] = lambda f: (.03 * s(TAU * 2 * f), .04 * s(TAU * f), .04 * s(TAU * f)); r["body.p"] = lambda f: (0, -.5 * abs(s(TAU * f)), 0)
        for i in range(1, 7): r[f"b{i}.r"] = lambda f, i=i: (0, .03 * s(TAU * f - .5 * i), 0)
        r["head.r"] = lambda f: (0, 0, 0)
        return ciclo(dur, r)
    A = {"walk": marcha(1.4, .3, .3), "run": marcha(.8, .4, .35), "idle": ciclo(6.0, {"body.p": lambda f: (0, .3 * s(TAU * f), 0), "telson.r": lambda f: (0, .1 * s(TAU * f), 0), "head.r": lambda f: (0, 0, 0), "body.r": lambda f: (0, 0, 0),
        **{f"{l}_blade{i}.r": (lambda f, q=q: (.1 * s(TAU * (2 * f + q)), 0, 0)) for l, q in (("r", 0), ("l", .4)) for i in (1, 2)}}, 24)}
    A["eat"] = golpe(2.4, {"body.r": [(0, (0, 0, 0)), (.4, (.12, 0, 0)), (2, (.12, 0, 0)), (2.4, (0, 0, 0))],
        **{f"{l}_blade{i}.r": [(0, (0, 0, 0))] + [(.3 + .22 * j, ((-.8 if (j + d + i) % 2 else .5), 0, 0)) for j in range(8)] + [(2.4, (0, 0, 0))] for l, d in (("r", 0), ("l", 1)) for i in (1, 2)}})
    A["attack"] = golpe(.7, {"body.r": [(0, (0, 0, 0)), (.25, (-.25, 0, 0), SALE), (.4, (.15, 0, 0), ENTRA), (.7, (0, 0, 0))], **{f"{l}_blade{i}.r": [(0, (0, 0, 0)), (.25, (-1.1, 0, 0), SALE), (.4, (.5, 0, 0), ENTRA), (.7, (0, 0, 0))] for l in "rl" for i in (1, 2)}})
    return A


ANIMACIONES = {
    "Pholiderpeton": animar_pholiderpeton, "Strepsodus": lambda p: nadador(p, .15, 1.6, aletas=.3), "Hibbertopterus": animar_hibbertopterus,
    "Arthropleura": animar_arthropleura,
    "Melanedaphodon": lambda p: lagartija(p, 1.1, .5, .6, .4, pasta=True),
    "Carbonodraco": lambda p: lagartija(p, .6, .55, .55),
    "Anthracodromeus": lambda p: lagartija(p, .5, .6, .55),
    "Amphibamus": lambda p: {**lagartija(p, .7, .55, .55), "swim": nadador(p, .3, .5)["swim"]},
    "Phlegethontia": animar_phlegethontia, "Mazothairos": animar_mazothairos, "Arthrolycosa": animar_arana, "Eophrynus": animar_arana,
    "Orthacanthus": lambda p: nadador(p, .17, 1.3), "Tullimonstrum": lambda p: nadador(p, .3, .7, trompa=True), "Bandringa": lambda p: nadador(p, .26, .8)}
