"""Los animales de agua del Carbonífero, versión detallada.

El cuerpo es una cadena de tramos ochavados. Nadar es una onda que corre de la cabeza a la cola y crece: cada especie tiene la suya,
de anguila (todo el cuerpo) a atún (casi solo la cola). Las aletas son láminas con contorno propio.
Los datos de anatomía salen de fósiles; los colores, no: no se conocen.
"""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import mover, marcha, pata_completa, quieto, ruido
from tetrapodos import curva, saltos

s, c = math.sin, math.cos
m0 = (0, 0, 0)


# ---------- armado ----------
def tramo(w, h, l, dy=0, adelante=False):
    """Caja con las cuatro aristas rebajadas."""
    z = -l - 1 if adelante else 0
    if w < 4 or h < 4: return [(-w / 2, -h / 2 + dy, z, w, h, l + 1)]
    return [(-w / 2, -h / 2 + 1 + dy, z, w, h - 2, l + 1), (-w / 2 + 1, -h / 2 + dy, z + .03, w - 2, h, l + 1)]


def cuerpo(y, z, centro, atras, adelante=()):
    """centro: (ancho, alto, largo); atras y adelante: tramos (ancho, alto, largo, dy)."""
    w, h, l = centro; p = {"body": ("root", (0, y, z), m0, [(a, b, q - l / 2, d, e, f - 1) for a, b, q, d, e, f in tramo(w, h, l)], "cuerpo")}
    padre, zz = "body", l / 2 - .5
    for i, (a, b, L, dy) in enumerate(atras): p[f"b{i + 1}"] = (padre, (0, dy, zz), m0, tramo(a, b, L), "cuerpo"); padre, zz = f"b{i + 1}", L
    padre, zz = "body", -l / 2 + .5
    for i, (a, b, L, dy) in enumerate(adelante): p[f"f{i + 1}"] = (padre, (0, dy, zz), m0, tramo(a, b, L, 0, True), "cuerpo"); padre, zz = f"f{i + 1}", -L
    return p


def par(n, padre, piv, rot, cajas, zona):
    return {f"{l}_{n}": (padre if not padre.startswith("*") else f"{l}_{padre[1:]}", (sg * piv[0], *piv[1:]), (rot[0], sg * rot[1], sg * rot[2]), [((b[0] if sg > 0 else -b[0] - b[3]), *b[1:]) for b in cajas], zona) for l, sg in (("r", 1), ("l", -1))}


def lamina(padre, piv, alto, largo, arriba=True, rot=0):
    """Aleta vertical. arriba: crece hacia el lomo; si no, hacia la panza; None: para los dos lados (cola)."""
    y = -alto if arriba else 0 if arriba is not None else -alto / 2
    return (padre, piv, (rot, 0, 0), [(-.5, y, 0, 1, alto, largo)], "aleta")


def paleta(n, padre, piv, rot, ancho, largo):
    """Par de aletas horizontales: salen "ancho" hacia el costado y ocupan "largo" de adelante hacia atrás."""
    return par(n, padre, piv, rot, [(-ancho, -.5, -1, ancho, 1, largo)], "aleta")


def ojos(x, y, z, t=2): return ("head", (0, 0, 0), m0, [(-x - .35, y, z, 1, t, t), (x - .65, y, z, 1, t, t)], "ojo")


def boca(w, h, l, y, z=0, fondo=None):
    f = fondo or w
    return {"jaw": ("head", (0, y, z), (.02, 0, 0), [(-w / 2, 0, -l, w, h, l), (-f / 2, -.2, -l // 2, f, h + 1, l // 2 + 1)], "mandibula"), "gola": ("head", (0, y - 1.05, z), m0, [(-w / 2 + .5, 0, -l + 1, w - 1, 1, l - 1)], "paladar")}


def dientes(x, zs, y, sube=False): return [(q * x - .5, y - (l if sube else 0), z, 1, l, 1) for z, l in zs for q in (-1, 1)]


# ---------- pintura ----------
def pintura(K):
    """K: colores (base, osc, panza, claro, acento, iris, aleta, borde) y funciones: dib(k, z, g, r, x), formas {hueso: f(u, v) -> bool}."""
    ex, ey, ez, t = K["ojo"]
    def f(i):
        z, k, cara, x, y, cw, ch = (i[q] for q in ("zona", "k", "cara", "x", "y", "cw", "ch")); px, py, pz = i["p"]; lx, ly, lz = i["local"]
        r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .28, py * .28, pz * .28, K.get("semilla", 9))
        if z == "aleta":
            h = i["hueso"]; b = i["caja0"]; n = h[2:] if h[:2] in ("r_", "l_") else h
            if b[4] == 1:       # horizontal
                if cara not in ("up", "down"): return (0, 0, 0, 0), 0
                v = abs(lx) / b[3]; u = (lz - b[2]) / b[5]; fila = y
            else:
                if cara not in ("west", "east"): return (0, 0, 0, 0), 0
                u = (lz - b[2]) / b[5]; v = -ly / b[4] if b[1] < 0 and b[1] > -b[4] * .9 or b[1] <= -b[4] * .9 else ly / b[4]; fila = int(lz - b[2])
                if abs(b[1] + b[4] / 2) < .01: v = -ly / (b[4] / 2)      # cola: de -1 (abajo) a 1 (arriba)
            forma = K["formas"][n]
            if not forma(u, v): return (0, 0, 0, 0), 0
            e = 1.3 / max(b[3], b[4]); borde = not forma(u, v + (e if v >= 0 else -e)) or not forma(min(1.2, u + 1.2 / b[5]), v)
            a = K["aleta"]; o = K.get("borde", tuple(int(q * .6) for q in a)); base = o if borde else a
            if K.get("manto") and n in K["manto"] and abs(v) < .4: base = K["base"]          # la carne de la base
            radio = (fila if b[4] != 1 else y) % 2
            return base, (-.13 if radio and not borde else .04) + (r - .5) * .08 + (.06 if b[4] == 1 and cara == "up" else 0)
        if z == "ojo":
            ir = K["iris"]; hondo = tuple(int(v * .7) for v in ir)
            if cara not in ("west", "east"): return hondo, 0
            if t == 1: return (*((18, 14, 14) if K.get("negro") else ir), 255), 0
            if t == 2:
                ade = x == (1 if cara == "west" else 0); return (*((16, 14, 16) if (ade and y == 1) else tuple(int(v + (255 - v) * .6) for v in ir) if ade else ir if y == 0 else hondo), 255), 0
            return (*((16, 14, 16) if 0 < x < t - 1 and 0 < y < t - 1 or t == 3 and x == 1 and y > 0 else (255, 250, 235) if x == 0 and y == 0 else ir if y < t / 2 else hondo), 255), 0
        if z == "diente": return (240, 234, 214), .12 * (1 - k)
        if z == "espina": return K.get("espina", (222, 208, 172)), (-.14 if (y + x) % 3 == 0 else .06) + (.12 if k < .15 else 0)
        if z == "garra": return (44, 38, 36), .05
        if z == "paladar": return (168, 84, 88), -.08
        if z == "lengua": return (184, 92, 94), 0
        if z == "extra": return K["extra"](i, g, r)
        esc = K.get("escamas", 0); largo, alto = (y, x) if cara in ("up", "down") else (x, y)
        e = (largo + (alto // 2 % 2) * (2 if esc > 1 else 1)) % (4 if esc > 1 else 3); luz = (0 if not esc else -.1 if e == 0 else .05 if e == 1 else 0) + (r - .5) * (.07 if esc else .05) + (g - .5) * .16
        if K.get("lisa", not esc) and cara == "up" and abs(lx) < 1.1: luz += .1
        if z == "pata": return K["base"] if g > .35 else K["osc"], luz
        if z == "pie": return K["osc"], luz + .05
        if z == "mandibula":
            if cara == "up": return (160, 80, 84), luz
            return K["panza"], luz - (.12 if y == 0 and cara != "down" else 0)
        if z == "cabeza":
            if cara == "down": return K["panza"], luz
            if cara in ("west", "east"):
                for nz, ny in K.get("nariz", ()):
                    if abs(lz - nz) < .6 and abs(ly - ny) < .6: return (20, 16, 18, 255), 0
                d = K["cara"](lz, ly, g) if "cara" in K else None
                if d: return K[d], luz
        if z == "cuerpo" and cara in ("west", "east") and i["hueso"] == K.get("agallas_en", "body") and "agallas" in K:
            a, n, y0, y1 = K["agallas"]
            if y0 < ly < y1 and a <= lz < a + 2 * n and int(lz - a) % 2 == 0: return K["osc"], luz - .2
        borde = K.get("vientre", .66) + .1 * (g - .5)
        if cara == "down" and k > .5 or k > borde and cara != "up": return K["panza"], luz - .03
        if "linea" in K and z == "cuerpo" and cara in ("west", "east") and any(abs(k - q) < .5 / max(4, i["alto_h"]) for q in K["linea"]) and x % 3: return K["claro"], luz + .1
        d = K["dib"](k, pz, g, r, px) if "dib" in K and cara != "down" else None
        return K[d] if d else K["claro"] if k > borde - .12 else K["osc"] if k < .16 and K.get("lomo", True) else K["base"], luz
    return f


FORMAS, ANIMACIONES = {}, {}


def sumar(n, tam, escala, p, K, anim):
    pintor = pintura(K)
    alto = {h: max(b[1] + b[4] for b in q[3]) - min(b[1] for b in q[3]) for h, q in p.items() if q[3]}
    def con_caja(i): i["caja0"] = p[i["hueso"]][3][0]; i["alto_h"] = alto[i["hueso"]]; return pintor(i)
    FORMAS[n] = dict(tam=tam, escala=escala, partes=p, piel=con_caja, zonas={}); ANIMACIONES[n] = anim


# ---------- nado ----------
def cadena(p):
    b = sorted((n for n in p if n[0] == "b" and n[1:].isdigit()), key=lambda n: int(n[1:])); f = sorted((n for n in p if n[0] == "f" and n[1:].isdigit()), key=lambda n: int(n[1:])); return b, f


def onda(p, f, a0, a1, exp, vueltas, fase=0.):
    """Rumbo de cada tramo según una onda viajera; cada hueso gira lo que cambia el rumbo respecto del anterior. La cabeza queda casi quieta."""
    b, fr = cadena(p); n = len(b) + len(fr) + 1
    rumbo = lambda i: (a0 + (a1 - a0) * (i / n) ** exp) * s(TAU * (f - vueltas * i / n) + fase)
    k0 = len(fr); r = {"body": rumbo(k0)}; ant = r["body"]
    for i, h in enumerate(b): v = rumbo(k0 + i + 1); r[h] = v - ant; ant = v
    ant = r["body"]
    for i, h in enumerate(fr): v = rumbo(k0 - i - 1); r[h] = v - ant; ant = v
    r["head"] = -ant * .75
    if "caudal" in p: r["caudal"] = rumbo(n + 1) - rumbo(n)
    return r


def ciclo(p, dur, n, fn):
    H = {}
    for i in range(n + 1):
        for k, v in fn(i / n).items(): h, q = k.split("."); H.setdefault(h, {}).setdefault(q, []).append((round(dur * i / n, 4), tuple(float(e) for e in v), RECTO))
    return {"dur": dur, "loop": True, "huesos": H}


def nadar(p, N, extra=None):
    """N: dur, a0, a1, exp, vueltas, remo (aletas), bamboleo."""
    g = {"r": 1, "l": -1}; pares = [q[2:] for q in p if q[:2] == "r_" and p[q][4] == "aleta"]
    def cuadro(f, amp, remo, abre=0., resp=1):
        o = onda(p, f, N["a0"] * amp, N["a1"] * amp, N.get("exp", 1.5), N.get("vueltas", .8)); lado = N["a1"] * amp * s(TAU * f)
        r = {f"{h}.r": (0, v, 0) for h, v in o.items()}; r["body.r"] = (0, o["body"], N.get("rolido", .04) * s(TAU * f - .8)); r["body.p"] = (N.get("vaiven", .8) * amp * s(TAU * f + 1.2), 0, 0)
        for j, q in enumerate(pares):
            for l, v in g.items(): r[f"{l}_{q}.r"] = (.12 * remo * c(TAU * f - .5 * j), v * abre, v * (remo * s(TAU * f - .6 * j + (0 if N.get("juntas") else (0 if l == "r" else .9)))))
        for q in N.get("blandas", ()): r[f"{q}.r"] = (0, .25 * amp * s(TAU * f - 2.4), 0)
        r["jaw.r"] = (.03 + .035 * resp * (1 + s(TAU * 2 * f)), 0, 0)
        if extra:
            for h, v in extra(f, amp).items(): r[h] = tuple(a + e for a, e in zip(r.get(h, m0), v))
        return r
    d = N["dur"]; re = N.get("remo", .25); ab = N.get("pliega", .5); n = 24
    A = {"swim": ciclo(p, d, n, lambda f: cuadro(f, 1, re)), "run": ciclo(p, round(d * N.get("rapido", .5), 3), n, lambda f: cuadro(f, 1.3, re * .5, ab))}
    # Suspendido en el agua: apenas ondula, rema con las aletas, respira y mira.
    D = N.get("quieto", 6.0); mira = saltos(((D * .15, .16), (D * .4, -.12), (D * .7, 0)), .5) + [(D, 0)]
    def idle(f):
        o = onda(p, f * 2, N["a0"] * .3, N["a1"] * .42, 1.3, .6); m = curva(mira, f * D); r = {f"{h}.r": (0, v, 0) for h, v in o.items()}
        r["head.r"] = (0, o["head"] + m, 0); r["body.r"] = (.03 * s(TAU * f), o["body"] + m * .25, .03 * s(TAU * 2 * f)); r["body.p"] = (0, .7 * s(TAU * f), 0); r["jaw.r"] = (.05 + .05 * s(TAU * 4 * f), 0, 0)
        for j, q in enumerate(pares):
            for l, v in g.items(): r[f"{l}_{q}.r"] = (.2 * c(TAU * (4 * f + .2 * j)), v * .12 * s(TAU * 4 * f), v * re * .9 * s(TAU * (4 * f + .2 * j) + (0 if l == "r" else .7)))
        if extra:
            for h, v in extra(f * 2, .5).items(): r[h] = tuple(a + e for a, e in zip(r.get(h, m0), v))
        return r
    A["idle"] = ciclo(p, D, 64, idle)
    q, abre, tira = N.get("mordida", (.5, .8, 2)); H = {"head.r": [(0, m0), (.1, (-.28, 0, 0), SALE), (.2, (.12, 0, 0), ENTRA), (.3, (.06, .24, .12)), (.4, (.03, -.2, -.1)), (q, m0)], "head.p": [(0, m0), (.1, (0, 0, .5)), (.2, (0, 0, -tira), SALE), (q, m0)],
        "jaw.r": [(0, m0), (.1, (abre, 0, 0), SALE), (.2, (0, 0, 0), ENTRA), (q, m0)]}
    # Los tiempos de arriba son para medio segundo: se estiran o encogen a lo que dura la mordida.
    A["attack"] = golpe(q, {h: [(round(k[0] * q / .5, 4) if i < len(v) - 1 else q, *k[1:]) for i, k in enumerate(v)] for h, v in H.items()}); return A


def respirar(cuello, lev=.45, dur=1.7):
    """Asoma el hocico, larga el aire, toma y baja."""
    r = {"head.r": [(0, m0), (.3, (-lev * (.6 if cuello else 1), 0, 0), SALE), (1.1, (-lev * (.55 if cuello else .9), 0, 0)), (dur, m0)], "jaw.r": [(0, m0), (.35, (.3, 0, 0), SALE), (.55, (.08, 0, 0)), (.8, (.38, 0, 0)), (1.15, (.02, 0, 0)), (dur, m0)]}
    if cuello: r[f"{cuello}.r"] = [(0, m0), (.3, (-lev * .5, 0, 0), SALE), (1.1, (-lev * .45, 0, 0)), (dur, m0)]
    return golpe(dur, r)


# ---------- contornos ----------
vela_tiburon = lambda q=1.0: lambda u, v: v <= 1 and u >= v * .62 * q and u <= .72 + .28 * q * v ** 2 + .1 * (1 - v)       # borde de adelante inclinado, el de atrás ahuecado
hoja = lambda punta=.5: lambda u, v: v <= 1 and abs(u - .5 - .18 * v) <= .5 * math.sqrt(max(0, 1 - max(0, (v - punta) / (1 - punta)) ** 2)) * (.62 + .38 * min(1, v * 2.2))
remera = lambda u, v: u >= v ** 1.5 * .5 and u <= 1 - .45 * v + .12 * s(math.pi * v)
lisa = lambda n=0: lambda u, v: v <= (.35 + .65 * min(1, u * 5)) * (1 - max(0, u - .85) * n)


# ---------- tiburones y parientes ----------
# Orthacanthus: anguila con cabeza de tiburón. Espina que nace en la nuca, aleta de cinta por todo el lomo, dos anales y cola en punta.
p = cuerpo(15, -22, (9, 9, 11), [(9, 9, 7, 0), (8, 8, 8, .1), (7, 8, 8, 0), (6, 7, 8, 0), (5, 6, 8, 0), (4, 5, 8, 0), (3, 4, 8, 0), (2, 3, 7, 0)])
p |= {"head": ("body", (0, 0, -5), m0, [(-5, -3.5, -6, 10, 6, 7), (-4, -4.2, -6, 8, 2, 7), (-4.5, -2.8, -9, 9, 5, 4), (-3.5, -2, -11, 7, 4, 3)], "cabeza"), "eyes": ojos(4.6, -2.4, -8.4), **boca(7, 2, 10, 2, 0, 8),
      "teeth": ("head", (0, 1.8, 0), m0, dientes(3, ((-9.8, 1), (-8.2, 1), (-6.6, 1), (-5, 1)), 0) + dientes(3.6, ((-9.8, 1), (-7.4, 1)), 0) + [(-1.5, 0, -10.8, 1, 1, 1), (.5, 0, -10.8, 1, 1, 1)], "diente"),
      "spine": ("head", (0, -3.8, -1.5), (.34, 0, 0), [(-1, -1, 0, 2, 2, 8), (-.5, -.8, 8, 1, 1, 9)] + [(q, 0, 4 + 2.4 * j, 1, 1, 1) for j in range(5) for q in (-1.4, .4)], "espina")}
for i, (h, y, l) in enumerate((("body", -4.2, 6), ("b1", -4.3, 7), ("b2", -3.8, 8), ("b3", -3.8, 8), ("b4", -3.3, 8), ("b5", -2.8, 8), ("b6", -2.3, 8), ("b7", -1.8, 8), ("b8", -1.3, 7))): p[f"cinta{i}"] = lamina(h, (0, y, -1 if i == 0 else 0), 4 if i < 7 else 3, l)
p |= {"caudal": lamina("b8", (0, 0, 6), 7, 12, None), "anal1": lamina("b4", (0, 2.6, 0), 7, 5, False, -.3), "anal2": lamina("b5", (0, 2.1, 2), 6, 4, False, -.3), "vientre": lamina("b8", (0, 1.2, 0), 2, 7, False),
      **paleta("fin", "body", (-4, 3, -3), (0, .35, -.4), 12, 7), **paleta("pelvic", "b3", (-2.8, 3, 2), (0, .5, -.5), 7, 4)}
cinta = {f"cinta{i}": (lambda u, v, i=i: v <= (min(1, .3 + u * 2) if i == 0 else 1) * (.86 + .14 * s(u * 9 + i))) for i in range(9)}
sumar("Orthacanthus", (256, 256), .5, p, dict(base=(92, 92, 66), osc=(50, 54, 44), panza=(206, 198, 158), claro=(134, 130, 96), acento=(70, 70, 52), iris=(214, 190, 74), aleta=(82, 78, 54), borde=(46, 46, 36), ojo=(0, 0, 0, 2), nariz=((-10.2, -.6),), agallas=(-4.5, 4, -2, 2.4),
    dib=lambda k, z, g, r, x: "osc" if g > .6 and k < .55 else "acento" if g < .36 else None, formas={**cinta, "caudal": lambda u, v: abs(v) <= (1 - u) ** .7 * .95, "anal1": hoja(.4), "anal2": hoja(.4), "vientre": lisa(), "fin": hoja(.55), "pelvic": hoja(.5)}),
    lambda p: nadar(p, dict(dur=1.35, a0=.1, a1=.62, exp=1.0, vueltas=1.15, remo=.22, pliega=.6, mordida=(.5, .8, 2))))

# Strepsodus: tronco largo y pesado, remos carnosos adelante, todo lo demás chiquito y corrido hacia la cola. Un colmillo enorme en la punta de la mandíbula y varias líneas para sentir el agua.
p = cuerpo(12, -20, (13, 14, 14), [(13, 14, 8, 0), (12, 13, 8, 0), (11, 12, 8, 0), (9, 11, 8, 0), (8, 9, 8, 0), (6, 8, 8, 0), (4, 6, 8, 0)])
p |= {"head": ("body", (0, 0, -6.5), m0, [(-6, -5.5, -7, 12, 9, 8), (-5, -6.4, -6, 10, 2, 7), (-5, -4.5, -12, 10, 7, 6), (-4, -3.4, -15, 8, 6, 4), (-6.5, -3, -3, 13, 7, 4)], "cabeza"), "eyes": ojos(5, -3.4, -11.4), **boca(8, 3, 14, 2.6, 0, 11),
      "teeth": ("head", (0, 2.4, 0), m0, dientes(3.5, ((-13.6, 1), (-11.8, 1), (-10, 1), (-8.2, 1), (-6.4, 1)), 0) + dientes(2.2, ((-14.6, 3),), 0) + dientes(3.4, ((-10.8, 2),), 0), "diente"),
      "tusk": ("jaw", (0, 0, 0), m0, dientes(1.4, ((-13.8, 4),), .2, True) + dientes(3.4, ((-11.4, 2), (-8, 2)), .2, True), "diente"),
      "caudal": lamina("b7", (0, 0, 5), 19, 13, None), "d1": lamina("b5", (0, -4, 2), 7, 6, True, .2), "d2": lamina("b6", (0, -3.4, 2), 8, 7, True, .2), "anal": lamina("b6", (0, 3.4, 2), 8, 7, False, -.2),
      **par("arm", "body", (-5.5, 5, -3), (0, .55, -.5), [(-5, -1.5, -2, 6, 3, 5)], "cuerpo"), **paleta("fin", "*arm", (-4.5, 0, -1.5), (0, 0, 0), 13, 12), **paleta("pelvic", "b4", (-4, 4.4, 2), (0, .5, -.5), 7, 5)}
p = {k: (v if not k.endswith("_arm") else (*v[:4], "remo")) for k, v in p.items()}
K = dict(base=(104, 84, 56), osc=(56, 48, 40), panza=(200, 180, 134), claro=(196, 170, 112), acento=(78, 64, 46), iris=(206, 74, 40), aleta=(84, 66, 48), borde=(48, 38, 32), ojo=(0, 0, 0, 2), nariz=((-14.2, -1.6),), escamas=2, linea=(.36, .46, .56), agallas=None,
    dib=lambda k, z, g, r, x: "osc" if g > .6 and k < .5 else None, formas={"caudal": lambda u, v: abs(v) <= min(1, .42 + u * 1.5) * math.sqrt(max(0, 1 - (max(0, u - .45) / .57) ** 2)), "d1": hoja(.5), "d2": hoja(.55), "anal": hoja(.55), "fin": lambda u, v: abs(u - .48) <= .5 * math.sqrt(max(0, 1 - (max(0, v - .5) / .52) ** 2)) * (.6 + .4 * min(1, v * 2)), "pelvic": hoja(.5)})
K.pop("agallas")
def remo_piel(i, g, r, K=K): return (K["claro"] if i["cara"] == "down" else K["base"]), (-.1 if (i["x"] + i["y"] % 4 // 2 * 2) % 4 == 0 else 0) + (g - .5) * .15
K["extra"] = remo_piel; p = {k: ((*v[:4], "extra") if v[4] == "remo" else v) for k, v in p.items()}
def anim_strepsodus(p):
    remo = lambda f, a: {f"{l}_arm.r": (.1 * s(TAU * f + q), v * .12 * c(TAU * f + q), v * .22 * s(TAU * f + q)) for l, v, q in (("r", 1, 0), ("l", -1, .8))}
    return nadar(p, dict(dur=1.7, a0=.06, a1=.6, exp=1.7, vueltas=.85, remo=.18, pliega=.25, mordida=(.55, .85, 3), vaiven=1.2), remo) | {"breathe": respirar(None, .4, 1.8)}
sumar("Strepsodus", (256, 256), .5, p, K, anim_strepsodus)

# Bandringa: el hocico en cuchara es la mitad del animal. Púas como agujas en los cachetes, dos aletas con espina y cola larga y torcida para arriba.
p = cuerpo(16, -2, (6, 6, 8), [(6, 6, 5, 0), (5, 5, 5, 0), (4, 4, 5, 0), (3, 3, 5, -.2)])
p |= {"head": ("body", (0, 0, -3.5), m0, [(-3, -2.6, -4, 6, 5, 5), (-2.5, -2, -7, 5, 4, 4), (-1.5, -1.2, -13, 3, 2, 7), (-1, -.9, -26, 2, 1, 14), (-2, -.8, -31, 4, 1, 8), (-3, -.75, -30, 6, 1, 5)], "cabeza"), "eyes": ojos(2.7, -1.6, -5.4),
      "jaw": ("head", (0, 1.6, -1), (.05, 0, 0), [(-2, 0, -4, 4, 1, 4)], "mandibula"), **par("cheek", "head", (-2.8, .8, -2), (0, -.5, .1), [(-3, -.5, -.5, 3, 1, 1), (-2.5, .7, .8, 2, 1, 1)], "espina"),
      "sp1": ("body", (0, -2.6, -.5), (-.75, 0, 0), [(-.5, -7, -.5, 1, 7, 1)], "espina"), "d1": lamina("body", (0, -2.6, 0), 6, 6, True, -.12), "sp2": ("b2", (0, -2.2, 1), (-.75, 0, 0), [(-.5, -6, -.5, 1, 6, 1)], "espina"), "d2": lamina("b2", (0, -2.2, 1.5), 5, 5, True, -.12),
      "caudal": lamina("b4", (0, -.2, 4), 12, 17, None, .32), "anal": lamina("b3", (0, 1.7, 1), 5, 4, False, -.2), **paleta("fin", "body", (-2.6, 2, -2), (0, .35, -.3), 9, 6), **paleta("pelvic", "b1", (-2.2, 2.2, 2), (0, .4, -.4), 5, 4)}
torcida = lambda u, v: (-.18 - .1 * (1 - u) <= v <= .18 + .1 * (1 - u)) or (v < 0 and -v <= max(0, .95 - abs(u - .3) * 2.6))
sumar("Bandringa", (128, 128), .22, p, dict(base=(112, 126, 122), osc=(66, 80, 82), panza=(228, 226, 206), claro=(156, 166, 156), acento=(90, 104, 102), iris=(196, 204, 150), aleta=(94, 108, 106), borde=(58, 70, 72), ojo=(0, 0, 0, 2), agallas=(-2.5, 3, -1, 1.8),
    dib=lambda k, z, g, r, x: "osc" if r > .8 and k < .5 else "acento" if g > .6 else None, formas={"d1": vela_tiburon(), "d2": vela_tiburon(), "caudal": torcida, "anal": vela_tiburon(), "fin": remera, "pelvic": remera}),
    lambda p: nadar(p, dict(dur=.8, a0=.05, a1=.6, exp=1.6, vueltas=.75, remo=.2, vaiven=.5, mordida=(.4, .5, 2))))
def barre(A):      # come barriendo el hocico sobre el barro
    for k in ("swim", "idle"):
        a = A[k]; r = a["huesos"]["head"]["r"]; a["huesos"]["head"]["r"] = [(t, (x + .05, y + .2 * s(TAU * t / a["dur"]), z), q) for t, (x, y, z), q in r]
    return A
_b = ANIMACIONES["Bandringa"]; ANIMACIONES["Bandringa"] = lambda p: barre(_b(p))

# Dracopristis: dos espinas curvas de casi un tercio del largo, quijada robusta, cabeza con dentículos y cuerpo bajo, de fondo.
p = cuerpo(17, -13, (13, 9, 12), [(12, 9, 7, 0), (10, 8, 7, 0), (8, 7, 7, 0), (6, 6, 7, 0), (4, 4, 6, -.2)])
def espina_curva(padre, y, z, L):
    r = {}; padre_, piv, rot = padre, (0, y, z), -.62
    for j, l in enumerate((L * .4, L * .35, L * .25)):
        l = round(l); g = 3 - j if j < 2 else 1; n = f"sp{padre[-1]}{'abc'[j]}"; r[n] = (padre_, piv, (rot, 0, 0), [(-g / 2, -l, -g / 2, g, l + 1, g)] + [(q, -l + 1 + 2 * m, g / 2 - .4, 1, 1, 1) for m in range(l // 2) for q in ((-1, 0) if g > 1 else (-.5,))], "espina"); padre_, piv, rot = n, (0, -l, 0), -.2
    return r
p |= {"head": ("body", (0, 0, -5.5), m0, [(-6, -3.8, -6, 12, 7, 7), (-5, -4.4, -5, 10, 2, 6), (-5, -3, -10, 10, 5, 5), (-4, -2.2, -12, 8, 4, 3)], "cabeza"), "eyes": ojos(5.4, -2.6, -8.4), **boca(9, 2, 11, 2.2, 0, 11),
      "bumps": ("head", (0, 0, 0), m0, [(x - .5, y, z, 1, 1, 1) for z, y, xs in ((-10.6, -2.7, (-2, 2)), (-8.4, -3.6, (-3, 0, 3)), (-5, -5, (-4, -1.5, 1.5, 4)), (-2, -5, (-3, 3))) for x in xs], "espina"),
      "teeth": ("head", (0, 2, 0), m0, dientes(4, ((-10.6, 1), (-9, 1), (-7.4, 1), (-5.8, 1)), 0) + dientes(3, ((-10, 1), (-8.2, 1), (-6.6, 1)), 0) + [(x, 0, -11.6, 1, 1, 1) for x in (-2, -.5, 1)], "diente"),
      **espina_curva("body", -4, -3, 20), "d1": lamina("body", (0, -4, -2), 13, 11, True, -.12), **espina_curva("b2", -3.6, 2, 19), "d2": lamina("b2", (0, -3.6, 3), 12, 10, True, -.12),
      "caudal": lamina("b5", (0, 0, 4), 20, 18, None, .22), "anal": lamina("b4", (0, 2.4, 1), 7, 6, False, -.25), **paleta("fin", "body", (-6, 3, -3), (0, .3, -.18), 17, 12), **paleta("pelvic", "b2", (-4.4, 3, 2), (0, .4, -.3), 9, 7)}
baja_cola = lambda u, v: (v >= 0 and v <= .3 + .1 * (1 - u) - .15 * u and u <= 1) or (v < 0 and -v <= max(.1 * (1 - u), .92 - abs(u - .34) * 2.5))
sumar("Dracopristis", (256, 256), .45, p, dict(base=(84, 92, 104), osc=(46, 52, 66), panza=(214, 210, 194), claro=(130, 136, 140), acento=(112, 104, 92), iris=(222, 214, 96), aleta=(70, 78, 92), borde=(40, 46, 60), espina=(220, 200, 156), ojo=(0, 0, 0, 2), nariz=((-11.4, -.6),), agallas=(-5, 5, -2.4, 2),
    dib=lambda k, z, g, r, x: "osc" if g > .58 and k < .6 else "acento" if r > .76 and k < .4 else None, formas={"d1": vela_tiburon(), "d2": vela_tiburon(), "caudal": baja_cola, "anal": vela_tiburon(), "fin": remera, "pelvic": remera}),
    lambda p: nadar(p, dict(dur=1.45, a0=.07, a1=.6, exp=1.5, vueltas=.85, remo=.14, pliega=.3, mordida=(.55, .85, 2.5))))

# Iniopteryx: cabezón y ojudo. Vuela bajo el agua con unas pectorales larguísimas que nacen en la nuca, con ganchitos en el borde de adelante.
p = cuerpo(15, -4, (8, 9, 9), [(7, 7, 5, .2), (5, 6, 5, .1), (4, 4, 5, 0), (3, 3, 4, 0)])
p |= {"head": ("body", (0, 0, -4), m0, [(-4.5, -4.5, -6, 9, 9, 7), (-3.5, -5.2, -5, 7, 2, 6), (-3.5, -3, -9, 7, 6, 4), (-2.5, -1.8, -10.5, 5, 4, 2)], "cabeza"), "eyes": ojos(4.2, -3.2, -6.4, 4), "jaw": ("head", (0, 2.8, -2), (.04, 0, 0), [(-2.5, 0, -7.5, 5, 2, 7)], "mandibula"),
      "teeth": ("head", (0, 2.4, -2), m0, dientes(2, ((-6.8, 1), (-5.4, 1)), 0) + [(-.5, 0, -7.8, 1, 1, 1)], "diente"), "d1": lamina("body", (0, -4.2, 1), 6, 6, True, -.1), "caudal": lamina("b4", (0, 0, 3), 13, 9, None), "anal": lamina("b2", (0, 2.6, 1), 4, 4, False, -.2), **paleta("pelvic", "b1", (-2.6, 2.8, 1), (0, .5, -.5), 6, 4)}
for l, q in (("r", 1), ("l", -1)):
    p[f"{l}_fin"] = ("body", (-q * 3, -3.8, -2.5), (0, q * .25, q * .3), [((-11 if q > 0 else 0), -.5, -1, 11, 1, 9)], "aleta"); p[f"{l}_fin2"] = (f"{l}_fin", (-q * 11, 0, 0), m0, [((-12 if q > 0 else 0), -.5, -1, 12, 1, 9)], "aleta")
    p[f"{l}_rod"] = (f"{l}_fin", (0, 0, 0), m0, [((-11 if q > 0 else 0), -.7, -1.6, 11, 1, 1)] + [(-q * x - .5, -1.2, -2.3, 1, 1, 1) for x in (4, 6.5, 9)], "espina"); p[f"{l}_rod2"] = (f"{l}_fin2", (0, 0, 0), m0, [((-10 if q > 0 else 0), -.7, -1.6, 10, 1, 1)] + [(-q * x - .5, -1.2, -2.3, 1, 1, 1) for x in (1, 3.5, 6, 8.5)], "espina")
p = {k: p[k] for k in sorted(p, key=lambda k: ("rod" in k, k.endswith("fin2")) if k[:2] in ("r_", "l_") else (False, False))}
def anim_inio(p):
    # Aletea como un ave: la punta llega tarde.
    def vuela(f, a): return {**{f"{l}_fin.r": (.3 * a * c(TAU * f), v * .1 * c(TAU * f), v * (.62 * a * s(TAU * f) + .1)) for l, v in (("r", 1), ("l", -1))}, **{f"{l}_fin2.r": (.15 * a * c(TAU * f - .6), 0, v * -.5 * a * c(TAU * f)) for l, v in (("r", 1), ("l", -1))}, "body.p": (0, .9 * a * s(TAU * f + 2.6), 0)}
    return nadar(p, dict(dur=1.0, a0=.02, a1=.28, exp=1.4, vueltas=.6, remo=.0, juntas=True, pliega=0, vaiven=.2, mordida=(.4, .6, 1.5)), vuela)
K = dict(base=(188, 148, 96), osc=(122, 84, 56), panza=(238, 228, 200), claro=(216, 186, 138), acento=(214, 120, 66), iris=(74, 146, 150), aleta=(210, 122, 70), borde=(122, 62, 42), espina=(238, 222, 184), ojo=(0, 0, 0, 4), agallas=(-3, 3, -1, 3),
    dib=lambda k, z, g, r, x: "osc" if g > .6 and k < .6 else "acento" if r > .8 and k < .4 else None, formas={"d1": vela_tiburon(), "caudal": lambda u, v: abs(v) <= min(1, .35 + u * 1.6) * math.sqrt(max(0, 1 - (max(0, u - .4) / .62) ** 2)), "anal": vela_tiburon(), "pelvic": remera,
    "fin": lambda u, v: u <= .98 - .12 * v, "fin2": lambda u, v: u >= .3 * v ** 2 and u <= .86 - .5 * v ** 1.4})
sumar("Iniopteryx", (128, 128), .22, p, K, anim_inio)

# Edestus: cuerpo de atún, una sola aleta en el lomo, sin segunda dorsal ni pélvicas ni anal, y una sierra de dientes en el medio de cada mandíbula.
p = cuerpo(12, -18, (18, 19, 18), [(18, 19, 9, 0), (16, 17, 9, 0), (13, 14, 9, 0), (10, 10, 9, 0), (7, 6, 8, 0), (5, 4, 7, 0)])
def sierra(n, y0, sg, curva_):
    """Dientes triangulares sobre una raíz curva: los de adelante apuntan más hacia afuera."""
    r = {}; padre, piv, giro = n, (0, y0, -9), 0
    for j in range(4):
        h = f"{'saw' if sg > 0 else 'low'}{j}"; r[h] = (padre, piv, (giro, 0, 0), [(-1.5, -1.5, -4, 3, 3, 5), (-.5, (1.2 if sg > 0 else -4.2), -3.6, 1, 3, 3), (-.5, (4 if sg > 0 else -5.2), -2.8, 1, 1, 1)], "diente"); padre, piv, giro = h, (0, 0, -3.8), curva_
    return r
p |= {"head": ("body", (0, 0, -8.5), m0, [(-8, -8, -9, 16, 14, 10), (-7, -9, -8, 14, 2, 9), (-6, -6, -16, 12, 10, 8), (-4, -4.5, -21, 8, 8, 6), (-2.5, -3, -24, 5, 5, 4)], "cabeza"), "eyes": ojos(6.4, -3.6, -13.5, 3), "jaw": ("head", (0, 5, -3), (.06, 0, 0), [(-4.5, 0, -13, 9, 4, 13), (-6.5, -1, -5, 13, 5, 6), (-2.5, .4, -17, 5, 3, 5)], "mandibula"), "gola": ("head", (0, 3.6, -3), m0, [(-4, 0, -15, 8, 1, 14)], "paladar")}
p |= sierra("head", 3.2, 1, -.12) | {k: (v[0], ((0, 0, -10) if k == "low0" else v[1]), *v[2:]) for k, v in sierra("jaw", 0, -1, .14).items()}
p |= {"d1": lamina("body", (0, -9.2, 0), 17, 14, True, -.05), "caudal": lamina("b6", (0, 0, 4), 42, 16, None), "quilla": ("b6", (0, 0, 0), m0, [(-4, -.5, -2, 8, 1, 9)], "extra"), **paleta("fin", "body", (-8, 5, -3), (0, .4, -.28), 24, 13)}
luna = lambda u, v: (.62 * abs(v) ** 1.15 <= u <= .34 + .66 * abs(v) ** .9 if abs(v) > .12 else u < .42)
K = dict(base=(74, 92, 112), osc=(40, 52, 70), panza=(224, 226, 220), claro=(134, 150, 162), acento=(58, 74, 94), iris=(40, 44, 52), aleta=(60, 76, 96), borde=(36, 46, 62), ojo=(0, 0, 0, 3), nariz=((-21, -1.4),), agallas=(-8.6, 5, -4, 5), vientre=.6,
    dib=lambda k, z, g, r, x: "acento" if g > .6 and k < .5 else None, formas={"d1": vela_tiburon(), "caudal": luna, "fin": remera}, extra=lambda i, g, r: ((40, 52, 70), 0))
def anim_edestus(p):
    A = nadar(p, dict(dur=1.9, a0=.03, a1=.55, exp=2.6, vueltas=.6, remo=.07, pliega=.2, vaiven=.7, rolido=.03, rapido=.45)); 
    # No corta como tijera: baja la cabeza entera con la boca abierta, y la sube.
    A["attack"] = golpe(.8, {"body.r": [(0, m0), (.16, (-.12, 0, 0)), (.34, (.12, 0, 0), ENTRA), (.52, (-.06, 0, 0)), (.8, m0)], "head.r": [(0, m0), (.16, (-.42, 0, 0), SALE), (.34, (.4, 0, 0), ENTRA), (.52, (-.24, 0, 0)), (.8, m0)], "jaw.r": [(0, m0), (.16, (.5, 0, 0), SALE), (.34, (.3, 0, 0)), (.46, (.0, 0, 0), ENTRA), (.8, m0)], "b1.r": [(0, m0), (.2, (.1, 0, 0)), (.36, (-.1, 0, 0)), (.8, m0)]})
    return A
sumar("Edestus", (256, 256), 1.0, p, K, anim_edestus)

# Listracanthus: del cuerpo se sabe poquísimo. Se arma según el relato de Zangerl: largo como una anguila y cubierto de púas con barbas, como plumas.
p = cuerpo(16, -20, (8, 8, 10), [(8, 8, 8, 0), (8, 8, 8, 0), (7, 7, 8, 0), (6, 6, 8, 0), (5, 5, 8, 0), (4, 4, 8, 0), (2, 3, 8, 0)])
p |= {"head": ("body", (0, 0, -4.5), m0, [(-4, -3.6, -6, 8, 7, 7), (-3.5, -3, -10, 7, 5, 5), (-2.5, -2, -12, 5, 4, 3)], "cabeza"), "eyes": ojos(3.7, -2.2, -8.6), **boca(6, 2, 11, 1.8, 0, 7), "teeth": ("head", (0, 1.6, 0), m0, dientes(2.6, ((-10.6, 1), (-9, 1), (-7.4, 1), (-5.8, 1)), 0), "diente")}
for i, (h, a, L) in enumerate((("body", 4, 9), ("b1", 4, 8), ("b2", 4, 8), ("b3", 3.5, 8), ("b4", 3, 8), ("b5", 2.5, 8), ("b6", 2, 8), ("b7", 1.5, 7))):
    alto = (8, 9, 9, 8, 7, 6, 5, 4)[i]; z = -4 if i == 0 else 0; n = f"pl{i}"
    p[n] = lamina(h, (0, -a + .4, z), alto, L, True, .0)
    for l, q in (("r", 1), ("l", -1)): p[f"{l}_pl{i}"] = (h, (-q * (a - .6), -a * .35, z), (0, 0, q * .5), [((-alto + 2 if q > 0 else 0), -.5, 0, alto - 2, 1, L)], "aleta"); p[f"{l}_pm{i}"] = (h, (-q * (a - .6), a * .45, z), (0, 0, -q * .35), [((-alto + 3 if q > 0 else 0), -.5, 0, alto - 3, 1, L)], "aleta")
p["caudal"] = lamina("b7", (0, 0, 6), 6, 10, None)
def pluma(u, v):
    """Cada púa nace adelante, se curva hacia atrás y larga barbas."""
    for n in (0, 4):
        d = u * 8 - n - 3.4 * v ** 1.5
        if v <= 1 and (-.2 <= d < 1.1 or 1.1 <= d < 2.7 and v > .15 and int(v * 9) % 2 == 0): return True
    return False
K = dict(base=(104, 82, 94), osc=(58, 44, 58), panza=(188, 164, 158), claro=(146, 120, 126), acento=(84, 62, 76), iris=(226, 200, 78), aleta=(232, 212, 170), borde=(190, 158, 112), ojo=(0, 0, 0, 2), agallas=(-4, 4, -1.8, 2), escamas=1, lisa=False,
    dib=lambda k, z, g, r, x: "osc" if r > .7 and k < .7 else "acento" if g > .6 else None, formas={**{f"pl{i}": pluma for i in range(8)}, **{f"pm{i}": pluma for i in range(8)}, "caudal": lambda u, v: abs(v) <= (1 - u) ** .8})
def anim_listra(p):
    A = nadar(p, dict(dur=1.7, a0=.1, a1=.7, exp=.9, vueltas=1.2, remo=0, pliega=0, mordida=(.5, .7, 1.5)))
    # Las púas se abren y se cierran en ola.
    for k, a in A.items():
        if k == "attack": continue
        for i in range(8):
            for l, v in (("r", 1), ("l", -1)):
                for q, m in (("pl", .16), ("pm", .12)): a["huesos"][f"{l}_{q}{i}"] = {"r": [(round(a["dur"] * j / 24, 4), (0, 0, v * m * s(TAU * ((2 if k == "idle" else 1) * j / 24 - i * .13)) * (1 if q == "pl" else -1)), RECTO) for j in range(25)]}
    return A
sumar("Listracanthus", (256, 256), .45, p, K, anim_listra)


# ---------- los otros ----------
# Tullimonstrum: tubo blando con segmentos, trompa con articulaciones y pinza de dientitos, y los ojos en la punta de una barra.
p = cuerpo(16, -3, (7, 6, 10), [(7, 6, 5, 0), (6, 5, 5, 0), (5, 4, 5, 0), (3, 3, 4, 0)])
p |= {"f1": ("body", (0, .2, -4.5), (.12, 0, 0), [(-2, -2, -4, 4, 4, 5), (-1, -1, -9, 2, 2, 6)], "extra"), "f2": ("f1", (0, 0, -8.5), (.5, 0, 0), [(-1, -1, -8, 2, 2, 9)], "extra"), "head": ("f2", (0, 0, -7.5), (-.6, 0, 0), [(-1, -1, -5, 2, 2, 6), (-1.5, -1.2, -8, 3, 1, 4)], "extra"), "jaw": ("head", (0, .3, -4.5), (.08, 0, 0), [(-1.5, 0, -3.6, 3, 1, 4)], "extra"),
      "teeth": ("head", (0, -.3, -4.5), m0, dientes(1, ((-3.2, 1), (-1.8, 1)), 0), "diente"), "bar": ("body", (0, -2.8, -2), m0, [(-8, -.5, -.5, 16, 1, 1)], "extra"), "eyes": ("bar", (0, 0, 0), m0, [(-10, -1.5, -1.5, 3, 3, 3), (7, -1.5, -1.5, 3, 3, 3)], "ojo"),
      "d1": lamina("b2", (0, -2.3, 0), 3, 9, True), "caudal": lamina("b4", (0, 0, 2), 13, 10, None), "keel": lamina("b3", (0, 1.8, 0), 4, 7, False)}
def tully(i, g, r):
    h, lz, cara = i["hueso"], i["local"][2], i["cara"]
    if h in ("head", "jaw") and lz < -2.5: return (226, 190, 152), (g - .5) * .2
    if h == "bar": return (150, 108, 106), 0
    return ((108, 74, 82) if int(lz + 40) % 4 == 0 else (162, 118, 116)), (g - .5) * .2 + (.08 if cara == "up" else 0)
K = dict(base=(138, 96, 102), osc=(96, 62, 74), panza=(216, 178, 160), claro=(176, 134, 130), acento=(110, 74, 84), iris=(30, 26, 34), aleta=(176, 124, 118), borde=(110, 72, 80), ojo=(0, 0, 0, 3), extra=tully, agallas=(-3.6, 4, -.4, .8), lomo=False,
    dib=lambda k, z, g, r, x: "acento" if (z + 60) % 3 < .9 else None, formas={"d1": lisa(2), "caudal": lambda u, v: (v >= 0 and v <= .3 + u * .7 and u <= 1 - .25 * v) or (v < 0 and -v <= .3 + u * .45 and u <= .8), "keel": lisa(3)})
def anim_tully(p):
    trompa = lambda f, a: {"f1.r": (.14 * s(TAU * f), .16 * s(TAU * f + 1), 0), "f2.r": (.2 * s(TAU * f - .8), .1 * s(TAU * f), 0), "bar.r": (0, .05 * s(TAU * f), .05 * s(TAU * f + 1)), "head.r": (-.1 * s(TAU * f), 0, 0)}
    A = nadar(p, dict(dur=.75, a0=.06, a1=.55, exp=1.3, vueltas=.8, remo=0, vaiven=.4, quieto=5.0), trompa)
    A["attack"] = golpe(.5, {"f1.r": [(0, m0), (.12, (-.4, 0, 0)), (.24, (.3, 0, 0), SALE), (.5, m0)], "f2.r": [(0, m0), (.12, (.8, 0, 0)), (.24, (-.55, 0, 0), SALE), (.5, m0)], "head.r": [(0, m0), (.12, (-.3, 0, 0)), (.24, (.3, 0, 0)), (.5, m0)], "jaw.r": [(0, m0), (.14, (.9, 0, 0)), (.26, (0, 0, 0), ENTRA), (.5, m0)]}); return A
sumar("Tullimonstrum", (128, 128), .2, p, K, anim_tully)

# Amphicentrum: pez alto y chato, con pico, placas para moler, escamas en hileras altas y dorsal y anal largas.
rombo = [(3, 13, 0, 0), (5, 18, 0, 0)]
p = {"body": ("root", (0, 13, -2), m0, [(-2.5, -8, -5, 5, 15, 6), (-2, -10, -2, 4, 19, 6), (-1, -11.5, 0, 2, 22, 4), (-2, -9, 3, 4, 17, 3)], "cuerpo"), "head": ("body", (0, .5, -4.5), m0, [(-2.5, -6, -3, 5, 12, 4), (-2, -4, -5.5, 4, 9, 3), (-1.5, -1.5, -7.5, 3, 5, 3), (-1, -.2, -9, 2, 2, 2)], "cabeza"), "eyes": ojos(2.2, -3, -4.6, 3),
     "jaw": ("head", (0, 3, -4), (.06, 0, 0), [(-1, 0, -4.4, 2, 2, 5)], "mandibula"), "b1": ("body", (0, 0, 5.5), m0, [(-2, -7, 0, 4, 13, 4)], "cuerpo"), "b2": ("b1", (0, 0, 3.5), m0, [(-1.5, -4.5, 0, 3, 9, 4)], "cuerpo"), "b3": ("b2", (0, 0, 3.5), m0, [(-1, -2.5, 0, 2, 5, 4)], "cuerpo"),
     "d1": lamina("body", (0, -10.4, 1), 6, 10, True, -.42), "d2": lamina("b1", (0, -6.6, 1), 5, 7, True, -.6), "anal": lamina("body", (0, 9.4, 1), 6, 9, False, .42), "anal2": lamina("b1", (0, 5.6, 1), 5, 7, False, .6), "caudal": lamina("b3", (0, 0, 3), 18, 11, None), **paleta("fin", "body", (-2.2, 3, -3), (0, .6, -.5), 6, 4), **paleta("pelvic", "body", (-1.6, 7.5, 0), (0, .6, -.8), 3, 3)}
franjas = lambda k, z, g, r, x: "osc" if (z + 60) % 4 < 1 else "acento" if g > .62 else None
sumar("Amphicentrum", (128, 128), .2, p, dict(base=(196, 168, 88), osc=(142, 112, 58), panza=(236, 222, 168), claro=(222, 200, 128), acento=(214, 142, 70), iris=(232, 196, 92), aleta=(178, 110, 62), borde=(108, 62, 42), ojo=(0, 0, 0, 3), escamas=2, vientre=.8, lomo=False, cara=lambda z, y, g: "osc" if z > .2 else "acento" if z < -5.5 else None, dib=franjas,
    formas={"d1": lambda u, v: v <= 1 - .55 * u and u >= v * .3, "d2": lambda u, v: v <= .8 - .6 * u, "anal": lambda u, v: v <= 1 - .55 * u and u >= v * .3, "anal2": lambda u, v: v <= .8 - .6 * u, "caudal": lambda u, v: abs(v) <= .22 + .8 * u and u <= .36 + .64 * abs(v), "fin": remera, "pelvic": remera}),
    lambda p: nadar(p, dict(dur=.7, a0=.03, a1=.5, exp=1.4, vueltas=.5, remo=.45, pliega=.5, vaiven=.3, mordida=(.35, .5, 1))))

# Phlegethontia: más de 200 vértebras y ni una pata. Cabeza chica, liviana y de ojos grandes.
p = cuerpo(21.5, -9, (4, 4, 6), [(4, 4, 6, 0), (4, 4, 6, 0), (4, 4, 6, 0), (4, 4, 6, 0), (3, 3, 6, .4), (3, 3, 6, 0), (2, 2, 6, .4), (1, 1, 6, .4)], [(4, 4, 6, 0), (4, 4, 6, 0), (3, 3, 5, .3)])
p |= {"head": ("f3", (0, 0, -4.5), m0, [(-2, -1.8, -4, 4, 3, 5), (-1.5, -1.3, -6, 3, 2, 3), (-1, -1, -7, 2, 2, 2)], "cabeza"), "eyes": ojos(1.8, -1.5, -4, 2), "jaw": ("head", (0, .9, 0), (.02, 0, 0), [(-1.5, 0, -6.4, 3, 1, 7)], "mandibula"), "tongue": ("jaw", (0, -.3, -3), m0, [(-.5, 0, -3, 1, 1, 3)], "lengua")}
def anim_phle(p, vel):
    # En tierra cada punto del cuerpo pasa por donde pasó la cabeza: la onda corre hacia atrás a la velocidad de avance.
    b, fr = cadena(p); huesos = [*fr[::-1], "body", *b]; L = 6.0; lam = 37.0
    def rep(v, amp, n=24):
        dur = round(lam / v, 3)
        def f_(f):
            r = {}; k = len(fr); th = lambda i: amp * s(TAU * (f - i * L / lam)); r["body.r"] = (0, th(k), 0); ant = th(k)
            for i, h in enumerate(b): r[f"{h}.r"] = (0, th(k + i + 1) - ant, 0); ant = th(k + i + 1)
            ant = th(k)
            for i, h in enumerate(fr): r[f"{h}.r"] = (0, th(k - i - 1) - ant, 0); ant = th(k - i - 1)
            r["head.r"] = (-.05, -ant * .8, 0); r["body.p"] = (-amp * lam / TAU * c(TAU * (f - k * L / lam)) * 1.0, 0, 0); return r
        return ciclo(p, dur, n, f_)
    A = {"walk": rep(vel, .62), "run": rep(vel * 2, .72), "swim": nadar(p, dict(dur=.75, a0=.15, a1=.75, exp=.8, vueltas=1.3, remo=0))["swim"]}
    ese = lambda i: .95 * s(i * .95 + .4); D = 7.0; mira = saltos(((1.2, .5), (2.8, -.4), (4.6, .15), (6, 0)), .3) + [(D, 0)]
    def idle(f):
        t = f * D; g = curva(mira, t); r = {"body.r": (0, .3, 0)}
        for i, h in enumerate(b): r[f"{h}.r"] = (0, ese(i) + .03 * s(TAU * f - .5 * i), 0)
        for i, h in enumerate(fr): r[f"{h}.r"] = (-.1 if i == 0 else .0, -.5 * s(i * 1.3 + .6) + g * .2, 0)
        r["head.r"] = (.1 + .04 * s(TAU * 2 * f), g * .5, 0); r["tongue.p"] = (0, 0, 0); return r
    A["idle"] = ciclo(p, D, 56, idle)
    A["attack"] = golpe(.42, {"f1.r": [(0, m0), (.1, (-.35, .3, 0)), (.2, (.1, 0, 0), SALE), (.42, m0)], "f2.r": [(0, m0), (.1, (.2, -.7, 0)), (.2, (0, 0, 0), SALE), (.42, m0)], "f3.p": [(0, m0), (.1, (0, 0, 2)), (.2, (0, 0, -2.5), SALE), (.42, m0)], "head.r": [(0, m0), (.1, (-.3, 0, 0)), (.2, (.1, 0, 0), ENTRA), (.42, m0)], "jaw.r": [(0, m0), (.12, (.8, 0, 0)), (.2, (0, 0, 0), ENTRA), (.42, m0)]})
    A["walk"]["velocidad"] = vel; A["run"]["velocidad"] = vel * 2; return A | {"breathe": respirar("f3", .7, 1.5)}
sumar("Phlegethontia", (128, 128), .25, p, dict(base=(62, 58, 68), osc=(34, 32, 42), panza=(204, 126, 78), claro=(104, 84, 82), acento=(224, 184, 82), iris=(238, 206, 96), aleta=(0, 0, 0), ojo=(0, 0, 0, 2), vientre=.7, lisa=True, formas={},
    dib=lambda k, z, g, r, x: "acento" if (z + 60) % 7 < 1.1 else "osc" if k < .3 else None, cara=lambda z, y, g: "acento" if z > .2 else None), lambda p: anim_phle(p, 704 * .18 ** 2 / .25))

# Pholiderpeton: cráneo hondo y angosto con colmillos, tronco de anguila, patas cortas pero firmes y cola con aleta. Nada como cocodrilo y sale a la orilla.
p = cuerpo(18, -26, (13, 11, 14), [(13, 11, 9, 0), (13, 11, 9, 0), (12, 10, 9, 0), (9, 9, 9, -.3), (7, 9, 9, 0), (5, 8, 9, 0), (3, 7, 9, 0), (2, 5, 8, 0)], [(12, 10, 5, -.2)])
p = {k: ((v[0], v[1], ({"b4": .05, "b5": .04, "b7": -.03}.get(k, 0), 0, 0), *v[3:])) for k, v in p.items()}
p |= {"head": ("f1", (0, -.6, -4), m0, [(-6, -5, -8, 12, 7, 9), (-5, -5.6, -7, 10, 2, 8), (-5, -4.2, -14, 10, 6, 7), (-4, -3.4, -20, 8, 5, 7), (-3, -2.6, -22, 6, 4, 3), (-6.5, -1.8, -6, 13, 4, 7)], "cabeza"),
      "eyes": ("head", (0, 0, 0), m0, [(-5.3, -6.6, -9, 3, 3, 3), (2.3, -6.6, -9, 3, 3, 3)], "ojo"), "lids": ("head", (0, 0, 0), m0, [(-5.4, -3.6, -9.15, 3, 3, 3), (2.4, -3.6, -9.15, 3, 3, 3)], "cuerpo"), **boca(7, 3, 20, 1.6, 0, 11), "tongue": ("jaw", (0, -.4, -3), m0, [(-2, 0, -11, 4, 1, 11)], "lengua"),
      "teeth": ("head", (0, 1.4, 0), m0, dientes(3.4, ((-18.6, 2), (-16.8, 1), (-15, 1), (-13.2, 2), (-11.4, 1), (-9.6, 1), (-7.8, 1)), 0) + dientes(2.2, ((-21.4, 3),), 0), "diente"), "teeth2": ("jaw", (0, 0, 0), m0, dientes(2.9, ((-19.4, 3), (-16, 1), (-14.2, 1), (-12.4, 1), (-10.6, 1)), .1, True), "diente"),
      "throat": ("jaw", (0, 2, -1), m0, [(-4, 0, -9, 8, 2, 10)], "mandibula")}
for i, (h, y, a, l) in enumerate((("b4", -4.2, 4, 9), ("b5", -4.2, 6, 9), ("b6", -3.8, 7, 9), ("b7", -3.2, 6, 9), ("b8", -2.2, 5, 8))): p[f"fu{i}"] = lamina(h, (0, y, 0), a, l)
for i, (h, y, a, l) in enumerate((("b5", 4.2, 2, 9), ("b6", 3.8, 3, 9), ("b7", 3.2, 4, 9), ("b8", 2.2, 3, 8))): p[f"fd{i}"] = lamina(h, (0, y, 0), a, l, False)
p["caudal"] = lamina("b8", (0, 0, 7), 11, 9, None)
p |= pata_completa("arm", "body", (-5.6, 1, -3), 6, 6, (4, 3), (3, 4, 4, 3, 2)); p |= pata_completa("leg", "b3", (-5.2, .5, 4), 6, 6, (4, 3), (3, 4, 5, 4, 3))
PATAS = {"arm": (-12, -30, .45, (-.75, -.1, .8)), "leg": (-11.5, 5.5, .55, (-.7, -.2, -.8))}; p = quieto(p, PATAS)
def anim_pholi(p):
    N = dict(dur=1.7, a0=.08, a1=.55, exp=1.4, vueltas=1.0, remo=0, vaiven=1.2, mordida=(.55, .85, 2.5)); g = {"r": 1, "l": -1}
    recoge = lambda f, q, x, z, gi: (x * .72, z + 7.5, gi, 1.2, 5.5 + .5 * s(TAU * f), .5)
    def con_patas(cuadro, dur, n=24, loop=True, pies=recoge, rema=.1):
        if pies is None: return mover(p, PATAS, dur, loop, cuadro, None, n)
        # En el agua las patas van plegadas contra el tronco y lo acompañan; se calculan una sola vez.
        base = {h: v["r"][0][1] for h, v in mover(p, PATAS, 1, True, lambda f: {}, pies, 1)["huesos"].items()}
        def todo(f):
            q = {f"{h}.r": v for h, v in base.items()}
            for j, h in enumerate(("r_arm", "l_leg", "l_arm", "r_leg")): x, y, z = base[h]; q[f"{h}.r"] = (x, y, z + rema * s(TAU * f - 1.5 * j)); x, y, z = base[h + "2"]; q[f"{h}2.r"] = (x + rema * s(TAU * f - 1.5 * j - .8), y, z)
            return {**q, **cuadro(f)}
        return ciclo(p, dur, n, todo)
    def nada(amp):
        def f_(f):
            o = onda(p, f, N["a0"] * amp, N["a1"] * amp, 1.4, 1.0); return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "body.r": (0, o["body"], .03 * s(TAU * f)), "body.p": (1.2 * amp * s(TAU * f + 1.2), 0, 0), "jaw.r": (.02, 0, 0)}
        return f_
    A = {"swim": con_patas(nada(1), 1.7)}
    # En tierra: el tronco serpentea y las patas pisan en diagonal, como una salamandra enorme.
    vel = .8 * .09 * 20 * 16 / .5; dg = {"r_arm": 0, "l_leg": .08, "l_arm": .5, "r_leg": .58}
    def camina(f):
        w = lambda q: s(TAU * (f - q)); r = {"body.p": (0, .25 * c(2 * TAU * f), 0), "body.r": (.015 * c(2 * TAU * f), .2 * w(-.25) * -1, .03 * w(0)), "f1.r": (-.05, .13 * w(-.25), 0), "head.r": (-.04 + .03 * c(2 * TAU * f), .06 * w(-.25), 0), "jaw.r": (.02, 0, 0), "throat.p": (0, .4 * w(0), 0)}
        for i, h in enumerate(cadena(p)[0]): r[f"{h}.r"] = (.03 if i == 3 else 0, (.13 if i < 3 else -.16) * (w(-.25) if i < 3 else w(-.25 + .1 * i)), 0)
        return r
    viaje = 19.0
    while True:
        try: A["walk"] = marcha(p, PATAS, vel, round(viaje / vel / .66, 3), .66, 2.6, dg, camina); break
        except AssertionError: viaje *= .95
    # Correr: trote apurado, con el tronco más levantado y doblándose más para alargar el paso. La cola va detrás como un látigo.
    def corre(f):
        w = lambda q: s(TAU * (f - q)); r = {"body.p": (0, -1.6 + .5 * c(2 * TAU * f), 0), "body.r": (-.03 + .025 * c(2 * TAU * f), -.3 * w(-.25), .05 * w(0)), "f1.r": (-.06, .19 * w(-.25), 0), "head.r": (-.05 + .04 * c(2 * TAU * f), .09 * w(-.25), 0), "jaw.r": (.14 + .04 * w(0), 0, 0), "throat.p": (0, .5 * w(0), 0)}
        for i, h in enumerate(cadena(p)[0]): r[f"{h}.r"] = (.03 if i == 3 else 0, .19 * w(-.25) if i < 3 else -.14 * w(-.25 + .1 * i), 0)
        return r
    viaje = 24.0
    while True:
        try: A["run"] = marcha(p, PATAS, vel * 2, round(viaje / (vel * 2) / .52, 3), .52, 3.6, dg, corre); break
        except AssertionError: viaje *= .95
    D = 9.0; mira = saltos(((1.5, .3), (4, -.25), (6.5, 0)), .6) + [(D, 0)]
    def quieto_(f):      # echado en la orilla: respira con la garganta, mira y mueve la cola
        t = f * D; m = curva(mira, t); r = {"body.p": (0, .15 * s(TAU * 3 * f), 0), "f1.r": (-.04, m * .4, 0), "head.r": (-.06, m * .5, 0), "throat.p": (0, 1.0 * max(0, s(TAU * 6 * f)), 0), "jaw.r": (.03 + (.45 * max(0, s(math.pi * (t - 6.8) / 1.4)) if 6.8 < t < 8.2 else 0), 0, 0)}
        for i, h in enumerate(cadena(p)[0]): r[f"{h}.r"] = (0, (.06 if i < 3 else .11) * s(TAU * f - .5 * i) + .05, 0)
        return r
    A["idle"] = con_patas(quieto_, D, 72, pies=None)
    guino = [(0, m0, RECTO)] + [k for t in (1.6, 4.2, 7.4) for k in ((t, m0, SUAVE), (t + .08, (0, -3, 0), SUAVE), (t + .16, (0, -3, 0), SUAVE), (t + .3, m0, SUAVE))] + [(D, m0, RECTO)]; A["idle"]["huesos"]["lids"] = {"p": guino}
    def acecha(f):       # flotando con los ojos y las narinas afuera
        o = onda(p, f, .02, .16, 1.2, .9); return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "f1.r": (-.08, 0, 0), "head.r": (-.05, .05 * s(TAU * f), 0), "body.p": (0, .4 * s(TAU * 2 * f), 0)}
    A["lurk"] = con_patas(acecha, 6.0, 48, pies=lambda f, q, x, z, gi: (x * .95, z + 2, gi, .5, 3.5 + .5 * s(TAU * f), .2))
    def agarra(f):       # el giro de la muerte, a medias: sacude y rueda
        o = onda(p, f, .25, .5, .8, .8); return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "body.r": (0, .15 * s(TAU * f), .55 * s(TAU * f)), "head.r": (0, -.42 * s(TAU * f + .4), .2 * s(TAU * f)), "jaw.r": (.28, 0, 0)}
    A["grab"] = con_patas(agarra, .7, rema=.25)
    A["attack"] = golpe(.55, {"f1.r": [(0, m0), (.1, (-.25, 0, 0)), (.2, (.12, 0, 0), ENTRA), (.32, (.08, .2, 0)), (.44, (.05, -.18, 0)), (.55, m0)], "f1.p": [(0, m0), (.1, (0, 0, 1.5)), (.2, (0, 0, -3), SALE), (.55, m0)], "head.r": [(0, m0), (.1, (-.3, 0, 0)), (.2, (-.05, 0, 0)), (.32, (0, .22, .2)), (.44, (0, -.2, -.2)), (.55, m0)], "jaw.r": [(0, m0), (.12, (.9, 0, 0), SALE), (.2, (.08, 0, 0), ENTRA), (.55, m0)]})
    return A | {"breathe": respirar("f1", .4, 1.8)}
aleta_c = {**{f"fu{i}": (lambda u, v, i=i: v <= (min(1, .25 + u) if i == 0 else 1) * (.9 + .1 * s(u * 8 + i))) for i in range(5)}, **{f"fd{i}": (lambda u, v, i=i: v <= (min(1, .3 + u) if i == 0 else 1)) for i in range(4)}, "caudal": lambda u, v: abs(v) <= math.sqrt(max(0, 1 - u ** 2)) * .95}
sumar("Pholiderpeton", (256, 256), .5, p, dict(base=(82, 90, 58), osc=(44, 50, 38), panza=(196, 180, 124), claro=(126, 128, 82), acento=(110, 114, 68), iris=(236, 182, 52), aleta=(70, 74, 50), borde=(40, 44, 34), ojo=(0, 0, 0, 3), nariz=((-21, -1.2),), escamas=2, linea=(.45,), vientre=.72,
    dib=lambda k, z, g, r, x: "osc" if g > .58 and k < .62 else "acento" if g < .38 and k < .5 else None, formas=aleta_c), anim_pholi)
