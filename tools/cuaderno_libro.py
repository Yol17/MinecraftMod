"""El libro: el cuero, las hojas, las solapas, los dibujos a lápiz de los animales.
Los animales salen de los modelos del juego: si cambia un modelo, su dibujo se rehace solo. Lo llama generar_recursos.py."""
import json, math, random, re
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from ver_modelos import Escena, A
from cuaderno_titanes import Bicho, lapiz, ANCHO, ALTO

CHICO = 72      # las miniaturas del casillero
VOLADORES = {"meganeura", "stenodictya", "mazothairos"}
# vistos más de arriba: de costado no se entienden
CHATOS = {"arthropleura", "acantherpestes", "eoscorpius", "arthrolycosa", "eophrynus", "megarachne", "trilobite", "hibbertopterus", "diplocaulus", "amphibamus"}
MITAD = {"nadan": -78, "resto": -58}


class Animal(Bicho):
    def __init__(self, nombre):
        self.geo = json.loads((A / f"geo/entity/{nombre}.geo.json").read_text())["minecraft:geometry"][0]
        self.anim = json.loads((A / f"animations/entity/{nombre}.animation.json").read_text())["animations"]
        t = Image.open(A / f"textures/entity/{nombre}.png").convert("RGBA"); self.tex = np.asarray(t).astype(float); self.k = self.geo["description"]["texture_width"], self.geo["description"]["texture_height"]


def retrato(nombre):
    """El animal quieto, encuadrado solo."""
    b = Animal(nombre); clip = "fly" if "fly" in b.anim else "idle"
    yaw, pitch = (-38, 38) if nombre in VOLADORES else (-52, 34) if nombre in CHATOS else (-74, 10) if "swim" in b.anim and "walk" not in b.anim else (-60, 14)
    def toma(k, c):
        e = Escena(ANCHO * 2, ALTO * 2, k, yaw, pitch, c); e.img[:] = 0; e.img[..., 0] = -1; b.dibuja(e, clip, .3); return e
    k, c = 1.2, np.array((0., 12., 0.))
    for _ in range(4):
        e = toma(k, c); ys, xs = np.nonzero(e.z > -1e8); x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
        c = c + e.r * ((x0 + x1) / 2 - ANCHO) / k - e.u * ((y0 + y1) / 2 - ALTO) / k; k *= min(ANCHO * 1.84 / (x1 - x0 + 1), ALTO * 1.66 / (y1 - y0 + 1))
    return lapiz(toma(k, c), sum(map(ord, nombre)), fondo=max(1, k / 2.6))


def miniatura(im):
    im = im.crop(im.getbbox()); k = min((CHICO - 6) / im.width, (CHICO - 6) / im.height); q = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
    a = np.asarray(q).astype(float).copy(); a[..., 3] = np.clip(a[..., 3] * 1.45, 0, 255); q = Image.fromarray(a.astype("uint8"))
    r = Image.new("RGBA", (CHICO, CHICO), (62, 42, 26, 0)); r.paste(q, ((CHICO - q.width) // 2, (CHICO - q.height) // 2)); return r


def animales():
    pagina = (Path(__file__).resolve().parent.parent / "src/main/java/io/github/yol17/finalera/notebook/Page.java").read_text()
    return re.findall(r"^    ([A-Z_0-9]+)\(Era\.\w+, ModEntities\.(\w+)::get", pagina, re.M)


# ================================================================ el libro
K = 3                       # pixeles de dibujo por cada uno de la pantalla
ANCHO_LIBRO, ALTO_LIBRO = 400, 226
TINTA = (62, 42, 26)


def ruido(w, h, celda, semilla):
    """Manchones suaves entre 0 y 1."""
    v = np.random.default_rng(semilla).random((max(2, h // celda + 2), max(2, w // celda + 2)))
    return np.asarray(Image.fromarray((v * 255).astype("uint8")).resize((w, h), Image.BICUBIC)).astype(float) / 255


def hoja(w, h, semilla, lomo):
    """Una hoja vieja. lomo: de qué lado está cosida, -1 izquierda o 1 derecha."""
    fino = np.random.default_rng(semilla).normal(0, 1, (h, w)); fibra = np.asarray(Image.fromarray(np.clip(fino * 40 + 128, 0, 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1.1))).astype(float) / 255 - .5
    k = .955 + .06 * ruido(w, h, 90, semilla) + .035 * ruido(w, h, 26, semilla + 1) + fibra * .16
    Y, X = np.mgrid[0:h, 0:w]; d = X if lomo < 0 else w - 1 - X; fuera = w - 1 - d
    k *= 1 - .34 * np.exp(-d / 13.) - .10 * np.exp(-d / 48.) + .035 * np.exp(-((d - 78) / 44.) ** 2)      # se hunde en la costura y se levanta después
    canto = np.minimum(np.minimum(Y, h - 1 - Y), fuera) + 9 * (ruido(w, h, 34, semilla + 2) - .5); viejo = np.clip(1 - canto / 34, 0, 1) ** 1.6
    c = np.array((240, 226, 190), float) * k[..., None]; c = c * (1 - viejo[..., None] * .42) + np.array((168, 122, 70)) * viejo[..., None] * .42
    # Manchitas de humedad.
    r = random.Random(semilla)
    for _ in range(26):
        x, y, q = r.uniform(0, w), r.uniform(0, h), r.uniform(1.2, 5); m = np.clip(1 - np.hypot(X - x, Y - y) / q, 0, 1) * r.uniform(.12, .34); c = c * (1 - m[..., None]) + np.array((160, 104, 52)) * m[..., None]
    return c


def anillo(c, x, y, radio, fuerza, semilla):
    """El redondel que dejó una taza."""
    h, w = c.shape[:2]; Y, X = np.mgrid[0:h, 0:w]; a = np.arctan2(Y - y, X - x); d = np.hypot(X - x, Y - y) + 2.4 * np.sin(3 * a + semilla) + 1.2 * np.sin(8 * a)
    m = np.exp(-((d - radio) / 2.6) ** 2) * (.55 + .45 * np.sin(a * 1.5 + semilla)) + .16 * (d < radio) ; m = np.clip(m, 0, 1) * fuerza
    return c * (1 - m[..., None]) + np.array((138, 88, 44)) * m[..., None]


def libro():
    W, H = ANCHO_LIBRO * K, (ALTO_LIBRO + 10) * K; h = ALTO_LIBRO * K; im = np.zeros((H, W, 4)); Y, X = np.mgrid[0:h, 0:W]
    # La tapa: cuero gastado, con costura y cantoneras de cobre.
    n = np.random.default_rng(3).normal(0, 1, (h, W)); grano = np.asarray(Image.fromarray(np.clip(n * 46 + 128, 0, 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1.6))).astype(float) / 255 - .5
    dx, dy = np.gradient(grano)[1], np.gradient(grano)[0]; k = .86 + .26 * ruido(W, h, 80, 8) + (dx + dy) * 5
    borde = np.minimum(np.minimum(X, W - 1 - X), np.minimum(Y, h - 1 - Y)); k *= .72 + .28 * np.clip(borde / 7, 0, 1); k += .22 * np.exp(-((borde - 6) / 3.) ** 2)
    c = np.array((104, 62, 36), float) * k[..., None]; r = 12
    ex, ey = np.maximum(r - np.minimum(X, W - 1 - X), 0), np.maximum(r - np.minimum(Y, h - 1 - Y), 0); a = np.clip(r + .5 - np.hypot(ex, ey), 0, 1) * 255
    im[:h, :, :3] = c; im[:h, :, 3] = a
    img = Image.fromarray(np.clip(im, 0, 255).astype("uint8")); d = ImageDraw.Draw(img); rr = random.Random(4)
    for x in range(48, W - 48, 15):
        for y in (12, h - 13): d.line((x, y, x + 8, y), fill=(44, 26, 16, 255), width=4); d.line((x, y - 1, x + 8, y - 1), fill=(206, 164, 104, 255), width=2)
    for y in range(48, h - 48, 15):
        for x in (12, W - 13): d.line((x, y, x, y + 8), fill=(44, 26, 16, 255), width=4); d.line((x - 1, y, x - 1, y + 8), fill=(206, 164, 104, 255), width=2)
    # El señalador, que asoma por abajo.
    sx = W // 2 + 30; d.polygon([(sx, h - 30), (sx + 20, h - 30), (sx + 21, H - 3), (sx + 10, H - 13), (sx, H - 2)], fill=(128, 40, 30, 255)); d.line((sx + 4, h - 30, sx + 4, H - 8), fill=(160, 62, 46, 255), width=2)
    # El fajo de hojas: varias, cada una un poco más corrida.
    px, py = 8 * K, 7 * K; pw, ph = W - 2 * px, h - 2 * py
    d.rectangle((px - 5, py - 3, px + pw + 4, py + ph + 6), fill=(40, 24, 14, 255))
    for i in range(6, -1, -1):
        v = 214 - i * 9 + rr.randint(-6, 6); d.rectangle((px - 1 + 0 + (0 if i else 0) + i - 6 + 2, py + i * .5, px + pw - i + 3, py + ph - 1 + i * .6), fill=(v, int(v * .9), int(v * .7), 255), outline=(150, 122, 82, 255))
    m = pw // 2; izq = hoja(m, ph, 21, 1); der = hoja(pw - m, ph, 57, -1); izq = anillo(izq, 74, ph - 60, 84, .26, 1.2)
    p = np.concatenate([izq, der], 1); img.paste(Image.fromarray(np.clip(p, 0, 255).astype("uint8")), (px, py))
    d.line((W // 2, py, W // 2, py + ph), fill=(104, 76, 44, 255), width=2)
    for y in range(py + 60, py + ph - 40, 118): d.line((W // 2, y, W // 2, y + 34), fill=(232, 216, 176, 255), width=3); d.line((W // 2 + 2, y, W // 2 + 2, y + 34), fill=(120, 92, 56, 255), width=1)
    # Cantoneras.
    q = 46
    for fx, fy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        P = lambda x, y: (W - 1 - x if fx else x, h - 1 - y if fy else y)
        d.polygon([P(4, 0), P(q, 0), P(q - 8, 15), P(15, q - 8), P(0, q), P(0, 4)], fill=(166, 100, 52, 255), outline=(74, 40, 20, 255)); d.line([P(5, 3), P(q - 6, 3)], fill=(222, 156, 96, 255), width=2); d.line([P(3, 5), P(3, q - 6)], fill=(206, 140, 82, 255), width=2)
        x, y = P(13, 13); d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(226, 172, 112, 255), outline=(80, 44, 22, 255))
    suelta = np.zeros((ph, pw - m, 4)); suelta[..., :3] = hoja(pw - m, ph, 91, -1); suelta[..., 3] = 255
    return img, Image.fromarray(np.clip(suelta, 0, 255).astype("uint8"))


def pieza(w, h, fn, k=4):
    """Una pieza chica, dibujada más grande y achicada para que no quede dentada."""
    im = Image.new("RGBA", (w * k, h * k), (*TINTA, 0)); fn(ImageDraw.Draw(im), k); return im.resize((w, h), Image.LANCZOS)


def piezas():
    R = {}
    def curva(d, ps, w, k, c=(*TINTA, 235)): ps = [(x * k, y * k) for x, y in ps]; d.line(ps, fill=c, width=int(w * k), joint="curve"); [d.ellipse((x - w * k / 2, y - w * k / 2, x + w * k / 2, y + w * k / 2), fill=c) for x, y in (ps[0], ps[-1])]
    # La solapa, clara para teñirla en el juego: papel grueso, con el borde de afuera redondeado.
    def solapa(d, k):
        d.rounded_rectangle((-20 * k, 1 * k, 71 * k, 58 * k), 10 * k, fill=(150, 150, 150, 255)); d.rounded_rectangle((-20 * k, 1 * k, 69 * k, 55 * k), 9 * k, fill=(238, 238, 238, 255)); d.line((0, 5 * k, 60 * k, 5 * k), fill=(255, 255, 255, 255), width=2 * k)
    t = np.asarray(pieza(72, 60, solapa)).astype(float).copy(); t[..., :3] *= (.93 + .1 * ruido(72, 60, 7, 2))[..., None]; t[..., :3] *= np.clip(.62 + np.arange(72) / 26, 0, 1)[None, :, None]; R["tab"] = Image.fromarray(np.clip(t, 0, 255).astype("uint8"))
    # Cinta de papel, translúcida.
    r = random.Random(6); c = Image.new("RGBA", (96, 30), (214, 190, 128, 0)); d = ImageDraw.Draw(c); d.polygon([(3 + r.randint(0, 3), y) for y in range(2, 28, 4)] + [(92 - r.randint(0, 3), y) for y in range(26, 0, -4)], fill=(222, 200, 140, 176))
    for x in range(8, 90, 7): d.line((x, 2, x, 27), fill=(200, 174, 112, 60), width=2)
    R["tape"] = c
    # Tarjeta con sombra: atrás de fotos y muestras. Se estira, así que el borde es parejo.
    s = Image.new("RGBA", (240, 160), (30, 18, 8, 0)); ImageDraw.Draw(s).rectangle((10, 12, 233, 154), fill=(30, 18, 8, 120)); s = s.filter(ImageFilter.GaussianBlur(4)); d = ImageDraw.Draw(s); d.rectangle((6, 5, 231, 149), fill=(250, 244, 226, 255), outline=(206, 190, 154, 255)); R["card"] = s
    # Casillero a mano, y el redondel del elegido.
    def casilla(d, k):
        q = random.Random(12); L = lambda a, b: curva(d, [(a[0] + (b[0] - a[0]) * i / 6 + q.uniform(-.7, .7), a[1] + (b[1] - a[1]) * i / 6 + q.uniform(-.7, .7)) for i in range(7)], 1.7, k, (*TINTA, 120))
        L((3, 5), (68, 4)); L((67, 3), (68, 68)); L((69, 67), (4, 68)); L((4, 69), (5, 3))
    R["cell"] = pieza(72, 72, casilla)
    R["ring"] = pieza(84, 84, lambda d, k: curva(d, [(42 + (37 + 1.6 * math.sin(3 * a) - a * .35) * math.cos(a - 1.9), 42 + (36 + 1.4 * math.cos(2 * a) + a * .3) * math.sin(a - 1.9)) for a in np.linspace(0, 6.9, 60)], 3.2, k, (176, 66, 30, 235)))
    R["arrow"] = pieza(60, 36, lambda d, k: (curva(d, [(4, 22), (16, 17), (30, 16), (53, 18)], 3, k, (*TINTA, 255)), curva(d, [(39, 6), (54, 18), (40, 31)], 3, k, (*TINTA, 255))))
    R["line"] = pieza(480, 12, lambda d, k: curva(d, [(4 + i * 11.8, 6 + 1.5 * math.sin(i / 3.1) + .8 * math.sin(i * 1.7)) for i in range(41)], 2, k, (*TINTA, 170)))
    # Marca de "completo".
    R["done"] = pieza(48, 42, lambda d, k: curva(d, [(5, 23), (12, 28), (17, 36), (25, 20), (43, 4)], 5, k, (84, 128, 50, 240)))
    # Los iconos de las solapas.
    def indice(d, k):
        for i, y in enumerate((14, 25, 36)): curva(d, [(9, y), (10, y)], 4.5, k); curva(d, [(17, y), (40 - i % 2 * 6, y - 1)], 3, k)
    def espiral(d, k):
        curva(d, [(25 + math.cos(a) * (2 + a * 1.32), 25 + math.sin(a) * (2 + a * 1.32)) for a in np.linspace(0, 13.4, 90)], 2.8, k)
        for a in np.linspace(7.6, 13.2, 9): curva(d, [(25 + math.cos(a) * (3 + (a - 6.28) * 1.32), 25 + math.sin(a) * (3 + (a - 6.28) * 1.32)), (25 + math.cos(a) * a * 1.34, 25 + math.sin(a) * a * 1.34)], 1.6, k)
    def helecho(d, k):
        curva(d, [(16, 45), (19, 32), (26, 18), (36, 6)], 2.8, k)
        for i in range(6): t = i / 6; x, y = 17.5 + 15 * t ** 1.2, 37 - 27 * t; L = 13 - 8 * t; curva(d, [(x, y), (x - L * .6, y - L * .7), (x - L, y - L * .45)], 2.4, k); curva(d, [(x, y), (x + L * .7, y - L * .05), (x + L, y + L * .3)], 2.4, k)
    def volcan(d, k): curva(d, [(4, 44), (14, 31), (20, 19), (24, 21), (29, 19), (34, 30), (46, 44), (4, 44)], 2.8, k); curva(d, [(25, 20), (25, 30), (29, 36)], 2.2, k, (176, 66, 30, 255)); curva(d, [(23, 13), (19, 8), (25, 4), (32, 6), (31, 12)], 2.4, k)
    def conifera(d, k):
        curva(d, [(25, 5), (25, 46)], 3, k)
        for i, (y, L) in enumerate(((13, 7), (21, 11), (29, 15), (37, 18))): curva(d, [(25 - L, y + 5), (25, y - 3), (25 + L, y + 5)], 2.6, k)
    def meteoro(d, k): d.ellipse((7 * k, 25 * k, 25 * k, 43 * k), outline=(*TINTA, 240), width=int(2.8 * k)); [curva(d, [(a, b), (a + L, b - L)], 2.6, k, (176, 66, 30, 255)) for a, b, L in ((13, 21, 14), (21, 25, 21), (28, 32, 14))]; curva(d, [(14, 34), (15, 35)], 3, k)
    def garras(d, k): [curva(d, [(10 + 12 * i, 7 + (i % 2) * 2), (14 + 12 * i, 22), (9 + 12 * i, 44 - i * 2)], 4.2 - i * .3, k, (150, 48, 24, 245)) for i in range(3)]
    for n, f in dict(index=indice, story=espiral, carboniferous=helecho, triassic=volcan, jurassic=conifera, cretaceous=meteoro, titans=garras).items(): R["icon_" + n] = pieza(50, 50, f)
    return R


def candado():
    im = Image.new("RGBA", (8, 8))
    for y, fila in enumerate(("..xxxx..", ".x....x.", ".x....x.", "xxxxxxxx", "xxxooxxx", "xxxooxxx", "xxxxxxxx", "xxxxxxxx")):
        for x, q in enumerate(fila):
            if q != ".": im.putpixel((x, y), ((238, 206, 120) if q == "x" else (60, 40, 24)) + (255,))
    return im


def generar(g):
    g = type("G", (), g)
    def guarda(im, n):
        g.save(im, f"gui/notebook/{n}"); g.js(g.ASSETS / f"textures/gui/notebook/{n}.png.mcmeta", {"texture": {"blur": True, "clamp": True}})      # suave al achicarlo
    tapa, suelta = libro(); guarda(tapa, "book"); guarda(suelta, "sheet"); g.save(candado(), "gui/lock")
    for n, im in piezas().items(): guarda(im, n)
    # Las láminas del capítulo 1 y de las eras tardan más: se hacen aparte, con cuaderno_laminas.py.
    for p, e in animales(): im = retrato(e.lower()); guarda(im, "art/" + p.lower()); guarda(miniatura(im), "small/" + p.lower())
    for n, t in (("page", 13.0), ("title", 21.0)):
        g.js(g.ASSETS / f"font/handwriting_{n}.json", {"providers": [{"type": "ttf", "file": f"{g.MOD}:caveat.ttf", "size": t, "oversample": 6.0, "shift": [0.0, 0.5]}, {"type": "reference", "id": "minecraft:include/default"}]})


if __name__ == "__main__":
    import sys
    papel = (238, 222, 184); tapa, suelta = libro(); tapa.save("/tmp/libro.png"); P = piezas()
    s = Image.new("RGB", (900, 100), papel); x = 4
    for n, im in P.items():
        if im.width < 200: s.paste(im, (x, 4), im); x += im.width + 8
    s.save("/tmp/piezas.png")
