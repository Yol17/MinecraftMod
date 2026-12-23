"""Genera texturas, modelos, botines y plantillas de los yacimientos.
Uso, desde la raíz del repo: python3 tools/generar_recursos.py  (necesita Pillow)"""
import gzip, json, math, random, struct
from pathlib import Path
from PIL import Image

MOD = "finalera"
RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets" / MOD, RES / "data" / MOD


def js(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf8")


def save(img, name):
    p = ASSETS / "textures" / f"{name}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


# ---------- objetos ----------
PAL = {".": (0, 0, 0, 0), "d": (92, 72, 50, 255), "m": (166, 139, 98, 255),
       "b": (212, 190, 148, 255), "w": (238, 224, 190, 255), "k": (48, 36, 26, 255),
       "1": (122, 58, 10, 255), "2": (201, 108, 20, 255),
       "3": (240, 160, 40, 255), "4": (255, 228, 150, 255), "5": (74, 36, 14, 255), "g": (122, 146, 74, 255), "G": (196, 220, 120, 255)}
ITEMS = {
"amber": """
................
......1111......
....11222211....
...1223333221...
...1233443321...
..122344333221..
..123333333321..
..123333533321..
..123335553321..
..123333533221..
..122333333221..
...1223333221...
...1122222211...
....1112211.....
......111.......
................""",
"gasparinisaura_skull": """
................
................
.....ddddd......
...ddbwwwbdd....
..dbwwwwwwwbd...
.dbwwkkkwwwwbd..
.dbwkkkkwwwwwbd.
.dbwwkkkwwwbkbbd
.dbbwwwwwwwwwbbd
.ddmbbwwbbbbbmd.
..dkdmmdkdkdkd..
...dmddddddd....
...dbwbbbbbbd...
....dmbbbbmd....
.....dddddd.....
................""",
"gasparinisaura_spine": """
................
............ddd.
...........dbwbd
.........ddbwbbd
........dbwbbmd.
.......dbwbbmdd.
.....ddbbbmddwd.
....dbwbbmddbd..
...dbwbbmdwdd...
.ddbbbmddbd.....
dbwbbmddwd......
dbbbmddbd.......
dbbmd.dd........
.ddd............
................
................""",
"gasparinisaura_ribs": """
................
.dddddddddddddd.
dbwwbwwbwwbwwbbd
.dbdddbdddbddbd.
.dwd.dwd.dwd.dwd
.dwd.dwd.dwd.dwd
.dbd.dbd.dbd.dbd
.dbd.dbd.dbd.dbd
.dbd.dbd.dbd.dbd
.dmbddmbddmbddbd
..dmbddmbddmbdd.
...dmd.dmd.dmd..
....d...d...d...
................
................
................""",
"gasparinisaura_leg": """
..ddd...........
.dbwbdd.........
.dwwwwbd........
.dbwwwbd........
..dbwwbmd.......
...dbwbmd.......
....dbwbmd......
.....dbbmd......
....dbwbd.......
...dbwbd........
...dbbd.........
...dbmd.........
..dbbmddddd.....
..dbwwwbbwbdd...
...dmmdmmddmd...
....dd.dd..d....""",
"gasparinisaura_tail": """
................
................
.dd.............
dbwdd...........
dbwwbdd.........
dbbwdwbdd.......
.dmbdbwbdd......
..ddmdbwdbd.....
....ddmbdwbd....
......ddmdbbd...
........ddmdbd..
..........dddbd.
............dmbd
.............ddd
................
................""",
"gasparinisaura_dna": """
................
.....dddddd.....
.....dmmmmd.....
......dwwd......
......dwwd......
.....dw..wd.....
.....dgg.gd.....
.....dgGGgd.....
.....dGggGd.....
.....dgGGgd.....
.....dGggGd.....
.....dgGGgd.....
.....dggggd.....
......dddd......
................
................""",
"gasparinisaura_egg": """
................
................
......dddd......
.....dwwwbd.....
....dwwwwbbd....
....dwgwwwbd....
...dwwwwgwbbd...
...dwwwwwwbbd...
...dwgwwwgbmd...
...dwwwwwwbmd...
...dbwwgwbbmd...
....dbwwbbmd....
....dbbbbmmd....
.....dmmmmd.....
......dddd......
................""",
"growth_serum": """
................
......dddd......
......dmmd......
......dwwd......
......dwwd......
......dwwd......
.....dwwwwd.....
....dw.GG.wd....
...dwGGGGGGwd...
...dGGGwGGGGd...
...dGGwwwGGGd...
...dgGGwGGGgd...
...dgGGwGGGgd...
....dggggggd....
.....dddddd.....
................""",
"plaster": """
................
................
.....dddddd.....
...ddwwwwwwdd...
..dwwwwwwwwwwd..
..dwwbwwwwbwwd..
..ddwwwwwwwwdd..
..dbddddddddbd..
..dbbbbbbbbbmd..
..dbbbbbbbbbmd..
..dbbbbbbbbmmd..
...dbbbbbbbmd...
...dbbbbbbmmd...
....dddddddd....
................
................""",
"plastered_fossil": """
................
................
......dddddd....
....ddwwwwwwd...
...dwwwwwbwwwd..
..dwwbwwwwwwwwd.
..dwwwwwwwwbwwd.
.dwwwwwbwwwwwbd.
.dwbwwwwwwwwbbd.
.dwwwwwwwwbwbd..
.dbwwwbwwwwbbd..
..dbbwwwwbbbd...
...ddbbbbbdd....
.....ddddd......
................
................""",
"bone_fragment": """
................
................
.....dd.........
....dbwd........
....dbwbd.......
.....dbbd..dd...
......ddd.dbwd..
.........dbwbd..
...ddd...dbbd...
..dbwbd...dd....
..dbbwbd........
...ddbbd..dd....
.....dd..dbwd...
.........dbbd...
..........dd....
................""",
}
ESPECIES = ["gasparinisaura", "amargasaurus", "carnotaurus"]
ITEMS["amargasaurus_skull"] = """
................
..........dd....
..dd..dd.dwwd...
.dwwd.dwddwbd...
.dwbd.dwbdwbd...
..dbd.dwbdbd....
..dddddddddddd..
.ddwwwwwwwwwwbd.
dbwwwwwkkwwwwwbd
dwwwwwwkkwwwwbbd
dbwwkwwwwwwwbbd.
.dbbwwwwbbbbbd..
..dkdkdkddmmd...
..dbbbbbbbbd....
...dddddddd.....
................"""
ITEMS["carnotaurus_skull"] = """
................
.........dd.....
........dkkd....
.......dkkkd....
......ddkkdd....
...dddwwbbwwdd..
..dbwwwwwwwwwbd.
.dbwwwwwkkkwwwbd
.dbwkwwwkkkwwwbd
.dbwwwwwwwwwwbbd
.dbbbbbwwwwbbbd.
.dwkwkwkwbbbmd..
..d.d.d.ddmmd...
.dwdwdwdwbbmd...
..dbbbbbbbbd....
...dddddddd....."""
# Las demás piezas comparten dibujo, con el tono del hueso de cada especie.
TONOS = {"amargasaurus": (.86, .94, 1.0), "carnotaurus": (1.0, .84, .72)}
VERDES = {"amargasaurus": {"g": (92, 120, 140, 255), "G": (214, 112, 60, 255)}, "carnotaurus": {"g": (150, 72, 48, 255), "G": (230, 140, 90, 255)}}
PALETAS = {}
for e, tono in TONOS.items():
    pal = {k: (*(int(v * t) for v, t in zip(q[:3], tono)), q[3]) if k in "mbw" else q for k, q in PAL.items()} | VERDES[e]
    for pieza in ("skull", "spine", "ribs", "leg", "tail", "dna", "egg"):
        ITEMS.setdefault(f"{e}_{pieza}", ITEMS[f"gasparinisaura_{pieza}"]); PALETAS[f"{e}_{pieza}"] = pal
for name, art in ITEMS.items():
    rows = art.split()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            img.putpixel((x, y), PALETAS.get(name, PAL)[c])
    save(img, f"item/{name}")
    js(ASSETS / f"models/item/{name}.json",
       {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})

# ---------- texturas de bloques ----------
def ruido(semilla, escala):
    """Manchas suaves que se repiten sin costura."""
    r = random.Random(semilla)
    n = 16 // escala
    g = [[r.random() for _ in range(n)] for _ in range(n)]
    def v(x, y):
        fx, fy = x / escala, y / escala
        i, j = int(fx), int(fy)
        u, w = fx - i, fy - j
        u, w = u * u * (3 - 2 * u), w * w * (3 - 2 * w)
        p = lambda a, c: g[(j + c) % n][(i + a) % n]
        return (p(0, 0) * (1 - u) + p(1, 0) * u) * (1 - w) + (p(0, 1) * (1 - u) + p(1, 1) * u) * w
    return v


def textura(nombre, paleta, semilla, grano, piedras=()):
    a, b, r = ruido(semilla, 8), ruido(semilla + 1, 4), random.Random(semilla + 2)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            t = .45 * a(x, y) + .35 * b(x, y) + .1 + grano * (r.random() - .5)
            img.putpixel((x, y), paleta[max(0, min(len(paleta) - 1, int(t * len(paleta))))] + (255,))
    for x, y in piedras:
        img.putpixel((x, y), (192, 178, 150, 255))
        img.putpixel(((x + 1) % 16, y), (178, 163, 134, 255))
        img.putpixel((x, (y + 1) % 16), (126, 110, 88, 255))
        img.putpixel(((x + 1) % 16, (y + 1) % 16), (126, 110, 88, 255))
    save(img, f"block/{nombre}")
    return img


textura("sediment", [(134, 116, 90), (148, 130, 102), (160, 142, 112), (171, 153, 122), (182, 165, 134)], 21, .55,
        [(3, 4), (11, 12)])
hueso = textura("fossil_bone", [(196, 176, 136), (212, 193, 152), (224, 207, 168), (233, 218, 182)], 31, .4)
for x, y in [(3, 0), (3, 1), (4, 2), (4, 3), (5, 4), (4, 5), (3, 6), (3, 7), (2, 8), (3, 9), (4, 10), (4, 11), (5, 12),
             (6, 13), (6, 14), (5, 15), (6, 5), (7, 6), (8, 6), (9, 7), (10, 8), (11, 8), (12, 7), (13, 7), (14, 6),
             (15, 6), (10, 9), (10, 10), (11, 11), (11, 12), (12, 13), (12, 14), (0, 7), (1, 8), (11, 2), (12, 3), (12, 4)]:
    hueso.putpixel((x, y), (84, 66, 46, 255))
save(hueso, "block/fossil_bone_cracked")
textura("fossil_dark", [(52, 40, 30), (62, 48, 36), (70, 56, 42)], 41, .4)
textura("plaster_wet", [(176, 176, 170), (186, 186, 180), (196, 196, 190)], 51, .5)
textura("plaster_dry", [(222, 222, 216), (232, 232, 227), (242, 242, 238)], 51, .5)
mesa = Image.new("RGBA", (16, 16))
rm = random.Random(5)
for y in range(16):
    for x in range(16):
        c = (108, 78, 48) if y % 4 == 3 else rm.choice([(142, 106, 66), (150, 112, 70), (136, 100, 62)])
        mesa.putpixel((x, y), c + (255,))
save(mesa, "block/preparation_table_side")
arriba = mesa.copy()
for y in range(2, 14):
    for x in range(2, 14):
        arriba.putpixel((x, y), rm.choice([(196, 188, 170), (204, 197, 180), (188, 180, 160)]) + (255,))
for x, y in [(4, 5), (5, 5), (6, 5), (7, 6), (8, 6), (5, 10), (6, 10), (7, 10)]:
    arriba.putpixel((x, y), (233, 218, 182, 255))
for i in range(5): arriba.putpixel((10, 4 + i), (120, 120, 128, 255))
save(arriba, "block/preparation_table_top")


# ---------- modelos de bloques ----------
CARAS = ["down", "up", "north", "south", "west", "east"]


def caja(a, b, t="hueso"):
    return {"from": list(a), "to": list(b), "faces": {f: {"texture": f"#{t}"} for f in CARAS}}


def espejo(cajas):
    """Duplica del otro lado del eje del cuerpo (z = 8)."""
    return cajas + [caja((a[0], a[1], 16 - b[2]), (b[0], b[1], 16 - a[2])) for c in cajas
                    for a, b in [(c["from"], c["to"])]]


def vertebras(desde, hasta, paso=3):
    r = []
    for x in range(desde, hasta, paso):
        r += [caja((x, 2, 6.75), (x + 2, 4.5, 9.25)), caja((x + .5, 4.5, 7.5), (x + 1.5, 6.5, 8.5))]
    return r


# La cabeza apunta a -x y el eje del cuerpo pasa por z = 8, así las piezas vecinas se continúan.
PIEZAS = {
    "skull": [caja((6, 2, 5), (12, 7.5, 11)), caja((3, 2, 5.5), (6, 6, 10.5)), caja((1, 2, 6.5), (3, 4.5, 9.5)),
              caja((2, 1, 6), (9, 2, 10)), caja((12, 3, 6), (13, 6.5, 10))]
             + [caja((7, 4, 4.9), (9.5, 6.5, 11.1), "oscuro"), caja((3.6, 4, 5.4), (4.6, 5, 10.6), "oscuro")]
             + vertebras(13, 16),
    "spine": vertebras(0, 16) + espejo([caja((9, 2, 4), (11, 5, 6)), caja((10, 1, 2), (11.5, 2.5, 5)),
                                       caja((7, 1, 1.5), (10, 2, 2.7))]),
    "ribs": vertebras(0, 16) + espejo([c for x in (1, 4, 7, 10, 13) for c in
                                      (caja((x, 5, 4), (x + 1, 6, 7)), caja((x, 3, 3), (x + 1, 5.5, 4)),
                                       caja((x, 1, 2.2), (x + 1, 3.5, 3.2)))]),
    "leg": vertebras(0, 16) + espejo([caja((3, 3, 5), (10, 5.5, 6.75)), caja((5, 2, 1.5), (7.5, 4.5, 5)),
                                     caja((7, 1.5, 1), (13, 3.2, 2.6)), caja((12, 1, 1), (13.5, 2.2, 4.5)),
                                     caja((10.5, 1, 4), (13, 1.8, 5))]),
    "tail": [caja((x, 2, 8 - w), (x + 2, 2 + h, 8 + w)) for x, w, h in
             ((0, 1.25, 2.5), (3, 1.1, 2.2), (6, .9, 1.9), (9, .7, 1.5), (12, .5, 1.2), (14.5, .35, .9))],
}
def vertebras_grandes(paso=4, alto=3.5, espina=0, desde=0, hasta=16):
    """Vértebras robustas; con "espina" llevan el par de púas largas del Amargasaurus."""
    r = []
    for x in range(desde, hasta, paso):
        r.append(caja((x, 1.5, 6), (x + paso - 1, 1.5 + alto, 10)))
        if espina: r += espejo([caja((x + .8, 1.5 + alto, 6.4), (x + 1.8, 1.5 + alto + espina, 7.4))])
        else: r.append(caja((x + 1, 1.5 + alto, 7.4), (x + 2, 3.2 + alto, 8.6)))
    return r


def costillas(xs, ancho):
    return espejo([q for x in xs for q in (caja((x, 5, 3), (x + 1.2, 6.2, 6)), caja((x, 3, ancho), (x + 1.2, 5.6, 3)),
                                           caja((x, 1, ancho - .8), (x + 1.2, 3.4, ancho + .3)))])


ESQUELETOS = {
    "gasparinisaura": PIEZAS,
    "amargasaurus": {
        "skull": [caja((6, 2, 5), (12, 6.5, 11)), caja((2, 1.5, 5.5), (6, 4.5, 10.5)), caja((1, 1, 6), (10, 2, 10)),
                  caja((7.5, 3.5, 4.9), (9.5, 5.5, 11.1), "oscuro"), caja((3, 3, 5.4), (4.2, 4, 10.6), "oscuro")]
                 + vertebras_grandes(4, 3.2, 3.5, 12, 16),
        "spine": vertebras_grandes(4, 3.2, 5),
        "ribs": vertebras_grandes(4, 4, 2.5) + costillas((1, 4.5, 8, 11.5, 14.5), 1.2)
                + espejo([caja((2, 1, .4), (4.5, 3, 5)), caja((4, 1, .2), (9, 2.4, 2))]),
        "leg": vertebras_grandes(4, 4) + espejo([caja((2, 2.5, 3.5), (12, 6, 6)), caja((4, 1, .5), (7.5, 4.5, 4)),
                                                caja((7, 1, .2), (14, 3.4, 2.6)), caja((13, 1, .2), (15.5, 2.4, 4))]),
        "tail": [caja((x, 1.5, 8 - w), (x + 3, 1.5 + h, 8 + w)) for x, w, h in ((0, 2, 3.6), (4, 1.7, 3), (8, 1.3, 2.5), (12, .9, 2))]
                + [caja((x + 1, 1.5 + h, 7.5), (x + 2, 3 + h, 8.5)) for x, h in ((0, 3.6), (4, 3), (8, 2.5))],
    },
    "carnotaurus": {
        "skull": [caja((5, 2.5, 4.5), (12, 8.5, 11.5)), caja((1, 2.5, 5), (5, 7, 11)), caja((1, 1, 5.5), (11, 2, 10.5)),
                  caja((1.4, 2, 5.3), (7, 2.6, 10.7)), caja((7.5, 5, 4.4), (10, 7.3, 11.6), "oscuro"),
                  caja((3, 4, 4.9), (4.8, 5.8, 11.1), "oscuro")]
                 + espejo([caja((8, 8, 2.8), (10, 9.8, 5)), caja((8.4, 9.2, 1.6), (9.6, 10.6, 3.2))]) + vertebras_grandes(4, 4, 0, 12, 16),
        "spine": vertebras_grandes(4, 4.4) + espejo([caja((8, 1.5, 3.5), (12, 5, 6)), caja((9, 1, 2.4), (10.4, 2.2, 3.8)),
                                                    caja((8.2, 1, 1.8), (9.4, 1.8, 2.8))]),
        "ribs": vertebras_grandes(4, 4.6) + costillas((.5, 3.7, 6.9, 10.1, 13.3), 1.6),
        "leg": vertebras_grandes(4, 4.6) + espejo([caja((2, 3, 3.5), (12, 7.5, 6)), caja((4, 1.5, .8), (8, 5, 4)),
                                                  caja((7, 1, .4), (15, 3.6, 2.8)), caja((13.5, 1, .4), (15.5, 2.4, 5))]),
        "tail": [caja((x, 1.5, 8 - w), (x + 3, 1.5 + h, 8 + w)) for x, w, h in ((0, 1.8, 4.4), (4, 1.5, 3.8), (8, 1.2, 3), (12, .8, 2.2))]
                + espejo([caja((x + .5, 3, 5.2 + x * .1), (x + 2, 4, 7)) for x in (0, 4, 8)]),
    },
}
ESCOMBRO = [caja((3, 1.5, 4), (6, 3.5, 6)), caja((8, 1.5, 3), (10, 3, 6)), caja((10, 1.5, 9), (13, 3.5, 11)),
            caja((5, 1.5, 9), (7, 3, 13)), caja((7, 1.5, 7), (9, 4, 8.5)), caja((2, 1.5, 11), (3.5, 2.8, 12.5))]
PASO = {"gasparinisaura": 1, "amargasaurus": 2, "carnotaurus": 2}


def agrandar(cajas):
    """Duplica una pieza alrededor del centro del bloque, para esqueletos de tamaño real."""
    r = []
    for q in cajas:
        a, b = ([(p[0] - 8) * 2 + 8, 1 + (p[1] - 1) * 2, (p[2] - 8) * 2 + 8] for p in (q["from"], q["to"]))
        assert min(a) >= -16 and max(b) <= 32, "La pieza se pasa del límite de Minecraft"
        w, h, d = (min(16, b[i] - a[i]) for i in range(3))
        medida = {"up": (w, d), "down": (w, d), "north": (w, h), "south": (w, h), "west": (d, h), "east": (d, h)}
        r.append({"from": a, "to": b, "faces": {f: {**t, "uv": [0, 0, *medida[f]]} for f, t in q["faces"].items()}})
    return r


ESQUELETOS = {e: {n: agrandar(q) if PASO[e] == 2 else q for n, q in ps.items()} for e, ps in ESQUELETOS.items()}
TEX = lambda h: {"hueso": f"{MOD}:block/{h}", "oscuro": f"{MOD}:block/fossil_dark", "particle": f"{MOD}:block/{h}"}
for especie, n, cajas in [(e, n, q) for e, ps in ESQUELETOS.items() for n, q in ps.items()]:
    for sufijo, h in (("", "fossil_bone"), ("_cracked", "fossil_bone_cracked")):
        js(ASSETS / f"models/block/fossil/{especie}_{n}{sufijo}.json",
           {"parent": "minecraft:block/block", "textures": TEX(h), "elements": cajas,
            **({"ambientocclusion": False} if PASO[especie] == 2 else {})})
js(ASSETS / "models/block/fossil/broken.json",
   {"parent": "minecraft:block/block", "textures": TEX("fossil_bone_cracked"), "elements": ESCOMBRO})


def capa(nombre, alto):
    js(ASSETS / f"models/block/{nombre}.json",
       {"parent": "minecraft:block/block", "textures": {"t": f"{MOD}:block/sediment", "particle": f"{MOD}:block/sediment"},
        "elements": [{"from": [0, 0, 0], "to": [16, alto, 16], "faces":
                      {f: {"texture": "#t", **({} if f == "up" and alto < 16 else {"cullface": f})} for f in CARAS}}]})


capa("sediment", 16)
capa("loose_sediment", 3)
js(ASSETS / "blockstates/loose_sediment.json", {"variants": {"": {"model": f"{MOD}:block/loose_sediment"}}})
ALTOS = [2, 3.1, 4.1]
for i, alto in enumerate(ALTOS): capa(f"fossil/cover_{i}", alto)
for e in ("wet", "dry"):
    js(ASSETS / f"models/block/fossil/plaster_{e}.json",
       {"parent": "minecraft:block/block", "textures": {"y": f"{MOD}:block/plaster_{e}", "particle": f"{MOD}:block/plaster_{e}"},
        "elements": [caja((0, 1, 3), (16, 7, 13), "y"), caja((1, 2, 1), (15, 5, 15), "y"), caja((2, 7, 5), (14, 8.5, 11), "y")]})
js(ASSETS / "blockstates/sediment.json", {"variants": {"": {"model": f"{MOD}:block/sediment"}}})
for especie in ESPECIES:
    partes = [{"when": {"cover": str(i)}, "apply": {"model": f"{MOD}:block/fossil/cover_{i}"}} for i in range(len(ALTOS))]
    for f, giro in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        ap = lambda m: {"model": f"{MOD}:block/fossil/{m}", **({"y": giro} if giro else {})}
        for n in PIEZAS:
            for est, suf in (("intact", ""), ("cracked", "_cracked")):
                partes.append({"when": {"facing": f, "bone": n, "condition": est, "plaster": "none"}, "apply": ap(f"{especie}_{n}{suf}")})
        partes.append({"when": {"facing": f, "condition": "broken", "plaster": "none"}, "apply": ap("broken")})
        for e in ("wet", "dry"):
            partes.append({"when": {"facing": f, "plaster": e}, "apply": ap(f"plaster_{e}")})
    js(ASSETS / f"blockstates/{especie}_fossil.json", {"multipart": partes})
js(ASSETS / "models/item/sediment.json", {"parent": f"{MOD}:block/sediment"})
js(ASSETS / "models/block/preparation_table.json",
   {"parent": "minecraft:block/block",
    "textures": {"l": f"{MOD}:block/preparation_table_side", "a": f"{MOD}:block/preparation_table_top",
                 "particle": f"{MOD}:block/preparation_table_side"},
    "elements": [{"from": [0, 11, 0], "to": [16, 15, 16],
                  "faces": {f: {"texture": "#a" if f == "up" else "#l"} for f in CARAS}}]
                + [caja((x, 0, z), (x + 3, 11, z + 3), "l") for x in (1, 12) for z in (1, 12)]
                + [caja((4, 4, 2), (12, 6, 3.5), "l"), caja((4, 4, 12.5), (12, 6, 14), "l")]})
js(ASSETS / "models/item/preparation_table.json", {"parent": f"{MOD}:block/preparation_table"})
js(ASSETS / "blockstates/preparation_table.json", {"variants": {"": {"model": f"{MOD}:block/preparation_table"}}})

# ---------- laboratorio ----------
textura("machine_dim", [(88, 62, 40), (100, 72, 46), (112, 82, 54)], 71, .3)
textura("clay_basin", [(150, 86, 58), (162, 95, 65), (174, 104, 72)], 81, .4)
textura("straw", [(176, 140, 58), (198, 162, 74), (216, 182, 94), (230, 200, 116)], 91, .9)
textura("dino_egg", [(196, 182, 136), (222, 210, 170), (236, 226, 192), (142, 158, 96)], 95, .7)
def animada(nombre, cuadros, ticks):
    """Textura con movimiento: los cuadros van uno debajo del otro."""
    img = Image.new("RGBA", (16, 16 * len(cuadros)))
    for i, c in enumerate(cuadros): img.paste(c, (0, 16 * i))
    save(img, f"block/{nombre}")
    js(ASSETS / f"textures/block/{nombre}.png.mcmeta", {"animation": {"frametime": ticks, "interpolate": False}})


def pantalla(fase, prendida):
    fondo = (14, 38, 30) if prendida else (20, 26, 26)
    a, b, puente = ((120, 250, 150), (90, 200, 250), (46, 110, 84)) if prendida else ((44, 74, 58), (40, 64, 76), (30, 44, 40))
    img = Image.new("RGBA", (16, 16), (60, 66, 70, 255))
    for y in range(3, 13):
        for x in range(1, 15): img.putpixel((x, y), fondo + (255,))
    for x in range(1, 15):
        s = math.sin((x + fase) * math.pi / 4)
        y1, y2 = round(7.5 + 3.4 * s), round(7.5 - 3.4 * s)
        if x % 2 == 0:
            for y in range(min(y1, y2) + 1, max(y1, y2)): img.putpixel((x, y), puente + (255,))
        img.putpixel((x, y1), a + (255,)); img.putpixel((x, y2), b + (255,))
    return img


def liquido(fase):
    img = Image.new("RGBA", (16, 16)); pal = [(196, 108, 24), (222, 136, 36), (240, 164, 54)]
    r = random.Random(12); grano = [[r.uniform(.6, 1) for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            v = .5 + .5 * math.sin(x * math.pi / 4 + (y + fase * 2) * math.pi / 8)
            img.putpixel((x, y), pal[min(2, int(3 * v * grano[y][x]))] + (255,))
    for _ in range(9): img.putpixel((r.randrange(16), (r.randrange(16) - fase * 2) % 16), (255, 232, 160, 255))
    return img


def chapa(nombre, base, remaches=True):
    r = random.Random(63); img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = 1 + (r.random() - .5) * .07 + (.12 if 0 in (x, y) else -.16 if 15 in (x, y) else 0)
            img.putpixel((x, y), tuple(int(min(255, v * k)) for v in base) + (255,))
    if remaches:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            img.putpixel((x, y), tuple(int(v * 1.3) for v in base) + (255,))
            img.putpixel((x, y + 1), tuple(int(v * .65) for v in base) + (255,))
    save(img, f"block/{nombre}")


chapa("machine_metal", (172, 176, 174)); chapa("machine_dark", (74, 80, 86)); chapa("machine_brass", (176, 132, 66), False)
save(pantalla(0, False), "block/dna_screen")
animada("dna_screen_on", [pantalla(i, True) for i in range(8)], 3)
animada("machine_amber", [liquido(i) for i in range(8)], 4)
vidrio = Image.new("RGBA", (16, 16), (200, 226, 230, 46))
for i in range(16):
    for q in ((i, 0), (i, 15), (0, i), (15, i)): vidrio.putpixel(q, (226, 240, 242, 150))
for i in range(3, 9): vidrio.putpixel((12 - i, i), (255, 255, 255, 150))
save(vidrio, "block/machine_glass")
rejilla = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16): rejilla.putpixel((x, y), ((44, 48, 52) if y % 3 == 1 else (92, 98, 104)) + (255,))
save(rejilla, "block/machine_vent")
for n, c in (("light_red", (190, 60, 44)), ("light_green", (110, 230, 110)), ("dna_vial", (132, 196, 84))):
    save(Image.new("RGBA", (16, 16), c + (255,)), f"block/{n}")


def tapa(a, b, t, cara, uv=(0, 0, 16, 16)):
    """Una sola cara con la textura completa, como una calcomanía apenas despegada."""
    return {"from": list(a), "to": list(b), "faces": {cara: {"texture": f"#{t}", "uv": list(uv)}}}


for suf, liq, pant, foco in (("", "machine_dim", "dna_screen", "light_red"), ("_on", "machine_amber", "dna_screen_on", "light_green")):
    piezas = [
        # base, patas y gabinete
        *[caja((x, 0, z), (x + 3, 1, z + 3), "d") for x in (0, 13) for z in (1, 13)],
        caja((0, 1, 1), (16, 2.5, 16), "d"), caja((.5, 2.5, 4), (15.5, 8, 15.5), "m"), caja((0, 8, 3.5), (16, 9, 16), "d"),
        # consola del frente, con pantalla y botones
        caja((1, 2.5, 1.5), (15, 7, 4), "m"), tapa((6, 2.9, 1.45), (14.4, 6.7, 1.45), "p", "north", (0, 2, 16, 14)),
        caja((1.8, 5.3, 1), (3, 6.4, 1.5), "f"), caja((3.7, 5.3, 1), (4.9, 6.4, 1.5), "b"),
        caja((1.8, 3.2, 1), (4.9, 4.6, 1.5), "d"),
        # ventilación a los costados
        tapa((.45, 3.2, 6), (.45, 7.4, 13.5), "r", "west"), tapa((15.55, 3.2, 6), (15.55, 7.4, 13.5), "r", "east"),
        # tanque: aros de bronce, líquido y tapa
        caja((7.5, 9, 5.5), (15, 9.8, 13), "b"), caja((8.4, 9.8, 6.4), (14.1, 13.4, 12.1), "l"),
        caja((7.5, 14.6, 5.5), (15, 15.4, 13), "b"), caja((9.5, 15.4, 7.5), (13, 16, 11), "d"),
        # columna del cabezal, con caño hasta el tanque
        caja((1.5, 9, 9), (5.5, 13.5, 13.5), "m"), caja((1, 13.5, 8.5), (6, 14.5, 14), "d"),
        tapa((2, 9.6, 8.95), (5, 12.8, 8.95), "r", "north"),
        caja((3, 14.5, 10.5), (4, 15.8, 11.5), "b"), caja((4, 15, 10.5), (9.5, 15.8, 11.5), "b"),
        # gradilla con tubos de muestra
        caja((1, 9, 4.6), (6.4, 9.6, 7), "d"), *[caja((x, 9.6, 5.3), (x + 1, 11.4, 6.3), "v") for x in (1.4, 3.2, 5)],
        *[caja((x - .1, 11.4, 5.2), (x + 1.1, 11.9, 6.4), "b") for x in (1.4, 3.2, 5)],
    ]
    if suf: piezas.append(caja((10.6, 13.4, 7), (11.9, 14.3, 11.4), "h"))
    piezas.append(caja((8, 9.8, 6), (14.5, 14.6, 12.5), "g"))
    js(ASSETS / f"models/block/dna_extractor{suf}.json",
       {"parent": "minecraft:block/block", "render_type": "minecraft:translucent",
        "textures": {k: f"{MOD}:block/{v}" for k, v in (("m", "machine_metal"), ("d", "machine_dark"), ("b", "machine_brass"),
                     ("r", "machine_vent"), ("l", liq), ("p", pant), ("f", foco), ("v", "dna_vial"), ("g", "machine_glass"),
                     ("h", "fossil_bone"), ("particle", "machine_metal"))}, "elements": piezas})
cuna = [caja((1, 0, 1), (15, 3, 15), "c"), caja((0, 3, 0), (16, 9, 2), "c"), caja((0, 3, 14), (16, 9, 16), "c"),
        caja((0, 3, 2), (2, 9, 14), "c"), caja((14, 3, 2), (16, 9, 14), "c"), caja((2, 3, 2), (14, 6, 14), "s")]
huevo = [caja((5.5, 6, 5.5), (10.5, 7, 10.5), "e"), caja((5, 7, 5), (11, 11, 11), "e"), caja((6, 11, 6), (10, 13, 10), "e")]
for suf, extra in (("", []), ("_egg", huevo)):
    js(ASSETS / f"models/block/incubator{suf}.json",
       {"parent": "minecraft:block/block",
        "textures": {"c": f"{MOD}:block/clay_basin", "s": f"{MOD}:block/straw", "e": f"{MOD}:block/dino_egg",
                     "particle": f"{MOD}:block/clay_basin"}, "elements": cuna + extra})
js(ASSETS / "blockstates/dna_extractor.json", {"variants": {
    f"facing={f},lit={l}": {"model": f"{MOD}:block/dna_extractor{suf}", **({"y": g} if g else {})}
    for f, g in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for l, suf in (("false", ""), ("true", "_on"))}})
js(ASSETS / "blockstates/incubator.json", {"variants": {
    "egg=false": {"model": f"{MOD}:block/incubator"}, "egg=true": {"model": f"{MOD}:block/incubator_egg"}}})
for b in ("dna_extractor", "incubator"): js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
for e in ESPECIES: js(ASSETS / f"models/item/{e}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

# ---------- botines, recetas y etiquetas ----------
HUESOS = list(PIEZAS)
sobrevive = [{"condition": "minecraft:survives_explosion"}]
def entrega(item, cond):
    return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item}], "conditions": cond}
js(DATA / "loot_table/blocks/sediment.json",
   {"type": "minecraft:block", "pools": [
       entrega(f"{MOD}:sediment", sobrevive),
       entrega(f"{MOD}:amber", sobrevive + [{"condition": "minecraft:random_chance", "chance": .04}])]})
for b in ("preparation_table", "dna_extractor", "incubator"):
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
js(DATA / "loot_table/blocks/loose_sediment.json", {"type": "minecraft:block", "pools": [
    entrega(f"{MOD}:sediment", sobrevive + [{"condition": "minecraft:random_chance", "chance": .2}])]})
js(DATA / "recipe/plaster.json",
   {"type": "minecraft:crafting_shapeless", "category": "misc",
    "ingredients": [{"item": "minecraft:clay_ball"}, {"item": "minecraft:bone_meal"}, {"item": "minecraft:bone_meal"},
                    {"item": "minecraft:paper"}], "result": {"id": f"{MOD}:plaster", "count": 2}})
js(DATA / "recipe/preparation_table.json",
   {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["BS", "PP", "PP"],
    "key": {"B": {"item": "minecraft:brush"}, "S": {"item": "minecraft:smooth_stone"}, "P": {"tag": "minecraft:planks"}},
    "result": {"id": f"{MOD}:preparation_table", "count": 1}})
def receta(nombre, patron, clave):
    js(DATA / f"recipe/{nombre}.json",
       {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": patron,
        "key": {k: {"tag" if v.startswith("#") else "item": v.lstrip("#")} for k, v in clave.items()},
        "result": {"id": f"{MOD}:{nombre}", "count": 1}})
receta("dna_extractor", ["IGI", "GAG", "SSS"], {"I": "minecraft:iron_ingot", "G": "minecraft:glass", "A": f"{MOD}:amber",
                                                 "S": "minecraft:smooth_stone"})
receta("incubator", ["B B", "BHB", "BAB"], {"B": "minecraft:brick", "H": "minecraft:hay_block", "A": f"{MOD}:amber"})
for e in ESPECIES:
    js(DATA / f"recipe/{e}_egg.json",
       {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": f"{MOD}:{e}_dna"}, {"item": "minecraft:egg"}],
        "result": {"id": f"{MOD}:{e}_egg", "count": 1}})
COMIDA = {"gasparinisaura": ["sweet_berries", "glow_berries", "apple", "carrot", "wheat", "fern", "melon_slice"],
          "amargasaurus": ["hay_block", "wheat", "melon_slice", "apple", "carrot", "fern", "large_fern", "#leaves"],
          "carnotaurus": ["#meat"]}
for e, cosas in COMIDA.items():
    js(DATA / f"tags/item/{e}_food.json", {"values": [f"#minecraft:{i[1:]}" if i[0] == "#" else f"minecraft:{i}" for i in cosas]})
js(DATA / "tags/block/grazeable.json",
   {"values": [f"minecraft:{i}" for i in ("grass_block", "short_grass", "tall_grass", "fern", "large_fern", "moss_block")]})
js(DATA / "tags/block/incubator_heat.json",
   {"values": ["#minecraft:campfires", "#minecraft:fire"]
              + [f"minecraft:{i}" for i in ("magma_block", "lava", "furnace", "blast_furnace", "smoker")]})
js(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:dna_extractor", f"{MOD}:incubator"]})
js(RES / "data/minecraft/tags/block/mineable/shovel.json",
   {"values": [f"{MOD}:sediment", f"{MOD}:loose_sediment"] + [f"{MOD}:{e}_fossil" for e in ESPECIES]})
js(RES / "data/minecraft/tags/block/mineable/axe.json", {"values": [f"{MOD}:preparation_table"]})


# ---------- plantillas de estructura (NBT) ----------
class Long(int):
    pass


def tag(v):
    if isinstance(v, Long): return 4, struct.pack(">q", v)
    if isinstance(v, int): return 3, struct.pack(">i", v)
    if isinstance(v, str):
        b = v.encode(); return 8, struct.pack(">H", len(b)) + b
    if isinstance(v, list):
        ts = [tag(x) for x in v]
        return 9, bytes([ts[0][0] if ts else 0]) + struct.pack(">i", len(ts)) + b"".join(t[1] for t in ts)
    out = b""
    for k, x in v.items():
        t, d = tag(x)
        kb = k.encode(); out += bytes([t]) + struct.pack(">H", len(kb)) + kb + d
    return 10, out + b"\0"


def plantilla(nombre, size, celdas):
    """celdas: {(x, y, z): (bloque, propiedades, nbt)}. Lo omitido conserva el terreno."""
    pal, blocks = [], []
    for pos, (b, props, nbt) in sorted(celdas.items(), key=lambda c: (c[0][1], c[0][2], c[0][0])):
        e = {"Name": b, **({"Properties": props} if props else {})}
        if e not in pal: pal.append(e)
        blocks.append({"pos": list(pos), "state": pal.index(e), **({"nbt": nbt} if nbt else {})})
    raiz = {"DataVersion": 3955, "size": list(size), "palette": pal, "blocks": blocks, "entities": []}
    p = DATA / f"structure/{nombre}.nbt"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_bytes(gzip.compress(b"\x0a\0\0" + tag(raiz)[1], mtime=0))


# El esqueleto queda en fila y en orden anatómico: cráneo, columna, costillas, patas y cola.
CAPA, X0 = 2, 4
SITIOS = {"completo": HUESOS, "parcial_1": ["skull", "spine", "ribs"], "parcial_2": ["leg", "tail"],
          "parcial_3": ["ribs", "leg"]}
H = 4
for n, (especie, sitio, huesos) in enumerate((e, t, h) for e in ESPECIES for t, h in SITIOS.items()):
    paso = PASO[especie]; W, D = (13, 9) if paso == 1 else (19, 11); FILA = D // 2
    r = random.Random(100 + n)
    celdas = {}
    for y in range(H):
        for x in range(W):
            for z in range(D):
                d = math.hypot((x - W // 2) / (W / 2 - .1), (z - FILA) / (D / 2 - .1)) + (H - 1 - y) * .08 + r.uniform(-.09, .09)
                if d < 1:
                    if y == H - 1 and r.random() < (.12 if d < .6 else .5):
                        celdas[x, y, z] = ("minecraft:coarse_dirt", None, None)
                    else:
                        celdas[x, y, z] = (f"{MOD}:sediment", None, None)
    if paso == 2:
        # Hueco bajo alrededor del esqueleto, porque cada pieza ocupa dos bloques.
        for x in range(X0 - 1, X0 + 10):
            for z in range(FILA - 1, FILA + 2): celdas[x, CAPA, z] = (f"{MOD}:loose_sediment", None, None)
    for h in huesos:
        x = X0 + HUESOS.index(h) * paso
        # El primer hueso queda a la vista en un hueco, para que el yacimiento se reconozca desde arriba.
        pista = h == huesos[0]
        celdas[x, CAPA, FILA] = (f"{MOD}:{especie}_fossil",
                                 {"bone": h, "condition": "intact", "plaster": "none", "facing": "north",
                                  "cover": "1" if pista else "2"}, None)
        celdas[x, H - 1, FILA] = ("minecraft:air", None, None) if pista else (f"{MOD}:sediment", None, None)
    plantilla(f"{especie}_site/{sitio}", (W, H, D), celdas)
plantilla("prueba_vacia", (5, 5, 5), {(0, 4, 0): ("minecraft:air", None, None)})
plantilla("prueba_grande", (17, 8, 25), {(0, 7, 0): ("minecraft:air", None, None)})

# ---------- generación en el mundo ----------
BIOMAS = {
    "gasparinisaura": (20, 8, 760319425, ["#is_badlands", "#is_savanna", "desert", "plains", "sunflower_plains", "windswept_hills",
                                          "windswept_gravelly_hills"]),
    "amargasaurus": (28, 12, 412087731, ["#is_savanna", "plains", "sunflower_plains", "meadow", "sparse_jungle", "forest"]),
    "carnotaurus": (28, 12, 918264507, ["#is_badlands", "desert", "windswept_hills", "windswept_gravelly_hills", "windswept_savanna",
                                        "stony_shore"]),
}
for e, (cada, minimo, sal, biomas) in BIOMAS.items():
    site = f"{MOD}:{e}_site"
    js(DATA / f"worldgen/template_pool/{e}_site.json",
       {"fallback": "minecraft:empty", "elements": [
           {"weight": 1 if t == "completo" else 2,
            "element": {"element_type": "minecraft:single_pool_element", "location": f"{site}/{t}",
                        "projection": "rigid", "processors": "minecraft:empty"}} for t in SITIOS]})
    js(DATA / f"worldgen/structure/{e}_site.json",
       {"type": "minecraft:jigsaw", "biomes": f"#{MOD}:has_structure/{e}_site",
        "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none",
        "start_pool": site, "size": 1, "start_height": {"absolute": -(H - 1)},
        "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80, "use_expansion_hack": False})
    js(DATA / f"worldgen/structure_set/{e}_site.json",
       {"structures": [{"structure": site, "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": cada, "separation": minimo, "salt": sal}})
    js(DATA / f"tags/worldgen/biome/has_structure/{e}_site.json",
       {"values": [f"#minecraft:{b[1:]}" if b[0] == "#" else f"minecraft:{b}" for b in biomas]})

# ---------- idiomas ----------
EN = {"itemGroup.finalera": "Final Era", "item.finalera.amber": "Amber", "block.finalera.sediment": "Sediment",
      "block.finalera.preparation_table": "Preparation Table", "item.finalera.plaster": "Plaster",
      "item.finalera.plastered_fossil": "Plastered Fossil", "block.finalera.dna_extractor": "DNA Extractor", "block.finalera.incubator": "Incubator",
      "message.finalera.extractor": "%s DNA: %s%% · Amber: %s", "message.finalera.extractor_busy": "Extracting… %s: %s%% · Amber: %s",
      "message.finalera.needs_amber": "It needs amber to work. %s: %s%%", "message.finalera.incubator_empty": "Place a cloned egg",
      "message.finalera.incubator": "Incubating: %s%%", "message.finalera.incubator_cold": "The egg is cold: put a heat source below (%s%%)",
      "message.finalera.status": "Trust: %s · Food: %s · Living DNA: %s%% · Growth: %s%%", "message.finalera.petted": "It liked that · Trust: %s, obeys at %s", "message.finalera.calm": "It is calm next to you · Trust: %s, obeys at %s",
      "message.finalera.fed": "It eats from your hand · Trust: %s", "message.finalera.full": "It is not hungry · Trust: %s",
      "condition.finalera.intact": "Intact",
      "condition.finalera.cracked": "Cracked", "item.finalera.bone_fragment": "Broken Fossil",
      }
ES = {"itemGroup.finalera": "Final Era", "item.finalera.amber": "Ámbar", "block.finalera.sediment": "Sedimento",
      "block.finalera.preparation_table": "Mesa de preparación", "item.finalera.plaster": "Yeso",
      "item.finalera.plastered_fossil": "Fósil enyesado", "block.finalera.dna_extractor": "Extractor de ADN", "block.finalera.incubator": "Incubadora",
      "message.finalera.extractor": "ADN de %s: %s%% · Ámbar: %s", "message.finalera.extractor_busy": "Extrayendo… %s: %s%% · Ámbar: %s",
      "message.finalera.needs_amber": "Necesita ámbar para funcionar. %s: %s%%", "message.finalera.incubator_empty": "Poné un huevo clonado",
      "message.finalera.incubator": "Incubando: %s%%", "message.finalera.incubator_cold": "El huevo está frío: poné una fuente de calor debajo (%s%%)",
      "message.finalera.status": "Confianza: %s · Comida: %s · ADN vivo: %s%% · Crecimiento: %s%%", "message.finalera.petted": "Le gustó la caricia · Confianza: %s, obedece con %s", "message.finalera.calm": "Está tranquilo a tu lado · Confianza: %s, obedece con %s",
      "message.finalera.fed": "Come de tu mano · Confianza: %s", "message.finalera.full": "No tiene hambre · Confianza: %s",
      "condition.finalera.intact": "Intacto",
      "condition.finalera.cracked": "Agrietado", "item.finalera.bone_fragment": "Fósil roto",
      }
EN |= {"message.finalera.charge_hint": "Press %s to charge", "item.finalera.growth_serum": "Growth Serum (testing)", "tooltip.finalera.growth_serum.1": "Right-click: grows 25%%",
       "tooltip.finalera.growth_serum.2": "Sneaking: adult at once", "tooltip.finalera.growth_serum.3": "On an adult clone: full trust",
       "block.finalera.loose_sediment": "Loose Sediment", "tooltip.finalera.genome": "Living DNA: %s%%", "message.finalera.stay": "It stays here", "message.finalera.come": "It follows you again",
       "message.finalera.thrown": "It threw you off! · Trust: %s, accepts a rider at %s",
       "message.finalera.cannot_carry": "It must be an adult with 60%% living DNA to carry a chest · Trust: %s of %s"}
ES |= {"message.finalera.charge_hint": "Tocá %s para embestir", "item.finalera.growth_serum": "Suero de crecimiento (prueba)", "tooltip.finalera.growth_serum.1": "Clic derecho: crece un 25%%",
       "tooltip.finalera.growth_serum.2": "Agachado: adulto de una vez", "tooltip.finalera.growth_serum.3": "En un clon adulto: confianza completa",
       "block.finalera.loose_sediment": "Sedimento suelto", "tooltip.finalera.genome": "ADN vivo: %s%%", "message.finalera.stay": "Se queda acá", "message.finalera.come": "Vuelve a seguirte",
       "message.finalera.thrown": "¡Te tiró! · Confianza: %s, acepta jinete con %s",
       "message.finalera.cannot_carry": "Para cargar un cofre tiene que ser adulto, con 60%% de ADN vivo · Confianza: %s de %s"}
GUSTOS = {"gasparinisaura": ("berries, apples, carrots or wheat", "bayas, manzanas, zanahorias o trigo"),
          "amargasaurus": ("hay, leaves, wheat or melon", "heno, hojas, trigo o sandía"), "carnotaurus": ("any meat", "cualquier carne")}
for e in ESPECIES:
    N = e.capitalize()
    for t, piezas in ((EN, ("Skull", "Spine", "Ribs", "Leg", "Tail")), (ES, ("Cráneo", "Columna", "Costillas", "Pata", "Cola"))):
        for h, q in zip(HUESOS, piezas): t[f"item.{MOD}.{e}_{h}"] = f"{N} {q}" if t is EN else f"{q} de {N}"
    EN |= {f"block.{MOD}.{e}_fossil": f"{N} Fossil", f"item.{MOD}.{e}_dna": f"{N} DNA", f"item.{MOD}.{e}_egg": f"{N} Egg",
           f"item.{MOD}.{e}_spawn_egg": f"Wild {N} Spawn Egg", f"entity.{MOD}.{e}": N,
           f"message.{MOD}.hungry.{e}": f"It is hungry: give it {GUSTOS[e][0]} · Trust: %s, obeys at %s",
           f"message.{MOD}.imprinted.{e}": f"It looked at you as soon as it hatched. It is hungry: give it {GUSTOS[e][0]}"}
    ES |= {f"block.{MOD}.{e}_fossil": f"Fósil de {N}", f"item.{MOD}.{e}_dna": f"ADN de {N}", f"item.{MOD}.{e}_egg": f"Huevo de {N}",
           f"item.{MOD}.{e}_spawn_egg": f"Generar {N} salvaje", f"entity.{MOD}.{e}": N,
           f"message.{MOD}.hungry.{e}": f"Tiene hambre: dale {GUSTOS[e][1]} · Confianza: %s, obedece con %s",
           f"message.{MOD}.imprinted.{e}": f"Te miró apenas nació. Tiene hambre: dale {GUSTOS[e][1]}"}
# ---------- el pasado: plantas y grieta ----------
textura("araucaria_log", [(74, 60, 50), (88, 72, 60), (102, 84, 70), (116, 98, 82)], 201, .5)
corteza = Image.open(ASSETS / "textures/block/araucaria_log.png").convert("RGBA")
for y in range(16):
    for x in range(16):
        # Corteza en placas, como la de la araucaria.
        if y % 4 == 3 or (x + (y // 4 % 2) * 3) % 6 == 0: corteza.putpixel((x, y), (54, 43, 36, 255))
save(corteza, "block/araucaria_log")
aro = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        d = max(abs(x - 7.5), abs(y - 7.5))
        aro.putpixel((x, y), ((74, 60, 50) if d > 6.6 else (196, 160, 112) if int(d) % 2 else (180, 142, 96)) + (255,))
save(aro, "block/araucaria_log_top")
tabla = Image.new("RGBA", (16, 16)); rt = random.Random(202)
for y in range(16):
    for x in range(16):
        k = (.78 if y % 4 == 3 or x == (y // 4 * 5 + 3) % 16 else 1) * rt.uniform(.95, 1.05)
        tabla.putpixel((x, y), tuple(int(v * k) for v in (190, 150, 100)) + (255,))
save(tabla, "block/araucaria_planks")
hoja = Image.new("RGBA", (16, 16)); rh = random.Random(203)
for y in range(16):
    for x in range(16):
        v = rh.random()
        if v > .16: hoja.putpixel((x, y), [(28, 62, 44), (36, 78, 52), (46, 94, 60), (62, 114, 72)][min(3, int(v * v * 4.2))] + (255,))
save(hoja, "block/araucaria_leaves")
fronda = Image.new("RGBA", (16, 16)); rc = random.Random(204)
for lado in (-1, 1):
    for f, (alto, abre) in enumerate(((14, 3), (12, 6), (8, 7))):
        for i in range(12):
            t = i / 11; x, y = 7.5 + lado * abre * t, 15 - alto * (t * (1.75 - .85 * t))
            for q in range(-1, 2):
                X, Y = int(round(x + q * .6)), int(round(y + abs(q)))
                if 0 <= X < 16 and 0 <= Y < 16: fronda.putpixel((X, Y), rc.choice([(72, 124, 52), (92, 146, 62), (58, 104, 46)]) + (255,))
save(fronda, "block/cycad")
cola = Image.new("RGBA", (16, 16)); rq = random.Random(205)
for x, alto in ((2, 9), (5, 14), (8, 11), (10, 15), (13, 8)):
    for y in range(alto):
        nudo = y % 3 == 2
        cola.putpixel((x, 15 - y), ((58, 96, 58) if nudo else (104, 158, 84)) + (255,))
        if nudo and y < alto - 1:
            for d in (-1, 1):
                if 0 <= x + d < 16: cola.putpixel((x + d, 14 - y), (128, 176, 98, 255))
save(cola, "block/horsetail")
js(ASSETS / "models/block/araucaria_log.json", {"parent": "minecraft:block/cube_column",
   "textures": {"end": f"{MOD}:block/araucaria_log_top", "side": f"{MOD}:block/araucaria_log"}})
js(ASSETS / "models/block/araucaria_log_horizontal.json", {"parent": "minecraft:block/cube_column_horizontal",
   "textures": {"end": f"{MOD}:block/araucaria_log_top", "side": f"{MOD}:block/araucaria_log"}})
js(ASSETS / "blockstates/araucaria_log.json", {"variants": {
    "axis=y": {"model": f"{MOD}:block/araucaria_log"}, "axis=x": {"model": f"{MOD}:block/araucaria_log_horizontal", "x": 90, "y": 90},
    "axis=z": {"model": f"{MOD}:block/araucaria_log_horizontal", "x": 90}}})
js(ASSETS / "models/block/araucaria_planks.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/araucaria_planks"}})
js(ASSETS / "models/block/araucaria_leaves.json", {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped",
   "textures": {"all": f"{MOD}:block/araucaria_leaves"}})


def cruz(nombre, textura, ancho, base, alto, extra=(), **otros):
    """Dos planos cruzados, más grandes que un bloque si hace falta."""
    a, b = 8 - ancho / 2, 8 + ancho / 2
    giro = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": False}
    cara = {f: {"texture": "#c", "uv": [0, 0, 16, 16]} for f in ("north", "south")}, {f: {"texture": "#c", "uv": [0, 0, 16, 16]} for f in ("west", "east")}
    js(ASSETS / f"models/block/{nombre}.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
       "textures": {"c": f"{MOD}:block/{textura}", "t": f"{MOD}:block/araucaria_log", "particle": f"{MOD}:block/{textura}"}, **otros,
       "elements": [{"from": [a, base, 8], "to": [b, base + alto, 8], "rotation": giro, "shade": False, "faces": cara[0]},
                    {"from": [8, base, a], "to": [8, base + alto, b], "rotation": giro, "shade": False, "faces": cara[1]}] + list(extra)})


cruz("cycad", "cycad", 26, 3, 20, [caja((5.5, 0, 5.5), (10.5, 5, 10.5), "t")], render_type="minecraft:cutout")
cruz("horsetail", "horsetail", 14.4, 0, 16, render_type="minecraft:cutout")
cruz("rift", "rift", 22, 0, 32, render_type="minecraft:translucent")
grieta = Image.new("RGBA", (16, 32 * 8))
for f in range(8):
    for y in range(32):
        t = y / 31; ancho = 5.2 * math.sin(math.pi * t) ** .8 * (.8 + .2 * math.sin(f * math.pi / 4 + y * .7))
        eje = 7.5 + 1.6 * math.sin(y * .9 + 1) * math.sin(math.pi * t) + .7 * math.sin(f * math.pi / 4 + y * .5)
        for x in range(16):
            d = abs(x - eje)
            if d < ancho * .45: col = (236, 255, 246, 235)
            elif d < ancho * .75: col = (120, 232, 214, 205)
            elif d < ancho: col = (44, 150, 170, 150)
            elif d < ancho + 1.4 and (x + y + f) % 3 == 0: col = (240, 176, 72, 170)
            else: continue
            grieta.putpixel((x, y + 32 * f), col)
save(grieta, "block/rift")
js(ASSETS / "textures/block/rift.png.mcmeta", {"animation": {"frametime": 2, "width": 16, "height": 32}})
for b in ("araucaria_planks", "araucaria_leaves", "cycad", "horsetail", "rift"):
    js(ASSETS / f"blockstates/{b}.json", {"variants": {"": {"model": f"{MOD}:block/{b}"}}})
for b in ("araucaria_log", "araucaria_planks", "araucaria_leaves"): js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
for b in ("cycad", "horsetail"): js(ASSETS / f"models/item/{b}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{b}"}})
for b in ("araucaria_log", "araucaria_planks", "cycad", "horsetail"):
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
tijera = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
js(DATA / "loot_table/blocks/araucaria_leaves.json", {"type": "minecraft:block", "pools": [
    entrega(f"{MOD}:araucaria_leaves", [tijera]),
    entrega("minecraft:stick", [{"condition": "minecraft:inverted", "term": tijera}, {"condition": "minecraft:random_chance", "chance": .04}])]})
js(DATA / "recipe/araucaria_planks.json", {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
   "ingredients": [{"item": f"{MOD}:araucaria_log"}], "result": {"id": f"{MOD}:araucaria_planks", "count": 4}})
for tipo in ("block", "item"):
    for etiqueta, b in (("logs_that_burn", "log"), ("logs", "log"), ("planks", "planks"), ("leaves", "leaves")):
        js(RES / f"data/minecraft/tags/{tipo}/{etiqueta}.json", {"values": [f"{MOD}:araucaria_{b}"]})
js(RES / "data/minecraft/tags/block/mineable/axe.json", {"values": [f"{MOD}:preparation_table", f"{MOD}:araucaria_log", f"{MOD}:araucaria_planks"]})
js(RES / "data/minecraft/tags/block/mineable/hoe.json", {"values": [f"{MOD}:araucaria_leaves"]})
js(DATA / "tags/block/past_ground.json", {"values": ["#minecraft:dirt", "#minecraft:sand", "minecraft:gravel", "minecraft:clay"]})
for e in ("gasparinisaura", "amargasaurus"):
    p = DATA / f"tags/item/{e}_food.json"; t = json.loads(p.read_text()); t["values"] += [f"{MOD}:cycad", f"{MOD}:horsetail"]; js(p, t)
p = DATA / "tags/block/grazeable.json"; t = json.loads(p.read_text())
t["values"] += ["minecraft:podzol", f"{MOD}:cycad", f"{MOD}:horsetail"]; js(p, t)

# ---------- el pasado: dimensión y biomas ----------
js(DATA / "dimension_type/past.json", {
    "ultrawarm": False, "natural": True, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.0,
    "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 384, "min_y": -64,
    "height": 384, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld",
    "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7}, "monster_spawn_block_light_limit": 0})
TODO = [-2.0, 2.0]
def clima(cont=TODO, ero=TODO, hum=TODO):
    return {"temperature": TODO, "humidity": hum, "continentalness": cont, "erosion": ero, "weirdness": TODO, "depth": TODO, "offset": 0.0}
TIERRA_FIRME = [-0.19, 2.0]
# Mismos ajustes de ruido que el mundo normal: con la misma semilla, el terreno coincide.
js(DATA / "dimension/past.json", {"type": f"{MOD}:past", "generator": {
    "type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
        {"biome": f"{MOD}:kawas_sea", "parameters": clima([-2.0, -0.19])},
        {"biome": f"{MOD}:highlands", "parameters": clima(TIERRA_FIRME, [-2.0, -0.375])},
        {"biome": f"{MOD}:dry_plains", "parameters": clima(TIERRA_FIRME, [-0.375, 2.0], [-2.0, -0.15])},
        {"biome": f"{MOD}:araucaria_forest", "parameters": clima(TIERRA_FIRME, [-0.375, 2.0], [-0.15, 2.0])}]}}})


def rasgo(nombre, colocacion, config=None):
    js(DATA / f"worldgen/configured_feature/{nombre}.json", config or {"type": f"{MOD}:{nombre}", "config": {}})
    js(DATA / f"worldgen/placed_feature/{nombre}.json", {"feature": f"{MOD}:{nombre}", "placement": colocacion})


def variante(nombre, base, colocacion):
    js(DATA / f"worldgen/placed_feature/{nombre}.json", {"feature": f"{MOD}:{base}", "placement": colocacion})


def esparcir(cuantos=None, uno_cada=None, mapa="MOTION_BLOCKING"):
    return ([{"type": "minecraft:count", "count": cuantos}] if cuantos else []) + \
           ([{"type": "minecraft:rarity_filter", "chance": uno_cada}] if uno_cada else []) + \
           [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": mapa}, {"type": "minecraft:biome"}]


def mata(bloque, intentos, props=None):
    estado = {"Name": bloque, **({"Properties": props} if props else {})}
    return {"type": "minecraft:random_patch", "config": {"tries": intentos, "xz_spread": 6, "y_spread": 2, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": estado}}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, {"type": "minecraft:would_survive", "state": estado}]}}]}}}


rasgo("past_surface", [])
rasgo("lagoon", esparcir(uno_cada=6, mapa="WORLD_SURFACE_WG"))
rasgo("araucaria", esparcir(7, mapa="OCEAN_FLOOR"))
variante("araucaria_sparse", "araucaria", esparcir(uno_cada=3, mapa="OCEAN_FLOOR"))
variante("araucaria_highlands", "araucaria", esparcir(2, mapa="OCEAN_FLOOR"))
rasgo("fallen_log", esparcir(uno_cada=3))
rasgo("fern_patch", esparcir(5), mata("minecraft:fern", 40))
rasgo("large_fern_patch", esparcir(2), mata("minecraft:large_fern", 24, {"half": "lower"}))
rasgo("cycad_patch", esparcir(uno_cada=2), mata(f"{MOD}:cycad", 10))
variante("fern_sparse", "fern_patch", esparcir(uno_cada=2))


def bioma(nombre, cielo, niebla, agua, pasto, fauna, vegetacion, temperatura=.7, lluvia=.6, llueve=True, lagunas=False):
    hexa = lambda h: int(h, 16)
    js(DATA / f"worldgen/biome/{nombre}.json", {
        "has_precipitation": llueve, "temperature": temperatura, "downfall": lluvia,
        "effects": {"sky_color": hexa(cielo), "fog_color": hexa(niebla), "water_color": hexa(agua), "water_fog_color": hexa("173a34"),
                    "grass_color": hexa(pasto), "foliage_color": hexa(pasto),
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
        "spawners": {**{k: [] for k in ("monster", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")},
                     "creature": [{"type": f"{MOD}:{e}", "weight": p, "minCount": a, "maxCount": b} for e, p, a, b in fauna]},
        "spawn_costs": {}, "creature_spawn_probability": .14,
        "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]},
        "features": [[f"{MOD}:past_surface"], [f"{MOD}:lagoon"] if lagunas else [], [], [], [], [], [], [], [],
                     [f"{MOD}:{v}" for v in vegetacion], ["minecraft:freeze_top_layer"]]})


bioma("araucaria_forest", "86c2e4", "c6dccb", "46806e", "6f9a4c", [("gasparinisaura", 10, 3, 6), ("amargasaurus", 6, 2, 4), ("carnotaurus", 1, 1, 1)],
      ["araucaria", "fallen_log", "large_fern_patch", "fern_patch", "cycad_patch"], .75, .8, lagunas=True)
bioma("dry_plains", "94cbe8", "e6dcbc", "5a8a7a", "b8a65a", [("amargasaurus", 8, 3, 5), ("gasparinisaura", 6, 2, 5), ("carnotaurus", 3, 1, 1)],
      ["araucaria_sparse", "cycad_patch", "fern_sparse"], 1.1, .2)
bioma("highlands", "8cc0e6", "d2dce0", "4e8490", "86985a", [("gasparinisaura", 8, 2, 4), ("carnotaurus", 1, 1, 1)],
      ["araucaria_highlands", "cycad_patch", "fern_sparse"], .3, .5)
bioma("kawas_sea", "8ac6ea", "cfe2e4", "3f8c94", "8a9c5a", [], ["fern_sparse"], .8, .5)

EN |= {"block.finalera.araucaria_log": "Araucaria Log", "block.finalera.araucaria_planks": "Araucaria Planks",
       "block.finalera.araucaria_leaves": "Araucaria Leaves", "block.finalera.cycad": "Cycad", "block.finalera.horsetail": "Horsetail",
       "block.finalera.rift": "Rift", "biome.finalera.araucaria_forest": "Araucaria Forest", "biome.finalera.dry_plains": "Dry Plains",
       "biome.finalera.highlands": "Highlands", "biome.finalera.kawas_sea": "Kawas Sea",
       "bone.finalera.skull": "skull", "bone.finalera.spine": "spine", "bone.finalera.ribs": "ribs", "bone.finalera.leg": "leg", "bone.finalera.tail": "tail",
       "message.finalera.skeleton_missing": "Still missing: %s. Use those bones on the skeleton to complete it",
       "message.finalera.rift_open": "The complete skeleton has opened a rift", "message.finalera.welcome_past": "Patagonia, 70 million years ago",
       "message.finalera.not_in_past": "You are already in the present"}
ES |= {"block.finalera.araucaria_log": "Tronco de araucaria", "block.finalera.araucaria_planks": "Tablas de araucaria",
       "block.finalera.araucaria_leaves": "Hojas de araucaria", "block.finalera.cycad": "Cícada", "block.finalera.horsetail": "Cola de caballo",
       "block.finalera.rift": "Grieta", "biome.finalera.araucaria_forest": "Bosque de araucarias", "biome.finalera.dry_plains": "Llanura seca",
       "biome.finalera.highlands": "Tierras altas", "biome.finalera.kawas_sea": "Mar de Kawas",
       "bone.finalera.skull": "cráneo", "bone.finalera.spine": "columna", "bone.finalera.ribs": "costillas", "bone.finalera.leg": "pata", "bone.finalera.tail": "cola",
       "message.finalera.skeleton_missing": "Falta: %s. Usá esos huesos sobre el esqueleto para completarlo",
       "message.finalera.rift_open": "El esqueleto completo abrió una grieta", "message.finalera.welcome_past": "Patagonia, hace 70 millones de años",
       "message.finalera.not_in_past": "Ya estás en el presente"}
for l, t in (("en_us", EN), ("es_es", ES), ("es_ar", ES)):
    js(ASSETS / f"lang/{l}.json", t)

# ---------- alforjas del Amargasaurus ----------
alf = Image.new("RGBA", (64, 32)); ra = random.Random(9)
for y in range(20):
    for x in range(30):
        k = (.72 if y % 5 == 4 else 1) * ra.uniform(.93, 1.07)
        alf.putpixel((x, y), tuple(int(v * k) for v in (150, 106, 58)) + (255,))
for x in range(30): alf.putpixel((x, 13), (74, 52, 32, 255))
for y in range(20, 24):
    for x in range(40): alf.putpixel((x, y), tuple(int(v * ra.uniform(.92, 1.08)) for v in (96, 66, 42)) + (255,))
save(alf, "entity/amargasaurus_chests")
