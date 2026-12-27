"""Los animales del Cretácico, versión detallada: dos bípedos, dos saurópodos, un acorazado, un mamífero y dos tortugas.

Las patas tienen muslo, canilla, metatarso y dedos, y se resuelven solas a partir de dónde pisa cada pie. El mismo armado sirve para
quien anda en puntas de pie (metatarso largo) y para quien pisa con columnas (metatarso corto y casi vertical).
La anatomía sale de los fósiles; los colores no se conocen.
"""
import math
import numpy as np
import random
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU, ondas, temblor, valor
from carbonifero import golpe
from anatomia import armazon, ciclo_pie, resolver, rot, ruido
from tetrapodos import curva, saltos

s, c = math.sin, math.cos
m0 = (0, 0, 0)
LADOS = (("r", 1), ("l", -1))


# ---------- armado ----------
def seg(w, h, l, z=0, dy=0, e=1):
    """Tramo redondeado: dos o tres cajas cruzadas."""
    m = min(w, h)
    if m < 4: t = [(w, h)]
    elif m < 9: a = max(1, round(m * .2)); t = [(w, h - 2 * a), (w - 2 * a, h)]
    else: t = [(w, round(h * .5)), (round(w * .84), round(h * .8)), (round(w * .56), h)]
    return [(-a / 2, -b / 2 + dy, z + .02 * i, a, b, l + e) for i, (a, b) in enumerate(t)]


def tubo(tramos, z):
    """Tronco: (ancho, alto, largo, corrimiento en y) de adelante hacia atrás."""
    r = []
    for w, h, l, dy in tramos: r += seg(w, h, l, z, dy); z += l
    return r


def cadena(n, padre, piv, tramos, adelante=False):
    """Cuello o cola: (ancho, alto, largo, giro) por hueso. Cada hueso se afina hacia el siguiente."""
    p = {}
    for i, (w, h, l, rx) in enumerate(tramos):
        w1, h1 = tramos[i + 1][:2] if i + 1 < len(tramos) else (w, h); a = l // 2; b = l - a; w2, h2 = round((w + w1) / 2), round((h + h1) / 2)
        p[f"{n}{i + 1}"] = (padre, piv, (rx, 0, 0), seg(w, h, a, -a - 1 if adelante else -1, 0, 2 if adelante else 1) + seg(w2, h2, b, -l - 1 if adelante else a, 0), "cuerpo")
        padre, piv = f"{n}{i + 1}", (0, 0, -l if adelante else l)
    return p


def espejo(cajas, sg): return [((b[0] if sg > 0 else -b[0] - b[3]), *b[1:]) for b in cajas]


def par(n, padre, piv, giro, cajas, zona):
    return {f"{l}_{n}": (f"{l}_{padre[1:]}" if padre[0] == "*" else padre, (sg * piv[0], *piv[1:]), (giro[0], sg * giro[1], sg * giro[2]), espejo(cajas, sg), zona) for l, sg in LADOS}


def pata(n, padre, piv, largos, muslo, canilla, meta, hk, dedos, garras, zona="pata"):
    """largos: (muslo, canilla, metatarso); muslo, canilla y meta: (ancho, fondo); hk: alto del nudillo; dedos y garras: cajas desde el nudillo, lado derecho."""
    A, B, M = largos; r = {}
    (a, d), (a2, d2), (a3, d3) = muslo, canilla, meta
    r |= par(n, padre, piv, m0, [(-a / 2, -a * .4, -d / 2, a, round(A * .62 + a * .4), d), (-a / 2 + .5, 0, -d / 2 + 1, a - 1, A + 1, d - 2 if d > 4 else d - 1)], zona)
    r |= par(n + "2", "*" + n, (0, A, 0), m0, [(-a2 / 2 - .5, -.6, -d2 / 2 - .2, a2 + 1, round(B * .5), d2 + 1), (-a2 / 2, 0, -d2 / 2 + .1, a2, B + 1, d2)], zona)
    r |= par(n + "3", "*" + n + "2", (0, B, 0), m0, [(-a3 / 2, -.6, -d3 / 2, a3, math.ceil(M) + 1, d3)], "pie")
    r |= par(n + "4", "*" + n + "3", (0, M, 0), m0, dedos, "pie")
    if garras: r |= par(n + "5", "*" + n + "4", m0, m0, garras, "garra")
    return r


def piso(p, q, v, tal=0., alto=0., garra=0., x=None, z=None, g=None):
    """Tobillo, pie y dedos para apoyar el nudillo. v: (x, z, guiñada, polo, inclinación del metatarso, alto del nudillo)."""
    F = rot(0, v[2] if g is None else g, 0); pie = F @ rot(-v[4] + tal, 0, 0)
    nud = np.array([v[0] if x is None else x, 24 - v[5] - alto, v[1] if z is None else z])
    return nud - pie @ np.array(p[q + "4"][1], float), pie, F @ rot(garra, 0, 0)


def ambos(P): return {f"{l}_{n}": (sg * v[0], v[1], sg * v[2], (sg * v[3][0], *v[3][1:]), v[4], v[5]) for n, v in P.items() for l, sg in LADOS}


def quieto(p, P):
    p = dict(p); R, O = armazon(p)
    for q, v in ambos(P).items():
        a, falta = resolver(p, q, R, O, *piso(p, q, v), v[3]); assert falta < .7, f"{q} no llega por {falta:.1f}"
        for h, g in zip((q, q + "2", q + "3", q + "4"), a): p[h] = (*p[h][:2], g, *p[h][3:])
    return p


def mover(p, P, dur, loop, cuerpo, pies=None, n=24, **mas):
    """pies(f, q, v) -> lo que cambia de piso(): dict con tal, alto, garra, x, z, g; o None para que la pata cuelgue como en reposo."""
    H, antes, peor = {}, {}, 0
    for i in range(n + 1):
        f = i / n; t = round(dur * f, 4); g, k_ = {}, {}
        for k, v in cuerpo(f).items():
            h, que = k.split(".")
            if h in p: (g if que == "r" else k_)[h] = v; H.setdefault(h, {}).setdefault(que, []).append((t, tuple(float(e) for e in v), RECTO))
        R, O = armazon(p, g, k_)
        for q, v in ambos(P).items():
            como = pies(f, q, v) if pies else {}
            if como is None: continue
            a, falta = resolver(p, q, R, O, *piso(p, q, v, **{k: e for k, e in como.items() if k != "polo"}), como.get("polo", v[3])); peor = max(peor, falta)
            for h, e in zip((q, q + "2", q + "3", q + "4"), a):
                e = [x - y for x, y in zip(e, p[h][2])]; w = antes.get(h, m0)
                e = antes[h] = tuple(x - TAU * round((x - o) / TAU) for x, o in zip(e, w)); H.setdefault(h, {}).setdefault("r", []).append((t, e, RECTO))
    assert peor < 1.0, f"Una pata no llega al suelo por {peor:.2f} px"
    return {"dur": dur, "loop": loop, "huesos": H, **mas}


def marcha(p, P, vel, viaje, apoyo, alza, fases, cuerpo, talon=.7, abre=.8, garra=1., n=24):
    """vel: px por segundo en el juego. El pie apoyado retrocede justo eso. Si la pata no llega, acorta el paso."""
    for _ in range(40):
        dur = round(viaje / vel / apoyo, 3); real = vel * dur * apoyo
        def pies(f, q, v):
            dz, fuera, tal, alto, gar = ciclo_pie(f + fases[q], real, apoyo, alza, talon, abre)
            return dict(x=v[0] + (-fuera if v[0] < 0 else fuera), z=v[1] + dz, tal=tal, alto=alto, garra=gar * garra)
        try: return mover(p, P, dur, True, cuerpo, pies, n, velocidad=vel)
        except AssertionError: viaje *= .95
    raise AssertionError("no hay paso posible")


# ---------- pintura ----------
def piel(K):
    """K: colores y funciones. dib(k, z, g, r, x) -> nombre de color; cara(x, y, z, g) para la cabeza; laminas {hueso: f(u, v, y, lz) -> color, "" (nada) o nombre}."""
    def f(i):
        z, k, cara, x, y, cw, ch = (i[q] for q in ("zona", "k", "cara", "x", "y", "cw", "ch")); px, py, pz = i["p"]; lx, ly, lz = i["local"]; h = i["hueso"]
        esc = K.get("grano", .3); r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * esc, py * esc, pz * esc, K.get("semilla", 9)); ir = K["iris"]; hondo = tuple(int(v * .7) for v in ir)
        n = h[2:] if h[:2] in ("r_", "l_") else h; L = K.get("laminas", {}).get(n)
        if L:
            b = i["caja0"] if i["caja"] == 0 else i["cajas"][i["caja"]]; mn = min(b[3:]); fino = {"west": b[3], "east": b[3], "up": b[4], "down": b[4], "north": b[5], "south": b[5]}[cara] == mn
            u = (lz - b[2]) / b[5]; v = abs(lx) / b[3] if b[4] == 1 else (b[1] + b[4] - ly) / b[4]
            col = L(u, v, lz, ly) if fino else (L(u, v, lz, ly) and None if mn == 1 else L(u, v, lz, ly))
            if not col: return (0, 0, 0, 0), 0
            return (K[col] if isinstance(col, str) else col), (r - .5) * .1 + (.05 if cara == "up" else 0)
        if z == "ojo":
            if cara not in ("west", "east"): return ir if cara == "up" else hondo, 0
            t = i["ch"]
            if t == 2:
                ade = x == (1 if cara == "west" else 0); return (*((16, 13, 14) if ade and y == 1 else tuple(int(v + (255 - v) * .6) for v in ir) if ade else ir if y == 0 else hondo), 255), 0
            cen = (t - 1) / 2; d = math.hypot(x - cen, y - cen)
            if (x, y) == ((0 if cara == "east" else t - 1) + (1 if t > 3 else 0) * (1 if cara == "east" else -1), 0 if t < 4 else 1): return (255, 250, 238, 255), 0
            if t == 3:
                q = x if cara == "west" else 2 - x; return (*((255, 250, 238) if (q, y) == (0, 0) else (18, 14, 15) if q < 2 and y < 2 else ir if y < 2 else hondo), 255), 0
            if K.get("pupila") == "raya": return (*((16, 13, 14) if abs(x - cen) < .6 and 0 <= y < t else ir if y < t / 2 else hondo), 255), 0
            return (*((16, 13, 14) if d < t * .34 else ir if y < t / 2 else hondo), 255), 0
        if z == "parpado": return K.get("parpado", K["osc"]), .1
        if z == "diente": return (238, 230, 208), .1 * (1 - k)
        if z == "garra": return K.get("garra", (52, 45, 42)), .1 if cara == "up" else 0
        if z == "lengua": return (182, 88, 92), 0
        if z == "extra": return K["extra"](i, g, r)
        pelo = K.get("pelo"); tam = K.get("escama", 3); largo, alto = (y, x) if cara in ("up", "down") else (x, y)
        if pelo: luz = (-.1 if (largo + alto * 2 + int(r * 3)) % 4 == 0 else .05 if (largo + alto * 2) % 4 == 2 else 0) + (r - .5) * .1 + (g - .5) * .16
        else: e = (largo + (alto // 2 % 2) * (tam // 2)) % tam; luz = (-.08 if e == 0 or tam > 3 and alto % tam == 0 else .03 if e == 1 else 0) + (r - .5) * .08 + (g - .5) * .16
        if z == "pie": return K["pies"], luz + (-.12 if K.get("escudetes", True) and cara in ("north", "up") and largo % 2 == 0 else 0)
        if z == "pata":
            lejos = (py - K.get("rodilla", 12)) / 8; d = K["pata"](py, pz, g, lejos) if "pata" in K else "pies" if lejos > .6 + .5 * (g - .5) else None
            if i["N"][0] * px < 0 and i["N"][1] > -.3 and lejos < .4: d = "claro"
            return K[d or "base"], luz
        if z == "mandibula":
            if cara == "up": return (156, 78, 82), luz
            return (K["pico"] if "pico" in K and lz < K["pico_z"] else K["panza"] if k > .25 else K["claro"]), luz
        if z == "cabeza":
            if "pico" in K and lz < K["pico_z"]: return K["pico"], luz * .5
            if cara in ("west", "east", "up"):
                for nx, ny, nz in K.get("nariz", ()):
                    if abs(lz - nz) < .6 and (cara == "up" and ny is None and abs(abs(lx) - nx) < .6 or cara != "up" and ny is not None and abs(ly - ny) < .6): return (22, 16, 18, 255), 0
                d = K["cara"](lx, ly, lz, g) if "cara" in K else None
                if d: return K[d], luz
            if cara == "down": return K["panza"], luz
            return K.get("rostro", K["base"]), luz
        borde = K.get("vientre", .72) + .1 * (g - .5)
        if cara == "down" and k > .45 or k > borde and cara != "up": return K["panza"], luz - .03
        d = K["dib"](k, pz, g, r, px) if "dib" in K and cara != "down" else None
        return K[d] if d else K["claro"] if k > borde - .13 else K["base"], luz
    return f


FORMAS, ANIMACIONES, HECHO = {}, {}, {}


def sumar(n, tam, escala, p, P, K, anim):
    p = quieto(p, P); pintor = piel(K)
    def con_caja(i): i["cajas"] = p[i["hueso"]][3]; i["caja0"] = i["cajas"][0]; return pintor(i)
    FORMAS[n] = dict(tam=tam, escala=escala, partes=p, piel=con_caja, zonas={}); HECHO[n] = P; ANIMACIONES[n] = lambda q: cerrar(anim(q, P))


def ojos(x, y, z, t):
    """Ojos y párpados: los párpados duermen adentro de la cabeza y salen para cerrar. "lids" solo lleva la cuenta (ver cerrar)."""
    return {"eyes": ("head", m0, m0, [(-x - .4, y, z, 1, t, t), (x - .6, y, z, 1, t, t)], "ojo"), "lids": ("head", m0, m0, [], "parpado"),
            "r_lid": ("head", m0, m0, [(-x + .45, y - .1, z - .1, 1, t, t)], "parpado"), "l_lid": ("head", m0, m0, [(x - 1.45, y - .1, z - .1, 1, t, t)], "parpado")}


def cerrar(A):
    """Pasa la pista de "lids" (de 0 a 1 en y) a los dos párpados."""
    for a in A.values():
        l = a["huesos"].pop("lids", None)
        if l:
            for n, sg in LADOS: a["huesos"][f"{n}_lid"] = {"p": [(k[0], (-sg * 1.0 * k[1][1], 0, 0), *k[2:]) for k in l["p"]]}
    return A


# ---------- movimientos compartidos ----------
def largos(p, l): return sorted((n for n in p if n[0] == l and n[1:].isdigit()), key=lambda n: int(n[1:]))


def pestanea(A, veces):
    d = A["dur"]; t = 1; A["huesos"]["lids"] = {"p": [(0, m0, RECTO)] + [k for v in veces for k in ((v, m0, SUAVE), (v + .07, (0, t, 0), SUAVE), (v + .13, (0, t, 0), SUAVE), (v + .24, m0, SUAVE))] + [(d, m0, RECTO)]}


def muerte(p, P, baja, lado=1, dur=.95):
    """Se le aflojan las patas y cae de costado. baja: cuánto desciende el cuerpo hasta quedar apoyado."""
    b, f = largos(p, "b"), largos(p, "f"); k = lambda t: 1 - (1 - min(1, t / .72)) ** 2 if t < .72 else 1 + .03 * s(math.pi * (t - .72) / .28)
    def cuadro(x):
        e = k(x); r = {"body.r": (.1 * s(math.pi * min(1, x * 1.5)), 0, lado * 1.5 * e ** 1.6), "body.p": (lado * baja * .35 * e, baja * e ** 1.8, 0), "head.r": (.25 * e, 0, lado * .2 * e), "jaw.r": (.3 * e, 0, 0), "lids.p": (0, max(0, min(1, (x - .5) / .3)), 0)}
        for i, h in enumerate(f): r[f"{h}.r"] = (.25 * e / len(f), 0, 0)
        for i, h in enumerate(b): r[f"{h}.r"] = (-.12 * s(math.pi * min(1, x * 1.2)), -lado * .1 * e, 0)
        for q in ambos(P): r[f"{q}.r"] = (.25 * e * (1 if "leg" in q else -1), 0, 0); r[f"{q}2.r"] = (.3 * e * (1 if "leg" in q else -1), 0, 0)
        return r
    return mover(p, P, dur, False, cuadro, lambda f, q, v: None, 20)


def une(antes, despues, dur, n=20):
    """Pasa de una pose a otra moviendo cuerpo y pies: devuelve cuerpo(f) y pies(f, q, v)."""
    ca, pa = antes; cb, pb = despues
    def cuerpo(f):
        e = f * f * (3 - 2 * f); a, b = ca(0), cb(0); return {k: tuple(x + (y - x) * e for x, y in zip(a.get(k, m0), b.get(k, m0))) for k in {**a, **b}}
    def pies(f, q, v):
        e = f * f * (3 - 2 * f); base = dict(tal=0., alto=0., garra=0., x=v[0], z=v[1], g=v[2], polo=v[3]); a, b = {**base, **(pa(0, q, v) if pa else {})}, {**base, **(pb(0, q, v) if pb else {})}
        return {k: (tuple(x + (y - x) * e for x, y in zip(a[k], b[k])) if k == "polo" else a[k] + (b[k] - a[k]) * e) for k in base}
    return cuerpo, pies


def acostarse(p, P, cuerpo, pies, dur, n=24): c_, p_ = une((lambda f: {}, None), (cuerpo, pies), dur); return mover(p, P, dur, False, c_, p_, n)


# ---------- bípedos ----------
def bipedo(p, P, vel, corre, M):
    """M: marcha y carrera (viaje, apoyo, alza, agache, rebote), gestos y posturas."""
    b, f = largos(p, "b"), largos(p, "f"); hy = 24 - p["body"][1][1]; nb, nf = len(b), len(f)
    brazos = [q for q in ("arm", "arm2", "arm3") if f"r_{q}" in p]
    def anda(rolido, giro, incl, cuello, cab, mece, agacha, rebote, brazo):
        def f_(x):
            v = s(TAU * x); d = lambda q=0.: c(2 * TAU * (x - .12 - q)); r = {"body.p": (-1.1 * v * rolido / .05, agacha + rebote * d(), 0), "body.r": (incl + .02 * d(.06), giro * c(TAU * x), rolido * v)}
            for i, h in enumerate(f): r[f"{h}.r"] = ((cuello if i == 0 else -cuello * .5) + (-.09 if i == 0 else .07) * d(.1), -giro * .7 * c(TAU * x) / nf, -rolido * .5 * v)
            r["head.r"] = (cab + .05 * d(.15), -giro * .3 * c(TAU * x), -rolido * .4 * v)
            for i, h in enumerate(b): r[f"{h}.r"] = ((-incl * .9 if i == 0 else 0) + .02 * d(.1 + .06 * i), -mece * (.5 + .9 * i / nb) * c(TAU * (x - .08 - .08 * i)), 0)
            for l, sg in LADOS:
                for j, q in enumerate(brazos): r[f"{l}_{q}.r"] = tuple(e * (sg if ax else 1) for ax, e in enumerate(brazo[j])) if j else (brazo[0][0] + .1 * d(.2), sg * brazo[0][1], sg * (brazo[0][2] + .03 * d(.1)))
            return r
        return f_
    fa = {"r_leg": 0, "l_leg": .5}; w, u = M["paso"], M["carrera"]
    A = {"walk": marcha(p, P, vel, *w[:3], fa, anda(*M["cuerpo"]), .8, .3, 1.3), "run": marcha(p, P, corre, *u[:3], fa, anda(*M["cuerpo2"]), .6, .3, 1.5)}

    if "embiste" in M: e = M["embiste"]; A["charge"] = marcha(p, P, e["vel"], *e["paso"], fa, anda(*e["cuerpo"]), .6, .3, 1.5)

    d = M.get("dura", 8.0); Q = M["quieto"]; R = Q.get("rapidez", .12); mira, alza, ladea = (saltos(Q.get(k, ()), R) + [(d, 0)] for k in ("mira", "alza", "ladea"))
    peso = [(0, 0), (d * .3, 0), (d * .4, 1), (d * .7, 1), (d * .8, 0), (d, 0)]; aire = Q.get("aire", 4)
    entre = lambda t, a, b_, r=.2: max(0, min(1, (t - a) / r, (b_ - t) / r))
    def idle(x):
        t = x * d; a = s(TAU * aire * x); g, al, la, pe = (curva(q, t) for q in (mira, alza, ladea, peso)); ag = max([entre(t, *q, .35) for q in Q.get("picotea", ())] or [0]); pc = sum(max(0, s(math.pi * (t - q) / .3)) if 0 < t - q < .3 else 0 for q in Q.get("picos", ())); sac = max([entre(t, *q) for q in Q.get("sacude", ())] or [0]); sa = sac * s(TAU * 7 * t)
        r = {"body.p": (-.7 * pe, .25 * a + .3 * pe + ag * 2.2, 0), "body.r": (.012 * a + ag * M.get("agacha", .38), .05 * g, -.03 * pe + .06 * sa), "jaw.r": (.02 + .22 * pc + .05 * max(0, a) * Q.get("jadea", 0), 0, 0)}
        for i, h in enumerate(f): r[f"{h}.r"] = ((al * .5 if i == 0 else al * .2) + ag * M.get("cuello_baja", 1.0) / nf + .15 * pc, g * .5 / nf + .1 * sa, 0)
        r["head.r"] = (al * .3 - ag * .1 + .2 * pc, g * .55 + .25 * sa, la + .2 * sa)
        for i, h in enumerate(b): r[f"{h}.r"] = (-ag * .3 if i == 0 else .01 * a, .07 * s(TAU * 2 * x - .55 * i) + .04 * pe - .08 * g * i / nb + .08 * sa, 0)
        for l, sg in LADOS:
            for j, q in enumerate(brazos): r[f"{l}_{q}.r"] = ((.06 * a if j == 0 else 0) + .3 * sac * (j == 0), sg * .15 * sac * s(TAU * 7 * t + sg), sg * (.03 * a + .12 * sac))
        return r
    A["idle"] = mover(p, P, d, True, idle, lambda x, q, v: dict(z=v[1] + (1.4 if q[0] == "r" else -1.4)), round(d * 14)); pestanea(A["idle"], Q.get("pestanea", (1.3, 3.9, 6.6)))

    # Echado: las canillas en el suelo y los pies planos debajo del pecho.
    baja = hy - M["echado"]; fila = lambda v: dict(tal=-(math.pi / 2 - v[4] - .06), z=M["pies_echado"], x=v[0] * 1.15, alto=-.3)
    def tendido(cuello, cab, cola, abre=0., parp=0., aire_=1.):
        def f_(x):
            a = s(TAU * x * aire_); r = {"body.p": (0, baja + .25 * a, 0), "body.r": (.0 + .012 * a, 0, 0), "head.r": tuple(cab), "lids.p": (0, parp, 0), "jaw.r": (.01, 0, 0)}
            for h, e in zip(f, cuello): r[f"{h}.r"] = e
            for i, h in enumerate(b): r[f"{h}.r"] = (M.get("cola_echada", -.03) if i == 0 else .01, cola * (.6 + .5 * i / nb) + .015 * a, 0)
            for l, sg in LADOS:
                for j, q in enumerate(brazos): r[f"{l}_{q}.r"] = tuple(e * (sg if ax else 1) for ax, e in enumerate(M["brazo_echado"][j]))
            return r
        return f_
    pies = lambda x, q, v: fila(v)
    ds = 5.0; sienta = tendido([(M["cuello_sentado"][0], 0, 0)] + [(M["cuello_sentado"][1], 0, 0)] * (nf - 1), (M["cuello_sentado"][2], 0, 0), .05)
    ms = saltos(((.8, .5), (2.0, -.4), (3.4, 0)), .15) + [(ds, 0)]
    def sit(x):
        r = sienta(x * 2 % 1 if x < 1 else 0); g = curva(ms, x * ds); r["head.r"] = (r["head.r"][0], g * .7, g * .2); r[f"{f[0]}.r"] = (r[f"{f[0]}.r"][0], g * .4, 0); return r
    A["sit"] = mover(p, P, ds, True, sit, pies, 60); pestanea(A["sit"], (1.6, 4.1))
    duerme = tendido(M["cuello_dormido"], M["cabeza_dormida"], M["cola_dormida"], parp=1)
    A["sleep"] = mover(p, P, 4.0, True, duerme, pies, 32); A["lie"] = acostarse(p, P, duerme, pies, 1.6)
    A["death"] = muerte(p, P, hy - M["costado"])
    return A


def golpe_de_cabeza(p, d, atras, lanza, abre, cuello=.35):
    f = largos(p, "f"); e = d / .45
    return {**{f"{h}.r": [(0, m0), (.1 * e, (-cuello, 0, 0), SALE), (.2 * e, (cuello * .9, 0, 0), ENTRA), (.3 * e, (cuello * .7, .15, 0)), (d, m0)] for h in f[:1]}, **{f"{h}.r": [(0, m0), (.1 * e, (cuello * .5, 0, 0)), (.2 * e, (-cuello * .5, 0, 0)), (d, m0)] for h in f[1:2]},
            f"{f[-1]}.p": [(0, m0), (.1 * e, (0, 0, atras)), (.2 * e, (0, 0, -lanza), SALE), (d, m0)], "head.r": [(0, m0), (.1 * e, (-.25, 0, 0)), (.2 * e, (.1, 0, 0)), (.3 * e, (.05, .2, .25)), (d, m0)], "jaw.r": [(0, m0), (.12 * e, (abre, 0, 0), SALE), (.2 * e, (.03, 0, 0), ENTRA), (d, m0)]}


# Gasparinisaura: cabeza redondeada con ojos enormes puestos bien arriba, brazos livianos, muslo corto y pierna larga de corredor.
p = {"body": ("root", (0, -7, 5), m0, tubo([(6, 9, 5, 1), (9, 12, 7, 1.2), (10, 13, 8, 1), (8, 11, 8, -.3)], -20), "cuerpo")}
p |= cadena("f", "body", (0, -2, -18), [(5, 6, 6, -.85), (4, 5, 6, .12)], True)
p |= {"head": ("f2", (0, -.5, -5.5), (.73, 0, 0), [(-3, -4.5, -4, 6, 7, 6), (-2, -5.2, -3, 4, 2, 5), (-3.5, -3, -3.5, 7, 4, 4), (-2.5, -3, -7, 5, 5, 4), (-2, -2, -9, 4, 4, 3), (-1.5, -1.4, -10, 3, 3, 2)], "cabeza"), **ojos(3.1, -4, -5, 3),
      "jaw": ("head", (0, 1.8, 0), (.02, 0, 0), [(-2, 0, -7, 4, 2, 7), (-1.5, -.2, -9, 3, 2, 3), (-2.5, -.6, -3, 5, 3, 4)], "mandibula"), "tongue": ("jaw", (0, -.3, -1), m0, [(-1, 0, -6, 2, 1, 5)], "lengua")}
p |= cadena("b", "body", (0, -1, 7), [(7, 10, 8, -.1), (6, 9, 8, -.02), (4, 8, 8, .04), (3, 7, 8, .05), (2, 5, 8, .05), (1, 3, 8, .04)])
p |= par("arm", "body", (-3.6, 3.5, -15), (.55, 0, .12), [(-1, -.5, -1, 2, 6, 2)], "pata") | par("arm2", "*arm", (0, 5, 0), (-1.15, 0, 0), [(-.5, 0, -.5, 1, 6, 1)], "pata") | par("arm3", "*arm2", (0, 5.5, 0), (.35, 0, 0), [(-1, 0, -.5, 2, 1, 1), (-1, .8, -.5, 1, 2, 1), (0, .8, -.5, 1, 1, 1)], "pie")
p |= pata("leg", "body", (-4, 0, 0), (11, 15, 10), (5, 8), (3, 4), (2, 2), 1.5, [(-2, -.5, -3, 1, 2, 4), (-.5, -.5, -4, 1, 2, 5), (1, -.5, -3, 1, 2, 4), (1.2, -2.5, -1, 1, 1, 2)], [(-2, .5, -4, 1, 1, 1), (-.5, .5, -5, 1, 1, 1), (1, .5, -4, 1, 1, 1)])
def anim_gaspa(p, P):
    A = bipedo(p, P, 704 * (.28 * .6) ** 2 / .3, 704 * (.28 * 1.2) ** 2 / .3, dict(paso=(20, .58, 4.5), carrera=(30, .28, 5), cuerpo=(.045, .06, .02, 0, -.02, .1, .8, .9, ((0, 0, 0), m0, m0)), cuerpo2=(.03, .06, .14, .3, -.22, .09, 2.6, 1.6, ((.5, 0, .1), (-.5, 0, 0), m0)),
        dura=8.0, agacha=.34, cuello_baja=1.1, echado=8, pies_echado=0, brazo_echado=((.75, 0, .1), (-.75, 0, 0), (.3, 0, 0)), costado=5, cuello_sentado=(-.05, 0, .05), cola_dormida=.34, cola_echada=-.05,
        cuello_dormido=((.95, .75, 0), (.1, 1.0, 0)), cabeza_dormida=(-.25, .85, .1),
        quieto=dict(mira=((.7, .7), (1.5, .3), (1.9, -.6), (2.9, 0), (6.4, .5), (7.2, 0)), alza=((.6, -.3), (2.9, 0), (6.2, -.35), (7.3, 0)), ladea=((1.5, .3), (1.9, 0)), picotea=((3.6, 5.8),), picos=(4.2, 4.6, 5.2), sacude=((6.0, 6.0),), pestanea=(.4, 2.4, 6.0, 7.5))))
    f = largos(p, "f")
    # Pastar: se inclina entera, arranca y mastica con la cabeza baja.
    T = 3.0
    def come(x):
        t = x * T; tir = sum(max(0, s(math.pi * (t - q) / .35)) if 0 < t - q < .35 else 0 for q in (.5, 1.1, 2.1)); ma = 1 if 1.5 < t < 2.0 or t > 2.5 else 0
        r = {"body.r": (.42 + .015 * s(TAU * x), 0, 0), "body.p": (0, 2.6, 0), "f1.r": (.95 - .2 * tir, .12 * s(TAU * x), 0), "f2.r": (.2 - .1 * tir, 0, 0), "head.r": (-.25 - .1 * tir, .1 * s(TAU * x + .6), .15 * tir), "jaw.r": (.05 + .3 * tir + ma * .1 * (1 + s(TAU * 3 * t)), 0, 0)}
        for i, h in enumerate(largos(p, "b")): r[f"{h}.r"] = (-.34 if i == 0 else 0, .08 * s(TAU * x - .5 * i), 0)
        return r
    A["graze"] = mover(p, P, T, True, come, None, 42)
    A["alert"] = golpe(1.3, {"f1.r": [(0, m0), (.15, (-.35, 0, 0), REBOTE), (1.0, (-.35, 0, 0)), (1.3, m0)], "head.r": [(0, m0), (.15, (-.1, 0, 0)), (.3, (-.45, 0, 0)), (.42, (-.1, 0, 0)), (.55, (-.45, 0, 0)), (.67, (-.1, 0, 0)), (.8, (-.45, 0, 0)), (1.3, m0)], "jaw.r": [(0, m0), (.2, m0), (.3, (.5, 0, 0)), (.42, m0), (.55, (.5, 0, 0)), (.67, m0), (.8, (.5, 0, 0)), (1.0, m0), (1.3, m0)]})
    return A
sumar("Gasparinisaura", (256, 128), .3, p, {"leg": (-4, 3.4, .06, (-.12, 0, -1), .55, 1.5)}, dict(base=(108, 124, 66), osc=(62, 76, 40), panza=(222, 208, 160), claro=(158, 160, 100), acento=(182, 98, 52), iris=(214, 150, 52), pies=(86, 78, 52), pico=(84, 74, 56), pico_z=-8.4, rostro=(122, 132, 76), rodilla=6, nariz=((0, -.9, -8.4),), semilla=4,
    dib=lambda k, z, g, r, x: "osc" if s(z * .75 + 2 * (g - .5)) > .45 + 1.2 * max(0, k - .25) else "acento" if k < .1 and r > .55 else None,
    cara=lambda x, y, z, g: "acento" if y > -.8 and y < .6 and z > -5.4 and z < -1 else "osc" if abs(x) < 1.1 or (z < -4 and -2 < y < -.6) else None, pata=lambda y, z, g, l: "osc" if l < .35 and s(y * 1.1 + 2 * g) > .5 else "pies" if l > .7 else None), anim_gaspa)

# Buitreraptor: cabeza larguísima y fina, llena de dientitos; brazos largos con plumas y una garra en hoz que no toca el suelo.
def pluma_ala(col, punta, raya, corte=lambda u: 1.0):
    """Barbas de una lámina: cada pluma termina a su altura."""
    def f(u, v, lz, ly):
        i = int(lz * 1 + 40); tope = corte(u) - (.1 if i % 2 else 0)
        if v > tope: return ""
        return punta if v > tope - .16 else raya if abs(v - .45) < .07 or i % 3 == 0 else col
    return f
p = {"body": ("root", (0, 0, 4), m0, tubo([(5, 7, 5, .6), (7, 9, 6, .8), (7, 9, 7, .4), (6, 8, 5, -.2)], -16), "cuerpo")}
p |= cadena("f", "body", (0, -1.5, -14.5), [(4, 5, 5, -.9), (3, 4, 5, -.25), (3, 4, 4, .55)], True)
p |= {"head": ("f3", (0, -.4, -3.4), (.6, 0, 0), [(-2, -3, -3, 4, 5, 5), (-2.5, -2.2, -2.5, 5, 3, 3), (-1.5, -2, -7, 3, 3, 5), (-1, -1.4, -14, 2, 2, 8)], "cabeza"), **ojos(2.1, -2.6, -3.2, 2),
      "jaw": ("head", (0, 1, 0), (.02, 0, 0), [(-1.5, 0, -5, 3, 1, 6), (-1, 0, -13.6, 2, 1, 9)], "mandibula"), "teeth": ("head", (0, .5, 0), m0, [(q * .6 - .5 + .001 * j, 0, -13.6 + 1.7 * j, 1, 1, 1) for j in range(5) for q in (-1, 1)], "diente"),
      "crest": ("head", (0, -2.8, .5), (.45, 0, 0), [(-.5, -3, -2, 1, 3, 5)], "pluma"), "nape": ("f2", (0, -1.6, 0), (.25, 0, 0), [(-.5, -2, -4, 1, 3, 5)], "pluma")}
p |= cadena("b", "body", (0, -1.2, 6), [(5, 6, 6, -.06), (3, 4, 7, .0), (2, 3, 7, .02), (2, 2, 7, .02), (1, 2, 7, .02), (1, 1, 6, .02)])
p |= {"fan1": ("b3", (0, 0, 0), m0, [(-3, -.4, 0, 6, 1, 8)], "pluma"), "fan2": ("b4", (0, 0, 0), m0, [(-4, -.4, 0, 8, 1, 8)], "pluma"), "fan3": ("b5", (0, 0, 0), m0, [(-5, -.4, 0, 10, 1, 8)], "pluma"), "fan4": ("b6", (0, 0, 0), m0, [(-5, -.4, 0, 10, 1, 11)], "pluma")}
p |= par("arm", "body", (-3.2, 1.5, -12.5), (1.0, 0, .14), [(-1, -1, -1, 2, 8, 2), (-1.2, 0, 0, 1, 6, 4)], "pata") | par("arm2", "*arm", (0, 6.5, 0), (-2.1, 0, 0), [(-.5, -.5, -.5, 1, 8, 1)], "pata") | par("arm3", "*arm2", (0, 7, 0), (1.15, 0, 0), [(-.5, 0, -.5, 1, 3, 1), (-1, 2.5, -.8, 1, 4, 1), (0, 2.5, -.6, 1, 3, 1), (-.5, 1.5, -1.6, 1, 2, 1)], "pie")
p |= par("wing", "*arm2", (-.8, 0, .3), m0, [(-.5, -1, 0, 1, 9, 8)], "pluma") | par("wing2", "*arm3", (-.8, 0, .3), m0, [(-.5, 0, 0, 1, 6, 9)], "pluma")
p |= pata("leg", "body", (-3, 0, 0), (9, 12, 10), (4, 6), (2, 3), (1, 2), 1.5, [(-1.6, -.5, -3, 1, 2, 4), (-.4, -.5, -4, 1, 2, 5)], [(-1.6, .5, -4, 1, 1, 1), (-.4, .5, -5, 1, 1, 1)])
p |= par("toe", "*leg4", (1.1, 0, 0), (-.9, 0, 0), [(-.5, -.5, -2, 1, 1, 3)], "pie") | par("sickle", "*toe", (0, 0, -1.6), (.5, 0, 0), [(-.5, -1.4, -1, 1, 2, 1), (-.5, -.2, -2, 1, 2, 1)], "garra")
def anim_buitre(p, P):
    A = bipedo(p, P, 704 * (.32 * .6) ** 2 / .27, 704 * (.32 * 1.15) ** 2 / .27, dict(paso=(19, .54, 4.5), carrera=(28, .26, 4), cuerpo=(.04, .07, .03, 0, 0, .06, .7, .9, ((0, 0, .02), m0, m0)), cuerpo2=(.03, .06, .12, .42, -.36, .05, 2.2, 1.5, ((.25, .1, .25), (.25, 0, 0), (-.2, 0, 0))),
        dura=8.0, agacha=.42, cuello_baja=1.3, echado=6, pies_echado=-1, brazo_echado=((1.2, 0, .16), (-.3, 0, 0), (.4, 0, 0)), costado=4, cuello_sentado=(-.1, 0, .05), cola_dormida=.52, cola_echada=-.02,
        cuello_dormido=((.35, 1.1, 0), (.15, 1.2, 0), (.15, .8, 0)), cabeza_dormida=(-.1, .35, .15),
        quieto=dict(rapidez=.07, mira=((.5, .8), (1.0, .35), (1.4, -.7), (2.1, -.2), (2.5, .5), (3.0, 0), (6.9, -.5), (7.5, 0)), alza=((.5, -.15), (2.1, .15), (3, 0), (6.8, -.2), (7.6, 0)), ladea=((1.0, .45), (1.4, 0), (2.1, -.4), (2.5, 0)), picotea=((3.4, 4.7),), picos=(3.9, 4.2), sacude=((5.2, 6.2),), pestanea=(.8, 2.8, 5.0, 7.2))))
    A["attack"] = golpe(.42, golpe_de_cabeza(p, .42, 1, 2.5, .6, .5) | {f"{l}_arm.r": [(0, m0), (.1, (.4, 0, sg * .5)), (.2, (-.9, 0, sg * .2), SALE), (.42, m0)] for l, sg in LADOS} | {f"{l}_arm2.r": [(0, m0), (.1, (.4, 0, 0)), (.2, (1.1, 0, 0), SALE), (.42, m0)] for l, sg in LADOS})
    A["alert"] = golpe(1.2, {"crest.r": [(0, m0), (.12, (-.9, 0, 0), REBOTE), (.9, (-.8, 0, 0)), (1.2, m0)], "f1.r": [(0, m0), (.15, (.25, 0, 0)), (.9, (.25, 0, 0)), (1.2, m0)], "jaw.r": [(0, m0), (.2, (.6, 0, 0)), (.85, (.5, 0, 0)), (1.2, m0)], **{f"{l}_arm.r": [(0, m0), (.2, (.2, 0, sg * .9), REBOTE), (.9, (.2, 0, sg * .8)), (1.2, m0)] for l, sg in LADOS}, **{f"{l}_arm2.r": [(0, m0), (.2, (1.2, 0, 0)), (.9, (1.1, 0, 0)), (1.2, m0)] for l, sg in LADOS}})
    return A
azul, noche, crema = (62, 74, 100), (34, 38, 54), (226, 206, 168)
abanico = lambda u, v, lz, ly: "" if v * 2 > .75 + .25 * u and int(lz) % 2 or v > .5 else crema if int(lz + 40) % 8 < 2 and v > .1 else noche if (int(lz * 1.0) + int(v * 12)) % 3 == 0 else azul
final = lambda u, v, lz, ly: "" if v > .5 * math.sqrt(max(0, 1 - max(0, (u - .45) / .55) ** 2)) + (.03 if int(lz) % 2 else 0) else crema if u > .72 else noche if int(v * 12) % 2 else azul
sumar("Buitreraptor", (256, 128), .27, p, {"leg": (-3, 3, .04, (-.08, 0, -1), .5, 1.5)}, dict(base=(164, 96, 54), osc=(82, 56, 48), panza=(232, 214, 180), claro=(204, 150, 98), acento=(62, 74, 100), iris=(240, 190, 60), pies=(196, 156, 72), garra=(40, 36, 38), pelo=True, rodilla=10, rostro=(140, 80, 48), pico=(104, 78, 62), pico_z=-9, nariz=((0, -.9, -12.5),), semilla=6, pupila="",
    dib=lambda k, z, g, r, x: "osc" if k < .16 or g > .62 and k < .5 else "acento" if r > .82 and k < .45 else None, cara=lambda x, y, z, g: "acento" if -2.8 < y < -.6 and -4.5 < z < 1.5 else "osc" if abs(x) < .8 and z > -4 else None, pata=lambda y, z, g, l: "pies" if l > .75 else "claro" if g > .6 else None,
    laminas={"crest": lambda u, v, lz, ly: "" if v > .35 + .65 * u or (int(lz) % 2 and v > .6) else noche if v > .5 else azul, "nape": lambda u, v, lz, ly: "" if int(lz) % 2 and v > .6 else azul if v > .5 else "osc",
             "fan1": abanico, "fan2": abanico, "fan3": abanico, "fan4": final, "wing": pluma_ala(azul, crema, noche), "wing2": pluma_ala(azul, crema, noche, lambda u: 1 - .55 * u)}), anim_buitre)


# ---------- cuadrúpedos ----------
def cuadrupedo(p, P, vel, corre, M):
    """M: marcha, gestos y posturas. El cuello va por ángulos: una lista por hueso, desde la base."""
    b, f = largos(p, "b"), largos(p, "f"); nb, nf = len(b), len(f); hy = 24 - p["body"][1][1]
    def anda(rolido, giro, rebote, agacha, cuello, mece, cab=0.):
        def f_(x):
            v = s(TAU * x); d = lambda q=0.: c(2 * TAU * (x - .1 - q)); r = {"body.p": (-8 * rolido * v, agacha + rebote * d(), 0), "body.r": (.012 * d(.2), giro * c(TAU * x), rolido * v), "jaw.r": (.01, 0, 0)}
            for i, h in enumerate(f): r[f"{h}.r"] = (cuello / nf + M["bamboleo"] * d(.12 + .05 * i) / nf, -giro * 1.2 * c(TAU * (x - .03 * i)) / nf, -rolido * v / nf)
            r["head.r"] = (-cuello * .6 + cab - M["bamboleo"] * .7 * d(.3), 0, -rolido * .4 * v)
            for i, h in enumerate(b): r[f"{h}.r"] = (.008 * d(.2 + .05 * i), -mece * (.5 + .7 * i / nb) * c(TAU * (x - .06 - .07 * i)), 0)
            return r
        return f_
    fa = M.get("fases", {"l_leg": 0, "l_arm": -.22, "r_leg": .5, "r_arm": .28}); w, u = M["paso"], M["carrera"]
    A = {"walk": marcha(p, P, vel, *w, fa, anda(*M["cuerpo"]), M.get("talon", .45), M.get("abre", .6), .5), "run": marcha(p, P, corre, *u, M.get("fases2", fa), anda(*M["cuerpo2"]), M.get("talon", .45) * 1.3, M.get("abre", .6), .5)}

    d = M.get("dura", 11.0); Q = M["quieto"]; R = Q.get("rapidez", .6); mira, alza, ladea = (saltos(Q.get(k, ()), R) + [(d, 0)] for k in ("mira", "alza", "ladea")); aire = Q.get("aire", 3)
    peso = [(0, 0), (d * .25, 0), (d * .38, 1), (d * .55, 1), (d * .68, -.8), (d * .88, -.8), (d, 0)]
    entre = lambda t, a, b_, r=.25: max(0, min(1, (t - a) / r, (b_ - t) / r))
    def idle(x):
        t = x * d; a = s(TAU * aire * x); g, al, la, pe = (curva(q, t) for q in (mira, alza, ladea, peso)); ma = max([entre(t, *q) for q in Q.get("mastica", ())] or [0]); ruge = max([entre(t, *q, .4) for q in Q.get("llama", ())] or [0])
        r = {"body.p": (pe * M["peso"], -.3 * a, 0), "body.r": (.004 * a, -.015 * g, .012 * pe), "jaw.r": (.01 + ma * .09 * (1 + s(TAU * 1.6 * t)) + .4 * ruge, 0, ma * .06 * s(TAU * .8 * t))}
        for i, h in enumerate(f): r[f"{h}.r"] = (al * (1.4 if i < nf / 2 else .4) / nf + .012 * s(TAU * 2 * x - .3 * i) - .25 * ruge / nf, g / nf, 0)
        r["head.r"] = (-al * .35 - .2 * ruge, g * .35, la)
        la_ = Q.get("latigo", ())
        for i, h in enumerate(b):
            q = sum(s(TAU * 1.5 * (t - e - .06 * i)) * (1 - (t - e - .06 * i) / 1.3) if 0 < t - e - .06 * i < 1.3 else 0 for e in la_); r[f"{h}.r"] = (.006 * a, M["cola"] * (.6 + .6 * i / nb) * s(TAU * 2 * x - .5 * i) + .02 * pe + .1 * q, 0)
        return r
    def pies(x, q, v):
        t = x * d
        for h, t0, t1, alto in Q.get("pies", ()):
            if h == q: e = entre(t, t0, t1, .5); e = e * e * (3 - 2 * e); return dict(alto=alto * e, tal=.35 * e, z=v[1] - .6 * alto * e)
        return {}
    A["idle"] = mover(p, P, d, True, idle, pies, round(d * 11)); pestanea(A["idle"], Q.get("pestanea", (1.6, 4.9, 8.2)))

    # Pastar
    T = M.get("t_come", 3.6)
    def come(x):
        t = x * T; tir = sum(max(0, s(math.pi * (t - q) / .45)) if 0 < t - q < .45 else 0 for q in M["tirones"]); ma = .5 + .5 * s(TAU * 2 * t / 1.2 * 1.2)
        r = {"body.p": (0, M.get("come_baja", 0), 0), "body.r": (M.get("come_incl", 0), 0, 0), "jaw.r": (.03 + .25 * tir + .1 * ma, 0, .04 * s(TAU * 2 * x))}
        for i, (h, e) in enumerate(zip(f, M["come"])): r[f"{h}.r"] = (e - .16 * tir / nf, .3 * s(TAU * x) / nf, 0)
        r["head.r"] = (M["come_cabeza"] - .12 * tir, .12 * s(TAU * x + .5), .1 * tir)
        for i, h in enumerate(b): r[f"{h}.r"] = (0, M["cola"] * 1.2 * s(TAU * x - .5 * i), 0)
        return r
    A["graze"] = mover(p, P, T, True, come, None, 40)

    # Echado y dormido
    baja = hy - M["echado"]; junta = M.get("pies_echado", {"arm": (1.05, 0), "leg": (1.05, 0)})
    def pe(x, q, v): e = junta[q[2:]]; return dict(x=v[0] * e[0], z=v[1] + e[1])
    def tendido(cuello, cab, cola, parp, dy=baja):
        def f_(x):
            a = s(TAU * x); r = {"body.p": (0, dy + .25 * a * M.get("fuelle", 1), 0), "head.r": tuple(cab), "lids.p": (0, parp, 0), "jaw.r": (.01, 0, 0)}
            for h, e in zip(f, cuello): r[f"{h}.r"] = e if isinstance(e, tuple) else (e, 0, 0)
            for i, h in enumerate(b): r[f"{h}.r"] = (M["cola_echada"][i] if i < len(M["cola_echada"]) else 0, cola * (.6 + .5 * i / nb) + .008 * a, 0)
            return r
        return f_
    ds = 7.0; base = tendido([0] * nf, (0, 0, 0), .05, 0); ms = saltos(((1.0, .5), (3.0, -.45), (5.2, 0)), .5) + [(ds, 0)]
    def sit(x):
        r = base(x); g = curva(ms, x * ds)
        for h, e in zip(f, M["sentado"]): r[f"{h}.r"] = (e, g / nf, 0)
        r["head.r"] = (M.get("sentado_cabeza", 0), g * .4, 0); return r
    A["sit"] = mover(p, P, ds, True, sit, pe, 56); pestanea(A["sit"], (2.0, 5.6))
    parado = M.get("duerme_parado"); z = tendido(M["cuello_dormido"], M["cabeza_dormida"], M["cola_dormida"], 1, 0 if parado else baja); cama = (lambda x, q, v: dict(tal=.4, alto=.4, z=v[1] - 1.5) if q == "r_leg" else {}) if parado else pe
    if parado: z0 = z; z = lambda x: {**z0(x), "body.r": (0, 0, .012 * s(TAU * x)), "body.p": (.8 * s(TAU * x) - 1, .2 * s(TAU * x), 0)}
    A["sleep"] = mover(p, P, 6.0, True, z, cama, 36); A["lie"] = acostarse(p, P, z, cama, M.get("t_acuesta", 2.6), 30)
    A["death"] = muerte(p, P, hy - M["costado"])
    return A


def vela_doble(n, hueso, piv, l, alto, inclina, x=1.6, esp=2):
    """Dos hileras de espinas unidas por piel, una a cada lado del lomo."""
    paso = l / esp
    return {n: (hueso, piv, (inclina, 0, 0), [(q * x - .5, -alto, 0, 1, alto + 2, l + 1) for q in (-1, 1)], "vela"),
            n + "h": (hueso, piv, (inclina, 0, 0), [(q * (x + .3) - .5, -alto - 2, .4 + paso * j, 1, alto + 3, 1) for j in range(esp) for q in (-1, 1)], "extra")}


# Amargasaurus: cuello corto que apunta hacia abajo, hocico ancho mirando al piso y, según el estudio más nuevo de los huesos, dos velas de piel sostenidas por las espinas.
p = {"body": ("root", (0, -6, 0), m0, tubo([(13, 16, 6, -1), (18, 22, 9, 0), (22, 26, 12, 0), (21, 24, 10, -.5), (15, 20, 7, -1.5)], -24), "cuerpo")}
p |= cadena("f", "body", (0, -3, -22), [(13, 14, 9, -.32), (11, 12, 8, -.02), (9, 11, 8, .1), (8, 9, 8, .15), (7, 8, 8, .15), (6, 7, 8, .1)], True)
p |= {"head": ("f6", (0, 0, -7.4), (.6, 0, 0), [(-3.5, -4, -5, 7, 7, 7), (-2.5, -4.6, -4, 5, 2, 5), (-3, -2.8, -8, 6, 5, 4), (-3.5, -2, -11, 7, 4, 4)], "cabeza"), **ojos(3.5, -3, -4, 2),
      "jaw": ("head", (0, 2, 0), (.02, 0, 0), [(-3, 0, -10.6, 6, 2, 11), (-3.5, -.6, -4, 7, 2, 5)], "mandibula"), "teeth": ("head", (0, 1.6, 0), m0, [(-2.6 + 1.05 * j, 0, -10.8, 1, 1, 1) for j in range(6)], "diente")}
for i, (l, a) in enumerate(((9, 11), (8, 12), (8, 13), (8, 11), (8, 9), (8, 5))): p |= vela_doble(f"v{i + 1}", f"f{i + 1}", (0, -tuple((14, 12, 11, 9, 8, 7))[i] / 2 + .6, -l + .5), l, a, -.3)
for i, (z, y, a, x) in enumerate(((-22, -8.6, 10, 1.8), (-13, -10.4, 9, 2), (-4, -12.4, 7, 2.2))): p |= vela_doble(f"t{i + 1}", "body", (0, y, z), 9, a, -.25, x)
p |= {"ridge": ("body", (0, -12, 5), (-.0, 0, 0), [(-.5, -4, 0, 1, 5, 14)], "vela")}
p |= cadena("b", "body", (0, -3, 18.5), [(14, 16, 12, -.13), (11, 13, 12, -.07), (9, 11, 12, -.02), (7, 9, 12, .05), (5, 7, 12, .07), (4, 5, 11, .06), (3, 3, 11, .04), (2, 2, 11, .02)])
for i, (h, a) in enumerate(((7.4, 5), (6, 4), (5, 3), (4, 2))): p[f"ridge{i + 1}"] = (f"b{i + 1}", (0, -h, -.5), m0, [(-.5, -a, 0, 1, a + 1, 12)], "vela")
p |= pata("arm", "body", (-7.4, -1, -14), (14, 12, 4), (7, 9), (6, 7), (6, 6), 2, [(-3.5, -1, -3.5, 7, 3, 7)], [(2.2, 0, -4.2, 2, 2, 2)])
p |= pata("leg", "body", (-7, -4, 13), (17, 12, 4), (9, 12), (6, 8), (6, 6), 2, [(-3.5, -1, -4, 7, 3, 8)], [(-3.4 + 2.3 * j, 0, -5, 2, 2, 2) for j in range(3)])
p["chests"] = ("body", (0, 0, 0), m0, [(-16, -9, -3, 5, 11, 13), (11, -9, -3, 5, 11, 13), (-11.5, -13.2, 1, 23, 2, 3), (-16.2, -5, 2.5, 1, 3, 2), (15.2, -5, 2.5, 1, 3, 2)], "extra")
def extra_amarga(i, g, r):
    if i["hueso"] != "chests": return ((236, 196, 130) if i["k"] < .2 else (196, 120, 64)), (-.1 if i["y"] % 3 == 0 else .04)
    x, y, n = i["x"], i["y"], i["caja"]
    if n == 2: return (92, 60, 40), (-.1 if x % 4 == 0 else 0)
    if n > 2: return (206, 190, 150), .1
    orilla = x in (0, i["cw"] - 1) or y in (0, i["ch"] - 1) or i["cara"] not in ("up", "down") and y == 3
    return ((84, 56, 34) if orilla else (164, 116, 66)), (-.1 if y % 4 == 3 and not orilla else 0) + (r - .5) * .12
def piel_vela(u, v, lz, ly):
    if v > .97 - .2 * s(math.pi * ((u * 2) % 1)): return ""
    return (54, 62, 76) if v < .16 else (246, 196, 96) if .62 < v < .76 else (150, 52, 40) if v > .76 else (216, 104, 48) if int(lz * 1.0) % 4 else (186, 78, 42)
paleta_ = lambda u, v, lz, ly: "" if v > .72 + .28 * (int(lz) % 4 in (1, 2)) else (54, 62, 76) if v < .35 else (206, 98, 48)
def anim_amarga(p, P):
    A = cuadrupedo(p, P, 704 * .18 ** 2 / .8, 704 * .28 ** 2 / .8, dict(paso=(17, .66, 5), carrera=(22, .52, 7), cuerpo=(.03, .035, .5, .4, .0, .09), cuerpo2=(.03, .05, 1.1, 1.0, -.12, .1), bamboleo=.09, peso=1.1, cola=.05,
        quieto=dict(mira=((1.2, .6), (3.2, 0), (6.4, -.55), (8.6, 0)), alza=((1.2, -.45), (4.6, .1), (6.4, -.3), (9.2, 0)), mastica=((4.8, 6.4), (8.8, 10.4)), pies=(("r_arm", 4.6, 6.2, 4),), latigo=(2.4, 7.4)),
        come=[.42, .2, .06, -.02, -.1, -.1], come_cabeza=-.05, tirones=(.5, 1.5, 2.7), echado=13, sentado=[-.15, .0, 0, .05, .0, 0], cola_echada=[-.1, -.02, .06, .05], costado=10,
        cuello_dormido=[(.52, .12, 0), (.12, .22, 0), (-.1, .32, 0), (-.18, .32, 0), (-.15, .28, 0), (-.08, .2, 0)], cabeza_dormida=(-.72, .1, 0), cola_dormida=.16))
    f, b = largos(p, "f"), largos(p, "b")
    # Aviso: arquea el cuello para plantar las velas de frente, sacude y pisotea.
    T = 2.5
    def avisa(x):
        a = s(TAU * 2 * x); r = {"body.r": (-.03, .02 * a, 0), "body.p": (0, .4, .8), "head.r": (.55, 0, .12 * a), "jaw.r": (.12, 0, 0)}
        for i, h in enumerate(f): r[f"{h}.r"] = ((-.42, -.12, .1, .3, .32, .28)[i], .07 * a * (1 if i < 3 else 1.4), 0)
        for i, h in enumerate(b): r[f"{h}.r"] = (.04 if i < 3 else 0, .2 * s(TAU * 2 * x - .55 * i) * (.5 + .7 * i / len(b)), 0)
        return r
    A["warn"] = mover(p, P, T, True, avisa, lambda x, q, v: dict(alto=6 * max(0, s(TAU * 2 * x - .6)) if q == "r_arm" else 0, tal=.4 * max(0, s(TAU * 2 * x - .6)) if q == "r_arm" else 0), 40)
    A["attack"] = golpe(.7, {f"{h}.r": [(0, m0), (.16, (-.1, .22, 0)), (.32, (.06, -.26, 0), ENTRA), (.46, (.04, -.2, 0)), (.7, m0)] for h in f} | {"head.r": [(0, m0), (.16, (.2, .3, 0)), (.32, (.35, -.3, .2), ENTRA), (.7, m0)]})
    return A
sumar("Amargasaurus", (512, 256), .8, p, {"arm": (-7.6, -15, .1, (-.2, 0, 1), .06, 2), "leg": (-7.2, 13, .1, (-.12, 0, -1), .1, 2)}, dict(base=(98, 118, 124), osc=(64, 82, 92), panza=(204, 194, 164), claro=(140, 154, 150), acento=(196, 104, 56), iris=(206, 150, 56), pies=(74, 80, 82), escama=4, grano=.14, rodilla=8, escudetes=False, nariz=((1.4, None, -2.4),), rostro=(112, 130, 132), semilla=3,
    dib=lambda k, z, g, r, x: "osc" if g > .6 or k < .55 and s(z * .33 + 3 * g) > .62 else "acento" if k < .08 and r > .6 else None, cara=lambda x, y, z, g: "claro" if z < -8.5 else "osc" if y < -2 and z > -3 else None, pata=lambda y, z, g, l: "pies" if l > 1.1 else "osc" if g > .58 else None,
    laminas={**{f"v{i}": piel_vela for i in range(1, 7)}, **{f"t{i}": piel_vela for i in range(1, 4)}, **{q: paleta_ for q in ("ridge", "ridge1", "ridge2", "ridge3", "ridge4")}}, extra=extra_amarga), anim_amarga)

# Patagotitan: un barril sobre columnas bien separadas. Las manos no tienen dedos ni garras: son medialunas de hueso.
p = {"body": ("root", (0, -21, 0), m0, tubo([(17, 22, 5, -2.5), (22, 28, 7, -1), (27, 32, 9, 0), (30, 34, 13, 1), (28, 32, 10, .5), (24, 28, 6, -1), (19, 23, 5, -2.5)], -28), "cuerpo")}
p |= cadena("f", "body", (0, -5, -25), [(17, 19, 12, -.42), (14, 16, 11, -.12), (12, 14, 11, 0), (11, 12, 11, .06), (9, 11, 11, .08), (8, 9, 10, .12), (7, 8, 10, .16)], True)
p |= {"head": ("f7", (0, 0, -9.4), (.32, 0, 0), [(-3.5, -4.5, -5, 7, 8, 7), (-2.5, -5.2, -4, 5, 2, 5), (-3, -3, -8, 6, 6, 4), (-3.5, -1.8, -10, 7, 5, 3)], "cabeza"), **ojos(3.5, -3, -4, 2),
      "jaw": ("head", (0, 3, 0), (.02, 0, 0), [(-3, 0, -9.6, 6, 2, 10), (-3.5, -.6, -4, 7, 2, 5)], "mandibula"), "teeth": ("head", (0, 2.6, 0), m0, [(-2.6 + 1.05 * j, 0, -9.8, 1, 1, 1) for j in range(6)], "diente")}
p |= cadena("b", "body", (0, -4, 24.5), [(18, 20, 14, -.2), (15, 17, 14, -.1), (12, 14, 14, -.01), (10, 12, 13, .05), (8, 9, 13, .07), (6, 7, 13, .06), (4, 5, 12, .05), (3, 3, 12, .03), (2, 2, 11, .02)])
p |= pata("arm", "body", (-10, -1, -17), (22, 18, 5), (9, 12), (7, 9), (8, 8), 2.5, [(-4.5, -1, -4, 9, 3, 8), (-3.5, -1, -4.8, 7, 3, 9)], [])
p |= pata("leg", "body", (-9.5, -3, 17), (25, 18, 4), (12, 16), (8, 11), (8, 8), 2.5, [(-4.5, -1, -5, 9, 3, 10)], [(-4.4 + 3 * j, .4, -6, 2, 2, 2) for j in range(3)])
def anim_patago(p, P):
    A = cuadrupedo(p, P, 704 * .144 ** 2 / 1.6, 704 * .22 ** 2 / 1.6, dict(paso=(15, .7, 5), carrera=(20, .6, 7), cuerpo=(.02, .022, .4, .4, 0, .06), cuerpo2=(.024, .03, .8, .8, -.05, .07), bamboleo=.08, peso=1.3, cola=.04, dura=14.0, fuelle=1.4,
        quieto=dict(rapidez=1.1, aire=2, mira=((1.5, .6), (5, 0), (8.5, -.6), (12, 0)), alza=((1.5, -.2), (5, .25), (8.5, -.1), (12, 0)), mastica=((5.6, 8),), llama=((9.6, 11.2),), pies=(("l_arm", 3.4, 6.0, 5),), latigo=(6.2,), pestanea=(2, 6.4, 11.8)),
        t_come=4.8, come=[.46, .28, .2, .08, .0, -.06, -.08], come_cabeza=-.1, tirones=(.6, 2.0, 3.6), echado=17, sentado=[.05, 0, 0, .0, .0, 0, 0], cola_echada=[.02, .05, .05, .02], costado=14,
        duerme_parado=True, t_acuesta=3.0, cuello_dormido=[.3, .2, .14, .1, .06, .04, .02], cabeza_dormida=(.1, 0, 0), cola_dormida=.03))
    f = largos(p, "f")
    # Pisotón: levanta la mano, se inclina atrás y la deja caer.
    alto = lambda x: 15 * (x / .4) ** .7 if x < .4 else max(0, 15 * (1 - ((x - .4) / .12) ** 2)) if x < .52 else 0
    def pisa(x):
        e = max(0, s(math.pi * min(1, x / .55))) if x < .55 else 0; g = -.6 * s(math.pi * (x - .52) / .48) if x > .52 else 0; r = {"body.r": (-.05 * e - .01 * g, 0, -.03 * e), "body.p": (1.5 * e, -.5 * e - 1.2 * g, 0), "head.r": (.25 * e, 0, 0)}
        for h in f: r[f"{h}.r"] = (.03 * e, 0, 0)
        return r
    a = mover(p, P, 1.0, False, pisa, lambda x, q, v: dict(alto=alto(x), tal=.2 * alto(x) / 15, z=v[1] - .55 * alto(x)) if q == "r_arm" else {}, 24); A["attack"] = a
    return A
sumar("Patagotitan", (512, 512), 1.6, p, {"arm": (-11, -18, .12, (-.2, 0, 1), .05, 2.5), "leg": (-10.5, 17, .12, (-.12, 0, -1), .08, 2.5)}, dict(base=(152, 136, 112), osc=(92, 88, 90), panza=(222, 208, 176), claro=(186, 170, 140), acento=(150, 96, 70), iris=(150, 96, 44), pies=(100, 92, 80), escama=5, grano=.1, rodilla=2, escudetes=False, nariz=((1.4, None, -3.2),), semilla=8, vientre=.74,
    dib=lambda k, z, g, r, x: "osc" if k < .3 + .25 * s(z * .16 + 3 * g) else "acento" if k < .38 + .25 * s(z * .16 + 3 * g) and r > .35 else None, cara=lambda x, y, z, g: "claro" if z < -8 else "osc" if y < -2.6 else None, pata=lambda y, z, g, l: "pies" if l > 1.6 else "claro" if g > .62 else None), anim_patago)

# Patagopelta: bajo y ancho, con medio collar de placas de cresta alta y la cola corta y chata de su pariente Stegouros: una hoja de siete pares de huesos.
p = {"body": ("root", (0, 9, 0), m0, tubo([(16, 11, 6, .5), (22, 14, 10, 0), (25, 15, 12, -.5), (21, 13, 8, -.5)], -18), "cuerpo")}
p |= cadena("f", "body", (0, .5, -16.5), [(11, 9, 4, -.05), (9, 8, 4, .1)], True)
p |= {"head": ("f2", (0, 0, -3.4), (.1, 0, 0), [(-4, -4, -6, 8, 7, 7), (-4.6, -3, -5, 9, 4, 5), (-3, -2.8, -9, 6, 5, 4), (-2, -1.8, -11, 4, 4, 3)], "cabeza"), **ojos(4.1, -2.2, -5.4, 2),
      "plates": ("head", m0, m0, [(-3.5, -5, -5, 3, 1, 3), (.5, -5, -5, 3, 1, 3), (-2.5, -5, -1.6, 5, 1, 2), (-5.6, -3.6, -1.4, 2, 3, 2), (3.6, -3.6, -1.4, 2, 3, 2), (-2, -3.6, -8, 4, 1, 3)], "extra"),
      "jaw": ("head", (0, 2, 0), (.02, 0, 0), [(-3, 0, -8.4, 6, 2, 9), (-2, .1, -10.2, 4, 2, 3)], "mandibula")}
def fila_placas(xs, zs, y): return [b for z in zs for x in xs for b in ((x - 1.5, y - 1, z, 3, 2, 3), (x - .5, y - 2, z + .6, 1, 2, 2))]
p["ring1"] = ("f1", (0, 0, -2.6), m0, [(-6, -5.4, 0, 5, 2, 4), (1, -5.4, 0, 5, 2, 4), (-7.4, -4, 0, 2, 4, 4), (5.4, -4, 0, 2, 4, 4)] + [b for q in (-1, 1) for b in ((q * 7.6 - 1, -6, .4, 2, 4, 3), (q * 8.4 - .5, -8, 1.4, 1, 3, 2), (q * 3.5 - .5, -7, .6, 1, 2, 3))], "extra")
p["ring2"] = ("body", (0, -5.2, -17.6), m0, [(-8, -1, 0, 7, 2, 5), (1, -1, 0, 7, 2, 5), (-10.4, 1, 0, 3, 4, 5), (7.4, 1, 0, 3, 4, 5)] + [b for q in (-1, 1) for b in ((q * 10.6 - 1.5, -2, .5, 3, 5, 4), (q * 12 - .5, -4, 2, 1, 5, 2), (q * 4.5 - .5, -3, .8, 1, 2, 4))], "extra")
p["armor"] = ("body", m0, m0, fila_placas((-3.4, 3.4), (-11, -6, -1, 4), -7.6) + fila_placas((0,), (-8.5, -3.5, 1.5, 7, 12), -7.8) + fila_placas((-8, 8), (-10, -4, 2, 8), -6), "extra")
p["spikes"] = ("body", m0, m0, [b for z, l in ((-11, 3), (-6, 4), (-1, 4), (4, 4), (9, 3)) for q in (-1, 1) for b in (((q * 12 - (l - 1 if q < 0 else 1)), -3.4, z, l, 2, 4), ((q * 13.4 - (l - 1 if q < 0 else 1)), -2.9, z + 1.6, l, 1, 3))], "extra")
p |= cadena("b", "body", (0, .2, 17), [(14, 10, 7, -.08), (10, 7, 6, -.04), (7, 4, 6, .02), (6, 3, 6, .04), (4, 3, 6, .04)])
p["tarmor"] = ("b1", m0, m0, fila_placas((-3.2, 3.2), (.5, 4), -5) , "extra")
hoja = ((5, 6, 6), (6, 6, 5), (5, 4, 3))
for j, (h, w) in enumerate((("b3", 3), ("b4", 2.6), ("b5", 1.8))): p[f"blade{j + 1}"] = (h, m0, m0, [b for i, l in enumerate(hoja[j]) if (j, i) != (2, 2) or True for q in (-1, 1) for b in (((w - 1 if q > 0 else -w + 1 - l), -1, 2 * i + .02 * i, l, 2, 2), ((w + l - 2 if q > 0 else -w - l + 1), -.7, 2 * i + 1.4, 1, 1, 2))] + ([(-2, -1.4, 5.6, 4, 2, 3)] if j == 2 else [(-w, -2.4, 0, int(2 * w), 1, 6)]), "extra")
p |= pata("arm", "body", (-7.6, 1, -11), (7, 6, 2.5), (5, 6), (4, 4), (4, 4), 1.5, [(-2.5, -.6, -2.4, 5, 2, 4)], [(-2.3 + 1.6 * j, .5, -3.2, 1, 1, 1) for j in range(4)])
p |= pata("leg", "body", (-7, -1, 11), (8, 7, 2.5), (6, 8), (4, 5), (4, 4), 1.5, [(-2.5, -.6, -3, 5, 2, 5)], [(-2.3 + 1.9 * j, .5, -3.8, 1, 1, 1) for j in range(3)])
def hueso_placa(i, g, r):
    n, k, cresta = i["hueso"], i["k"], min(i["cajas"][i["caja"]][3:]) == 1
    if n.startswith("blade"): return ((226, 208, 164) if cresta or i["cara"] in ("west", "east") else (178, 150, 106)), (-.12 if (i["x"] + i["y"]) % 3 == 0 else 0) + (g - .5) * .2
    if n == "spikes": return ((224, 206, 160) if cresta or abs(i["local"][0]) > 14 else (150, 124, 84)), (g - .5) * .2
    return ((214, 192, 142) if cresta else (142, 112, 72) if r > .3 else (120, 92, 60)), (-.1 if i["x"] in (0, i["cw"] - 1) or i["y"] == i["ch"] - 1 else .04) + (g - .5) * .2
def anim_pelta(p, P):
    A = cuadrupedo(p, P, 704 * (.17 * .8) ** 2 / .42, 704 * .24 ** 2 / .42, dict(paso=(11, .6, 3), carrera=(12, .46, 3.4), cuerpo=(.05, .06, .35, .2, 0, .13), cuerpo2=(.05, .08, .8, .4, -.05, .14), bamboleo=.1, peso=.8, cola=.08, dura=10.0,
        quieto=dict(rapidez=.3, mira=((1, .5), (2.6, -.4), (4.4, 0), (8, .4), (9, 0)), alza=((1, -.25), (4.4, .3), (6.6, 0)), mastica=((4.8, 6.8),), pies=(("l_leg", 7.0, 8.4, 2.4),), latigo=(2.8, 7.4)), t_come=3.0,
        come=[.4, .35], come_cabeza=.0, come_incl=.05, tirones=(.4, 1.1, 2.1), echado=7, pies_echado={"arm": (1.25, -2), "leg": (1.3, -2)}, sentado=[-.1, 0], cola_echada=[-.02, .04, .04], costado=9,
        cuello_dormido=[(.3, .25, 0), (.1, .3, 0)], cabeza_dormida=(-.25, .2, 0), cola_dormida=.42, t_acuesta=1.6))
    b = largos(p, "b"); T = 2.0
    # Aguantar: panza al piso, cabeza escondida y la cola lista, barriendo.
    def aguanta(x):
        r = {"body.p": (0, 24 - 9 - 7.2, 0), "f1.r": (.25, 0, 0), "f2.r": (.25, 0, 0), "f1.p": (0, 0, 2.5), "head.r": (-.2, 0, 0), "lids.p": (0, 1 if .6 < x < .66 else 0, 0)}
        for i, h in enumerate(b): r[f"{h}.r"] = (.1 if i == 0 else 0, .3 * s(TAU * x - .5 * i) * (.7 + .4 * i / len(b)), 0)
        return r
    A["warn"] = mover(p, P, T, True, aguanta, lambda x, q, v: dict(x=v[0] * 1.35, z=v[1] - (2 if "leg" in q else 3)), 32)
    A["attack"] = golpe(.55, {f"{h}.r": [(0, m0), (.14, (.03, .34, 0)), (.27, (0, -.5, 0), ENTRA), (.36, (0, -.4, 0)), (.55, m0)] for h in b})
    return A
sumar("Patagopelta", (256, 256), .42, p, {"arm": (-9, -12, .25, (-.7, 0, .8), .1, 1.5), "leg": (-8.4, 11, .3, (-.5, 0, -.9), .15, 1.5)}, dict(base=(100, 112, 76), osc=(66, 76, 52), panza=(194, 178, 132), claro=(136, 140, 98), acento=(150, 104, 62), iris=(214, 138, 50), pies=(80, 76, 54), pico=(70, 62, 48), pico_z=-9.4, rodilla=14, nariz=((0, -1.2, -8.4),), semilla=5, extra=hueso_placa,
    dib=lambda k, z, g, r, x: "osc" if g > .58 else "acento" if r > .8 and k < .6 else None, cara=lambda x, y, z, g: "osc" if g > .55 else None), anim_pelta)


# ---------- fauna chica ----------
def solo(A, *nombres): return {k: A[k] for k in nombres}


# Vincelestes: del tamaño de una comadreja grande, cráneo fuerte y hocico corto con colmillos.
p = {"body": ("root", (0, 12.5, 0), m0, tubo([(6, 7, 5, .3), (8, 8, 7, 0), (8, 9, 7, .2), (7, 8, 5, 0)], -12), "cuerpo")}
p |= cadena("f", "body", (0, -.6, -11), [(6, 6, 4, -.35)], True)
p |= {"head": ("f1", (0, -.5, -3), (.42, 0, 0), [(-3.5, -3.5, -5, 7, 7, 6), (-4, -2, -4, 8, 4, 4), (-2, -1.4, -9, 4, 4, 5), (-2.5, .2, -7.4, 5, 2, 4), (-1, -1.7, -9.8, 2, 2, 2)], "cabeza"), **ojos(3.1, -1.8, -4.9, 2),
      "jaw": ("head", (0, 2.4, 0), (.02, 0, 0), [(-1.5, 0, -8, 3, 1, 8), (-2.5, -.4, -4, 5, 2, 4)], "mandibula"), "teeth": ("head", (0, 2, 0), m0, [(q * 1.5 - .5, 0, -8.4, 1, 2, 1) for q in (-1, 1)] + [(-.95, 0, -8.8, 1, 1, 1), (-.05, 0, -8.8, 1, 1, 1)], "diente"),
      "nose": ("head", (0, -1.8, -9.9), m0, [(-1, 0, -.2, 2, 1, 1)], "extra"), "whisk": ("head", (0, .8, -7), m0, [(-6, 0, 0, 12, 1, 3)], "extra")}
p |= par("ear", "head", (-2.4, -3.2, -1), (-.25, .3, -.35), [(-2, -2.6, -.5, 3, 3, 1)], "extra")
p |= cadena("b", "body", (0, -1, 11.5), [(4, 4, 6, -.28), (3, 3, 6, .02), (2, 2, 6, .14), (2, 2, 6, .1), (1, 1, 6, .05)])
p |= pata("arm", "body", (-3, 1, -8.5), (5, 5, 2), (3, 4), (2, 3), (2, 2), 1, [(-1.5, 0, -2, 3, 1, 3)], [(-1.4 + j, 0, -2.8, 1, 1, 1) for j in range(3)])
p |= pata("leg", "body", (-3.2, .5, 8.5), (6, 6, 3), (4, 5), (2, 3), (2, 2), 1, [(-1.5, 0, -2, 3, 1, 3)], [(-1.4 + j, 0, -2.8, 1, 1, 1) for j in range(3)])
def anim_vince(p, P):
    A = cuadrupedo(p, P, 704 * (.3 * .42) ** 2 / .17, 300, dict(paso=(11, .5, 2.4), carrera=(15, .26, 3), talon=.6, abre=.3, fases2={"l_arm": 0, "r_arm": .09, "l_leg": .48, "r_leg": .57}, cuerpo=(.04, .1, .4, .3, 0, .2), cuerpo2=(.02, .03, .7, 1.4, .1, .08), bamboleo=.06, peso=.4, cola=.14, dura=7.0,
        quieto=dict(rapidez=.09, aire=9, mira=((.5, .7), (1.1, -.5), (1.8, 0), (4.6, .6), (5.4, 0)), alza=((.5, -.4), (1.8, .25), (3.6, -.5), (5.6, 0)), ladea=((1.1, .3), (1.8, 0)), mastica=((2.0, 3.4), (5.7, 6.7)), pies=(("r_arm", 3.7, 5.2, 2.2),), pestanea=(.9, 3.5, 5.5)),
        come=[.5], come_cabeza=0, tirones=(.4, 1.2, 2.2), echado=5, sentado=[0], cola_echada=[0], costado=4, cuello_dormido=[0], cabeza_dormida=m0, cola_dormida=.3))
    # Carrera a saltos: el lomo se arquea y se estira.
    d = A["run"]["dur"]; H = A["run"]["huesos"]; H["body"]["r"] = [(t_, (.09 * s(TAU * (t_ / d + .12)), y, z), q) for t_, (x, y, z), q in H["body"]["r"]]; H["head"]["r"] = [(t_, (x - .08 * s(TAU * (t_ / d + .12)), y, z), q) for t_, (x, y, z), q in H["head"]["r"]]
    ang = lambda f: {f"{h}.{k}": curva_lineal(H[h][k], f * d) for h in H if h[:2] not in ("r_", "l_") for k in H[h]}
    A["run"] = marcha(p, P, 300, 15, .26, 3, {"l_arm": 0, "r_arm": .09, "l_leg": .48, "r_leg": .57}, ang, .7, .3, .5)
    for q, l in (("r_ear", 1), ("l_ear", -1)): A["idle"]["huesos"][q] = {"r": [(0, m0)] + [k for u in (.5, 1.9, 4.4) for k in ((u, m0), (u + .08, (0, l * .5, l * .2)), (u + .2, (0, -l * .1, 0)), (u + .32, m0))] + [(7.0, m0)]}; A["idle"]["huesos"][q]["r"] = [(*k, SUAVE) for k in A["idle"]["huesos"][q]["r"]]
    return solo(A, "idle", "walk", "run")
def curva_lineal(ks, t):
    for a, b in zip(ks, ks[1:]):
        if t <= b[0] + 1e-9: e = (t - a[0]) / (b[0] - a[0]); return tuple(x + (y - x) * e for x, y in zip(a[1], b[1]))
    return ks[-1][1]
sumar("Vincelestes", (256, 128), .17, p, {"arm": (-3.2, -9.5, .1, (-.3, 0, 1), .25, 1), "leg": (-3.6, 7, .15, (-.35, 0, -1), .45, 1)}, dict(base=(128, 98, 68), osc=(78, 58, 44), panza=(226, 204, 168), claro=(168, 136, 98), acento=(54, 42, 38), iris=(46, 30, 26), pies=(206, 158, 138), garra=(232, 214, 190), pelo=True, rodilla=17, rostro=(142, 112, 80), semilla=7, escudetes=False,
    dib=lambda k, z, g, r, x: "pies" if z > 22 else "osc" if k < .22 + .12 * (g - .5) else None, cara=lambda x, y, z, g: "osc" if abs(y + .8) < 1.4 and z < -2.6 and z > -8.6 else "panza" if y > 1 or z < -7.6 and y > .2 else "osc" if abs(x) < 1 else None,
    extra=lambda i, g, r: ((60, 40, 42) if i["hueso"] == "nose" else (206, 150, 134) if i["cara"] == "north" and i["x"] == 1 and i["y"] > 0 else (92, 68, 52), 0), laminas={"whisk": lambda u, v, lz, ly: "acento" if int(lz) in (0, 2) and v * 12 > 2 and v < (.5 if int(lz) == 0 else .42) else ""}), anim_vince)


def caparazon(W, D, alto, picado, col, surco, luz_, manchas=None):
    """Placas córneas: una hilera al medio, dos a los costados y las chicas del borde."""
    def f(i, g, r):
        x, y, z = i["local"]; n = i["caja"]; ax = abs(x)
        if n == 0: return ((206, 188, 140) if int(z + 40) % 8 and ax > .6 else (150, 128, 88)), (r - .5) * .12     # plastrón
        if y > -1.2 and n in (1, 2, 3): l = int(z * 1.0 + 40) % 5 == 0; return (surco if l else col[1]), (.1 if i["cara"] == "up" else 0) + (r - .5) * .12
        m = W * .17 + .8 * s(z * TAU / (D / 5)); linea = abs(ax - m) < .6 or (int(z + 60) % round(D / 5) == 0 if ax < m else int(z + 60 + D / 10) % round(D / 4) == 0)
        if linea: return surco, 0
        c_ = manchas(x, z, g, r) if manchas else None; pozo = picado and r > .72
        return (c_ or (col[0] if g > .45 else col[1])), (-.16 if pozo else luz_ * (1 - ax / W)) + (r - .5) * .1
    return f


def tortuga(p, P, vel, M):
    A = cuadrupedo(p, P, vel, vel * 2, {**dict(talon=.35, abre=1.2, bamboleo=.05, peso=.4, dura=12.0, come=[.2] * len(largos(p, "f")), come_cabeza=0, tirones=(.5, 1.6, 2.6), echado=4, sentado=[0] * 5, cola_echada=[0], costado=5, cuello_dormido=[0] * 5, cabeza_dormida=m0, cola_dormida=.1), **M})
    e = M["esconde"]; f = largos(p, "f"); b = largos(p, "b")
    def guarda(x):
        a = s(TAU * x); r = {"body.p": (0, M["baja"] + .15 * a, 0), "head.r": e["cabeza"], "head.p": (0, 0, e.get("cabeza_z", 0)), "lids.p": (0, 1, 0), "f1.p": e["mete"]}
        for h, v in zip(f, e["cuello"]): r[f"{h}.r"] = v
        for i, h in enumerate(b): r[f"{h}.r"] = (-.1, e["cola"], 0)
        return r
    A["hide"] = mover(p, P, 4.0, True, guarda, lambda x, q, v: dict(x=v[0] * e["patas"][q[2:]][0], z=v[1] + e["patas"][q[2:]][1], g=v[2] * 1.5, tal=-.4, alto=.2), 24)
    return A


# Patagoniaemys: caparazón ovalado de unos 70 cm con una escotadura en el borde de adelante y la superficie llena de pozos y surcos. No hay fósiles que le muestren cuernos.
p = {"body": ("root", (0, 16, 0), m0, [(-11, 2.4, -14, 22, 2, 28), (-14, 0, -11, 28, 3, 24), (-12, 0, -15, 8, 3, 5), (4, 0, -15, 8, 3, 5), (-11.5, 0, 12.4, 23, 3, 4), (-13, -3, -10, 26, 4, 22), (-11, -3.1, -13, 22, 4, 27), (-10.5, -5.6, -9, 21, 3, 20), (-8.5, -5.5, -11, 17, 3, 23), (-6.5, -7.4, -7, 13, 2, 15)], "extra")}
p |= cadena("f", "body", (0, 1.2, -11), [(7, 6, 5, -.12), (6, 5, 4, .05)], True)
p |= {"head": ("f2", (0, 0, -3.4), (.07, 0, 0), [(-4, -3.5, -6, 8, 6, 7), (-4.6, -2.4, -4.4, 9, 4, 5), (-3, -2.4, -9, 6, 5, 4), (-2, -1.5, -10, 4, 4, 2)], "cabeza"), **ojos(3.9, -2.2, -5.8, 2), "jaw": ("head", (0, 2, 0), (.02, 0, 0), [(-2.5, 0, -9, 5, 2, 9), (-3.5, -.2, -4, 7, 2, 4)], "mandibula")}
p |= cadena("b", "body", (0, 1.4, 14), [(6, 5, 5, -.22), (4, 4, 5, .02), (3, 2, 5, .12)])
p |= pata("arm", "body", (-8, 1.2, -9.5), (5, 5, 2), (5, 5), (5, 4), (4, 4), 1, [(-2.5, -.4, -3, 5, 2, 4)], [(-2.4 + 1.25 * j, 0, -3.9, 1, 1, 1) for j in range(4)])
p |= pata("leg", "body", (-7.5, 1.2, 10), (5, 5, 2), (5, 6), (5, 4), (4, 4), 1, [(-2.5, -.4, -3, 5, 2, 4)], [(-2.4 + 1.25 * j, 0, -3.9, 1, 1, 1) for j in range(4)])
def anim_patemys(p, P):
    A = tortuga(p, P, 704 * .11 ** 2 / .4, dict(paso=(8, .7, 2.4), carrera=(9, .6, 2.8), cuerpo=(.045, .05, .2, .2, 0, .1), cuerpo2=(.05, .06, .3, .2, 0, .12), cola=.06, baja=2.6,
        quieto=dict(rapidez=.8, aire=3, mira=((1.2, .5), (4, 0), (6.5, -.5), (9.2, 0)), alza=((1.2, -.35), (4, .3), (6.5, -.1), (9.5, 0)), mastica=((4.8, 6.3),), pestanea=(2, 6, 10.4)),
        esconde=dict(cuello=[(.12, 0, 0), (0, 0, 0)], mete=(0, 1.0, 8.5), cabeza=(.05, 0, 0), cola=1.2, patas={"arm": (.86, 1.5), "leg": (.86, -2.5)})))
    return solo(A, "idle", "walk", "run", "hide")
sumar("Patagoniaemys", (256, 256), .4, p, {"arm": (-12.5, -10.5, .4, (-.8, .4, .5), .2, 1), "leg": (-11.5, 11, .7, (-.9, .4, -.3), .2, 1)}, dict(base=(116, 104, 72), osc=(76, 66, 48), panza=(196, 180, 132), claro=(152, 138, 96), acento=(154, 104, 58), iris=(206, 128, 48), pies=(84, 74, 54), pico=(98, 84, 58), pico_z=-8.8, escama=4, rodilla=17, rostro=(134, 120, 84), nariz=((0, -.7, -8.4),), semilla=11,
    dib=lambda k, z, g, r, x: "osc" if r > .66 else None, cara=lambda x, y, z, g: "osc" if g > .6 or y < -2.4 and int(z + x + 40) % 3 == 0 else None, extra=caparazon(28, 30, 9, True, ((128, 98, 60), (104, 80, 52)), (62, 48, 36), .1)), anim_patemys)

# Yaminuechelys: tortuga de río de cuello larguísimo y cabeza chata. Para esconderse no lo mete: lo dobla de costado bajo el borde. Su caparazón era casi tres veces el de su pariente viva.
p = {"body": ("root", (0, 19, 0), m0, [(-9, 1.4, -12, 18, 1, 24), (-11, 0, -9, 22, 2, 20), (-9, 0, -13, 18, 2, 5), (-9.5, 0, 10.4, 19, 2, 4), (-6, 0, 13.6, 12, 2, 2), (-9.5, -1.6, -8, 19, 2, 18), (-7.5, -1.7, -11, 15, 2, 23), (-6.5, -2.8, -7, 13, 2, 15)], "extra")}
p |= cadena("f", "body", (0, .4, -11), [(5, 3, 6, -.1), (4, 3, 6, -.12), (4, 3, 6, .0), (3, 3, 5, .1)], True)
p |= {"head": ("f4", (0, -.1, -4.4), (.12, 0, 0), [(-3, -1.8, -4, 6, 3, 5), (-3.5, -1.2, -3.4, 7, 2, 4), (-2.5, -1.4, -7, 5, 2, 4), (-1.5, -1.2, -8.6, 3, 2, 2)], "cabeza"), **ojos(2.6, -1.9, -5, 2), "jaw": ("head", (0, .7, 0), (.02, 0, 0), [(-2, 0, -8, 4, 1, 8), (-3, -.1, -4, 6, 1, 4)], "mandibula")}
p |= cadena("b", "body", (0, .8, 14), [(3, 3, 4, -.1), (1, 2, 4, 0)])
p |= pata("arm", "body", (-7.5, .8, -8.5), (4, 4, 2), (4, 3), (3, 2), (3, 2), 1, [(-3, 0, -3, 6, 1, 4)], [(-2.9 + 1.2 * j, 0, -3.8, 1, 1, 1) for j in range(5)])
p |= pata("leg", "body", (-7, .8, 9), (4, 4, 2), (4, 3), (3, 2), (3, 2), 1, [(-3, 0, -4, 6, 1, 5)], [(-2.9 + 1.4 * j, 0, -4.8, 1, 1, 1) for j in range(4)])
def anim_yami(p, P):
    A = tortuga(p, P, 704 * .11 ** 2 / .35, dict(paso=(8, .66, 2.2), carrera=(9, .55, 2.4), cuerpo=(.05, .07, .2, .1, 0, .15), cuerpo2=(.05, .08, .3, .1, 0, .16), cola=.1, baja=1.6,
        quieto=dict(rapidez=.6, aire=3, mira=((1, .9), (3.4, 0), (5.8, -1.0), (8.6, 0)), alza=((1, -.9), (3.4, -.3), (5.8, -.7), (8.8, 0)), pestanea=(1.8, 5.2, 9.6)),
        esconde=dict(cuello=[(.1, 1.42, 0), (.12, .08, 0), (0, .12, 0), (-.1, .45, 0)], mete=(7.5, 1.4, 1.6), cabeza=(-.12, .5, 0), cola=1.0, patas={"arm": (.82, 1), "leg": (.8, -1.5)})))
    # Nadar: reman las patas en diagonal y el cuello queda estirado.
    N = 1.2
    def nada(x):
        r = {"body.r": (0, .03 * s(TAU * x), .05 * s(TAU * x)), "body.p": (0, .4 * s(2 * TAU * x), 0)}
        for i, h in enumerate(largos(p, "f")): r[f"{h}.r"] = ((-.05, .02, .05, 0)[i], .06 * s(TAU * x - .6 * i), 0)
        return r
    rema = lambda x, q, v: (lambda a: dict(x=v[0] * 1.05, z=v[1] + 3.5 * s(a) + (3 if "leg" in q else 0), alto=2.5 + 1.2 * c(a), tal=.7 + .6 * s(a)))(TAU * x + (0 if q in ("l_arm", "r_leg") else math.pi))
    A["swim"] = mover(p, P, N, True, nada, rema, 24, velocidad=20.0)
    return solo(A, "idle", "walk", "run", "hide", "swim")
rayas_y = lambda x, z, g, r: (176, 178, 96) if abs(math.hypot(x * 1.1, (z + 60) % 6 - 3) - 2.2) < .45 else None
sumar("Yaminuechelys", (256, 128), .35, p, {"arm": (-10.8, -10, .5, (-.9, .5, .3), .2, 1), "leg": (-10.2, 10.5, .9, (-.9, .5, -.2), .2, 1)}, dict(base=(84, 106, 74), osc=(48, 64, 50), panza=(216, 208, 154), claro=(128, 142, 92), acento=(206, 196, 104), iris=(222, 200, 90), pies=(66, 82, 60), pico=(150, 144, 96), pico_z=-7.8, rodilla=19, nariz=((0, -.7, -8.2),), semilla=12,
    dib=lambda k, z, g, r, x: "acento" if abs(abs(x) - 1.6) < .5 and k < .5 or abs(k - .5) < .13 else "osc" if k < .35 else None, cara=lambda x, y, z, g: "acento" if abs(abs(x) - 1.8) < .45 or abs(y + .3) < .45 else "osc" if y < -1 else None, extra=caparazon(22, 26, 4, False, ((78, 92, 62), (60, 74, 52)), (38, 48, 38), .08, rayas_y)), anim_yami)


# ---------- Carnotaurus ----------
def posa(p, P, dur, loop, pistas, pie=None, sonidos=None):
    """Poses por claves. "neck" se reparte en los huesos del cuello y "cola" en los de la cola: (cuánto sube, cuánto dobla). pie: pista (alto, z, talón) de la pata derecha."""
    f, b = largos(p, "f"), largos(p, "b"); cu = lambda ks: [(k[0], k[1], k[2] if len(k) > 2 else SUAVE) for k in ks]; T = {k: cu(v) for k, v in pistas.items()}; pie = pie and cu(pie)
    def cuerpo(x):
        r = {}
        for k, ks in T.items():
            v = valor(ks, x * dur)
            if k == "neck.r":
                for h, q in zip(f, (.6, .4)): r[f"{h}.r"] = tuple(e * q for e in v)
            elif k == "cola":
                for i, h in enumerate(b): w = valor(ks, max(0, x * dur - .035 * i) if not loop else (x * dur - .07 * i) % dur); r[f"{h}.r"] = (w[0] / 4 * (1.6 if i < 2 else .7), w[1] / 4, 0)
            else: r[k] = v
        return r
    pies = None if pie is None else lambda x, q, v: (lambda w: dict(alto=w[0], z=v[1] + w[1], tal=w[2]))(valor(pie, x * dur)) if q == "r_leg" else {}
    return mover(p, P, dur, loop, cuerpo, pies, max(12, round(dur * 20)), sonidos=sonidos or {})


def verrugas(p, hueso, n, semilla):
    """Las escamas grandes de los costados: repartidas al azar, y no en hileras, como en las huellas de piel."""
    r = random.Random(semilla); hechas = []; cajas = []
    for _ in range(4000):
        if len(hechas) >= n: break
        i = r.randrange(0, len(p[hueso][3]), 1); x, y, z, w, h, l = p[hueso][3][i]; lado = r.choice((-1, 1)); a = r.uniform(y + .4, min(y + h * .7, 4)); q = r.uniform(z + .5, z + l - 1.6)
        fuera_ = all(abs(a - (yy + hh / 2)) > hh / 2 or not zz <= q <= zz + ll or ww <= w for xx, yy, zz, ww, hh, ll in p[hueso][3])
        if fuera_ and all(math.hypot(a - u, q - v) > 2.6 or lado != m for u, v, m in hechas): hechas.append((a, q, lado)); cajas.append((lado * w / 2 - .5 + lado * .1, a, q, 1, 1, 1))
    return (hueso, m0, m0, cajas, "extra")


p = {"body": ("root", (0, -19, 6), m0, tubo([(13, 16, 7, -1), (16, 20, 9, .6), (17, 22, 10, 1.4), (15, 20, 9, .2), (13, 18, 7, -.6)], -32), "cuerpo")}
p |= cadena("f", "body", (0, -4, -30), [(13, 15, 11, -.5), (11, 13, 10, -.08)], True)
p |= {"head": ("f2", (0, -.5, -9), (.56, 0, 0), [(-4.5, -6, -5, 9, 12, 7), (-4, -5.2, -10, 8, 10, 6), (-3.5, -3, -14, 7, 8, 5), (-2.5, -4.4, -14.4, 5, 7, 5), (-3, -5, -12.4, 6, 2, 8), (-1.5, -5.7, -11.6, 3, 1, 4), (-2, -5.5, -14, 4, 2, 2), (-5, -5.4, -5.4, 10, 3, 5), (-4.6, .6, -7, 9, 4, 7)], "cabeza"), **ojos(4.1, -3.6, -8, 3),
      "jaw": ("head", (0, 4.6, 0), (.03, 0, 0), [(-3.5, 0, -13.2, 7, 2, 13), (-4, -.4, -7, 8, 3, 8), (-3, .4, -14, 6, 2, 3)], "mandibula"), "tongue": ("jaw", (0, -.4, -1), m0, [(-2, 0, -10, 4, 1, 10)], "lengua"),
      "teeth": ("head", (0, 4.4, 0), m0, [(q * 2.9 - .5, 0, -13.4 + 1.45 * j, 1, (2, 1, 2, 2, 1, 2, 1)[j], 1) for j in range(7) for q in (-1, 1)] + [(x, 0, -14, 1, 1, 1) for x in (-1.6, -.5, .6)], "diente"),
      "teeth2": ("jaw", m0, m0, [(q * 2.5 - .5, -1, -12.6 + 1.5 * j, 1, 1, 1) for j in range(6) for q in (-1, 1)], "diente")}
# Conos gruesos arriba de los ojos, hacia afuera y un poco hacia arriba.
p |= par("horn", "head", (-3.6, -4.8, -3), (0, .12, .5), [(-3.6, -2, -2, 5, 4, 4), (-5.6, -1.4, -1.4, 3, 3, 3), (-6.8, -.8, -.8, 2, 2, 2)], "extra")
p |= cadena("b", "body", (0, -2.2, 9.6), [(13, 17, 12, -.07), (12, 15, 11, -.03), (10, 12, 11, .0), (8, 10, 11, .03), (6, 8, 11, .04), (4, 6, 10, .04), (3, 4, 10, .03), (2, 3, 9, .02)])
# El brazo más corto de todos los cazadores grandes: el antebrazo es casi pura mano y los dedos no se movían.
p |= par("arm", "body", (-6.4, 4, -26), (.55, 0, .16), [(-1.5, -1, -1.5, 3, 6, 3)], "pata") | par("arm2", "*arm", (0, 4.6, 0), (.35, 0, 0), [(-1, 0, -1, 2, 2, 2), (-1.4, 1.6, -.5, 1, 1, 1), (-.4, 1.8, -.7, 1, 1, 1), (.4, 1.5, -.3, 1, 1, 1)], "pie")
p |= pata("leg", "body", (-5.6, -.6, 0), (20, 18, 13), (8, 13), (5, 7), (4, 4), 2, [(-3.4, -1, -5, 2, 3, 6), (-1, -1, -7, 2, 3, 8), (1.4, -1, -5, 2, 3, 6)], [(-3.4, 0, -6.6, 2, 2, 2), (-1, 0, -8.6, 2, 2, 2), (1.4, 0, -6.6, 2, 2, 2)])
for j, (h, n) in enumerate((("body", 34), ("b1", 12), ("b2", 8), ("f1", 9), ("f2", 5))): p[f"bumps{j}"] = verrugas(p, h, n, 11 + j)
def extra_carno(i, g, r):
    if "horn" in i["hueso"]: return ((72, 60, 54) if i["caja"] else (98, 74, 60)), (.12 if i["caja"] == 2 else 0) + (-.1 if (i["y"] if i["cara"] in ("up", "down") else i["x"]) % 2 else 0)
    return ((196, 128, 82) if g > .5 else (92, 52, 42)), .1
def anim_carno(p, P):
    e = .8 / 320
    A = bipedo(p, P, .1168 / e, .3597 / e, dict(paso=(25, .6, 6), carrera=(36, .4, 9), cuerpo=(.045, .07, .02, .0, -.02, .1, 1.4, 1.2, ((0, 0, 0), m0)), cuerpo2=(.04, .07, .09, .12, -.16, .08, 4.0, 2.2, ((.3, 0, .1), m0)),
        embiste=dict(vel=.6931 / e, paso=(44, .32, 9), cuerpo=(.03, .06, .17, .38, .12, .05, 5.0, 2.6, ((.5, 0, .15), m0))), dura=10.0, agacha=.12, cuello_baja=.5, echado=14, pies_echado=-6, brazo_echado=((.2, 0, .1), m0), costado=9, cuello_sentado=(.0, 0, .02), cola_dormida=.2, cola_echada=-.03,
        cuello_dormido=((.66, .42, 0), (.3, .62, 0)), cabeza_dormida=(-.98, .5, .06),
        quieto=dict(rapidez=.35, aire=3, mira=((1.4, .55), (3.6, -.5), (6.0, 0), (8.0, .3), (9.2, 0)), alza=((1.4, -.18), (3.6, .1), (6.0, 0)), ladea=((2.4, .16), (3.6, 0)), pestanea=(1.2, 4.6, 7.6, 9.0))))
    A["idle"]["sonidos"] = {7.0: "snort"}; j = A["idle"]["huesos"]["jaw"]["r"]; A["idle"]["huesos"]["jaw"]["r"] = [(t, (x + .26 * max(0, s(math.pi * (t - 6.9) / .7)) if 6.9 < t < 7.6 else x, y, z), q) for t, (x, y, z), q in j]
    A["sleep"]["dur"] = A["sleep"]["dur"]; A["lie"]["sonidos"] = {1.35: "thud"}; A["death"]["sonidos"] = {.68: "thud"}
    for n in ("walk", "run", "charge"): A[n]["sonidos"] = {0.0: "step", round(A[n]["dur"] / 2, 4): "step"}
    # Rugido: se junta hacia atrás, explota hacia adelante y barre con la cabeza.
    A["roar"] = posa(p, P, 2.4, False, {"body.p": [(0, (0, .5, 0)), (.38, (0, 5, 4)), (.58, (0, .4, -3), SALE), (1.7, (0, 1.2, -2.4)), (2.4, (0, 4, 0))], "body.r": [(0, m0), (.38, (.1, 0, 0)), (.58, (-.14, 0, 0), REBOTE), (1.7, (-.1, 0, 0)), (2.4, (.08, 0, 0))],
        "neck.r": [(0, m0), (.38, (-.4, 0, 0)), (.58, (.3, -.25, 0), REBOTE), (1.2, (.2, .28, 0)), (1.7, (.2, 0, 0)), (2.4, (.2, 0, 0))], "head.r": [(0, m0), (.38, (.45, 0, 0)), (.58, (-.36, -.1, 0), REBOTE)] + temblor(.6, 1.65, (-.34, 0, 0), (.025, .02, .05)) + [(1.7, (-.3, 0, 0)), (2.4, (-.1, 0, 0))],
        "jaw.r": [(0, m0), (.38, (.05, 0, 0)), (.58, (.8, 0, 0), SALE)] + temblor(.6, 1.6, (.76, 0, 0), (.05, 0, 0)) + [(1.65, (.7, 0, 0)), (1.95, (.12, 0, 0)), (2.4, (.18, 0, 0))], "cola": [(0, m0), (.38, (-.4, 0, 0)), (.65, (.45, 0, 0), REBOTE), (1.2, (.3, .3, 0)), (2.4, (.15, 0, 0))],
        **{f"{l}_arm.r": [(0, m0), (.38, (.3, 0, 0)), (.58, (-.6, 0, sg * .4), REBOTE), (1.7, (-.5, 0, sg * .3)), (2.4, m0)] for l, sg in LADOS}})
    d = 2.4
    A["threat"] = posa(p, P, d, True, {"body.p": [(0, (0, 4, 0)), (d / 2, (0, 4.8, 0)), (d, (0, 4, 0))], "body.r": [(t, (.08, y, 0)) for t, y in ((0, 0), (.6, .06), (1.8, -.06), (d, 0))], "neck.r": [(t, (.2, y, 0)) for t, y in ((0, 0), (.6, .22), (1.8, -.22), (d, 0))],
        "head.r": [(t, (-.1, y, -y)) for t, y in ((0, 0), (.6, .12), (1.8, -.12), (d, 0))], "jaw.r": [(0, (.18, 0, 0)), (1.2, (.32, 0, 0)), (d, (.18, 0, 0))], "cola": [(d * i / 16, (.15, .5 * s(TAU * i / 16), 0)) for i in range(17)]})
    # Antes de embestir: baja la cabeza, que es lo que más le pesa, y rasca el suelo dos veces.
    A["windup"] = posa(p, P, .95, False, {"body.p": [(0, (0, .5, 0)), (.25, (0, 4.6, 2)), (.46, (0, 5.2, .7)), (.62, (0, 4.6, 2.4)), (.95, (0, 6, 3.6))], "body.r": [(0, m0), (.3, (.14, 0, 0)), (.95, (.2, 0, 0))], "neck.r": [(0, m0), (.3, (.5, 0, 0)), (.95, (.58, 0, 0))],
        "head.r": [(0, m0), (.3, (.1, .14, 0)), (.6, (.1, -.14, 0)), (.95, (.14, 0, 0))], "jaw.r": [(0, m0), (.5, (.12, 0, 0)), (.95, (.2, 0, 0))], "cola": [(0, m0), (.3, (.4, .4, 0)), (.6, (.4, -.45, 0)), (.95, (.3, 0, 0))]},
        [(0, m0), (.2, (4.5, -8, .1)), (.28, (0, -8, 0), ENTRA), (.46, (0, 7, .5), SALE), (.6, (5, -8, .2)), (.67, (0, -8, 0), ENTRA), (.84, (0, 7, .5), SALE), (.95, (1, 2, .1))], {.3: "scrape", .69: "scrape"})
    A["stun_hit"] = posa(p, P, .55, False, {"body.p": [(0, (0, 4, -2)), (.12, (0, 8, 6), SALE), (.35, (0, 5, 3.4)), (.55, (0, 4.5, 0))], "body.r": [(0, (.2, 0, 0)), (.12, (-.18, .06, .08), SALE), (.55, (.05, 0, 0))], "neck.r": [(0, (.45, 0, 0)), (.1, (-.5, .15, .1), SALE), (.3, (.35, -.1, -.1)), (.55, (.25, 0, .2))],
        "head.r": [(0, m0), (.1, (.6, 0, .3), SALE), (.3, (-.2, 0, -.2)), (.55, (.12, 0, .15))], "jaw.r": [(0, (.1, 0, 0)), (.1, (.7, 0, 0), SALE), (.3, (.2, 0, 0)), (.55, (.35, 0, 0))], "cola": [(0, (.2, 0, 0)), (.16, (.9, .3, 0), SALE), (.55, (-.3, 0, 0))]})
    d = 2.2; mas = lambda base, *w: [(t, tuple(a + e for a, e in zip(base, v)), q) for t, v, q in ondas(d, *w)]
    A["stun"] = posa(p, P, d, True, {"body.p": [(0, (0, 4.5, 0)), (.55, (0, 6.4, 0)), (1.1, (0, 4.5, 0)), (1.65, (0, 6.4, 0)), (d, (0, 4.5, 0))], "body.r": mas((.05, 0, 0), (2, .06, 1, 0), (0, .03, 2, 0)), "neck.r": mas((.25, 0, 0), (2, .2, 1, 1.57), (1, .26, 1, 0), (0, .1, 2, 0)),
        "head.r": mas((.12, 0, 0), (2, .22, 1, .9), (0, .1, 2, .8)), "jaw.r": [(0, (.35, 0, 0)), (1.1, (.22, 0, 0)), (d, (.35, 0, 0))], "lids.p": [(0, (0, .0, 0)), (.5, (0, .0, 0)), (.7, (0, 1, 0)), (1.0, (0, 1, 0)), (1.2, m0), (d, m0)], "cola": mas((-.25, 0, 0), (1, .4, 1, 0))})
    # Mordida: cierra a los 0,3 s y sacude. Solo cuello y cabeza, así se suma a la carrera.
    A["bite"] = {**golpe(.7, {"f1.r": [(0, m0), (.17, (-.3, 0, 0), SALE), (.3, (.34, 0, 0), ENTRA), (.4, (.28, .1, 0)), (.5, (.24, -.1, 0)), (.7, m0)], "f2.r": [(0, m0), (.17, (-.18, 0, 0), SALE), (.3, (.2, 0, 0), ENTRA), (.4, (.16, .08, 0)), (.5, (.14, -.08, 0)), (.7, m0)], "f2.p": [(0, m0), (.17, (0, 0, 1.5)), (.3, (0, 0, -2), ENTRA), (.7, m0)],
        "head.r": [(0, m0), (.17, (-.1, 0, 0), SALE), (.3, (-.24, 0, 0), ENTRA), (.4, (-.12, .1, .24)), (.5, (-.12, -.1, -.22)), (.7, m0)], "jaw.r": [(0, m0), (.2, (.95, 0, 0), SALE), (.3, m0, ENTRA), (.36, (.1, 0, 0)), (.7, m0)]}), "sonidos": {.29: "snap"}}
    return A
sumar("Carnotaurus", (512, 512), .8, p, {"leg": (-5.4, 2.6, .08, (-.08, 0, -1), .42, 2)}, dict(base=(146, 78, 52), osc=(80, 42, 36), panza=(222, 190, 144), claro=(188, 122, 80), acento=(58, 36, 36), iris=(236, 176, 48), pies=(84, 60, 48), garra=(38, 32, 30), escama=3, grano=.16, rodilla=0, rostro=(128, 66, 48), nariz=((0, -1.8, -13.2),), semilla=2, vientre=.74, extra=extra_carno,
    dib=lambda k, z, g, r, x: "osc" if s(z * .34 + 3.2 * (g - .5)) > .3 + 1.3 * max(0, k - .2) else "acento" if k < .1 and r > .4 else None, cara=lambda x, y, z, g: "osc" if y < -3.6 or abs(z + 6.5) < 2 and y < .5 or z < -13 and abs(x) < 1.1 and y < 1.6 else "claro" if y > 2 else "acento" if g > .64 else None,
    pata=lambda y, z, g, l: "pies" if l > 1.5 else "osc" if s(y * .4 + 3 * g) > .6 else None), anim_carno)
