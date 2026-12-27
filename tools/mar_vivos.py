"""Los cuatro animales del mar, versión detallada: goniatite, nautiloideo recto, trilobite y el tiburón del yunque.

Reemplazan a los que define mar.py, con los mismos nombres de animaciones. La anatomía sale de fósiles; los colores, casi nunca:
las bandas del nautiloideo sí se inspiran en conchas rectas que conservaron su dibujo.
"""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import ruido
import acuaticos as A_, artropodos as B_, cretacico as C_
from acuaticos import cuerpo, tramo, par, lamina, paleta, ojos, boca, dientes, nadar, ciclo, remera, vela_tiburon

s, c = math.sin, math.cos
m0 = (0, 0, 0)

# ---------- Stethacanthus ----------
# Hocico corto, ojos grandes bajo una visera de cartílago y aletas pares chicas. El macho lleva el "cepillo": una espina que sostiene una chapa de dentículos que apuntan para adelante,
# con otro parche en la cabeza que apunta para atrás. De cada pectoral sale un látigo.
p = cuerpo(13, -12, (10, 12, 13), [(10, 12, 8, 0), (9, 10, 8, 0), (7, 8, 8, -.1), (5, 6, 8, -.2), (3, 4, 7, -.3)])
p |= {"head": ("body", (0, 0, -6), m0, [(-5, -5, -6, 10, 9, 7), (-4, -5.8, -5, 8, 2, 6), (-4.5, -4, -9, 9, 7, 4), (-3.5, -3, -11, 7, 5, 3), (-5.6, -4.4, -7.6, 11, 1, 5)], "cabeza"), "eyes": ojos(4.6, -3.4, -7.8, 3), **boca(7, 2, 10, 2.8, 0, 8),
      "teeth": ("head", (0, 2.6, 0), m0, dientes(3, ((-9.8, 1), (-8.4, 2), (-7, 1), (-5.6, 2), (-4.2, 1)), 0) + [(-1.4, 0, -10.6, 1, 1, 1), (.4, 0, -10.6, 1, 1, 1)], "diente"),
      "cap": ("head", (0, -5.8, 0), m0, [(x - .5 + (j % 2) * .8 - .4, -.8, -4.6 + 1.5 * j, 1, 1, 1) for j in range(4) for x in (-2.6, -.9, .8, 2.5)], "espina"),
      "brush": ("body", (0, -5, -3), (-.05, 0, 0), [(-1, -3, -1, 2, 5, 6), (-1.5, -6, .4, 3, 4, 7), (-1, -8.4, 1.4, 2, 3, 10), (-.5, -7, -1.4, 1, 7, 2)], "extra"),
      "anvil": ("brush", (0, -8.4, 6), (.06, 0, 0), [(-3.5, -1.4, -6, 7, 2, 13), (-4.5, -1, -4, 9, 1, 10), (-2.5, -1.7, -7, 5, 2, 2)], "extra"),
      "rasps": ("anvil", (0, -2.2, 0), (-.0, 0, 0), [(x - .5 + (j % 2) * .8 - .4, -.2, -5.6 + 1.5 * j, 1, 1, 1) for j in range(8) for x in (-3, -1, 1, 3)], "espina"),
      "d2": lamina("b2", (0, -4.4, 1), 8, 8, True, -.1), "caudal": lamina("b5", (0, 0, 4), 26, 14, None, .04),
      **paleta("fin", "body", (-4.6, 4, -4), (0, .3, -.3), 11, 7), **paleta("pelvic", "b2", (-3.6, 3.8, 2), (0, .45, -.45), 6, 5),
      "claspers": ("b2", (0, 4.4, 6), (.12, 0, 0), [(-3, 0, 0, 1, 1, 6), (2, 0, 0, 1, 1, 6)], "extra")}
p |= {q: v for l, sg in (("r", 1), ("l", -1)) for q, v in {f"{l}_whip": ("body", (-sg * 6.4, 5, 0), (0, sg * .3, 0), [(-.5, -.5, 0, 1, 1, 9)], "extra"), f"{l}_whip2": (f"{l}_whip", (0, 0, 8.6), (0, -sg * .1, 0), [(-.5, -.5, 0, 1, 1, 9)], "extra")}.items()}
def extra_steth(i, g, r):
    h = i["hueso"]
    if "whip" in h or h == "claspers": return (72, 82, 92), (.08 if i["cara"] == "up" else 0)
    if h == "anvil": return ((206, 176, 132) if r > .35 else (150, 112, 82)), (.1 if i["cara"] == "up" else -.05)
    return ((122, 106, 96) if i["k"] < .4 else (92, 98, 104)), (-.12 if (i["y"] + i["x"]) % 4 == 0 else 0) + (g - .5) * .2
colmena = lambda u, v: (abs(v) > .12 and .5 * abs(v) ** 1.1 <= u <= .4 + .6 * abs(v) ** .85) or (abs(v) <= .12 and u < .45)
def anim_steth(p):
    lat = lambda f, a: {k: v for l, sg, q in (("r", 1, 0), ("l", -1, 1.1)) for k, v in {f"{l}_whip.r": (.12 * s(TAU * f + q), sg * .16 * a * s(TAU * f + q - .6), 0), f"{l}_whip2.r": (.1 * s(TAU * f + q - .8), sg * .24 * a * s(TAU * f + q - 1.5), 0)}.items()} | {"brush.r": (0, 0, .03 * a * s(TAU * f - .5))}
    return nadar(p, dict(dur=1.3, a0=.05, a1=.58, exp=1.7, vueltas=.8, remo=.12, pliega=.35, mordida=(.5, .8, 2.2)), lat)
A_.sumar("Stethacanthus", (256, 256), .45, p, dict(base=(92, 106, 116), osc=(52, 62, 74), panza=(222, 220, 208), claro=(142, 154, 158), acento=(116, 122, 112), iris=(190, 210, 120), aleta=(74, 86, 98), borde=(40, 48, 58), espina=(236, 214, 168), ojo=(0, 0, 0, 3), nariz=((-10.4, -1.2),), agallas=(-5, 5, -3, 2.6), extra=extra_steth,
    dib=lambda k, z, g, r, x: "osc" if g > .6 and k < .55 else "acento" if r > .84 and k < .5 else None, formas={"d2": vela_tiburon(), "caudal": colmena, "fin": remera, "pelvic": remera}), anim_steth)


# ---------- cefalópodos ----------
def corona(n, y, z, L, radio, hacia, padre="head", abre=.3):
    """Diez brazos de tres tramos alrededor de la boca, sin ventosas. hacia: -1 si salen adelante, 1 si salen atrás."""
    p = {}
    for i in range(n):
        a = TAU * (i + .5) / n; x, yy = radio * c(a), radio * .85 * s(a); l = [q + (1 if i % 3 == 0 else 0) for q in L]; q0 = padre
        for j, letra in enumerate("atu"):
            g = 2 if j == 0 and sum(L) > 13 else 1; e = l[j]; h = f"{letra}{i + 1}"
            p[h] = (q0, (x, y + yy, z) if j == 0 else (0, 0, hacia * (l[j - 1] - .3)), (-hacia * abre * s(a) * (1, .1, -.7)[j], hacia * abre * c(a) * (1, .1, -.7)[j], 0), [(-g / 2, -g / 2, 0 if hacia > 0 else -e, g, g, e)], "extra"); q0 = h
    return p


def chorro(p, n, g, D, amp, tiron, vueltas=1):
    """Los brazos ondulan de a uno; el cuerpo avanza a los tirones: junta agua despacio y la suelta de golpe por el sifón."""
    def cuadro(f):
        x = f * vueltas % 1; suelta = s(math.pi * min(1, x / .35)) if x < .35 else 0; junta = s(math.pi * (x - .35) / .65) if x >= .35 else 0
        r = {"body.p": (0, .5 * s(TAU * f), tiron * (junta - suelta * 1.4)), "body.r": (.05 * s(TAU * f + 1), .03 * s(TAU * f), .03 * s(TAU * f + 2)), "head.p": (0, 0, -g * (.8 * suelta - .4 * junta)), "siphon.r": (.3 * suelta - .1, .12 * s(TAU * f), 0)}
        for i in range(n):
            a = TAU * (i + .5) / n
            for j, l in enumerate("atu"): w = amp * (1 + .5 * j) * s(TAU * f * vueltas + 2 * a - .9 * j) - .35 * suelta * tiron / 2 * (j == 0); r[f"{l}{i + 1}.r"] = (-g * s(a) * w, g * c(a) * w, .1 * amp * s(TAU * f + a))
        return r
    return ciclo(p, D, 32, cuadro)


# Goniatite: concha en espiral muy cerrada, más bien panzona. Se le pintan la línea en zigzag que separa las cámaras y las rayas de crecimiento.
p = {"body": ("root", (0, 10, -2), m0, [(-4, -11, -4, 8, 22, 8), (-4, -10, -7, 8, 20, 14), (-4, -7, -10, 8, 14, 20), (-4, -4, -11, 8, 8, 22), (-5.5, -9, -3, 11, 18, 6), (-5.5, -7, -6, 11, 14, 12), (-5.5, -3, -9, 11, 6, 18), (-6, -5, -2, 12, 10, 4), (-6, -2, -5, 12, 4, 10)], "extra"),
     "mouth": ("body", (0, 4, 8), (-.25, 0, 0), [(-5, -5, -1, 10, 10, 4), (-5.5, -4, 1.6, 11, 8, 2), (-4, -5.6, 1.4, 8, 11, 2)], "extra"),
     "head": ("mouth", (0, 0, 2.4), (.1, 0, 0), [(-3.5, -3.5, -2, 7, 7, 5), (-3, -3, 2.4, 6, 6, 2)], "extra"), "eyes": ("head", m0, m0, [(-4.4, -2.6, -.6, 2, 3, 3), (2.4, -2.6, -.6, 2, 3, 3)], "ojo"),
     "siphon": ("head", (0, 3, 1), (.35, 0, 0), [(-1.5, -1, 0, 3, 2, 3), (-1, -.7, 2.6, 2, 2, 2)], "extra"), **corona(10, 0, 3.6, (4, 4, 3), 2.1, 1)}
def extra_goni(i, g, r):
    h, cara = i["hueso"], i["cara"]; x, y, z = i["local"]
    if h == "body":
        rr, a = math.hypot(y, z), math.atan2(y, z); luz = (r - .5) * .1
        if cara in ("east", "west"):
            if rr < 2.2: return (74, 44, 38), 0
            if rr < 3.4: return (150, 92, 62), luz
        # Línea en zigzag que se repite cámara por cámara: en los costados va del ombligo al borde, y en el lomo cruza de lado a lado.
        lado = cara in ("east", "west"); u = rr * .42 if lado else x * .3; k = (a / TAU * 9 + .32 * abs(u % 2 - 1)) % 1
        if k < (.22 if lado else .18): return (118, 64, 48), luz
        return ((228, 194, 142) if g < .55 else (214, 172, 118)), luz + .1 * (k - .5) + (.06 if cara == "up" else 0)
    if h == "mouth": return ((246, 230, 198) if i["caja"] else (206, 150, 98)), (r - .5) * .1
    if h == "siphon": return (232, 158, 138), .05
    if h == "head": return ((214, 122, 104) if r > .3 else (170, 78, 76)), (g - .5) * .2
    return ((226, 142, 118) if int(abs(z)) % 2 else (188, 92, 84)), (.1 if h[0] == "u" else 0)
def anim_goni(p):
    A = {"swim": chorro(p, 10, 1, 1.6, .16, 1.6), "run": chorro(p, 10, 1, .55, .1, 3.0), "idle": chorro(p, 10, 1, 4.0, .22, .4)}
    # Se mete entero: los brazos se juntan, entran en la concha y queda hamacándose.
    def cerrado(f):
        r = {"body.r": (.12 * s(TAU * f), 0, .1 * s(TAU * f + 1)), "body.p": (0, .3 * s(TAU * f), 0), "head.p": (0, -.4, -9), "head.r": m0, "siphon.p": (0, -2.5, -1)}
        for i in range(10):
            a = TAU * (i + .5) / 10
            for j, l in enumerate("atu"): r[f"{l}{i + 1}.r"] = (s(a) * .3 * (1, .1, -.7)[j], -c(a) * .3 * (1, .1, -.7)[j], 0)
            r[f"t{i + 1}.p"] = (0, 0, -3); r[f"u{i + 1}.p"] = (0, 0, -2.6)
        return r
    return A | {"hide": ciclo(p, 2.6, 26, cerrado)}
A_.sumar("Goniatite", (256, 128), .2, p, dict(iris=(238, 214, 120), ojo=(0, 0, 0, 3), extra=extra_goni, formas={}, base=(0, 0, 0), osc=(0, 0, 0), panza=(0, 0, 0), claro=(0, 0, 0), aleta=(0, 0, 0)), anim_goni)

# Nautiloideo recto, al estilo del Rayonnoceras: dos metros de cono, acostado en el agua porque llenaba de mineral las cámaras de atrás. No lleva la capucha del nautilus.
p = {"body": ("root", (0, 11, -20), m0, C_.tubo([(15, 15, 3, 0), (14, 14, 7, 0), (13, 13, 7, 0), (12, 12, 7, 0), (10, 10, 7, 0), (9, 9, 7, 0), (7, 7, 7, 0), (5, 5, 6, 0), (3, 3, 6, 0), (1, 1, 4, 0)], 0), "extra"),
     "head": ("body", (0, 0, 1), m0, [(-5, -5, -6, 10, 10, 7), (-4.5, -4.5, -8, 9, 9, 3), (-5.5, -3, -4, 11, 6, 5)], "extra"), "eyes": ("head", m0, m0, [(-6.4, -2, -5.4, 2, 4, 4), (4.4, -2, -5.4, 2, 4, 4)], "ojo"),
     "siphon": ("head", (0, 5, -3), (-.25, 0, 0), [(-2, -1.5, -4, 4, 3, 5), (-1.5, -1, -6, 3, 2, 3)], "extra"), **corona(10, 0, -7.4, (6, 6, 5), 3.2, -1, abre=.26)}
def extra_orto(i, g, r):
    h, cara = i["hueso"], i["cara"]; x, y, z = i["local"]; luz = (r - .5) * .1
    if h == "body":
        if z < 2: return (244, 230, 200), luz
        a = math.atan2(y, x); k = (z + 2.4 * abs((a / TAU * 6) % 1 * 2 - 1)) % 7
        if y > 0 and abs(a - math.pi / 2) < .7: return (238, 222, 188), luz        # la panza, lisa y clara
        return ((132, 66, 46) if k < 2.4 else (190, 122, 78) if k < 3.2 else (236, 214, 172)), luz + (-.1 if int(z) % 7 == 0 else 0)
    if h == "siphon": return (232, 170, 142), .05
    if h == "head": return ((206, 138, 112) if r > .32 else (150, 84, 78)), (g - .5) * .2 + (-.05 if y > 2 else .04)
    return ((222, 160, 130) if int(abs(z) / 1.5) % 2 else (166, 92, 82)), (.08 if h[0] == "u" else 0)
def anim_orto(p):
    A = {"swim": chorro(p, 10, -1, 2.2, .14, -1.8), "run": chorro(p, 10, -1, .8, .09, -3.2), "idle": chorro(p, 10, -1, 4.6, .2, -.5)}
    # Abre la corona como una flor y la cierra de golpe sobre la presa.
    g = {}
    for i in range(10):
        a = TAU * (i + .5) / 10; x, y = s(a), -c(a)
        for j, l in enumerate("atu"): g[f"{l}{i + 1}.r"] = [(0, m0), (.2, (x * (.5, .3, .1)[j], y * (.5, .3, .1)[j], 0), SALE), (.34, (x * (-.3, -.25, -.4)[j], y * (-.3, -.25, -.4)[j], 0), ENTRA), (.55, (x * (-.3, -.3, -.5)[j], y * (-.3, -.3, -.5)[j], 0)), (.8, m0)]
    A["attack"] = golpe(.8, {**g, "head.p": [(0, m0), (.2, (0, 0, 1.5)), (.34, (0, 0, -3), ENTRA), (.8, m0)], "body.p": [(0, m0), (.2, (0, 0, 2)), (.34, (0, 0, -4), ENTRA), (.8, m0)]}); return A
A_.sumar("Orthocone", (256, 128), .4, p, dict(iris=(236, 206, 110), ojo=(0, 0, 0, 4), extra=extra_orto, formas={}, base=(0, 0, 0), osc=(0, 0, 0), panza=(0, 0, 0), claro=(0, 0, 0), aleta=(0, 0, 0)), anim_orto)


# ---------- Trilobite ----------
def trilobite():
    """Ditomopyge: escudo con dos puntas cortas, ojos grandes en medialuna, nueve segmentos sueltos y una cola fundida con muchos anillos."""
    p = {}; lista = {}; anchos = [19, 19, 19, 19, 18, 18, 17, 16, 15]
    for i, w in enumerate(anchos):
        n = "body" if i == 0 else f"b{i}"; padre = "root" if i == 0 else "body" if i == 1 else f"b{i - 1}"
        p[n] = (padre, (0, 20.4, -8) if i == 0 else (0, 0, 2), m0, [(-3, -3.6, 0, 6, 2, 2), (-w / 2 + 2.5, -2, 0, w - 5, 2, 2), (-w / 2, -1.2, 0, 3, 2, 2), (w / 2 - 3, -1.2, 0, 3, 2, 2), (-w / 2 + 3, -1.6, 1.2, w - 6, 1, 2), (-2.5, -3, 1.2, 5, 1, 2)], "placa")
        lista[f"leg{i}"] = dict(padre=n, cadera=(-2.6, .4, 1), tramos=(5, 4), grosor=(1, 1), pie=(-w / 2 - .4 + 1.2, -7 + 2 * i), junta=True)
    p["head"] = ("body", (0, 0, .4), (.03, 0, 0), [(-10, -1.2, -6, 20, 2, 6), (-8.5, -1.3, -8, 17, 2, 3), (-6, -1.4, -9.4, 12, 2, 2), (-7.5, -2.4, -6.4, 15, 2, 6), (-3.5, -4, -7.4, 7, 3, 7), (-3, -3.4, -8.6, 6, 2, 2), (-4, -3.4, -1, 8, 2, 1), (-10, -.8, -.4, 2, 1, 4), (8, -.8, -.4, 2, 1, 4)], "escudo")
    p["eyes"] = ("head", m0, m0, [(-6.4, -3.9, -5.2, 2, 2, 4), (4.4, -3.9, -5.2, 2, 2, 4)], "ojo")
    p["pyg"] = ("b8", (0, 0, 2), (-.04, 0, 0), [(-7, -1.8, 0, 14, 2, 4), (-6, -1.5, 3.8, 12, 2, 2), (-4, -1.2, 5.6, 8, 2, 2), (-2.5, -3, 0, 5, 2, 5), (-1.5, -2.4, 4.8, 3, 1, 2)], "cola")
    for l, sg in (("r", 1), ("l", -1)): p[f"{l}_feeler"] = ("head", (-sg * 2, .6, -8.6), (.12, sg * .4, 0), [(-.5, -.5, -6, 1, 1, 6)], "antena"); p[f"{l}_feeler2"] = (f"{l}_feeler", (0, 0, -5.8), (-.15, sg * .2, 0), [(-.5, -.5, -6, 1, 1, 6)], "antena")
    ps = B_.patas(p, lista); return B_.parar(p, ps), ps


def anim_trilo(p, ps, vel):
    ant = lambda f, v, a: {k: w for l, sg, q in (("r", 1, 0), ("l", -1, .35)) for k, w in {f"{l}_feeler.r": (a * .5 * s(TAU * (v * f + q)), sg * a * s(TAU * (v * f + q + .2)), 0), f"{l}_feeler2.r": (a * .7 * s(TAU * (v * f + q - .15)), sg * a * .8 * s(TAU * (v * f + q)), 0)}.items()}
    # Las patas pisan en olas que corren de atrás hacia adelante.
    fases = {q: (int(q[5:]) * .13 + (.5 if q[0] == "l" else 0)) % 1 for q in ps}
    anda = lambda v: lambda f: {"body.p": (0, .15 * s(TAU * 2 * f), 0), "head.r": (.03 * s(TAU * f), .03 * s(TAU * f), 0), **{f"b{i}.r": (.02 * s(TAU * f - .6 * i), .015 * s(TAU * f - .5 * i), 0) for i in range(1, 9)}, "pyg.r": (.03 * s(TAU * f - 5), 0, 0), **ant(f, 1, .16)}
    A = {"walk": B_.marcha(p, ps, vel, 6, .6, 1.6, fases, anda(1)), "run": B_.marcha(p, ps, vel * 2, 6.6, .5, 1.8, fases, anda(1))}
    escarba = lambda f, q, x, z: (x + (.8 if x < 0 else -.8) * max(0, s(TAU * 6 * f + int(q[5:]))) * (int(q[5:]) < 3), z, .9 * max(0, s(TAU * 6 * f + int(q[5:]))) * (int(q[5:]) < 3))
    A["idle"] = B_.mover(p, ps, 6.0, True, lambda f: {"body.p": (0, .12 * s(TAU * 2 * f), 0), "head.r": (.04 * s(TAU * 2 * f), .1 * s(TAU * f), 0), "pyg.r": (.05 * s(TAU * f), 0, 0), **ant(f, 5, .22)}, escarba, 60)
    # Se enrosca: cada segmento gira un poco hasta que la cola tapa la cara de abajo y no queda ni una pata a la vista.
    T = .4; g = -.36; H = {f"b{i}.r": [(0, m0), (T, (g, 0, 0), ENTRA)] for i in range(1, 9)} | {"pyg.r": [(0, m0), (T, (g - .1, 0, 0), ENTRA)], "head.r": [(0, m0), (T, (.42, 0, 0), ENTRA)], "body.r": [(0, m0), (T, (.75, 0, 0))], "body.p": [(0, m0), (T * .5, (0, -6, 0), SALE), (T, (0, -4.6, 4))]}
    for l, sg in (("r", 1), ("l", -1)):
        H |= {f"{l}_leg{i}.r": [(0, m0), (T * .7, (0, 0, -sg * .95))] for i in range(9)} | {f"{l}_leg{i}b.r": [(0, m0), (T * .7, (0, 0, -sg * 1.25))] for i in range(9)} | {f"{l}_leg{i}.p": [(0, m0), (T * .7, (sg * .8, -.4, 0))] for i in range(9)}
        H |= {f"{l}_feeler.r": [(0, m0), (T * .6, (.1, -sg * .3, 0))], f"{l}_feeler.p": [(0, m0), (T * .6, (0, -.6, 8))], f"{l}_feeler2.p": [(0, m0), (T * .6, (0, 0, 5.4))]}
    A["curl"] = golpe(T, H); return A


_p, _ps = trilobite(); V = 704 * .11 ** 2 / .2
def placa(i, g, r):
    x, y, z = i["local"]
    if i["caja"] > 3: return "hondo"
    if z > 1: return "osc"
    return "claro" if i["caja"] == 0 or i["cara"] == "up" and abs(abs(x) - 4.5) < .6 else "acento" if i["caja"] > 1 else None
B_.sumar("Trilobite", (128, 128), .2, _p, {"placa": dict(c=(142, 112, 82), osc=(86, 64, 50), claro=(200, 166, 118), acento=(120, 92, 68), hondo=(58, 42, 36), panza=(196, 160, 122), dib=placa),
    "escudo": dict(c=(128, 98, 74), osc=(82, 60, 48), claro=(184, 150, 110), panza=(190, 152, 116), grano=.18, dib=lambda i, g, r: "claro" if i["caja"] == 4 and i["cara"] == "up" and g < .5 else "osc" if i["caja"] in (0, 1, 2) and i["cara"] == "up" and abs(abs(i["local"][0]) - 8.2) < .6 else None),
    "cola": dict(c=(136, 106, 78), osc=(88, 66, 52), claro=(188, 154, 112), panza=(190, 152, 116), dib=lambda i, g, r: "osc" if int(i["local"][2] * 1.0 + 20) % 2 and i["cara"] == "up" else "claro" if i["caja"] > 2 else None),
    "pata": dict(c=(206, 158, 116)), "tarso": dict(c=(176, 122, 92)), "antena": dict(c=(214, 150, 110), dib=lambda i, g, r: (164, 98, 78) if int(abs(i["local"][2])) % 2 else None), "ojo": lambda i: (((92, 74, 96) if (i["x"] + i["y"]) % 2 else (40, 30, 42)), .1 if i["cara"] == "up" else 0)}, lambda p: anim_trilo(p, _ps, V))
