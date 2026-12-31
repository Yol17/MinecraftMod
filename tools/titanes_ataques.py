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
    JOROBA = {"f1": .06, "f2": .09, "f3": .07, "f4": .0, "f5": -.03, "b1": -.07, "b2": -.09, "b3": -.05, "b4": .02, "b5": .13, "b6": .3, "b7": .36, "b8": .34}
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
    # --- salta afuera del piso, muerde el aire y se mete de cabeza, como un delfín. El juego la sube y la baja 5 bloques
    T = 1.1
    def asalta(f):
        t = f * T; k = sube_(t, -.12, .26) * (1 - sube_(t, .5, .78)); u = sube_(t, .5, .92); r = {"body.p": (0, -10 * k, -10 * k + 8 * u), "body.r": (-.42 * k + .5 * u, 0, .1 * s(TAU * 1.6 * t) * k), **cara(t, 1.15 * k * (1 - pico(t, .47, .1)) + .1, -.8, 5)}
        for n, a in ALZA.items(): r[f"{n}.r"] = (a * 1.05 * k + ({"f1": .16, "f2": .2, "f3": .2, "f4": .16, "f5": .1}.get(n, .1)) * u, .1 * k * s(TAU * 2 * t - idx.get(n, -1) * .35), 0)
        for i in range(1, 9): r[f"b{i}.r"] = ((-.1 if i < 3 else -.16) * k + (.02 - .1 * pico(t, .8 + .02 * i, .3)) * u, .07 * s(TAU * 2.2 * t - .6 * i), 0)
        return {**r, **pala(lambda q, i, g: (.45 * s(TAU * (4 * t - .16 * i)), .35 * k + .3 + .2 * c(TAU * (4 * t - .16 * i)), .1))}
    A["breach"] = B_.mover(p, {}, T, False, asalta, None, 36)

    # --- aviso de la sacudida: se arquea como un gato, con las dos puntas para el mismo lado, y le tiembla todo
    T = .6; LOMA = {"f5": -.42, "f4": -.3, "f3": .06, "f2": .28, "f1": .24, "b1": -.22, "b2": -.26, "b3": -.14, "b4": .06, "b5": .2, "b6": .28, "b7": .3, "b8": .28}
    alto_de = {"f1": 24, "f2": 14, "f3": 5, "body": 27, "b1": 25, "b2": 16, "b3": 7}
    def curva_(n, w): return (1 if n[0] == "f" else -1) * w
    def eriza(k, t, w, vibra=1.):
        """k: cuánto se arquea. w: para qué lado junta las puntas."""
        q = s(TAU * 15 * t) * vibra; r = {"body.p": (1.2 * q, -27 * k, 0), "head.r": (-.34 * k + .05 * q, 1.5 * w * k, .06 * q), **cara(t, 1.1 * k + .12 * q, -1.0 * k, 7)}
        for n, a in LOMA.items(): r[f"{n}.r"] = (a * k + .02 * q * (-1) ** idx[n], curva_(n, w * k) + .025 * q, 0)
        def garra(q_, i, g): h = alto_de.get(tramo(q_), 0) / 27 * k; return (.12 * s(TAU * (6 * t - .2 * i)) * vibra, -.34 * h + (.2 * k if tramo(q_) in ("f5", "b7", "b8") else 0), -.3 * h)
        return {**r, **pala(garra)}
    A["hiss"] = B_.mover(p, {}, T, False, lambda f: eriza(suave(f * T / .3), f * T, .24, sube_(f * T, .1, .3)), None, 30)
    # --- y el latigazo: arranca pegando, cruza para el otro lado y vuelve
    LAT = [(0, .24), (.13, -.27), (.31, .2), (.46, -.06), (T, 0.)]
    def latiguea(f):
        t = f * T; w = lambda d: valor([(a, (b, 0, 0), SUAVE) for a, b in LAT], max(0, t - d))[0]; k = 1 - sube_(t, 0, .22); g = 1 - sube_(t, .34, T); r = eriza(k, t, .24, k); r["body.p"] = (-60 * w(0) * g, -27 * k - 9 * pico(t, .2, .1), 0); r["body.r"] = (0, .5 * w(.02), .9 * w(.03)); r["head.r"] = (-.2 * g, 1.6 * w(.05), .8 * w(.04)); r |= cara(t, 1.0 * g + .08, -.8 * g, 6)
        for n, a in LOMA.items(): far = abs(idx[n] - 5); r[f"{n}.r"] = (a * k, curva_(n, w(.012 * far)) * (1 + .05 * far), 0)
        return {**r, **pala(lambda q, i, g_: (.4 * s(TAU * (5 * t - .2 * i)) * g, .3 * abs(s(TAU * (2.5 * t - .1 * i))) * g, -.05 * g))}
    A["thrash"] = B_.mover(p, {}, T, False, latiguea, None, 36)

    # --- el incendio: se para sobre la mitad de atrás, derecha como una torre. Las grietas se le encienden de abajo hacia arriba en el juego
    TORRE = {"f1": -.36, "f2": -.4, "f3": -.36, "f4": -.24, "f5": -.06, "head": .34}
    def torre(k, t, v, brazos, meneo):
        r = {"body.r": (-.2 * k, 0, 0), "body.p": (0, -6 * k, 4 * k), "b1.r": (.12 * k, 0, 0), "b2.r": (.08 * k, 0, 0), **cara(t, .95 * k * brazos, -1.0 * k, 3)}
        for j, (n, a) in enumerate(TORRE.items()): r[f"{n}.r"] = (a * k + .02 * meneo * s(TAU * v * t - .5 * j), .05 * meneo * s(TAU * v / 2 * t - .4 * j), 0)
        return {**r, **pala(lambda q, i, g: None if atras(q) else (.1 * s(TAU * (v * t - .1 * i)) * k, (.2 + .45 * brazos + .08 * s(TAU * (v * t - .12 * i))) * k, (.5 - .55 * brazos) * k))}
    T = 3.2
    A["kindle"] = mover_atras(T, False, lambda f: torre(suave(f * T / 1.0) * (1 + .05 * pico(f * T, 1.0, .25)), f * T, 1 + 2 * f, .15 + .85 * sube_(f * T, .8, 3.0), .3 + 1.2 * f), 64)
    def arde(f):
        r = torre(1, f * 1.5, 2 / 1.5 * 2, 1, 1.5); q = s(TAU * 9 * f); r["body.p"] = (.9 * q, -6 - 1.5 * abs(s(TAU * 2 * f)), 4); r["head.r"] = (.1 + .08 * s(TAU * 2 * f), .25 * s(TAU * f), .05 * q); return r
    A["blaze"] = mover_atras(1.5, True, arde, 45)

    # --- trabada en el pozo: del medio para atrás está abajo de la turba, y solo asoma la punta de la cola
    def trabada(f):
        t = f * 3.0; tira = max(0, s(TAU * 2 * f)) ** 2; r = {"body.p": (3 * s(TAU * f), -12 - 7 * tira, 0), "body.r": (-.12 - .06 * tira, .05 * s(TAU * f), .06 * s(TAU * f - .4)), **cara(t, .5 + .4 * s(TAU * 4 * f), .35, 1, .3)}
        for j, (n, a) in enumerate(ALZA.items()): r[f"{n}.r"] = (a * (.95 + .12 * tira) + .03 * s(TAU * 4 * f - .5 * j), .1 * s(TAU * f - .35 * j), 0)
        r["head.r"] = (.25 - .3 * tira, .3 * s(TAU * f - 1.6), .2 * s(TAU * 2 * f - 1))
        for i, a in enumerate((-.02, -.02, .0, .14, .3, .34, .26, .16)): r[f"b{i + 1}.r"] = (a + .03 * tira, (.16 if i > 3 else .02) * s(TAU * 2 * f - .5 * i), 0)
        # Patalea en el aire: las de adelante, a contratiempo de un lado y del otro.
        return {**r, **pala(lambda q, i, g: (.6 * s(TAU * (4 * f - .17 * i) + (math.pi if g < 0 else 0)), .5 + .38 * c(TAU * (4 * f - .17 * i) + (math.pi if g < 0 else 0)), .1 + .3 * s(TAU * (4 * f - .17 * i))))}
    A["snared"] = B_.mover(p, {}, 3.0, True, trabada, None, 72)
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

    # ---------------- los ataques nuevos (0.50)
    def patas_(fn):
        """fn(hueso, signo, j) -> (adelante o atrás, para afuera, codo): patas que no pisan."""
        r = {}
        for j, h in enumerate(("r_arm", "l_leg", "l_arm", "r_leg")): a, b, d = fn(h, 1 if h[0] == "r" else -1, j); g = 1 if h[0] == "r" else -1; r[f"{h}.r"] = (a, 0, g * b); r[f"{h}2.r"] = (d, 0, -g * .3 * b)
        return r
    def infla(k, cuello=None):
        """El buche y los cachetes: k de 0 a 1."""
        return {"buche.p": (0, 8 * (k if cuello is None else cuello), 0), "r_cheek.p": (-13 * k, 0, 0), "l_cheek.p": (13 * k, 0, 0)}
    luego = lambda *v: {f"b{i + 1}.r": e for i, e in enumerate(v)}

    # --- aviso del salto: se junta como un resorte. El lomo arqueado bien alto, la cola en zigzag y la cabeza metida para atrás
    T = .9
    def resorte(f):
        t = f * T; k = suave(t / .4); u = sube_(t, .6, T); q = s(TAU * 13 * t) * sube_(t, .4, .7); z = [0, -.34, .5, -.62, .7, -.7, .5, -.3]
        r = {"body.p": (.7 * q, -17 * k + 3 * u, (28 + 8 * u) * k), "body.r": (.46 * k, 0, .02 * q), "f1.r": (-.4 * k, 0, 0), "head.r": (-.5 * k, 0, .03 * q), "jaw.r": (.05 * k, 0, 0)}
        for i, (x, y) in enumerate(zip((-.26, -.6, -.4, .22, .22, .12, .1, .08), z)): r[f"b{i + 1}.r"] = (x * k, y * k * (1 + .1 * u) + .02 * q, 0); r[f"b{i + 1}.p"] = (0, 0, -4 * k)
        return {**r, **patas_(lambda h, g, j: (-.5 * k if h.endswith("arm") else .55 * k, .35 * k, .3 * k)), **cosas(f, 9, .12 * k)}
    A["coil"] = en_barro(T, False, resorte, 36)

    # --- por el aire, con las patas abiertas: cae de pecho justo al final
    T = .85
    def planea(f):
        t = f * T; k = sube_(t, 0, .16); cae = sube_(t, .5, T); g = 1 - suave(t / .22)
        r = {"body.p": (0, 4 * cae, 14 * g), "body.r": (-.5 * k * (1 - cae) + .2 * cae, 0, .06 * s(TAU * 1.2 * t)), "f1.r": (-.2 * k + .02 * cae, 0, 0), "head.r": (-.3 * k + .1 * cae, 0, 0), "jaw.r": (.95 * k * (1 - .35 * cae), 0, 0), "tongue.r": (-.15 * k, .1 * s(TAU * 2 * t), 0)}
        for i in range(8): r[f"b{i + 1}.r"] = ((.1 if i < 3 else .03) * k * (1 - cae) + (-.03 if i < 3 else .1) * cae, .11 * s(TAU * 1.5 * t - .6 * i) * (i > 1), 0)
        return {**r, **patas_(lambda h, g_, j: ((-.75 if h.endswith("arm") else .8) * k + .12 * s(TAU * 3 * t - j), 1.15 * k, -.35 * k)), **cosas(f, 3, .45)}
    A["leap"] = en_barro(T, False, planea, 34)

    # --- en lo seco: panza al piso, y las cuatro patas patinando sin avanzar
    def patina(f):
        w = s(TAU * f); r = {"body.p": (4 * w, 9.5 - .8 * abs(s(TAU * 2 * f)), 2 * s(TAU * 2 * f)), "body.r": (0, .1 * w, .09 * s(TAU * f - .8)), "f1.r": (-.08, .14 * s(TAU * f - .5), 0), "head.r": (-.16 + .12 * s(TAU * 2 * f), .22 * s(TAU * f - 1), .08 * w), "jaw.r": (.34 + .28 * max(0, s(TAU * 2 * f)), 0, 0), "throat.p": (0, 3 * max(0, s(TAU * 2 * f - 1)), 0)}
        for i in range(8): r[f"b{i + 1}.r"] = ((.03 if i > 2 else 0), (.05 + .035 * i) * s(TAU * f - .7 * i - .6), 0)
        return {**r, **patas_(lambda h, g, j: (.95 * s(TAU * 2 * f - 1.6 * j), .95 + .3 * c(TAU * 2 * f - 1.6 * j), .5 * s(TAU * 2 * f - 1.6 * j - 1))), **cosas(f, 2, .22)}
    A["stranded"] = ciclo(p, 1.2, 36, patina)

    # --- la ola: se para sobre las patas de atrás, infla el cuello y se tira de panza. Pega a los 1,2
    T = 1.2
    def para(f):
        t = f * T; k = suave(t / .55) * (1 - sube_(t, 1.0, T) ** 2); u = sube_(t, 1.03, T); hincha = sube_(t, .3, .95) * (1 - u); q = s(TAU * 12 * t) * sube_(t, .6, .9) * (1 - u)
        r = {"body.p": (.6 * q, -38 * k + 8 * u, 16 * k), "body.r": (-.95 * k + .05 * u, 0, .02 * q), "f1.r": (-.2 * k, 0, 0), "head.r": (.35 * k - .12 * u, 0, .02 * q), "jaw.r": (.04 + .5 * u, 0, 0), "throat.p": (0, 4 * hincha, 0), **infla(.55 * hincha, 1.5 * hincha),
             **luego((.22 * k, 0, 0), (.3 * k, 0, 0), (.28 * k, 0, 0), (.13 * k, .1 * k, 0), (.02, .16 * k, 0), (.05 * u, .2 * k, 0), (.08 * u, .22 * k, 0), (.1 * u, .2 * k, 0))}
        return {**r, **patas_(lambda h, g, j: ((-.55 * k + .1 * s(TAU * 3 * t + j) * k - .5 * u, .75 * k + 1.1 * u, -.5 * k) if h.endswith("arm") else (.85 * k, .35 * k + .8 * u, -.35 * k))), **cosas(f, 6, .2)}
    A["heave"] = en_barro(T, False, para, 48)

    # --- aviso de la escupida: la cabeza bien para atrás, los cachetes como dos globos y la boca cerrada
    T = .8
    carga = {"body.p": (0, -8, 14), "body.r": (-.2, 0, 0), "f1.r": (-.42, 0, 0), "head.r": (-.5, 0, 0), "b1.r": (.12, 0, 0), "b2.r": (.08, 0, 0)}
    def junta(f):
        t = f * T; k = suave(t / .26); g = sube_(t, .08, .48); q = s(TAU * 12 * t) * sube_(t, .5, .7); glu = max(0, s(TAU * 3.5 * t)) * .12
        r = {h: tuple(e * k for e in v) for h, v in carga.items()}; r["head.r"] = (-.5 * k, .03 * q, .03 * q)
        return {**r, **infla(min(1.1, g * (1 + glu))), "throat.p": (0, 6 * g, 0), "jaw.r": (0, 0, 0), "lids.p": (0, -2.5 * g, 0), **ondea(t, .2, 1.2), **cosas(f, 5, .12)}
    A["spit_warn"] = en_barro(T, False, junta, 32)
    # --- escupe: latigazo para adelante, y vuelve a la misma pose. Se repite cada 0,35, que es cuando sale otra
    T = .35
    def escupe(f):
        t = f * T; k = 1 - suave(t / .05) if t < .05 else sube_(t, .13, .33); b = pico(t, .06, .1); r = {h: tuple(e * k for e in v) for h, v in carga.items()}
        r["body.p"] = (0, -8 * k, 14 * k - 9 * (1 - k)); r["head.r"] = (-.5 * k + .12 * (1 - k), 0, 0); r["f1.r"] = (-.42 * k + .06 * (1 - k), 0, 0)
        return {**r, **infla(1.0 * k), "throat.p": (0, 6 * k, 0), "jaw.r": (.8 * b, 0, 0), "tongue.r": (-.2 * b, 0, 0), "lids.p": (0, -2.5, 0), **ondea(.8, .2, 1.2), **cosas(1, 5, .12)}
    A["spit"] = en_barro(T, True, escupe, 21)

    # --- aviso del coletazo: de espaldas, la cola sube como un mástil y se dobla para un costado
    T = .8
    def mastil(f):
        t = f * T; k = suave(t / .32); u = sube_(t, .25, .62); q = s(TAU * 11 * t) * sube_(t, .45, .65)
        r = {"body.p": (0, 3 * k, -4 * k), "body.r": (.04 * k, .1 * u, 0), "f1.r": (0, -.1 * u, 0), "head.r": (.05 * k, -.25 * u, 0)}
        for i, x in enumerate((.02, .12, .3, .36, .36, .24, .05, 0)): r[f"b{i + 1}.r"] = (x * k, .02 * q * (i > 2), 0)
        # Doblada, la punta mira al costado del que va a venir el golpe.
        for i, y in ((5, -.3), (6, -.85), (7, -.75)): a, b_, d = r[f"b{i + 1}.r"]; r[f"b{i + 1}.r"] = (a, y * u + .03 * q, 0)
        return {**r, **cosas(f, 4, .15)}
    A["tail_warn"] = en_barro(T, False, mastil, 32)

    # --- respira: el cuerpo queda abajo, y la cabeza sale derecha para arriba con la boca abierta al cielo
    T = 1.8
    def respira(f):
        t = f * T; k = suave(t / .3); a = sube_(t, .12, .42); q = (.5 - .5 * c(TAU * 2.5 * max(0, t - .3))) * sube_(t, .3, .5)
        r = {"body.p": (0, 17 * k - 3 * q, -26 * k), "body.r": (-.72 * k, 0, .03 * s(TAU * .9 * t) * k), "f1.r": (-.55 * k - .05 * q, 0, 0), "head.r": (-.5 * k + .07 * q, .08 * s(TAU * .9 * t) * k, 0), "jaw.r": (1.6 * a + .12 * q, 0, 0), "tongue.r": (.1 + .22 * q, 0, 0), "throat.p": (0, 7 * q, 0), "buche.p": (0, 12 * q, 0), "r_cheek.p": (-4 * q, 0, 0), "l_cheek.p": (4 * q, 0, 0),
             **luego((.3 * k, 0, 0), (.28 * k, 0, 0), (.1 * k, 0, 0), *((0, .06 * s(TAU * 1.1 * t - .6 * i), 0) for i in range(5)))}
        return {**r, **cosas(f, 4, .1)}
    A["breathe"] = en_barro(T, False, respira, 54)

    # --- devuelve el frasco: un coletazo cortito por arriba, a los 0,25
    T = .7; PALA = [(0, 0.), (.13, -.8), (.25, .55), (.33, .85), (.5, .2), (T, 0.)]
    def devuelve(f):
        t = f * T; w = lambda d: valor([(a, (b, 0, 0), SUAVE) for a, b in PALA], t - d)[0]; k = meseta(t, 0, .12, .38, T)
        r = {"body.r": (.1 * k, -.12 * w(0), .16 * w(0)), "body.p": (0, 2 * k, -4 * k), "f1.r": (-.05 * k, .1 * w(0), 0), "head.r": (-.12 * k, .22 * w(0), 0)}
        for i in range(8): r[f"b{i + 1}.r"] = ((.02, .1, .2, .24, .22, .16, .1, .06)[i] * k, (.03 + .045 * i) * w(.008 * i) * (1.35 if i > 2 else 1), 0)
        return {**r, **cosas(f, 2, .25 * k)}
    A["swat"] = en_barro(T, False, devuelve, 28)

    # --- el remolino: cerrado como una medialuna, para el lado al que gira
    def medialuna(f):
        r = {"body.p": (0, 1.5 * s(TAU * f), 0), "body.r": (0, 0, .22 + .05 * s(TAU * f)), "f1.r": (-.04, .24, 0), "head.r": (-.06, .3 + .05 * s(TAU * f), .08), "jaw.r": (.16 + .06 * s(TAU * 2 * f), 0, 0)}
        for i in range(8): r[f"b{i + 1}.r"] = (0, -.25 + (.05 + .012 * i) * s(TAU * 2 * f - .75 * i), 0)
        return {**r, **cosas(f, 2, .3)}
    A["whirl"] = en_barro(1.0, True, medialuna, 32, rema=.3)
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

    # ---------------- los ataques nuevos (0.50)
    # --- aviso de la descarga, posada: parada en puntas de pie, las cuatro alas juntas para arriba como una mariposa, y todo erizado
    T = 1.0; parada = lambda f: 10 * suave(f * T / .28)
    def eriza(k, t, q):
        r = suma(alas(1.42 * k + .05 * q, -.05 * k, -.5 * k, .02 * k + .03 * q, 1.36 * k - .05 * q, .02 * q), {f"{h}.r": (((.16 if i % 2 else -.1) + .01 * i) * k + .02 * q * (-1) ** i, 0, 0) for i, h in enumerate(abd)}, muerde(.75 * k))
        return suma(r, {"body.r": (.1 * k, 0, .03 * q), "head.r": (.35 * k, 0, .05 * q)})
    def carga(f): t = f * T; k = suave(t / .28); return {**eriza(k, t, s(TAU * (6 * t + 7 * t * t)) * (.4 + .9 * f)), "body.p": (.8 * s(TAU * 17 * t) * f, -parada(f), 0)}
    A["charge_up"] = en_aire(T, False, carga, lambda f, q, x, z: (x * .9, z * .92, 0), 50)
    # --- y suelta todo de golpe: las alas en cruz, las patas estiradas
    T = .5
    def suelta(f):
        t = f * T; k = 1 - suave(t / .07); g = (1 - k) * (1 - sube_(t, .28, T)); q = s(TAU * 16 * t) * g; r = suma(eriza(k, t, q), alas(-.16 * g + .06 * q, -.22 * g, .1 * g, -.05 * g, .1 * g - .06 * q), arco(.1 * g, 0, 0), muerde(.8 * g))
        r["body.p"] = (.8 * q, -10 * k - 15 * g, 0); r["body.r"] = (.1 * k - .16 * g, 0, .04 * q); r["head.r"] = (.35 * k - .3 * g, 0, 0); return r
    A["discharge"] = en_aire(T, False, suelta, lambda f, q, x, z: (x * (1 + .16 * sube_(f * T, 0, .07) * (1 - sube_(f * T, .28, T))), z, 0), 30)

    def rueda_(anim, fn):
        """Suma un giro de costado al cuerpo ya con las patas puestas: así giran con él."""
        q = anim["huesos"]["body"]["r"]; anim["huesos"]["body"]["r"] = [(t, (v[0], v[1], v[2] + fn(t)), e) for t, v, e in q]; return anim
    # --- volantazo: se vuelca de costado, clava las alas y dobla en el lugar a los 0,5, siempre a la derecha
    T = 1.2
    def vuelca(f):
        t = f * T; k = sube_(t, .12, .45) * (1 - sube_(t, .72, T)); g = pico(t, .52, .22); a = mezcla(aletea(t, 5, .5, .1), alas(.62, -.3, -.35, .1, .5), min(1, 1.2 * k))
        return suma(a, {f"{h}.r": (-.03 * k, -.13 * meseta(t, .3, .55, .75, 1.1) + .1 * pico(t, .25, .2), 0) for h in abd}, muerde(.5 * g), {"body.p": (0, -4 * g, 6 * g), "body.r": (-.3 * g, .35 * g, 0), "head.r": (.1 * k, .4 * k, -.5 * k)})
    A["swerve"] = rueda_(en_aire(T, False, vuelca, lambda f, q, x, z: cesta(x, z), 42), lambda t: -1.35 * sube_(t, .12, .45) * (1 - sube_(t, .72, 1.2)))

    # --- los rayos que persiguen: vuela con el abdomen doblado para abajo, como un aguijón que apunta
    def apunta(f): return suma(aletea(f * .4, 5, .5, .16), {f"{h}.r": ((-.1, -.2, -.28, -.3, -.26, -.18, -.1, -.05)[i] + .015 * s(TAU * f - .5 * i), .03 * s(TAU * f - .5 * i), 0) for i, h in enumerate(abd)}, {"body.p": (0, 1.6 * s(TAU * f), 0), "body.r": (-.1, 0, 0), "head.r": (.38, 0, 0), **muerde(.2)})
    A["chase"] = en_aire(.4, True, apunta, lambda f, q, x, z: cesta(x, z), 20)

    # --- junta la tormenta: quieta arriba de todo, las cuatro alas en cruz y el abdomen parado para arriba
    ALTO = (.18, .26, .3, .28, .22, .14, .06, .02)
    def convoca(k, t, q):
        r = {f"{l}_{a}.r": ((.0 if a == "wing" else .0), v * ((-.62 if a == "wing" else .5) * k), v * ((.24 if a == "wing" else .1) * k + .05 * q)) for a in ("wing", "hind") for l, v in LADOS} | {f"{l}_{a}{n}.r": (0, 0, v * (.05 * k + .03 * q)) for a in ("wing", "hind") for n in (2, 3) for l, v in LADOS}
        return suma(r, {f"{h}.r": (e * k + .012 * q, .02 * q, 0) for h, e in zip(abd, ALTO)}, muerde(.7 * k), {"body.r": (.3 * k, 0, .03 * q), "head.r": (-.55 * k, 0, 0)})
    colgadas = lambda k: lambda f, q, x, z: cambia(cesta(x, z), (x * .95, z * .9, 16.), k(f))
    T = 4.2
    def llama(f):
        t = f * T; k = suave(t / .9); q = s(TAU * 9 * t) * sube_(t, 1.0, T); r = suma(mezcla(aletea(t, 5, .45), {}, k), convoca(k, t, q)); r["body.p"] = (.8 * q, 4 * s(TAU * .8 * t) * k, 0); return r
    A["summon"] = en_aire(T, False, llama, colgadas(lambda f: suave(f * T / .9)), 105)
    # --- la tempestad: lo mismo, con un sacudón por cada rayo, al principio de cada vuelta
    def truena(f):
        g = max(0, 1 - f / .4) ** 2 * min(1, f / .04); q = s(TAU * 12 * f) * (.35 + 1.6 * g); r = convoca(1, f, q); r = suma(r, alas(.3 * g, 0, 0, .1 * g, .25 * g), {f"{h}.r": (-.09 * g, 0, 0) for h in abd}); x, y, z = r["body.r"]; r["body.r"] = (x - .25 * g, 0, z); r["body.p"] = (.8 * q, 9 * g, 0); return r
    A["tempest"] = en_aire(1.0, True, truena, colgadas(lambda f: 1), 48)

    # --- el segundo corcoveo: una vuelta entera de costado
    T = 1.0
    def tonel(f):
        t = f * T; k = meseta(t, 0, .2, .75, T); return suma(mezcla(aletea(t, 5, .5, .1), alas(.5, .15, 0, .12, .38), k), {f"{h}.r": (.05 * k, .11 * k * s(TAU * 1.2 * t - .5 * i), 0) for i, h in enumerate(abd)}, muerde(.7 * k), {"body.p": (0, -8 * pico(t, .1, .15), 0), "body.r": (-.12 * k, 0, 0), "head.r": (.1 * k, 0, .25 * k)})
    A["buck_roll"] = rueda_(en_aire(T, False, tonel, lambda f, q, x, z: cesta(x, z), 50), lambda t: TAU * suave((t - .1) / .75))
    # Terminada la vuelta, el ángulo vuelve a cero de un salto: si no, al pasar a la que sigue giraría toda para atrás.
    q = A["buck_roll"]["huesos"]["body"]["r"]; i = next(i for i, k in enumerate(q) if k[0] >= .86); t_, v, e = q[i]
    A["buck_roll"]["huesos"]["body"]["r"] = q[:i + 1] + [(k + (.0004 if j == 0 else 0), (w[0], w[1], w[2] - TAU), z) for j, (k, w, z) in enumerate(q[i:])]
    return A
