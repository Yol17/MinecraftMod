"""Las animaciones de pelea de los tres titanes. La lista, con lo que dura cada una y cuándo pega, está en notas/titanes.md.

Además de esas hay tres que solo avisan (lunge_warn, dive_warn y buck_warn): el juego ya esperaba ese rato antes de pegar.
En los modelos "y" crece hacia abajo y la cabeza mira a -z: girar en x con signo más baja la trompa y levanta la cola.
"""
import math
import anatomia as N_, artropodos as B_, acuaticos as A_
from anatomia import armazon
from animaciones import RECTO, SUAVE, SALE, ENTRA, REBOTE, TAU, valor
from acuaticos import cadena, onda, ciclo

s, c = math.sin, math.cos
m0 = (0, 0, 0)
LADOS = (("r", 1), ("l", -1))
suave = lambda k: (lambda k: k * k * (3 - 2 * k))(max(0, min(1, k)))
pico = lambda t, en, ancho: max(0, 1 - abs(t - en) / ancho)
sube_ = lambda t, a, b: suave((t - a) / (b - a))
meseta = lambda t, a, b, d, e: sube_(t, a, b) * (1 - sube_(t, d, e))


def lee(K, t):
    """Pistas {"hueso.r": [(tiempo, valor[, curva])]} en el instante t."""
    return {k: valor([(q[0], q[1], q[2] if len(q) > 2 else SUAVE) for q in v], t) for k, v in K.items()}


def suma(*ds):
    r = {}
    for d in ds:
        for k, v in d.items(): r[k] = tuple(a + b for a, b in zip(r.get(k, m0), v))
    return r


def firme(p, ps, dur, loop, cuerpo, pies, n, **mas):
    """mover(), arrimando los pies al cuerpo lo justo para que lleguen."""
    for i in range(30):
        def cerca(f, q, x, z): x2, z2, alto = pies(f, q, x, z) if pies else (x, z, 0); h = ps[q]["cadera"][0]; return h + (x2 - h) * .98 ** i, z2, alto
        try: return B_.mover(p, ps, dur, loop, cuerpo, cerca, n, **mas)
        except AssertionError: pass
    raise AssertionError("no llegan")


# ================================================================ Arthropleura
ORDEN = ["f5", "f4", "f3", "f2", "f1", "body"] + [f"b{i}" for i in range(1, 9)]
ALZA = {"f1": -.2, "f2": -.34, "f3": -.34, "f4": -.22, "f5": .14, "head": .5}      # lo mismo que LIFT en TitanArthropleura: ahí están los golpes
VUELTA = .46        # lo que dobla cada tramo para cerrar la rueda
CENTRO, LOMO = 59.2, 44.0       # alto del centro de la rueda, y de ahí a la espalda: igual que en TitanRenderer


def arthropleura(p, ps):
    tramo = lambda q: q.split("_")[2][:-1]; lado = lambda q: 1 if q[0] == "r" else -1; idx = {n: i for i, n in enumerate(ORDEN)}
    delante = {"f2", "f3", "f4", "f5"}; atras = lambda q: tramo(q) not in delante
    def cara(t, abre=0., caen=0., v=1., tiembla=.15):
        """Mandíbulas abiertas, antenas caídas y ojos."""
        r = {}
        for l, g in LADOS:
            q = 0 if g > 0 else .4
            r[f"{l}_jaw.r"] = (0, g * abre, 0); r[f"{l}_antenna.r"] = (caen + tiembla * s(TAU * (v * t + q)), g * (tiembla * s(TAU * (v * t + q + .3)) + .3 * max(0, -caen)), 0)
            r[f"{l}_antenna2.r"] = (caen * .6 + tiembla * s(TAU * (v * t + q + .2)), 0, 0); r[f"{l}_eye.r"] = (0, 0, -g * caen * .4)
            for k in (1, 2): r[f"{l}_palp{k}.r"] = (.15 * s(TAU * (2 * v * t + .3 * k + q)), 0, 0)
        return r
    def patas_libres(fn):
        """fn(q, i, signo) -> (giro, sube, dobla) de una pata que no pisa."""
        r = {}
        for q in ps:
            v = fn(q, idx[tramo(q)] + (.5 if q[-1] == "B" else 0), lado(q))
            if v: a, b, d = v; g = lado(q); r[f"{q}.r"] = (0, g * a, g * b); r[f"{q}b.r"] = (0, 0, -g * d)
        return r
    A = {}

    # --- dormido: echado, las patas plegadas
    def duerme(f):
        r = {"body.p": (0, 17.5 - .7 * s(TAU * f), 0), "head.r": (.06, 0, 0), **cara(f * 6, 0, .35, 1 / 3, .05)}
        for n in ORDEN:
            if n != "body": i = idx[n]; j = i + (1 if n[0] == "f" else -1); r[f"{n}.p"] = (0, -.9 * (s(TAU * f - i * .5) - s(TAU * f - j * .5)), 0); r[f"{n}.r"] = (0, .035 * s(i * .9), 0)
        return r
    A["sleep"] = firme(p, ps, 6.0, True, duerme, lambda f, q, x, z: (x * .8, z + 4, 0), 36)

    # --- aviso de la embestida: baja la cabeza, raspa y se encoge
    T = 1.5
    JOROBA = {"f1": .06, "f2": .09, "f3": .07, "f4": .0, "f5": -.03, "b1": -.07, "b2": -.09, "b3": -.05, "b4": .02, "b5": .12, "b6": .22, "b7": .26, "b8": .24}
    alzada = lambda q: tramo(q) in ("b6", "b7", "b8")      # la cola queda en el aire: es lo que se ve de lejos
    def encoge(f):
        t = f * T; k = sube_(t, .05, 1.2); rasca = sum(pico(t, e, .16) for e in (.45, .8, 1.15)); vibra = sube_(t, 1.0, 1.35) * s(TAU * 14 * t)
        r = {"body.p": (vibra * .8, -14 * k, 11 * k), "head.r": (.34 * k - .1 * rasca, .06 * vibra, 0), **cara(t, .75 * k + .1 * vibra, -.7 * k, 3)}
        for n in ORDEN:
            if n != "body": r[f"{n}.p"] = (0, 0, (3.2 if n[0] == "f" else -2.6) * k); r[f"{n}.r"] = (JOROBA[n] * k, .03 * vibra * (n[0] == "b"), 0)
        return {**r, **patas_libres(lambda q, i, g: (.25 * s(TAU * (3 * t - .2 * i)) * k, (.3 + .15 * s(TAU * (3 * t - .2 * i))) * k, -.2 * k) if alzada(q) else None)}
    def raspa(f, q, x, z):
        t = f * T; n = tramo(q); d = idx["body"] - idx[n]; z += (11 + (3.2 if d > 0 else 2.6) * d) * sube_(t, .05, 1.2) * .75; alto = 0
        if n in ("f5", "f4", "f3"):      # tres rasguños para atrás, alternando los lados
            for j, e in enumerate((.45, .8, 1.15)):
                u = (t - e + .2) / .36
                if 0 < u < 1 and (n == "f4" or (lado(q) > 0) == (j % 2 == 0)): z -= 13 * s(TAU * u); alto = 9 * max(0, s(TAU * u))
        return x, z, alto
    A["windup"] = firme(p, {q: d for q, d in ps.items() if not alzada(q)}, T, False, encoge, raspa, 36)

    # --- la embestida: los pies van a la velocidad de verdad, 0,85 bloques por tick
    vel, D = 272.0, .46; viaje = 40.0; fases = {q: (idx[tramo(q)] + (.5 if q[-1] == "B" else 0)) * .17 + (.5 if q[0] == "l" else 0) for q in ps}
    def embiste(f):
        r = {"body.p": (0, 1.5 + 1.4 * c(TAU * 2 * f), 0), "body.r": (.02 * s(TAU * f), 0, .03 * s(TAU * f)), "head.r": (.3 + .06 * s(TAU * 2 * f), .05 * s(TAU * f), 0), **cara(f, .8 + .12 * s(TAU * 2 * f), -.8, 1, .12)}
        for n in ORDEN:
            if n != "body": i = idx[n]; r[f"{n}.p"] = (0, 1.6 * (s(TAU * (f + i * .11)) - s(TAU * (f + (i + (1 if n[0] == "f" else -1)) * .11))), 0); r[f"{n}.r"] = ({"f4": .05, "f5": .08}.get(n, 0), .02 * s(TAU * f - .55 * i), 0)
        return r
    while True:
        ap = viaje / vel / D
        def corre(f, q, x, z): dz, fuera, _, alto, _ = B_.ciclo_pie(f + fases[q], viaje, ap, 9); return x + (-fuera if x < 0 else fuera), z + dz, alto
        try: A["charge"] = B_.mover(p, ps, D, True, embiste, corre, 20, velocidad=vel); break
        except AssertionError: viaje *= .95

    # --- choque: la cabeza rebota y el cuerpo se arruga de adelante para atrás
    T = .6
    def choca(f):
        t = f * T; fin = sube_(t, .3, T); r = {"body.p": (0, -5 * pico(t, .16, .14) + 3 * fin, -3 * pico(t, .06, .1)), "head.r": (-.75 * pico(t, .1, .1) + .3 * fin - .12 * pico(t, .3, .1), .25 * pico(t, .22, .14), .2 * pico(t, .2, .16)), **cara(t, .9 * (1 - fin) + .1, -.9 * (1 - fin) + .7 * fin, 6)}
        for n in ORDEN:
            i = idx[n]; k = pico(t, .05 + .028 * i, .13)
            if n != "body": r[f"{n}.p"] = (0, 0, (6 if n[0] == "f" else -5) * k); r[f"{n}.r"] = ((-.16 if i % 2 else .16) * k, .1 * k * (-1) ** (i // 2), 0)
        return r
    def salta(f, q, x, z): i = idx[tramo(q)]; return x, z, 7 * pico(f * T, .06 + .028 * i, .12)
    A["crash"] = firme(p, ps, T, False, choca, salta, 24)
    def mareo(f, k=1.):
        """Se tambalea: lo que comparten stunned y exposed."""
        return {"body.r": (0, 0, .05 * k * s(TAU * f)), **{f"{n}.r": (0, (.05 if n[0] == "b" else .035) * k * s(TAU * f - .5 * idx[n]), 0) for n in ORDEN if n != "body"}}
    def tambalea(f): return suma(mareo(f), {"body.p": (4 * s(TAU * f), 3 + 1.2 * c(TAU * 2 * f), 0), "head.r": (.3 + .08 * c(TAU * 2 * f), .22 * s(TAU * f - .6), .2 * s(TAU * f - .3)), "f5.r": (.08, 0, 0), **cara(f * 2, .1 + .08 * s(TAU * f), .7, .5, .1)})
    def torpe(f, q, x, z): k = pico((f * 2 + idx[tramo(q)] * .23 + (.5 if q[0] == "l" else 0)) % 1, .5, .16); return x * 1.03, z, 4 * k
    A["stunned"] = firme(p, ps, 2.0, True, tambalea, torpe, 36)

    # --- se entierra de cabeza (el juego lo baja 5 bloques en el mismo tiempo)
    T = 1.2
    def cava(f):
        t = f * T; r = {"body.p": (0, -4 * pico(t, .2, .2), 0), "head.r": (-.35 * pico(t, .12, .12) + .55 * sube_(t, .15, .4), .12 * s(TAU * 5 * t), 0), **cara(t, .5 + .3 * s(TAU * 5 * t), -.8, 5)}
        for n in ORDEN:
            i = idx[n]; ola = meseta(t, .1 + .045 * i, .32 + .045 * i, .5 + .045 * i, .85 + .045 * i)
            if n != "body": r[f"{n}.r"] = ((.26 if n[0] == "f" else .15) * ola * (1 if n[0] == "f" else 1), .06 * s(TAU * 2.5 * t - .7 * i), 0)
        return r
    pala = patas_libres
    def cavar_patas(t): return pala(lambda q, i, g: (.55 * s(TAU * (4 * t - .13 * i) + (math.pi if g < 0 else 0)), .3 + .3 * c(TAU * (4 * t - .13 * i)), .25))
    A["dig"] = B_.mover(p, {}, T, False, lambda f: {**cava(f), **{k: tuple(sube_(f * T, 0, .2) * e for e in v) for k, v in cavar_patas(f * T).items()}}, None, 30)

    # --- brota: el tercio de adelante para arriba, y cae sobre las patas
    T = 1.8
    def abiertas(t, k, v=3): return pala(lambda q, i, g: None if atras(q) else (.3 * s(TAU * (v * t - .2 * i)) * k, (.45 + .15 * s(TAU * (v * t - .17 * i))) * k, (-.25 + .2 * s(TAU * (v * t - .2 * i))) * k))
    def brota(f):
        t = f * T; k = sube_(t, -.12, .3) * (1 - suave((t - 1.05) / .3) ** 2); golpe_ = pico(t, 1.42, .12); r = {"body.p": (0, -5 * pico(t, .3, .25) + 4 * golpe_, 0), **cara(t, (.8 + .2 * s(TAU * 4 * t)) * k + .1, -.6 * k, 4)}
        for n, a in ALZA.items(): r[f"{n}.r"] = (a * k * (1 + .12 * pico(t, .38, .2)) + (.1 * golpe_ if n != "head" else -.3 * pico(t, 1.5, .15)), .09 * k * s(TAU * 1.1 * t - idx.get(n, -1) * .3), 0)
        for i in range(1, 9): r[f"b{i}.r"] = (-.08 * pico(t, .1 + .05 * i, .25), .05 * k * s(TAU * 1.5 * t - .5 * i), 0)
        return {**r, **abiertas(t, k)}
    def mover_atras(dur, loop, cuerpo, n, pies=None, **mas): return firme(p, {q: d for q, d in ps.items() if atras(q)}, dur, loop, cuerpo, pies, n, **mas)
    A["emerge"] = mover_atras(T, False, brota, 40)

    # --- la rueda
    def arco(a_de):
        """Pose enroscada: a_de(i) va de 0 a 1 en cada tramo. El cuerpo sube lo justo para no hundirse."""
        g = {}
        for n in ORDEN:
            if n[0] == "f": g[n] = (VUELTA * a_de(n), 0, 0)
            elif n != "body": g[n] = (-VUELTA * a_de(n), 0, 0)
        g["head"] = (.7 * a_de("f5"), 0, 0); R, P = armazon(p, g, {}); hondo = 24
        for n in ORDEN:
            for y, z in ((-14, -10), (-14, 10), (4, -10), (4, 10)): v = R[n] @ (0, y, z) + P[n]; hondo = max(hondo, v[1])
        return g, 24 - hondo
    CIERRA = -(CENTRO + LOMO - 28)
    def rueda(k, t, patas=1.):
        """k de 0 a 1, o una función por tramo. Cerrada del todo, el centro queda justo sobre el origen."""
        fk = k if callable(k) else lambda n: k; g, y = arco(fk); total = sum(fk(n) for n in ORDEN) / len(ORDEN); fin = suave((total - .8) / .2)
        # Entre que está parado y que apoya en el lomo, las patas todavía lo sostienen.
        y = y * (1 - fin) + CIERRA * fin; r = {f"{n}.r": v for n, v in g.items()}; r["body.p"] = (0, y, 20 * suave(total)); r |= cara(t, .1, -.5 * total, 1, .05 * (1 - total))
        def plega(q, i, g_): a = fk(tramo(q)); return (.25 * a * (1 if i < 5 else -1), .32 * a, 2.05 * a)
        return {**r, **pala(plega)}
    T = 1.8
    def enrosca(f):
        t = f * T; lejos = lambda n: abs(idx[n] - 5) if n[0] == "f" else abs(idx[n] - 5) * 5 / 8
        k = lambda n: sube_(t, .12 + .1 * (5 - lejos(n)), 1.15 + .1 * (5 - lejos(n))); r = rueda(k, t); x, y, z = r["body.p"]; r["body.p"] = (x, y - 5 * pico(t, .12, .12), z); return r
    A["curl"] = B_.mover(p, {}, T, False, enrosca, None, 45)
    A["roll"] = B_.mover(p, {}, 1.0, True, lambda f: rueda(1.0, 0), None, 1)

    # --- queda mareado, con la panza al aire
    def exhibe(f, k=1., meneo=1.):
        t = f * 3.0; r = suma(mareo(f, meneo), {"body.p": (3 * meneo * s(TAU * f), 1.5 * c(TAU * 2 * f) * meneo, 0), **{f"{n}.r": (a * k + .03 * meneo * s(TAU * 2 * f - .4 * j), .05 * meneo * s(TAU * f - .3 * j), 0) for j, (n, a) in enumerate(ALZA.items())},
            "head.r": (ALZA["head"] * k * .6, .2 * meneo * s(TAU * f - 1.6), .22 * meneo * s(TAU * f - 1.2)), **cara(t, (.5 + .12 * s(TAU * 2 * f)) * k, .55 * k, 1 / 3, .1)})
        return {**r, **pala(lambda q, i, g: None if atras(q) else (.12 * s(TAU * (f - .1 * i)), (.55 + .1 * s(TAU * (2 * f - .12 * i))) * k, (.15 + .15 * s(TAU * (2 * f - .1 * i))) * k))}
    A["exposed"] = mover_atras(3.0, True, exhibe, 48)
    T = .6; base = {k: v[0][1] for k, v in ((f"{h}.{e}", ks) for h, d in A["exposed"]["huesos"].items() for e, ks in d.items())}
    def abre(f):
        t = f * T; k = 1 - suave(t / .34); r = rueda(k, t); u = 1 - k; rebote = 1 + .25 * pico(t, .4, .14); x, y, z = r["body.p"]
        # De a poco deja la rueda y toma la pose de la que sigue, pasándose un poco.
        return {h: tuple(a * k + b * u * (rebote if h.split(".")[0] in ALZA else 1) for a, b in zip(r.get(h, m0), base.get(h, m0))) for h in {*r, *base}} | {"body.p": tuple(a + b * u for a, b in zip((x, y, z), base["body.p"]))}
    A["uncurl"] = B_.mover(p, {}, T, False, abre, None, 24)
    return A


# ================================================================ Pholiderpeton
def pholiderpeton(p, P, con_patas, recoge, cosas):
    tras, _ = cadena(p); reeds = [h for h in p if h.startswith("reed") and h[-1] != "b"]; A = {}
    def en_tierra(dur, loop, fn, pies, n):
        for i in range(25):
            def cerca(f, q, x, z, gi): v = pies(f, q, x, z, gi) if pies else (x, z, gi); return (v[0] * .985 ** i, *v[1:])
            try: return N_.mover(p, P, dur, loop, fn, cerca, n)
            except AssertionError: pass
        raise AssertionError("no llegan")
    def en_barro(dur, loop, fn, n, pies=recoge, rema=.1): return {**con_patas(fn, dur, n, pies, rema), "loop": loop}
    cola = lambda fn, desde=0: {f"{h}.r": fn(i) for i, h in enumerate(tras) if i >= desde}
    ondea = lambda t, a, v=1., desde=3: cola(lambda i: (0, a * (i - desde + 1) / 5 * s(TAU * v * t - .6 * i), 0), desde)

    # --- mordisco en tierra: junta la cara contra el lomo, y cierra a los 0,55
    T = 1.0
    K = {"body.p": [(0, m0), (.4, (0, -4, 9)), (.55, (0, 2, -13), ENTRA), (.68, (0, 1, -12)), (T, m0)], "body.r": [(0, m0), (.4, (-.15, 0, 0)), (.55, (.05, 0, 0), ENTRA), (T, m0)], "f1.r": [(0, m0), (.4, (-.3, 0, 0)), (.55, (.12, 0, 0), ENTRA), (T, m0)],
         "head.r": [(0, m0), (.4, (-.46, 0, 0)), (.55, (.2, 0, 0), ENTRA), (.65, (.1, .16, .12)), (.76, (.1, -.14, -.1)), (T, m0)], "jaw.r": [(0, m0), (.34, (.95, 0, 0)), (.47, (.95, 0, 0)), (.55, (0, 0, 0), ENTRA), (T, m0)], "throat.p": [(0, m0), (.4, (0, 4, 0)), (.6, m0), (T, m0)], "b1.r": [(0, m0), (.4, (.09, 0, 0)), (.55, (-.03, 0, 0)), (T, m0)]}
    A["bite"] = en_tierra(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .14 * s(math.pi * f), 1.5), **cosas(f, 2, .15 * s(math.pi * f))}, None, 30)

    # --- asoma: el aviso de que va a saltar. Saca media cabeza del barro y abre la boca de a poco
    T = 1.5
    def asoma(f):
        t = f * T; k = sube_(t, 0, .7); hincha = max(0, s(TAU * 2.2 * t)) * k; tiembla = sube_(t, .9, 1.4) * s(TAU * 11 * t)
        return {"body.p": (0, -9 * k, 8 * sube_(t, .9, T)), "body.r": (-.2 * k, 0, .02 * tiembla), "f1.r": (-.26 * k, .02 * tiembla, 0), "head.r": (-.3 * k + .1 * sube_(t, 1.1, T), 0, .03 * tiembla), "jaw.r": (.95 * sube_(t, .35, 1.25) + .03 * tiembla, 0, 0), "throat.p": (0, 6 * hincha, 0),
                "b1.r": (.1 * k, 0, 0), "b2.r": (.08 * k, 0, 0), **ondea(t, .3 * k, 1.2), **cosas(f, 9, .1 + .2 * k)}
    A["lunge_warn"] = en_barro(T, False, asoma, 40, lambda f, q, x, z, gi: (x * .95, z + 4, gi, .5, 8, .2))

    # --- salta del barro: cierra la boca a los 0,7
    T = 1.4
    K = {"body.p": [(0, (0, -9, 8)), (.3, (0, -22, -4), SALE), (.7, (0, -6, -16)), (.9, (0, 3, -13)), (T, m0)], "body.r": [(0, (-.2, 0, 0)), (.25, (-.36, 0, 0), SALE), (.7, (.06, 0, 0)), (.9, (.1, 0, 0)), (T, m0)], "f1.r": [(0, (-.26, 0, 0)), (.3, (-.18, 0, 0)), (.7, (.12, 0, 0)), (T, (-.08, 0, 0))],
         "head.r": [(0, (-.2, 0, 0)), (.3, (-.4, 0, 0)), (.6, (-.36, 0, 0)), (.7, (.22, 0, 0), ENTRA), (.82, (.12, .2, .14)), (.96, (.1, -.18, -.12)), (T, (-.05, 0, 0))], "jaw.r": [(0, (.9, 0, 0)), (.2, (1.05, 0, 0)), (.6, (1.05, 0, 0)), (.7, (.02, 0, 0), ENTRA), (T, m0)], "tongue.r": [(0, m0), (.4, (-.2, 0, 0)), (.7, m0), (T, m0)],
         "b1.r": [(0, (.1, 0, 0)), (.3, (.12, 0, 0)), (.75, (-.04, 0, 0)), (T, m0)], "b2.r": [(0, (.08, 0, 0)), (.3, (.1, 0, 0)), (.75, m0), (T, m0)]}
    A["lunge"] = en_barro(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .4 * (1 - f) + .1, 2.4), **cosas(f, 3, .3 * (1 - f))}, 42, lambda f, q, x, z, gi: (x * (.9 if q.endswith("arm") else .74), z + (-14 if q.endswith("arm") and f < .55 else 17), gi, 1.2, 13, .5), .3)

    # --- come: agarra la carne del piso y la traga a los cabezazos
    T = 2.4
    K = {"body.p": [(0, m0), (.45, (0, 3, -4)), (.65, (0, 3, -4)), (1.0, (0, -3, 3)), (2.0, (0, -2, 2)), (T, m0)], "f1.r": [(0, m0), (.45, (.1, 0, 0)), (.65, (.13, 0, 0)), (1.0, (-.16, 0, 0)), (1.9, (-.14, 0, 0)), (T, m0)],
         "head.r": [(0, m0), (.45, (-.02, 0, .1)), (.65, (.2, 0, .1)), (.95, (-.42, 0, 0)), (1.12, (-.18, 0, 0)), (1.3, (-.46, .08, 0)), (1.48, (-.2, 0, 0)), (1.66, (-.5, -.08, 0)), (1.95, (-.3, 0, 0)), (T, m0)],
         "jaw.r": [(0, m0), (.38, (.42, 0, 0)), (.55, (.42, 0, 0)), (.66, (.16, 0, 0)), (.95, (.16, 0, 0)), (1.05, (.5, 0, 0)), (1.14, (.08, 0, 0)), (1.36, (.5, 0, 0)), (1.48, (.06, 0, 0)), (1.72, (.42, 0, 0)), (1.84, (0, 0, 0)), (T, m0)],
         "throat.p": [(0, m0), (1.8, m0), (1.95, (0, 7, 4)), (2.12, (0, 4, 14)), (2.3, m0), (T, m0)], "body.r": [(0, m0), (.45, (.05, 0, 0)), (1.0, (-.05, 0, 0)), (T, m0)]}
    A["eat"] = en_tierra(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .1 * s(math.pi * f), .8), **cosas(f, 4, .1 * s(math.pi * f))}, None, 48)

    # --- huele: la recorre con la trompa, se queda quieto y la deja
    T = 2.0
    K = {"body.p": [(0, m0), (.35, (0, 3, -4)), (1.2, (0, 3, -5)), (1.5, (0, -2, 7)), (T, (0, -1, 5))], "f1.r": [(0, m0), (.35, (.16, .08, 0)), (.75, (.16, -.1, 0)), (1.2, (.16, 0, 0)), (1.5, (-.2, 0, 0)), (T, (-.12, .2, 0))],
         "head.r": [(0, m0), (.35, (.26, .2, .05)), (.75, (.26, -.2, -.05)), (1.1, (.24, 0, 0)), (1.25, (.24, 0, 0)), (1.45, (-.3, 0, .12)), (1.7, (-.15, .3, .1)), (T, (-.1, .38, 0))], "jaw.r": [(0, m0), (1.3, m0), (1.45, (.4, 0, 0)), (1.65, (.03, 0, 0)), (T, m0)], "lids.p": [(0, m0), (1.2, m0), (1.35, (0, -4, 0)), (T, (0, -3, 0))]}
    A["sniff"] = en_tierra(T, False, lambda f: suma({**lee(K, f * T), **ondea(f * T, .08, .8), **cosas(f, 3, .06)}, {"head.p": (0, 0, -1.6 * max(0, s(TAU * 5 * f * T)) * (f * T < 1.1)), "throat.p": (0, 3.5 * max(0, s(TAU * 5 * f * T)) * (f * T < 1.1), 0)}), None, 50)

    # --- agarra al jugador (0,3), se lo lleva sacudiendo la cabeza, y lo suelta
    T = .6
    K = {"body.p": [(0, (0, -12, -8)), (.3, (0, -2, -14)), (T, (0, 2, 0))], "body.r": [(0, (-.16, 0, 0)), (.3, (.08, 0, 0)), (T, (.03, 0, 0))], "f1.r": [(0, (-.12, 0, 0)), (.3, (.1, 0, 0)), (T, m0)], "head.r": [(0, (-.36, 0, 0)), (.18, (-.4, 0, 0)), (.3, (.18, 0, 0), ENTRA), (.45, (-.22, .1, .15)), (T, m0)],
         "jaw.r": [(0, (1.0, 0, 0)), (.18, (1.05, 0, 0)), (.3, (.26, 0, 0), ENTRA), (T, (.3, 0, 0))]}
    A["grab"] = en_barro(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .3, 2), **cosas(f, 2, .3)}, 24, rema=.25)
    def arrastra(f):
        # El tirón fuerte cae justo donde se repite, que es cuando lastima.
        q = s(TAU * 2 * f); tiron = max(0, c(TAU * f)) ** 4; o = onda(p, f, .06, .42, 1.4, 1.0)
        return {**{f"{h}.r": (0, v, 0) for h, v in o.items()}, "body.r": (.05 * c(TAU * f), o["body"], .16 * s(TAU * f)), "body.p": (3 * s(TAU * f), 2 * c(TAU * f), 5 * tiron), "f1.r": (.04, .16 * q, 0), "head.r": (.1 * tiron - .05, .38 * q, .3 * s(TAU * 2 * f - .5)), "jaw.r": (.3 - .16 * tiron, 0, 0), "throat.p": (0, 4 * tiron, 0), **cosas(f, 2, .35)}
    A["drag"] = en_barro(1.2, True, arrastra, 36, rema=.35)
    T = .7
    K = {"body.p": [(0, m0), (.14, (0, -7, 9), SALE), (T, m0)], "body.r": [(0, m0), (.14, (-.16, 0, .12), SALE), (.4, (-.05, 0, -.08)), (T, m0)], "f1.r": [(0, m0), (.14, (-.26, .1, 0), SALE), (.4, (-.1, -.12, 0)), (T, (-.08, 0, 0))], "head.r": [(0, m0), (.14, (-.55, .2, .25), SALE), (.34, (-.3, -.25, -.2)), (.52, (-.1, .12, .1)), (T, (-.05, 0, 0))], "jaw.r": [(0, (.3, 0, 0)), (.12, (1.05, 0, 0), SALE), (.36, (.9, 0, 0)), (T, m0)], "lids.p": [(0, m0), (.1, (0, -5, 0)), (.5, (0, -5, 0)), (T, m0)]}
    A["release"] = en_barro(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .4 * (1 - f), 3), **cosas(f, 3, .4 * (1 - f))}, 28, rema=.3)

    # --- coletazo: la junta de un lado, y cruza al otro a los 0,7
    T = 1.3
    latigo = [(0, 0.), (.5, -1.), (.58, -1.02), (.86, 1.1), (.98, 1.), (T, 0.)]
    def barre(f):
        t = f * T; w = lambda d: valor([(a, (b, 0, 0), SUAVE) for a, b in latigo], t - d)[0]; k = meseta(t, 0, .4, .95, T)
        r = {"body.r": (0, -.26 * w(0), .1 * w(.03)), "body.p": (-5 * w(0), 2 * k, 0), "f1.r": (0, .12 * w(0), 0), "head.r": (-.1 * k, .3 * w(0), 0), "jaw.r": (.45 * pico(t, .55, .3), 0, 0), **cosas(f, 3, .4 * k)}
        for i, h in enumerate(tras): r[f"{h}.r"] = ((.035 if i > 1 else 0) * k, (.1 + .05 * min(i, 5)) * w(.018 * i), 0)
        return r
    A["tail_sweep"] = en_tierra(T, False, barre, None, 40)

    # --- se hunde hasta los ojos: termina en la pose de lurk
    T = 1.0
    K = {"body.p": [(0, m0), (.2, (0, -6, 0)), (.6, (0, 5, 0)), (T, m0)], "body.r": [(0, m0), (.2, (-.07, 0, 0)), (.55, (.13, 0, .04)), (T, m0)], "f1.r": [(0, (-.08, 0, 0)), (.2, (-.16, 0, 0)), (.55, (.1, 0, 0)), (T, (-.08, 0, 0))], "head.r": [(0, (-.05, 0, 0)), (.2, (-.2, 0, 0)), (.55, (.16, .06, 0)), (T, (-.05, 0, 0))], "jaw.r": [(0, m0), (.2, (.2, 0, 0)), (.4, m0), (T, m0)], "lids.p": [(0, m0), (.5, (0, -5.6, 0)), (.75, (0, -5.6, 0)), (.9, m0), (T, m0)]}
    A["submerge"] = en_barro(T, False, lambda f: {**lee(K, f * T), **ondea(f * T, .3 * (1 - f) + .06, 1.5), **cosas(f, 2, .3 * (1 - f) + .05)}, 30, rema=.2)

    # --- el gas lo saca volando, y queda panza arriba. Las cañas se acuestan para no atravesar el piso
    def volcado(k, t, v):
        """k: cuánto está dado vuelta."""
        r = {"body.p": (0, -5 * k, 0), "body.r": (0, 0, math.pi * k), **{f"{h}.r": (-1.5 * k - p[h][2][0] * k, 0, -p[h][2][2] * k) for h in reeds}, **{f"{h}b.r": (-p[h + "b"][2][0] * k, 0, 0) for h in reeds}}
        for j, h in enumerate(("r_arm", "l_leg", "l_arm", "r_leg")):
            g = 1 if h[0] == "r" else -1; q = TAU * v * t - 1.7 * j; r[f"{h}.r"] = (.45 * s(q) * k, 0, g * (.25 + .3 * c(q)) * k); r[f"{h}2.r"] = (.35 * s(q - .9) * k, 0, g * .25 * s(q) * k)
        return r
    T = 1.2
    def vuela(f):
        t = f * T; k = suave(t / .95) + .05 * pico(t, 1.02, .16); g = s(math.pi * min(1, t / 1.05)); r = volcado(k, t, 2.5); x, y, z = r["body.p"]
        return {**r, "body.p": (x, y - 6 * pico(t, .1, .1), z), "body.r": (-.35 * g, .1 * g, math.pi * k), "f1.r": (-.24 * g, .15 * s(TAU * 1.6 * t) * g, 0), "head.r": (-.4 * g + .1 * f, .3 * s(TAU * 1.6 * t - .6) * g, 0), "jaw.r": (1.0 * meseta(t, 0, .12, .8, T) + .3 * f, 0, 0), "lids.p": (0, -5 * meseta(t, 0, .1, .9, T), 0),
                **cola(lambda i: (.1 * g * s(TAU * 1.2 * t - .5 * i), .16 * g * s(TAU * 1.8 * t - .6 * i), 0)), **{k_: v for k_, v in cosas(f, 5, .3 * (1 - f)).items() if k_.startswith("weed")}}
    A["gas_burst"] = {**ciclo(p, T, 36, vuela), "loop": False}
    def varado(f):
        t = f * 2.5; r = volcado(1, t, 1.2); r["body.r"] = (0, .04 * s(TAU * f), math.pi + .13 * s(TAU * f)); jadeo = max(0, s(TAU * 3 * f))
        return {**r, "body.p": (4 * s(TAU * f), -5 - .8 * jadeo, 0), "f1.r": (.05 * s(TAU * 2 * f), .16 * s(TAU * f - .5), 0), "head.r": (.1 + .1 * s(TAU * 2 * f), .24 * s(TAU * f - 1), 0), "jaw.r": (.3 + .25 * jadeo, 0, 0), "throat.p": (0, 4 * jadeo, 0), "tongue.r": (-.1, .1 * s(TAU * f), 0), **cola(lambda i: (0, (.05 + .02 * i) * s(TAU * f * (2 if i > 3 else 1) - .5 * i), 0))}
    A["beached"] = ciclo(p, 2.5, 50, varado)
    return A


# ================================================================ Meganeura
def meganeura(p, ps):
    abd = [f"b{i}" for i in range(1, 9)]; A = {}
    def alas(abre, barre=0., gira=0., punta=0., atras=None, dif=0.):
        """abre: ángulo para arriba. barre: para atrás. punta: lo que curva cada tramo de afuera. atras: lo mismo que abre, para el par de atrás."""
        r = {}
        for a in ("wing", "hind"):
            for l, v in LADOS: z = (abre if a == "wing" or atras is None else atras) + v * dif; r[f"{l}_{a}.r"] = (gira, v * barre * (1 if a == "wing" else .75), v * z); r[f"{l}_{a}2.r"] = (0, 0, v * punta); r[f"{l}_{a}3.r"] = (0, 0, v * punta * 1.3)
        return r
    def aletea(t, v, amp, medio=.08, barre=0.):
        """Golpes de ala: v por segundo. El par de atrás va un cuarto de vuelta detrás."""
        r = {}
        for a, q in (("wing", 0), ("hind", .27)):
            for l, g in LADOS: f = v * t - q; r[f"{l}_{a}.r"] = (.2 * c(TAU * f) * amp * 2, g * (barre + .08 * c(TAU * f)), g * (amp * s(TAU * f) + medio)); r[f"{l}_{a}2.r"] = (.08 * c(TAU * (f - .1)), 0, g * -.45 * amp * c(TAU * f)); r[f"{l}_{a}3.r"] = (.1 * c(TAU * (f - .18)), 0, g * -.52 * amp * c(TAU * (f - .08)))
        return r
    mezcla = lambda a, b, k: {h: tuple(x * (1 - k) + y * k for x, y in zip(a.get(h, m0), b.get(h, m0))) for h in {*a, *b}}
    arco = lambda a, t=0., v=1., lado=0.: {f"{h}.r": (a + .015 * s(TAU * v * t - .5 * i), lado * s(TAU * v * t - .5 * i), 0) for i, h in enumerate(abd)}
    muerde = lambda a: {f"{l}_jaw.r": (0, g * a, 0) for l, g in LADOS}
    cesta = lambda x, z: (x * .5, z * .3 - 26, 12.)
    def en_aire(dur, loop, fn, pies, n): return firme(p, ps, dur, loop, fn, pies, n)
    # Las patas cuelgan del cuerpo: el pie sube lo mismo que él.
    colgando = lambda alto: lambda f, q, x, z: (x, z, max(0, alto(f)))
    def cambia(a, b, k): return tuple(u * (1 - k) + v * k for u, v in zip(a, b))

    # --- aviso de la pasada: se para en el aire, abre las cuatro alas y arquea el abdomen
    T = 1.6
    def avisa(f):
        t = f * T; k = sube_(t, 0, .5); u = sube_(t, 1.15, T); tiembla = s(TAU * 12 * t) * sube_(t, .5, 1.2)
        r = suma(mezcla(aletea(t, 5, .42), alas(.95 + .06 * tiembla, -.12, -.2, .1, .62 - .06 * tiembla), k), arco(-.13 * k + .05 * u, t, 1), muerde(.6 * k * (.5 + .5 * s(TAU * 4 * t))))
        return suma(r, {"body.p": (0, -8 * k - 6 * u, 10 * u), "body.r": (-.55 * k - .12 * u, 0, .05 * s(TAU * 1.5 * t) * k), "head.r": (.45 * k, 0, 0)})
    A["dive_warn"] = en_aire(T, False, avisa, lambda f, q, x, z: cambia(cesta(x, z), (x * 1.0, z - 14, 16.), sube_(f * T, .1, .7)), 40)

    # --- en picada: alas para atrás, patas para adelante
    def pica(f):
        q = s(TAU * 4 * f); return suma(alas(.2 + .05 * q, .72, .06, .04, .12 - .05 * q), arco(.012, f * .8, 2.5), muerde(.45 + .1 * q), {"body.p": (0, 1.2 * s(TAU * f), 0), "body.r": (.14 + .02 * s(TAU * f), 0, .05 * s(TAU * f)), "head.r": (-.16, 0, 0)})
    A["dive"] = en_aire(.8, True, pica, lambda f, q, x, z: (x * (.62 + .05 * s(TAU * f)), z * .45 - 46, 6.), 32)

    # --- ventarrón: levanta las alas bien alto y las baja de golpe a los 0,8
    T = 1.6; alto_ = lambda f: 24 * meseta(f * T, .1, .6, 1.15, 1.55)
    def sopla(f):
        t = f * T; W = [(0, (-.1, .1, -.06)), (.62, (1.12, -.1, .16)), (.7, (1.16, -.12, .18)), (.84, (-.5, -.42, -.2), ENTRA), (.98, (.55, -.1, .1)), (1.12, (-.35, -.25, -.1)), (1.3, (.25, 0, 0)), (T, (-.1, .1, -.06))]
        a, b, q = valor([(w[0], w[1], w[2] if len(w) > 2 else SUAVE) for w in W], t); a2, *_ = valor([(w[0], w[1], w[2] if len(w) > 2 else SUAVE) for w in W], t - .05); tiembla = .05 * s(TAU * 13 * t) * meseta(t, .3, .6, .68, .74); k = meseta(t, .05, .6, .76, .9); g = pico(t, .86, .2)
        return suma(alas(a + tiembla, b, -.25 * k + .35 * g, q, a2 * .85 - tiembla), arco(-.09 * k + .1 * g, t, 1), muerde(.6 * k), {"body.p": (0, -alto_(f), 9 * k - 10 * g), "body.r": (-.6 * k + .12 * g, 0, 0), "head.r": (.5 * k - .1 * g, 0, 0)})
    A["gust"] = en_aire(T, False, sopla, colgando(alto_), 48)

    # --- posada
    def baja(f, k=1.): return suma(alas(-.1 - .02 * s(TAU * 2 * f), .12, 0, -.06 + .015 * s(TAU * 2 * f - .8)), arco(.045 + .012 * s(TAU * 2 * f), f, 1, .012), {"body.p": (0, 3 + 1.1 * s(TAU * 2 * f), 0), "body.r": (.05, 0, 0), "head.r": (.12, .12 * s(TAU * f), .06 * s(TAU * f))})
    A["rest"] = en_aire(4.0, True, baja, None, 40)
    T = .8; cae = lambda f: 26 * (1 - suave(f * T / .5)) ** 1.0
    def posa(f):
        t = f * T; k = sube_(t, .45, .78); g = pico(t, .55, .12); a = suma(aletea(t, 6, .5, .25, -.1), arco(-.05), {"body.r": (-.42, 0, 0), "head.r": (.35, 0, 0)}); r = mezcla(a, {h: v for h, v in baja(0).items() if h != "body.p"}, k)
        return {**r, "body.p": (0, -cae(f) + 6 * g + 3 * k, 0)}
    A["land"] = en_aire(T, False, posa, colgando(cae), 32)
    T = .6; salta = lambda f: 26 * sube_(f * T, .16, T)
    def arranca(f):
        t = f * T; k = sube_(t, .1, .3); r = mezcla({h: v for h, v in baja(0).items() if h != "body.p"}, suma(aletea(t - .16, 5, .6, .12), arco(0), {"body.r": (-.16 * (1 - sube_(t, .35, T)) + .1, 0, 0)}), k); return {**r, "body.p": (0, 3 + 8 * pico(t, .14, .13) - 3 * k - salta(f) * (1 - .9 * sube_(t, .42, T)), 0)}
    A["takeoff"] = en_aire(T, False, arranca, lambda f, q, x, z: cambia((x, z, salta(f) * (1 - .9 * sube_(f * T, .42, T))), cesta(x, z), sube_(f * T, .3, T)), 30)

    # --- el rayo: tiesa, con todo estirado
    T = 1.0
    def tiesa(f):
        t = f * T; k = min(1, t / .06) * (1 - sube_(t, .78, T)); q = s(TAU * 17 * t) * k
        return suma(alas(.42 * k + .07 * q, -.2 * k, 0, .06 * k, .3 * k - .07 * q), arco(.07 * k + .012 * q, 0, 0), muerde(.8 * k), {"body.p": (.9 * q, -5 * k, 0), "body.r": (-.32 * k, 0, .05 * q), "head.r": (-.3 * k, 0, .08 * q)})
    A["shocked"] = en_aire(T, False, tiesa, lambda f, q, x, z: cambia(cesta(x, z), (x * 1.25, z * 1.2 - 14, 14.), min(1, f * T / .06)), 60)
    def gira(f): return suma(alas(.85 + .1 * s(TAU * 3 * f), .1, .1 * s(TAU * f), .16, .7 - .1 * s(TAU * 3 * f), .12 * s(TAU * f)), arco(-.07, f, 1, .05), {"body.p": (3 * s(TAU * f), 0, 3 * c(TAU * f)), "body.r": (.42 * c(TAU * f), 0, .5 * s(TAU * f)), "head.r": (.2 * s(TAU * f), .2 * c(TAU * f), 0)})
    A["fall"] = en_aire(.6, True, gira, lambda f, q, x, z: (x * (.8 + .15 * s(TAU * f + z)), z - 10, 10.), 24)

    # --- en el piso, las alas temblando
    def grogui(f):
        q = s(TAU * 16 * f) * (.4 + .6 * max(0, s(TAU * 2 * f))); return suma(alas(-.06 + .05 * q, .2, 0, -.05, -.1 - .05 * q, .05 * s(TAU * f)), arco(-.012, f, 1, .03), muerde(.15 + .15 * s(TAU * 2 * f)), {"body.p": (1.5 * s(TAU * f), 15 + .8 * s(TAU * 2 * f), 0), "body.r": (.06, 0, .07 * s(TAU * f)), "head.r": (.25 + .06 * s(TAU * 2 * f), .3 * s(TAU * f - .5), .22 * s(TAU * f - .2))})
    A["stunned"] = en_aire(2.0, True, grogui, lambda f, q, x, z: (x * 1.2, z * 1.15 - 2, 0), 64)

    # --- atrapa con la canasta (0,35), lo lleva y corcovea
    abrazo = lambda x, z: (x * .36, z * .34 - 20, 2.)
    T = .7
    def atrapa(f):
        t = f * T; k = meseta(t, 0, .2, .32, .5); g = pico(t, .4, .14); return suma(aletea(t, 5, .5, .1 + .35 * k, .25 * (1 - sube_(t, 0, .3))), arco(-.07 * k, t, 1), muerde(.7 * k), {"body.p": (0, -5 * k + 6 * g, 0), "body.r": (-.42 * k + .1, 0, 0), "head.r": (.3 * k + .15 * g, 0, 0)})
    A["snatch"] = en_aire(T, False, atrapa, lambda f, q, x, z: cambia(cambia((x * .62, z * .45 - 46, 6.), (x * 1.05, z * .8 - 34, 4.), sube_(f * T, 0, .2)), abrazo(x, z), suave((f * T - .24) / .11) if f * T > .24 else 0), 42)
    A["carry"] = en_aire(.4, True, lambda f: suma(aletea(f * .4, 2.5, .58, .1), arco(-.02, f, 1), {"body.p": (0, 2.6 * s(TAU * f + .5), 0), "body.r": (.02 + .03 * s(TAU * f), 0, 0), "head.r": (.2, 0, 0)}), lambda f, q, x, z: abrazo(x, z), 20)
    T = 1.1
    def amaga(f):
        t = f * T; k = sube_(t, 0, .6); q = s(TAU * 11 * t) * k
        return suma(mezcla(aletea(t, 2.5, .5), alas(.62 + .05 * q, .28, 0, .08, .45 - .05 * q), k), arco(.17 * k + .01 * q, t, 1), muerde(.6 * k), {"body.p": (.6 * q, 9 * k, 0), "body.r": (.34 * k, 0, .04 * q), "head.r": (.3 * k, .1 * q, 0)})
    A["buck_warn"] = en_aire(T, False, amaga, lambda f, q, x, z: cesta(x, z), 36)
    def corcovea(f):
        t = f * 1.2; a = s(TAU * 2 * f); return suma(aletea(t, 5, .55, .15), {f"{h}.r": (.13 * s(TAU * 2 * f - .35 * i - .6), .05 * s(TAU * f - .3 * i), 0) for i, h in enumerate(abd)}, muerde(.5 * max(0, a)), {"body.p": (6 * s(TAU * f), -11 * c(TAU * 2 * f), 0), "body.r": (-.5 * a, .12 * s(TAU * f), .38 * s(TAU * f)), "head.r": (.3 * a, 0, .15 * s(TAU * f - 1))})
    A["buck"] = en_aire(1.2, True, corcovea, lambda f, q, x, z: cesta(x, z), 60)
    return A
