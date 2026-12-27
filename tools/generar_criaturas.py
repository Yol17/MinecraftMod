"""Define las criaturas una sola vez y genera su textura y su modelo: para GeckoLib si están en animaciones.py, o en Java.
Uso, desde la raíz del repo: python3 tools/generar_criaturas.py [vista_previa.png]"""
import math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(Path(__file__).parent))
from animaciones import ANIMACIONES, comprobar, exportar
import carbonifero
import bosque_muerto  # suma los suyos a los de carbonifero
import mar
import anatomia
import ofiacodonte
import tetrapodos
import artropodos
import acuaticos
# Los que ya tienen versión detallada reemplazan a los de antes.
carbonifero.FORMAS |= {"Ophiacodon": ofiacodonte.FORMA} | tetrapodos.FORMAS | artropodos.FORMAS | acuaticos.FORMAS
carbonifero.ANIMACIONES |= {"Ophiacodon": ofiacodonte.animar} | tetrapodos.ANIMACIONES | artropodos.ANIMACIONES | acuaticos.ANIMACIONES
ANIMACIONES |= carbonifero.ANIMACIONES

# parte: (padre, pivote, rotación en x, [cajas (x, y, z, ancho, alto, largo)], zona)
# En los modelos de criaturas "y" crece hacia abajo, el suelo está en 24 y la cabeza mira a -z.
def patas(x, alto, base, zona="pata"):
    r = {}
    for lado, s in (("right", -1), ("left", 1)):
        r[f"{lado}_thigh"] = ("root", (s * x, alto, 1), -.35, [(-1, -1, -1.5, 2, 5, 3)], zona)
        r[f"{lado}_shin"] = (f"{lado}_thigh", (0, 4, 0), .6, [(-.5, -.5, -.5, 1, 5, 1)], zona)
        r[f"{lado}_foot"] = (f"{lado}_shin", (0, 4.3, 0), -.25, [(-1, 0, -2.5, 2, 1, 3)], zona)
    return r


def par(partes):
    """Duplica del otro lado las partes que empiezan con right_."""
    r = {}
    for n, (padre, piv, rx, cajas, z) in partes.items():
        r[n] = (padre, piv, rx, cajas, z)
        i = lambda t: t.replace("right_", "left_")
        r[i(n)] = (i(padre), (-piv[0], *piv[1:]), rx, [(-c[0] - c[3], *c[1:]) for c in cajas], z)
    return r


def espinas(filas):
    """Espinas dobles del cuello, unidas abajo por una membrana."""
    largo = (len(filas) - 1) * 4 + 1
    return [(x, -h, -4 * i, 1, h, 1) for i, h in enumerate(filas) for x in (-2.5, 1.5)] + \
           [(x + .25, -4, -largo + 1, .5, 4, largo) for x in (-2.5, 1.5)]


CRIATURAS = {
"Gasparinisaura": {
    "tam": (64, 64), "colores": {"lomo": (104, 122, 62), "raya": (66, 80, 40), "panza": (214, 200, 150)},
    "ritmo": (3, 1), "ojos": ("head", 0, 1, 1, 1),
    "partes": {
        "body": ("root", (0, 15, 0), 0, [(-2.5, -2.5, -5, 5, 5, 10)], "cuerpo"),
        "neck": ("body", (0, -.5, -4), .55, [(-1.5, -5, -1.5, 3, 6, 3)], "cuello"),
        "head": ("neck", (0, -4.5, 0), -.55, [(-2, -3, -3, 4, 4, 4), (-1.5, -1.5, -6, 3, 2, 3)], "cabeza"),
        "tail1": ("body", (0, -1.5, 4.5), -.08, [(-1.5, -1, 0, 3, 3, 7)], "cola"),
        "tail2": ("tail1", (0, 0, 6.5), .05, [(-1, -.75, 0, 2, 2, 7)], "cola"),
        "tail3": ("tail2", (0, 0, 6.5), .05, [(-.5, -.5, 0, 1, 1, 6)], "cola"),
        "right_arm": ("body", (-2.2, 1, -4), .35, [(-.5, 0, -.5, 1, 4, 1)], "pata"),
        "left_arm": ("body", (2.2, 1, -4), .35, [(-.5, 0, -.5, 1, 4, 1)], "pata"),
        **patas(2, 15, 24)}},
"Amargasaurus": {
    "tam": (256, 128), "colores": {"lomo": (92, 112, 118), "raya": (66, 84, 94), "panza": (196, 186, 156),
                                   "espina": (206, 98, 48), "garra": (54, 50, 46)},
    "ritmo": (9, 3), "ojos": ("head", 0, 2, 1, 1),
    "partes": {
        "body": ("root", (0, 4, 0), 0, [(-8, -8, -15, 16, 16, 30), (-6, -9.5, -9, 12, 2, 20)], "cuerpo"),
        "neck1": ("body", (0, -3, -13), -.5, [(-4, -4, -11, 8, 8, 13)], "cuello"),
        "neck2": ("neck1", (0, 0, -10), -.25, [(-3, -3, -10, 6, 6, 11)], "cuello"),
        "neck3": ("neck2", (0, 0, -9), .2, [(-2.5, -2.5, -9, 5, 5, 10)], "cuello"),
        "head": ("neck3", (0, 0, -8.5), .5, [(-3, -3.5, -6, 6, 6, 8), (-2.5, -.5, -11, 5, 3, 5)], "cabeza"),
        "spines0": ("body", (0, -7.5, -6), -.3, espinas([7, 9, 11]), "espina"),
        "spines1": ("neck1", (0, -3.5, -1), -.35, espinas([13, 14, 13]), "espina"),
        "spines2": ("neck2", (0, -2.5, -1), -.35, espinas([12, 11, 9]), "espina"),
        "spines3": ("neck3", (0, -2, -1), -.35, espinas([7, 5]), "espina"),
        "tail1": ("body", (0, -2, 13.5), -.15, [(-5, -5, 0, 10, 10, 13)], "cola"),
        "tail2": ("tail1", (0, 0, 12), -.05, [(-3.5, -3.5, 0, 7, 7, 13)], "cola"),
        "tail3": ("tail2", (0, 0, 12), .08, [(-2, -2, 0, 4, 4, 13)], "cola"),
        "tail4": ("tail3", (0, 0, 12), .08, [(-1, -1, 0, 2, 2, 12)], "cola"),
        **par({"right_front_leg": ("root", (-5.8, 8, -10), 0, [(-2.5, -3, -3, 5, 10, 6)], "pata"),
               "right_front_shin": ("right_front_leg", (0, 6.5, 0), 0, [(-2, 0, -2.5, 4, 8, 5), (-2.5, 7.5, -3.5, 5, 2, 6)], "pata"),
               "right_hind_leg": ("root", (-5.3, 6, 9), 0, [(-3, -4, -4, 6, 13, 8)], "pata"),
               "right_hind_shin": ("right_hind_leg", (0, 8.5, 0), 0, [(-2, 0, -2.5, 4, 8, 5), (-2.5, 7.5, -3.5, 5, 2, 6)], "pata")})}},
"Carnotaurus": {
    "tam": (128, 128), "colores": {"lomo": (132, 72, 48), "raya": (82, 42, 32), "panza": (208, 176, 132),
                                   "cuerno": (58, 48, 42), "diente": (238, 230, 206), "garra": (48, 40, 36)},
    "ritmo": (6, 2), "ojos": ("head", 0, 3, 2, 1),
    "partes": {
        # La cadera lleva el torso y las patas: al moverla, todo el animal baja o se inclina.
        "hips": ("root", (0, 0, 3), 0, [], "cuerpo"),
        "body": ("hips", (0, -3, -1), 0, [(-6.5, -7, -13, 13, 15, 24)], "cuerpo"),
        "neck": ("body", (0, -2, -11), -.75, [(-4, -4.5, -11, 8, 9, 13)], "cuello"),
        "head": ("neck", (0, -.5, -10), .75, [(-4.5, -5, -7, 9, 8, 9), (-3.5, -3.5, -14, 7, 6, 8)], "cabeza"),
        "horns": ("head", (0, -5, -4), 0, [(-6.5, -2, -1.5, 3, 3, 3), (-7.5, -4, -1, 2, 3, 2),
                                          (3.5, -2, -1.5, 3, 3, 3), (5.5, -4, -1, 2, 3, 2)], "cuerno"),
        "teeth": ("head", (0, 2.5, 0), 0, [(-3, 0, -13.5, 6, 1, 8)], "diente"),
        "jaw": ("head", (0, 3, 0), .06, [(-3, 0, -12.5, 6, 2, 13)], "mandibula"),
        "right_arm": ("body", (-6, 3, -10), .5, [(-1, 0, -1, 2, 4, 2)], "pata"),
        "left_arm": ("body", (6, 3, -10), .5, [(-1, 0, -1, 2, 4, 2)], "pata"),
        "tail1": ("body", (0, -2, 9.5), -.05, [(-4.5, -4.5, 0, 9, 10, 13)], "cola"),
        "tail2": ("tail1", (0, 0, 12), .03, [(-3, -3.5, 0, 6, 7, 13)], "cola"),
        "tail3": ("tail2", (0, 0, 12), .05, [(-2, -2, 0, 4, 4, 13)], "cola"),
        "tail4": ("tail3", (0, 0, 12), .05, [(-1, -1, 0, 2, 2, 11)], "cola"),
        **par({"right_thigh": ("hips", (-5.5, 0, 0), -.35, [(-3, -4, -4.5, 6, 14, 9)], "pata"),
               "right_shin": ("right_thigh", (0, 9, -1), .75, [(-2, -1, -2, 4, 11, 4)], "pata"),
               "right_ankle": ("right_shin", (0, 9.5, .5), -.65, [(-1.5, -1, -1.5, 3, 7, 3)], "pata"),
               "right_foot": ("right_ankle", (0, 5.5, 0), .25, [(-2.5, 0, -6, 5, 2, 8)], "pata")})}},
"Patagotitan": {
    "tam": (256, 256), "colores": {"lomo": (125, 114, 98), "raya": (96, 90, 82), "panza": (188, 172, 140), "garra": (62, 56, 48)},
    "ritmo": (11, 2), "ojos": ("head", 0, 2, 1, 1),
    "partes": {
        "body": ("root", (0, -6, 0), 0, [(-10, -9, -18, 20, 20, 36), (-7, -11, -12, 14, 2, 24)], "cuerpo"),
        "neck1": ("body", (0, -4, -15), -.62, [(-5.5, -5, -15, 11, 11, 18)], "cuello"),
        "neck2": ("neck1", (0, 0, -14), -.2, [(-4.5, -4, -15, 9, 9, 16)], "cuello"),
        "neck3": ("neck2", (0, 0, -14), .2, [(-3.5, -3, -14, 7, 7, 15)], "cuello"),
        "head": ("neck3", (0, .5, -13), .6, [(-3.5, -4, -6, 7, 7, 8), (-3, -.5, -11, 6, 4, 6)], "cabeza"),
        "tail1": ("body", (0, -3, 16), -.22, [(-6.5, -6, 0, 13, 13, 18)], "cola"),
        "tail2": ("tail1", (0, 0, 17), -.04, [(-4.5, -4.5, 0, 9, 9, 18)], "cola"),
        "tail3": ("tail2", (0, 0, 17), .1, [(-3, -3, 0, 6, 6, 18)], "cola"),
        "tail4": ("tail3", (0, 0, 17), .1, [(-1.5, -1.5, 0, 3, 3, 18)], "cola"),
        **par({"right_front_leg": ("root", (-7.4, 2, -12), 0, [(-3, -4, -3.5, 6, 14, 7)], "pata"),
               "right_front_shin": ("right_front_leg", (0, 9.5, 0), 0, [(-2.5, 0, -3, 5, 11, 6), (-3, 10.5, -4, 6, 2, 7)], "pata"),
               "right_hind_leg": ("root", (-6.8, 1, 12), 0, [(-3.5, -5, -4.5, 7, 16, 9)], "pata"),
               "right_hind_shin": ("right_hind_leg", (0, 10.5, 0), 0, [(-2.5, 0, -3, 5, 11, 6), (-3, 10.5, -4, 6, 2, 7)], "pata")})}},
"Buitreraptor": {
    "tam": (64, 64), "colores": {"lomo": (154, 90, 52), "raya": (58, 48, 50), "panza": (226, 206, 172), "pluma": (58, 62, 78), "garra": (52, 44, 40)},
    "ritmo": (4, 1), "ojos": ("head", 0, 1, 1, 1),
    "partes": {
        "body": ("root", (0, 15, 0), 0, [(-2, -2.5, -4, 4, 5, 8)], "cuerpo"),
        "neck": ("body", (0, -1, -3.5), .5, [(-1, -6, -1, 2, 7, 2)], "cuello"),
        # Hocico largo y fino, y una cresta corta de plumas.
        "head": ("neck", (0, -5.5, 0), -.5, [(-1.5, -2.5, -2.5, 3, 3, 4), (-1, -1.5, -8, 2, 2, 6)], "cabeza"),
        "crest": ("head", (0, -2, 0), .2, [(-.5, -1.5, 0, 1, 2, 4)], "pluma"),
        "tail1": ("body", (0, -1.5, 3.5), -.05, [(-1, -1, 0, 2, 2, 7)], "cola"),
        "tail2": ("tail1", (0, 0, 6.5), .03, [(-.5, -.5, 0, 1, 1, 8), (-2, 0, 2, 4, 1, 6)], "pluma"),
        "tail3": ("tail2", (0, 0, 7.5), .03, [(-3, 0, 0, 6, 1, 7)], "pluma"),
        "right_arm": ("body", (-2, -.5, -3), .5, [(-.5, 0, -.5, 1, 4, 1), (-1, 0, 0, 1, 5, 7)], "pluma"),
        "left_arm": ("body", (2, -.5, -3), .5, [(-.5, 0, -.5, 1, 4, 1), (0, 0, 0, 1, 5, 7)], "pluma"),
        **patas(1.6, 15, 24)}},
"Patagopelta": {
    "tam": (128, 64), "colores": {"lomo": (94, 106, 72), "raya": (70, 80, 54), "panza": (184, 168, 122),
                                  "caparazon": (120, 104, 70), "cuerno": (206, 190, 148), "garra": (54, 46, 36)},
    "ritmo": (50, 0), "ojos": ("head", 0, 2, 1, 1),
    "partes": {
        "body": ("root", (0, 16, 0), 0, [(-6, -3.5, -8, 12, 7, 16)], "cuerpo"),
        "shield": ("body", (0, -3.5, 0), 0, [(-6.5, -1.5, -7.5, 13, 2, 15), (-4.5, -2.5, -6, 9, 1, 12)], "caparazon"),
        # Espinas a los costados del cuello y los hombros, y dos hileras de placas en el lomo.
        "spikes": ("body", (0, -2, 0), 0, [(s * 8 - 2 if s < 0 else 6, -1, z, 4, 2, 2) for s in (-1, 1) for z in (-7.5, -4, 1, 5)]
                   + [(x, -5, z, 1, 2, 2) for x in (-3, 2) for z in (-5, -1, 3)], "cuerno"),
        "head": ("body", (0, .5, -7.5), .15, [(-2.5, -2.5, -5, 5, 5, 6), (-1.5, 0, -6.5, 3, 2, 2)], "cabeza"),
        "tail1": ("body", (0, -.5, 7.5), -.12, [(-3, -2, 0, 6, 5, 8)], "cola"),
        "tail2": ("tail1", (0, .5, 7.5), -.05, [(-1.5, -1.5, 0, 3, 3, 9), (-3, -.5, 1, 6, 1, 2), (-2.5, -.5, 5, 5, 1, 2)], "cola"),
        **par({"right_front_leg": ("root", (-4.3, 18.5, -5), 0, [(-1.5, 0, -1.5, 3, 5.5, 3)], "pata"),
               "right_hind_leg": ("root", (-4.3, 18, 5), 0, [(-1.5, 0, -2, 3, 6, 4)], "pata")})}},
# Fauna chica: comparten animaciones, así que comparten también los nombres de las partes.
"Vincelestes": {
    "tam": (64, 64), "colores": {"lomo": (112, 90, 66), "raya": (78, 62, 46), "panza": (206, 184, 148), "garra": (196, 140, 124)},
    "ritmo": (50, 0), "ojos": ("head", 0, 1, 1, 1),
    "partes": {
        "body": ("root", (0, 19, 0), 0, [(-2.5, -2.5, -5, 5, 5, 6), (-3, -3, 0, 6, 6, 5)], "cuerpo"),
        "head": ("body", (0, -1, -4.5), .1, [(-2, -2, -4, 4, 4, 4), (-1, 0, -6.5, 2, 2, 3)], "cabeza"),
        "ears": ("head", (0, -2, -1), 0, [(-2.5, -1.5, 0, 2, 2, 1), (.5, -1.5, 0, 2, 2, 1)], "garra"),
        "tail": ("body", (0, -1, 4.5), -.25, [(-1, -1, 0, 2, 2, 5), (-.5, -.5, 5, 1, 1, 5)], "cola"),
        **par({"right_front_leg": ("root", (-2, 20.5, -3.5), 0, [(-1, 0, -1, 2, 3.5, 2)], "pata"),
               "right_hind_leg": ("root", (-2.3, 20, 3), 0, [(-1, 0, -1.5, 2, 4, 3)], "pata")})}},
"Patagoniaemys": {
    "tam": (128, 64), "colores": {"lomo": (112, 98, 66), "raya": (74, 62, 42), "panza": (176, 160, 112),
                                  "caparazon": (106, 84, 52), "garra": (52, 44, 34)},
    "ritmo": (50, 0), "ojos": ("head", 0, 2, 2, 1),
    "partes": {
        "body": ("root", (0, 18, 0), 0, [(-7, -4, -8, 14, 6, 16), (-5, -7, -6, 10, 3, 12)], "caparazon"),
        # La cabeza ancha con puntas es la marca de las tortugas con cuernos de su grupo.
        "head": ("body", (0, 0, -7), 0, [(-2, -1.5, -3, 4, 4, 4), (-3, -3, -8, 6, 5, 6)], "cabeza"),
        "horns": ("head", (0, -3, -3), 0, [(-4, -1, -1, 2, 2, 2), (2, -1, -1, 2, 2, 2)], "garra"),
        "tail": ("body", (0, 0, 7.5), -.2, [(-1.5, -1, 0, 3, 3, 6)], "cola"),
        **par({"right_front_leg": ("root", (-5.5, 18.5, -5.5), 0, [(-2, 0, -2, 4, 5.5, 4)], "pata"),
               "right_hind_leg": ("root", (-5.5, 18.5, 5.5), 0, [(-2, 0, -2, 4, 5.5, 4)], "pata")})}},
"Yaminuechelys": {
    "tam": (64, 64), "colores": {"lomo": (74, 98, 70), "raya": (196, 188, 104), "panza": (198, 188, 130),
                                 "caparazon": (58, 74, 54), "garra": (46, 50, 38)},
    "ritmo": (3, 0), "ojos": ("head", 0, 1, 1, 1),
    "partes": {
        "body": ("root", (0, 21, 0), 0, [(-5, -2, -6, 10, 3, 12), (-3, -3, -4, 6, 1, 8)], "caparazon"),
        # Cuello largo, de las que lo esconden de costado.
        "head": ("body", (0, 0, -5.5), -.12, [(-1, -1, -6, 2, 2, 6), (-1.5, -1.5, -9, 3, 2, 4)], "cuello"),
        "tail": ("body", (0, 0, 5.5), -.1, [(-.5, -.5, 0, 1, 1, 3)], "cola"),
        **par({"right_front_leg": ("root", (-4.5, 21.5, -4), 0, [(-2.5, 0, -1.5, 3, 2.5, 3)], "pata"),
               "right_hind_leg": ("root", (-4.5, 21.5, 4), 0, [(-2.5, 0, -1.5, 3, 2.5, 3)], "pata")})}}}


CRIATURAS |= carbonifero.FORMAS


def textura(c, uv):
    return anatomia.pintar(c, uv, caras) if "piel" in c else carbonifero.pintar(c, uv, caras) if "zonas" in c else pintar(c, uv)


def empaquetar(c):
    """Ubica cada caja en la textura, por filas."""
    W, H = c["tam"]; uv = {}; x = y = alto = 0
    todas = [(n, i, b) for n, p in c["partes"].items() for i, b in enumerate(p[3])]
    for n, i, b in sorted(todas, key=lambda t: -(t[2][4] + t[2][5])):
        w, h, d = (math.ceil(v) for v in b[3:])
        if x + 2 * (w + d) > W: x, y, alto = 0, y + alto, 0
        uv[n, i] = (x, y); x += 2 * (w + d); alto = max(alto, h + d)
        assert y + h + d <= H, "La textura es chica"
    return uv


def caras(u, v, w, h, d):
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def pintar(c, uv):
    img = Image.new("RGBA", c["tam"]); r = random.Random(3); col = c["colores"]; cada, ancho = c["ritmo"]
    chico = c["tam"][0] <= 64
    for n, p in c["partes"].items():
        for i, b in enumerate(p[3]):
            w, h, d = (math.ceil(t) for t in b[3:]); zona = p[4]
            for cara, (x0, y0, cw, ch) in caras(*uv[n, i], w, h, d).items():
                manchas = {(x // 3, y // 3): r.uniform(-.07, .07) for x in range(cw) for y in range(ch)}
                for y in range(ch):
                    for x in range(cw):
                        largo = {"up": y, "down": y, "west": x, "east": cw - 1 - x}.get(cara, 0)
                        k = 0 if cara == "up" else 1 if cara == "down" else (y + .5) / ch
                        if zona == "caparazon":
                            # Placas: surcos oscuros cada tanto y panza clara abajo.
                            surco = cara == "up" and (x % 5 == 4 or (y + (x // 5) % 2 * 2) % 5 == 4) or cara != "up" and x % 5 == 4
                            base = col["panza"] if cara == "down" or cara != "up" and h > 2 and y == ch - 1 else \
                                tuple(int(t * (.66 if surco else 1 + .16 * ((x // 5 + y // 5) % 2))) for t in col["caparazon"])
                        elif zona == "garra": base = col["garra"]
                        elif zona == "pluma":
                            # Barbas: rayitas oscuras y la punta clara.
                            base = tuple(int(v * (.8 if (x + y) % 3 == 0 else 1.08)) for v in col["pluma"]) if y < ch * .75 or ch < 3 else col["panza"]
                        elif zona in ("espina", "cuerno", "diente"):
                            base = col[zona]
                            if zona == "espina" and w == 1 and h == 4: base = tuple(int(t * .72) for t in base)
                            elif zona != "diente": base = tuple(int(t * (1.12 - .4 * k)) for t in base)
                        else:
                            borde = .66 if chico else .7 + .05 * math.sin(largo * .9)
                            base = col["panza"] if (k > borde and zona != "pata" and h > 2) or zona == "mandibula" and k > .3 else col["lomo"]
                            ondula = largo if chico else largo + int(1.5 * math.sin(y * .8))
                            if zona in ("cuerpo", "cola", "cuello") and k < .6 and ondula % cada == 1 or \
                               not chico and zona in ("cuerpo", "cola", "cuello") and k < .52 and 0 < ondula % cada <= ancho:
                                base = col["raya"]
                            if zona == "pata" and h == (1 if chico else 2):
                                base = col.get("garra", col["raya"]) if chico or cara == "north" and x % 2 == 0 else col["raya"]
                        f = 1 + (r.random() - .5) * .16 - (.06 if cara in ("east", "west") else 0)
                        if not chico: f += manchas[x // 3, y // 3]
                        img.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, int(t * f))) for t in base) + (255,))
    # Ojos: parte, caja, distancia al frente, altura y tamaño.
    parte, i, frente, alto, _ = c["ojos"]; w, h, d = (math.ceil(t) for t in c["partes"][parte][3][i][3:])
    for cara in ("west", "east"):
        x0, y0, *_ = caras(*uv[parte, i], w, h, d)[cara]
        px = lambda q: x0 + (d - 1 - q if cara == "west" else q)
        img.putpixel((px(frente), y0 + alto), (226, 168, 58, 255)); img.putpixel((px(frente + 1), y0 + alto), (30, 22, 16, 255))
    return img


def java(nombre, c, uv):
    s = [f"""package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class {nombre}Mesh {{
    public static LayerDefinition create() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();"""]
    cam = lambda n: "".join(t.capitalize() if i else t for i, t in enumerate(n.split("_")))
    F = lambda v: f"{float(v)}F"
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        cubos = "".join(f"\n                        .texOffs({uv[n, i][0]}, {uv[n, i][1]}).addBox({', '.join(map(F, b))})"
                        for i, b in enumerate(cajas))
        s.append(f"""        PartDefinition {cam(n)} = {cam(padre)}.addOrReplaceChild("{n}", CubeListBuilder.create(){cubos},
                PartPose.offsetAndRotation({', '.join(map(F, piv))}, {F(rx)}, 0.0F, 0.0F));""")
    s.append(f"""        return LayerDefinition.create(mesh, {c['tam'][0]}, {c['tam'][1]});
    }}

    private {nombre}Mesh() {{
    }}
}}
""")
    return "\n".join(s)


def dibujar(esc, c, uv, img, pos=(0, 0, 0), escala=1.0, giros=None, pose=None):
    """Dibuja la criatura en una Escena de ver_modelos, con la misma jerarquía que usa el juego."""
    from ver_modelos import LUZ
    t = np.asarray(img).astype(float); M = {"root": np.eye(4)}
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        (gx, gy, gz), corre = (pose or {}).get(n, ((0, 0, 0), (0, 0, 0)))
        if isinstance(rx, tuple): rx, gy, gz = rx[0], rx[1] + gy, rx[2] + gz
        a = rx + (giros or {}).get(n, 0) + gx; m = np.eye(4); ca, sa = math.cos(a), math.sin(a)
        m[1, 1:3] = ca, -sa; m[2, 1:3] = sa, ca
        if gy or gz:
            Y, Z = np.eye(4), np.eye(4)
            Y[0, 0] = Y[2, 2] = math.cos(gy); Y[0, 2] = math.sin(gy); Y[2, 0] = -math.sin(gy)
            Z[0, 0] = Z[1, 1] = math.cos(gz); Z[0, 1] = -math.sin(gz); Z[1, 0] = math.sin(gz)
            m = Z @ Y @ m
        m[:3, 3] = np.add(piv, corre); M[n] = M[padre] @ m
        for i, b in enumerate(cajas):
            o = np.array(b[:3], float); w, h, d = b[3:]; W, H, D = (math.ceil(v) for v in b[3:])
            T = lambda p: (np.array([[1, 0, 0], [0, -1, 0], [0, 0, -1]]) @ (M[n] @ np.append(p, 1))[:3] + (0, 24, 0)) * escala + pos
            q = {"up": (o, (w, 0, 0), (0, 0, d), 0), "down": (o + (0, h, 0), (w, 0, 0), (0, 0, d), 0),
                 "north": (o, (w, 0, 0), (0, h, 0), 0), "south": (o + (w, 0, d), (-w, 0, 0), (0, h, 0), 0),
                 "west": (o + (0, 0, d), (0, 0, -d), (0, h, 0), 0), "east": (o + (w, 0, 0), (0, 0, d), (0, h, 0), 0)}
            for cara, (p, du, dv, _) in q.items():
                x0, y0, cw, ch = caras(*uv[n, i], W, H, D)[cara]
                P = T(p); U = T(np.array(p) + du) - P; V = T(np.array(p) + dv) - P
                k = 16 / t.shape[1]; k2 = 16 / t.shape[0]
                esc.cara(P, U, V, t, (x0 * k, y0 * k2, (x0 + cw) * k, (y0 + ch) * k2), LUZ[cara])


def concuerda(nombre, c, anims):
    """La marcha solo no patina si el tamaño y la velocidad del juego son los que se usaron acá."""
    import re
    J = RAIZ / "src/main/java/io/github/yol17/finalera"
    tam = float(re.search(rf'"{nombre.lower()}", ([\d.]+)F', (J / "client/FinalEraClient.java").read_text())[1])
    if "walk" not in anims: assert tam == c["escala"], f"{nombre}: tamaño distinto del que usa el juego"; return
    if "Motion.land" not in (J / f"entity/{ {'Megarachne': 'Hibbertopterus'}.get(nombre, nombre)}.java").read_text(): assert tam == c["escala"], f"{nombre}: tamaño distinto del que usa el juego"; return
    padre = {"Megarachne": "Hibbertopterus"}.get(nombre, nombre)
    vel = 704 * float(re.search(r"Motion\.land\(([\d.]+)\)", (J / f"entity/{padre}.java").read_text())[1]) ** 2 / tam
    assert tam == c["escala"] and abs(vel / anims["walk"]["velocidad"] - 1) < .01, f"{nombre}: tamaño o velocidad distintos de los del juego ({tam}, {vel:.1f} px/s)"


if __name__ == "__main__":
    hechas = {}
    for nombre, c in CRIATURAS.items():
        uv = empaquetar(c); img = textura(c, uv); hechas[nombre] = (c, uv, img)
        p = RAIZ / f"src/main/resources/assets/finalera/textures/entity/{nombre.lower()}.png"
        p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
        if nombre in ANIMACIONES:
            anims = ANIMACIONES[nombre](c["partes"]); carpeta = RAIZ / "src/main/resources/assets/finalera"
            exportar(nombre.lower(), c, uv, anims, carpeta)
            if "piel" in c: concuerda(nombre, c, anims)
            print(f"{nombre}: {len(anims)} animaciones, diferencia máxima con GeckoLib {comprobar(nombre.lower(), c, anims, carpeta):.3f} px")
            print("  velocidades (px/s):", {n: round(a["velocidad"], 2) for n, a in anims.items() if "velocidad" in a})
            continue
        p = RAIZ / f"src/main/java/io/github/yol17/finalera/client/model/{nombre}Mesh.java"
        p.parent.mkdir(parents=True, exist_ok=True); p.write_text(java(nombre, c, uv), encoding="utf8")
    if len(sys.argv) > 1:
        from ver_modelos import Escena
        s = Escena(1500, 760, 6.6, yaw=58, pitch=15, centro=(0, 20, 0))
        for n, pos, g in (("Amargasaurus", (-34, 0, 54), {}), ("Carnotaurus", (30, 0, -48), {"jaw": .35}),
                          ("Gasparinisaura", (40, 0, 20), {})):
            dibujar(s, *hechas[n], pos, giros=g)
        s.guardar(sys.argv[1])
