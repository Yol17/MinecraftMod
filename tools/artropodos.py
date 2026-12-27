"""Los artrópodos del Carbonífero, versión detallada: milpiés gigante, arañas, escorpiones de agua e insectos.

Cada pata tiene una coxa que gira hacia los costados y tramos que se doblan en su plano, así que nunca se retuercen.
Los datos de anatomía salen de fósiles; los colores, no: no se conocen.
"""
import math
import numpy as np
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import armazon, angulos, ciclo_pie, rot, ruido
from tetrapodos import curva, saltos

s, c = math.sin, math.cos


# ---------- patas ----------
def patas(p, lista):
    """lista: {nombre: dict(padre, cadera, tramos, grosor, pie, caida, junta, copias)}, del lado derecho (-x). Agrega los huesos y devuelve las dos manos."""
    r = {}
    for n, d in lista.items():
        for l, sg in (("r", 1), ("l", -1)):
            q = f"{l}_{n}"; hx, hy, hz = d["cadera"]; ts, gs = d["tramos"], d["grosor"]; zs = d.get("copias", (0,))
            r[q] = dict(d, cadera=(sg * hx, hy, hz), pie=(sg * d["pie"][0], d["pie"][1]), sg=sg)
            nombres = [q] + [f"{q}{j}" for j in "bcd"[:len(ts) - (1 if d.get("junta") else 0)]]
            r[q]["huesos"] = nombres; k = 0 if d.get("junta") else 1
            if k: p[q] = (d["padre"], (sg * hx, hy, hz), (0, 0, 0), [(-1.5 if gs[0] > 1 else -1, -gs[0] / 2, -gs[0] / 2, 3 if gs[0] > 1 else 2, gs[0], gs[0])], "pata")
            largo = 0
            for j, (L, g) in enumerate(zip(ts, gs)):
                padre = nombres[j + k - 1] if j + k else d["padre"]; piv = (-sg * largo, 0, 0) if j else ((0, 0, 0) if k else (sg * hx, hy, hz))
                cajas = [((-L - .3 if sg > 0 else -.3), -g / 2, z - g / 2 + .02 * j, L + 1, g, g) for z in zs]
                cajas = [(a if sg > 0 else -.7, *b) for a, *b in cajas]
                if j < d.get("puas", 0): cajas += [(-sg * (L * f_) - .5, g / 2 - .2, z - .5, 1, 2, 1) for z in zs for f_ in (.35, .75)]
                p[nombres[j + k]] = (padre, piv, (0, 0, 0), cajas, "pata" if j < len(ts) - 1 or len(ts) < 3 else "tarso"); largo = L
    return r


def resolver(p, d, R, P, x, z, alto):
    pa = d["padre"]; T = R[pa].T @ (np.array([x, 24 - alto, z]) - P[pa]) - d["cadera"]; sg = d["sg"]
    psi = math.atan2(T[2], -T[0]) if sg > 0 else math.atan2(-T[2], T[0]); rr = math.hypot(T[0], T[2]); y = T[1]
    a, b = d["tramos"][:2]; e = d["tramos"][2] if len(d["tramos"]) > 2 else 0; tau = d.get("caida", 1.35)
    u, v = rr - e * c(tau), y - e * s(tau); D = math.hypot(u, v); falta = max(0, D - (a + b) * .998); D = min(D, (a + b) * .998)
    base = math.atan2(v, u); A = math.acos(max(-1, min(1, (a * a + D * D - b * b) / (2 * a * D)))); t1 = base - A       # la rodilla, para arriba
    t2 = math.atan2(D * s(base) - a * s(t1), D * c(base) - a * c(t1)); t = [t1, t2 - t1] + ([tau - t2] if e else [])
    gira = [(0, 0, -sg * q) for q in t]
    if d.get("junta"): return [angulos(rot(0, psi, 0) @ rot(0, 0, gira[0][2])), *gira[1:]], falta
    return [(0, psi, 0), *gira], falta


def parar(p, ps):
    R, P = armazon(p)
    for d in ps.values():
        a, f = resolver(p, d, R, P, *d["pie"], 0); assert f < .3, (d["huesos"][0], "no llega", f)
        for h, g in zip(d["huesos"], a): p[h] = (*p[h][:2], tuple(g), *p[h][3:])
    return p


def mover(p, ps, dur, loop, cuerpo, pies=None, n=24, solo=None, **mas):
    H = {}; antes = {}; peor = 0
    for i in range(n + 1):
        f = i / n; t = round(dur * f, 4); g, q_ = {}, {}
        for k, v in cuerpo(f).items():
            h, que = k.split("."); (g if que == "r" else q_)[h] = v; H.setdefault(h, {}).setdefault(que, []).append((t, tuple(float(e) for e in v), RECTO))
        R, P = armazon(p, g, q_)
        for q, d in ps.items():
            if solo and not solo(q): continue
            x, z = d["pie"]; a, falta = resolver(p, d, R, P, *(pies(f, q, x, z) if pies else (x, z, 0))); peor = max(peor, falta)
            for h, v in zip(d["huesos"], a):
                v = [e - r for e, r in zip(v, p[h][2])]; w = antes.get(h, (0, 0, 0)); v = antes[h] = tuple(e - TAU * round((e - o) / TAU) for e, o in zip(v, w))
                H.setdefault(h, {}).setdefault("r", []).append((t, v, RECTO))
    assert peor < .8, f"Una pata no llega por {peor:.2f} px"
    return {"dur": dur, "loop": loop, "huesos": H, **mas}


def marcha(p, ps, vel, viaje, apoyo, alza, fases, cuerpo, n=24):
    for _ in range(60):
        dur = round(viaje / vel / apoyo, 3); v = vel * dur * apoyo
        def pies(f, q, x, z):
            dz, fuera, _, alto, _ = ciclo_pie(f + fases[q], v, apoyo, alza); return x + (-fuera if x < 0 else fuera), z + dz, alto
        try: return mover(p, ps, dur, True, cuerpo, pies, n, velocidad=vel)
        except AssertionError: viaje *= .95
    raise AssertionError("no hay paso posible")


# ---------- pintura ----------
def piel(K):
    """K: zona -> dict(c, osc, claro, panza, borde...) o una función propia."""
    def f(i):
        k = K[i["zona"]]
        if callable(k): return k(i)
        cara, x, y, cw, ch = (i[q] for q in ("cara", "x", "y", "cw", "ch")); px, py, pz = i["p"]; lx, ly, lz = i["local"]
        r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .3, py * .3, pz * .3, 9); luz = (r - .5) * .1 + (g - .5) * .16; col = k["c"]
        if "brillo" in k and cara == "up" and abs(lx) < 1.1: luz += k["brillo"]
        if "dib" in k:
            d = k["dib"](i, g, r)
            if isinstance(d, tuple): return d, luz
            if d: col = k[d]
        if cara == "down" and "panza" in k: return k["panza"], luz
        if k.get("filo") and (cara == "up" and y == ch - 1 or cara == "south" or cara in ("west", "east") and x == (0 if cara == "west" else cw - 1)): col, luz = k["filo"], luz + .04     # el borde de atrás de cada placa
        if k.get("anillo") and (x in (0, cw - 1) if cara in ("up", "down", "north", "south") else False): col = k["anillo"]
        if cara not in ("up", "down") and "panza" in k and i["k"] > .82: col = k["panza"]
        if "grano" in k and r > 1 - k["grano"]: luz += .16
        return col, luz
    return f


def ojo(col, brillo=(255, 250, 235)):
    return lambda i: (col, 0) if i["cw"] * i["ch"] < 2 else ((*brillo, 255), 0) if (i["cara"] == "up" and i["x"] == 0 and i["y"] == 0) or (i["cara"] in ("west", "east") and i["y"] == 0 and i["x"] == i["cw"] // 2) else (col, (ruido(*(i["p"] * 1.3), 3) - .5) * .3 + (.1 if (i["x"] + i["y"]) % 2 else 0))


def ala(inicio, largo, ancho, forma, dibujo):
    """Ala con contorno propio. forma(s) -> (borde de adelante, borde de atrás) de 0 a 1; dibujo(s, v, celda) -> color. Lo de afuera queda transparente."""
    def f(i):
        if i["cara"] not in ("up", "down"): return (0, 0, 0, 0), 0
        n = i["hueso"]; lx, _, lz = i["local"]; u = (abs(lx) + (inicio if n.endswith("2") else 0)) / largo; lado = "hind" if "hind" in n else "wing"
        z0 = min(b[2] for b in [i["caja0"]]); v = (lz - z0) / ancho[lado]; a, b = forma[lado](min(1, max(0, u)))
        if not a <= v <= b: return (0, 0, 0, 0), 0
        w = (v - a) / max(.01, b - a); paso = 1 / ancho[lado]
        borde = v - a < paso or b - v < paso * .9
        return dibujo(u, w, borde, int(abs(lx) + (inicio if n.endswith("2") else 0)), int(lz - z0)), 0
    return f


def alas(p, z1, z2, inicio, largo, ancho, y=-3, x=-2.5, alza=.1):
    for n, z, L in (("wing", z1, largo), ("hind", z2, largo - 1)):
        for l, sg in (("r", 1), ("l", -1)):
            A = ancho[n]; fin = L - inicio; q = f"{l}_{n}"; giro = -.1 if n == "wing" else .08
            p[q] = ("body", (sg * x, y + (0 if n == "wing" else .4), z), (0, sg * giro, sg * alza), [((-inicio if sg > 0 else 0), -.5, -A * .3, inicio, 1, A)], "ala")
            p[q + "2"] = (q, (-sg * inicio, 0, 0), (0, 0, 0), [((-fin if sg > 0 else 0), -.5, -A * .3, fin, 1, A)], "ala")


FORMAS, ANIMACIONES = {}, {}


def sumar(n, tam, escala, p, K, anim):
    pintor = piel(K)
    def con_caja(i): i["caja0"] = p[i["hueso"]][3][0]; return pintor(i)
    FORMAS[n] = dict(tam=tam, escala=escala, partes=p, piel=con_caja, zonas={}); ANIMACIONES[n] = anim


# ---------- Arthropleura ----------
def arthropleura():
    """28 placas de tres lóbulos con tubérculos, dos pares de patas por segmento y la cabeza descubierta en 2024: redonda, con ojos en tallos y antenas cortas."""
    orden = ["f5", "f4", "f3", "f2", "f1", "body"] + [f"b{i}" for i in range(1, 9)]; Y = 17
    anchos = [18, 22, 24, 26, 26, 26, 26, 26, 26, 26, 24, 22, 18, 14]
    p = {}; lista = {}
    def placas(w):
        r = []; m = 10 if w > 16 else 8; l = (w - m) // 2
        for z in (-4, 0):
            r += [(-m / 2, -5, z, m, 7, 5), (-m / 2 + 1, -6, z + .5, m - 2, 2, 3), (-w / 2, -3, z + .1, l, 3, 5), (m / 2, -3, z + .1, l, 3, 5), (-w / 2 - 1, -2, z + 1.5, 2, 2, 3), (w / 2 - 1, -2, z + 1.5, 2, 2, 3)]
        return r
    def tuberculos(w):
        return [(x - .5, y, z + 2.6, 1, 1, 1) for z in (-4, 0) for x, y in ((-w / 2 + 1.5, -3.8), (-w / 2 + 4, -3.8), (-2, -6.8), (2, -6.8), (w / 2 - 4, -3.8), (w / 2 - 1.5, -3.8))]
    for i, n in enumerate(["body", "f1", "f2", "f3", "f4", "f5"] + [f"b{j}" for j in range(1, 9)]):
        padre = "root" if n == "body" else ("body" if n[1] == "1" else n[0] + str(int(n[1]) - 1)); w = anchos[orden.index(n)]
        p[n] = (padre, (0, Y, -6) if n == "body" else (0, 0, -8 if n[0] == "f" else 8), (0, 0, 0), placas(w), "placa"); p["t_" + n] = (n, (0, 0, 0), (0, 0, 0), tuberculos(w), "pua")
    p["head"] = ("f5", (0, .5, -4), (.08, 0, 0), [(-6.5, -4.5, -2, 13, 5, 3), (-4.5, -3, -7, 9, 6, 6), (-3.5, -2.2, -8, 7, 5, 1), (-3, 2.4, -7, 6, 1, 5)], "cabeza")
    for l, sg in (("r", 1), ("l", -1)):
        p[f"{l}_eye"] = ("head", (-sg * 4, -1.5, -5), (0, 0, sg * .25), [((-3 if sg > 0 else 0), -.5, -.5, 3, 1, 1)], "tallo"); p[f"{l}_eye2"] = (f"{l}_eye", (-sg * 3, 0, 0), (0, 0, 0), [(-1.5, -1.5, -1.5, 3, 3, 3)], "ojo")
        # Siete artejos: cuatro finos y la punta en campana.
        p[f"{l}_antenna"] = ("head", (-sg * 2.5, -1.5, -7.5), (-.15, sg * .4, 0), [(-.5, -.5, -4, 1, 1, 4)], "antena"); p[f"{l}_antenna2"] = (f"{l}_antenna", (0, 0, -4), (.35, 0, 0), [(-1, -1, -3, 2, 2, 3)], "antena")
        p[f"{l}_jaw"] = ("head", (-sg * 1.8, 2.5, -7), (0, 0, 0), [(-1, 0, -1.5, 2, 1, 2)], "pata")
    p["telson"] = ("b8", (0, -.5, 4.5), (0, 0, 0), [(-3.5, -2.5, 0, 7, 4, 3), (-2, -1.8, 3, 4, 3, 1)], "placa")
    for n, w in zip(orden, anchos):
        for j, z in (("A", -2.6), ("B", 1.6)):
            lista[f"leg_{n}{j}"] = dict(padre=n, cadera=(-w / 2 + 5, 1, z), tramos=(7, 7), grosor=(2, 1), pie=(-w / 2 - 4.5, None), junta=True, copias=(-1, 1))
    R, P = armazon(p)
    # Paradas ya vienen en ola, no todas parejas como un peine.
    for i, d in enumerate(lista.values()): d["pie"] = (d["pie"][0] + .8 * c(i * .9), P[d["padre"]][2] + d["cadera"][2] + 1.3 * s(i * .9))
    ps = patas(p, lista); return parar(p, ps), ps, orden


def anim_arthropleura(p, ps, orden, vel):
    def ondula(a, v, f): return {f"{n}.p": (0, a * (s(TAU * (v * f + i * .11)) - (s(TAU * (v * f + (i + 1) * .11)) if n[0] == "f" else s(TAU * (v * f + (i - 1) * .11)) if n[0] == "b" else 0)), 0) for i, n in enumerate(orden)}
    def cara(f, v): return {**{f"{l}_antenna.r": (.2 * s(TAU * (v * f + q)), g * .25 * s(TAU * (v * f + q + .3)), 0) for l, g, q in (("r", 1, 0), ("l", -1, .4))}, **{f"{l}_antenna2.r": (.25 * s(TAU * (v * f + q + .2)), 0, 0) for l, q in (("r", 0), ("l", .4))}, **{f"{l}_eye.r": (0, g * .12 * s(TAU * (v * f + q)), .06 * s(TAU * v * f + q)) for l, g, q in (("r", 1, .1), ("l", -1, .6))}}
    # Las patas avanzan en olas que corren de atrás hacia adelante, como en los milpiés.
    fases = {}
    for q in ps: n = q.split("_")[2]; i = orden.index(n[:-1]) + (.5 if n[-1] == "B" else 0); fases[q] = i * .17 + (.5 if q[0] == "l" else 0)
    A = {"walk": marcha(p, ps, vel, 13, .62, 2.2, fases, lambda f: {**ondula(.22, 1, f), **cara(f, 1), "head.r": (.04 * s(TAU * f), .05 * s(TAU * f), 0)}, 16),
         "run": marcha(p, ps, vel * 2, 14, .52, 2.8, fases, lambda f: {**ondula(.35, 1, f), **cara(f, 1), "head.r": (.05 * s(TAU * f), .04 * s(TAU * f), 0)}, 16)}
    d = 8.0; mira = saltos(((1, .35), (2.6, -.3), (4, 0), (6, .2), (7.2, 0)), .5) + [(d, 0)]
    def idle(f):
        t = f * d; m = curva(mira, t); mast = max(0, s(TAU * 1.5 * t)) if 4 < t < 6 else 0
        return {**{f"{n}.p": (0, -.16 * max(0, s(TAU * 2 * f - i * .35)), 0) for i, n in enumerate(orden) if n == "body"}, **cara(f, 6), "head.r": (.05 * s(TAU * 2 * f), m, 0), "f5.r": (0, m * .3, 0), "f4.r": (0, m * .2, 0), **{f"{l}_jaw.r": (0, g * .4 * mast, 0) for l, g in (("r", 1), ("l", -1))}}
    def inquietas(f, q, x, z):      # de a ratos, una ola suave recorre las patas
        t = f * d; i = orden.index(q.split("_")[2][:-1]); k = t - 2 - i * .12; e = s(math.pi * k / .35) if 0 < k < .35 and q[0] == "r" else 0; k2 = t - 5 - i * .12; e = max(e, s(math.pi * k2 / .35) if 0 < k2 < .35 and q[0] == "l" else 0)
        return x, z - .8 * e, 1.6 * e
    A["idle"] = mover(p, ps, d, True, idle, inquietas, 48)
    sube = {"f1": -.2, "f2": -.32, "f3": -.34, "f4": -.24, "f5": .12, "head": .4}; m0 = (0, 0, 0)
    delante = [q for q in ps if q.split("_")[2][:-1] in ("f2", "f3", "f4", "f5")]
    A["warn"] = golpe(1.8, {**{f"{n}.r": [(0, m0), (.35, (a, 0, 0), REBOTE), (.8, (a * .94, .07, 0)), (1.25, (a, -.07, 0)), (1.8, m0)] for n, a in sube.items()},
        **{f"{q}.r": [(0, m0)] + [(.3 + .1 * j, (0, (.35 if j % 2 else -.35) * (1 if q[0] == "r" else -1), .3 * (1 if q[0] == "r" else -1))) for j in range(12)] + [(1.8, m0)] for q in delante},
        **{f"{l}_eye.r": [(0, m0), (.35, (-.2, 0, g * .4)), (1.25, (-.2, 0, g * .4)), (1.8, m0)] for l, g in (("r", 1), ("l", -1))}, **{f"{l}_antenna.r": [(0, m0), (.3, (-.7, g * .4, 0)), (.8, (-.4, g * .7, 0)), (1.25, (-.7, g * .4, 0)), (1.8, m0)] for l, g in (("r", 1), ("l", -1))}})
    A["attack"] = golpe(.7, {**{f"{n}.r": [(0, m0), (.22, (a * .8, 0, 0)), (.36, (.1, 0, 0), ENTRA), (.7, m0)] for n, a in sube.items() if n != "head"}, "head.r": [(0, m0), (.22, (.3, 0, 0)), (.36, (.15, 0, 0), ENTRA), (.7, m0)]})
    A["eat"] = golpe(2.4, {"f5.r": [(0, m0), (.4, (.14, 0, 0)), (2, (.14, 0, 0)), (2.4, m0)], "head.r": [(0, m0)] + [(.4 + .2 * i, (.3 if i % 2 else .16, .12 * (-1) ** (i // 2), 0)) for i in range(9)] + [(2.4, m0)],
        **{f"{l}_jaw.r": [(0, m0)] + [(.4 + .1 * i, (0, g * (.5 if i % 2 else 0), 0)) for i in range(17)] + [(2.4, m0)] for l, g in (("r", 1), ("l", -1))}, **{f"{l}_antenna.r": [(0, m0), (.4, (.5, g * .2, 0)), (1.2, (.3, g * -.1, 0)), (2, (.5, g * .2, 0)), (2.4, m0)] for l, g in (("r", 1), ("l", -1))}})
    A["curl"] = golpe(.7, {**{f"b{i}.r": [(0, m0), (.12 + .05 * i, (0, 0, 0)), (.7, (0, .44, 0))] for i in range(1, 9)}, **{f"f{i}.r": [(0, m0), (.7, (0, -.42, 0))] for i in range(1, 6)}, "body.p": [(0, m0), (.7, (0, 3.5, 0))],
        **{f"{q}.r": [(0, m0), (.6, (0, 0, -.7 if q[0] == "r" else .7))] for q in ps}, **{f"{q}b.r": [(0, m0), (.6, (0, 0, .9 if q[0] == "r" else -.9))] for q in ps}, **{f"{l}_eye.r": [(0, m0), (.5, (0, g * 1.1, 0))] for l, g in (("r", 1), ("l", -1))}, **{f"{l}_antenna.r": [(0, m0), (.5, (.9, g * .6, 0))] for l, g in (("r", 1), ("l", -1))}})
    return A


pA, qA, oA = arthropleura()
CASTANO, TINTA, MIEL = (132, 66, 38), (58, 28, 24), (214, 158, 84)
sumar("Arthropleura", (256, 256), .36, pA, {
    "placa": dict(c=CASTANO, osc=TINTA, miel=(176, 98, 48), panza=(196, 150, 96), filo=TINTA, grano=.14, brillo=.08, dib=lambda i, g, r: "miel" if abs(i["local"][0]) > 8 and i["cara"] == "up" and g > .4 else "osc" if 4.4 < abs(i["local"][0]) < 5.8 else None),
    "pua": dict(c=(222, 170, 96)), "cabeza": dict(c=(104, 50, 34), panza=(170, 116, 74), grano=.1, filo=TINTA), "tallo": dict(c=(160, 96, 56)), "ojo": ojo((36, 26, 30)), "antena": dict(c=MIEL, anillo=(150, 96, 50), filo=(150, 96, 50)),
    "pata": dict(c=MIEL, anillo=(140, 82, 44))}, lambda p: anim_arthropleura(p, qA, oA, 704 * .18 ** 2 / .36))


# ---------- arañas ----------
def arana(y, lista, resto):
    p = dict(resto); ps = patas(p, {k: dict(padre="body", **v) for k, v in lista.items()}); return parar(p, ps), ps


def lados(n, piv, r, cajas, z, padre="head"):
    return {f"{l}_{n}": (padre if not padre.startswith("*") else f"{l}_{padre[1:]}", (sg * piv[0], *piv[1:]), (r[0], sg * r[1], sg * r[2]), [((b[0] if sg > 0 else -b[0] - b[3]), *b[1:]) for b in cajas], z) for l, sg in (("r", 1), ("l", -1))}


def anim_arana(p, ps, vel, viaje, rapida=True):
    # Tetrápodos alternados: 1 y 3 de un lado con 2 y 4 del otro.
    fases = {f"{l}_leg{i}": ((i % 2) * .5 + (0 if l == "r" else .5) + i * .05) % 1 for l in "rl" for i in range(1, 5)}
    def cuerpo(a):
        return lambda f: {"body.p": (0, -.3 * a * abs(s(TAU * f)), 0), "body.r": (.02 * a * s(2 * TAU * f), .03 * a * s(TAU * f), .02 * a * s(TAU * f)), "b1.r": (.05 * a * s(2 * TAU * f), -.06 * a * s(TAU * f), 0), **{f"{l}_palp.r": (.18 * s(TAU * (f + q)), 0, 0) for l, q in (("r", 0), ("l", .5))}}
    A = {"walk": marcha(p, ps, vel, viaje, .56, 4.5, fases, cuerpo(1)), "run": marcha(p, ps, vel * 2, viaje * 1.1, .44, 5.5, fases, cuerpo(1.5))}
    d = 8.0; g = {"r": 1, "l": -1}
    def idle(f):
        t = f * d; tam = lambda a, b: s(TAU * 4 * t) if a < t < b else 0; limpia = 1 if 5 < t < 6.6 else 0
        return {"body.p": (0, .35 * s(TAU * 2 * f), 0), "body.r": (0, .06 * s(TAU * f), 0), "b1.r": (.04 * s(TAU * 2 * f), 0, 0), "b1.p": (0, .2 * s(TAU * 3 * f), 0),
                **{f"{l}_palp.r": (.28 * max(0, tam(1, 2.2) if l == "r" else tam(1.6, 2.8)) - .4 * limpia * abs(s(TAU * 1.5 * t)), 0, 0) for l in "rl"}, **{f"{l}_fang.r": (.12 * limpia * s(TAU * 3 * t), 0, 0) for l in "rl"}}
    def tantea(f, q, x, z):
        t = f * d
        for n, a in (("r_leg1", 3), ("l_leg1", 3.7), ("l_leg3", 6.8)):
            if q == n and a < t < a + .9: k = s(math.pi * (t - a) / .9); return x, z - 3 * k * s(TAU * (t - a) / .9), 3.5 * k
        return x, z, 0
    A["idle"] = mover(p, ps, d, True, idle, tantea, 80)
    # Emboscada: aplastada, con las patas de adelante en el aire, listas.
    A["hide"] = mover(p, ps, 3.0, True, lambda f: {"body.p": (0, 4.2 + .15 * s(TAU * f), 0), "b1.r": (-.05, 0, 0), **{f"{l}_palp.r": (-.3, 0, 0) for l in "rl"}}, lambda f, q, x, z: (x * .9, z - 2, 6 + .4 * s(TAU * f)) if q[-1] == "1" else (x * 1.03, z, 0), 16)
    m0 = (0, 0, 0)
    A["attack"] = golpe(.5, {"body.r": [(0, m0), (.14, (-.24, 0, 0), SALE), (.27, (.1, 0, 0), ENTRA), (.5, m0)], **{f"{l}_leg1b.r": [(0, m0), (.14, (0, 0, v * .7), SALE), (.27, (0, 0, v * -.25), ENTRA), (.5, m0)] for l, v in g.items()},
        **{f"{l}_leg1.r": [(0, m0), (.14, (0, v * .3, 0)), (.27, (0, v * -.35, 0), ENTRA), (.5, m0)] for l, v in g.items()}, **{f"{l}_fang.r": [(0, m0), (.14, (-.8, 0, 0)), (.27, (.3, 0, 0), ENTRA), (.5, m0)] for l in "rl"}, **{f"{l}_palp.r": [(0, m0), (.14, (-.6, 0, 0)), (.27, (.2, 0, 0), ENTRA), (.5, m0)] for l in "rl"}})
    return A


# Arthrolycosa: araña de verdad, con hileras, pero con la panza todavía en placas y tubérculos atrás. La primera pata es más larga que la segunda y la tercera.
pL, qL = arana(15, {
    "leg1": dict(cadera=(-4.2, 0, -4), tramos=(13, 12, 6), grosor=(2, 2, 1), pie=(-13, -19)), "leg2": dict(cadera=(-4.6, 0, -1.5), tramos=(12, 10, 6), grosor=(2, 2, 1), pie=(-18, -8)),
    "leg3": dict(cadera=(-4.6, 0, 1), tramos=(11, 10, 5), grosor=(2, 2, 1), pie=(-17, 5)), "leg4": dict(cadera=(-4.2, 0, 3.5), tramos=(13, 13, 6), grosor=(2, 2, 1), pie=(-14, 19))}, {
    "body": ("root", (0, 15, 0), (0, 0, 0), [(-5, -2.5, -5, 10, 5, 10), (-4, -3.3, -5.5, 8, 2, 8), (-3, 2, -4, 6, 1, 8)], "coraza"),
    "head": ("body", (0, -.5, -5), (0, 0, 0), [(-3.5, -2.6, -2.5, 7, 4, 3), (-1.5, -3.6, -2, 3, 1, 2)], "coraza"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-1.8, -4.1, -2.4, 1, 1, 1), (.8, -4.1, -2.4, 1, 1, 1), (-2.9, -2.9, -2.8, 1, 1, 1), (1.9, -2.9, -2.8, 1, 1, 1)], "ojo"),
    **lados("fang", (-1.6, .6, -2), (.1, 0, 0), [(-1.5, -1, -2, 3, 5, 3)], "quelicero"), **lados("fang2", (0, 4, -1), (-.3, 0, 0), [(-.5, 0, -.5, 1, 3, 1)], "garra", "*fang"),
    **lados("palp", (-3.4, .5, -1.5), (-.9, .35, 0), [(-1, 0, -1, 2, 7, 2)], "pata"), **lados("palp2", (0, 6.4, 0), (1.1, 0, 0), [(-.5, 0, -.5, 1, 6, 1)], "tarso", "*palp"),
    "waist": ("body", (0, 0, 4.5), (0, 0, 0), [(-1.5, -1.5, 0, 3, 3, 2)], "quelicero"),
    "b1": ("body", (0, -1, 6), (.08, 0, 0), [(-6, -4.2, 1, 12, 8, 10), (-5, -3.6, 0, 10, 6, 12), (-7, -2.8, 3, 14, 5, 6), (-4, -2.8, 11.5, 8, 5, 2)] + [(-w / 2, -5.6 + dy, z, w, 2, 3) for w, z, dy in ((8, .3, .5), (10, 2.8, 0), (10, 5.3, 0), (10, 7.8, .2), (8, 10.2, .7))], "panza"),
    "bumps": ("b1", (0, 0, 0), (0, 0, 0), [(x - .5, -6.2 + dy, z, 1, 1, 1) for z, dy, xs in ((7.3, 0, (-3, 0, 3)), (9.8, .2, (-4, -1.5, 1.5, 4)), (12, .8, (-3, -1, 1, 3))) for x in xs], "pua"),
    "spinnerets": ("b1", (0, 3, 11), (.3, 0, 0), [(-2, 0, 0, 1, 1, 3), (1, 0, 0, 1, 1, 3), (-.5, 0, 0, 1, 1, 2)], "tarso")})
PARDA = (112, 82, 56)
franja = lambda i, g, r: "osc" if abs(i["local"][0]) < 1.2 and i["cara"] == "up" else "claro" if i["cara"] == "up" and abs(i["local"][0]) > 3 and g > .5 else None
pelos = lambda i, g, r: "claro" if (i["x"] * 2 + i["y"]) % 5 == 0 and r > .45 else None
sumar("Arthrolycosa", (128, 128), .3, pL, {"coraza": dict(c=(96, 68, 48), osc=(54, 38, 32), claro=(142, 108, 74), panza=(120, 90, 64), dib=franja), "panza": dict(c=PARDA, osc=(62, 44, 36), claro=(156, 122, 86), panza=(150, 120, 90), filo=(60, 42, 34), dib=pelos),
    "pata": dict(c=(104, 74, 50), claro=(158, 122, 82), anillo=(62, 44, 34), dib=pelos), "tarso": dict(c=(78, 56, 42)), "quelicero": dict(c=(76, 50, 38), claro=(130, 92, 62), dib=pelos), "garra": dict(c=(28, 20, 20)), "pua": dict(c=(186, 150, 104)), "ojo": ojo((16, 12, 14))},
    lambda p: anim_arana(p, qL, 704 * .22 ** 2 / .3, 22))

# Eophrynus: no es araña y no hace seda. Lomo ancho en placas con hileras de tubérculos, púas que apuntan hacia arriba en el borde y quelíceros escondidos abajo.
pE, qE = arana(16, {
    "leg1": dict(cadera=(-4, .5, -4.5), tramos=(8, 8, 5), grosor=(2, 1, 1), pie=(-11, -14)), "leg2": dict(cadera=(-4.8, .5, -2), tramos=(8, 7, 5), grosor=(2, 1, 1), pie=(-15.5, -6)),
    "leg3": dict(cadera=(-4.8, .5, .5), tramos=(8, 7, 5), grosor=(2, 1, 1), pie=(-15.5, 4)), "leg4": dict(cadera=(-4, .5, 3), tramos=(10, 9, 5), grosor=(2, 1, 1), pie=(-14.5, 15))}, {
    "body": ("root", (0, 16, -1), (0, 0, 0), [(-5, -2.5, -4, 10, 4, 9), (-3.5, -3.5, -4, 7, 1, 7), (-1, -4.3, -3, 2, 1, 5)], "coraza"),
    "head": ("body", (0, 0, -4), (.06, 0, 0), [(-3.5, -2.4, -2.5, 7, 3, 3), (-1.5, -2, -4.5, 3, 2, 2), (-.5, -1.6, -5.5, 1, 1, 1)], "coraza"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-1.6, -3.2, -1.6, 1, 1, 1), (.6, -3.2, -1.6, 1, 1, 1)], "ojo"),
    **lados("fang", (-1.2, .8, -1.5), (.3, 0, 0), [(-1, 0, -1, 2, 2, 2)], "pata"), **lados("palp", (-2.6, .3, -1.5), (-1.0, .45, 0), [(-.5, 0, -.5, 1, 5, 1)], "pata"), **lados("palp2", (0, 4.6, 0), (1.1, 0, 0), [(-.5, 0, -.5, 1, 4, 1)], "tarso", "*palp"),
    "b1": ("body", (0, -.5, 4.5), (.03, 0, 0), [(-7, -3, 0, 14, 5, 13), (-8, -2.5, 2, 16, 4, 9), (-5.5, -2.6, 12.5, 11, 4, 2)] + [(-w / 2, -4, z, w, 2, 2) for w, z in ((10, .4), (12, 2.6), (12, 4.8), (12, 7), (11, 9.2), (9, 11.4))], "coraza"),
    "bumps": ("b1", (0, 0, 0), (0, 0, 0), [(x - .5, -4.7, z + .6, 1, 1, 1) for w, z in ((8, .4), (10, 2.6), (10, 4.8), (10, 7), (9, 9.2), (7, 11.4)) for x in (-w / 2, -1.5, 1.5, w / 2)], "pua"),
    "spikes": ("b1", (0, 0, 0), (0, 0, 0), [(sg * 7.6 - .5, -4.4, z, 1, 3, 1) for sg in (-1, 1) for z in (2.5, 5, 7.5, 10)] + [(x - .5, -1.6, 13.8, 1, 1, h) for x, h in ((-5, 4), (-2, 3), (2, 3), (5, 4))] + [(x - .5, -2.4, 13.8 + h - 1, 1, 1, 1) for x, h in ((-5, 4), (5, 4))], "pua"),
    "pygidium": ("b1", (0, 1.4, 12), (0, 0, 0), [(-1, 0, 0, 2, 1, 2)], "tarso")})
sumar("Eophrynus", (128, 128), .26, pE, {"coraza": dict(c=(88, 76, 74), osc=(48, 40, 44), claro=(120, 104, 92), panza=(118, 100, 90), filo=(46, 38, 42), grano=.16, dib=lambda i, g, r: "claro" if g > .62 else None), "pua": dict(c=(196, 170, 128)),
    "pata": dict(c=(84, 70, 66), anillo=(44, 36, 40)), "tarso": dict(c=(60, 50, 52)), "ojo": ojo((14, 12, 16))}, lambda p: anim_arana(p, qE, 704 * .15 ** 2 / .26, 13))


# ---------- escorpiones de agua ----------
def rastrillo(n, piv, r, L, z="pata"):
    """Apéndice de comer: dos tramos y un peine de púas largas para barrer el fondo."""
    return {**lados(f"blade{n}", piv, r, [(-1, 0, -1, 2, L, 2)], z, "body"), **lados(f"blade{n}b", (0, L - .5, 0), (.7, 0, 0), [(-1, 0, -.5, 2, L - 2, 1)] + [(sx, 1 + 1.6 * j, -3, 1, 1, 3) for j in range((L - 2) // 2) for sx in (-1.4, .4)], "pua", f"*blade{n}")}


def anim_escorpion(p, ps, vel, viaje, cola, peso):
    g = {"r": 1, "l": -1}; fases = {f"{l}_leg{i}": (i * .17 + (0 if l == "r" else .5)) % 1 for l in "rl" for i in (1, 2, 3)}      # de atrás para adelante
    def cuerpo(a):
        # A los tirones: el cuerpo se adelanta y se deja caer, y la cola viene arrastrada.
        return lambda f: {"body.p": (0, -.5 * a * max(0, s(2 * TAU * f)), -1.1 * a * peso * s(2 * TAU * f - .6)), "body.r": (.02 * a * s(2 * TAU * f), .035 * a * s(TAU * f), .03 * a * s(TAU * f)), **{f"{h}.r": (.012 * s(2 * TAU * f - .5 * i), -.03 * a * s(TAU * f - .5 * i), 0) for i, h in enumerate(cola)},
                          **{f"{l}_blade{i}.r": (.22 * s(TAU * (f + q + i * .2)), 0, 0) for i in (1, 2) for l, q in (("r", 0), ("l", .5))}}
    A = {"walk": marcha(p, ps, vel, viaje, .64, 2.6, fases, cuerpo(1)), "run": marcha(p, ps, vel * 2, viaje * 1.1, .52, 3.4, fases, cuerpo(1.4))}
    d = 7.0
    A["idle"] = mover(p, ps, d, True, lambda f: {"body.p": (0, .3 * s(TAU * 2 * f), 0), "body.r": (0, .03 * s(TAU * f), 0), "telson.r": (.03 * s(TAU * 2 * f), .12 * s(TAU * f), 0), **{f"{h}.r": (.008 * s(TAU * 2 * f - .4 * i), .012 * s(TAU * f - .4 * i), 0) for i, h in enumerate(cola)},
        **{f"{l}_blade{i}.r": (.14 * s(TAU * (3 * f + q + .2 * i)), 0, 0) for i in (1, 2) for l, q in (("r", 0), ("l", .4))}}, lambda f, q, x, z: (x, z, 1.8 * s(math.pi * (f * d - 2) / .8) if q == "r_leg1" and 2 < f * d < 2.8 else 1.8 * s(math.pi * (f * d - 4.5) / .8) if q == "l_leg3" and 4.5 < f * d < 5.3 else 0), 56)
    # Come barriendo el fondo con los peines, de a uno.
    def eat(f):
        t = f * 2.4; b = curva(((0, 0), (.4, 1), (2, 1), (2.4, 0)), t)
        return {"body.p": (0, 1.2 * b, 0), "body.r": (.07 * b, .05 * b * s(TAU * f), 0), "b1.r": (-.06 * b, 0, 0), **{f"{l}_blade{i}.r": (b * (-.25 + .55 * s(TAU * (3 * f + q + .25 * i))), 0, 0) for i in (1, 2) for l, q in (("r", 0), ("l", .5))}, **{f"{l}_blade{i}b.r": (b * .5 * s(TAU * (3 * f + q + .25 * i) - .9), 0, 0) for i in (1, 2) for l, q in (("r", 0), ("l", .5))}}
    A["eat"] = mover(p, ps, 2.4, False, eat, n=40); m0 = (0, 0, 0)
    A["attack"] = golpe(.7, {"body.r": [(0, m0), (.25, (-.14, 0, 0), SALE), (.4, (.07, 0, 0), ENTRA), (.7, m0)], **{f"{l}_blade{i}.r": [(0, m0), (.25, (-1.1, 0, 0), SALE), (.4, (.45, 0, 0), ENTRA), (.7, m0)] for l in "rl" for i in (1, 2)}, **{f"{l}_blade{i}b.r": [(0, m0), (.25, (-.6, 0, 0)), (.4, (.5, 0, 0), ENTRA), (.7, m0)] for l in "rl" for i in (1, 2)}})
    return A


def segmentos(datos, z0, y=0):
    r = {}; padre, z = "body", z0
    for i, (w, h, l, dy) in enumerate(datos):
        r[f"b{i + 1}"] = (padre, (0, dy, z), (-.022 if i % 2 else -.012, 0, 0), [(-w / 2, -h / 2, 0, w, h, l + 1), (-w / 2 + 3, -h / 2 - .8, .3, w - 6, 1, l)] if w > 9 else [(-w / 2, -h / 2, 0, w, h, l + 1), (-1, -h / 2 - .8, .3, 2, 1, l)], "placa"); padre, z = f"b{i + 1}", l
    return r


# Hibbertopterus: ancho y pesado, ojos cerca del centro de la cabeza, peines adelante y seis patas para caminar. La cola es una espada con quilla.
pH = {"body": ("root", (0, 13.5, -14), (0, 0, 0), [(-13, -3.5, -9, 26, 6, 18), (-15, -2, -5, 30, 5, 13), (-10, -5, -7.5, 20, 2, 15), (-9, -2.5, -11.5, 18, 5, 3), (-6, -5.8, -4, 12, 1, 10), (-3, 2.5, -6, 6, 2, 13)], "placa"),
      "head": ("body", (0, -5.6, 0), (0, 0, 0), [(-1, -.9, -3, 2, 1, 6)], "placa"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-4.8, -1.4, -2, 2, 2, 4), (2.8, -1.4, -2, 2, 2, 4)], "ojo"),
      **segmentos([(26, 6, 6, -.3), (25, 6, 6, 0), (23, 6, 6, .1), (20, 5, 6, .1), (17, 5, 6, .1), (13, 5, 6, .1), (9, 4, 6, 0), (7, 4, 6, 0)], 8.5),
      "telson": ("b8", (0, 0, 6), (-.03, 0, 0), [(-2.5, -1.5, 0, 5, 3, 4), (-3, -1, 3, 6, 2, 9), (-2, -.9, 12, 4, 2, 5), (-1, -.8, 17, 2, 1, 3), (-.5, -2, 1, 1, 1, 14)], "placa"),
      **rastrillo(1, (-3.5, 2, -8.5), (-.35, .15, 0), 7), **rastrillo(2, (-7.5, 2, -6.5), (-.25, .35, 0), 8), **lados("chel", (-1.2, 2.5, -10), (.5, 0, 0), [(-1, 0, -1, 2, 2, 1)], "pata", "body")}
qH = patas(pH, {"leg1": dict(padre="body", cadera=(-9, 1.5, -3.5), tramos=(8, 7, 5), grosor=(3, 2, 2), pie=(-20, -23), puas=2), "leg2": dict(padre="body", cadera=(-10, 1.5, 0), tramos=(10, 9, 5), grosor=(3, 2, 2), pie=(-24, -12)), "leg3": dict(padre="body", cadera=(-10, 1.5, 4), tramos=(12, 11, 6), grosor=(3, 3, 2), pie=(-24, 1))}); parar(pH, qH)
lodo = lambda i, g, r: "claro" if g > .6 else "osc" if abs(i["local"][0]) < 1.3 and i["cara"] == "up" else None
sumar("Hibbertopterus", (256, 256), .42, pH, {"placa": dict(c=(116, 80, 50), osc=(64, 42, 32), claro=(146, 106, 66), panza=(176, 140, 94), filo=(62, 40, 30), grano=.12, dib=lodo), "pata": dict(c=(150, 108, 66), anillo=(92, 60, 40), panza=(178, 140, 94)), "tarso": dict(c=(96, 64, 44)), "pua": dict(c=(206, 170, 116)), "ojo": ojo((22, 20, 26))},
    lambda p: anim_escorpion(p, qH, 704 * .16 ** 2 / .42, 17, [f"b{i}" for i in range(1, 9)], 1))

# Megarachne: caparazón en parábola con una fila de espinitas, y el segundo anillo de la panza enorme, redondo y con líneas que salen del centro: por eso la creyeron araña.
pM = {"body": ("root", (0, 15, -8), (0, 0, 0), [(-9, -3, -6, 18, 5, 12), (-7, -4, -5, 14, 1, 10), (-7, -2.8, -9, 14, 4, 3), (-4, -2.4, -11.5, 8, 3, 3), (-1.5, -2, -13, 3, 2, 2), (-2, 1.6, -4, 4, 1, 9)], "placa"),
      "mucro": ("body", (0, 0, 0), (0, 0, 0), [(-.5, -4.8 + (1.2 if z < -5 else 0), z, 1, 1, 1) for z in (-8, -4.5, -2, .5, 3)] + [(x, -4.7, 1, 1, 1, 1) for x in (-5, -3, 2, 4)], "pua"),
      "head": ("body", (0, -3, -3), (0, 0, 0), [(-.5, -.6, -2, 1, 1, 1)], "placa"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-6.4, -1.5, -2, 1, 1, 2), (5.4, -1.5, -2, 1, 1, 2)], "ojo"),
      "b1": ("body", (0, 0, 5.5), (0, 0, 0), [(-9, -3, 0, 18, 5, 4)], "placa"), "b2": ("b1", (0, -.3, 3), (.03, 0, 0), [(-8, -4, 0, 16, 6, 14), (-10, -3.4, 2, 20, 5, 10), (-11, -2.8, 4, 22, 4, 6), (-6, -5, 2, 12, 1, 10)], "disco"),
      "b3": ("b2", (0, .3, 13), (0, 0, 0), [(-6, -2.5, 0, 12, 4, 5)], "placa"), "b4": ("b3", (0, 0, 4), (0, 0, 0), [(-4.5, -2, 0, 9, 4, 5)], "placa"), "b5": ("b4", (0, 0, 4), (0, 0, 0), [(-3, -1.5, 0, 6, 3, 5)], "placa"),
      "telson": ("b5", (0, 0, 4.5), (.03, 0, 0), [(-2, -1, 0, 4, 2, 3), (-2.5, -.9, 2.5, 5, 2, 6), (-1.5, -.8, 8.5, 3, 1, 3), (-.5, -.7, 11.5, 1, 1, 2), (-1.5, .8, 2, 1, 1, 6), (.5, .8, 2, 1, 1, 6)], "placa"),
      **rastrillo(1, (-2.5, 1.5, -8.5), (-.35, .15, 0), 6), **rastrillo(2, (-5.2, 1.5, -6.5), (-.25, .4, 0), 7)}
qM = patas(pM, {"leg1": dict(padre="body", cadera=(-6.5, 1, -3), tramos=(7, 6, 5), grosor=(2, 2, 1), pie=(-16, -17)), "leg2": dict(padre="body", cadera=(-7, 1, 0), tramos=(8, 7, 5), grosor=(2, 2, 1), pie=(-18.5, -7)), "leg3": dict(padre="body", cadera=(-7, 1, 3), tramos=(9, 8, 5), grosor=(2, 2, 1), pie=(-18, 4))}); parar(pM, qM)
def rayos(i, g, r):
    x, _, z = i["local"]; a = math.atan2(x, z - 7); d = math.hypot(x, z - 7)
    return ("osc" if d < 2 else "claro" if d < 3 else "osc" if d > 3 and abs(s(a * 7)) < .3 else None) if i["cara"] == "up" else None
sumar("Megarachne", (128, 128), .26, pM, {"placa": dict(c=(128, 92, 64), osc=(74, 50, 38), claro=(156, 118, 82), panza=(172, 138, 100), filo=(70, 46, 36), grano=.14, dib=lodo), "disco": dict(c=(140, 102, 70), osc=(80, 54, 40), claro=(188, 148, 102), panza=(172, 138, 100), dib=rayos),
    "pata": dict(c=(156, 116, 78), anillo=(100, 68, 48)), "tarso": dict(c=(104, 72, 50)), "pua": dict(c=(208, 172, 120)), "ojo": ojo((16, 14, 16))}, lambda p: anim_escorpion(p, qM, 704 * .16 ** 2 / .26, 16, [f"b{i}" for i in range(1, 6)], .7))


# ---------- insectos ----------
def anim_insecto(p, ps, golpe_, amp, cesta, extra):
    g = {"r": 1, "l": -1}; cola = sorted(n for n in p if n[0] == "b" and n[1:].isdigit()); hilos = [n for n in p if "thread" in n and n[-1] != "2"]
    def vuelo(f):
        r = {"body.p": (0, .7 * s(TAU * f + .5), 0), "body.r": (.03 * s(TAU * f), 0, 0)}
        for a, q in (("wing", 0), ("hind", .27)):
            for l, v in g.items():
                r[f"{l}_{a}.r"] = (.22 * c(TAU * (f - q)), v * .1 * c(TAU * (f - q)), v * (amp * s(TAU * (f - q)) + .1)); r[f"{l}_{a}2.r"] = (.12 * c(TAU * (f - q - .1)), 0, v * -.3 * c(TAU * (f - q)))     # la punta llega tarde
        for i, h in enumerate(cola): r[f"{h}.r"] = (.03 * s(TAU * f - .6 * i - .4), 0, 0)
        for h in hilos: r[f"{h}.r"] = (.08 * s(TAU * f - 2), 0, 0)
        return r
    recoge = (lambda f, q, x, z: (x * .55, z * .35 - 7, 4.5)) if cesta else (lambda f, q, x, z: (x * .6, z * .5 + 4, 5.5))
    A = {"fly": mover(p, ps, golpe_, True, vuelo, recoge, 16)}
    d = 8.0; mira = saltos(((1, .4), (2, -.35), (3.4, 0), (6, .3), (7, 0)), .12) + [(d, 0)]
    def idle(f):
        t = f * d; tiembla = s(TAU * 9 * t) if 4.4 < t < 5 else 0; h = curva(mira, t); r = {"body.p": (0, .25 * s(TAU * 2 * f), 0), "head.r": (0, h, h * .25)}
        for a, q in (("wing", 0), ("hind", .12)):
            for l, v in g.items(): r[f"{l}_{a}.r"] = (0, 0, v * (.06 * s(TAU * (f + q)) + .06 * tiembla)); r[f"{l}_{a}2.r"] = (0, 0, v * (-.05 + .04 * s(TAU * (f + q) - .6)))
        for i, n in enumerate(cola): r[f"{n}.r"] = (.03 * s(TAU * 4 * f - .5 * i), .03 * s(TAU * f - .3 * i), 0)        # el abdomen bombea aire
        for n in hilos: r[f"{n}.r"] = (.04 * s(TAU * 2 * f), g[n[0]] * .09 * s(TAU * f), 0)
        return r
    def limpia(f, q, x, z):      # se limpia la cara con una pata
        t = f * d
        if q == "r_leg1" and 2.2 < t < 3.3: k = s(math.pi * (t - 2.2) / 1.1); return x * (1 - .7 * k), z - 1.5 * k, (6 + 1.5 * s(TAU * 3 * t)) * k
        return x, z, 0
    A["idle"] = mover(p, ps, d, True, idle, limpia, 96); m0 = (0, 0, 0)
    if "attack" in extra: A["attack"] = golpe(.4, {"head.r": [(0, m0), (.1, (-.35, 0, 0)), (.2, (.3, 0, 0), ENTRA), (.4, m0)], **{f"{l}_jaw.r": [(0, m0), (.1, (0, v * .7, 0)), (.2, (0, 0, 0)), (.4, m0)] for l, v in g.items()}, **{f"{l}_leg{i}b.r": [(0, m0), (.12, (0, 0, v * .6)), (.22, (0, 0, v * -.4), ENTRA), (.4, m0)] for l, v in g.items() for i in (1, 2)}})
    if "eat" in extra: A["eat"] = golpe(1.6, {"head.r": [(0, m0), (.25, (.22, 0, 0)), (1.3, (.22, 0, 0)), (1.6, m0)], "beak.p": [(0, m0), (.3, (0, 1.2, 0)), (.55, (0, .2, 0)), (.8, (0, 1.4, 0)), (1.05, (0, .2, 0)), (1.3, (0, 1.2, 0)), (1.6, m0)], "body.r": [(0, m0), (.3, (.07, 0, 0)), (1.3, (.07, 0, 0)), (1.6, m0)]})
    return A


def patitas(p, y, x, ts, pies_, puas=0):
    ps = patas(p, {f"leg{i + 1}": dict(padre="body", cadera=(-x, y, z), tramos=ts, grosor=(1, 1, 1), pie=(-px, pz), puas=puas) for i, (z, px, pz) in enumerate(pies_)}); parar(p, ps); return ps


red = lambda paso, x, z: (x + z // 2) % paso == 0 or z % 3 == 0
# Meganeura: ojos enormes que se tocan arriba, patas con púas que hacen de canasta y alas largas y angostas.
W = {"wing": 9, "hind": 11}; pG = {"body": ("root", (0, 14, -6), (0, 0, 0), [(-3, -4, -5, 6, 7, 10), (-2, -4.8, -4, 4, 1, 8), (-2, 2.6, -4, 4, 1, 7)], "torax"), "neck": ("body", (0, -1, -5), (0, 0, 0), [(-1.5, -2, -1, 3, 3, 2)], "torax"),
    "head": ("body", (0, -1.5, -5.8), (.08, 0, 0), [(-2.5, -1.5, -3, 5, 4, 3)], "torax"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-4, -3, -3.4, 4, 5, 4), (0, -3, -3.4, 4, 5, 4)], "ojo"), **lados("jaw", (-1.2, 2, -2.5), (0, 0, 0), [(-1, 0, -1.5, 2, 2, 2)], "garra"), **lados("horn", (-.8, -1.5, -3.2), (-.6, .3, 0), [(-.5, -.5, -2, 1, 1, 2)], "garra")}
padre, z = "body", 4.5
for i, (w, h) in enumerate(((4, 4), (3, 3), (3, 3), (3, 3), (3, 3))): pG[f"b{i + 1}"] = (padre, (0, -.8 if i == 0 else 0, z), (-.02, 0, 0), [(-w / 2, -h / 2, 0, w, h, 9)], "abdomen"); padre, z = f"b{i + 1}", 8.6
pG |= lados("clasp", (-.7, 0, 8.6), (0, .15, 0), [(-.5, -.5, 0, 1, 1, 3)], "garra", "b5"); alas(pG, -1.5, 2.5, 19, 37, W)
qG = patitas(pG, 2.5, 1.5, (6, 6, 5), ((-3.5, 6, -17), (-1.5, 9, -9), (1, 8.5, -.5)), 2)
fina = {"wing": lambda u: (.0 + .16 * max(0, u - .8) * 5 * u, min(1, .5 + .5 * s(math.pi * min(1, u * .75 + .2)) - 2.6 * max(0, u - .86))), "hind": lambda u: (.02 + .8 * max(0, u - .8), min(1, .62 + .42 * s(math.pi * min(1, u * 1.1 + .25)) - 2.4 * max(0, u - .84)))}
def vidrio(u, w, borde, x, z):
    if borde: return (74, 54, 40, 255)
    if z % 3 == 1 and w < .8: return (120, 92, 62, 255)
    if (x + z) % 4 == 0: return (164, 140, 100, 255)
    return (206, 178, 122, 255) if u > .82 else (226, 222, 196, 255) if (x // 4 + z // 3) % 3 else (212, 214, 190, 255)
VERDE = (54, 110, 84)
sumar("Meganeura", (256, 256), .3, pG, {"torax": dict(c=VERDE, osc=(24, 50, 46), claro=(206, 190, 96), panza=(178, 168, 104), dib=lambda i, g, r: "claro" if i["cara"] in ("west", "east") and (i["x"] + i["y"]) % 6 < 1 else "osc" if i["cara"] == "up" and abs(i["local"][0]) < 1 else None),
    "abdomen": dict(c=(48, 98, 92), osc=(22, 40, 42), claro=(204, 184, 88), panza=(120, 116, 78), filo=(20, 34, 38), dib=lambda i, g, r: "claro" if i["cara"] in ("up", "west", "east") and i["local"][2] < 1.2 else "osc" if 4 < i["local"][2] < 5.2 else None),
    "ojo": lambda i: ((255, 226, 190, 255), 0) if i["cara"] == "up" and i["x"] == 1 and i["y"] == 1 else ((138, 52, 40) if (i["x"] + i["y"]) % 2 else (108, 38, 34), .12 if i["k"] < .4 else -.05), "garra": dict(c=(34, 34, 34)), "pata": dict(c=(44, 46, 42)), "tarso": dict(c=(34, 34, 34)), "ala": ala(19, 37, W, fina, vidrio)},
    lambda p: anim_insecto(p, qG, .2, .62, True, ("attack",)))


def palaeo(y, torax, wl, W, inicio, largo, abd, pico, hilo, pies_, ts, z1, z2):
    """Paleodictiópteros: seis alas (las dos de adelante, chiquitas y redondas), pico para chupar savia y dos hilos larguísimos atrás."""
    w, h, l = torax; p = {"body": ("root", (0, y, -4), (0, 0, 0), [(-w / 2, -h / 2, -l / 2, w, h, l), (-w / 2 + 1, -h / 2 - 1, -l / 2 + 2, w - 2, 1, l - 4)], "torax"),
        "head": ("body", (0, -.3, -l / 2), (.1, 0, 0), [(-2, -2, -4, 4, 4, 4), (-1.5, 1.5, -3.6, 3, 1, 3)], "cabeza"), "eyes": ("head", (0, 0, 0), (0, 0, 0), [(-3.2, -1.8, -3, 2, 3, 3), (1.2, -1.8, -3, 2, 3, 3)], "ojo"), "beak": ("head", (0, 2.2, -2.6), (.28, 0, 0), [(-.5, 0, -.5, 1, pico, 1), (-1, 0, -1, 2, pico // 2, 2)], "garra"),
        **lados("horn", (-1, -1.6, -3.6), (-.7, .35, 0), [(-.5, -.5, -5, 1, 1, 5)], "garra"), **lados("lobe", (-w / 2 + .5, -h / 2 + .5, -l / 2 + 1.5), (0, .35, .22), [(-wl, -.5, -3, wl, 1, wl)], "aleta", "body")}
    padre, z = "body", l / 2 - .5
    for i, (a, b, L) in enumerate(abd): p[f"b{i + 1}"] = (padre, (0, -.4 if i == 0 else 0, z), (-.015, 0, 0), [(-a / 2, -b / 2, 0, a, b, L + 1), (-a / 2 - 1, .2, .5, a + 2, 1, L - 1)], "abdomen"); padre, z = f"b{i + 1}", L
    p |= lados("thread", (-.6, 0, z), (0, .12, 0), [(-.5, -.5, 0, 1, 1, hilo)], "garra", padre) | lados("thread2", (0, 0, hilo), (.05, .08, 0), [(-.5, -.5, 0, 1, 1, hilo)], "garra", "*thread")
    alas(p, z1, z2, inicio, largo, W, -h / 2 + .4, -w / 2 + .5); return p, patitas(p, h / 2 - .5, w / 2 - 1.5, ts, pies_)


ancha = {"wing": lambda u: (.02 + .5 * max(0, u - .82) * 1.6, min(1, .55 + .47 * s(math.pi * min(1, u * .8 + .18)) - 2.4 * max(0, u - .84))), "hind": lambda u: (.02 + .9 * max(0, u - .8), min(1, .72 + .32 * s(math.pi * min(1, u * 1.2 + .2)) - 2.2 * max(0, u - .8)))}
def manchas(u, w, borde, x, z):
    m = ruido(x * .16, z * .22, 3, 31)
    if borde: return (78, 44, 32, 255)
    base = (104, 60, 40) if m > .57 or .9 < u else (232, 206, 156) if m > .3 else (206, 166, 112)
    if z % 4 == 1 or (x + z) % 5 == 0: base = tuple(int(v * .76) for v in base)
    return (*base, 255)
def malla(u, w, borde, x, z):
    if borde: return (58, 34, 50, 255)
    franja_ = (u * 5 + .15 * s(z)) % 1 < .34
    base = (226, 186, 142) if franja_ else (150, 84, 86)
    if (x + (z % 2) * 1) % 3 == 0 or z % 3 == 0: base = tuple(int(v * .72) for v in base)      # red apretada de nervaduras
    return (*base, 255)
aro = lambda i, g, r: "claro" if i["local"][2] > 4.6 and i["cara"] == "up" else "osc" if abs(i["local"][0]) < .9 and i["cara"] == "up" else None
def lobulo(col, osc):
    def f(i):
        if i["cara"] not in ("up", "down"): return (0, 0, 0, 0), 0
        b = i["caja0"]; u, v = (abs(i["local"][0])) / b[3], (i["local"][2] - b[2]) / b[5]
        if (max(0, u - .35) / .65) ** 2 + ((v - .5) / .5) ** 2 > 1.0: return (0, 0, 0, 0), 0
        return ((*osc, 255) if (max(0, u - .35) / .65) ** 2 + ((v - .5) / .5) ** 2 > .62 or abs(v - .5) < .08 else (*col, 255)), 0
    return f
W2 = {"wing": 13, "hind": 16}; pZ, qZ = palaeo(14, (8, 8, 14), 8, W2, 15, 30, [(7, 6, 6), (6, 5, 6), (5, 5, 6), (4, 4, 6)], 9, 20, ((-5, 8, -14), (-1.5, 11, -4), (2.5, 10, 6)), (6, 6, 4), -2, 4)
sumar("Mazothairos", (256, 256), .3, pZ, {"torax": dict(c=(150, 94, 46), osc=(84, 48, 30), claro=(196, 142, 78), panza=(190, 142, 84), grano=.12, dib=lambda i, g, r: "osc" if g > .6 else None), "abdomen": dict(c=(142, 86, 42), osc=(80, 46, 30), claro=(214, 166, 92), panza=(188, 140, 82), dib=aro), "cabeza": dict(c=(108, 64, 36), panza=(160, 112, 66)),
    "ojo": ojo((132, 40, 32)), "garra": dict(c=(72, 46, 32), anillo=(120, 82, 50)), "pata": dict(c=(96, 62, 38)), "tarso": dict(c=(64, 42, 30)), "aleta": lobulo((206, 164, 104), (104, 60, 40)), "ala": ala(15, 30, W2, ancha, manchas)}, lambda p: anim_insecto(p, qZ, .26, .7, False, ("eat",)))
W3 = {"wing": 11, "hind": 13}; pS, qS = palaeo(14, (7, 7, 12), 7, W3, 14, 28, [(6, 5, 5), (6, 4, 5), (5, 4, 5), (4, 3, 5)], 7, 17, ((-4, 7, -12), (-1, 10, -4), (2, 9, 5)), (6, 6, 4), -1.5, 3.5)
sumar("Stenodictya", (256, 128), .22, pS, {"torax": dict(c=(84, 62, 78), osc=(48, 34, 48), claro=(132, 98, 108), panza=(150, 122, 116), grano=.12, dib=lambda i, g, r: "claro" if g > .62 else None), "abdomen": dict(c=(78, 56, 72), osc=(46, 32, 46), claro=(222, 184, 108), panza=(150, 122, 116), dib=aro), "cabeza": dict(c=(62, 46, 60), panza=(120, 94, 96)),
    "ojo": ojo((32, 24, 34)), "garra": dict(c=(58, 42, 52), anillo=(120, 92, 92)), "pata": dict(c=(70, 52, 62)), "tarso": dict(c=(46, 34, 44)), "aleta": lobulo((200, 142, 118), (74, 44, 60)), "ala": ala(14, 28, W3, ancha, malla)}, lambda p: anim_insecto(p, qS, .22, .72, False, ("eat",)))
