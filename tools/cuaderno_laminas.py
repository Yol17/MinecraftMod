"""Las láminas del capítulo 1, de las eras y de la tapa del cuaderno. Son escenas con los bloques, la concha y los animales del juego.
Tarda un par de minutos, así que no la llama generar_recursos.py: python3 tools/cuaderno_laminas.py [nombres] las guarda en su lugar."""
import math, random, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image
import amonite as am
from amonite import fbm, ruido
from grabado import A, AMBAR, BRASA, RAYO, VERDE, Escena3, animal, giro, gris, muneco, rayo

SALIDA = A / "textures/gui/notebook/art"


def suelo(e, alto, arriba, abajo, x0=0, z0=0):
    """Terreno desde un mapa de alturas."""
    Y = np.arange(e.g.shape[1])[None, :, None]; h = alto[:, None, :]; e.g[(Y < h) & (e.g == 0)] = abajo; e.g[(Y == h - 1)] = arriba


def mapa(e): return np.mgrid[0:e.g.shape[0], 0:e.g.shape[2]].astype(float)


def bola(e, c, r, mat, semilla=0, bulto=.25, aplasta=1.):
    x0, x1 = (np.clip([int(q - r * 1.4) for q in c], 0, None), [int(q + r * 1.4) + 1 for q in c]); s = tuple(slice(a, min(b, n)) for a, b, n in zip(x0, x1, e.g.shape))
    if any(q.start >= q.stop for q in s): return
    X, Y, Z = np.mgrid[s].astype(float) + .5; d = np.sqrt((X - c[0]) ** 2 + ((Y - c[1]) / aplasta) ** 2 + (Z - c[2]) ** 2); m = d < r * (1 + bulto * (fbm(X, Y, Z, semilla, .22) - .5) * 2); v = e.g[s]; v[m & (v == 0)] = mat; e.g[s] = v


def linea(e, a, b, w, mat):
    a, b = np.array(a, float), np.array(b, float); n = int(np.abs(b - a).max() * 2) + 1
    for i in range(n + 1):
        p = a + (b - a) * i / n; lo = np.round(p - w / 2).astype(int); hi = lo + max(1, int(round(w))); lo = np.clip(lo, 0, None); e.g[lo[0]:hi[0], lo[1]:hi[1], lo[2]:hi[2]] = mat


def conifera(e, x, y, z, h, tronco, hoja, r):
    for j in range(int(h * .22), h + 1):
        q = (1 - j / h) * h * .26 * (.62 + .38 * ((j % 4) / 3.)) + .6
        for a in range(-int(q) - 1, int(q) + 2):
            for b in range(-int(q) - 1, int(q) + 2):
                if math.hypot(a, b) <= q and r.random() < .86 and 0 <= x + a < e.g.shape[0] and 0 <= z + b < e.g.shape[2] and y + j < e.g.shape[1]: e.g[x + a, y + j, z + b] = hoja
    e.g[x, y:y + h, z] = tronco


def escamas(e, x, y, z, h, tronco, hoja, r):
    """Lepidodendron: tronco derecho y copa que se abre de a dos."""
    e.g[x - 1:x + 2, y:y + int(h * .8), z - 1:z + 2] = tronco; e.g[x - 2:x + 3, y:y + 2, z - 2:z + 3] = tronco
    def rama(p, d, L, n):
        q = p + d * L; linea(e, p, q, 1 + (n > 1), tronco)
        if n == 0: bola(e, q, 4.6, hoja, r.randint(0, 99), .7, .6); return
        for s in (-1, 1): v = d + np.array([r.uniform(-.2, .2) + s * .6 * (n % 2 or .45), r.uniform(-.15, .2), r.uniform(-.2, .2) + s * .6 * ((n + 1) % 2 or .3)]); rama(q, v / np.linalg.norm(v), L * .72, n - 1)
    rama(np.array([x, y + h * .78, z], float), np.array([0, 1., 0]), h * .11, 3)


def palmera(e, x, y, z, h, tronco, hoja, r):
    for j in range(h): e.g[x + int(j * j / h / 9), y + j, z] = tronco
    c = np.array([x + h // 9, y + h, z], float)
    for i in range(9):
        a = i * math.tau / 9; p = c
        for j in range(6): q = p + (math.cos(a) * 1.25, .7 - j * .42, math.sin(a) * 1.25); linea(e, p, q, 1, hoja); p = q


def nube(e, c, ancho, semilla, tono=.55, n=26, nombre="nube"):
    m = e.m(nombre, tono); r = random.Random(semilla)
    for _ in range(n): a = r.uniform(0, math.tau); q = r.random() ** .6; R = (1 - q * .6) * ancho * .30; bola(e, (c[0] + math.cos(a) * q * ancho, c[1] + r.uniform(0, 1) * (1 - q) * ancho * .28, c[2] + math.sin(a) * q * ancho * .6), R, m, r.randint(0, 999), .5, .62)


def esqueleto(e, pos, k=1., yaw=0):
    """Un carnívoro acostado, como lo dejó el barro: cuello doblado para atrás, costillas, patas recogidas."""
    G = giro("y", yaw); P = lambda x, y, z: np.array(pos, float) + G @ (np.array((x, y, z), float) * k); H = lambda a, b, w, t=.97: e.palo(P(*a), P(*b), w * k, tono=t); r = random.Random(2)
    col = [np.array((-17 + i * 1.42, 1.5, -6.5 + 7.2 * math.sin(min(i, 13) / 13 * math.pi / 2) + (0 if i < 24 else .017 * (i - 24) ** 2))) for i in range(44)]
    for i, q in enumerate(col):
        d = (col[min(i + 1, 43)] - col[max(i - 1, 0)]); an = math.degrees(math.atan2(-d[2], d[0])); w = 1.15 if i < 26 else 1.15 * (1 - (i - 26) / 20.); e.caja(P(*q), np.array((.52, .8, .62)) * w * k, G @ giro("y", an), .97)
        n = np.array((d[2], 0, -d[0])) / np.linalg.norm(d); L = 2.3 * w if i > 5 else 1.4; H(q, q + n * L, .42 * w + .1)
        if 9 <= i <= 21:       # las costillas, en arco
            f = math.sin((i - 8) / 14 * math.pi) * .75 + .4; a = q - n * .5; b = a - n * 4 * f + (.5, 1.4, 0); c = b - n * 3.6 * f + (.9, -.6, 0); H(a, b, .5); H(b, c, .42)
    x, y, z = col[0]; C = G @ giro("y", 24); cen = np.array((x - 4.6, 1.9, z - .6)); q = lambda a, b, c: P(*(cen + giro("y", 24) @ (a, b, c)))
    for c, m, t in (((1.4, 0, -.4), (2.1, 1.5, 2.3), .97), ((-2.2, -.1, -.2), (2.2, 1.25, 1.7), .97), ((-4.6, -.2, 0), (.9, 1.0, 1.3), .97), ((1.6, 0, -3.1), (.7, .8, .8), .97), ((-1.2, -.5, 3.1), (4.0, .8, .55), .95), ((2.6, -.4, 2.3), (.8, .8, 1.1), .95)): e.caja(q(*c), np.array(m) * k, C, t)
    for c, m in (((1.2, 1.5, -.7), (.95, .15, .85)), ((-1.5, 1.2, -.5), (.8, .12, .6)), ((-4.3, .85, -.4), (.35, .1, .3))): e.caja(q(*c), np.array(m) * k, C, .04)
    for i in range(8): e.caja(q(-4.9 + i * .82, .1, 1.95), np.array((.2, .3, .55 - .03 * i)) * k, C, 1.); e.caja(q(-4.8 + i * .82, -.2, 2.4), np.array((.16, .25, .3)) * k, C, 1.)
    ca = col[23]; e.caja(P(*(ca + (0, .3, 1.2))), np.array((3, .8, 1.7)) * k, G @ giro("y", -12), .95)
    for dx, y in ((0, 1.4), (4.4, .9)): a = ca + (dx, y - 1, 2); b = a + (-4.2, .3, 5.6); c = b + (6.4, -.2, 2.4); d = c + (-2.9, 0, 3.2); H(a, b, 1.35); H(b, c, 1.05); H(c, d, .9); [H(d, d + (-2.6 + j * .5, -.3, .4 + j * 1.1), .55) for j in range(3)]; e.caja(P(*b), (.95 * k,) * 3, G, .97)
    a = col[9] + (-.3, .4, 3); H(a, a + (-1.6, .1, 1.6), .5); H(a + (-1.6, .1, 1.6), a + (-.4, 0, 2.6), .4)


def amonite(e, c, radio, concha, costilla, plano="z", grueso=.40, hueco=None, roto=0., semilla=3, fin=0.3, aros=(), cobre=0):
    """La espiral de verdad: un tubo que crece siempre en la misma proporción por vuelta. c: el centro."""
    lo = [max(0, int(q - radio * 1.5)) for q in c]; hi = [min(n, int(q + radio * 1.5) + 1) for q, n in zip(c, e.g.shape)]; s = tuple(slice(a, b) for a, b in zip(lo, hi)); X, Y, Z = np.mgrid[s].astype(float) + .5; u, w = (X - c[0], Z - c[2]) if plano == "z" else (Z - c[2], X - c[0]); v = Y - c[1]; b = math.log(2.15) / math.tau; r = np.hypot(u, v) + 1e-6; a = np.arctan2(v, u)
    mejor = np.full(X.shape, 9.); T = np.zeros(X.shape); D = np.zeros(X.shape)
    for n in range(-4, 1):
        t = a + n * math.tau; t = np.where(t > fin, t - math.tau, t); R = radio * .74 * np.exp(b * (t - fin)); tu = R * grueso; d = np.hypot((r - R) / tu, w / (tu * 1.06)); m = d < mejor; mejor = np.where(m, d, mejor); T = np.where(m, t, T); D = np.where(m, R, D)
    fase = np.mod(T * 26 / math.tau - .30 * np.abs(w) / np.maximum(D * grueso, .5), 1); lomo = 1 + .13 * (fase < .5); ok = mejor < lomo
    if hueco is not None: boca = (T > fin - .85) & (mejor < .74); ok &= ~boca
    if roto: ok &= ~((fbm(X, Y, Z, semilla, .10) > 1 - roto) & (T > -4.2) & (mejor > .5))
    g = e.g[s]; g[ok] = np.where(fase < .5, costilla, concha)[ok]
    for t0 in aros: m = ok & (np.abs(T - t0) < .075) & (mejor > .8); m |= (np.abs(T - t0) < .075) & (mejor >= .8) & (mejor < 1.22); g[m] = cobre
    e.g[s] = g; q = fin - .3; R = radio * .74 * math.exp(b * (q - fin)); return (c[0] + math.cos(q) * R, c[1] + math.sin(q) * R, c[2]) if plano == "z" else (c[0], c[1] + math.sin(q) * R, c[2] + math.cos(q) * R)


# ================================================================ el capítulo 1
def huesos():
    """La excavación, con el esqueleto del Carnotaurus como sale en el juego."""
    e = Escena3(90, 40, 60); X, Z = mapa(e); pozo = ((np.abs(X - 45) / 43) ** 4 + (np.abs(Z - 29) / 18.) ** 4) ** .25 + (fbm(X, 0, Z, 3, .12) - .5) * .28; h = np.where(pozo < .86, 6, np.where(pozo < 1., 9, np.where(pozo < 1.14, 12, 15 + fbm(X, 0, Z, 5, .1) * 3))); h = np.where(Z > 42, np.minimum(h, 7 + fbm(X, 0, Z, 8, .12) * 2.4), h).astype(int)
    suelo(e, h, e.m("sediment", contraste=1.2), e.m("sediment")); g = e.m("pasto", .52); t = h > 14; Xi, Zi = np.nonzero(t); e.g[Xi, h[Xi, Zi] - 1, Zi] = g; r = random.Random(4)
    for _ in range(110):
        x, z = r.randint(0, 89), r.randint(0, 59)
        if h[x, z] > 14: e.g[x, h[x, z]:h[x, z] + r.randint(1, 2), z] = e.m("yuyo", .4)
    esqueleto(e, (51, 6, 26), 1.2)
    muneco(e, (37, 6, 37), 24, 14, brazos=(20, 62), piernas=(84, -8), torso=34, cabeza=-6)
    for x, z, w in ((74, 49, 5), (80, 52, 4)): e.caja((x, h[x, z] + 2, z), (w / 2, 2.2, w / 2), giro("y", 20 + x), .5)
    return e, dict(ojo=(46, 46, 74), mira=(45, 6, 31), campo=41, sol=(-.72, .55, -.3))


def grieta_en(e, x, y, z, alto, w=.5, semilla=3, plano="x", color=AMBAR):
    r = random.Random(semilla); n = 8; ps = [np.array([x, y + alto * (i / n - .5), z], float) for i in range(n + 1)]
    for i in range(1, n): ps[i][0 if plano == "x" else 2] += r.uniform(-.085, .085) * alto
    for i, (a, b) in enumerate(zip(ps, ps[1:])): e.palo(a, b, w * (1.2 + 1.6 * math.sin((i + .5) / n * math.pi)), brillo=color)
    for i in range(1, n):
        s = 1 if i % 2 else -1; d = np.zeros(3); d[0 if plano == "x" else 2] = s * alto * r.uniform(.12, .26); d[1] = alto * r.uniform(-.12, .1); m = ps[i] + d * .55 + (0, alto * .03, 0); e.palo(ps[i], m, w * .8, brillo=color); e.palo(m, ps[i] + d, w * .45, brillo=color)


def grieta():
    e = Escena3(110, 60, 90); X, Z = mapa(e); h = (8 + fbm(X, 0, Z, 8, .05) * 9 + np.clip((38 - Z) / 9, 0, 12) * fbm(X, 0, Z, 5, .04)).astype(int); suelo(e, h, e.m("pasto", .5), e.m("tierra", .4)); r = random.Random(7); t, f = e.m("sequoia_log"), e.m("sequoia_leaves")
    for _ in range(22):
        x, z = r.randint(6, 103), r.randint(4, 30); conifera(e, x, h[x, z], z, r.randint(15, 26), t, f, r)
    y = h[55, 52]; h[34:77, 42:64] = y; e.g[34:77, y:, 42:64] = 0; e.g[34:77, y - 1, 42:64] = e.m('sediment'); esqueleto(e, (55, y - .2, 52), .62)
    grieta_en(e, 55, y + 12.5, 52, 15, .42); zz = 64; muneco(e, (72, h[72, zz], zz), 50, 9, brazos=(66, -14), piernas=(20, -22), torso=-6)
    for i in range(26): q = random.Random(i); e.caja((55 + q.gauss(0, 8), y + q.uniform(3, 25), 52 + q.gauss(0, 5)), (.22,) * 3, brillo=AMBAR)
    return e, dict(ojo=(63, y + 13, 92), mira=(59, y + 9.5, 50), campo=52, lampara=[((55, y + 15, 54.5), 34)], noche=.55, cielo=.5, niebla=(50, 150), exposicion=1.25)


def tormenta():
    e = Escena3(180, 110, 150); X, Z = mapa(e); h = (12 + fbm(X, 0, Z, 21, .025) * 16 + 9 * np.exp(-((X - 96) ** 2 + (Z - 58) ** 2) / 900)).astype(int); suelo(e, h, e.m("pasto", .58), e.m("tierra", .4)); r = random.Random(5); t, f = e.m("sequoia_log"), e.m("sequoia_leaves")
    for _ in range(110):
        x, z = r.randint(8, 171), r.randint(6, 128)
        if math.hypot(x - 96, z - 58) > 30 and not (abs(x - 70) < 26 and z > 84): conifera(e, x, h[x, z], z, r.randint(9, 17), t, f, r)
    nube(e, (96, 72, 58), 50, 4, .34, 34); y = h[96, 58]
    # Lo que se llega a ver de la concha: un lomo de piedra que asoma.
    bola(e, (96, y, 58), 9, e.m("concha", .42), 2, .15, .9); e.g[:, :y - 1, :][e.g[:, :y - 1, :] == e.m("concha")] = e.m("tierra")
    rayo(e, (92, 74, 58), (95, y + 8, 60), .85, 3, desvio=.05); rayo(e, (112, 72, 56), (103, y + 4, 62), .6, 8, desvio=.06, ramas=2)
    for i in range(9): a = i * .7; e.caja((96 + math.cos(a) * 9, y + 2 + i % 3, 62 + math.sin(a) * 5), (.6, .6, .6), brillo=AMBAR)
    x, z = 66, 128; muneco(e, (x, h[x, z], z), -24, 8.4, brazos=(10, 96), piernas=(9, -9), abre=(8, 4)); return e, dict(ojo=(60, h[x, z] + 11, 149), mira=(91, 40, 58), campo=52, sol=(-.8, .42, .5), cielo=.12, niebla=(70, 260))


def concha():
    """La ruina: el amonite de piedra a medio enterrar, con sus aros de cobre, y la grieta en la boca."""
    e = Escena3(150, 96, 120); X, Z = mapa(e); h = (13 + fbm(X, 0, Z, 6, .05) * 9 + 5 * np.exp(-((X - 66) ** 2 + (Z - 50) ** 2) / 700)).astype(int); r = random.Random(3); y = 16; h[92:124, 52:90] = np.minimum(h[92:124, 52:90], y); h[76:112, 30:70] = np.minimum(h[76:112, 30:70], y + 1)
    q = amonite(e, (66, 45, 50), 40, e.m("fossil_shell", contraste=1.7), e.m("fossil_rib", contraste=1.6), hueco=1, roto=.27, fin=-.42, aros=(-1.5, -2.5, -3.7), cobre=e.m("cobre", .30)); suelo(e, h, e.m("pasto", .6), e.m("tierra", .42)); t, f = e.m("sequoia_log"), e.m("sequoia_leaves")
    for _ in range(26):
        x, z = r.randint(4, 145), r.randint(3, 22); conifera(e, x, h[x, z], z, r.randint(16, 28), t, f, r)
    for _ in range(150):
        x, z = r.randint(4, 145), r.randint(30, 112)
        if e.g[x, h[x, z], z] == 0 and h[x, z] < 90: e.g[x, h[x, z]:h[x, z] + r.randint(1, 2), z] = e.m("yuyo", .4)
    for i in range(16): x, z = r.randint(20, 92), r.randint(68, 92); w = r.uniform(1, 2.6); e.caja((x, h[x, z] + w * .5, z), (w, w * .8, w), giro("y", i * 25) @ giro("z", 14), .62)
    e.q = q; grieta_en(e, 99, 28, 68, 18, .45, 6); e.lampara = None; x, z = 107, 86; muneco(e, (x, h[x, z], z), 48, 11.5, brazos=(74, -12), piernas=(16, -18), torso=-6)
    return e, dict(ojo=(86, 33, 132), mira=(77, 37, 50), campo=50, sol=(-.55, .62, .55), vineta=.4, niebla=(80, 230))


def caida():
    """Un tubo que se enrosca, como la concha por dentro, y yo cayendo al medio."""
    n = 150; e = Escena3(84, 84, n); X, Y, Z = np.mgrid[0:84, 0:84, 0:n].astype(float) + .5; a = np.arctan2(Y - 42, X - 42); d = np.hypot(X - 42, Y - 42); vuelta = a + Z * .055; R = 31 + 3.2 * np.sin(vuelta * 3) + 3 * (fbm(X, Y, Z, 6, .09) - .5) * 2 - (np.mod(Z + a * 14 / math.pi, 14) < 3.2) * 3.4
    m = (d > R) & (d < 41); e.g[m] = e.m("fossil_shell", contraste=1.6); e.g[m & (np.mod(Z + a * 14 / math.pi, 14) < 3.2)] = e.m("fossil_rib", contraste=1.5); r = random.Random(9)
    for i in range(3): 
        ang = i * 2.1; p = None
        for z in range(4, n - 6, 6): q = np.array([42 + math.cos(ang - z * .055) * 26.5, 42 + math.sin(ang - z * .055) * 26.5, z]); (e.palo(p, q, .6, brillo=AMBAR) if p is not None else None); p = q
    for i in range(46): z = r.uniform(10, 128); an = r.uniform(0, math.tau); q = r.uniform(9, 23); s = r.uniform(.5, 1.7); e.caja((42 + math.cos(an) * q, 42 + math.sin(an) * q, z), (s, s, s), giro("x", r.uniform(0, 90)) @ giro("y", r.uniform(0, 90)), r.choice((.35, .55, .75)))
    e.caja((42, 42, .8), (13, 13, .4), giro("z", 45), brillo=AMBAR); e.caja((42, 42, 1.4), (13, 13, .4), brillo=AMBAR)
    muneco(e, (47, 31, 104), 0, 19, brazos=(18, -14), piernas=(34, -30), torso=-14, cabeza=18, abre=(112, 78), abre_p=(20, 26), vuelta=giro("z", 28) @ giro("x", -16)); return e, dict(ojo=(41, 45, 148), mira=(42.5, 41.5, 60), campo=60, lampara=[((42, 42, 12), 60), ((36, 58, 144), 42)], noche=.35, exposicion=1.1)


def adentro():
    """El salón grande: costillas, balcones, la rampa y el núcleo con sus aros."""
    e = Escena3(110, 76, 110); X, Y, Z = np.mgrid[0:110, 0:76, 0:110].astype(float) + .5; dx, dz = X - 55, Z - 55; d = np.sqrt((dx / 48) ** 2 + (dz / 48) ** 2 + (np.maximum(Y - 8, 0) / 62) ** 2); a = np.arctan2(dz, dx); plano = np.hypot(dx, dz); cost = np.abs(np.mod(a / math.tau * 20, 1) - .5) < .13
    S, R = e.m("nacre", contraste=1.5), e.m("nacre_rib", contraste=1.4); e.g[(d > 1) & (d < 1.13)] = S; e.g[(d > .93) & (d < 1.13) & cost] = R; e.g[(Y < 8) & (plano < 54)] = e.m("nacre_floor", contraste=1.6); e.g[(Y < 9) & (np.abs(plano - 22) < 1.2)] = R
    piso = e.m("old_shell", contraste=1.3)
    for y, ini in ((26, .35), (43, .5)):
        b = (d < 1) & (d > .80) & (Y > y) & (Y < y + 2) & (a < math.pi * ini); e.g[b] = piso; e.g[(d > .80) & (d < .83) & (Y > y + 5) & (Y < y + 6.2) & (a < math.pi * ini)] = R; e.g[(d > .80) & (d < .83) & (Y >= y + 2) & (Y < y + 5) & (np.mod(a * 40, 3) < .7) & (a < math.pi * ini)] = R
    sube = np.mod(a + 2.6, math.tau) / math.tau; alt = 8 + sube * 20; e.g[(plano > 30) & (plano < 37) & (dz < 6) & (np.abs(Y - alt) < 1.1)] = piso; e.g[(plano > 30) & (plano < 31) & (dz < 6) & (Y > alt) & (Y < alt + 4) & (np.mod(a * 30, 3) < .8)] = R; e.g[(Z > 88) & (Y > 8)] = 0
    ds = np.sqrt(dx ** 2 + (Y - 23) ** 2 + dz ** 2); e.g[ds < 5.2] = e.m("nucleo", .9, AMBAR); e.g[(plano < 6 - (Y - 8) * .35) & (Y > 8) & (Y < 14)] = e.m("machine_metal")
    for i, (rad, ex, g1) in enumerate(((9, "x", 20), (12, "z", 62), (15, "x", 74))):
        M = giro("y", i * 40) @ giro(ex, g1); ps = [M @ (math.cos(q) * rad, 0, math.sin(q) * rad) + (55, 23, 55) for q in np.linspace(0, math.tau, 40)]
        for p, q in zip(ps, ps[1:]): e.palo(p, q, .9, tono=.62)
    for x, z in ((33, 38), (79, 42), (90, 66), (22, 64)): e.caja((x, 13, z), (.5, 5, .5), tono=.4); e.caja((x, 19, z), (1.3, 1.6, 1.3), brillo=AMBAR)
    muneco(e, (46, 8, 82), -14, 9, brazos=(14, -14), piernas=(20, -20), cabeza=-14); return e, dict(ojo=(50, 19, 116), mira=(55, 29, 50), campo=62, lampara=[((55, 23, 64), 40), ((40, 60, 96), 50)], noche=.1, exposicion=1.15)


def carga():
    e = Escena3(120, 96, 110); X, Z = mapa(e); h = (10 + 22 * np.exp(-((X - 60) ** 2 + (Z - 52) ** 2) / 520) + fbm(X, 0, Z, 4, .07) * 5).astype(int); y = int(h[60, 52]); h[52:69, 44:61] = y; suelo(e, h, e.m("piedra", .46), e.m("honda", .34)); nube(e, (60, 82, 46), 44, 11, .36, 34)
    c = np.array((60, y, 52.)); esq = .5
    for s in (-1, 1):
        for q in (-1, 1): e.caja(c + (s * 5.4, 8.5, q * 5.4), (1, 8.5, 1), tono=.4)
    for a in (1, 16.5): e.caja(c + (0, a, 0), (6.6, 1.2, 6.6), tono=.55)
    e.caja(c + (0, 18.4, 0), (2.6, 1, 2.6), tono=.35); e.caja(c + (0, 7.6, 0), (4.3, 5.4, 4.3), brillo=AMBAR); e.caja(c + (0, 14, 0), (4.3, 1, 4.3), tono=.3)
    for i in range(3): e.caja(c + (0, 4.6 + i * 4, 0), (5, .35, 5), tono=.3)
    rayo(e, (56, 82, 48), c + (0, 19, 0), 1.1, 5, desvio=.045, ramas=5)
    for i in range(7): a = i * .9; p = c + (math.cos(a) * 7, 10 + (i % 3) * 3, math.sin(a) * 7); rayo(e, p, p + (math.cos(a) * 6, random.Random(i).uniform(-4, 4), math.sin(a) * 6), .28, i, ramas=0)
    h[72:86, 58:74] = 26; e.g[72:86, 26:60, 58:74] = 0; e.g[72:86, :26, 58:74] = e.m('honda'); x, z = 79, 66; muneco(e, (x, 26, z), 46, 13, brazos=(128, 20), piernas=(28, -24), torso=-10, abre=(-14, 12)); return e, dict(ojo=(76, y + 7, 112), mira=(66, y + 14, 50), campo=50, lampara=[((56, y + 34, 66), 62), ((60, y + 8, 64), 20)], noche=.25, cielo=.34, niebla=(60, 190))


def fuego():
    """La antorcha en una galería, con una veta de carbón al lado."""
    e = Escena3(90, 60, 90); X, Y, Z = np.mgrid[0:90, 0:60, 0:90].astype(float) + .5; hueco = np.hypot((X - 45 - 7 * np.sin(Z / 17)) / 29, (Y - 25) / 21) + (fbm(X, Y, Z, 3, .08) - .5) * .5; m = hueco > .92; e.g[m] = e.m("black_shale", contraste=1.8); veta = m & (np.abs(Y - 25 - 5 * np.sin(X / 13 + Z / 19)) < 2.6); e.g[veta] = e.m("peat", contraste=1.6); e.g[m & (Y < 9)] = e.m("sediment"); r = random.Random(2)
    e.g[(np.abs(X - 45) < 40) & (Y < 8)] = e.m("sediment"); e.g[:, :, :3] = e.m('black_shale')
    for _ in range(18):
        x, z = r.randint(16, 74), r.randint(6, 60); y = np.flatnonzero(e.g[x, 20:, z]); L = r.randint(2, 8)
        if len(y): e.g[x, max(0, 20 + y[0] - L):20 + y[0], z] = e.m("stalactita", .5)
    p = np.array((41, 8.2, 52.)); zurda, diestra = muneco(e, p, 205, 21, brazos=(16, 112), piernas=(20, -18), cabeza=8, abre=(8, -4)); q = diestra; e.palo(q - (0, 3, 0), q + (0, 8, 0), 1.35, tono=.4); e.caja(q + (0, 8.6, 0), (1, 1.1, 1), tono=.1)
    for i in range(11): t = i / 10; a = i * 2.4; w = 1.9 * (1 - t) + .3; e.caja(q + (math.cos(a) * .7 * (1 - t), 9.8 + t * 6.4, math.sin(a) * .7 * (1 - t)), (w, w * 1.15, w), giro("y", i * 31) @ giro("z", 18), brillo=BRASA if i % 3 == 0 else AMBAR)
    for i in range(12): s = random.Random(i); e.caja(q + (s.gauss(0, 4), 15 + s.uniform(0, 14), s.gauss(0, 4)), (.25, .25, .25), brillo=AMBAR)
    e.lamp = q + (0, 12, 5); return e, dict(ojo=(56, 25, 88), mira=(43, 26.5, 48), campo=58, lampara=[(tuple(e.lamp), 44)], noche=.5, exposicion=1.35)


# ================================================================ las eras
def carbonifero():
    e = Escena3(170, 84, 130); X, Z = mapa(e); h = (6 + (fbm(X, 0, Z, 31, .05) - .40) * 14).clip(2, 13).astype(int); suelo(e, h, e.m("turba", .34), e.m("barro", .3)); agua = e.m("agua", .80); e.g[:, 6, :][(h < 7)] = agua; r = random.Random(12); t, f = e.m("lepidodendron_log", contraste=1.5), e.m("lepidodendron_leaves"); n = 0
    for x, z, a in ((38, 84, 60), (128, 88, 66), (88, 40, 54), (58, 34, 50), (118, 40, 52), (22, 44, 50), (148, 50, 50), (74, 12, 44), (104, 14, 46), (40, 12, 44), (134, 14, 44)): escamas(e, x, 5, z, a, t, f, r)
    c, w = e.m("calamites"), e.m("calamites_h", .45)
    for _ in range(60):
        x, z = r.randint(4, 165), r.randint(10, 118)
        if abs(x - 84) < 26 and z > 50: continue
        a = r.randint(7, 15); e.g[x, 5:5 + a, z] = c
        for j in range(8, 5 + a, 3): e.g[max(0, x - 1):x + 2, j, z] = w; e.g[x, j, z - 1:z + 2] = w
    fr = e.m("medullosa", contraste=1.3)
    for _ in range(34):
        x, z = r.randint(8, 160), r.randint(20, 122)
        if abs(x - 84) < 30 and z > 60: continue
        for i in range(7): a = i * .9; linea(e, (x, h[x, z], z), (x + math.cos(a) * 4, h[x, z] + 5, z + math.sin(a) * 4), 1, fr)
    e.g[60:112, 7:14, 78:112] = 0; linea(e, (56, 6, 92), (112, 6, 84), 5, t); animal(e, "arthropleura", (86, 9.2, 89), 98, .34, "walk", .2); animal(e, "meganeura", (62, 25, 96), 214, .2, "fly", .05); animal(e, "meganeura", (108, 34, 80), 160, .2, "fly", .12)
    return e, dict(ojo=(80, 25, 129), mira=(85, 27, 60), campo=58, sol=(-.45, .75, .5), niebla=(42, 150), exposicion=1.12)


def triasico():
    e = Escena3(190, 100, 150); X, Z = mapa(e); d = np.hypot(X - 82, Z - 40); r = random.Random(3); surco = .16 * np.sin(np.arctan2(Z - 40, X - 82) * 11 + d * .05); h = 8 + fbm(X, 0, Z, 8, .04) * 7 + np.clip(74 * np.exp(-d / (27 + surco * 40)) , 0, 58); h = np.where(d < 8, 58 - (8 - d) * 1.2, h).astype(int); suelo(e, h, e.m("ceniza", .62), e.m("roca", .5)); lava = e.m("lava", .9, BRASA)
    Xi, Zi = np.nonzero(d < 7); e.g[Xi, h[Xi, Zi] - 1, Zi] = lava; x, z = 84., 47.
    for i in range(300):
        k = (int(x), int(z)); q = h[k[0] - 1:k[0] + 2, k[1] - 1:k[1] + 2]; e.g[k[0]:k[0] + 2, h[k] - 1, k[1]] = lava; e.g[k[0], h[k], k[1]] = 0; x += r.uniform(-.55, .62); z += .42
        if z > 104: break
    nube(e, (90, 86, 40), 20, 6, .46, 18, "humo"); [bola(e, (84 + i * 2, 62 + i * 6, 40), 5 + i * 1.6, e.m("humo"), i, .6) for i in range(5)]; hd, tp = e.m("hongo", .66), e.m("hongo_t", .34)
    for x, z, a, w in ((140, 104, 17, 3), (152, 92, 23, 3), (128, 116, 12, 2), (160, 112, 14, 3), (30, 108, 15, 3), (18, 96, 20, 3)):
        y = h[x, z]
        for j in range(a): q = w * (.75 + .3 * math.sin(j * .9)); bola(e, (x, y + j, z), q, hd, j, .15)
        for j in range(3): e.g[x - w - 2 + j:x + w + 3 - j, y + a + j, z - w - 2 + j:z + w + 3 - j] = tp
    t, f = e.m("dicroidium_log"), e.m("dicroidium_leaves")
    for _ in range(34):
        x, z = r.randint(5, 184), r.randint(82, 126)
        if abs(x - 92) > 14: y = h[x, z]; a = r.randint(4, 8); e.g[x, y:y + a, z] = t; bola(e, (x, y + a, z), 3, f, x, .7, .7)
    for i in range(26): q = random.Random(i); e.caja((84 + q.gauss(0, 9), 62 + q.uniform(0, 18), 42 + q.gauss(0, 6)), (.5, .5, .5), brillo=BRASA)
    return e, dict(ojo=(98, 28, 149), mira=(86, 38, 40), campo=56, sol=(-.8, .55, .4), niebla=(70, 260), exposicion=1.05)


def jurasico():
    e = Escena3(180, 96, 150); X, Z = mapa(e); rio = np.abs(X - 92 - 16 * np.sin(Z / 21)); h = (9 + fbm(X, 0, Z, 14, .035) * 9 + np.clip((40 - Z) / 40, 0, 1) * 16 * fbm(X, 0, Z, 6, .03)).astype(int); h = np.where(rio < 8, 7, np.where(rio < 11, np.minimum(h, 10), h)); suelo(e, h, e.m("pasto", .5), e.m("tierra", .38)); e.g[:, 7, :][rio < 9] = e.m("agua", .84); r = random.Random(8); t, f, t2, f2 = e.m("tr", .4), e.m("ho", .60), e.m("tr2", .46), e.m("ho2", .70)
    for _ in range(120):
        x, z = r.randint(8, 171), r.randint(6, 122)
        if rio[x, z] > 15 and not (z > 62 and 66 < x < 124): conifera(e, x, h[x, z], z, r.randint(20, 42) if z < 95 else r.randint(24, 34), *((t, f) if r.random() < .5 else (t2, f2)), r)
    fr = e.m("tree_fern_l", .42)
    for _ in range(60):
        x, z = r.randint(8, 170), r.randint(80, 140)
        if rio[x, z] > 9: [linea(e, (x, h[x, z], z), (x + math.cos(i * .9) * 3.4, h[x, z] + 3.5, z + math.sin(i * .9) * 3.4), 1, fr) for i in range(7)]
    for k in range(2):       # la aurora: cortinas de rayitas
        for i in range(64): q = np.array([20 + i * 2.35, 70 + k * 9 + 5 * math.sin(i / 8 + k * 2), 12 + k * 6 + 7 * math.sin(i / 10 + k * 2)]); e.palo(q, q + (0, 5 + 7 * abs(math.sin(i / 3.1 + k)) + r.uniform(0, 4), 0), .3, brillo=VERDE)
    return e, dict(ojo=(96, 26, 148), mira=(92, 34, 50), campo=58, sol=(.7, .55, .45), niebla=(60, 230))


def cretacico():
    e = Escena3(200, 120, 160); X, Z = mapa(e); h = (9 + fbm(X, 0, Z, 41, .03) * 9 + np.clip((34 - Z) / 34, 0, 1) * 22 * fbm(X, 0, Z, 9, .03)).astype(int); suelo(e, h, e.m("pasto", .6), e.m("tierra", .42)); r = random.Random(6); t, f = e.m("araucaria_log"), e.m("araucaria_leaves"); pt, pf = e.m("palm_log"), e.m("palma", .36)
    for _ in range(30): x, z = r.randint(6, 193), r.randint(24, 66); conifera(e, x, h[x, z], z, r.randint(12, 22), t, f, r)
    for x, z, a in ((50, 112, 34), (60, 104, 25), (42, 98, 28), (146, 106, 30), (156, 98, 23)): palmera(e, x, h[x, z], z, a, pt, pf, r)
    # El meteorito: una roca con cráteres, ardiendo por delante, y la estela.
    c = np.array((124., 84, 48)); R = 20; X3, Y3, Z3 = np.mgrid[94:154, 54:114, 18:78].astype(float) + .5; P = np.stack([X3, Y3, Z3], -1) - c; d = np.linalg.norm(P, axis=-1); forma = R * (1 + .30 * (fbm(X3, Y3, Z3, 5, .13) - .5)); q = random.Random(11)
    for _ in range(16): v = np.array([q.gauss(0, 1), q.gauss(0, 1), abs(q.gauss(0, 1))]); v /= np.linalg.norm(v); w = q.uniform(4, 8); k = np.linalg.norm(P - v * R * 1.02, axis=-1); forma -= np.clip(w - k, 0, 4)
    va = np.array((-.74, -.60, .28)); va /= np.linalg.norm(va); m = d < forma; s = e.g[94:154, 54:114, 18:78]; s[m] = e.m("roca", .46); frente = (P @ va) / np.maximum(d, .1); s[m & (frente > .42) & (d > forma - 2) & (fbm(X3, Y3, Z3, 7, .3) > .43)] = e.m("lava", .9, BRASA); s[(d >= forma) & (d < forma + 1.6) & (frente > .72) & (fbm(X3, Y3, Z3, 8, .2) > .5)] = e.m("frente", .95, AMBAR)
    for i in range(120):
        a = q.gauss(0, 1), q.gauss(0, 1); u = np.cross(va, (0, 1, 0)); u /= np.linalg.norm(u); w = np.cross(u, va); p = c + (u * a[0] + w * a[1]) * 10.5 - va * q.uniform(6, 16); L = q.uniform(14, 74) * math.exp(-(a[0] ** 2 + a[1] ** 2) / 5); e.palo(p, p - va * L, q.uniform(.5, 1.7) , brillo=BRASA if i % 3 else AMBAR)
    for i in range(20): p = c - va * q.uniform(20, 60) + np.array([q.gauss(0, 7) for _ in range(3)]); z = q.uniform(.5, 1.6); e.caja(p, (z,) * 3, giro("x", 40) @ giro("y", i * 20), .4)
    x, z = 82, 122; animal(e, "carnotaurus", (x, h[x, z], z), 222, .2, "idle", .3); x, z = 124, 88; animal(e, "patagotitan", (x, h[x, z], z), 70, .17, "walk", .3); return e, dict(ojo=(90, 24, 158), mira=(98, 47, 50), campo=56, sol=(.5, .5, .62), niebla=(75, 270), cielo=.05)


def tapa():
    """Un amonite entero en su roca, como el de una vitrina."""
    e = Escena3(150, 100, 60); X, Y = np.mgrid[0:150, 0:100].astype(float); roca = np.hypot((X - 74) / 66, (Y - 50) / 43) + (fbm(X, Y, 0, 9, .07) - .5) * .5; z = 18 + (fbm(X, Y, 0, 4, .12) - .5) * 7 - np.clip(roca - .72, 0, 1) * 30; Z = np.arange(60)[None, None, :]
    amonite(e, (71, 50, 21), 52, e.m("fossil_shell", contraste=1.5), e.m("fossil_rib", contraste=1.4), fin=-.35, grueso=.40); m = (Z < z[..., None]) & (roca < 1)[..., None] & (e.g == 0); e.g[m] = e.m("piedra", .52); return e, dict(ojo=(66, 62, 178), mira=(74, 49, 20), campo=33, sol=(-.72, .55, .42), vineta=0.)


LAMINAS = dict(sheet0=huesos, sheet1=grieta, sheet2=tormenta, sheet3=concha, sheet4=caida, sheet5=adentro, sheet6=carga, sheet7=fuego, carboniferous=carbonifero, triassic=triasico, jurassic=jurasico, cretaceous=cretacico, cover=tapa)


def hacer(n):
    e, v = LAMINAS[n](); im = e.lamina(semilla=len(n) * 7 + ord(n[-1]), **v); im.save(SALIDA / f"{n}.png"); return n


if __name__ == "__main__":
    ns = sys.argv[1:] or list(LAMINAS)
    with Pool(2) as p:
        for n in p.imap_unordered(hacer, ns): print(n, flush=True)
    W = 3; s = Image.new("RGB", (W * 520, -(-len(ns) // W) * 296), (238, 222, 184))
    for i, n in enumerate(ns): im = Image.open(SALIDA / f"{n}.png"); s.paste(im, (i % W * 520, i // W * 296), im)
    s.save("/tmp/laminas.png")
