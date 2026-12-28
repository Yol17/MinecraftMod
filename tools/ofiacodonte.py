"""Ophiacodon, versión detallada: hocico alto y angosto, tronco que ondula y patas que pisan de verdad."""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import mover, marcha, pata_completa, quieto, ruido

s, c = math.sin, math.cos
VELOCIDAD = 48.55         # px por segundo que avanza en el juego caminando (Motion.land(0.2) con escala 0.58)
PATAS = {"arm": (-9.5, -10, .28, (-.75, -.1, .8)), "leg": (-9, 9.5, .38, (-.7, -.2, -.8))}


def dientes(x, zs, y, sube=False):
    return [(sx * x - .5, y - (l if sube else 0), z, 1, l, 1) for z, l in zs for sx in (-1, 1)]


def partes():
    p = {
        "body": ("root", (0, 10, -5), (0, 0, 0), [(-5, -6, -7, 10, 11, 14), (-6, -4, -5, 12, 7, 11), (-3, -7, -6, 6, 2, 13), (-4, 4, -5, 8, 2, 11), (-5.5, -3, -7.6, 11, 6, 6)], "cuerpo"),
        "b1": ("body", (0, 0, 6), (.03, 0, 0), [(-5, -6, -1, 10, 11, 9), (-5.5, -4, 0, 11, 8, 14), (-4, -6.5, 7, 8, 9, 8), (-2, -7.4, 0, 4, 2, 13)], "cuerpo"),
        "b2": ("b1", (0, -1.5, 13.5), (-.13, 0, 0), [(-3.5, -4, 0, 7, 8, 9), (-1, -5, 0, 2, 2, 9)], "cuerpo"),
        "b3": ("b2", (0, 0, 8), (-.08, 0, 0), [(-2.5, -3.5, 0, 5, 7, 9), (-.5, -4.3, 0, 1, 2, 9)], "cuerpo"),
        "b4": ("b3", (0, 0, 8), (0, 0, 0), [(-2, -3, 0, 4, 5, 9)], "cuerpo"), "b5": ("b4", (0, -.3, 8), (.02, 0, 0), [(-1.5, -2, 0, 3, 4, 9)], "cuerpo"),
        "b6": ("b5", (0, 0, 8), (.04, 0, 0), [(-1, -1.5, 0, 2, 3, 9)], "cuerpo"), "b7": ("b6", (0, 0, 8), (.06, 0, 0), [(-.5, -1, 0, 1, 2, 8)], "cuerpo"),
        "f1": ("body", (0, -1.5, -6), (-.2, 0, 0), [(-4, -4, -5, 8, 9, 8), (-3, -5, -4, 6, 2, 7)], "cuerpo"),
        "f2": ("f1", (0, 0, -4), (-.05, 0, 0), [(-3.5, -4, -4, 7, 8, 6)], "cuerpo"),
        "head": ("f2", (0, -1, -3), (.27, 0, 0), [
            (-3.5, -5, -7, 7, 7, 8), (-3, -5.4, -12, 6, 7, 6), (-2.5, -4.6, -16, 5, 6, 5), (-2, -3.4, -17, 4, 5, 2),
            (-4, -1, -5, 8, 3, 6), (-4.2, -6, -6.7, 2, 2, 6), (2.2, -6, -6.7, 2, 2, 6)], "cabeza"),
        "jaw": ("head", (0, 2, 0), (.03, 0, 0), [(-2.5, 0, -15.5, 5, 2, 16), (-3.5, -.4, -6, 7, 3, 7), (-1.5, .4, -16.2, 3, 2, 2)], "mandibula"),
        "tongue": ("jaw", (0, 0, -2), (0, 0, 0), [(-1.5, -.5, -10, 3, 1, 10)], "lengua"),
        "throat": ("jaw", (0, 1.4, -1), (0, 0, 0), [(-2.5, 0, -7, 5, 2, 8)], "papada"),
        "teeth": ("head", (0, 1.8, 0), (0, 0, 0), dientes(2.3, ((-4.6, 1), (-5.9, 1), (-7.2, 1), (-8.5, 1), (-9.8, 2), (-11.1, 2), (-12.4, 1), (-13.7, 1)), 0) + dientes(1.4, ((-16.6, 1),), -.4), "diente"),
        "teeth2": ("jaw", (0, 0, 0), (0, 0, 0), dientes(1.8, ((-6.6, 1), (-7.9, 1), (-9.2, 1), (-10.5, 1), (-11.8, 1), (-13.1, 1), (-14.4, 1)), .2, True), "diente"),
        "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-3.8, -4, -5.5, 1, 2, 2), (2.8, -4, -5.5, 1, 2, 2)], "ojo"),
        # Los párpados duermen adentro de la ceja y bajan para pestañear.
        "lids": ("head", (0, 0, 0), (0, 0, 0), [(-3.95, -5.98, -5.7, 1, 2, 3), (2.95, -5.98, -5.7, 1, 2, 3)], "parpado"),
        **pata_completa("arm", "body", (-4.6, 1, -4.5), 8, 8, (4, 3), (2, 3, 4, 4, 2)),
        **pata_completa("leg", "b1", (-4.2, -.5, 9.5), 9, 9, (5, 3), (2, 3, 4, 5, 3))}
    return quieto(p, PATAS)


PARDO = (98, 56, 42)
OXIDO, NOCHE, ARENA, CREMA, CORAL = (142, 78, 46), (62, 36, 34), (206, 164, 108), (226, 196, 146), (196, 98, 52)


def piel(i):
    z, k, cara, (px, py, pz) = i["zona"], i["k"], i["cara"], i["p"]; x, y = i["x"], i["y"]; r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .3, py * .3, pz * .3, 9)
    if z == "diente": return (236, 228, 204), .12 * (1 - k)
    if z == "garra": return (52, 42, 40), .1 if cara == "up" else 0
    if z == "lengua": return (176, 82, 84), -.16 if x == i["cw"] // 2 and cara == "up" else 0
    if z == "ojo":
        if cara not in ("west", "east"): return (40, 26, 22), 0
        adelante = x == (1 if cara == "west" else 0)
        return ((22, 14, 14, 255) if adelante and y == 1 else (255, 236, 170, 255) if adelante else (232, 164, 44, 255) if y == 0 else (190, 112, 30, 255)), 0
    if z == "parpado": return PARDO, .1
    # Escamas: hileras corridas, con el borde de atrás en sombra. Más grandes en el lomo.
    largo, alto = (y, x) if cara in ("up", "down") else (x, y)
    escama = -.075 if (largo + (alto // 2 % 2)) % 3 == 0 else .03 if (largo + (alto // 2 % 2)) % 3 == 1 and alto % 2 == 0 else 0
    luz = escama + (r - .5) * .07 + (g - .5) * .16
    if z in ("pata", "pie"):
        lejos = (py - 10) / 14
        if z == "pie": return PARDO, luz - .02
        # Se oscurece hacia la mano, con un par de anillos suaves.
        return (PARDO if lejos > .62 + .5 * (g - .5) or s(py * .95 + g * 4) > .8 else ARENA if i["N"][0] * px < 0 and i["N"][1] > -.3 and lejos < .5 else OXIDO), luz
    if z in ("cabeza", "mandibula", "papada"):
        lx, ly, lz = i["local"]
        if z == "papada": return CORAL if (int(lz) % 2 == 0) else CREMA, luz
        if z == "mandibula":
            if cara == "up": return (150, 72, 74), luz
            return (CREMA if k > .3 else ARENA), luz - (.12 if y == 0 and cara != "down" else 0)
        if cara == "down": return (164, 84, 82), luz + (.08 if y % 2 else 0)            # paladar
        if cara in ("west", "east"):
            if lz < -15.4 and -3.2 < ly < -2: return (24, 16, 16, 255), 0                # narina
            linea = -3.2 + (lz + 5) * -.06                                               # antifaz: del hocico al cuello, pasando por el ojo
            if abs(ly - linea) < (1.35 if lz > -8 else .8) and lz > -13.5: return NOCHE, luz
            if ly > .6: return CREMA, luz + (-.1 if int(lz) % 2 else .06)                # labio
            if ly > linea + 1: return ARENA if ly > -.6 else CORAL, luz
        if cara == "up" and (abs(lx) < 1.1 or lz > -1.5): return NOCHE, luz + .04
        return OXIDO, luz
    # Tronco y cola: lomo oscuro, bandas que bajan afinándose y vientre claro.
    borde = .74 + .1 * (g - .5); banda = (s(pz * .62 + (g - .5) * 2.6) + 1) / 2; hasta = .16 + .62 * banda ** 2.2
    if cara == "down" and k > .5 or k > borde and cara != "up": return CREMA, luz - .04
    if k < hasta * (1 if pz < 14 else 1.35) and not cara == "down": return NOCHE, luz + .05
    if abs(k - hasta) < .1: return CORAL, luz
    return (ARENA if k > borde - .13 else OXIDO), luz


def animar(p):
    cola = ("b2", "b3", "b4", "b5", "b6", "b7")
    def cuerpo(giro, rebote, rolido, baja, mece, cab=0.0, boca=0.0):
        def f_(f):
            # Mano derecha y pata izquierda pisan en f = 0: ese hombro y esa cadera están adelantados, y el lomo se arquea.
            w = c(TAU * (f - .02)); doble = c(2 * TAU * (f - .09)); pecho = -giro * w; r = {
                "body.p": (-rolido * 9 * s(TAU * f), baja + rebote * doble, 0), "body.r": (.02 * c(2 * TAU * (f - .2)) + cab, pecho, rolido * s(TAU * f)),
                "b1.r": (-cab * .8 + .025 * c(2 * TAU * (f - .3)), 1.75 * giro * w, -rolido * 1.6 * s(TAU * f)),
                # El cuello deshace el giro del pecho: la cabeza va firme, con la vista fija.
                "f1.r": (-cab * .6 - .03 * c(2 * TAU * (f - .22)), -pecho * .55, -rolido * .5 * s(TAU * f)), "f2.r": (0, -pecho * .4, 0),
                "head.r": (-cab * .3 + .04 * c(2 * TAU * (f - .28)), .05 * giro * w, -rolido * .4 * s(TAU * f)), "jaw.r": (boca + .02 * (1 + doble), 0, 0), "throat.p": (0, .25 * s(TAU * f), 0)}
            for i, h in enumerate(cola): r[f"{h}.r"] = (.022 * c(2 * TAU * (f - .3 - .06 * i)) - (.03 if i < 2 else 0), -mece * (.55 + .17 * i) * c(TAU * (f - .1 - .1 * i)), 0)
            return r
        return f_
    diag = {"r_arm": 0, "l_leg": .06, "l_arm": .5, "r_leg": .56}
    A = {"walk": marcha(p, PATAS, VELOCIDAD, .756, .55, 3.6, diag, cuerpo(.17, .4, .045, .3, .2)),
         "run": marcha(p, PATAS, VELOCIDAD * 2, .58, .36, 5.2, diag, cuerpo(.24, .85, .05, 1.0, .24, .05, .16), .95)}

    # Quieto: respira, cambia el peso de lado, olfatea, mira y pestañea. Los pies no se mueven del lugar.
    d = 9.0
    def curva(pts, f):
        for (t0, a), (t1, b) in zip(pts, pts[1:]):
            if f * d <= t1: k = (f * d - t0) / (t1 - t0); k = k * k * (3 - 2 * k); return a + (b - a) * k
        return pts[-1][1]
    mira = ((0, 0), (1.6, 0), (2.1, .5), (3.6, .46), (4.1, 0), (6.2, 0), (6.7, -.42), (8, -.4), (8.6, 0), (9, 0)); alza = ((0, 0), (1.7, 0), (2.2, -.1), (3.6, -.08), (4.2, .16), (5.8, .18), (6.6, 0), (9, 0)); peso = ((0, 0), (1.8, 0), (2.8, 1), (4, 1), (5, -.2), (6.4, -.2), (7.2, -1), (8.2, -1), (9, 0))
    def idle(f):
        aire = s(TAU * 3 * f); w = curva(peso, f); g = curva(mira, f); a = curva(alza, f); olfa = s(TAU * 27 * f) if .5 < f < .63 else 0
        r = {"body.p": (w * .8, -.22 * aire + .15 * abs(w), 0), "body.r": (.008 * aire, -.05 * g, .035 * w), "b1.r": (-.006 * aire, .05 * w, -.02 * w), "f1.r": (a * .8 + .012 * aire, g * .4, 0), "f2.r": (a * .5, g * .3, 0),
             "head.r": (a * .25 + .03 * olfa, g * .45, g * .12), "jaw.r": (.02 + .03 * max(0, olfa), 0, 0), "throat.p": (0, .35 * max(0, aire) + .25 * abs(olfa), 0)}
        for i, h in enumerate(cola): r[f"{h}.r"] = (0, .05 * s(TAU * f - .5 * i) + .04 * i / 5 * s(TAU * 2 * f - .8 * i) + .05 * w, 0)
        return r
    A["idle"] = mover(p, PATAS, d, True, idle, n=108)
    guino = lambda t: [(t, (0, 0, 0), SUAVE), (t + .07, (0, 2, 0), SUAVE), (t + .13, (0, 2, 0), SUAVE), (t + .24, (0, 0, 0), SUAVE)]
    A["idle"]["huesos"]["lids"] = {"p": [(0, (0, 0, 0), RECTO)] + [k for t in (1.7, 4.3, 4.65, 7.0) for k in guino(t)] + [(d, (0, 0, 0), RECTO)]}

    # Mordida: recoge el cuello, cierra en 0,17 s y sacude lo que agarró. No toca el cuerpo ni las patas, así se suma a la carrera.
    A["attack"] = golpe(.62, {
        "f1.p": [(0, (0, 0, 0)), (.08, (0, -.3, 1.2)), (.17, (0, .4, -2.6), SALE), (.4, (0, .3, -1.6)), (.62, (0, 0, 0))],
        "f1.r": [(0, (0, 0, 0)), (.08, (-.3, 0, 0)), (.17, (.3, 0, 0), ENTRA), (.27, (.24, .2, 0)), (.38, (.2, -.2, 0)), (.47, (.12, .1, 0)), (.62, (0, 0, 0))],
        "f2.r": [(0, (0, 0, 0)), (.08, (-.2, 0, 0)), (.17, (.16, 0, 0), ENTRA), (.27, (.12, .2, 0)), (.38, (.1, -.2, 0)), (.62, (0, 0, 0))],
        "head.r": [(0, (0, 0, 0)), (.08, (-.25, 0, 0)), (.17, (-.18, 0, 0)), (.27, (-.12, .22, .24)), (.38, (-.1, -.22, -.24)), (.47, (-.05, .1, .1)), (.62, (0, 0, 0))],
        "jaw.r": [(0, (0, 0, 0)), (.1, (.95, 0, 0), SALE), (.17, (.1, 0, 0), ENTRA), (.47, (.12, 0, 0)), (.62, (0, 0, 0))],
        "lids.p": [(0, (0, 0, 0)), (.12, (0, 0, 0)), (.17, (0, 2, 0)), (.42, (0, 2, 0)), (.55, (0, 0, 0))]})

    # Amenaza: se agranda, abre la boca, infla la papada y bufa balanceando la cabeza.
    m = lambda *t: [(q[0], q[1:4], q[4] if len(q) > 4 else SUAVE) for q in t]
    A["warn"] = golpe(1.6, {
        "f1.r": m((0, 0, 0, 0), (.16, .12, 0, 0), (.38, -.34, 0, 0, REBOTE), (.8, -.3, .14, 0), (1.2, -.3, -.14, 0), (1.6, 0, 0, 0)), "f2.r": m((0, 0, 0, 0), (.38, -.2, 0, 0, REBOTE), (.8, -.18, .14, 0), (1.2, -.18, -.14, 0), (1.6, 0, 0, 0)),
        "head.r": m((0, 0, 0, 0), (.16, .1, 0, 0), (.38, .22, 0, 0), (.8, .24, .1, .1), (1.2, .24, -.1, -.1), (1.6, 0, 0, 0)),
        "jaw.r": m((0, 0, 0, 0), (.16, 0, 0, 0), (.36, .72, 0, 0, SALE), (.6, .62, 0, 0), (.8, .72, 0, 0), (1.0, .62, 0, 0), (1.25, .68, 0, 0), (1.45, .05, 0, 0, ENTRA), (1.6, 0, 0, 0)),
        "tongue.r": m((0, 0, 0, 0), (.36, -.22, 0, 0), (.8, -.14, 0, 0), (1.25, -.22, 0, 0), (1.45, 0, 0, 0)), "throat.p": m((0, 0, 0, 0), (.38, 0, 1.4, 0, REBOTE), (.6, 0, .9, 0), (.8, 0, 1.4, 0), (1.0, 0, .9, 0), (1.25, 0, 1.3, 0), (1.6, 0, 0, 0)),
        **{f"{h}.r": m((0, 0, 0, 0), (.3 + .04 * i, -.07 if i < 2 else 0, .2, 0), (.62 + .04 * i, -.07 if i < 2 else 0, -.22, 0), (.96 + .04 * i, -.05 if i < 2 else 0, .2, 0), (1.6, 0, 0, 0)) for i, h in enumerate(cola)}})
    return A


FORMA = dict(tam=(256, 256), escala=.58, partes=partes(), piel=piel, zonas={})
