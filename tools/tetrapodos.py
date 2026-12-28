"""Los vertebrados de tierra del Carbonífero, versión detallada. Comparten el armado, pero cada uno tiene su silueta, su piel, su marcha y sus gestos."""
import math
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU
from carbonifero import golpe
from anatomia import marcha, mover, pata_completa, quieto, ruido

s, c = math.sin, math.cos
POLOS = {"arm": (-.75, -.1, .8), "leg": (-.7, -.2, -.8)}


def filas(x, zs, y, sube=False):
    """Dientes a los dos lados: zs son (z, largo)."""
    return [(sx * x - .5, y - (l if sube else 0), z, 1, l, 1) for z, l in zs for sx in (-1, 1)]


def armar(y, W, H, LA, LB, lomo, cuello, cabeza, ojo, yb, boca, arriba, abajo, cola, brazo, pierna, extra=None, cresta=1):
    """y: altura del centro del tronco; LA y LB: largo del pecho y de la cadera; lomo: ancho del filo; boca: (ancho, alto, largo) de la
    mandíbula; brazo y pierna: (L1, L2, grosores, dedos, hacia afuera, guiñada)."""
    fl = max(2, H - 4); mid = LB // 2
    p = {"body": ("root", (0, y, -LA / 2), (0, 0, 0), [(-W / 2, -H / 2, -LA / 2, W, H, LA + 1), (-W / 2 - 1, -H / 2 + 1.6, -LA / 2 + 2, W + 2, fl, LA - 1),
                 (-lomo / 2, -H / 2 - cresta, -LA / 2 + 1, lomo, cresta + 1, LA), (-W / 2 + 1, H / 2 - 1.2, -LA / 2 + 2, W - 2, 2, LA - 2)], "cuerpo"),
         "b1": ("body", (0, 0, LA / 2), (.03, 0, 0), [(-W / 2, -H / 2 + .05, -1, W, H, mid + 1), (-W / 2 - .5, -H / 2 + 1.7, 0, W + 1, fl, LB), (-W / 2 + 1, -H / 2 - .1, mid - 1, W - 2, H - 1, LB - mid + 1),
                (-lomo / 2, -H / 2 - cresta + .1, 0, lomo, cresta + 1, LB)], "cuerpo")}
    padre, piv = "b1", (0, -H * .12, LB - .6)
    for i, (w, h, l, rx) in enumerate(cola):
        n = f"b{i + 2}"; p[n] = (padre, piv, (rx, 0, 0), [(-w / 2, -h / 2, 0, w, h, l + 1)] + ([(-.5 if w < 5 else -1, -h / 2 - .8, 0, 1 if w < 5 else 2, 1, l + 1)] if h > 3 and cresta else []), "cuerpo"); padre, piv = n, (0, 0, l)
    rx = 0; padre, piv = "body", (0, -H * .14, -LA / 2 + 1)
    for i, (w, h, l, r) in enumerate(cuello):
        p[f"f{i + 1}"] = (padre, piv, (r, 0, 0), [(-w / 2, -h / 2, -l, w, h, l + 2)], "cuerpo"); padre, piv = f"f{i + 1}", (0, 0, -l + .5); rx += r
    ex, ey, ez, t = ojo; bw, bh, bl = boca[:3]; fondo = boca[3] if len(boca) > 3 else bw + 1
    p["head"] = (padre, piv, (-rx, 0, 0), list(cabeza), "cabeza")
    p["jaw"] = ("head", (0, yb, 0), (.02, 0, 0), [(-bw / 2, 0, -bl, bw, bh, bl), (-fondo / 2, -.3, -bl // 2 + 1, fondo, bh + 1, bl // 2 + 1)], "mandibula")
    p["tongue"] = ("jaw", (0, 0, -1), (0, 0, 0), [(-max(1, bw // 2) / 2, -.45, -bl + 3, max(1, bw // 2), 1, bl - 2)], "lengua")
    p["throat"] = ("jaw", (0, bh * .7, 0), (0, 0, 0), [(-(bw - 1) / 2, 0, -bl // 2, bw - 1, 2, bl // 2 + 1)], "papada")
    if arriba: p["teeth"] = ("head", (0, yb - .2, 0), (0, 0, 0), arriba, "diente")
    if abajo: p["teeth2"] = ("jaw", (0, 0, 0), (0, 0, 0), abajo, "diente")
    if t == 2:
        # Ojo al costado, con ceja; el párpado duerme adentro de la ceja y baja para pestañear.
        p["head"][3].extend([(-ex - .7, ey - 2, ez - 1, 2, 2, 5), (ex - 1.3, ey - 2, ez - 1, 2, 2, 5)])
        p["eyes"] = ("head", (0, 0, 0), (0, 0, 0), [(-ex - .3, ey, ez, 1, 2, 2), (ex - .7, ey, ez, 1, 2, 2)], "ojo")
        p["lids"] = ("head", (0, 0, 0), (0, 0, 0), [(-ex - .45, ey - 1.98, ez - .2, 1, 2, 3), (ex - .55, ey - 1.98, ez - .2, 1, 2, 3)], "parpado")
    else:
        # Ojos saltones arriba de la cabeza: el párpado sube desde adentro.
        p["eyes"] = ("head", (0, 0, 0), (0, 0, 0), [(-ex - 1, ey, ez, 3, 3, 3), (ex - 2, ey, ez, 3, 3, 3)], "ojo")
        p["lids"] = ("head", (0, 0, 0), (0, 0, 0), [(-ex - 1.1, ey + 3, ez - .15, 3, 3, 3), (ex - 1.9, ey + 3, ez - .15, 3, 3, 3)], "parpado")
    hx = W / 2 - .4; hz = LB - 4.5; hy = -.03 * H
    patas = {"arm": (-hx - brazo[4], -LA + 2.5, brazo[5], POLOS["arm"]), "leg": (-hx - pierna[4], hz, pierna[5], POLOS["leg"])}
    p |= pata_completa("arm", "body", (-hx, H * .12, -LA / 2 + 3), *brazo[:4]); p |= pata_completa("leg", "b1", (-hx + .3, hy, hz), *pierna[:4])
    p |= extra or {}
    return quieto(p, patas), patas


def piel(K):
    """K: colores (base, osc, panza, claro, acento, iris, pies) y "dib"(k, z, g, r, x) que devuelve el nombre de un color o nulo."""
    ex, ey, ez, t = K["ojo"]; frente = K["frente"]; yb = K["yb"]
    def f(i):
        z, k, cara, (px, py, pz), x, y = i["zona"], i["k"], i["cara"], i["p"], i["x"], i["y"]
        r = ruido(px * .9, py * .9, pz * .9, 5); g = ruido(px * .32, py * .32, pz * .32, K.get("semilla", 9))
        if z == "diente": return (238, 230, 208), .12 * (1 - k)
        if z == "garra": return K.get("garra", (50, 42, 40)), .1 if cara == "up" else 0
        if z == "lengua": return (178, 86, 88), -.16 if x == i["cw"] // 2 and i["cw"] > 1 and cara == "up" else 0
        ir = K["iris"]; brillo = tuple(int(v + (255 - v) * .65) for v in ir); hondo = tuple(int(v * .72) for v in ir)
        if z == "ojo":
            if t == 3:
                if cara == "down": return ir, 0
                if cara in ("west", "east"): return ((18, 14, 12, 255) if y == 1 and x in (1, 2 if cara == "east" else 0) else (*(brillo if y == 0 and x == 1 else ir if y == 0 else hondo), 255)), 0
                return ir, (.12 if cara == "up" and (x, y) == (1, 1) else 0)
            if cara not in ("west", "east"): return hondo, 0
            ade = x == (1 if cara == "west" else 0)
            return (*((22, 14, 14) if ade and y == 1 else brillo if ade else ir if y == 0 else hondo), 255), 0
        if z == "parpado": return K.get("parpado", K["osc"]), .08
        largo, alto = (y, x) if cara in ("up", "down") else (x, y); e = (largo + (alto // 2 % 2)) % 3
        luz = (0 if K.get("lisa") else -.07 if e == 0 else .03 if e == 1 and alto % 2 == 0 else 0) + (r - .5) * .07 + (g - .5) * .15
        if K.get("lisa") and cara == "up" and abs(i["local"][0]) < 1 and z != "pie": luz += .1
        if z == "pie": return K["pies"], luz
        if z == "pata":
            lejos = (py - 13) / 10; d = K["pata"](py, g, lejos) if "pata" in K else ("pies" if lejos > .6 + .4 * (g - .5) else None)
            if i["N"][0] * px < 0 and i["N"][1] > -.3 and lejos < .5: d = "claro"
            return K[d or "base"], luz
        if z in ("vela", "espina"): return K["vela"](i, g, luz)
        if z in ("cabeza", "mandibula", "papada"):
            lx, ly, lz = i["local"]
            if z == "papada": return K["papada"] if "papada" in K and int(lz) % 2 == 0 else K["panza"], luz
            if z == "mandibula": return ((150, 74, 76) if cara == "up" else K["panza"] if k > .3 else K["claro"]), luz - (.1 if y == 0 and cara not in ("up", "down") else 0)
            if cara == "down": return (166, 88, 86), luz + (.08 if y % 2 else 0)
            if cara in ("west", "east"):
                if frente + .8 < lz < frente + 2.1 and yb - 3.2 < ly < yb - 2: return (22, 16, 16, 255), 0
                d = K["cabeza"](lx, ly - ey, lz - ez, g) if "cabeza" in K else None
                if d: return K[d], luz
                if ly > yb - 1.3: return K["panza"], luz + (-.08 if int(lz) % 2 else .04)
                if ly > yb - 2.4: return K["claro"], luz
            if cara == "up":
                d = K["corona"](lx, lz, g) if "corona" in K else ("osc" if abs(lx) < 1.1 else None)
                if d: return K[d], luz + .03
            return K.get("rostro", K["base"]), luz
        borde = K.get("vientre", .74) + .1 * (g - .5)
        if cara == "down" and k > .5 or k > borde and cara != "up": return K["panza"], luz - .04
        d = K["dib"](k, pz, g, r, px) if cara != "down" else None
        return K[d] if d else K["claro"] if k > borde - .13 else K["base"], luz
    return f


# ---------- movimiento ----------
def curva(pts, x):
    for (a, u), (b, v) in zip(pts, pts[1:]):
        if x <= b: k = (x - a) / (b - a) if b > a else 1; k = k * k * (3 - 2 * k); return u + (v - u) * k
    return pts[-1][1]


def saltos(pts, rapidez=.25):
    """Pasa de (momento, valor) a una curva con cambios rápidos y pausas largas."""
    r = [(0, 0)]
    for t, v in pts: r += [(t, r[-1][1]), (t + rapidez, v)]
    return r


def paso_largo(p, patas, vel, viaje, apoyo, alza, fases, cuerpo, talon):
    """Achica el paso hasta que las patas lleguen; al ser más corto, va más seguido y sigue sin patinar."""
    for _ in range(40):
        try: return marcha(p, patas, vel, round(viaje / vel / apoyo, 3), apoyo, alza, fases, cuerpo, talon)
        except AssertionError: viaje *= .95
    raise AssertionError("no hay paso posible")


def animar(p, patas, vel, M):
    """M: forma de moverse. Ver ESPECIES."""
    cola = sorted((n for n in p if n[0] == "b" and n[1:].isdigit() and n != "b1"), key=lambda n: int(n[1:])); nf = sum(1 for n in p if n[0] == "f" and n[1:].isdigit())
    def cuerpo(giro, rebote, rolido, baja, mece, cab=0., boca=0.):
        def f_(f):
            w = c(TAU * (f - .02)); d = lambda q: c(2 * TAU * (f - q)); pecho = -giro * w; v = s(TAU * f)
            r = {"body.p": (-rolido * 7 * v, baja + rebote * d(.09), 0), "body.r": (.02 * d(.2) + cab, pecho, rolido * v), "b1.r": (-cab * .8 + .02 * d(.3), 1.75 * giro * w, -rolido * 1.5 * v),
                 "f1.r": (-cab * .6 - .03 * d(.22), -pecho * .55, -rolido * .5 * v), "head.r": (-cab * .3 + .04 * d(.28), .05 * giro * w, -rolido * .4 * v), "jaw.r": (boca + .015 * (1 + d(.1)), 0, 0)}
            if nf > 1: r["f2.r"] = (0, -pecho * .4, 0)
            for i, h in enumerate(cola): r[f"{h}.r"] = (.02 * d(.3 + .06 * i) + (M.get("cola", 0) if i < 2 else 0), -mece * (.55 + .8 * i / len(cola)) * c(TAU * (f - .1 - .1 * i)), 0)
            if "sail" in p: r["sail.r"] = (0, 0, -rolido * 1.2 * s(TAU * (f - .12))); r["sail2.r"] = (0, 0, rolido * 1.2 * s(TAU * (f - .12)))
            return r
        return f_
    dg = M.get("desfase", .06); fases = {"r_arm": 0, "l_leg": dg, "l_arm": .5, "r_leg": .5 + dg}
    g, rb, ro, me = M["marcha"]; largo = M["paso"]
    A = {"walk": paso_largo(p, patas, vel, largo, M.get("apoyo", .58), M.get("alza", 3), fases, cuerpo(g, rb, ro, M.get("baja", .3), me), .75),
         "run": paso_largo(p, patas, vel * 2, largo * 1.15, .4, M.get("alza", 3) * 1.35, {**fases, "l_leg": .03, "r_leg": .53}, cuerpo(g * 1.35, rb * 1.9, ro, M.get("baja", .3) + .7, me * 1.25, .05, .1), .95)}

    # Quieto: cada especie trae sus momentos. El tiempo va en segundos.
    d = M.get("dura", 9.0); Q = M["quieto"]; R = M.get("rapidez", .3); mira = saltos(Q.get("mira", ()), R) + [(d, 0)]; alza = saltos(Q.get("alza", ()), R * 1.3) + [(d, 0)]; ladea = saltos(Q.get("ladea", ()), R) + [(d, 0)]
    peso = [(0, 0), (d * .2, 0), (d * .32, 1), (d * .5, 1), (d * .62, -.8), (d * .85, -.8), (d, 0)]; ritmo = Q.get("aire", 3); lat = Q.get("papada", 0)
    entre = lambda t, a, b: max(0, min(1, (t - a) / .2, (b - t) / .2))
    def idle(f):
        t = f * d; aire = s(TAU * ritmo * f); w = curva(peso, t); g = curva(mira, t); a = curva(alza, t); l = curva(ladea, t)
        ol = s(TAU * 3 * t) * max([entre(t, *q) for q in Q.get("olfatea", ())] or [0]); ma = max([entre(t, *q) for q in Q.get("mastica", ())] or [0]); bo = max([curva(((q, 0), (q + .5, 1), (q + 1.1, 1), (q + 1.45, 0)), t) if t > q else 0 for q in Q.get("bosteza", ())] or [0])
        fl = sum(max(0, s(math.pi * (t - q) / .5)) if 0 < t - q < .5 else 0 for q in Q.get("flexiona", ()))
        r = {"body.p": (w * .7, -.2 * aire + .1 * abs(w) + fl * M.get("flexion", 1.6), 0), "body.r": (.008 * aire + fl * .06, -.05 * g, .03 * w), "b1.r": (-.006 * aire - fl * .05, .05 * w, -.02 * w),
             "f1.r": (a * .7 - bo * .2, g * (.45 if nf > 1 else .6), 0), "head.r": (a * .3 + .03 * ol - bo * .4 - fl * .12, g * .4, l + g * .1), "jaw.r": (.02 + .03 * max(0, ol) + ma * .11 * (1 + s(TAU * 2.6 * t)) + bo * .85, 0, ma * .06 * s(TAU * 1.3 * t)),
             "throat.p": (0, lat * (.5 + .5 * s(TAU * 2.4 * t)) + .3 * max(0, aire) + bo * .5, 0)}
        if nf > 1: r["f2.r"] = (a * .4 - bo * .15, g * .3, 0)
        la = M.get("latigo", ())
        for i, h in enumerate(cola):
            q = sum(s(TAU * 2.2 * (t - u - .05 * i)) * (1 - (t - u - .05 * i) / .9) if 0 < t - u - .05 * i < .9 else 0 for u in la)
            r[f"{h}.r"] = (0, .05 * s(TAU * f - .5 * i) + .03 * i / len(cola) * s(TAU * 2 * f - .8 * i) + .05 * w + .16 * q, 0)
        if "sail" in p: r["sail.r"] = r["sail2.r"] = (0, 0, .02 * s(TAU * 2 * f) - .02 * w)
        return r
    def pies(f, q, x, z, gi):
        t = f * d
        for pata, a, b, modo in Q.get("pies", ()):
            if q == pata and a < t < b:
                e = min(1, (t - a) / .25, (b - t) / .25); e = e * e * (3 - 2 * e)
                if modo == "alza": return x, z - 1.5 * e, gi, .7 * e, 3.2 * e, .5 * e
                k = (t - a - .25) / (b - a - .5) * 3 % 1; k = k if 0 < e == 1 else 0      # rasca el suelo tres veces
                return x, z - 3 * e + 6 * k * e * (1 if k < .6 else 2.5 - 2.5 * k), gi, .15 * e, (.1 if k < .6 else 1.6) * e, .3 * e
        return x, z, gi
    A["idle"] = mover(p, patas, d, True, idle, pies, n=round(d * 13))
    baja = 2 if M.get("ojos", 2) == 2 else -3
    guino = lambda t: [(t, (0, 0, 0), SUAVE), (t + .07, (0, baja, 0), SUAVE), (t + .13, (0, baja, 0), SUAVE), (t + .24, (0, 0, 0), SUAVE)]
    A["idle"]["huesos"]["lids"] = {"p": [(0, (0, 0, 0), RECTO)] + [k for t in Q.get("pestanea", (1.7, 4.3, 4.65, 7.)) for k in guino(t)] + [(d, (0, 0, 0), RECTO)]}

    # Mordida: solo cuello y cabeza, así se suma a la carrera.
    q, est, sac, abre = M.get("mordida", (.55, 2, .16, .8)); e = q / .6
    A["attack"] = golpe(q, {"f1.p": [(0, (0, 0, 0)), (.08 * e, (0, -.2, est * .5)), (.17 * e, (0, .3, -est), SALE), (.4 * e, (0, .2, -est * .6)), (q, (0, 0, 0))],
        "f1.r": [(0, (0, 0, 0)), (.08 * e, (-.28, 0, 0)), (.17 * e, (.3, 0, 0), ENTRA), (.28 * e, (.24, sac, 0)), (.4 * e, (.18, -sac, 0)), (q, (0, 0, 0))],
        "head.r": [(0, (0, 0, 0)), (.08 * e, (-.3, 0, 0)), (.17 * e, (-.14, 0, 0)), (.28 * e, (-.1, sac, sac * 1.4)), (.4 * e, (-.08, -sac, -sac * 1.4)), (q, (0, 0, 0))],
        "jaw.r": [(0, (0, 0, 0)), (.1 * e, (abre, 0, 0), SALE), (.17 * e, (.05, 0, 0), ENTRA), (.4 * e, (.08, 0, 0)), (q, (0, 0, 0))],
        "lids.p": [(0, (0, 0, 0)), (.12 * e, (0, 0, 0)), (.17 * e, (0, baja, 0)), (.4 * e, (0, baja, 0)), (q, (0, 0, 0))]})

    # Pastar: se agacha de adelante, arranca de dos tirones y levanta la cabeza para masticar.
    if "come" in M:
        T = 2.4; hondo = M["come"]
        def eat(f):
            t = f * T; b = curva(((0, 0), (.45, 1), (1.25, 1), (1.7, .15), (2.15, .12), (T, 0)), t); tir = sum(max(0, s(math.pi * (t - u) / .22)) if 0 < t - u < .22 else 0 for u in (.75, 1.12)); ma = entre(t, 1.45, 2.3); pr = max(0, s(TAU * 2.5 * (t - .3))) if .3 < t < 1.1 else 0
            r = {"body.p": (0, 1.4 * b, -.5 * tir), "body.r": (.1 * b, 0, 0), "b1.r": (-.09 * b, 0, 0), "f1.r": (hondo * b - .2 * tir, .1 * s(TAU * t * .8) * b, 0), "head.r": (hondo * .3 * b - .15 * tir, .08 * s(TAU * t * .8 + 1) * b, .12 * tir), "jaw.r": (.35 * pr + ma * .14 * (1 + s(TAU * 2.8 * t)), 0, ma * .08 * s(TAU * 1.4 * t))}
            if nf > 1: r["f2.r"] = (hondo * .5 * b - .1 * tir, 0, 0)
            for i, h in enumerate(cola): r[f"{h}.r"] = (0, .06 * s(TAU * f - .5 * i) - .06 * s(0 - .5 * i), 0)
            return r
        A["eat"] = mover(p, patas, T, False, eat, n=40)
    # Nadar: patas pegadas al cuerpo y ondula de punta a punta.
    if M.get("nada"):
        def nado(f):
            r = {"body.r": (0, -.12 * s(TAU * f), 0), "b1.r": (0, .26 * s(TAU * f - .9), 0), "f1.r": (-.05, .06 * s(TAU * f), 0), "head.r": (-.05, .06 * s(TAU * f), 0)}
            for i, h in enumerate(cola): r[f"{h}.r"] = (0, (.36 + .06 * i) * s(TAU * f - 1.6 - .8 * i), 0)
            return r
        # Asoma los ojos y el hocico, larga el aire y toma.
        A["breathe"] = golpe(1.4, {"f1.r": [(0, (0, 0, 0)), (.25, (-.3, 0, 0), SALE), (.95, (-.26, 0, 0)), (1.4, (0, 0, 0))], "head.r": [(0, (0, 0, 0)), (.25, (-.35, 0, 0), SALE), (.95, (-.3, 0, 0)), (1.4, (0, 0, 0))],
                                   "throat.p": [(0, (0, 0, 0))] + [(.2 + .12 * j, (0, 1.2 if j % 2 else 0, 0)) for j in range(8)] + [(1.4, (0, 0, 0))], "jaw.r": [(0, (0, 0, 0)), (.3, (.2, 0, 0)), (.5, (0, 0, 0)), (1.4, (0, 0, 0))]})
        A["swim"] = mover(p, patas, .55, True, nado, lambda f, q, x, z, gi: (x * .82, z + 3.5 + .8 * s(TAU * f + (0 if x < 0 else math.pi)), gi, 1.1, 3.5, .4), n=20)
    return A


# ---------- especies ----------
def vela(p, LA, LB, H):
    """Espinas del Ianthasaurus, con travesaños y la piel festoneada entre una y otra. Va en dos tramos, para doblarse con el lomo."""
    alto = lambda t: 4 + 11 * s(math.pi * min(1, max(0, .02 + t * .9))) ** .9
    r = {}
    for hueso, n, z0, L in (("body", "sail", -LA / 2 + .5, LA), ("b1", "sail2", 0, LB - 1)):
        cajas, barras = [], []
        for j in range(0, int(L), 1):
            z = z0 + j; t = ((z + (0 if hueso == "body" else LA / 2)) + LA / 2) / (LA + LB); h = round(alto(t)); esp = j % 3 == 1
            cajas.append((-.5, -h - (1 if esp else 0), z, 1, h + (1 if esp else 0) + 1, 1))
            if esp: barras += [(-1.5, -round(h * k), z, 3, 1, 1) for k in ((.35, .62, .88) if h > 9 else (.45, .85))]
        r[n] = (hueso, (0, -H / 2, 0), (0, 0, 0), cajas, "vela"); r[n + "_bars"] = (n, (0, 0, 0), (0, 0, 0), barras, "espina")
    r["sail0"] = ("f1", (0, -2.5, 0), (0, 0, 0), [(-.5, -h, z, 1, h + 1, 1) for z, h in ((-5, 2), (-3.4, 3), (-1.8, 4))], "vela")
    r["sail0_bars"] = ("sail0", (0, 0, 0), (0, 0, 0), [(-1.5, -2, -5, 3, 1, 1), (-1.5, -3, -1.8, 3, 1, 1)], "espina")
    return r


def piel_vela(K):
    def f(i, g, luz):
        if i["zona"] == "espina": return K["hueso_vela"], .08
        k = i["k"]; z = i["p"][2]
        if i["local"][1] > -1.5: return K["osc"], luz
        d = min((z - q) ** 2 + ((i["local"][1] + 7.2) * 1.0) ** 2 for q in (-6.5, 2.5))     # dos ocelos para asustar
        if d < 1.6: return (30, 28, 40), luz
        if d < 5.5: return (250, 214, 120), luz
        return (K["osc"] if i["y"] == 0 and k < .4 and i["cara"] != "up" else (226, 128, 54) if k < .45 + .2 * (g - .5) else (186, 74, 44)), luz + (.1 if int(z) % 3 == 0 else 0)
    return f


D = {}      # nombre: (argumentos de armar, colores, movimiento, velocidad de marcha en el juego, escala, tamaño de textura)
D["Limnoscelis"] = (dict(y=14.5, W=12, H=9, LA=12, LB=13, lomo=6, cuello=[(10, 8, 4, -.1), (9, 7, 3, 0)], cabeza=[(-5, -3.6, -6, 10, 6, 7), (-4, -3, -8, 8, 5, 3), (-3, -2.6, -13, 6, 5, 6), (-2.5, -1.8, -15, 5, 4, 3), (-5.5, -1.2, -5, 11, 3, 6), (-2, -4.2, -5.4, 4, 1, 6)],
    ojo=(4.8, -2, -5.4, 2), yb=2.4, boca=(5, 2, 14, 8), arriba=filas(2.7, ((-7.2, 1), (-8.5, 1), (-9.8, 2), (-11.2, 2)), 0) + filas(2.1, ((-13.2, 2), (-14.5, 2)), 0) + filas(.8, ((-15, 2),), 0), abajo=filas(1.9, ((-7.6, 1), (-9.2, 1), (-10.6, 1), (-12.4, 2)), .2, True),
    cola=[(8, 7, 8, -.12), (6, 6, 8, -.07), (4, 5, 8, .02), (3, 4, 8, .05), (2, 3, 8, .04), (1, 2, 7, .02)], brazo=(7, 6, (5, 4), (2, 3, 4, 4, 3), 5, .4), pierna=(7, 7, (5, 4), (2, 3, 4, 5, 3), 5.2, .5)),
    dict(base=(84, 92, 100), osc=(46, 50, 62), panza=(196, 188, 164), claro=(132, 136, 132), acento=(108, 116, 118), iris=(226, 112, 48), pies=(58, 62, 72), semilla=4,
         dib=lambda k, z, g, r, x: "osc" if abs(g - .5) < .05 + .05 * (1 - k) else "acento" if g > .66 and k < .6 else None,
         corona=lambda x, z, g: "osc" if abs(g - .5) < .07 else None, cabeza=lambda x, y, z, g: "osc" if abs(g - .5) < .05 and y < 2 else None),
    dict(marcha=(.2, .35, .05, .2), paso=18, alza=2.4, apoyo=.64, dura=11.0, cola=-.02, rapidez=.55, mordida=(.6, 2.6, .24, .95), come=.32,
         quieto=dict(mira=((1.5, .4), (4, 0), (7.5, -.35), (9.8, 0)), alza=((1.5, -.08), (4, 0)), bosteza=(5.0,), aire=2, papada=.3, pestanea=(1.4, 4.9, 7.4, 10))), 0.17, 0.48, (256, 128))
D["Desmatodon"] = (dict(y=10.8, W=16, H=15, LA=13, LB=15, lomo=6, cresta=1, cuello=[(11, 10, 4, 0), (9, 9, 3, .05)], cabeza=[(-5, -5, -7, 10, 8, 8), (-4, -2.8, -10, 8, 6, 4), (-5.6, -1, -5, 11, 4, 5), (-3, -5.6, -5, 6, 1, 5)],
    ojo=(4.8, -2.2, -5.5, 2), yb=3, boca=(8, 4, 9), arriba=[(-2.6 + 1.3 * i, 0, -10.4, 1, 2, 1) for i in range(4)] + filas(3.2, ((-6, 1), (-7.6, 1)), 0), abajo=[(-2 + 1.3 * i, -1, -8.9, 1, 2, 1) for i in range(3)],
    cola=[(10, 11, 6, -.16), (8, 9, 6, -.14), (6, 6, 7, .02), (4, 4, 6, .1), (2, 2, 6, .1)], brazo=(8, 7, (6, 5), (2, 3, 3, 3, 2), 4.6, .3), pierna=(8, 8, (7, 5), (2, 3, 3, 4, 2), 4.4, .35)),
    dict(base=(126, 120, 74), osc=(74, 70, 44), panza=(214, 200, 152), claro=(166, 156, 106), acento=(178, 116, 62), iris=(150, 92, 40), pies=(84, 74, 50), papada=(178, 116, 62),
         dib=lambda k, z, g, r, x: "osc" if s(z * .55 + 3 * (g - .5)) > .35 + 1.1 * k ** 2 else "acento" if r > .72 and k < .5 else None, rostro=(150, 128, 78),
         cabeza=lambda x, y, z, g: "acento" if y > .5 and y < 3 and z > -1 else None),
    dict(marcha=(.09, .5, .07, .1), paso=20, alza=2.6, apoyo=.66, baja=.2, dura=10.0, desfase=.1, rapidez=.5, mordida=(.7, 1.5, .1, .5), come=.5, latigo=(6.5,),
         quieto=dict(mira=((3.6, .3), (6, 0), (7.6, -.28), (9.2, 0)), alza=((3.4, -.1), (6, 0)), mastica=((.4, 3.2), (6.2, 8.6)), aire=2, papada=.2)), .16, .65, (256, 256))
D["Ianthasaurus"] = (dict(y=13.8, W=6, H=7, LA=12, LB=13, lomo=2, cuello=[(4, 5, 4, -.22), (4, 4, 3, -.08)], cabeza=[(-2.5, -3, -5, 5, 5, 6), (-2, -2.3, -8, 4, 4, 4), (-1.5, -1.5, -10, 3, 3, 3), (-3, -.4, -3.5, 6, 2, 4)],
    ojo=(2.4, -1.5, -4.6, 2), yb=1.7, boca=(3, 1, 9), arriba=filas(1.6, ((-4.6, 1), (-6, 1), (-7.4, 2)), 0) + filas(1.1, ((-9.4, 1),), -.3), abajo=filas(1, ((-5.4, 1), (-7, 1), (-8.4, 1)), .3, True),
    cola=[(5, 5, 7, -.14), (4, 4, 7, -.05), (3, 3, 7, .03), (2, 3, 7, .05), (1, 2, 7, .05), (1, 1, 6, .03)], brazo=(7, 7, (3, 2), (2, 3, 4, 4, 2), 4.3, .3), pierna=(7, 8, (3, 2), (2, 3, 4, 5, 3), 4.3, .4), extra=vela(None, 12, 13, 7)),
    dict(base=(78, 116, 104), osc=(38, 58, 62), panza=(224, 212, 162), claro=(138, 164, 134), acento=(226, 128, 54), iris=(244, 190, 62), pies=(48, 70, 70), papada=(226, 100, 48), hueso_vela=(76, 50, 44),
         dib=lambda k, z, g, r, x: "osc" if s(z * .9 + 2 * (g - .5)) > .55 and k < .62 else "acento" if .5 < k < .6 and int(z) % 4 == 0 else None,
         cabeza=lambda x, y, z, g: "osc" if abs(y - .7) < .8 and z < 5 and z > -4 else "acento" if 1.5 < y < 2.6 and z > -2 else None),
    dict(marcha=(.17, .4, .045, .18), paso=15, dura=9.0, rapidez=.2, mordida=(.42, 2, .12, .75), flexion=2.0,
         quieto=dict(mira=((2.6, .45), (4.2, -.35), (5.4, 0)), alza=((.3, -.15), (2.5, 0), (6, -.2), (8.2, 0)), flexiona=(.7, 1.25, 1.8, 6.4, 6.95, 7.5), papada=.8)), 0.18, 0.26, (256, 128))
D["Ianthodon"] = (dict(y=13.2, W=6, H=8, LA=11, LB=13, lomo=2, cuello=[(5, 6, 4, -.3), (4, 5, 3, -.12)], cabeza=[(-2.5, -3.5, -5, 5, 6, 6), (-2, -2.9, -9, 4, 5, 5), (-1.5, -2, -11, 3, 4, 3), (-3, -.6, -4, 6, 3, 4)],
    ojo=(2.4, -1.8, -4.8, 2), yb=2, boca=(3, 1, 10), arriba=filas(1.6, ((-3.6, 1), (-4.9, 1), (-6.6, 3), (-7.8, 3)), 0) + filas(1.1, ((-9.4, 1), (-10.9, 2)), -.2), abajo=filas(1, ((-5.4, 1), (-6.8, 1), (-9, 2)), .3, True),
    cola=[(5, 6, 7, -.14), (4, 5, 7, -.08), (3, 3, 7, .02), (2, 3, 7, .06), (1, 2, 7, .06)], brazo=(7, 8, (3, 2), (2, 3, 4, 4, 2), 3.8, .22), pierna=(8, 8, (4, 2), (2, 3, 4, 5, 3), 3.8, .3)),
    dict(base=(184, 132, 70), osc=(92, 52, 36), panza=(238, 220, 172), claro=(216, 176, 114), acento=(206, 92, 44), iris=(120, 176, 90), pies=(104, 66, 44),
         dib=lambda k, z, g, r, x: "osc" if (.1 < k < .24 or .4 < k < .5 + .06 * s(z * .7)) and r > .16 else "acento" if k <= .1 and r > .5 else None,
         cabeza=lambda x, y, z, g: "osc" if 0 <= y - .8 < 1.6 and z > -4 else None, corona=lambda x, z, g: "osc" if .8 < abs(x) < 1.9 else None),
    dict(marcha=(.14, .5, .04, .16), paso=16, alza=3.6, dura=9.0, rapidez=.18, mordida=(.42, 2.4, .2, .85), latigo=(5.2,),
         quieto=dict(mira=((1.2, .5), (2.2, .15), (3.4, -.45), (5, 0), (7, .3), (8.2, 0)), alza=((1, -.25), (5, .2), (6.8, 0)), ladea=((2.2, .25), (3.2, 0)), olfatea=((5.2, 6.7),), pies=(("r_arm", 1.1, 3.3, "alza"),), aire=4)), 0.19, 0.3, (256, 128))
D["Petrolacosaurus"] = (dict(y=13.6, W=5, H=5, LA=11, LB=12, lomo=1, cuello=[(3, 4, 6, -.3), (3, 3, 6, -.12)], cabeza=[(-2, -2.3, -4, 4, 4, 5), (-1.5, -1.6, -7, 3, 3, 4), (-2.4, -.3, -3, 5, 2, 3)],
    ojo=(1.9, -1.2, -3.8, 2), yb=1.4, boca=(2, 1, 6), arriba=filas(1, ((-3.6, 1), (-4.9, 1)), 0) + filas(.8, ((-6.9, 2),), 0), abajo=[],
    cola=[(4, 4, 7, -.1), (3, 3, 7, -.02), (2, 3, 7, .02), (2, 2, 8, .02), (1, 2, 8, .02), (1, 1, 8, .02), (1, 1, 7, .02)], brazo=(7, 8, (2, 2), (2, 3, 4, 5, 3), 4.6, .3), pierna=(8, 11, (3, 2), (2, 3, 4, 6, 4), 4.8, .4)),
    dict(base=(196, 162, 96), osc=(44, 92, 96), panza=(242, 230, 188), claro=(222, 200, 146), acento=(56, 142, 134), rostro=(56, 142, 134), iris=(236, 200, 80), pies=(60, 88, 84), papada=(232, 126, 70),
         dib=lambda k, z, g, r, x: ("osc" if int(z / 2.6) % 2 else None) if z > 12 else "osc" if .36 < k < .54 else "acento" if k < .2 and int(z) % 3 == 0 else None,
         cabeza=lambda x, y, z, g: "osc" if abs(y - .8) < .7 and z > -3 else None),
    dict(marcha=(.24, .3, .05, .26), paso=18, alza=3.4, apoyo=.5, dura=8.0, rapidez=.1, mordida=(.32, 2, .1, .7), latigo=(2.6, 6.3),
         quieto=dict(mira=((.7, .5), (1.6, .2), (2.4, -.5), (3.6, -.2), (4.2, .35), (5.6, 0), (6.4, -.3), (7.3, 0)), alza=((.7, -.2), (3.6, .1), (4.2, -.25), (7.2, 0)), ladea=((1.6, .3), (2.4, 0), (5.6, -.25), (6.4, 0)), pies=(("l_arm", 4.3, 5.5, "alza"),), aire=6, papada=.6, pestanea=(.6, 2.3, 4.1, 6.3))), 0.19, 0.2, (128, 128))
D["Melanedaphodon"] = (dict(y=11.4, W=14, H=13, LA=13, LB=14, lomo=4, cresta=2, cuello=[(10, 9, 4, -.05), (9, 8, 3, 0)], cabeza=[(-4.5, -4.5, -7, 9, 7, 8), (-3.5, -3, -11, 7, 6, 5), (-3, -1.6, -12, 6, 4, 2), (-5, -1.4, -5, 10, 4, 5), (-2, -5.2, -6, 4, 1, 6)],
    ojo=(4.3, -2, -6, 2), yb=2.6, boca=(6, 3, 11), arriba=filas(3.2, ((-4.8, 1), (-6.1, 1), (-7.4, 1), (-8.7, 1), (-10, 1)), .15) + filas(2.6, ((-11.4, 1),), .15) + [(x, .15, -12.1, 1, 1, 1) for x in (-1.9, -.5, .9)], abajo=filas(2.5, ((-5.4, 1), (-6.7, 1), (-8, 1), (-9.3, 1)), .1, True) + [(x, -.9, -10.9, 1, 1, 1) for x in (-1.2, .2)],
    cola=[(9, 9, 9, -.16), (7, 7, 9, -.09), (5, 5, 9, .04), (3, 4, 9, .1), (2, 2, 8, .08)], brazo=(8, 7, (5, 4), (3, 4, 4, 4, 2), 4.8, .3), pierna=(8, 8, (6, 4), (2, 3, 4, 4, 2), 4.6, .35)),
    dict(base=(118, 86, 54), osc=(64, 44, 34), panza=(210, 180, 126), claro=(158, 122, 78), acento=(208, 158, 82), iris=(206, 140, 52), pies=(70, 52, 38),
         dib=lambda k, z, g, r, x: "osc" if k < .16 + .1 * (g - .5) else "acento" if any(abs(k - q) < .055 and (z + 40 + 2 * j) % 5 < 1.9 for j, q in enumerate((.3, .47))) else None, rostro=(100, 70, 46),
         cabeza=lambda x, y, z, g: "acento" if abs(y - .8) < 1 and 2 < z < 4 else "osc" if y < .5 else None),
    dict(marcha=(.12, .45, .06, .13), paso=19, alza=2.6, apoyo=.64, dura=10.0, rapidez=.4, mordida=(.6, 2, .14, .65), come=.42,
         quieto=dict(mira=((1.4, -.35), (3, 0), (8.2, .3), (9.4, 0)), alza=((3.4, .3), (6.2, 0)), olfatea=((3.6, 4.3), (5.6, 6.3)), mastica=((6.5, 9),), pies=(("r_arm", 4.2, 5.8, "rasca"),), aire=3)), .17, .5, (256, 128))
D["Carbonodraco"] = (dict(y=15.4, W=8, H=7, LA=10, LB=11, lomo=2, cuello=[(7, 6, 3, -.08), (6, 5, 3, 0)], cabeza=[(-4, -2.9, -6, 8, 5, 7), (-3, -2.1, -8, 6, 4, 3), (-4.6, -1, -4, 9, 3, 5), (-1.5, -3.4, -5, 3, 1, 5)],
    ojo=(3.8, -1.4, -5.4, 2), yb=1.9, boca=(5, 2, 7), arriba=filas(3.2, ((-2.8, 1), (-4.1, 1)), 0) + filas(2.8, ((-5.6, 3), (-6.9, 3)), 0) + [(-1.2, 0, -8.1, 1, 2, 1), (.2, 0, -8.1, 1, 2, 1)], abajo=filas(1.6, ((-2.6, 1), (-3.9, 1), (-6.6, 1)), .3, True),
    cola=[(6, 5, 7, -.1), (4, 4, 7, -.05), (3, 3, 7, .04), (2, 2, 7, .05), (1, 1, 6, .03)], brazo=(6, 6, (3, 3), (2, 3, 4, 4, 2), 4.4, .4), pierna=(6, 7, (4, 3), (2, 3, 4, 5, 3), 4.6, .5)),
    dict(base=(66, 96, 62), osc=(28, 40, 36), panza=(222, 206, 140), claro=(128, 144, 84), acento=(228, 176, 52), iris=(240, 96, 36), pies=(40, 54, 42), papada=(228, 150, 48),
         dib=lambda k, z, g, r, x: "acento" if (z + 40 + 1.5 * (g - .5)) % 6 < 1.1 and k < .66 else "osc" if (z + 40 + 1.5 * (g - .5)) % 6 < 2.6 and k < .6 else None,
         cabeza=lambda x, y, z, g: "acento" if abs(y - 1 - z * .25) < .6 and z > 2 else "osc" if y < .6 and z > -3 else None),
    dict(marcha=(.24, .35, .05, .24), paso=15, alza=2.6, apoyo=.55, dura=8.0, rapidez=.14, mordida=(.4, 2.4, .26, 1.0),
         quieto=dict(mira=((1, .45), (2.6, -.4), (4.2, 0), (6.6, .3), (7.4, 0)), alza=((1, -.12), (4.2, 0)), bosteza=(4.6,), aire=4, papada=.5)), 0.17, 0.22, (128, 128))
D["Anthracodromeus"] = (dict(y=16, W=6, H=5, LA=11, LB=12, lomo=2, cuello=[(4, 4, 3, -.15), (4, 4, 2, 0)], cabeza=[(-2.5, -2.3, -5, 5, 4, 6), (-2, -1.6, -7, 4, 3, 3), (-3, -.4, -3.4, 6, 2, 4)],
    ojo=(2.4, -1.2, -4.6, 2), yb=1.4, boca=(3, 1, 6), arriba=filas(1.5, ((-4.6, 1), (-6.2, 1)), 0), abajo=[],
    cola=[(4, 4, 7, -.06), (3, 3, 7, -.02), (3, 3, 7, .02), (2, 2, 7, .02), (2, 2, 7, .02), (1, 1, 7, .02), (1, 1, 6, .02)], brazo=(7, 4, (2, 2), (3, 6, 6, 5, 3), 5, .3), pierna=(7, 5, (3, 2), (3, 5, 6, 8, 5), 5, .4)),
    dict(base=(128, 118, 96), osc=(70, 66, 58), panza=(224, 216, 184), claro=(166, 160, 132), acento=(206, 202, 164), iris=(168, 196, 90), pies=(88, 78, 62), garra=(36, 30, 30),
         dib=lambda k, z, g, r, x: "acento" if abs(x) < 1.1 and k < .2 else "osc" if s(z * .7) + (g - .5) * 3 > .5 and k < .6 else "acento" if r > .78 else None,
         cabeza=lambda x, y, z, g: "osc" if abs(y - .8) < .7 else None),
    dict(marcha=(.26, .25, .05, .26), paso=14, alza=2.6, apoyo=.54, dura=8.0, rapidez=.12, mordida=(.34, 1.8, .1, .7), latigo=(6.8,),
         quieto=dict(mira=((.8, -.4), (2, .1), (3.2, .5), (4.8, 0), (6, -.25), (7.2, 0)), alza=((.8, -.25), (3, .05), (6, -.2), (7.2, 0)), ladea=((2, .35), (3.2, 0), (4.8, -.3), (6, 0)), pies=(("r_arm", 2.1, 3.0, "alza"), ("l_arm", 4.9, 5.8, "alza")), aire=5, papada=.5)), 0.15, 0.16, (128, 128))
D["Amphibamus"] = (dict(y=17, W=7, H=5, LA=8, LB=9, lomo=3, cresta=0, cuello=[(8, 4, 2, 0)], cabeza=[(-5, -2.4, -6, 10, 4, 7), (-4, -2, -8, 8, 3, 3), (-3, -1.6, -9, 6, 3, 2)],
    ojo=(3.6, -4.4, -5.4, 3), yb=1.4, boca=(8, 1, 7), arriba=[], abajo=[], cola=[(5, 4, 5, -.05), (3, 4, 5, -.02), (2, 4, 6, 0), (1, 3, 6, .02), (1, 2, 5, .02)], brazo=(5, 4, (3, 2), (3, 4, 4, 3), 4, .45), pierna=(6, 5, (4, 3), (2, 3, 4, 4, 3), 4.4, .6)),
    dict(base=(98, 142, 62), osc=(44, 70, 42), panza=(240, 226, 162), claro=(170, 190, 96), acento=(206, 186, 64), iris=(240, 178, 48), pies=(80, 112, 54), papada=(244, 206, 110), parpado=(98, 142, 62), lisa=True, garra=(118, 146, 74), semilla=21,
         dib=lambda k, z, g, r, x: "osc" if g > .6 else "acento" if g > .565 else None, corona=lambda x, z, g: "osc" if g > .6 else "acento" if g > .57 else None,
         cabeza=lambda x, y, z, g: "osc" if 3.2 < y < 4.4 and z > 0 else None, pata=lambda y, g, l: "osc" if s(y * 1.6 + g * 3) > .5 else None),
    dict(marcha=(.26, .3, .04, .2), paso=14, alza=2.6, apoyo=.56, dura=8.0, rapidez=.13, mordida=(.34, 2, .05, .8), nada=True, ojos=3,
         quieto=dict(mira=((2, .35), (3.6, 0), (5.6, -.35), (7, 0)), alza=((2, -.1), (3.6, 0)), aire=4, papada=1.0, flexiona=(4.6,), pestanea=(1.2, 3.5, 3.85, 6.9))), 0.15, 0.2, (128, 128))

FORMAS, ANIMACIONES = {}, {}
for n, (forma, K, M, marcha_, esc, tam) in D.items():
    if n == "Ianthasaurus": K["vela"] = piel_vela(K)
    partes, patas = armar(**forma); K |= dict(ojo=forma["ojo"], yb=forma["yb"], frente=min(b[2] for b in forma["cabeza"]))
    FORMAS[n] = dict(tam=tam, escala=esc, partes=partes, piel=piel(K), zonas={})
    ANIMACIONES[n] = lambda p, patas=patas, M=M, v=704 * marcha_ ** 2 / esc: animar(p, patas, v, M)
