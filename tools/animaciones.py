"""Animaciones de las criaturas que usan GeckoLib, y exportación a los archivos que abre Blockbench.

Los ángulos van en radianes y las posiciones en píxeles, con los ejes de generar_criaturas.py:
"y" crece hacia abajo, la cabeza mira a -z. En x, positivo baja la cabeza y sube la cola.
"""
import json, math

SUAVE, ENTRA, SALE, REBOTE, RECTO = "easeInOutSine", "easeInQuad", "easeOutCubic", "easeOutBack", "linear"
CURVAS = {SUAVE: lambda k: (1 - math.cos(math.pi * k)) / 2, ENTRA: lambda k: k * k, SALE: lambda k: 1 - (1 - k) ** 3,
          REBOTE: lambda k: 1 + 2.70158 * (k - 1) ** 3 + 1.70158 * (k - 1) ** 2, RECTO: lambda k: k}
TAU = math.tau
MUESTRAS = 16  # por ciclo en las marchas, y por segundo en las patas apoyadas


def valor(claves, t):
    """Valor de una pista [(tiempo, (x, y, z), curva)] en el instante t."""
    if t <= claves[0][0]: return claves[0][1]
    for (t0, a, _), (t1, b, curva) in zip(claves, claves[1:]):
        if t <= t1:
            k = CURVAS[curva]((t - t0) / (t1 - t0)) if t1 > t0 else 1
            return tuple(p + (q - p) * k for p, q in zip(a, b))
    return claves[-1][1]


def pose(anim, t):
    """{hueso: (giro, corrimiento)} en el instante t."""
    if anim["loop"]: t %= anim["dur"]
    return {h: tuple(valor(p[c], t) if c in p else (0, 0, 0) for c in ("r", "p")) for h, p in anim["huesos"].items()}


def giro(a, v):
    c, s = math.cos(a), math.sin(a)
    return c * v[0] - s * v[1], s * v[0] + c * v[1]


class Pata:
    """Pata de terópodo: muslo, canilla, metatarso y pie, en el plano (y, z)."""
    def __init__(self, partes, lado="right"):
        p = [partes[f"{lado}_{n}"] for n in ("thigh", "shin", "ankle", "foot")]
        cadera = partes[p[0][0]][1] if p[0][0] != "root" else (0, 0, 0)
        self.cadera = (cadera[1] + p[0][1][1], cadera[2] + p[0][1][2])
        self.seg = [q[1][1:] for q in p[1:]]; self.reposo = [q[2] for q in p]
        self.planta = 24 - max(c[1] + c[4] for c in p[3][3])      # altura del pivote del pie apoyado
        self.punta = min(c[2] for c in p[3][3]) + 1.5             # punta del pie, hacia adelante
        # Lugar del pie en reposo.
        a, y, z = 0, *self.cadera
        for s, r in zip(self.seg, self.reposo): a += r; d = giro(a, s); y += d[0]; z += d[1]
        self.z0 = z

    def resolver(self, y, z, metatarso, pie, hy=0.0, hz=0.0):
        """Ángulos (como diferencia con el reposo) para dejar el pie en (y, z), con la cadera corrida (hy, hz)."""
        d = giro(metatarso, self.seg[2]); ty, tz = y - d[0] - self.cadera[0] - hy, z - d[1] - self.cadera[1] - hz
        a, b = self.seg[:2]; L1, L2 = math.hypot(*a), math.hypot(*b)
        D = min(math.hypot(ty, tz), (L1 + L2) * .998)
        dire = math.atan2(tz, ty); A = math.acos(max(-1, min(1, (L1 * L1 + D * D - L2 * L2) / (2 * L1 * D))))
        # La rodilla va hacia adelante: el muslo queda por delante de la recta cadera-tobillo.
        m1 = dire - A; k = (math.cos(m1) * L1, math.sin(m1) * L1)
        m2 = math.atan2(math.sin(dire) * D - k[1], math.cos(dire) * D - k[0])
        g1, g2 = m1 - math.atan2(a[1], a[0]), m2 - math.atan2(b[1], b[0])
        tot = (g1, g2 - g1, metatarso - g2, pie - metatarso)
        return [t - r for t, r in zip(tot, self.reposo)]

    def apoyado(self, z, cabeceo=0.0):
        """Pivote del pie con la punta quieta en el suelo y el talón levantado."""
        d = giro(cabeceo, (24 - self.planta, self.punta))
        return 24 - d[0], z + self.punta - d[1]


def mezcla(puntos, x):
    """Curva suave que pasa por los puntos (x, y)."""
    for (x0, a), (x1, b) in zip(puntos, puntos[1:]):
        if x <= x1: return a + (b - a) * CURVAS[SUAVE]((x - x0) / (x1 - x0))
    return puntos[-1][1]


def marcha(pata, dur, paso, apoyo, alza, agache, rebote, adelanto=0.0, talon=.75, extra=None):
    """Ciclo de caminata o carrera. "paso": lo que retrocede el pie apoyado; "apoyo": fracción del ciclo en el suelo."""
    def pie(f):
        f %= 1
        if f < apoyo:
            k = f / apoyo; z = pata.z0 - adelanto - paso / 2 + paso * k
            cab = mezcla(((0, -.12), (.12, 0), (.55, 0), (1, talon)), k)
            return (*(pata.apoyado(z, cab) if cab > 0 else (pata.planta, z)), mezcla(((0, -.42), (.5, -.1), (1, .42)), k), cab)
        k = (f - apoyo) / (1 - apoyo); y0, z0 = pata.apoyado(pata.z0 - adelanto + paso / 2, talon)
        z1 = pata.z0 - adelanto - paso / 2; e = CURVAS[SUAVE](k)
        y = y0 + (pata.planta - y0) * e - alza * math.sin(math.pi * k) ** 1.2
        return y, z0 + (z1 - z0) * e, mezcla(((0, .42), (.35, .75), (1, -.42)), k), mezcla(((0, talon), (.35, talon + .35), (.8, -.1), (1, -.12)), k)

    # Cada pie toca el suelo en f = 0 y f = .5; el cuerpo baja justo después para absorber el peso.
    hy = lambda f: agache + rebote * math.cos(2 * TAU * (f - .1))
    huesos = {}
    def clave(h, c, f, v): huesos.setdefault(h, {}).setdefault(c, []).append((round(f * dur, 4), v, RECTO))
    for i in range(MUESTRAS + 1):
        f = i / MUESTRAS
        clave("hips", "p", f, (0, hy(f), 0))
        for lado, d in (("right", 0), ("left", .5)):
            for n, a in zip(("thigh", "shin", "ankle", "foot"), pata.resolver(*pie(f + d), hy(f))): clave(f"{lado}_{n}", "r", f, (a, 0, 0))
        for (h, c), fn in (extra or {}).items(): clave(h, c, f, fn(f))
    return {"dur": dur, "loop": True, "huesos": huesos, "velocidad": paso / (apoyo * dur), "contactos": (0, dur / 2)}


def armar(pata, dur, loop, pistas, pies=None, sonidos=None, plegado=None):
    """Animación por poses. Las patas se resuelven solas para que los pies no patinen cuando se mueve la cadera.
    pistas: {"hueso.r" o "hueso.p": [(t, valores, curva)]}; pies: {"right": pista (alto, z, cabeceo)};
    plegado: pista de 0 a 1 que lleva las patas a la postura echada."""
    con_curva = lambda claves: [(k[0], k[1], k[2] if len(k) > 2 else SUAVE) for k in claves]
    pies = {l: con_curva(k) for l, k in (pies or {}).items()}
    huesos = {}
    for n, claves in pistas.items():
        h, c = n.split("."); huesos.setdefault(h, {})[c] = con_curva(claves)
    cad = huesos.get("hips", {}).get("p", [(0, (0, 0, 0), SUAVE)])
    n = max(1, round(dur * MUESTRAS)); quieto = len(cad) == 1 and not pies and not plegado
    echada = (-.8, 1.6, -1.55, .75)
    for i in range(1 if quieto else n + 1):
        t = dur * i / n; _, hy, hz = valor(cad, t); k = valor(plegado, t)[0] if plegado else 0
        for lado, corre in (("right", 1.2), ("left", -1.2)):
            alto, dz, cab = valor(pies[lado], t) if lado in pies else (0, 0, 0)
            y, z = pata.apoyado(pata.z0 + corre + dz, cab)
            a = pata.resolver(y - alto, z, -.25 + cab * .6, cab, hy, hz) if k < 1 else echada
            for h, v, e in zip(("thigh", "shin", "ankle", "foot"), a, echada):
                huesos.setdefault(f"{lado}_{h}", {}).setdefault("r", []).append((round(t, 4), (v + (e - v) * k, 0, 0), RECTO))
    return {"dur": dur, "loop": loop, "huesos": huesos, "sonidos": sonidos or {}}


def ondas(dur, *terminos, n=None):
    """Pista cíclica: cada término es (eje, amplitud, ciclos, fase)."""
    n = n or max(8, 8 * max(int(t[2]) for t in terminos))
    return [(dur * i / n, tuple(sum(a * math.sin(TAU * (c * i / n) + f) for e, a, c, f in terminos if e == eje) for eje in range(3)), RECTO) for i in range(n + 1)]


def temblor(t0, t1, base, amp, hz=11):
    n = int((t1 - t0) * hz * 2)
    return [(t0 + (t1 - t0) * i / n, tuple(b + a * (1 if i % 2 else -1) * (1 if i % 3 else .5) for b, a in zip(base, amp)), SUAVE) for i in range(1, n)]


def carnotaurus(partes):
    P = Pata(partes); s = math.sin; c = math.cos
    def cuerpo(rolido, giro_, cabeceo, cuello, cabeza, cola, hoc=0.0):
        """Movimiento del torso en las marchas. El pie derecho toca en 0: el peso carga a la derecha hasta la mitad."""
        lado = lambda f: s(TAU * f); vaiven = lambda f: c(TAU * f); doble = lambda f, d=0: c(2 * TAU * (f - .1 - d))
        r = {("body", "r"): lambda f: (cabeceo + .018 * doble(f, .06), giro_ * vaiven(f), rolido * lado(f)),
             ("body", "p"): lambda f: (-.7 * lado(f) * rolido / .05, 0, 0),
             # El cuello y la cabeza compensan, para que la vista quede firme.
             ("neck", "r"): lambda f: (cuello - .06 * doble(f, .08), -giro_ * .7 * vaiven(f), -rolido * .5 * lado(f)),
             ("head", "r"): lambda f: (cabeza + .05 * doble(f, .12), -giro_ * .4 * vaiven(f), -rolido * .5 * lado(f)),
             ("jaw", "r"): lambda f: (hoc + .025 * (1 + doble(f, .2)), 0, 0)}
        for i in range(4):
            r[f"tail{i + 1}", "r"] = lambda f, i=i: (.025 * doble(f, .1 + .07 * i) + (.03 if i < 2 else 0), -cola * (.6 + .25 * i) * c(TAU * (f - .09 * i)), 0)
        for lado_, sg in (("right", 1), ("left", -1)):
            r[f"{lado_}_arm", "r"] = lambda f, sg=sg: (.15 + .12 * doble(f, .15), 0, sg * .06 * lado(f))
        return r

    A = {}
    A["walk"] = marcha(P, 1.1, 17, .6, 3.2, 1.0, .75, 1, .7, cuerpo(.05, .07, .02, .04, -.05, .1))
    A["run"] = marcha(P, .66, 22, .42, 5.5, 2.0, 1.3, 1.5, .8, cuerpo(.045, .08, .1, .16, -.2, .09, .05))
    A["charge"] = marcha(P, .5, 26, .34, 6.0, 2.6, 1.5, 2.5, .85, cuerpo(.035, .07, .2, .42, .02, .06, .12))

    # Quieto: respira, cambia el peso de pata, mira a los costados y resopla.
    d = 9.0
    mirada = ((0, 0), (2.2, 0), (2.9, .42), (4.4, .38), (5.2, -.3), (6.6, -.34), (7.4, 0), (9, 0))
    A["idle"] = armar(P, d, True, {
        "hips.p": [(0, (0, .5, 0)), (1.5, (0, .8, 0)), (3, (.0, .5, 0)), (4.5, (0, .95, 0)), (6, (0, .5, 0)), (7.5, (0, .8, 0)), (9, (0, .5, 0))],
        "body.r": ondas(d, (0, .012, 3, .4), (2, .018, 1, 0), (1, .02, 1, .8)),
        "neck.r": [(t, (.03 * s(TAU * t / 3), y * .55, 0)) for t, y in mirada],
        "head.r": [(t, (-.03 * s(TAU * t / 3) + (.08 if abs(y) > .1 else 0), y * .6, y * .18)) for t, y in mirada],
        "jaw.r": [(0, (0, 0, 0)), (6.9, (0, 0, 0)), (7.15, (.22, 0, 0), SALE), (7.6, (.04, 0, 0)), (9, (0, 0, 0))],
        **{f"tail{i + 1}.r": ondas(d, (1, .05 + .025 * i, 2, -.7 * i), (0, .015, 3, -.5 * i)) for i in range(4)},
        "right_arm.r": ondas(d, (0, .08, 3, 0)), "left_arm.r": ondas(d, (0, .08, 3, 1.2))}, sonidos={7.0: "snort"})

    # Rugido: se junta hacia atrás, explota hacia adelante y barre con la cabeza.
    A["roar"] = armar(P, 2.4, False, {
        "hips.p": [(0, (0, .5, 0)), (.38, (0, 3.2, 2.6)), (.58, (0, .3, -1.8), SALE), (1.7, (0, .8, -1.4)), (2.4, (0, 2.2, 0))],
        "body.r": [(0, (0, 0, 0)), (.38, (.1, 0, 0)), (.58, (-.12, 0, 0), REBOTE), (1.7, (-.08, 0, 0)), (2.4, (.08, 0, 0))],
        "neck.r": [(0, (0, 0, 0)), (.38, (-.42, 0, 0)), (.58, (.2, -.2, 0), REBOTE), (1.2, (.12, .22, 0)), (1.7, (.12, 0, 0)), (2.4, (.18, 0, 0))],
        "head.r": [(0, (0, 0, 0)), (.38, (.5, 0, 0)), (.58, (-.3, -.1, 0), REBOTE)] + temblor(.6, 1.65, (-.28, 0, 0), (.025, .02, .05)) + [(1.7, (-.25, 0, 0)), (2.4, (-.1, 0, 0))],
        "jaw.r": [(0, (0, 0, 0)), (.38, (.05, 0, 0)), (.58, (.85, 0, 0), SALE)] + temblor(.6, 1.6, (.8, 0, 0), (.05, 0, 0)) + [(1.65, (.75, 0, 0)), (1.95, (.12, 0, 0)), (2.4, (.18, 0, 0))],
        **{f"tail{i + 1}.r": [(0, (0, 0, 0)), (.38, (-.1, 0, 0)), (.62 + .05 * i, (.16 - .03 * i, 0, 0), REBOTE), (1.2, (.08, .1 * (-1) ** i, 0)), (2.4, (.04, 0, 0))] for i in range(4)},
        "right_arm.r": [(0, (0, 0, 0)), (.38, (.3, 0, 0)), (.58, (-.7, 0, .35), REBOTE), (1.7, (-.6, 0, .3)), (2.4, (0, 0, 0))],
        "left_arm.r": [(0, (0, 0, 0)), (.38, (.3, 0, 0)), (.58, (-.7, 0, -.35), REBOTE), (1.7, (-.6, 0, -.3)), (2.4, (0, 0, 0))]})

    d = 2.4
    A["threat"] = armar(P, d, True, {
        "hips.p": [(0, (0, 2.2, 0)), (d / 2, (0, 2.7, 0)), (d, (0, 2.2, 0))],
        "body.r": [(t, (.08, y, 0)) for t, y in ((0, 0), (.6, .06), (1.8, -.06), (d, 0))],
        "neck.r": [(t, (.18, y, 0)) for t, y in ((0, 0), (.6, .16), (1.8, -.16), (d, 0))],
        "head.r": [(t, (-.1, y, -y)) for t, y in ((0, 0), (.6, .1), (1.8, -.1), (d, 0))],
        "jaw.r": [(0, (.18, 0, 0)), (1.2, (.32, 0, 0)), (d, (.18, 0, 0))],
        **{f"tail{i + 1}.r": [(t, (.04 + v[0], v[1], v[2]), e) for t, v, e in ondas(d, (1, .12, 1, -.6 * i))] for i in range(4)}})

    # Antes de embestir: baja la cabeza y rasca el suelo dos veces.
    raspa = [(0, (0, 0, 0)), (.2, (2.5, -5, .1)), (.28, (0, -5, 0), ENTRA), (.46, (0, 5, .5), SALE), (.6, (3, -5, .2)), (.67, (0, -5, 0), ENTRA), (.84, (0, 5, .5), SALE), (.95, (.5, 1, .1))]
    A["windup"] = armar(P, .95, False, {
        "hips.p": [(0, (0, .5, 0)), (.25, (0, 2.6, 1.2)), (.46, (0, 2.9, .4)), (.62, (0, 2.6, 1.4)), (.95, (0, 3.4, 2.2))],
        "body.r": [(0, (0, 0, 0)), (.3, (.16, 0, 0)), (.95, (.22, 0, 0))],
        "neck.r": [(0, (0, 0, 0)), (.3, (.42, 0, 0)), (.95, (.48, 0, 0))],
        "head.r": [(0, (0, 0, 0)), (.3, (.05, .12, 0)), (.6, (.05, -.12, 0)), (.95, (.08, 0, 0))],
        "jaw.r": [(0, (0, 0, 0)), (.5, (.12, 0, 0)), (.95, (.2, 0, 0))],
        **{f"tail{i + 1}.r": [(0, (0, 0, 0)), (.3, (.1, .12, 0)), (.6, (.1, -.14, 0)), (.95, (.08, 0, 0))] for i in range(4)}},
        pies={"right": raspa}, sonidos={.3: "scrape", .69: "scrape"})

    # Choque contra algo duro, y después el mareo.
    A["stun_hit"] = armar(P, .55, False, {
        "hips.p": [(0, (0, 2, -1)), (.12, (0, 5, 3.5), SALE), (.35, (0, 3, 2)), (.55, (0, 2.5, 0))],
        "body.r": [(0, (.2, 0, 0)), (.12, (-.2, .06, .08), SALE), (.55, (.05, 0, 0))],
        "neck.r": [(0, (.4, 0, 0)), (.1, (-.5, .15, .1), SALE), (.3, (.35, -.1, -.1)), (.55, (.25, 0, .2))],
        "head.r": [(0, (0, 0, 0)), (.1, (.6, 0, .3), SALE), (.3, (-.2, 0, -.2)), (.55, (.12, 0, .15))],
        "jaw.r": [(0, (.1, 0, 0)), (.1, (.7, 0, 0), SALE), (.3, (.2, 0, 0)), (.55, (.35, 0, 0))],
        **{f"tail{i + 1}.r": [(0, (.05, 0, 0)), (.14 + .04 * i, (.25, .1, 0), SALE), (.55, (-.08, 0, 0))] for i in range(4)}})
    d = 2.2
    A["stun"] = armar(P, d, True, {
        "hips.p": [(0, (0, 2.5, 0)), (.55, (0, 3.6, 0)), (1.1, (0, 2.5, 0)), (1.65, (0, 3.6, 0)), (d, (0, 2.5, 0))],
        "body.r": [(t, (.05 + v[0], v[1], v[2]), e) for t, v, e in ondas(d, (2, .07, 1, 0), (0, .03, 2, 0))],
        "neck.r": [(t, (.25 + v[0], v[1], v[2]), e) for t, v, e in ondas(d, (2, .2, 1, 1.57), (1, .2, 1, 0), (0, .1, 2, 0))],
        "head.r": [(t, (.12 + v[0], v[1], v[2]), e) for t, v, e in ondas(d, (2, .2, 1, .9), (0, .1, 2, .8))],
        "jaw.r": [(0, (.35, 0, 0)), (1.1, (.22, 0, 0)), (d, (.35, 0, 0))],
        **{f"tail{i + 1}.r": [(t, (-.08 + v[0], v[1], v[2]), e) for t, v, e in ondas(d, (1, .1, 1, -.8 * i))] for i in range(4)}})

    # Echarse: primero dobla las patas y después apoya el cuello.
    tumbado = {"body.r": (.02, 0, 0), "neck.r": (1.05, .3, 0), "head.r": (-.9, .2, 0)}
    cola = [(-.02, .3), (-.03, .4), (-.03, .45), (-.03, .45)]
    A["lie"] = armar(P, 1.8, False, {
        "hips.p": [(0, (0, .5, 0)), (.35, (0, 2, 0)), (1.1, (0, 12.4, 0), ENTRA), (1.25, (0, 11.6, 0)), (1.5, (0, 12, 0)), (1.8, (0, 12, 0))],
        "body.r": [(0, (0, 0, 0)), (.6, (.1, 0, 0)), (1.1, (-.03, 0, 0)), (1.8, tumbado["body.r"])],
        "neck.r": [(0, (0, 0, 0)), (.6, (-.15, 0, 0)), (1.1, (.1, 0, 0)), (1.8, tumbado["neck.r"])],
        "head.r": [(0, (0, 0, 0)), (1.1, (-.1, 0, 0)), (1.8, tumbado["head.r"])], "jaw.r": [(0, (0, 0, 0)), (1.8, (0, 0, 0))],
        **{f"tail{i + 1}.r": [(0, (0, 0, 0)), (.6, (.05, 0, 0)), (1.8, (*cola[i], 0))] for i in range(4)}},
        plegado=[(0, (0,), SUAVE), (.3, (0,), SUAVE), (1.1, (1,), ENTRA), (1.8, (1,), SUAVE)], sonidos={1.05: "thud"})
    def echado(d, cuello, cabeza, aire):
        return {"hips.p": [(0, (0, 12, 0))],
                "body.r": [(0, (.02, 0, 0)), (d / 2, (.02 - aire * .3, 0, 0)), (d, (.02, 0, 0))], "body.p": [(0, (0, 0, 0)), (d / 2, (0, -aire * 10, 0)), (d, (0, 0, 0))],
                "neck.r": [(0, cuello), (d / 2, (cuello[0] + aire * .4, *cuello[1:])), (d, cuello)], "head.r": [(0, cabeza), (d / 2, (cabeza[0] - aire * .2, *cabeza[1:])), (d, cabeza)],
                "jaw.r": [(0, (0, 0, 0)), (d * .7, (aire * .5, 0, 0)), (d, (0, 0, 0))],
                **{f"tail{i + 1}.r": [(0, (*cola[i], 0)), (d / 2, (cola[i][0], cola[i][1] + .03, 0)), (d, (*cola[i], 0))] for i in range(4)}}
    fijo = [(0, (1,), SUAVE)]
    A["sleep"] = armar(P, 4.5, True, echado(4.5, tumbado["neck.r"], tumbado["head.r"], .06), plegado=fijo)
    A["sit"] = armar(P, 4.0, True, echado(4.0, (.1, 0, 0), (-.1, 0, 0), .05), plegado=fijo)

    # Muerte: se le aflojan las patas y cae de costado.
    A["death"] = armar(P, 1.0, False, {
        "hips.p": [(0, (0, .5, 0)), (.3, (0, 5, 0)), (.75, (0, 17, 0), ENTRA), (.85, (0, 16.2, 0)), (1.0, (0, 17, 0))],
        "hips.r": [(0, (0, 0, 0)), (.3, (0, 0, .2)), (.75, (0, 0, 1.5), ENTRA), (.85, (0, 0, 1.42)), (1.0, (0, 0, 1.5))],
        "neck.r": [(0, (0, 0, 0)), (.3, (-.4, .2, 0)), (.8, (.2, .25, 0)), (1, (.15, .2, 0))], "head.r": [(0, (0, 0, 0)), (.3, (-.3, 0, 0)), (1, (.1, 0, 0))],
        "jaw.r": [(0, (0, 0, 0)), (.3, (.6, 0, 0)), (1, (.3, 0, 0))],
        **{f"tail{i + 1}.r": [(0, (0, 0, 0)), (.4, (.2, 0, 0)), (1, (0, -.08, 0))] for i in range(4)}},
        plegado=[(0, (0,), SUAVE), (.7, (.45,), SUAVE), (1, (.4,), SUAVE)], sonidos={.72: "thud"})

    # Mordida: carga hacia atrás, cierra en 0,3 s y sacude. Solo mueve cuello y cabeza, así se suma a la carrera.
    A["bite"] = {"dur": .7, "loop": False, "sonidos": {.29: "snap"}, "huesos": {
        "neck": {"r": [(0, (0, 0, 0), SUAVE), (.17, (-.45, 0, 0), SALE), (.3, (.5, 0, 0), ENTRA), (.4, (.42, .16, 0), SUAVE), (.5, (.36, -.14, 0), SUAVE), (.7, (.02, 0, 0), SUAVE)]},
        "head": {"r": [(0, (0, 0, 0), SUAVE), (.17, (-.1, 0, 0), SALE), (.3, (-.2, 0, 0), ENTRA), (.4, (-.1, .1, .22), SUAVE), (.5, (-.1, -.1, -.2), SUAVE), (.7, (0, 0, 0), SUAVE)]},
        "jaw": {"r": [(0, (0, 0, 0), SUAVE), (.2, (.95, 0, 0), SALE), (.3, (0, 0, 0), ENTRA), (.36, (.1, 0, 0), SUAVE), (.7, (0, 0, 0), SUAVE)]}}}
    for n in ("walk", "run", "charge"):
        A[n]["sonidos"] = {round(t, 4): "step" for t in A[n]["contactos"]}
    return A


# ---------- exportación ----------
G = lambda v: tuple(round(math.degrees(q), 3) + 0.0 for q in v)


def reposo(rx): return rx if isinstance(rx, tuple) else (rx, 0, 0)


def exportar(nombre, c, uv, anims, carpeta):
    """Escribe geo/ y animations/ con el formato Bedrock que usan GeckoLib y Blockbench."""
    absoluto = {"root": (0, 0, 0)}; huesos = []
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        a = absoluto[n] = tuple(p + q for p, q in zip(absoluto[padre], piv))
        cubos = []
        for i, b in enumerate(cajas):
            assert all(float(v).is_integer() for v in b[3:]), f"{n}: medidas enteras, por favor"
            cubos.append({"origin": [a[0] + b[0], 24 - (a[1] + b[1] + b[4]), a[2] + b[2]], "size": list(b[3:]), "uv": list(uv[n, i]),
                          # Un pelito de diferencia entre tramos vecinos, para que las caras que coinciden no titilen.
                          **({"inflate": round(.012 * (len(huesos) % 5) + .006 * i, 3)} if "zonas" in c else {})})
        huesos.append({"name": n, **({"parent": padre} if padre != "root" else {}), "pivot": [a[0], 24 - a[1], a[2]],
                       **({"rotation": [round(math.degrees(v), 3) for v in reposo(rx)]} if any(reposo(rx)) else {}), **({"cubes": cubos} if cubos else {})})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{nombre}", "texture_width": c["tam"][0],
           "texture_height": c["tam"][1], "visible_bounds_width": 8, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": huesos}]}
    salida = {"format_version": "1.8.0", "animations": {}}
    for n, a in anims.items():
        hs = {}
        for h, pistas in a["huesos"].items():
            hs[h] = {}
            for c_, nom, f in (("r", "rotation", G), ("p", "position", lambda v: (round(v[0], 3), round(-v[1], 3) + 0.0, round(v[2], 3)))):
                if c_ in pistas:
                    hs[h][nom] = {f"{t:.4f}".rstrip("0").rstrip(".") if t else "0.0": {"vector": list(f(v)), **({"easing": e} if e != RECTO and t else {})} for t, v, e in pistas[c_]}
        salida["animations"][n] = {**({"loop": True} if a["loop"] else {"loop": "hold_on_last_frame"} if n == "death" else {}), "animation_length": a["dur"], "bones": hs,
                                   **({"sound_effects": {f"{t:g}" if t else "0.0": {"effect": e} for t, e in a["sonidos"].items()}} if a.get("sonidos") else {})}
    for ruta, d in ((f"geo/entity/{nombre}.geo.json", geo), (f"animations/entity/{nombre}.animation.json", salida)):
        p = carpeta / ruta; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, separators=(",", ":")), encoding="utf8")


def comprobar(nombre, c, anims, carpeta):
    """Lee lo exportado con las reglas de GeckoLib y lo compara, vértice por vértice, con nuestro modelo."""
    import numpy as np
    def m(ax, a):
        q = np.eye(4); i, j = ((1, 2), (2, 0), (0, 1))[ax]; q[i, i] = q[j, j] = math.cos(a); q[i, j] = -math.sin(a); q[j, i] = math.sin(a); return q
    def tr(*v): q = np.eye(4); q[:3, 3] = v; return q
    geo = json.loads((carpeta / f"geo/entity/{nombre}.geo.json").read_text())["minecraft:geometry"][0]["bones"]
    todo = json.loads((carpeta / f"animations/entity/{nombre}.animation.json").read_text())["animations"]; peor = 0
    for n, a in anims.items():
        for t in (0, a["dur"] * .31, a["dur"] * .77):
            nuestra = pose(a, t); M, B = {"root": np.eye(4)}, {None: np.eye(4)}
            for h, (padre, piv, rx, cajas, _) in c["partes"].items():
                r, q = nuestra.get(h, ((0, 0, 0), (0, 0, 0)))
                e = reposo(rx); M[h] = M[padre] @ tr(*(u + v for u, v in zip(piv, q))) @ m(2, e[2] + r[2]) @ m(1, e[1] + r[1]) @ m(0, e[0] + r[0])
            for b in geo:
                def lee(que):
                    k = todo[n]["bones"].get(b["name"], {}).get(que)
                    return valor([(float(i), v["vector"], v.get("easing", RECTO)) for i, v in k.items()], t) if k else (0, 0, 0)
                g = [math.radians(u + v) for u, v in zip(b.get("rotation", (0, 0, 0)), lee("rotation"))]; o = lee("position"); v = b["pivot"]
                B[b["name"]] = B[b.get("parent")] @ tr(-o[0], o[1], o[2]) @ tr(-v[0], v[1], v[2]) @ m(2, g[2]) @ m(1, -g[1]) @ m(0, -g[0]) @ tr(v[0], -v[1], -v[2])
                for k, caja in zip(b.get("cubes", ()), c["partes"][b["name"]][3]):
                    juego = B[b["name"]] @ (-(k["origin"][0] + k["size"][0]), k["origin"][1], k["origin"][2], 1)
                    x, y, z, w, alto, _ = caja; propio = M[b["name"]] @ (x + w, y + alto, z, 1)
                    peor = max(peor, *np.abs(juego[:3] - (-propio[0], 24 - propio[1], propio[2])))
    assert peor < .05, f"{nombre}: lo exportado difiere {peor} píxeles"
    return peor


ANIMACIONES = {"Carnotaurus": carnotaurus}
