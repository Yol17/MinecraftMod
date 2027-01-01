"""Las tres versiones del amonite por fuera, en bloques: recién caído (Carbonífero) y como ruina de piedra (presente).

Las piezas para el juego salen de concha(), que usa ruina.py. Para verlas sueltas: python3 tools/amonite.py salida.json
La forma sale de la espiral de los amonites de verdad: un tubo que se enrosca en un plano y crece siempre en la misma proporción por vuelta.
"""
import base64, io, json, math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image

TEX = Path(__file__).resolve().parent.parent / "src/main/resources/assets/finalera/textures/block"
TAU = math.tau
N = (72, 48, 72)  # x, y, z
PISO = 14  # altura del suelo adentro de la grilla

# ---------------------------------------------------------------- ruido
def _h(i, j, k, s):
    n = (i * 374761393 + j * 668265263 + k * 1274126177 + s * 974634777) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def ruido(x, y, z, s):
    x, y, z = np.broadcast_arrays(np.asarray(x, float), np.asarray(y, float), np.asarray(z, float))
    a, b, c = (np.floor(v).astype(np.int64) for v in (x, y, z)); u, v, w = x - a, y - b, z - c
    u, v, w = (q * q * (3 - 2 * q) for q in (u, v, w)); r = 0
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1): r = r + _h(a + i, b + j, c + k, s) * (u if i else 1 - u) * (v if j else 1 - v) * (w if k else 1 - w)
    return r


def fbm(x, y, z, s, f=.15): return (ruido(x * f, y * f, z * f, s) * .6 + ruido(x * f * 2.1, y * f * 2.1, z * f * 2.1, s + 1) * .28 + ruido(x * f * 4.3, y * f * 4.3, z * f * 4.3, s + 2) * .12)


# ---------------------------------------------------------------- texturas
AT, BRILLO, NOMBRES = [], [], []

def baldosa(n, img, luz=None):
    NOMBRES.append(n); AT.append(np.asarray(img.convert("RGBA")).copy()); BRILLO.append(np.zeros((16, 16, 3), np.uint8) if luz is None else luz)


def pintar(n, tonos, semilla, grano=.10, fino=3.2, extra=None):
    r = random.Random(semilla); im = Image.new("RGBA", (16, 16)); luz = np.zeros((16, 16, 3), np.uint8)
    q = [[ruido(x / fino, y / fino, 0, semilla) * .7 + r.random() * .3 for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16):
            c = tonos[min(len(tonos) - 1, int(q[y][x] * len(tonos)))]; k = 1 + r.uniform(-grano, grano)
            im.putpixel((x, y), tuple(max(0, min(255, int(v * k))) for v in c) + (255,))
    if extra: extra(im, luz, r)
    baldosa(n, im, luz)


def rayas(tono, cada, k=.72):
    def f(im, luz, r):
        for y in range(16):
            for x in range(16):
                if (y + int(round(math.sin(x * TAU / 16)))) % cada == 0: im.putpixel((x, y), tuple(int(v * k) for v in im.getpixel((x, y))[:3]) + (255,))
    return f


def venas(col, cuantas, borde=(26, 20, 20), ancho=1):
    """Rajaduras encendidas, como las de los titanes: centro claro, borde quemado."""
    def f(im, luz, r):
        for _ in range(cuantas):
            x, y, d = r.uniform(0, 16), r.uniform(0, 16), r.uniform(0, TAU)
            for p in range(r.randint(12, 20)):
                X, Y = int(x) % 16, int(y) % 16
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = ((X + a) % 16, (Y + b) % 16)
                    if not luz[q[1], q[0]].any(): im.putpixel(q, borde + (255,))
                c = tuple(min(255, int(v * (1.0 if p % 5 else 1.35))) for v in col)
                im.putpixel((X, Y), c + (255,)); luz[Y, X] = c
                if p % 6 == 5: d += r.uniform(-.8, .8)
                x += math.cos(d); y += math.sin(d)
    return f


def musgo(tonos, parte):
    def f(im, luz, r):
        s = r.randint(0, 999)
        for y in range(16):
            for x in range(16):
                if ruido(x / 6, y / 6, 1, s) * .85 + r.random() * .15 < parte: im.putpixel((x, y), r.choice(tonos) + (255,))
    return f


AMBAR, RAYO, BRASA = (255, 172, 48), (96, 214, 255), (255, 104, 28)
def del_mod(n, archivo=None, luz=False):
    im = Image.open(TEX / f"{archivo or n}.png").convert("RGBA").crop((0, 0, 16, 16)); baldosa(n, im, np.asarray(im)[..., :3].copy() if luz else None)


def texturas():
    MUSGO = [(74, 98, 42), (88, 116, 50), (60, 82, 36)]
    pintar("costra", [(86, 69, 56), (95, 77, 62), (104, 85, 68), (112, 92, 74)], 1, extra=rayas(0, 5, .8))
    pintar("costra_oscura", [(30, 26, 27), (38, 33, 33), (46, 39, 38)], 2, extra=rayas(0, 5, .8))
    pintar("costra_media", [(72, 58, 50), (80, 65, 55), (88, 72, 60)], 90, extra=rayas(0, 5, .84))
    pintar("costilla", [(158, 134, 102), (170, 146, 112), (180, 156, 121), (190, 167, 131)], 3, extra=rayas(0, 4, .82))
    pintar("costilla_gastada", [(112, 92, 72), (130, 108, 84), (150, 126, 98)], 4, extra=rayas(0, 4, .8))
    pintar("costra_musgo", [(86, 69, 56), (95, 77, 62), (104, 85, 68)], 5, extra=musgo(MUSGO, .5))
    pintar("costilla_musgo", [(146, 122, 92), (166, 142, 108), (184, 160, 124)], 6, extra=musgo(MUSGO, .42))
    pintar("irisado", [(104, 134, 130), (122, 146, 124), (152, 134, 108), (146, 114, 116), (118, 106, 134)], 7, .03, 7)
    pintar("nacar_viejo", [(142, 132, 126), (158, 146, 138), (166, 150, 156), (144, 156, 158)], 8, .04, 5)
    pintar("hueco", [(18, 15, 17), (24, 20, 22), (32, 26, 27)], 9)
    for i, (n, c) in enumerate((("ambar", AMBAR), ("rayo", RAYO), ("brasa", BRASA))):
        pintar(f"vena_{n}", [(46, 38, 36), (56, 47, 43), (66, 55, 48)], 20 + i, extra=venas(c, 2))
        pintar(f"vena_{n}_2", [(130, 108, 84), (150, 126, 98), (166, 142, 108)], 30 + i, extra=venas(c, 2, (70, 50, 40)))
        t = [tuple(int(v * k) for v in c) for k in (.62, .8, 1.0)] + [tuple(min(255, int(v * .55 + 130)) for v in c)]
        pintar(f"luz_{n}", t, 40 + i, .05, 4); BRILLO[-1] = AT[-1][..., :3].copy()
    def remaches(im, luz, r):
        for x in range(16):
            for y, k in ((0, 1.25), (1, 1.12), (14, .7), (15, .55)): im.putpixel((x, y), tuple(min(255, int(v * k)) for v in im.getpixel((x, y))[:3]) + (255,))
        for x, y in ((3, 4), (11, 4), (3, 11), (11, 11)):
            im.putpixel((x, y), (250, 186, 136, 255)); im.putpixel((x + 1, y + 1), (92, 48, 32, 255))
    pintar("cobre", [(168, 92, 62), (188, 106, 72), (204, 120, 84)], 50, .06, extra=remaches)
    pintar("cobre_gastado", [(150, 98, 70), (138, 112, 84), (112, 128, 100)], 51, .06, extra=remaches)
    pintar("cobre_verde", [(66, 128, 108), (80, 148, 124), (98, 164, 138)], 52, .06, extra=remaches)
    # Presente: la misma concha hecha piedra.
    pintar("piedra", [(104, 104, 104), (116, 116, 116), (126, 126, 126)], 60, .05)
    pintar("piedra_oscura", [(76, 76, 80), (86, 86, 90), (96, 96, 98)], 61, .05, extra=rayas(0, 5, .84))
    pintar("honda", [(46, 46, 50), (54, 54, 58), (62, 62, 66)], 66, .05)
    pintar("piedra_clara", [(146, 144, 136), (158, 156, 148), (172, 170, 160)], 62, .05, extra=rayas(0, 4, .88))
    pintar("piedra_musgo", [(104, 104, 104), (116, 116, 116), (126, 126, 126)], 63, .05, extra=musgo(MUSGO, .52))
    pintar("clara_musgo", [(146, 144, 136), (158, 156, 148), (172, 170, 160)], 64, .05, extra=musgo(MUSGO, .42))
    pintar("musgo", MUSGO + [(100, 128, 58)], 65, .06)
    # Suelos.
    pintar("barro", [(58, 48, 38), (68, 56, 44), (78, 64, 48)], 70, .07)
    pintar("barro_verde", [(52, 62, 32), (62, 76, 38), (72, 90, 44)], 71, .08)
    del_mod("turba", "peat")
    pintar("tierra", [(110, 78, 54), (126, 90, 62), (142, 104, 74)], 72, .07)
    pintar("pasto", [(84, 128, 52), (96, 144, 60), (108, 156, 68)], 73, .06)
    def costado(im, luz, r):
        for x in range(16):
            for y in range(r.randint(2, 5)): im.putpixel((x, y), r.choice([(84, 128, 52), (96, 144, 60)]) + (255,))
    pintar("pasto_lado", [(110, 78, 54), (126, 90, 62), (142, 104, 74)], 74, .07, extra=costado)
    pintar("agua", [(44, 66, 62), (50, 76, 70), (58, 86, 78)], 75, .03, 5)
    del_mod("puerta", "shell_door", True); BRILLO[-1] = (BRILLO[-1] * .55).astype(np.uint8)
    del_mod("tronco", "lepidodendron_log"); del_mod("tronco_punta", "lepidodendron_log_top")
    for n in ("clathropteris", "horsetail", "tree_fern", "dry_fern", "clubmoss"): del_mod(n)
    def alta(im, luz, r):
        a = np.zeros((16, 16, 4), np.uint8)
        for _ in range(9):
            x = r.randint(1, 14); alto = r.randint(6, 14); d = r.choice((-1, 0, 1))
            for p in range(alto): a[15 - p, max(0, min(15, x + (d if p > alto * .6 else 0)))] = r.choice([(84, 128, 52), (100, 148, 62), (72, 112, 44)]) + (255,)
        im.paste(Image.fromarray(a), (0, 0)); im.putalpha(Image.fromarray(a[..., 3]))
    pintar("pasto_alto", [(0, 0, 0)], 76, extra=alta)
    pintar("remera", [(52, 116, 132), (58, 126, 142)], 80, .03); pintar("piel", [(196, 148, 116), (204, 156, 124)], 81, .03); pintar("jean", [(58, 62, 104), (64, 70, 114)], 82, .03); pintar("pelo", [(60, 42, 30), (70, 50, 36)], 83, .03)


texturas()
ID = {n: i + 1 for i, n in enumerate(NOMBRES)}  # 0 es aire
CRUZ = ["clathropteris", "horsetail", "tree_fern", "dry_fern", "clubmoss", "pasto_alto"]


# ---------------------------------------------------------------- la concha
VERSIONES = {
    # W: cuánto crece por vuelta. alto y ancho: medio tubo, en relación al radio. giro: dónde queda la boca.
    "A": dict(nombre="El varado", R=16.5, W=2.25, alto=.28, ancho=.27, cuad=2.1, vueltas=3.1, costillas=17, relieve=1.1, puas=0, hombro=1.25, hondo=7, inclina=14, rumbo=0, boca=-36, hundido=10.6, luz="ambar", semilla=11,
              roturas=[(128, .35, 4.0), (62, .1, 2.2)], costura=.50, vetas=4),
    "B": dict(nombre="El derrumbado", R=17.5, W=2.3, alto=.285, ancho=.25, cuad=2.2, vueltas=3.1, costillas=12, relieve=1.6, puas=4.2, hombro=1.7, hondo=5, inclina=39, rumbo=0, boca=-62, hundido=8.0, luz="brasa", semilla=23,
              roturas=[(172, .45, 4.0)], costura=.42, vetas=2),
    "C": dict(nombre="El partido", R=14.5, W=2.05, alto=.33, ancho=.50, cuad=2.0, vueltas=3.1, costillas=14, relieve=1.2, puas=0, hombro=1.5, hondo=7, inclina=24, rumbo=0, boca=-38, hundido=8.6, luz="rayo", semilla=37,
              roturas=[(100, .45, 6.4)], costura=.43, vetas=4),
}


def rot(e, g):
    a = math.radians(g); c_, s_ = math.cos(a), math.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c_, -s_], [0, s_, c_]], "y": [[c_, 0, s_], [0, 1, 0], [-s_, 0, c_]], "z": [[c_, -s_, 0], [s_, c_, 0], [0, 0, 1]]}[e])


def es_costilla(v, t, x, w):
    """Costillas: cruzan el lomo y se apagan antes de llegar a la costura entre vueltas. Las vueltas de más adentro son lisas."""
    return (np.cos(t * v["costillas"] + .7 * np.abs(w)) > .05) & (np.arctan2(np.abs(w), x) < 2.0) & (t < TAU * 1.75)


def tubo(v, p):
    """Para cada bloque: vuelta más externa que lo contiene. Devuelve d (1 = superficie), ángulo recorrido desde la boca, vuelta y costado."""
    r = np.hypot(p[0], p[1]); ang = np.arctan2(p[1], p[0]); b0 = math.radians(v["boca"])
    mejor = np.full(r.shape, 9.0); T = np.zeros(r.shape); A_ = np.ones(r.shape); lado = np.zeros(r.shape); rad = np.zeros(r.shape)
    base = np.mod(b0 - ang, TAU)  # la espiral se aleja de la boca en sentido horario
    for n in range(math.ceil(v["vueltas"])):
        t = base + TAU * n; k = v["W"] ** (-t / TAU); Rc = v["R"] * k * (1 - v["alto"]); a = v["R"] * k * v["alto"] * 1.06; b = np.maximum(v["R"] * k * v["ancho"], 2.7)
        c = es_costilla(v, t, (r - Rc) / a, p[2] / b) & (np.arctan2(np.abs(p[2] / b), (r - Rc) / a) < v["hombro"])
        x, w = (r - Rc) / a, p[2] / b; e = v["cuad"]
        q = (np.abs(x) ** e + np.abs(w) ** e) ** (1 / e)
        q = q / (1 + c * np.minimum(v["relieve"] / a, .3))
        q = np.where(t > v["vueltas"] * TAU, 9, q); m = q < mejor
        gana = m
        for M, val in ((mejor, q), (T, t), (A_, a), (lado, w), (rad, x)): M[gana] = np.broadcast_to(val, r.shape)[gana]
    return mejor, T, A_, lado, rad


def punto(v, grados, w):
    """Un punto de la superficie: a tantos grados de la boca (hacia atrás), w de -1 a 1 hacia el costado (1 = cara de adelante)."""
    t = math.radians(grados); an = math.radians(v["boca"]) - t; k = v["W"] ** (-t / TAU); f = math.radians(90 * w)
    r = v["R"] * k * (1 - v["alto"]) + v["R"] * k * v["alto"] * math.cos(f)
    return np.array([r * math.cos(an), r * math.sin(an), v["R"] * k * v["ancho"] * math.sin(f)])


def petrificar(nom, sup, F2, H, v, luz, s):
    X, Y, Z = np.meshgrid(*(np.arange(n) for n in N), indexing="ij")
    def pon(m, n): nom[m] = n
    arriba = np.zeros(N, bool); arriba[:, :-1] = nom[:, 1:] == ""
    # 310 millones de años: el nácar y los brillos se hicieron piedra, faltan pedazos, creció musgo.
    pide = {"costra": "piedra", "costra_media": "piedra", "costra_oscura": "honda", "costilla": "piedra_clara", "costilla_gastada": "piedra_clara", "irisado": "piedra", "nacar_viejo": "piedra_clara", "cobre": "cobre_verde", "barro": "piedra", f"vena_{luz}": "piedra_oscura", f"vena_{luz}_2": "piedra", f"luz_{luz}": "hueco"}
    for a_, b_ in pide.items():
        if a_ == "luz_ambar": pon((nom == a_) & ~sup, b_)
        else: pon(nom == a_, b_)
    comido = np.isin(nom.astype(str), ("piedra", "piedra_oscura", "piedra_clara")) & arriba & (F2 > .55) & (Y > H + 1); pon(comido, "")
    arriba[:, :-1] = nom[:, 1:] == ""; muz = fbm(X, Y, Z, s + 70, .22)
    pon((nom == "piedra_clara") & ((arriba & (muz > .53)) | (muz > .66)), "clara_musgo"); pon(np.isin(nom.astype(str), ("piedra", "piedra_oscura")) & ((arriba & (muz > .50)) | (muz > .63)), "piedra_musgo"); pon((nom == "piedra_musgo") & arriba & (muz > .58), "musgo")


def _pieza(v, nom, dentro, muro, F2, M, cx, cz, ruina, luz, s):
    """La concha sola, lista para apoyar: bloques contados desde el núcleo, que queda a la altura del piso y cuatro detrás de lo que más sobresale."""
    from numpy.lib.stride_tricks import sliding_window_view as vent
    X, Y, Z = np.meshgrid(*(np.arange(n) for n in N), indexing="ij")
    def pon(m, n): nom[m] = n
    b = math.radians(v["boca"]); cen = M @ np.array([math.cos(b), math.sin(b), 0]) * v["R"] * (1 - v["alto"]) + np.array([cx, PISO + v["hundido"], cz])
    F = int(round(cen[1] - 2.3)); z0 = int(round(cen[2])); paso = (np.abs(Z - z0) <= 1) & (Y > F) & (Y <= F + 3)
    labio = int(X[(nom != "") & (np.abs(Z - z0) <= 3) & (Y >= F) & (Y <= F + 4)].max()); puerta = labio - v["hondo"]
    pon(np.isin(nom.astype(str), ("puerta", "luz_ambar")) if ruina else nom == "puerta", "hueco")
    # El pasillo: tres de ancho y tres de alto, con piso de nácar. Detrás de la puerta, macizo.
    pon((nom == "") & dentro & (X <= puerta) & (X >= puerta - 2), "hueco")
    pon((np.abs(Z - z0) <= 2) & (Y > F - 1) & (Y <= F + 4) & (X >= puerta - 1) & (X <= puerta) & (nom == ""), "hueco")
    pon(paso & (X > puerta) & (X <= labio + 2), ""); pon((np.abs(Z - z0) <= 1) & (Y == F) & (X >= puerta) & (X <= labio), "nacar_viejo")
    # Tierra que empujó la caída: atrás y a los costados.
    ocup = ((nom != "") & (Y > F)).any(1); cerca = vent(np.pad(ocup, 4), (9, 9)).mean((2, 3)); hx, hz = X[:, 0, :], Z[:, 0, :]
    alto = 5.2 * cerca * np.clip((z0 - 2 - hz) / 6, 0, 1) + 3.4 * cerca * np.clip((puerta - 2 - hx) / 8, 0, 1) + (fbm(hx, 0, hz, s, .3) - .5) * 1.6 * (cerca > .08)
    alto[hx > puerta - 2] = np.where(np.abs(hz[hx > puerta - 2] - z0) < 5, 0, alto[hx > puerta - 2]); H = F + np.maximum(0, np.rint(alto)).astype(int)[:, None, :]
    if ruina: petrificar(nom, np.zeros(N, bool), F2, H, v, luz, s); pon((np.abs(Z - z0) <= 1) & (Y == F) & (X >= puerta) & (X <= labio), "piedra_clara")
    else:
        arriba = np.zeros(N, bool); arriba[:, :-1] = nom[:, 1:] == ""
        for a_, b_ in (("costra", "costra_musgo"), ("costra_media", "costra_musgo"), ("costilla", "costilla_musgo"), ("costilla_gastada", "costilla_musgo")): pon((nom == a_) & arriba & (F2 > .54), b_)
        for a_ in ("costra", "costra_media", "costilla", "costilla_gastada"): pon((nom == a_) & (Y <= H + 1) & (F2 > .52), "barro")
    pon(paso & (X == puerta), "grieta" if ruina else "puerta"); vac = (nom == "") & (Y > F) & (Y <= H) & ~(paso & (X > puerta)); pon(vac, "monton"); pon(vac & (Y == H), "monton_arriba")
    # Lo que quedó en el aire se saca, y lo muy enterrado no hace falta.
    firme = nom != ""; ok = firme & (Y <= F)
    for _ in range(200):
        m = ok.copy()
        for e in range(3):
            for q in (1, -1): m |= np.roll(ok, q, e)
        m &= firme
        if (m == ok).all(): break
        ok = m
    pon(firme & ~ok, ""); pon(Y < F - 5, "")
    r = {}; ox = int(X[nom != ""].max()) - 4
    for i, y, k in zip(*np.where(nom != "")): r[(int(i) - ox, int(y) - F - 1, int(k) - z0)] = nom[i, y, k]
    return r


def concha(letra, ruina=False):
    """{(x, y, z): material}. "monton" es tierra del lugar; "grieta" no es un bloque: marca por dónde se entra."""
    return armar(letra, ruina, True)


def armar(letra, ruina=False, suelta=False):
    """La maqueta con su paisaje. Con suelta=True, solo la pieza: ver concha()."""
    v = VERSIONES[letra]; s = v["semilla"]; g = np.zeros(N, np.uint8)
    X, Y, Z = np.meshgrid(*(np.arange(n) for n in N), indexing="ij")
    cx, cz = N[0] / 2 - .5, N[2] / 2 - .5
    M = rot("y", v["rumbo"]) @ rot("x", -v["inclina"])
    P = np.stack([X - cx, Y - PISO - v["hundido"], Z - cz]).reshape(3, -1); p = (M.T @ P).reshape(3, *N)
    d, t, a, w, x = tubo(v, p); gr = np.degrees(t); vuelta = (t // TAU).astype(int)
    fino = 1.5 / a; dentro = d < 1; muro = dentro & (d > 1 - fino)
    cost = es_costilla(v, t, x, w); fi = np.arctan2(np.abs(w), x)
    F = fbm(X, Y, Z, s, .16); F2 = fbm(X, Y, Z, s + 40, .3)
    luz = v["luz"]
    luz = v["luz"]; nom = np.full(N, "", object)
    def pon(m, n): nom[m] = n
    pon(muro, "costra"); pon(muro & (F < .40), "costra_media"); pon(muro & cost, "costilla"); pon(muro & cost & (F < .44), "costilla_gastada")
    pon(muro & (t > TAU * 1.75), "costilla_gastada")
    # La costura entre vuelta y vuelta: hundida y oscura, así la espiral se lee de lejos.
    r0 = np.hypot(p[0], p[1]); k = v["W"] ** (-t / TAU); pie = v["R"] * k * (1 - 2 * v["alto"]); junta = dentro & (r0 < pie + np.minimum(1.7, .36 * a + .62)) & (d > .5) & (t < TAU * 1.95)
    pon(junta, "costra_oscura"); F3 = fbm(X, Y, Z, s + 7, .13); pon(junta & (F3 > v["costura"]), f"vena_{luz}"); pon(junta & (F3 > v["costura"] + .07) & (r0 < pie + .75), f"luz_{luz}")
    centro = (r0 < v["R"] * v["W"] ** -v["vueltas"] * 1.2) & (np.abs(p[2]) < 2.6) & ~dentro; pon(centro, "costilla_gastada")
    borde_ext = v["R"] * v["W"] ** (-np.mod(math.radians(v["boca"]) - np.arctan2(p[1], p[0]), TAU) / TAU)
    pon(~dentro & (r0 < borde_ext * .8) & (r0 < v["R"] * .5) & (np.abs(p[2]) < 1.0), "costra_oscura")
    nucleo = dentro & (t > TAU * 1.95) & (d > .3); pon(nucleo, "costilla_gastada"); pon(nucleo & (np.cos(t * 9) > .2), "costilla")
    # Tabiques: las cámaras de adentro. La primera es la de vivienda, vacía: ahí está la entrada.
    vivienda = gr < 78; interior = dentro & ~muro
    tab = interior & ~vivienda & (np.mod(t * 17 / TAU + .25 * np.sin(w * 5), 1) < .17)
    pon(tab, "nacar_viejo")
    aro = dentro & (d < 1 - fino * .72) & (d > 1 - fino * 2.0) & (np.mod(gr + 6, 26) < 26 * .27) & (vuelta == 0)
    pon(aro & ~vivienda, "cobre")
    pon(interior & (nom == "") & ~vivienda, "hueco")
    # Líneas de sutura: en los amonites marcan dónde el tabique toca la concha. Acá la grieta se coló por ellas.
    ph = np.arctan2(w, x); sut = np.mod(t * v["vetas"] / TAU + (.30 * np.sin(4 * ph) + .13 * np.sin(11 * ph)) / 5, 1) - .5
    vena = muro & (np.abs(sut) * TAU / v["vetas"] * r0 < .62) & (gr > 45) & ~junta & (F2 > .47) & (t < TAU * 1.75)
    pon(vena & ~cost, f"vena_{luz}"); pon(vena & cost, f"vena_{luz}_2")
    # Descascarado: se ve el nácar de abajo.
    desc = muro & (F2 > .66) & ~vena & ~cost & ~junta; pon(desc, "irisado")
    borde_boca = muro & (gr < 5); pon(borde_boca, "costilla")
    # Púas: en la punta de cada costilla, sobre los hombros.
    if v["puas"]:
        for i in range(1, int(v["costillas"] * 1.3)):
            gi = i * 360 / v["costillas"]
            if i % 2: continue
            for lado in (.28, -.28):
                q0 = punto(v, gi, lado); k = v["W"] ** (-gi / 360); an = math.radians(v["boca"]) - math.radians(gi)
                dirr = np.array([math.cos(an) * .87, math.sin(an) * .87, .5 if lado > 0 else -.5]); largo = v["puas"] * k ** .6 * 1.0
                for q in np.linspace(-.3, 1, 26):
                    c_ = q0 + dirr * (largo * q + .5); u = M @ c_ + np.array([cx, PISO + v["hundido"], cz]); gordo = 1.15 * (1 - q) + .3
                    for o in np.ndindex(3, 3, 3):
                        e = np.rint(u).astype(int) + np.array(o) - 1
                        if np.linalg.norm(e - u) <= max(gordo, .87 if o == (1, 1, 1) else 0) and all(0 <= e[j] < N[j] for j in range(3)) and nom[tuple(e)] == "": nom[tuple(e)] = "costilla" if q < .75 else "costilla_gastada"
    # Roturas: el cascarón se abrió con la caída.
    for j, (gg, ww, rr) in enumerate(v["roturas"]):
        if ruina: rr *= 1.22
        c0 = punto(v, gg, ww); dist = np.sqrt(((p - c0[:, None, None, None]) ** 2 * np.array([1, 1, 1.0])[:, None, None, None]).sum(0)) + (fbm(X, Y, Z, s + 60 + j, .34) - .5) * rr * 1.5
        ab = dist < rr; pon(ab & (nom != "") & ~aro & ~tab, ""); pon(ab & aro, "cobre")
        prof = dist < rr * .97; fondo = (d < 1 - fino * 2.4) & prof & ~tab & dentro; pon(fondo & (d < .42), f"luz_{luz}")
        labio = (dist >= rr) & (dist < rr + 1.0) & muro; pon(labio & (F2 > .52), f"vena_{luz}"); pon(labio & (F2 <= .52), "costra_oscura")
    # Rajaduras largas y finas que salen de la rotura.
    raj = muro & (gr > 25) & (gr < 330) & (np.abs(ruido(X * .16, Y * .16, Z * .16, s + 90) - .5) < .014) & (F > .46)
    pon(raj, f"vena_{luz}")
    # La boca: hueca, con la entrada al fondo.
    pon(dentro & ~muro & vivienda, "")
    fondo = dentro & ~muro & (gr >= 17) & (gr < 78); pon(fondo, "hueco")
    sup = dentro & ~muro & (gr >= 17) & (gr < 24); pon(sup, "puerta" if not ruina else "luz_ambar")
    pon(muro & (gr < 20) & (d < 1 - fino * .55), "nacar_viejo")
    if suelta: return _pieza(v, nom, dentro, muro, F2, M, cx, cz, ruina, luz, s)
    # Suelo: surco de la caída, cráter y tierra amontonada.
    hx, hz = np.meshgrid(np.arange(N[0]), np.arange(N[2]), indexing="ij"); dx, dz = hx - cx, hz - cz
    amort = .45 if ruina else 1
    h = PISO + (fbm(hx, 0, hz, 5, .09) - .5) * 3.2
    surco = np.exp(-((dz + 1) / (4.2 + v["R"] * v["ancho"] * .5)) ** 2) * np.clip((-dx - 6) / 10, 0, 1); h -= 2.6 * surco * amort
    borde = np.exp(-((np.abs(dz + 1) - 8 - v["R"] * v["ancho"] * .4) / 2.4) ** 2) * np.clip((-dx - 4) / 9, 0, 1); h += 2.0 * borde * amort
    ocup = (nom != "").any(1); ocd = np.array(Image.fromarray((ocup * 255).astype("uint8")).resize(ocup.shape[::-1])) > 0
    from numpy.lib.stride_tricks import sliding_window_view as vent
    cerca = vent(np.pad(ocup, 4), (9, 9)).mean((2, 3)); atras = np.clip(-dz / 7, 0, 1); h += 2.6 * cerca * atras * (1.5 if ruina else 1) + 1.0 * cerca * np.clip(dz / 9, 0, 1) * (ruina * 1.0)
    # Delante de la boca, una rampa.
    pb = M @ punto(v, 0, 0) * .92 + np.array([cx, PISO + v["hundido"], cz]); cen = M @ np.array([math.cos(math.radians(v["boca"])), math.sin(math.radians(v["boca"])), 0]) * v["R"] * (1 - v["alto"]) + np.array([cx, PISO + v["hundido"], cz])
    dr = np.hypot((hx - cen[0] - 2) / 1.6, hz - cen[2]); piso_boca = cen[1] - 2.3
    kb = np.clip(1 - (dr - 2.5) / 4.5, 0, 1) * (hx > cen[0] - 3); h = h * (1 - kb) + np.minimum(h, piso_boca) * kb
    H = np.rint(h).astype(int); suelo = Y <= H[:, None, :]
    adentro = dentro & ~muro
    vacio = nom == ""; tierra = suelo & vacio & ~(adentro & vivienda & (Y > cen[1] - 2.4))
    arr = Y == H[:, None, :]; R1 = fbm(X, Y * 0, Z, 77, .22)
    if ruina: pon(tierra, "tierra"); pon(tierra & arr, "pasto")
    else: pon(tierra, "barro"); pon(tierra & arr & (R1 > .5), "barro_verde"); pon(tierra & arr & (R1 < .40), "turba"); rem = np.exp(-(((np.hypot(dx, dz)) - 17) / 5) ** 2); pon(tierra & arr & ((surco + borde + rem * .5)[:, None, :] * (.6 + R1) > .55), "barro")
    if not ruina: pon((nom == "") & (Y <= PISO - 1) & (Y > H[:, None, :]) & ~dentro & ((dx < -19) | (np.abs(dz) > 20))[:, None, :], "agua")
    # Barro salpicado y musgo donde junta agua.
    arriba = np.zeros(N, bool); arriba[:, :-1] = nom[:, 1:] == ""
    if not ruina:
        for a_, b_ in (("costra", "costra_musgo"), ("costra_media", "costra_musgo"), ("costilla", "costilla_musgo"), ("costilla_gastada", "costilla_musgo")): pon((nom == a_) & arriba & (F2 > .52) & (p[2] < 1.5), b_)
        for a_ in ("costra", "costra_media", "costilla", "costilla_gastada"): pon((nom == a_) & (Y <= H[:, None, :] + 2) & (F2 > .5), "barro")
    else:
        petrificar(nom, sup, F2, H[:, None, :], v, luz, s)
        # Cascotes al pie.
        rc = random.Random(s)
        for _ in range(46):
            an, q = rc.uniform(0, TAU), rc.uniform(10, 24); i, k = int(cx + q * math.cos(an)), int(cz + q * math.sin(an)); y = H[i, k] + 1
            if nom[i, y, k] == "" and not (abs(i - cen[0] - 4) < 5 and abs(k - cen[2]) < 3):
                nom[i, y, k] = rc.choice(("piedra_musgo", "piedra_clara", "clara_musgo"))
                if rc.random() < .4 and i + 1 < N[0] and nom[i + 1, y, k] == "": nom[i + 1, y, k] = "piedra_oscura"
    # Plantas, troncos y alguien para la escala.
    rp = random.Random(s + 5); libre = lambda i, k: nom[i, H[i, k] + 1, k] == "" and nom[i, H[i, k], k] in ("barro", "barro_verde", "turba", "pasto", "tierra")
    camino = lambda i, k: abs(k - cen[2]) < 3 and i > cen[0] - 1 and i < cen[0] + 9
    for _ in range(1000 if not ruina else 900):
        i, k = rp.randrange(N[0]), rp.randrange(N[2])
        if libre(i, k) and not camino(i, k) and (surco[i, k] < .3) and ruido(i * .2, 0, k * .2, 9) > .38: nom[i, H[i, k] + 1, k] = rp.choice(("clathropteris", "horsetail", "clubmoss", "clathropteris")) if not ruina else "pasto_alto"
    if not ruina:
        for i, k in ((9, 14), (18, 7), (56, 9), (62, 18), (5, 24), (40, 4)):
            for y in range(H[i, k] + 1, min(N[1], H[i, k] + rp.randint(22, 32))): nom[i, y, k] = "tronco"
        # Un tronco volteado por el golpe.
        for i in range(10, 27): k = 60; nom[i, H[i, k] + 1, k] = "tronco"
    # Lo que quedó en el aire, sin tocar nada, se saca.
    firme = nom != ""; ok = np.zeros(N, bool); ok[:, 0] = firme[:, 0]; ok |= firme & suelo
    for _ in range(200):
        m = ok.copy()
        for e in range(3):
            for q in (1, -1): m |= np.roll(ok, q, e)
        m &= firme
        if (m == ok).all(): break
        ok = m
    pon(firme & ~ok & ~np.isin(nom.astype(str), CRUZ), "")
    pi, pk = int(cen[0] + 1), int(round(cen[2] + v["R"] * v["ancho"] + 5)); py = H[pi, pk] + 1
    pi = min(pi, N[0] - 4)
    for q in range(4):
        for i in (0, 1):
            if nom[pi, py + q, pk] in CRUZ: nom[pi, py + q, pk] = ""
    for i in range(N[0]):
        pass
    solo = np.vectorize(lambda n: ID[n] if n else 0)(nom).astype(np.uint8)
    # Fuera de un óvalo no hay nada: queda como una maqueta.
    orilla = np.hypot(dx / 35, dz / 35) + (fbm(hx, 0, hz, 3, .3) - .5) * .08 > 1; solo[np.repeat(orilla[:, None, :], N[1], 1)] = 0
    fondo_y = PISO - 5 - (3 * (1 - np.hypot(dx, dz) / 35)).astype(int); solo[Y < fondo_y[:, None, :]] = 0
    v["_medidas"] = tuple(int(np.ptp(np.where(m)[0]) + 1) for m in (muro.any((1, 2)), (muro & (Y > H[:, None, :])).any((0, 2)), muro.any((0, 1))))
    return solo, (pi + .5, float(py), pk + .5)


def comprimir(g):
    """Corridas: cuántos, cuál."""
    f = g.transpose(1, 0, 2).ravel(); c = np.flatnonzero(np.diff(f)) + 1; ini = np.r_[0, c]; largo = np.diff(np.r_[ini, f.size]); s = bytearray()
    for i, l in zip(ini, largo):
        while l > 0: m = min(255, l); s += bytes((m, f[i])); l -= m
    return base64.b64encode(bytes(s)).decode()


def lamina(lista, alfa):
    n = math.ceil(len(lista) / 16); im = np.zeros((n * 16, 256, 4), np.uint8); im[..., 3] = 0 if alfa else 255
    for i, t in enumerate(lista): im[i // 16 * 16:i // 16 * 16 + 16, i % 16 * 16:i % 16 * 16 + 16, :t.shape[2]] = t
    b = io.BytesIO(); Image.fromarray(im).save(b, "PNG"); return "data:image/png;base64," + base64.b64encode(b.getvalue()).decode()


if __name__ == "__main__":
    r = {"n": N, "ids": ID, "cruz": [ID[c] for c in CRUZ], "color": lamina(AT, True), "brillo": lamina(BRILLO, False), "filas": math.ceil(len(AT) / 16), "v": {}}
    for l in VERSIONES:
        for ru in (False, True):
            g, pj = armar(l, ru); r["v"][l + ("r" if ru else "")] = {"g": comprimir(g), "p": pj}
        print(l, VERSIONES[l]["nombre"], "largo, alto a la vista, ancho:", VERSIONES[l]["_medidas"])
    Path(sys.argv[1] if len(sys.argv) > 1 else "amonite.json").write_text(json.dumps(r, separators=(",", ":")))
