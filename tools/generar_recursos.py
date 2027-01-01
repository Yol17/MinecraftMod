"""Genera texturas, modelos, botines y plantillas de los yacimientos.
Uso, desde la raíz del repo: python3 tools/generar_recursos.py  (necesita Pillow)"""
import gzip, json, math, random, re, struct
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
ESPECIES = ["gasparinisaura", "amargasaurus", "carnotaurus", "patagotitan", "buitreraptor", "patagopelta", "archaeothyris"]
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
ITEMS["patagotitan_skull"] = """
................
................
......dddd......
.....dwwwwd.....
....dwwwwwwd....
..ddwwwkkwwwd...
.dwwwwwkkwwwbd..
dwwwwwwwwwwwbd..
dwwkwwwwwwwbbd..
dbwwwwwwwwbbd...
.dbbbbbbbbbmd...
.dkdkdkdkdmmd...
.dwbwbwbwbbd....
..dbbbbbbbd.....
...ddddddd......
................"""
ITEMS["buitreraptor_skull"] = """
................
................
................
...........ddd..
.........ddwwwd.
........dwwwwwwd
......ddwwkkkwbd
..ddddwwwwkkkwbd
ddwwwwwkkwwwwbbd
dwwkwwwwwwwwbbd.
.ddddddddbbbbd..
.d.k.k.k.dmmd...
..dbbbbbbbbd....
...dddddddd.....
................
................"""
ITEMS["patagopelta_skull"] = """
................
................
....dd....dd....
...dwwdddddwwd..
...dwwwwwwwwwbd.
..dwbwwbwwbwwbd.
..dwwwwwwwwwwbbd
.dwwwkkwwwbwwbbd
.dwwwkkwwwwwwbbd
dbwwwwwwwwwbbbd.
dbkwwwwwwbbbbd..
.dbbbbbbbbmmd...
..dkdkdkdmmd....
..dbbbbbbbd.....
...ddddddd......
................"""
ITEMS["archaeothyris_skull"] = """
................
................
................
.........dddd...
.......ddwwwwd..
.....ddwwwwwwbd.
...ddwwwwkkwwbd.
..dwwwwwwkkwkwbd
.dwwkwwwwwwwkwbd
.dwwwwwwwwwwwbbd
.dbbbbbbbwwbbbd.
..kdkdkdkddmmd..
..dbbbbbbbbbmd..
...dddddddddd...
................
................"""
TONOS = {"archaeothyris": (.72, .7, .72), "patagotitan": (.95, .95, .9), "buitreraptor": (1.03, .97, .88), "patagopelta": (.92, .95, .88), "amargasaurus": (.86, .94, 1.0), "carnotaurus": (1.0, .84, .72)}
VERDES = {"archaeothyris": {"g": (120, 82, 58, 255), "G": (92, 140, 128, 255)}, "patagotitan": {"g": (125, 114, 98, 255), "G": (206, 190, 156, 255)}, "buitreraptor": {"g": (58, 62, 78, 255), "G": (196, 122, 72, 255)}, "patagopelta": {"g": (94, 106, 72, 255), "G": (206, 190, 148, 255)}, "amargasaurus": {"g": (92, 120, 140, 255), "G": (214, 112, 60, 255)}, "carnotaurus": {"g": (150, 72, 48, 255), "G": (230, 140, 90, 255)}}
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
ESQUELETOS["patagotitan"] = {
    "skull": [caja((6, 2, 5), (12, 7.5, 11)), caja((2, 1.5, 5.5), (6, 4.5, 10.5)), caja((1, 1, 6), (10, 2, 10)), caja((7, 7.5, 6.5), (10, 8.6, 9.5)),
              caja((7.5, 4, 4.9), (9.5, 6, 11.1), "oscuro"), caja((6, 6, 5.6), (7, 7.6, 10.4), "oscuro")] + vertebras_grandes(4, 4, 0, 12, 16),
    "spine": vertebras_grandes(4, 4.6) + espejo([caja((x, 3, 4.6), (x + 2, 4.4, 6)) for x in (.5, 4.5, 8.5, 12.5)]),
    "ribs": vertebras_grandes(4, 5) + costillas((.5, 3.6, 6.7, 9.8, 12.9), 1) + espejo([caja((1, 1, .2), (4.5, 5, 2.4))]),
    "leg": vertebras_grandes(4, 5) + espejo([caja((1, 3, 3.5), (13, 7, 6)), caja((3, 1, .3), (8, 4.6, 4)),
                                            caja((7.5, 1, .1), (14, 3.8, 2.8)), caja((13.5, 1, .1), (16, 2.8, 4))]),
    "tail": [caja((x, 1.5, 8 - w), (x + 3, 1.5 + h, 8 + w)) for x, w, h in ((0, 2.3, 4.6), (4, 1.9, 3.8), (8, 1.4, 3), (12, 1, 2.2))]
            + [caja((x + 1, 1.5 + h, 7.4), (x + 2, 3 + h, 8.6)) for x, h in ((0, 4.6), (4, 3.8), (8, 3))]}
ESQUELETOS["buitreraptor"] = {**PIEZAS,
    "skull": [caja((8, 2, 5.8), (12.5, 6, 10.2)), caja((1, 2, 6.8), (8, 4, 9.2)), caja((1.5, 1, 7), (10, 2, 9)),
              caja((9, 3.6, 5.7), (11, 5.2, 10.3), "oscuro"), caja((5.5, 2.8, 6.7), (7, 3.5, 9.3), "oscuro")] + vertebras(13, 16),
    "spine": vertebras(0, 16) + espejo([caja((8, 1.5, 4), (10, 4.5, 6)), caja((3, 1, 2.8), (9, 2, 3.8)), caja((2.5, 1, 1.4), (8, 1.8, 2.3)),
                                       caja((1, 1, 1), (3.5, 1.6, 1.6))]),
    "leg": vertebras(0, 16) + espejo([caja((4, 3, 5), (9, 5, 6.5)), caja((5, 2, 2), (6.4, 4, 5)), caja((5.5, 1.2, 1.4), (12, 2.4, 2.6)),
                                     caja((11.5, 1, 1), (13, 2.6, 2)), caja((12, 1, 1.5), (15, 1.7, 2.3))]),
    "tail": [caja((x, 2, 8 - w), (x + 2.6, 2 + h, 8 + w)) for x, w, h in ((0, .9, 1.9), (3, .7, 1.6), (6, .6, 1.3), (9, .5, 1.1), (12, .4, .9))]}
ESQUELETOS["archaeothyris"] = {**PIEZAS,
    "skull": [caja((8, 2, 5.6), (12.5, 7, 10.4)), caja((3, 2, 6.4), (8, 6, 9.6)), caja((1, 2, 6.8), (3, 4.8, 9.2)), caja((1.5, 1, 6.6), (10, 2, 9.4)),
              caja((8.6, 4.2, 5.5), (10.2, 5.8, 10.5), "oscuro"), caja((11, 3.6, 5.5), (12, 5, 10.5), "oscuro")] + vertebras(13, 16),
    "leg": vertebras(0, 16) + espejo([caja((6, 2, 2.4), (8, 3.6, 6)), caja((3, 1.2, 1.6), (7, 2.4, 2.8)), caja((1, 1, .8), (3.4, 1.6, 3.6))]),
    "tail": [caja((x, 2, 8 - w), (x + 2.6, 2 + h, 8 + w)) for x, w, h in ((0, 1, 2), (3, .8, 1.7), (6, .6, 1.4), (9, .5, 1.1), (12, .4, .9))]}
placas = lambda xs: espejo([q for x in xs for q in (caja((x, 5.5, 5), (x + 2.4, 7.2, 7)), caja((x, 4, 2.2), (x + 2.4, 5.6, 4.4)))])
ESQUELETOS["patagopelta"] = {
    "skull": [caja((4, 2, 4.8), (12, 6.6, 11.2)), caja((2, 1.5, 6), (4, 4.4, 10)), caja((3.5, 1, 5.6), (11, 2, 10.4)),
              caja((6, 3.6, 4.7), (8, 5.2, 11.3), "oscuro")] + espejo([caja((10, 5, 3.4), (12, 7.4, 5))]) + vertebras(13, 16),
    "spine": vertebras(0, 16) + espejo([caja((x, 3, .4), (x + 1.6, 4.4, 4)) for x in (2, 7, 12)]) + placas((1, 6, 11)),
    "ribs": vertebras(0, 16) + costillas((1, 5.5, 10), 1.2) + placas((.5, 5, 9.5)),
    "leg": vertebras(0, 16) + espejo([caja((4, 2.5, 4), (9, 5, 6)), caja((5, 1, 1.4), (7.4, 3.8, 4)), caja((7, 1, 1), (11, 2.6, 2.6))]) + placas((2, 11)),
    "tail": [caja((x, 2, 8 - w), (x + 2.4, 2 + h, 8 + w)) for x, w, h in ((0, 1.7, 2.6), (3, 1.4, 2.3), (6, 1.1, 1.9), (9, .8, 1.5), (12, .5, 1.1))]
            + espejo([caja((x, 2.4, 4.6 + x * .15), (x + 1.4, 3.4, 7.2)) for x in (1, 5, 9)])}
ESCOMBRO = [caja((3, 1.5, 4), (6, 3.5, 6)), caja((8, 1.5, 3), (10, 3, 6)), caja((10, 1.5, 9), (13, 3.5, 11)),
            caja((5, 1.5, 9), (7, 3, 13)), caja((7, 1.5, 7), (9, 4, 8.5)), caja((2, 1.5, 11), (3.5, 2.8, 12.5))]
PASO = {"gasparinisaura": 1, "amargasaurus": 2, "carnotaurus": 2, "patagotitan": 3, "buitreraptor": 1, "patagopelta": 1, "archaeothyris": 1}


def agrandar(cajas, k=2):
    """Agranda una pieza alrededor del centro del bloque, para esqueletos de tamaño real."""
    r = []
    for q in cajas:
        a, b = ([(p[0] - 8) * k + 8, 1 + (p[1] - 1) * k, (p[2] - 8) * k + 8] for p in (q["from"], q["to"]))
        assert min(a) >= -16 and max(b) <= 32, "La pieza se pasa del límite de Minecraft"
        w, h, d = (min(16, b[i] - a[i]) for i in range(3))
        medida = {"up": (w, d), "down": (w, d), "north": (w, h), "south": (w, h), "west": (d, h), "east": (d, h)}
        r.append({"from": a, "to": b, "faces": {f: {**t, "uv": [0, 0, *medida[f]]} for f, t in q["faces"].items()}})
    return r


ESQUELETOS = {e: {n: agrandar(q, PASO[e]) if PASO[e] > 1 else q for n, q in ps.items()} for e, ps in ESQUELETOS.items()}
TEX = lambda h: {"hueso": f"{MOD}:block/{h}", "oscuro": f"{MOD}:block/fossil_dark", "particle": f"{MOD}:block/{h}"}
for especie, n, cajas in [(e, n, q) for e, ps in ESQUELETOS.items() for n, q in ps.items()]:
    for sufijo, h in (("", "fossil_bone"), ("_cracked", "fossil_bone_cracked")):
        js(ASSETS / f"models/block/fossil/{especie}_{n}{sufijo}.json",
           {"parent": "minecraft:block/block", "textures": TEX(h), "elements": cajas,
            **({"ambientocclusion": False} if PASO[especie] > 1 else {})})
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
yeso = [caja((0, 1, 3), (16, 7, 13), "y"), caja((1, 2, 1), (15, 5, 15), "y"), caja((2, 7, 5), (14, 8.5, 11), "y")]
for e in ("wet", "dry"):
    for sufijo, cajas in (("", yeso), ("_large", agrandar(yeso)), ("_huge", agrandar(yeso, 3))):
        js(ASSETS / f"models/block/fossil/plaster_{e}{sufijo}.json",
           {"parent": "minecraft:block/block", "textures": {"y": f"{MOD}:block/plaster_{e}", "particle": f"{MOD}:block/plaster_{e}"},
            "elements": cajas, **({"ambientocclusion": False} if sufijo else {})})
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
            partes.append({"when": {"facing": f, "plaster": e}, "apply": ap(f"plaster_{e}" + ("", "_large", "_huge")[PASO[especie] - 1])})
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
COMIDA = {"archaeothyris": ["#meat", "#fishes", "spider_eye"], "patagotitan": ["hay_block", "wheat", "melon_slice", "apple", "#leaves"], "buitreraptor": ["#meat", "#fishes", "egg"],
          "patagopelta": ["sweet_berries", "beetroot", "carrot", "potato", "brown_mushroom", "red_mushroom", "melon_slice"],
          "gasparinisaura": ["sweet_berries", "glow_berries", "apple", "carrot", "wheat", "fern", "melon_slice"],
          "amargasaurus": ["hay_block", "wheat", "melon_slice", "apple", "carrot", "fern", "large_fern", "#leaves"],
          "carnotaurus": ["#meat"]}
for e, cosas in COMIDA.items():
    js(DATA / f"tags/item/{e}_food.json", {"values": [f"#minecraft:{i[1:]}" if i[0] == "#" else f"minecraft:{i}" for i in cosas]})
js(DATA / "tags/block/grazeable.json",
   {"values": [f"minecraft:{i}" for i in ("grass_block", "short_grass", "tall_grass", "fern", "large_fern", "moss_block")]})
js(DATA / "tags/block/incubator_heat.json",
   {"values": ["#minecraft:campfires", "#minecraft:fire"]
              + [f"minecraft:{i}" for i in ("magma_block", "lava", "furnace", "blast_furnace", "smoker")]
              + [f"{MOD}:{b}" for b in ("warm_floor", "peat_furnace", "volcanic_furnace", "hot_stone_oven")]})
js(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [*[f"{MOD}:{b}" for b in ("peat_furnace", "volcanic_furnace", "hot_stone_oven", "bone_chest")], f"{MOD}:time_machine", f"{MOD}:petrified_log", f"{MOD}:coquina", f"{MOD}:ammonite_shell", f"{MOD}:ammonite_rib", f"{MOD}:gypsum", f"{MOD}:sulfur", f"{MOD}:dna_extractor", f"{MOD}:incubator"]})
js(RES / "data/minecraft/tags/block/mineable/shovel.json",
   {"values": [f"{MOD}:sediment", f"{MOD}:loose_sediment", f"{MOD}:tar", f"{MOD}:peat", f"{MOD}:ash"] + [f"{MOD}:{e}_fossil" for e in ESPECIES]})
js(RES / "data/minecraft/tags/block/mineable/axe.json", {"values": [f"{MOD}:{b}" for b in ("preparation_table", "chitin_chest", "sequoia_chest")]})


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
    paso = PASO[especie]; W, D = {1: (13, 9), 2: (19, 11), 3: (25, 13)}[paso]; FILA = D // 2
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
    if paso > 1:
        # Hueco bajo alrededor del esqueleto, porque cada pieza ocupa dos bloques.
        for x in range(X0 - 1, X0 + 5 * paso):
            for z in range(FILA - paso + 1, FILA + paso): celdas[x, CAPA, z] = (f"{MOD}:loose_sediment", None, None)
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
    "patagotitan": (34, 16, 530117289, ["#is_badlands", "#is_savanna", "plains", "sunflower_plains", "savanna_plateau"]),
    "buitreraptor": (22, 9, 275390164, ["desert", "#is_badlands", "windswept_savanna", "windswept_gravelly_hills", "windswept_hills"]),
    # Nueva Escocia: los bosques húmedos y los pantanos del norte.
    "archaeothyris": (24, 10, 305306777, ["swamp", "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "dark_forest", "birch_forest"]),
    "patagopelta": (22, 9, 641908357, ["beach", "swamp", "mangrove_swamp", "forest", "flower_forest", "birch_forest", "plains"]),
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
GUSTOS = {"archaeothyris": ("meat, fish or spider eyes", "carne, pescado u ojos de araña"), "patagotitan": ("hay, leaves, wheat or melon", "heno, hojas, trigo o sandía"), "buitreraptor": ("meat, fish or eggs", "carne, pescado o huevos"),
          "patagopelta": ("berries, roots or mushrooms", "bayas, raíces u hongos"), "gasparinisaura": ("berries, apples, carrots or wheat", "bayas, manzanas, zanahorias o trigo"),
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
def corteza(nombre, tonos, surco, semilla, anillos=0):
    """Corteza con grietas verticales onduladas; con anillos, marcas de las ramas caídas."""
    r = random.Random(semilla); img = Image.new("RGBA", (16, 16))
    fases = [(c, r.uniform(0, 6.28), r.uniform(.7, 1.3)) for c in (1, 5, 8, 12)]
    v = ruido(semilla, 4)
    for y in range(16):
        ejes = [(c + int(round(f2 * math.sin(y * math.tau / 16 + f)))) % 16 for c, f, f2 in fases]
        for x in range(16):
            q = min(len(tonos) - 1, int((.6 * v(x, y) + .4 * r.random()) * len(tonos)))
            col = tonos[q]
            if x in ejes and r.random() > .14: col = surco
            elif (x - 1) % 16 in ejes: col = tonos[-1]
            if anillos and y % anillos == anillos - 1 and r.random() > .35: col = tuple(int(c * .8) for c in col)
            img.putpixel((x, y), col + (255,))
    save(img, f"block/{nombre}"); return img


def tablas(nombre, color, semilla):
    """Cuatro tablas con veta a lo largo y una sola junta por tabla."""
    r = random.Random(semilla); img = Image.new("RGBA", (16, 16))
    for f in range(4):
        tono = r.uniform(.95, 1.05); junta = (3, 11, 7, 14)[f]
        for y in range(4):
            veta = r.uniform(.93, 1.04); resto = 0
            for x in range(16):
                if resto <= 0: veta, resto = r.uniform(.92, 1.05), r.randint(4, 9)
                resto -= 1
                k = tono * veta * (.8 if y == 3 else 1.05 if y == 0 else 1) * (.86 if x == junta and y < 3 else 1)
                img.putpixel((x, f * 4 + y), tuple(min(255, int(c * k)) for c in color) + (255,))
    save(img, f"block/{nombre}")


def punta(nombre, corteza_, claro, oscuro):
    img = Image.new("RGBA", (16, 16)); r = random.Random(nombre)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) * .55 + max(abs(x - 7.5), abs(y - 7.5)) * .5
            c = corteza_ if max(abs(x - 7.5), abs(y - 7.5)) > 7 else claro if int(d) % 2 else oscuro
            img.putpixel((x, y), tuple(int(v * r.uniform(.95, 1.04)) for v in c) + (255,))
    save(img, f"block/{nombre}")


def follaje(nombre, tonos, semilla, trazos, largo, inclina, hueco=True):
    """Hojas hechas de ramitas superpuestas, de la más oscura a la más clara."""
    r = random.Random(semilla); img = Image.new("RGBA", (16, 16))
    if not hueco: img.paste(tonos[0] + (255,), (0, 0, 16, 16))
    for i in range(trazos):
        c = tonos[min(len(tonos) - 1, i * len(tonos) // trazos)]
        x, y, dx = r.randrange(16), r.randrange(16), r.choice(inclina)
        for q in range(largo):
            img.putpixel((int(x + dx * q) % 16, (y + q) % 16), c + (255,))
    save(img, f"block/{nombre}")


MADERAS = {"walchia": ([(92, 74, 60), (106, 86, 70), (120, 98, 80), (134, 112, 92)], (60, 46, 38), (190, 152, 108), 5),
           "dicroidium": ([(118, 108, 78), (134, 122, 90), (148, 136, 102), (162, 150, 114)], (84, 76, 52), (206, 188, 128), 4),
           "podocarp": ([(88, 66, 54), (102, 76, 62), (118, 88, 72), (132, 100, 82)], (56, 40, 34), (172, 118, 84), 0),
           "sequoia": ([(124, 66, 44), (140, 76, 50), (156, 86, 58), (170, 98, 66)], (84, 42, 28), (182, 104, 72), 0),
           "sigillaria": ([(84, 88, 62), (98, 102, 72), (112, 116, 84), (126, 128, 94)], (52, 54, 38), (166, 150, 104), 0),
           "cordaites": ([(96, 78, 62), (110, 90, 72), (124, 102, 82), (138, 116, 94)], (62, 50, 40), (178, 134, 94), 9),
           "lepidodendron": ([(74, 72, 62), (88, 86, 72), (102, 98, 82), (118, 112, 94)], (44, 42, 36), (150, 128, 96), 0),
           "araucaria": ([(82, 70, 62), (94, 81, 71), (106, 92, 80), (120, 105, 92)], (58, 48, 42), (196, 156, 106), 7),
           "cheirolepis": ([(122, 76, 52), (138, 88, 60), (152, 99, 68), (168, 113, 80)], (86, 50, 34), (188, 118, 78), 0),
           "nothofagus": ([(120, 114, 106), (136, 130, 120), (150, 144, 134), (166, 160, 150)], (84, 78, 70), (198, 148, 124), 5),
           "ginkgo": ([(104, 92, 72), (120, 106, 84), (134, 120, 96), (148, 134, 108)], (72, 62, 48), (224, 200, 142), 0),
           "palm": ([(132, 116, 94), (144, 128, 104), (156, 140, 114), (166, 150, 124)], (112, 96, 76), (206, 182, 136), 3)}
for n, (tonos, surco, tabla, anillos) in MADERAS.items():
    corteza(f"{n}_log", tonos, surco, sum(map(ord, n)), anillos)
    tablas(f"{n}_planks", tabla, len(n)); punta(f"{n}_log_top", tonos[1], tabla, tuple(int(v * .87) for v in tabla))
# El lepidodendro no tiene grietas sino rombos: la marca que deja cada hoja al caerse.
escamas = Image.new("RGBA", (16, 16)); rl = random.Random(310)
for y in range(16):
    for x in range(16):
        a, b_ = (x * 2 + y) % 16, (x * 2 - y) % 16; borde = a < 2 or b_ < 2; centro = 7 <= a <= 9 and 7 <= b_ <= 9
        c = (44, 42, 36) if borde else (62, 58, 48) if centro else (118, 112, 94) if a > 11 else (96, 92, 76)
        escamas.putpixel((x, y), tuple(int(v * rl.uniform(.93, 1.06)) for v in c) + (255,))
save(escamas, "block/lepidodendron_log")
# Sigillaria: costillas verticales con una hilera de marcas en cada una.
costillas = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        q = x % 4; marca = q in (1, 2) and (y + (x // 4) * 2) % 4 == 0
        c = (50, 52, 36) if q == 0 else (70, 66, 46) if marca else [(0, 0, 0), (110, 114, 82), (126, 130, 96), (94, 98, 70)][q]
        costillas.putpixel((x, y), tuple(int(v * rl.uniform(.94, 1.05)) for v in c) + (255,))
save(costillas, "block/sigillaria_log")
resina = Image.open(ASSETS / "textures/block/araucaria_log.png").convert("RGBA")
for x, y0, y1 in ((6, 3, 12), (7, 2, 14), (8, 3, 13), (9, 4, 9), (5, 5, 8), (8, 13, 15)):
    for y in range(y0, y1):
        resina.putpixel((x, y), ((255, 214, 120) if (x, y) in ((7, 4), (7, 5), (6, 6)) else (236, 150, 36) if x in (7, 6) else (196, 104, 20)) + (255,))
save(resina, "block/resin_log")
follaje("araucaria_leaves", [(22, 50, 34), (32, 72, 46), (44, 92, 56), (64, 116, 70)], 203, 74, 5, (-1, 1))
follaje("cheirolepis_leaves", [(62, 78, 46), (84, 102, 58), (108, 126, 72), (134, 150, 90)], 206, 90, 3, (-1, 0, 1))
follaje("nothofagus_leaves", [(58, 84, 34), (82, 112, 42), (110, 138, 52), (162, 118, 52)], 208, 110, 2, (-1, 0, 1))
follaje("walchia_leaves", [(40, 70, 44), (56, 90, 54), (74, 112, 64), (98, 134, 82)], 320, 84, 4, (-1, 1, 1, -1))
follaje("dicroidium_leaves", [(92, 112, 48), (116, 136, 56), (140, 158, 68), (168, 182, 92)], 321, 58, 6, (-1, 0, 1))
follaje("podocarp_leaves", [(24, 52, 36), (34, 68, 44), (46, 86, 54), (64, 106, 68)], 322, 110, 3, (-1, 0, 1), hueco=True)
follaje("sequoia_leaves", [(38, 74, 34), (54, 94, 42), (72, 116, 52), (98, 140, 68)], 323, 96, 4, (-1, 1))
follaje("sigillaria_leaves", [(58, 88, 48), (80, 114, 60), (104, 138, 72), (136, 166, 92)], 314, 48, 11, (0, 0, 0, 1, -1))
follaje("cordaites_leaves", [(36, 66, 40), (52, 86, 50), (70, 106, 60), (96, 130, 78)], 315, 40, 6, (1, -1, 1, -1, 0))
follaje("lepidodendron_leaves", [(48, 74, 34), (68, 98, 42), (90, 124, 52), (118, 150, 70)], 311, 56, 8, (0, 0, 1, -1))
follaje("ginkgo_leaves", [(170, 126, 30), (204, 158, 44), (228, 186, 62), (242, 210, 98)], 209, 100, 3, (-1, 0, 1))
follaje("palm_leaves", [(52, 88, 34), (74, 116, 44), (98, 142, 56), (124, 164, 72)], 207, 52, 7, (0, 0, 1, -1))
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
for n in [*MADERAS, "resin"]:
    punta_ = "araucaria" if n == "resin" else n
    for sufijo, padre in (("", "cube_column"), ("_horizontal", "cube_column_horizontal")):
        js(ASSETS / f"models/block/{n}_log{sufijo}.json", {"parent": f"minecraft:block/{padre}",
           "textures": {"end": f"{MOD}:block/{punta_}_log_top", "side": f"{MOD}:block/{n}_log"}})
    js(ASSETS / f"blockstates/{n}_log.json", {"variants": {
        "axis=y": {"model": f"{MOD}:block/{n}_log"}, "axis=x": {"model": f"{MOD}:block/{n}_log_horizontal", "x": 90, "y": 90},
        "axis=z": {"model": f"{MOD}:block/{n}_log_horizontal", "x": 90}}})
# Madera petrificada: la misma corteza en tonos de piedra, con vetas de óxido y de sílice en el corte.
petreo = corteza("petrified_log", [(120, 104, 96), (138, 120, 110), (154, 138, 126), (172, 158, 146)], (84, 70, 66), 311)
rp = random.Random(312)
for _ in range(26): petreo.putpixel((rp.randrange(16), rp.randrange(16)), rp.choice([(168, 92, 60), (190, 128, 78), (206, 198, 188)]) + (255,))
save(petreo, "block/petrified_log")
corte = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7, y - 8) + rp.uniform(-.35, .35); borde = max(abs(x - 7.5), abs(y - 7.5)) > 7
        corte.putpixel((x, y), (tuple(int(v * rp.uniform(.94, 1.05)) for v in ((112, 96, 90) if borde else [(172, 122, 96), (188, 148, 122), (156, 104, 84), (180, 156, 140)][int(d / 1.5) % 4])) + (255,)))
save(corte, "block/petrified_log_top")
for sufijo, padre in (("", "cube_column"), ("_horizontal", "cube_column_horizontal")):
    js(ASSETS / f"models/block/petrified_log{sufijo}.json", {"parent": f"minecraft:block/{padre}", "textures": {"end": f"{MOD}:block/petrified_log_top", "side": f"{MOD}:block/petrified_log"}})
js(ASSETS / "blockstates/petrified_log.json", {"variants": {"axis=y": {"model": f"{MOD}:block/petrified_log"},
    "axis=x": {"model": f"{MOD}:block/petrified_log_horizontal", "x": 90, "y": 90}, "axis=z": {"model": f"{MOD}:block/petrified_log_horizontal", "x": 90}}})
# Coquina: arena cementada llena de conchillas.
conchas = Image.new("RGBA", (16, 16)); rc_ = random.Random(313)
for y in range(16):
    for x in range(16): conchas.putpixel((x, y), tuple(int(v * rc_.uniform(.93, 1.04)) for v in (214, 198, 162)) + (255,))
for cx, cy, tono in ((3, 3, (246, 238, 222)), (10, 2, (232, 206, 184)), (14, 7, (244, 234, 214)), (6, 8, (226, 190, 168)), (1, 11, (240, 228, 206)), (11, 12, (248, 240, 226)), (5, 14, (234, 212, 188))):
    for dx, dy, k in ((-1, 0, 1), (0, 0, .9), (1, 0, 1), (-1, -1, .97), (0, -1, 1.02), (1, -1, .97), (0, -2, 1), (-2, 1, .7), (-1, 1, .72), (0, 1, .68), (1, 1, .72)):
        conchas.putpixel(((cx + dx) % 16, (cy + dy) % 16), tuple(min(255, int(v * k)) for v in tono) + (255,))
save(conchas, "block/coquina")
js(ASSETS / "blockstates/coquina.json", {"variants": {"": {"model": f"{MOD}:block/coquina"}}})
js(ASSETS / "models/block/coquina.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/coquina"}})
js(DATA / "loot_table/blocks/time_machine.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:time_machine", sobrevive),
    entrega(f"{MOD}:rift_amber", sobrevive + [{"condition": "minecraft:block_state_property", "block": f"{MOD}:time_machine", "properties": {"lit": "true"}}])]})
js(DATA / "recipe/field_notebook.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:book"}, {"item": "minecraft:feather"}],
    "result": {"id": f"{MOD}:field_notebook"}})
for b in ("petrified_log", "coquina"):
    js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
CORTEZAS = [n for n in MADERAS if n != "palm"]
for n in CORTEZAS:
    js(ASSETS / f"models/block/{n}_wood.json", {"parent": "minecraft:block/cube_column", "textures": {"end": f"{MOD}:block/{n}_log", "side": f"{MOD}:block/{n}_log"}})
    js(ASSETS / f"blockstates/{n}_wood.json", {"variants": {"axis=y": {"model": f"{MOD}:block/{n}_wood"},
        "axis=x": {"model": f"{MOD}:block/{n}_wood", "x": 90, "y": 90}, "axis=z": {"model": f"{MOD}:block/{n}_wood", "x": 90}}})
    js(ASSETS / f"models/item/{n}_wood.json", {"parent": f"{MOD}:block/{n}_wood"})
    js(DATA / f"loot_table/blocks/{n}_wood.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{n}_wood", sobrevive)]})
    js(DATA / f"recipe/{n}_wood.json", {"type": "minecraft:crafting_shaped", "category": "building", "group": "bark", "pattern": ["##", "##"],
       "key": {"#": {"item": f"{MOD}:{n}_log"}}, "result": {"id": f"{MOD}:{n}_wood", "count": 3}})
for n in MADERAS:
    js(ASSETS / f"models/block/{n}_planks.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{n}_planks"}})
    js(ASSETS / f"models/block/{n}_leaves.json", {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped",
       "textures": {"all": f"{MOD}:block/{n}_leaves"}})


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
# Helecho seco: matas amarillentas de los lugares abiertos, donde hoy habría pasto.
seco = Image.new("RGBA", (16, 16)); rs = random.Random(210)
for i in range(26):
    x0 = 7.5 + rs.uniform(-2.5, 2.5); abre = rs.uniform(-7, 7); alto = rs.randint(8, 15) - abs(abre) * .5
    c = rs.choice([(196, 170, 92), (214, 190, 112), (172, 146, 74), (150, 124, 62)])
    for q in range(24):
        k = q / 23; x, y = int(round(x0 + abre * k ** 1.6)), int(round(15 - alto * (1.5 * k - .5 * k * k)))
        if 0 <= x < 16 and 0 <= y < 16: seco.putpixel((x, y), tuple(int(v * (.75 + .35 * k)) for v in c) + (255,))
save(seco, "block/dry_fern")
totora = Image.new("RGBA", (16, 16)); rs = random.Random(211)
for x, alto in ((1, 11), (3, 15), (6, 13), (8, 16), (10, 12), (12, 15), (14, 10)):
    for y in range(alto): totora.putpixel((x, 15 - y), rs.choice([(104, 134, 62), (122, 152, 72), (90, 118, 54)]) + (255,))
for x, y in ((3, 1), (8, 0), (12, 1)):
    for q in range(5): totora.putpixel((x, y + q), (112, 68, 36, 255)); totora.putpixel((x + 1, y + q), (134, 84, 46, 255))
save(totora, "block/cattail")
# Fronda de helecho arborescente, con el raquis a lo largo de x.
fr = Image.new("RGBA", (16, 16)); rs = random.Random(212)
for x in range(16):
    fr.putpixel((x, 7), (92, 78, 44, 255)); fr.putpixel((x, 8), (78, 66, 38, 255))
    if x % 2 == 0:
        largo = 6.5 * math.sin(math.pi * min(1, (x + 3) / 17)) ** .7
        for q in range(1, int(largo) + 1):
            for y, X in ((7 - q, x + q // 3), (8 + q, x + q // 3)):
                for g in (0, 1):
                    if X + g < 16: fr.putpixel((X + g, y), rs.choice([(66, 118, 52), (84, 140, 62), (54, 98, 44)]) + (255,))
save(fr, "block/tree_fern")
def fronda_(eje, signo, giro):
    a = {"x": ([8, 19, 2], [28, 19, 14]), "-x": ([-12, 19, 2], [8, 19, 14]), "z": ([2, 19, 8], [14, 19, 28]), "-z": ([2, 19, -12], [14, 19, 8])}[eje]
    uv = {"x": ([0, 0, 16, 16], 0), "-x": ([16, 0, 0, 16], 0), "z": ([0, 0, 16, 16], 90), "-z": ([0, 0, 16, 16], 270)}[eje]
    cara = {"texture": "#f", "uv": uv[0], **({"rotation": uv[1]} if uv[1] else {})}
    return {"from": a[0], "to": a[1], "shade": False, "rotation": {"origin": [8, 19, 8], "axis": signo, "angle": giro},
            "faces": {"up": cara, "down": cara}}
js(ASSETS / "models/block/tree_fern.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
   "textures": {"f": f"{MOD}:block/tree_fern", "c": f"{MOD}:block/cycad", "t": f"{MOD}:block/palm_log", "particle": f"{MOD}:block/tree_fern"},
   "elements": [{"from": [6, 0, 6], "to": [10, 19, 10], "faces": {f: {"texture": "#t", "uv": [6, 0, 10, 16]} for f in ("north", "south", "west", "east")}},
                fronda_("x", "z", -22.5), fronda_("-x", "z", 22.5), fronda_("z", "x", 22.5), fronda_("-z", "x", -22.5)]
               + [{"from": f_, "to": t_, "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": False},
                   "faces": {k: {"texture": "#c", "uv": [0, 0, 16, 16]} for k in ks}}
                  for f_, t_, ks in (([-4, 15, 8], [20, 29, 8], ("north", "south")), ([8, 15, -4], [8, 29, 20], ("west", "east")))]})
# Nalca: hojas enormes y arrugadas sobre tallos rojizos.
nalca = Image.new("RGBA", (16, 16)); rs = random.Random(220)
for y in range(16):
    for x in range(16):
        a, d = math.atan2(y - 7.5, x - 7.5), math.hypot(x - 7.5, y - 7.5)
        if d < 7.6 + .9 * math.sin(a * 7):
            nervio = abs(math.sin(a * 3.5)) < .16 and d > 1.2 or d < 1.2
            nalca.putpixel((x, y), ((156, 170, 92) if nervio else rs.choice([(62, 104, 44), (72, 118, 50), (54, 92, 40)])) + (255,))
save(nalca, "block/gunnera")
tallos = Image.new("RGBA", (16, 16))
for x0, dx in ((7, 0), (6, -.45), (9, .45), (7, -.2), (8, .2)):
    for q in range(12): tallos.putpixel((int(round(x0 + dx * q)) % 16, 15 - q), ((150, 74, 60) if q % 3 else (122, 58, 50)) + (255,))
save(tallos, "block/gunnera_stem")
def hoja_(a, b, eje, giro):
    c = {"texture": "#c", "uv": [0, 0, 16, 16]}
    return {"from": a, "to": b, "shade": False, "rotation": {"origin": [(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2], "axis": eje, "angle": giro}, "faces": {"up": c, "down": c}}
cruz("gunnera", "gunnera", 16, 0, 14, [hoja_([-7, 12, -5], [9, 12, 11], "z", 22.5), hoja_([8, 14, 2], [24, 14, 18], "z", -22.5),
     hoja_([0, 10, 7], [15, 10, 22], "x", 22.5), hoja_([4, 15, -8], [18, 15, 6], "x", -22.5)], render_type="minecraft:cutout")
m = json.loads((ASSETS / "models/block/gunnera.json").read_text()); m["textures"]["s"] = f"{MOD}:block/gunnera_stem"
for q in m["elements"][:2]:
    for c in q["faces"].values(): c["texture"] = "#s"
js(ASSETS / "models/block/gunnera.json", m)
# Bennettital: tronco en barril con escamas, corona de hojas y flores en los costados.
barril = Image.new("RGBA", (16, 16)); rs = random.Random(221)
for y in range(16):
    for x in range(16):
        # Escamas en rombo, como las bases de las hojas viejas.
        u, v = (x + y) % 4, (x - y) % 4
        barril.putpixel((x, y), ((78, 60, 44) if u == 0 or v == 0 else (150, 122, 86) if u == 1 and v < 3 else rs.choice([(122, 96, 66), (112, 88, 60)])) + (255,))
for cx, cy in ((4, 6), (11, 10), (12, 3)):
    for dx, dy, c in ((0, 0, (244, 214, 110)), (1, 0, (232, 168, 150)), (-1, 0, (232, 168, 150)), (0, 1, (214, 132, 122)), (0, -1, (240, 192, 176))):
        barril.putpixel((cx + dx, cy + dy), c + (255,))
save(barril, "block/bennettite_trunk")
corona = Image.new("RGBA", (16, 16)); rs = random.Random(222)
for i, (abre, alto) in enumerate(((-7, 7), (-5, 11), (-2, 14), (2, 14), (5, 11), (7, 7))):
    for q in range(16):
        k = q / 15; x, y = 7.5 + abre * k, 15 - alto * (1.7 * k - .8 * k * k)
        for d in (-1, 0, 1):
            X, Y = int(round(x + d)), int(round(y + abs(d)))
            if 0 <= X < 16 and 0 <= Y < 16 and (d == 0 or q % 2): corona.putpixel((X, Y), rs.choice([(86, 112, 74), (104, 130, 86), (74, 98, 64)]) + (255,))
save(corona, "block/bennettite")
cruz("bennettite", "bennettite", 26, 8, 17, [caja((3.5, 0, 3.5), (12.5, 9, 12.5), "b"), caja((5, 9, 5), (11, 10.5, 11), "b")], render_type="minecraft:cutout")
m = json.loads((ASSETS / "models/block/bennettite.json").read_text()); m["textures"]["b"] = f"{MOD}:block/bennettite_trunk"; js(ASSETS / "models/block/bennettite.json", m)
lico = Image.new("RGBA", (16, 16)); rs = random.Random(223)
for x, alto in ((1, 5), (3, 8), (5, 6), (7, 10), (9, 7), (11, 9), (13, 5), (15, 7)):
    for y in range(alto):
        for d in (-1, 0, 1):
            if 0 <= x + d < 16 and (d == 0 or y % 2 == 0): lico.putpixel((x + d, 15 - y), rs.choice([(96, 138, 58), (114, 156, 68), (82, 122, 50)]) + (255,))
    if alto > 7: lico.putpixel((x, 15 - alto), (206, 190, 110, 255))
save(lico, "block/clubmoss")
# Lirio de mar: tallo de anillos y corona de brazos con plumitas.
tallo = Image.new("RGBA", (16, 16)); rs = random.Random(305)
for y in range(16):
    for x in (7, 8): tallo.putpixel((x, y), ((214, 186, 150) if y % 3 else (150, 116, 90)) + (255,))
    if y % 3 == 0: tallo.putpixel((6, y), (176, 140, 108, 255)); tallo.putpixel((9, y), (176, 140, 108, 255))
save(tallo, "block/crinoid_stem")
lirio = Image.new("RGBA", (16, 16))
for y in range(11, 16):
    for x in (7, 8): lirio.putpixel((x, y), ((214, 186, 150) if y % 3 else (150, 116, 90)) + (255,))
for x in range(5, 11):
    for y in range(9, 12):
        if abs(x - 7.5) < 3.4 - (y - 9): lirio.putpixel((x, y), rs.choice([(196, 92, 96), (178, 76, 84)]) + (255,))
for abre in (-7, -4.5, -1.6, 1.6, 4.5, 7):
    for q in range(18):
        k = q / 17; X, Y = 7.5 + abre * (k ** .75), 9 - 9 * k * (1.15 - .28 * abs(abre) / 7 * k)
        for d in (-1, 0, 1):
            px, py = int(round(X + d)), int(round(Y + abs(d)))
            if 0 <= px < 16 and 0 <= py < 16 and (d == 0 or q % 2): lirio.putpixel((px, py), rs.choice([(226, 118, 112), (238, 146, 130), (206, 98, 104)] if d == 0 else [(244, 186, 160), (236, 164, 146)]) + (255,))
save(lirio, "block/crinoid")
for n in ("crinoid", "crinoid_stem"): js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{MOD}:block/{n}"}})
js(ASSETS / "blockstates/crinoid.json", {"variants": {f"crown={str(c).lower()}": {"model": f"{MOD}:block/crinoid{'' if c else '_stem'}"} for c in (True, False)}})
js(ASSETS / "models/item/crinoid.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/crinoid"}})
js(DATA / "loot_table/blocks/crinoid.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:crinoid", sobrevive)]})
js(DATA / "recipe/crinoid_dye.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": f"{MOD}:crinoid"}], "result": {"id": "minecraft:pink_dye", "count": 1}})
# ---------- variantes: cada planta tiene varios dibujos, y el juego elige según el lugar ----------
VARIANTES = {}
def lienzo(): return Image.new("RGBA", (32, 32))
def punto(img, x, y, c, k=1.0):
    x, y = int(round(x)), int(round(y))
    if 0 <= x < 32 and 0 <= y < 32: img.putpixel((x, y), tuple(max(0, min(255, int(v * k))) for v in c) + (255,))
def curva(x0, alto, cae, vence=0.0):
    """Puntos de un tallo que se inclina hacia la punta; con "vence", la punta vuelve a bajar."""
    n = int(alto * 1.6) + 2
    return [(x0 + cae * (q / n) ** 1.8, 31 - alto * ((1 + vence) * q / n - vence * (q / n) ** 2.6)) for q in range(n + 1)]


def dibujar_totora(r):
    im = lienzo(); n = r.randint(5, 6)
    for i in range(n):
        # Las hojas salen juntas y se abren en abanico; algunas se doblan.
        lado = i / (n - 1) * 2 - 1; c = r.choice([(104, 134, 62), (122, 152, 72), (88, 116, 54)])
        ps = curva(15.5 + lado * 3.4, r.uniform(12, 21) - abs(lado) * 3, lado * r.uniform(4, 8.5) + r.uniform(-1, 1), r.uniform(0, .8))
        for q, (x, y) in enumerate(ps): punto(im, x, y, c, .72 + .4 * q / len(ps))
    altos = r.sample([15, 18.5, 22, 25.5], r.randint(1, 3)); 
    for k, alto in enumerate(altos):
        lado = (k - (len(altos) - 1) / 2) + r.uniform(-.4, .4); ps = curva(15.5 + lado * 2, alto, lado * r.uniform(2.5, 5.5))
        for q, (x, y) in enumerate(ps): punto(im, x, y, (134, 146, 82), .75 + .3 * q / len(ps))
        for x, y in ps[int(len(ps) * .7):int(len(ps) * .93)]:
            punto(im, x, y, (118, 72, 38)); punto(im, x + 1, y, (88, 52, 28))
    return im


def dibujar_cola(r):
    im = lienzo()
    for x0 in r.sample([8, 11, 14, 17, 20, 23], r.randint(4, 5)):
        alto = r.uniform(9, 20); ps = curva(x0, alto, (x0 - 15.5) * .5 + r.uniform(-2.5, 2.5)); nudo = 0
        for q, (x, y) in enumerate(ps):
            sube = 31 - y
            if sube - nudo >= 3 and sube > 3:
                nudo = sube; largo = 1 + 3.2 * (1 - sube / (alto + 2))
                for s in (-1, 1):
                    for d in range(1, int(round(largo)) + 1): punto(im, x + s * d, y - d * .6, (132, 178, 100), 1.05 - .08 * d)
                punto(im, x, y, (62, 92, 58))
            else: punto(im, x, y, (100, 150, 82), .8 + .3 * q / len(ps))
    return im


def dibujar_seco(r):
    im = lienzo(); n = r.randint(5, 6)
    for i in range(n):
        lado = i / (n - 1) * 2 - 1; abre = lado * r.uniform(9, 13) + r.uniform(-1, 1)
        c = r.choice([(198, 172, 96), (212, 188, 114), (176, 148, 80), (158, 130, 72)])
        ps = curva(15.5 + lado * 1.5, r.uniform(9, 16) - abs(lado) * 3.5, abre, r.uniform(.5, 1.2))
        for q, (x, y) in enumerate(ps):
            k = q / len(ps); punto(im, x, y, c, .62 + .3 * k)
            # Foliolos sueltos, alternados arriba y abajo del eje.
            if k > .3 and q % 3 != 1:
                s = -1 if q % 3 == 0 else 1
                for d in range(1, 3 if .35 < k < .8 else 2): punto(im, x, y + s * d, c, 1.0 + .1 * k if s < 0 else .82)
    return im


def dibujar_lico(r):
    im = lienzo()
    for x0 in range(6, 27, 3):
        c = r.choice([(96, 138, 58), (112, 152, 66), (84, 124, 52)]); ps = curva(x0 + r.uniform(-1, 1), r.uniform(4, 10), r.uniform(-3.5, 3.5))
        for q, (x, y) in enumerate(ps):
            punto(im, x, y, c)
            if q % 3 == 0: punto(im, x - 1, y, c, .85); punto(im, x + 1, y, c, 1.12)
        if r.random() < .45: punto(im, ps[-1][0], ps[-1][1] - 1, (210, 192, 112)); punto(im, ps[-1][0], ps[-1][1] - 2, (222, 206, 130))
    return im


for n, dibujar_ in (("cattail", dibujar_totora), ("horsetail", dibujar_cola), ("dry_fern", dibujar_seco), ("clubmoss", dibujar_lico)):
    VARIANTES[n] = []
    for i in range(4):
        im = dibujar_(random.Random(f"{n}{i}")); t_ = n if i == 0 else f"{n}_{i}"
        save(im, f"block/{t_}"); cruz(t_, t_, 32, 0, 32, render_type="minecraft:cutout"); VARIANTES[n].append(t_)
for n, medidas in (("cycad", ((26, 3, 20), (22, 3, 16), (30, 3, 23))), ("bennettite", ((26, 8, 17), (22, 8, 14)))):
    VARIANTES[n] = [n]; base_ = json.loads((ASSETS / f"models/block/{n}.json").read_text())
    for i, (a_, b_, c_) in enumerate(medidas[1:], 1):
        cruz(f"{n}_{i}", n, a_, b_, c_); m = json.loads((ASSETS / f"models/block/{n}_{i}.json").read_text())
        base2 = json.loads(json.dumps(base_)); base2["elements"][:2] = m["elements"]; js(ASSETS / f"models/block/{n}_{i}.json", base2)
        VARIANTES[n].append(f"{n}_{i}")
VARIANTES |= {"gunnera": ["gunnera"], "tree_fern": ["tree_fern"], "palm_crown": ["palm_crown"], "psaronius_crown": ["psaronius_crown"], "medullosa": ["medullosa", "medullosa_1"], "clathropteris": ["clathropteris", "clathropteris_1"]}
# Clathropteris: un tallo y una hoja en abanico, con los bordes dentados.
fp = Image.new("RGBA", (32, 32)); rf_ = random.Random(318)
for cx, cy, rr in ((9, 9, 9), (23, 12, 8), (15, 19, 7)):
    for y in range(cy, 32):
        fp.putpixel((min(31, int(cx + (15.5 - cx) * ((y - cy) / (32 - cy)) ** 1.5)), y), (98, 92, 50, 255))
    for y in range(32):
        for x in range(32):
            a, d = math.atan2(y - cy, x - cx), math.hypot(x - cx, (y - cy) * 1.7)
            if d < rr * (.82 + .18 * math.sin(a * 9)) and y <= cy + 3:
                nervio = abs(math.sin(a * 4.5)) < .2
                fp.putpixel((x, y), ((146, 160, 84) if nervio else rf_.choice([(66, 116, 58), (82, 134, 66), (56, 100, 50)])) + (255,))
save(fp, "block/clathropteris")
cruz("clathropteris", "clathropteris", 24, 0, 20, render_type="minecraft:cutout"); cruz("clathropteris_1", "clathropteris", 19, 0, 15, render_type="minecraft:cutout")
# Medullosa: helecho con semillas, un arbusto de frondas arqueadas.
fm = Image.new("RGBA", (32, 32)); rm = random.Random(316)
for lado, largo_, alto_ in ((-1, 14, 20), (1, 14, 22), (-1, 9, 28), (1, 8, 27), (-1, 15, 11), (1, 15, 12)):
    for q in range(40):
        k = q / 39; x, y = 15.5 + lado * largo_ * k ** .9, 31 - alto_ * math.sin(min(1, k * 1.25) * math.pi / 2) + 5 * k ** 3
        def pm(a, b, c):
            if 0 <= int(a) < 32 and 0 <= int(b) < 32: fm.putpixel((int(a), int(b)), c + (255,))
        pm(x, y, (92, 98, 48))
        if q % 3 == 0 and k > .2:
            for d in range(1, 4):
                pm(x + lado * d * .5, y + d, rm.choice([(74, 122, 52), (92, 142, 62), (112, 160, 76)])); pm(x + lado * d * .7, y - d, rm.choice([(74, 122, 52), (92, 142, 62)]))
    if largo_ > 12: pm(15.5 + lado * largo_ * .7, 31 - alto_ * .9 + 3, (164, 108, 52)); pm(15.5 + lado * largo_ * .7, 31 - alto_ * .9 + 4, (142, 88, 42))
save(fm, "block/medullosa")
cruz("medullosa", "medullosa", 30, 0, 26, render_type="minecraft:cutout"); cruz("medullosa_1", "medullosa", 25, 0, 20, render_type="minecraft:cutout")

# Palmera: tronco fino con anillos y una copa de hojas largas que se arquean.
js(ASSETS / "models/block/palm_trunk.json", {"parent": "minecraft:block/block", "textures": {"s": f"{MOD}:block/palm_log", "e": f"{MOD}:block/palm_log_top", "particle": f"{MOD}:block/palm_log"},
   "elements": [{"from": [4.5, 0, 4.5], "to": [11.5, 16, 11.5], "faces": {**{f: {"texture": "#s", "uv": [4, 0, 11, 16]} for f in ("north", "south", "west", "east")},
                 **{f: {"texture": "#e", "uv": [4, 4, 11, 11], "cullface": f} for f in ("up", "down")}}},
                {"from": [4, 0, 4], "to": [12, 2, 12], "faces": {f: {"texture": "#s", "uv": [4, 0, 12, 2]} for f in CARAS}},
                {"from": [4, 8, 4], "to": [12, 10, 12], "faces": {f: {"texture": "#s", "uv": [4, 8, 12, 10]} for f in CARAS}}]})
# Calamites: tallo acanalado con un nudo por bloque y una corona de hojas en cada nudo.
tallo = Image.new("RGBA", (16, 16)); rk = random.Random(312)
for y in range(16):
    for x in range(16):
        c = (62, 74, 36) if y in (13, 14) else (150, 164, 92) if y == 12 else [(112, 134, 62), (132, 152, 74), (94, 116, 52)][x % 3]
        tallo.putpixel((x, y), tuple(int(v * rk.uniform(.94, 1.06)) for v in c) + (255,))
save(tallo, "block/calamites")
corona = Image.new("RGBA", (16, 16))
for i in range(15):
    dx = (i - 7) / 7
    for q in range(12):
        t_ = q / 11; X, Y = int(round(8 + dx * 8 * t_ - (dx > 0))), int(round(14 - 12 * t_ * (1 - .45 * abs(dx)) + 5 * t_ * t_ * abs(dx)))
        if 0 <= X < 16 and 0 <= Y < 16: corona.putpixel((X, Y), rk.choice([(84, 118, 46), (104, 140, 58), (128, 162, 74)]) + (255,))
save(corona, "block/calamites_whorl")
plano = lambda uv, **k: {**k, "shade": False, "faces": {f: {"texture": "#h", "uv": uv} for f in ("north", "south")}}
js(ASSETS / "models/block/calamites.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"s": f"{MOD}:block/calamites", "h": f"{MOD}:block/calamites_whorl", "particle": f"{MOD}:block/calamites"},
   "elements": [{"from": [5.5, 0, 5.5], "to": [10.5, 16, 10.5], "faces": {**{f: {"texture": "#s", "uv": [5, 0, 10, 16]} for f in ("north", "south", "west", "east")},
                 **{f: {"texture": "#s", "uv": [5, 5, 10, 10], "cullface": f} for f in ("up", "down")}}}]
              + [plano([0, 0, 16, 16], **{"from": [-3, 1, 8], "to": [19, 18, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": g_}}) for g_ in (-45, 0, 45)]})
js(ASSETS / "blockstates/calamites.json", {"variants": {"": [{"model": f"{MOD}:block/calamites", "y": g_} for g_ in (0, 90, 180, 270)]}})
# Turba: barro oscuro con fibras de planta.
turba = Image.new("RGBA", (16, 16)); vt = ruido(313, 4)
for y in range(16):
    for x in range(16):
        k = .8 + .4 * vt(x, y); turba.putpixel((x, y), tuple(int(v * k * rk.uniform(.92, 1.08)) for v in (52, 38, 28)) + (255,))
for i in range(13):
    x, y, c = rk.randrange(16), rk.randrange(16), rk.choice([(98, 74, 46), (78, 60, 38), (112, 92, 58)])
    for q in range(rk.randint(2, 5)): turba.putpixel(((x + q) % 16, (y + q // 3) % 16), c + (255,))
save(turba, "block/peat")
# Concha: costillas curvas sobre nácar, clara y oscura.
for n, tonos in (("ammonite_shell", [(218, 198, 160), (226, 208, 172), (232, 216, 184), (202, 178, 138)]), ("ammonite_rib", [(138, 84, 56), (146, 90, 60), (156, 100, 66), (120, 70, 48)])):
    img = Image.new("RGBA", (16, 16)); vc = ruido(len(n), 4)
    for y in range(16):
        for x in range(16):
            f_ = (x + int(round(1.6 * math.sin(y * math.tau / 16)))) % 4
            brillo = (.96 + .1 * vc(x, y)) * rk.uniform(.97, 1.03)
            img.putpixel((x, y), tuple(min(255, int(v * brillo)) for v in tonos[(3, 0, 2, 1)[f_]]) + (255,))
    save(img, f"block/{n}")
# Ceniza, yeso y azufre.
ceniza = Image.new("RGBA", (16, 16)); re_ = random.Random(330); vz = ruido(330, 4)
for y in range(16):
    for x in range(16):
        k = 132 + 26 * vz(x, y) + re_.uniform(-7, 7); ceniza.putpixel((x, y), (int(k), int(k * .985), int(k * .96), 255))
for i in range(9): ceniza.putpixel((re_.randrange(16), re_.randrange(16)), (92, 88, 86, 255))
save(ceniza, "block/ash")
yeso = Image.new("RGBA", (16, 16)); vy = ruido(331, 8)
for y in range(16):
    for x in range(16):
        k = .9 + .12 * vy(x, y) + (.05 if (x + 2 * y) % 7 == 0 else 0) + re_.uniform(-.015, .015); yeso.putpixel((x, y), tuple(min(255, int(v * k)) for v in (242, 232, 224)) + (255,))
for x, y, l_ in ((2, 3, 5), (9, 7, 6), (4, 12, 4), (12, 1, 3)):
    for q in range(l_): yeso.putpixel(((x + q) % 16, (y + q // 2) % 16), (206, 186, 178, 255))
save(yeso, "block/gypsum")
azufre = Image.new("RGBA", (16, 16)); vs = ruido(332, 4)
for y in range(16):
    for x in range(16):
        q = vs(x, y); c = (222, 200, 70) if q > .62 else (204, 178, 52) if q > .4 else (178, 150, 48) if q > .2 else (188, 178, 140)
        azufre.putpixel((x, y), tuple(int(v * re_.uniform(.94, 1.05)) for v in c) + (255,))
save(azufre, "block/sulfur")
# Tronco quemado: escamas de carbón con grietas claras.
quemado = corteza("charred_log", [(30, 28, 27), (40, 37, 36), (50, 46, 45), (62, 57, 55)], (14, 12, 12), 333); rq_ = random.Random(333)
for i in range(7):
    x, y = rq_.randrange(16), rq_.randrange(16)
    for q in range(rq_.randint(1, 3)): quemado.putpixel((x, (y + q) % 16), (96, 90, 86, 255))
save(quemado, "block/charred_log"); punta("charred_log_top", (30, 27, 26), (62, 54, 48), (40, 36, 34))
js(ASSETS / "models/block/charred_log.json", {"parent": "minecraft:block/cube_column", "textures": {"end": f"{MOD}:block/charred_log_top", "side": f"{MOD}:block/charred_log"}})
js(ASSETS / "blockstates/charred_log.json", {"variants": {"axis=y": {"model": f"{MOD}:block/charred_log"}, "axis=x": {"model": f"{MOD}:block/charred_log", "x": 90, "y": 90}, "axis=z": {"model": f"{MOD}:block/charred_log", "x": 90}}})
# Gastrolitos: cuatro cantos pulidos.
piedra_ = Image.new("RGBA", (16, 16)); rg_ = random.Random(334)
for cx, c in ((0, (168, 120, 96)), (1, (130, 138, 142)), (2, (190, 176, 150)), (3, (112, 96, 104))):
    for y in range(16):
        for x in range(4): piedra_.putpixel((cx * 4 + x, y), tuple(min(255, int(v * (1.22 if x == 1 and y % 4 == 1 else .8 if y % 4 == 3 else 1) * rg_.uniform(.97, 1.03))) for v in c) + (255,))
save(piedra_, "block/gastrolith")
def canto(a, b, i): return {"from": a, "to": b, "faces": {f: {"texture": "#t", "uv": [i * 4, 0, i * 4 + 4, 4]} for f in CARAS}}
js(ASSETS / "models/block/gastrolith.json", {"parent": "minecraft:block/block", "textures": {"t": f"{MOD}:block/gastrolith", "particle": f"{MOD}:block/gastrolith"},
    "elements": [canto([4, 0, 5], [8, 3, 8], 0), canto([9, 0, 7], [12, 2, 11], 1), canto([5, 0, 10], [8, 2, 12], 2), canto([9, 0, 3], [11, 2, 5], 3), canto([6, 0, 8.5], [7.5, 1, 9.8], 1)]})
js(ASSETS / "blockstates/gastrolith.json", {"variants": {"": [{"model": f"{MOD}:block/gastrolith", "y": g_} for g_ in (0, 90, 180, 270)]}})
icono_ = Image.new("RGBA", (16, 16))
for cx, cy, rx_, ry_, c in ((5, 6, 3.6, 2.8, (168, 120, 96)), (11, 9, 3.2, 2.6, (130, 138, 142)), (5.5, 12, 2.8, 2.1, (190, 176, 150))):
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - cx) / rx_, (y - cy) / ry_)
            if d <= 1: icono_.putpixel((x, y), tuple(min(255, int(v * (1.25 if d < .5 and y < cy and x < cx + 1 else .62 if d > .8 else 1))) for v in c) + (255,))
save(icono_, "item/gastrolith")
js(ASSETS / "models/item/gastrolith.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/gastrolith"}})
js(DATA / "loot_table/blocks/gastrolith.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:gastrolith", sobrevive)]})
js(DATA / "recipe/charcoal_from_charred_log.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": f"{MOD}:charred_log"}], "result": {"id": "minecraft:charcoal", "count": 2}})
js(DATA / "recipe/gunpowder_from_sulfur.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": f"{MOD}:sulfur"}, {"item": "minecraft:charcoal"}], "result": {"id": "minecraft:gunpowder", "count": 2}})
js(ASSETS / "models/item/charred_log.json", {"parent": f"{MOD}:block/charred_log"})
js(DATA / "loot_table/blocks/charred_log.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:charred_log", sobrevive)]})
for b in ("peat", "ammonite_shell", "ammonite_rib", "ash", "gypsum", "sulfur"):
    js(ASSETS / f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{b}"}})
    js(ASSETS / f"blockstates/{b}.json", {"variants": {"": {"model": f"{MOD}:block/{b}"}}})
for b in ("peat", "ammonite_shell", "ammonite_rib", "ash", "gypsum", "sulfur", "calamites"):
    js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
js(DATA / "recipe/coal_from_peat.json", {"type": "minecraft:smelting", "category": "misc", "cookingtime": 200, "experience": .1,
    "ingredient": {"item": f"{MOD}:peat"}, "result": {"id": "minecraft:coal"}})
js(RES / "data/minecraft/tags/block/dirt.json", {"values": [f"{MOD}:peat", f"{MOD}:ash"]})
js(ASSETS / "blockstates/palm_trunk.json", {"variants": {"": [{"model": f"{MOD}:block/palm_trunk", "y": g_} for g_ in (0, 90, 180, 270)]}})
js(DATA / "loot_table/blocks/palm_trunk.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:palm_log", sobrevive)]})
VERDE_PALMA = [(58, 96, 38), (78, 122, 46), (100, 146, 58), (128, 168, 76)]
perfil = Image.new("RGBA", (64, 64)); rp = random.Random(230)
def pp(x, y, c, k=1.0):
    x, y = int(round(x)), int(round(y))
    if 0 <= x < 48 and 0 <= y < 40: perfil.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
for lado in (-1, 1):
    for sube, largo, cae in ((13, 22, 24), (6, 23, 21), (15, 13, 5)):
        for q in range(60):
            k = q / 59; x = 23.5 + lado * largo * k; y = 22 - sube * math.sin(min(1, k * 1.7) * math.pi / 2) + cae * k ** 2.4
            pp(x, y, (118, 128, 60) if k < .6 else (104, 142, 60)); hoja_l = 7.5 * math.sin(math.pi * min(1, .12 + k * .95)) ** .6
            if q % 2 == 0:
                c = rp.choice(VERDE_PALMA[1:] if k > .3 else VERDE_PALMA[:3])
                for d in range(1, int(hoja_l) + 1): pp(x + lado * d * .45, y + d, c, 1.05 - .035 * d)
                for d in range(1, int(hoja_l * .45) + 1): pp(x + lado * d * .6, y - d, c, 1.12)
save(perfil, "block/palm_crown")
planta_ = Image.new("RGBA", (32, 32)); rp = random.Random(231)
for x in range(26):
    ancho_ = 7 * math.sin(math.pi * min(1, (x + 3) / 28)) ** .6
    for d in range(1, int(ancho_) + 1):
        if x % 2 == 0 or d < 3:
            for s in (-1, 1): planta_.putpixel((min(31, x + d // 2), 8 + s * d - (s > 0)), rp.choice(VERDE_PALMA) + (255,))
    planta_.putpixel((x, 7), (120, 112, 62, 255)); planta_.putpixel((x, 8), (104, 98, 54, 255))
save(planta_, "block/palm_frond")
def vertical_(giro):
    c = {"texture": "#c", "uv": [0, 0, 12, 10]}; r_ = {"rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}} if giro else {}
    return [{"from": [-16, -8, 8], "to": [32, 32, 8], "shade": False, **r_, "faces": {"north": c, "south": c}},
            {"from": [8, -8, -16], "to": [8, 32, 32], "shade": False, **r_, "faces": {"west": c, "east": c}}]
def techo_(eje):
    a_, b_, ax, an, gi, uv = {"x": ([8, 11, 0], [32, 11, 16], "z", -22.5, 0, [0, 0, 12, 8]), "-x": ([-16, 11, 0], [8, 11, 16], "z", 22.5, 0, [12, 0, 0, 8]),
                              "z": ([0, 11, 8], [16, 11, 32], "x", 22.5, 90, [0, 0, 12, 8]), "-z": ([0, 11, -16], [16, 11, 8], "x", -22.5, 270, [0, 0, 12, 8])}[eje]
    c = {"texture": "#f", "uv": uv, **({"rotation": gi} if gi else {})}
    return {"from": a_, "to": b_, "shade": False, "rotation": {"origin": [8, 11, 8], "axis": ax, "angle": an}, "faces": {"up": c, "down": c}}
js(ASSETS / "models/block/palm_crown.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
   "textures": {"c": f"{MOD}:block/palm_crown", "f": f"{MOD}:block/palm_frond", "t": f"{MOD}:block/palm_log", "particle": f"{MOD}:block/palm_leaves"},
   "elements": [{"from": [5, 0, 5], "to": [11, 9, 11], "faces": {f: {"texture": "#t", "uv": [5, 0, 11, 9]} for f in CARAS}}]
               + vertical_(False) + vertical_(True) + [techo_(e_) for e_ in ("x", "-x", "z", "-z")]})
# Psaronius: la misma forma con frondas más verdes y un tronco de raíces enredadas.
def teñir(origen, destino, k):
    img = Image.open(ASSETS / f"textures/block/{origen}.png").convert("RGBA")
    for y in range(img.height):
        for x in range(img.width):
            c = img.getpixel((x, y)); img.putpixel((x, y), tuple(min(255, int(v * f)) for v, f in zip(c, k)) + (c[3],))
    save(img, f"block/{destino}")
teñir("palm_crown", "psaronius_crown", (.72, .98, 1.0)); teñir("palm_frond", "psaronius_frond", (.72, .98, 1.0))
raices = Image.new("RGBA", (16, 16)); rz = random.Random(317)
raices.paste((52, 38, 28, 255), (0, 0, 16, 16))
for i in range(26):
    x, c = rz.randrange(16), rz.choice([(92, 68, 46), (110, 82, 56), (74, 54, 38), (124, 96, 66)])
    y0 = rz.randrange(16)
    for q in range(rz.randint(5, 13)): raices.putpixel(((x + (q // 4) * (1 if i % 2 else -1)) % 16, (y0 + q) % 16), c + (255,))
save(raices, "block/psaronius_trunk")
js(ASSETS / "models/block/psaronius_trunk.json", {"parent": "minecraft:block/block", "textures": {"s": f"{MOD}:block/psaronius_trunk", "particle": f"{MOD}:block/psaronius_trunk"},
   "elements": [{"from": [3.5, 0, 3.5], "to": [12.5, 16, 12.5], "faces": {**{f: {"texture": "#s", "uv": [3, 0, 12, 16]} for f in ("north", "south", "west", "east")},
                 **{f: {"texture": "#s", "uv": [3, 3, 12, 12], "cullface": f} for f in ("up", "down")}}}]})
js(ASSETS / "blockstates/psaronius_trunk.json", {"variants": {"": [{"model": f"{MOD}:block/psaronius_trunk", "y": g_} for g_ in (0, 90, 180, 270)]}})
copa_ = json.loads((ASSETS / "models/block/palm_crown.json").read_text())
copa_["textures"] = {"c": f"{MOD}:block/psaronius_crown", "f": f"{MOD}:block/psaronius_frond", "t": f"{MOD}:block/psaronius_trunk", "particle": f"{MOD}:block/psaronius_crown"}
js(ASSETS / "models/block/psaronius_crown.json", copa_)
js(ASSETS / "models/item/psaronius_crown.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/psaronius_crown"}})
js(ASSETS / "models/item/psaronius_trunk.json", {"parent": f"{MOD}:block/psaronius_trunk"})
for b in ("psaronius_trunk", "psaronius_crown"):
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
js(ASSETS / "models/item/palm_crown.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/palm_crown"}})
js(DATA / "loot_table/blocks/palm_crown.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:palm_crown", sobrevive)]})
# Brea: negra y brillante, con burbujas.
brea = Image.new("RGBA", (16, 16)); rb = random.Random(232); vb, vc = ruido(232, 8), ruido(233, 4)
for y in range(16):
    for x in range(16):
        # Casi lisa, con reflejos anchos y suaves que no delatan la repetición.
        q = vb(x, y) * .7 + vc(x, y) * .3; k = 19 + 15 * q + (7 if .5 < q < .55 else 0) + rb.uniform(-1.2, 1.2)
        brea.putpixel((x, y), (int(k * 1.02), int(k * .94), int(k * 1.08), 255))
save(brea, "block/tar")
# Quieta: la misma superficie con una burbuja que se infla y revienta. Corriendo: vetas que bajan despacio.
CUADROS = 16
quieta = Image.new("RGBA", (16, 16 * CUADROS))
for f in range(CUADROS):
    img = brea.copy()
    for cx, cy, desfase in ((4, 5, 0), (11, 11, 7)):
        e = (f - desfase) % CUADROS
        if e < 9:
            radio = .6 + e * .3
            for y in range(16):
                for x in range(16):
                    d = math.hypot(x - cx, y - cy)
                    if d <= radio:
                        k = 74 if x < cx and y < cy and d > radio * .4 else 40 if d > radio - 1 else 28
                        img.putpixel((x, y), (k, int(k * .93), int(k * 1.06), 255))
        elif e < 12:
            for a in range(12):
                x, y = int(cx + math.cos(a * math.tau / 12) * (e - 6)), int(cy + math.sin(a * math.tau / 12) * (e - 6)); img.putpixel((x % 16, y % 16), (46, 42, 50, 255))
    quieta.paste(img, (0, 16 * f))
save(quieta, "block/tar_still"); js(ASSETS / "textures/block/tar_still.png.mcmeta", {"animation": {"frametime": 5}})
corre = Image.new("RGBA", (32, 32 * 32)); vf = ruido(234, 8)
for f in range(32):
    for y in range(32):
        for x in range(32):
            q = vf(x % 16, ((y - f) % 32) / 2 % 16); k = 18 + 20 * q
            corre.putpixel((x, 32 * f + y), (int(k * 1.02), int(k * .94), int(k * 1.08), 255))
save(corre, "block/tar_flow"); js(ASSETS / "textures/block/tar_flow.png.mcmeta", {"animation": {"frametime": 4}})
js(ASSETS / "models/block/tar.json", {"textures": {"particle": f"{MOD}:block/tar"}})
js(ASSETS / "blockstates/tar.json", {"variants": {"": {"model": f"{MOD}:block/tar"}}})
(DATA / "loot_table/blocks/tar.json").unlink(missing_ok=True)
pedazo = Image.new("RGBA", (16, 16)); rt = random.Random(235)
for y in range(16):
    for x in range(16):
        d = math.hypot((x - 7.5) / 5.6, (y - 9) / 4.4) + .12 * math.sin(math.atan2(y - 9, x - 7.5) * 5)
        if d < 1:
            k = 88 if d < .5 and x < 7 and y < 8 else 24 if d > .82 else 40 + rt.randint(-4, 4); pedazo.putpixel((x, y), (k, int(k * .94), int(k * 1.06), 255))
save(pedazo, "item/tar")
js(ASSETS / "models/item/tar.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/tar"}})
balde = Image.new("RGBA", (16, 16))
for y in range(3, 15):
    borde_ = 2 + max(0, y - 6) // 3
    for x in range(borde_, 16 - borde_):
        orilla = x in (borde_, 15 - borde_) or y == 14
        k = 96 if orilla else 216 - 9 * abs(x - 6)
        balde.putpixel((x, y), (k, k, int(k * 1.03), 255))
for y in range(3, 7):
    for x in range(3, 13):
        if (y in (4, 5) and 3 <= x <= 12) or (y in (3, 6) and 5 <= x <= 10): balde.putpixel((x, y), (62, 58, 66, 255) if (x, y) in ((5, 4), (6, 4)) else (30, 27, 32, 255))
save(balde, "item/tar_bucket")
js(ASSETS / "models/item/tar_bucket.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/tar_bucket"}})
js(DATA / "recipe/tar_from_bucket.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": f"{MOD}:tar_bucket"}], "result": {"id": f"{MOD}:tar", "count": 4}})
js(RES / "data/neoforge/data_maps/item/furnace_fuels.json", {"values": {f"{MOD}:tar": {"burn_time": 2400}, f"{MOD}:peat": {"burn_time": 600}}})
js(RES / "data/minecraft/tags/block/climbable.json", {"values": [f"{MOD}:tar"]})
js(DATA / "recipe/torch_from_tar.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["T", "S"],
   "key": {"T": {"item": f"{MOD}:tar"}, "S": {"item": "minecraft:stick"}}, "result": {"id": "minecraft:torch", "count": 8}})
# Plantas flotantes.
loto = Image.new("RGBA", (16, 16)); rs = random.Random(213)
for cx, cy, rad in ((5, 6, 5.2), (11.5, 11, 4.2)):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d < rad:
                nervio = int((math.atan2(y - cy, x - cx) + math.pi) * 8 / math.tau * 2) % 4 == 0 and d > 1
                loto.putpixel((x, y), ((128, 172, 104) if nervio else (62, 116, 66) if d > rad - 1 else rs.choice([(84, 142, 80), (92, 150, 86)])) + (255,))
save(loto, "block/lotus")
flor = Image.new("RGBA", (16, 16))
for y, fila in enumerate(("......a..a......", "...a..bb.b..a...", "...bb.bcbb.bb...", "....bcbccbcb....", ".aabbcccccbbbaa.", "...bbccyycccb...",
                          "....bbcyycbb....", "......bbbb......")):
    for x, q in enumerate(fila):
        if q != ".": flor.putpixel((x, y), {"a": (222, 130, 160), "b": (238, 168, 188), "c": (250, 214, 220), "y": (240, 206, 96)}[q] + (255,))
for y in range(8, 16): flor.putpixel((7, y), (92, 140, 72, 255)); flor.putpixel((8, y), (74, 120, 60, 255))
save(flor, "block/lotus_flower")
def dibujar_azolla(r):
    """Muchas plantitas ramificadas, sueltas o pegadas; el borde de cada una se pone rojizo."""
    im = lienzo()
    for _ in range(r.randint(11, 15)):
        a, d = r.uniform(0, math.tau), 11 * r.random() ** .6; cx, cy = 15.5 + d * math.cos(a), 15.5 + d * math.sin(a)
        rojo = r.random() < .3; giro_ = r.uniform(0, math.tau)
        for rama in range(r.randint(4, 6)):
            b = giro_ + rama * math.tau / 5 + r.uniform(-.25, .25); largo = r.randint(2, 4)
            for q in range(largo + 1):
                x, y = cx + q * math.cos(b), cy + q * math.sin(b); punta_c = q >= largo - 1
                c = (168, 84, 62) if rojo and punta_c else (142, 108, 62) if rojo else (124, 158, 78) if punta_c else r.choice([(86, 124, 60), (98, 136, 66)])
                punto(im, x, y, c)
                if q in (1, 2): punto(im, x + math.cos(b + 1.4), y + math.sin(b + 1.4), c, .9)
        punto(im, cx, cy, (70, 102, 52))
    return im
AZOLLAS = ["azolla", "azolla_1", "azolla_2", "azolla_3"]
for i, n in enumerate(AZOLLAS): save(dibujar_azolla(random.Random(f"azolla{i}")), f"block/{n}")
capullo = Image.new("RGBA", (16, 16))
for y, fila in enumerate(("................", "................", ".......aa.......", "......abba......", "......abba......", "......bbbb......", ".......gg.......")):
    for x, q in enumerate(fila):
        if q != ".": capullo.putpixel((x, y), {"a": (222, 130, 160), "b": (238, 168, 188), "g": (92, 140, 72)}[q] + (255,))
for y in range(7, 16): capullo.putpixel((7, y), (92, 140, 72, 255)); capullo.putpixel((8, y), (74, 120, 60, 255))
save(capullo, "block/lotus_bud")
def flotante(n, extra=(), hoja="", flor_="lotus_flower"):
    plano = {f: {"texture": "#p", "uv": [0, 0, 16, 16]} for f in ("up", "down")}
    js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
       "textures": {"p": f"{MOD}:block/{hoja or n}", "f": f"{MOD}:block/{flor_}", "particle": f"{MOD}:block/{hoja or n}"},
       "elements": [{"from": [0, .25, 0], "to": [16, .25, 16], "shade": False, "faces": plano}, *extra]})
g45 = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": False}
for n in AZOLLAS: flotante(n)
LOTO_FLOR = [{"from": [2, -2, 8], "to": [14, 10, 8], "rotation": g45, "shade": False, "faces": {f: {"texture": "#f", "uv": [0, 0, 16, 16]} for f in ("north", "south")}},
                   {"from": [8, -2, 2], "to": [8, 10, 14], "rotation": g45, "shade": False, "faces": {f: {"texture": "#f", "uv": [0, 0, 16, 16]} for f in ("west", "east")}}]
flotante("lotus", LOTO_FLOR); flotante("lotus_1", LOTO_FLOR, "lotus", "lotus_bud"); flotante("lotus_2", (), "lotus")
import paisaje
VARIANTES["sphenophyllum"] = paisaje.dibujos(globals())
VARIANTES |= {"azolla": AZOLLAS, "lotus": ["lotus", "lotus_1", "lotus_2"]}
# Nido: montículo de barro y hojas, con huevos del color de cada especie.
paja = Image.new("RGBA", (16, 16)); rs = random.Random(215)
for y in range(16):
    for x in range(16): paja.putpixel((x, y), rs.choice([(112, 88, 58), (100, 78, 52), (124, 98, 64)]) + (255,))
for i in range(30):
    x, y = rs.randrange(16), rs.randrange(16); dx, dy = rs.choice([(1, 0), (1, 1), (0, 1), (1, -1)]); c = rs.choice([(158, 134, 82), (136, 118, 66), (92, 104, 54), (84, 64, 42)])
    for q in range(rs.randint(3, 6)): paja.putpixel(((x + dx * q) % 16, (y + dy * q) % 16), c + (255,))
save(paja, "block/nest")
HUEVOS = {"archaeothyris": ((224, 212, 186), (170, 140, 104)), "patagotitan": ((222, 214, 198), (168, 154, 130)), "buitreraptor": ((150, 186, 178), (84, 108, 104)), "patagopelta": ((200, 204, 170), (120, 118, 78)), "gasparinisaura": ((214, 204, 166), (146, 132, 92)), "amargasaurus": ((206, 196, 184), (150, 120, 98)), "carnotaurus": ((216, 186, 150), (142, 88, 62))}
for e, (claro, mota) in HUEVOS.items():
    im = Image.new("RGBA", (16, 16)); rs = random.Random(e)
    for y in range(16):
        for x in range(16): im.putpixel((x, y), (mota if rs.random() < .16 else tuple(int(v * rs.uniform(.96, 1.03)) for v in claro)) + (255,))
    save(im, f"block/{e}_nest_egg")
aro = [caja((0, 0, 0), (16, 4, 16), "n"), caja((1, 4, 1), (15, 6, 4), "n"), caja((1, 4, 12), (15, 6, 15), "n"),
       caja((1, 4, 4), (4, 6, 12), "n"), caja((12, 4, 4), (15, 6, 12), "n")]
sitios = [(5, 5), (8.5, 7.5), (5.5, 9)]
for e in ESPECIES:
    for k in range(4):
        h = 4 if PASO[e] == 1 else 5
        huevos = [caja((x, 4, z), (x + 2.75, 4 + h, z + 2.75), "h") for x, z in sitios[:k]]
        js(ASSETS / f"models/block/{e}_nest_{k}.json", {"parent": "minecraft:block/block",
           "textures": {"n": f"{MOD}:block/nest", "h": f"{MOD}:block/{e}_nest_egg", "particle": f"{MOD}:block/nest"}, "elements": aro + huevos})
js(ASSETS / "blockstates/nest.json", {"variants": {f"eggs={k},species={e}": {"model": f"{MOD}:block/{e}_nest_{k}"} for e in ESPECIES for k in range(4)}})
js(ASSETS / "models/item/nest.json", {"parent": f"{MOD}:block/gasparinisaura_nest_0"})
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
PLANTAS = ("clathropteris", "medullosa", "sphenophyllum", "cycad", "horsetail", "dry_fern", "tree_fern", "cattail", "gunnera", "bennettite", "clubmoss", "lotus", "azolla")
for b in [f"{n}_{q}" for n in MADERAS for q in ("planks", "leaves")] + ["rift"]:
    js(ASSETS / f"blockstates/{b}.json", {"variants": {"": {"model": f"{MOD}:block/{b}"}}})
for b in [f"{n}_{q}" for n in MADERAS for q in ("log", "planks", "leaves")] + ["resin_log"]: js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
for b, modelos_ in VARIANTES.items():
    js(ASSETS / f"blockstates/{b}.json", {"variants": {"": [{"model": f"{MOD}:block/{m_}", **({"y": g_} if g_ else {})} for m_ in modelos_ for g_ in (0, 90, 180, 270)]}})
assert set(PLANTAS) <= set(VARIANTES)
for b in PLANTAS: js(ASSETS / f"models/item/{b}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{b}"}})
for b in [f"{n}_{q}" for n in MADERAS for q in ("log", "planks")] + [*PLANTAS]:
    js(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:{b}", sobrevive)]})
# Tronco hueco: cuatro paredes de corteza y un agujero negro de lado a lado.
fondo = Image.open(ASSETS / "textures/block/cordaites_log.png").convert("RGBA").crop((0, 0, 16, 16)); hueco = Image.new("RGBA", (16, 16)); rh = random.Random(306)
for y in range(16):
    for x in range(16): hueco.putpixel((x, y), tuple(int(v * .42 * rh.uniform(.85, 1.1)) for v in fondo.getpixel((x, y))[:3]) + (255,))
save(hueco, "block/hollow_log_inside")
def pared(a, b, adentro):
    lados = {"north": (a[0], b[0], a[1], b[1]), "south": (a[0], b[0], a[1], b[1]), "west": (a[2], b[2], a[1], b[1]), "east": (a[2], b[2], a[1], b[1]), "up": (a[0], b[0], a[2], b[2]), "down": (a[0], b[0], a[2], b[2])}
    return {"from": a, "to": b, "faces": {f: {"texture": "#i" if f == adentro else "#t" if f in ("up", "down") else "#c", "uv": [q[0], q[2] if f in ("up", "down") else 16 - q[3], q[1], q[3] if f in ("up", "down") else 16 - q[2]], **({} if f == adentro else {"cullface": f})} for f, q in lados.items()}}
js(ASSETS / "models/block/hollow_log.json", {"parent": "minecraft:block/block", "textures": {"c": f"{MOD}:block/cordaites_log", "t": f"{MOD}:block/cordaites_log_top", "i": f"{MOD}:block/hollow_log_inside", "particle": f"{MOD}:block/cordaites_log"},
    "elements": [pared([0, 0, 0], [16, 16, 2], "south"), pared([0, 0, 14], [16, 16, 16], "north"), pared([0, 0, 2], [2, 16, 14], "east"), pared([14, 0, 2], [16, 16, 14], "west")]})
js(ASSETS / "blockstates/hollow_log.json", {"variants": {"axis=y": {"model": f"{MOD}:block/hollow_log"}, "axis=z": {"model": f"{MOD}:block/hollow_log", "x": 90}, "axis=x": {"model": f"{MOD}:block/hollow_log", "x": 90, "y": 90}}})
js(ASSETS / "models/item/hollow_log.json", {"parent": f"{MOD}:block/hollow_log"})
js(DATA / "loot_table/blocks/hollow_log.json", {"type": "minecraft:block", "pools": [entrega(f"{MOD}:hollow_log", sobrevive)]})
tijera = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
js(DATA / "loot_table/blocks/resin_log.json", {"type": "minecraft:block", "pools": [
    entrega(f"{MOD}:araucaria_log", sobrevive), entrega(f"{MOD}:amber", sobrevive)]})
js(DATA / "loot_table/archaeology/carcass.json", {"type": "minecraft:archaeology", "pools": [{"rolls": 1, "entries": [
    {"type": "minecraft:item", "name": i, "weight": w} for i, w in ((f"{MOD}:amber", 5), ("minecraft:bone_block", 3), ("minecraft:bone", 3), ("minecraft:flint", 2))]}]})
for n in MADERAS:
    js(DATA / f"loot_table/blocks/{n}_leaves.json", {"type": "minecraft:block", "pools": [
        entrega(f"{MOD}:{n}_leaves", [tijera]),
        entrega("minecraft:stick", [{"condition": "minecraft:inverted", "term": tijera}, {"condition": "minecraft:random_chance", "chance": .04}])]})
    js(DATA / f"recipe/{n}_planks.json", {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
       "ingredients": [[{"item": f"{MOD}:{n}_log"}] + ([{"item": f"{MOD}:{n}_wood"}] if n in CORTEZAS else [])], "result": {"id": f"{MOD}:{n}_planks", "count": 4}})
for tipo in ("block", "item"):
    for etiqueta, b in (("logs_that_burn", "log"), ("logs", "log"), ("planks", "planks"), ("leaves", "leaves")):
        js(RES / f"data/minecraft/tags/{tipo}/{etiqueta}.json", {"values": [f"{MOD}:{n}_{b}" for n in MADERAS] + ([f"{MOD}:resin_log", f"{MOD}:palm_trunk", f"{MOD}:psaronius_trunk", f"{MOD}:charred_log", f"{MOD}:hollow_log"] if b == "log" and tipo == "block" else [])
           + ([f"{MOD}:{n}_wood" for n in CORTEZAS] if b == "log" else [])})
js(RES / "data/minecraft/tags/block/mineable/axe.json",
   {"values": [f"{MOD}:preparation_table", f"{MOD}:resin_log", f"{MOD}:palm_trunk", f"{MOD}:psaronius_trunk", f"{MOD}:charred_log", f"{MOD}:hollow_log", f"{MOD}:calamites"] + [f"{MOD}:{n}_{q}" for n in MADERAS for q in ("log", "planks")] + [f"{MOD}:{n}_wood" for n in CORTEZAS]})
js(RES / "data/minecraft/tags/block/mineable/hoe.json", {"values": [f"{MOD}:{n}_leaves" for n in MADERAS]})
js(RES / "data/minecraft/tags/entity_type/can_breathe_under_water.json", {"values": [f"{MOD}:{b}" for b in ("yaminuechelys", "megarachne", "dracopristis", "listracanthus", "edestus", "iniopteryx", "amphicentrum", "strepsodus", "hibbertopterus", "orthacanthus", "tullimonstrum", "bandringa", "elonichthys", "rhabdoderma", "megalichthys", "gnathorhiza")]})
js(DATA / "tags/block/past_ground.json", {"values": ["#minecraft:dirt", "#minecraft:sand", "#minecraft:terracotta", "minecraft:gravel",
                                                      "minecraft:clay", "minecraft:stone", "minecraft:andesite", "minecraft:tuff", "minecraft:sandstone", f"{MOD}:coquina"]})
for e in ("gasparinisaura", "amargasaurus", "patagotitan", "patagopelta"):
    p = DATA / f"tags/item/{e}_food.json"; t = json.loads(p.read_text()); t["values"] += [f"{MOD}:{b}" for b in PLANTAS]; js(p, t)
p = DATA / "tags/block/grazeable.json"; t = json.loads(p.read_text())
t["values"] += ["minecraft:podzol"] + [f"{MOD}:{b}" for b in PLANTAS]; js(p, t)

# ---------- el pasado: dimensión y biomas ----------
js(DATA / "dimension_type/past.json", {
    "ultrawarm": False, "natural": True, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.0,
    "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 384, "min_y": -64,
    "height": 384, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld",
    "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7}, "monster_spawn_block_light_limit": 0})
TODO = [-2.0, 2.0]
def clima(cont=TODO, ero=TODO, hum=TODO, rara=TODO):
    return {"temperature": TODO, "humidity": hum, "continentalness": cont, "erosion": ero, "weirdness": rara, "depth": TODO, "offset": 0.0}
# Mismos ajustes de ruido que el mundo normal. La semilla la cambia EraTerrain, para que cada época tenga su relieve.
# Las paradas que ya existen, de la más antigua a la más nueva. Cada una es un mundo aparte,
# para que se puedan ir abriendo de a una sin que se llegue caminando a la siguiente.
ABISMO, SOMERO = [-2.0, -.52], [-.52, -.19]; MAR = [-2.0, -0.19]; ORILLA = [-0.19, .05]; ADENTRO = [.05, 2.0]; TIERRA = [-0.19, 2.0]
# Cañaveral: los bajos planos y húmedos cerca del agua. Refugio: las dos orillas de los ríos, donde todavía hay humedad.
# El bioma que los rodea va en pedazos, para que no se pisen.
BAJO, PLANO, CERCA = [-.16, .25], [.55, 2.0], [-.14, .14]
# La costa de mareas ocupa un casillero que el relieve viejo no toca: sale solo en el nuevo (ReliefTerrain.java).
CANAVERAL = [dict(cont=BAJO, ero=PLANO, hum=[-.05, 2.0])]
# Cordillera: lo más lejos del mar. PaleoMap.java acomoda el relieve para que quede toda en una franja.
ALTO = .30; CORDILLERA = [ALTO, 1.9]; COSTA_MAREAS = [1.95, 2.0]; CUENCA = [-.19, ALTO]; LAGUNA, PLAYO = [-.31, -.19], [-.52, -.31]
RESTO_310 = [dict(cont=CUENCA, ero=[-2.0, .55]), dict(cont=[-.19, -.16], ero=PLANO), dict(cont=[.25, ALTO], ero=PLANO), dict(cont=BAJO, ero=PLANO, hum=[-2.0, -.05])]
REFUGIO = [dict(cont=[0.0, ALTO], rara=CERCA, hum=[-.1, 2.0])]
RESTO_305 = [dict(cont=CUENCA, rara=[-2.0, -.14]), dict(cont=CUENCA, rara=[.14, 2.0]), dict(cont=[-.19, 0.0], rara=CERCA), dict(cont=[0.0, ALTO], rara=CERCA, hum=[-2.0, -.1])]
EPOCAS = {"carboniferous_310": {"panthalassa": ABISMO, "crinoid_sea": PLAYO, "coal_lagoon": LAGUNA, "coal_swamp": RESTO_310, "calamites_marsh": CANAVERAL, "pangea_range": CORDILLERA, "tidal_shore": COSTA_MAREAS},
          "carboniferous_305": {"panthalassa": ABISMO, "crinoid_sea": SOMERO, "burnt_upland": RESTO_305, "last_refuge": REFUGIO, "pangea_range_305": CORDILLERA, "tidal_shore": COSTA_MAREAS},
          "triassic_230": {"primeval_sea": MAR, "ash_valley": TIERRA},
          "triassic_205": {"primeval_sea": MAR, "gypsum_flats": TIERRA},
          "jurassic_190": {"primeval_sea": MAR, "polar_forest": TIERRA},
          "jurassic_150": {"primeval_sea": MAR, "fern_savanna": TIERRA},
          "cretaceous_125": {"ancient_sea": MAR, "red_plain": TIERRA},
          "cretaceous_100": {"ancient_sea": MAR, "araucaria_forest": TIERRA},
          "cretaceous_95": {"ancient_sea": MAR, "kokorkom": TIERRA},
          "past": {"kawas_sea": MAR, "kawas_coast": ORILLA, "kawas_forest": ADENTRO}}  # hace 70 millones de años
for d, zonas in EPOCAS.items():
    js(DATA / f"dimension/{d}.json", {"type": f"{MOD}:past", "generator": {
        "type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
            {"biome": f"{MOD}:{b}", "parameters": clima(**z)} for b, zona in zonas.items() for z in (zona if isinstance(zona[0], dict) else [dict(cont=zona)])]}}})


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


def manadas(nombre, bioma_, grupos):
    """grupos: especie, peso, mínimo, máximo, distancia entre animales y probabilidad de nido."""
    rasgo(nombre, [], {"type": f"{MOD}:herd", "config": {"biome": f"{MOD}:{bioma_}", "territory": 9, "chance": .85, "groups": [
        dict(zip(("species", "weight", "min", "max", "spacing", "nest_chance"), g)) for g in grupos]}})


# Un solo orden para todos los biomas: Minecraft no carga el mundo si dos biomas ordenan distinto los mismos rasgos.
ORDEN = []
def poner(nombre, *a, **k):
    ORDEN.append(nombre); (variante if k.get("base") else rasgo)(nombre, *([k["base"]] if k.get("base") else []), *a)


rasgo("past_surface", [])
rasgo("cave_dressing", [])
rasgo("cave_filling", [])
rasgo("buried_bones", [{"type": "minecraft:rarity_filter", "chance": 9}])
for paso in ("dig", "dress", "sign"): rasgo(f"cave_site_{paso}", [])
# Los biomas que puede pisar una de las tres cuevas del Carbonífero.
CON_CUEVAS = ("coal_swamp", "calamites_marsh", "coal_lagoon", "crinoid_sea", "burnt_upland", "last_refuge", "pangea_range", "pangea_range_305", "tidal_shore")
rasgo("lagoon", esparcir(uno_cada=4, mapa="WORLD_SURFACE_WG"))
variante("lagoon_common", "lagoon", esparcir(uno_cada=2, mapa="WORLD_SURFACE_WG"))
variante("lagoon_rare", "lagoon", esparcir(uno_cada=14, mapa="WORLD_SURFACE_WG"))
variante("lagoon_oasis", "lagoon", esparcir(uno_cada=24, mapa="WORLD_SURFACE_WG"))
SUELO = "OCEAN_FLOOR"
# Montecitos: varios árboles juntos cada tanto, con el llano libre entre uno y otro.
monte = lambda cada, cuantos: [{"type": "minecraft:rarity_filter", "chance": cada}, {"type": "minecraft:count", "count": cuantos}] + esparcir(mapa=SUELO)
poner("tar_pit", esparcir(uno_cada=45, mapa="WORLD_SURFACE"))
poner("boulder", esparcir(uno_cada=9, mapa=SUELO), {"type": "minecraft:forest_rock", "config": {"state": {"Name": "minecraft:andesite"}}})
poner("giant_araucaria", esparcir(uno_cada=2, mapa=SUELO))
poner("petrified_log", esparcir(uno_cada=7, mapa=SUELO))
poner("araucaria", esparcir(2, mapa=SUELO))
poner("araucaria_grove", monte(16, 8), base="araucaria")
poner("hollow_stump", esparcir(uno_cada=5, mapa=SUELO))
poner("lepidodendron", esparcir(8, mapa=SUELO))
poner("sigillaria", esparcir(4, mapa=SUELO))
poner("cordaites", monte(4, 6))
poner("cordaites_forest", esparcir(6, mapa=SUELO), base="cordaites")
poner("calamites", esparcir(6, mapa=SUELO))
poner("calamites_thicket", esparcir(11, mapa=SUELO), base="calamites")
poner("lepidodendron_sparse", esparcir(1, mapa=SUELO), base="lepidodendron")
poner("psaronius", esparcir(2, mapa=SUELO))
poner("basalt_columns", esparcir(uno_cada=5, mapa=SUELO))
poner("hot_spring", esparcir(uno_cada=7, mapa="WORLD_SURFACE"))
poner("hoodoo", esparcir(2, mapa=SUELO))
poner("spheres", esparcir(uno_cada=4, mapa=SUELO))
poner("walchia", esparcir(4, mapa=SUELO))
poner("walchia_sparse", esparcir(1, mapa=SUELO), base="walchia")
poner("dead_lepidodendron", esparcir(6, mapa=SUELO))
poner("charred_tree", esparcir(9, mapa=SUELO))
poner("psaronius_grove", esparcir(7, mapa=SUELO), base="psaronius")
poner("dicroidium", monte(8, 3))
poner("podocarp", esparcir(6, mapa=SUELO))
poner("sequoia", monte(5, 6))
poner("nothofagus", esparcir(2, mapa=SUELO))
poner("nothofagus_grove", monte(5, 9), base="nothofagus")
poner("cheirolepis", monte(9, 7))
poner("ginkgo", monte(11, 4))
poner("ginkgo_sparse", esparcir(uno_cada=14, mapa=SUELO), base="ginkgo")
poner("ginkgo_grove", monte(4, 5), base="ginkgo")
poner("palm", esparcir(1, mapa=SUELO))
poner("palm_sparse", esparcir(uno_cada=5, mapa=SUELO), base="palm")
poner("fallen_log", esparcir(uno_cada=3))
poner("carcass", esparcir(uno_cada=70, mapa="WORLD_SURFACE"))
poner("carcass_common", esparcir(uno_cada=9, mapa="WORLD_SURFACE"), base="carcass")
poner("nest_colony", esparcir(uno_cada=110, mapa="WORLD_SURFACE"))
poner("tree_fern_patch", esparcir(2), mata(f"{MOD}:tree_fern", 9))
poner("tree_fern_thicket", esparcir(2), mata(f"{MOD}:tree_fern", 10))
poner("medullosa_patch", esparcir(2), mata(f"{MOD}:medullosa", 10))
poner("sphenophyllum_patch", esparcir(2), mata(f"{MOD}:sphenophyllum", 30))
poner("gunnera_patch", esparcir(uno_cada=2), mata(f"{MOD}:gunnera", 12))
poner("bennettite_patch", esparcir(uno_cada=3), mata(f"{MOD}:bennettite", 7))
poner("large_fern_patch", esparcir(2), mata("minecraft:large_fern", 24, {"half": "lower"}))
poner("sea_garden", esparcir(3, mapa="OCEAN_FLOOR"))
variante("sea_garden_deep", "sea_garden", esparcir(uno_cada=2, mapa="OCEAN_FLOOR")); ORDEN.append("sea_garden_deep")
poner("clubmoss_patch", esparcir(2), mata(f"{MOD}:clubmoss", 36))
poner("fern_patch", esparcir(5), mata("minecraft:fern", 40))
poner("fern_sparse", esparcir(uno_cada=2), base="fern_patch")
poner("dry_fern_patch", esparcir(3), mata(f"{MOD}:dry_fern", 22))
poner("dry_fern_sparse", esparcir(uno_cada=2), base="dry_fern_patch")
poner("cycad_patch", esparcir(1), mata(f"{MOD}:cycad", 10))
poner("horsetail_patch", esparcir(1), mata(f"{MOD}:horsetail", 26))
poner("exuvia_patch", esparcir(1), mata(f"{MOD}:exuvia", 5))
poner("clathropteris_patch", esparcir(2), mata(f"{MOD}:clathropteris", 12))
poner("gastrolith_patch", esparcir(1), mata(f"{MOD}:gastrolith", 7))
poner("cycad_sparse", esparcir(uno_cada=3), base="cycad_patch")
manadas("herd_forest", "araucaria_forest", [("patagotitan", 4, 2, 3, 17, .3), ("gasparinisaura", 5, 3, 6, 5, .55)])
manadas("herd_plain", "red_plain", [("amargasaurus", 1, 2, 5, 13, .4)])
manadas("herd_desert", "kokorkom", [("buitreraptor", 1, 3, 5, 5, .5)])
manadas("herd_coast", "kawas_coast", [("carnotaurus", 4, 1, 1, 0, .4), ("patagopelta", 3, 1, 3, 6, .35)])
manadas("herd_kawas_forest", "kawas_forest", [("carnotaurus", 4, 1, 1, 0, .4), ("patagopelta", 3, 1, 3, 6, .35)])
ORDEN += ["herd_forest", "herd_plain", "herd_desert", "herd_coast", "herd_kawas_forest"]


# Los mismos minerales que en el presente. Los mantos de carbón del Carbonífero los pone BasinRocks.java, en capas.
VETAS = [f"minecraft:ore_{v}" for v in ("granite_lower", "diorite_lower", "andesite_lower", "tuff", "coal_upper", "coal_lower", "iron_upper", "iron_middle", "iron_small", "gold",
    "gold_lower", "redstone", "redstone_lower", "diamond", "diamond_medium", "diamond_large", "diamond_buried", "lapis", "lapis_buried", "copper")]
# En el Carbonífero no hay diamante, y el hierro sale de la siderita. Las vetas gigantes de hierro las saca PaleoMap.java.
CARBONIFERO_310_305 = {b for d in ("carboniferous_310", "carboniferous_305") for b in EPOCAS[d]}
VETAS_CARBONIFERO = [v for v in VETAS if "iron" not in v and "diamond" not in v]


# ---------- quién vive en cada bioma del Carbonífero ----------
# Cada bioma tiene su grupo dueño, para que por los animales se sepa dónde está uno. Especie, frecuencia, mínimo y máximo juntos.
# La frecuencia compite solo entre los del mismo tipo (de tierra, voladores y bichos, peces grandes, peces chicos): el tipo sale de ModEntities.java.
# RepartoTests.java tiene la misma tabla: si cambia una, cambia la otra. El mar de lirios y Panthalassa van aparte, más abajo.
REPARTO = {
    # 310 millones de años
    "coal_swamp": [("melanedaphodon", 10, 2, 4), ("anthracodromeus", 9, 1, 2), ("arthropleura", 8, 1, 1), ("amphibamus", 4, 1, 2), ("mazothairos", 10, 1, 3), ("eophrynus", 9, 1, 2),
                   ("tullimonstrum", 4, 1, 3), ("amphicentrum", 4, 2, 4)],
    "calamites_marsh": [("amphibamus", 14, 3, 5), ("phlegethontia", 12, 1, 2), ("hibbertopterus", 10, 1, 2), ("pholiderpeton", 10, 1, 1), ("mazothairos", 6, 1, 2),
                        ("amphicentrum", 5, 2, 4), ("tullimonstrum", 4, 1, 3)],
    "coal_lagoon": [("orthacanthus", 10, 1, 1), ("strepsodus", 8, 1, 1), ("tullimonstrum", 10, 2, 5), ("amphicentrum", 9, 3, 6), ("bandringa", 8, 1, 3)],
    # En la playa: lo que baja del pantano a comer lo que dejó la marea, y peces de agua playa.
    "tidal_shore": [("hibbertopterus", 8, 1, 1), ("eophrynus", 6, 1, 1), ("amphicentrum", 8, 2, 4)],
    "pangea_range": [("carbonodraco", 10, 1, 2), ("acantherpestes", 10, 1, 2), ("arthrolycosa", 10, 1, 2),
                     ("elonichthys", 12, 4, 8), ("rhabdoderma", 5, 1, 1), ("megalichthys", 8, 1, 1)],
    # 305 millones de años
    "burnt_upland": [("ianthasaurus", 10, 1, 3), ("ianthodon", 8, 1, 2), ("desmatodon", 8, 2, 3), ("ophiacodon", 4, 1, 1), ("meganeura", 8, 1, 2), ("stenodictya", 4, 1, 2)],
    "last_refuge": [("petrolacosaurus", 12, 2, 3), ("megarachne", 10, 1, 2), ("limnoscelis", 7, 1, 1), ("arthropleura", 7, 1, 1), ("ophiacodon", 4, 1, 1), ("stenodictya", 14, 1, 3),
                    ("actiobates", 8, 1, 2), ("diplocaulus", 10, 1, 2)],
    # La misma cordillera, cinco millones de años después: es otro bioma solo para poder llevar otros animales.
    "pangea_range_305": [("desmatodon", 8, 1, 2), ("petrolacosaurus", 8, 1, 2), ("archaeothyris", 8, 1, 1), ("gnathorhiza", 10, 1, 2)]}
TIPOS = dict(re.findall(r'wild\("(\w+)",.*?MobCategory\.(\w+)', (RES.parent / "java/io/github/yol17/finalera/registry/ModEntities.java").read_text(encoding="utf8")))
for b, grupo in REPARTO.items():
    assert {e for e, *_ in grupo} <= set(TIPOS), f"{b}: no existe {({e for e, *_ in grupo} - set(TIPOS))}"


def bioma(nombre, cielo, niebla, agua, pasto, fauna, vegetacion, temperatura=.7, lluvia=.6, lagunas=None, mar=(), peces=0, polvo=None, bichos=(), agua_chicos=(), agua_grandes=(), vida=.07, manantiales=0, hondo="173a34"):
    hexa = lambda h: int(h, 16)
    assert set(vegetacion) <= set(ORDEN), set(vegetacion) - set(ORDEN)
    lista = lambda grupo: [{"type": f"{MOD}:{e}", "weight": p, "minCount": a, "maxCount": b} for e, p, a, b in grupo]
    if nombre in REPARTO:
        assert not (fauna or bichos or agua_chicos or agua_grandes), f"{nombre}: sus animales van en REPARTO"
        fauna, bichos, agua_chicos, agua_grandes = ([x for x in REPARTO[nombre] if TIPOS[x[0]] == t] for t in ("CREATURE", "AMBIENT", "WATER_AMBIENT", "WATER_CREATURE"))
    cria = lista(fauna)
    pez = [{"type": "minecraft:cod", "weight": 10, "minCount": 3, "maxCount": 6}] if peces else []
    js(DATA / f"worldgen/biome/{nombre}.json", {
        "has_precipitation": lluvia > 0, "temperature": temperatura, "downfall": lluvia,
        "effects": {"sky_color": hexa(cielo), "fog_color": hexa(niebla), "water_color": hexa(agua), "water_fog_color": hexa(hondo),
                    "grass_color": hexa(pasto), "foliage_color": hexa(pasto),
                    **({"particle": {"options": polvo, "probability": .004}} if polvo else {}),
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
        "spawners": {**{k: [] for k in ("monster", "axolotls", "underground_water_creature", "misc")}, "ambient": lista(bichos), "water_creature": lista(agua_grandes),
                     "water_ambient": pez + lista(agua_chicos), "creature": cria},
        "spawn_costs": {}, "creature_spawn_probability": vida,
        # En el Carbonífero los barrancos son solo de la cordillera.
        "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground"] + (["minecraft:canyon"] if nombre not in CARBONIFERO_310_305 or "range" in nombre else [])},
        "features": [[f"{MOD}:past_surface"] + ([f"{MOD}:cave_site_dig"] if nombre in CON_CUEVAS else []), [f"{MOD}:{lagunas}"] if lagunas else [], [], [], [], [],
                     VETAS_CARBONIFERO if nombre in CARBONIFERO_310_305 else VETAS, ([f"{MOD}:cave_dressing", f"{MOD}:cave_filling"] + ([f"{MOD}:cave_site_dress"] if nombre in CON_CUEVAS else []) + ([f"{MOD}:buried_bones"] if nombre == "coal_swamp" else [])) if nombre in CARBONIFERO_310_305 else [], ["minecraft:spring_water"] if manantiales else [],
                     [f"minecraft:{v}" for v in mar] + [f"{MOD}:{v}" for v in ORDEN if v in vegetacion], ([f"{MOD}:cave_site_sign"] if nombre in CON_CUEVAS else []) + ["minecraft:freeze_top_layer"]]})


import bosque_muerto, mar
from carbonifero import FORMAS as CARBONIFERO


def botin(bicho, *cosas):
    """cosas: objeto, mínimo, máximo y probabilidad. La carne sale asada si murió prendido fuego."""
    js(DATA / f"loot_table/entities/{bicho}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": o, "functions": [
        {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}},
        *([{"function": "minecraft:furnace_smelt", "conditions": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}]}] if "meat" in o else []),
        {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}],
        **({"conditions": [{"condition": "minecraft:random_chance", "chance": p}]} if p < 1 else {})} for o, a, b, p in cosas]})


CARNE = f"{MOD}:raw_meat"
botin("melanedaphodon", (CARNE, 2, 3, 1)); botin("carbonodraco", (CARNE, 1, 1, .6)); botin("anthracodromeus", (CARNE, 1, 1, .4)); botin("amphibamus", (CARNE, 1, 1, .5))
botin("phlegethontia", (CARNE, 1, 1, .7)); botin("arthropleura", (f"{MOD}:chitin", 3, 6, 1)); botin("mazothairos", (f"{MOD}:chitin", 1, 1, .5)); botin("eophrynus", (f"{MOD}:chitin", 1, 1, .7))
botin("pholiderpeton", (CARNE, 3, 5, 1), ("minecraft:bone", 1, 2, 1)); botin("strepsodus", (CARNE, 3, 6, 1), ("minecraft:bone", 1, 2, 1)); botin("hibbertopterus", (f"{MOD}:chitin", 3, 5, 1))
HUESO = "minecraft:bone"
botin("ophiacodon", (CARNE, 3, 5, 1), (HUESO, 1, 2, 1)); botin("limnoscelis", (CARNE, 3, 5, 1), (HUESO, 1, 2, 1)); botin("desmatodon", (CARNE, 3, 6, 1), ("minecraft:leather", 1, 2, 1))
botin("ianthasaurus", (CARNE, 1, 1, 1)); botin("ianthodon", (CARNE, 1, 1, 1)); botin("petrolacosaurus", (CARNE, 1, 1, .5)); botin("meganeura", (f"{MOD}:chitin", 1, 2, 1)); botin("stenodictya", (f"{MOD}:chitin", 1, 1, .5))
botin("megarachne", (f"{MOD}:chitin", 1, 2, 1)); botin("dracopristis", (CARNE, 2, 4, 1), (HUESO, 2, 2, 1)); botin("listracanthus", (CARNE, 1, 3, 1), (HUESO, 1, 3, 1))
botin("edestus", (CARNE, 6, 10, 1), (HUESO, 3, 6, 1)); botin("iniopteryx", (CARNE, 1, 1, .7)); botin("amphicentrum", (CARNE, 1, 1, .7))
botin("diplocaulus", (CARNE, 1, 2, 1), (HUESO, 0, 1, 1)); botin("actiobates", (CARNE, 1, 1, .7))
botin("eoscorpius", (f"{MOD}:chitin", 1, 1, .6), ("minecraft:spider_eye", 1, 1, .35))
botin("archaeothyris", (CARNE, 1, 1, .8)); botin("elonichthys", (CARNE, 1, 1, .5)); botin("rhabdoderma", (CARNE, 1, 1, 1)); botin("gnathorhiza", (CARNE, 1, 1, 1)); botin("megalichthys", (CARNE, 2, 4, 1), (f"{MOD}:hard_scale", 2, 4, 1))
botin("acantherpestes", (f"{MOD}:millipede_spine", 1, 3, 1))
botin("arthrolycosa", ("minecraft:string", 1, 2, .8), (f"{MOD}:chitin", 1, 1, .15)); botin("orthacanthus", (CARNE, 2, 4, 1), ("minecraft:bone", 0, 1, 1)); botin("tullimonstrum", (CARNE, 1, 1, .5)); botin("bandringa", (CARNE, 1, 1, 1))
for tipo, ticks in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
    js(DATA / f"recipe/cooked_meat_{tipo}.json", {"type": f"minecraft:{tipo}", "category": "food", "cookingtime": ticks, "experience": .35, "ingredient": {"item": CARNE}, "result": {"id": f"{MOD}:cooked_meat"}})
js(RES / "data/minecraft/tags/item/meat.json", {"values": [CARNE, f"{MOD}:cooked_meat"]})
js(RES / "data/minecraft/tags/entity_type/arthropod.json", {"values": [f"{MOD}:{b}" for b in ("arthropleura", "mazothairos", "arthrolycosa", "eophrynus", "hibbertopterus", "meganeura", "stenodictya", "megarachne", "eoscorpius", "acantherpestes")]})
js(RES / "data/minecraft/tags/entity_type/aquatic.json", {"values": [f"{MOD}:{b}" for b in ("orthacanthus", "tullimonstrum", "bandringa", "strepsodus", "pholiderpeton", "dracopristis", "listracanthus", "edestus", "iniopteryx", "amphicentrum", "diplocaulus", "elonichthys", "rhabdoderma", "megalichthys", "gnathorhiza")]})
for e in ("carnotaurus", "buitreraptor", "archaeothyris"):
    p = DATA / f"tags/item/{e}_food.json"; t = json.loads(p.read_text())
    t["values"] += [i for i in (CARNE, f"{MOD}:cooked_meat") if i not in t["values"]]; js(p, t)
for nombre, tono, grasa, tostado in (("raw_meat", (176, 62, 58), (232, 190, 172), 0), ("cooked_meat", (138, 82, 46), (196, 142, 84), 1)):
    # Un corte redondeado con el hueso asomando.
    im = Image.new("RGBA", (16, 16)); rr = random.Random(5)
    for y in range(16):
        for x in range(16):
            d = ((x - 6.6) / 5.6) ** 2 + ((y - 8.6) / 5.2) ** 2
            if d < 1:
                c = tuple(int(v * .55) for v in tono) if d > .78 else grasa if (x + 2 * y) % 7 == 0 and d < .6 else tono
                if tostado and (x - y) % 4 == 0 and d < .7: c = (92, 52, 30)
                k = rr.uniform(.93, 1.07) * (1.12 if y < 7 else 1); im.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
    for x, y in ((11, 5), (12, 4), (13, 3), (13, 2), (14, 3), (11, 4), (12, 3)): im.putpixel((x, y), (236, 226, 200, 255) if (x + y) % 2 == 0 else (206, 192, 160, 255))
    save(im, f"item/{nombre}"); js(ASSETS / f"models/item/{nombre}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{nombre}"}})
# La púa del Acantherpestes: finita, clara en la punta y partida en dos.
im = Image.new("RGBA", (16, 16)); rr = random.Random(12)
for i in range(12):
    f = i / 11; base = tuple(int(a + (b - a) * max(0, f * 1.5 - .5)) for a, b in zip((196, 104, 48) if f > .15 else (70, 36, 34), (246, 226, 170)))
    for q, k in ((0, 1.08), (1, .72)) if i < 9 else ((0, 1),): im.putpixel((2 + i + q, 13 - i), tuple(min(255, int(v * k * rr.uniform(.95, 1.05))) for v in base) + (255,))
for x, y in ((9, 8), (10, 8), (11, 8), (12, 7)): im.putpixel((x, y), (232, 200, 136, 255) if y == 8 else (246, 226, 170, 255))
save(im, "item/millipede_spine"); js(ASSETS / "models/item/millipede_spine.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/millipede_spine"}})
# Escama del Megalichthys: un rombo grueso, con el esmalte brillante y poritos.
im = Image.new("RGBA", (16, 16)); rr = random.Random(81)
for y in range(16):
    for x in range(16):
        d = abs(x - 7.5) + abs(y - 7.5) * .92
        if d < 7:
            k = (1.35 if x + y < 11 else .72 if x + y > 19 else 1) * rr.uniform(.94, 1.06); c_ = (34, 42, 42) if d > 5.7 else (74, 88, 70) if (x + y) % 3 or d > 4.6 else (120, 134, 100)
            im.putpixel((x, y), tuple(min(255, int(v * k)) for v in c_) + (255,))
for x, y in ((6, 4), (5, 5), (7, 4)): im.putpixel((x, y), (214, 224, 190, 255))
save(im, "item/hard_scale"); js(ASSETS / "models/item/hard_scale.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/hard_scale"}})
MAMIFERO, TORTUGA, TORTUGA_DE_AGUA = ("vincelestes", 7, 1, 3), ("patagoniaemys", 5, 1, 2), ("yaminuechelys", 7, 1, 3)
# Cada bioma lleva las plantas de su momento: las que tienen flor (haya austral, palmera, nalca, loto) recién están en la última época.
bioma("coal_swamp", "9db8a4", "a9b894", "4c5a34", "5f7f3a", [],
      ["hollow_stump", "lepidodendron", "sigillaria", "cordaites", "calamites", "psaronius", "medullosa_patch", "sphenophyllum_patch", "fallen_log", "tree_fern_thicket", "large_fern_patch", "clubmoss_patch", "fern_patch", "horsetail_patch", "exuvia_patch"], .9, .95,
      "lagoon_common", polvo={"type": "minecraft:spore_blossom_air"}, vida=.3)
bioma("calamites_marsh", "93ab98", "a3b494", "5a6238", "6f8f3c", [],
      ["calamites_thicket", "psaronius", "medullosa_patch", "horsetail_patch", "clubmoss_patch", "exuvia_patch"], .95, 1.0,
      polvo={"type": "minecraft:spore_blossom_air"}, vida=.3)  # más que en los otros: la mitad es agua, y los de tierra solo nacen en lo seco
# Ladera de Cordaites y de las primeras coníferas; arriba, roca plegada. Es la misma en las dos paradas del Carbonífero; solo cambian los animales.
for cordillera in ("pangea_range", "pangea_range_305"):
    bioma(cordillera, "a4bcc4", "b9c4bc", "3f6a66", "6d8a48", [],
          ["boulder", "cordaites_forest", "walchia", "medullosa_patch", "fallen_log", "large_fern_patch", "clubmoss_patch", "fern_sparse", "dry_fern_sparse", "exuvia_patch"], .75, .6,
          vida=.25, manantiales=1)
bioma("last_refuge", "a9c2b4", "bccaa6", "4a7a5c", "5f9a40", [],
      ["lepidodendron_sparse", "walchia_sparse", "psaronius", "psaronius_grove", "medullosa_patch", "sphenophyllum_patch", "fallen_log", "tree_fern_thicket", "large_fern_patch", "clubmoss_patch", "fern_patch", "horsetail_patch", "exuvia_patch"], .85, .8,
      polvo={"type": "minecraft:spore_blossom_air"}, vida=.32, manantiales=1)
bioma("burnt_upland", "b8b49c", "d2bf98", "5c6244", "a39a55", [],
      ["dead_lepidodendron", "charred_tree", "walchia_sparse", "cordaites", "psaronius_grove", "medullosa_patch", "fallen_log", "large_fern_patch", "fern_patch", "dry_fern_patch", "exuvia_patch"], 1.0, .3, "lagoon_rare",
      polvo={"type": "minecraft:ash"}, vida=.28)
bioma("crinoid_sea", "b8b49c", "d2c8a8", "3a8c8c", "a39a55", [], ["sea_garden", "fern_sparse"], .9, .4,
      agua_chicos=[("iniopteryx", 10, 3, 6), ("goniatite", 10, 3, 6), ("trilobite", 14, 2, 5)], agua_grandes=[("dracopristis", 10, 1, 1), ("listracanthus", 6, 1, 1), ("edestus", 3, 1, 1), ("orthocone", 9, 1, 2)], hondo="2a6a64")
# Mar adentro, lejos de los continentes: agua oscura y honda, cardúmenes de goniatites y los que los comen.
bioma("panthalassa", "9db4b4", "b4bfb4", "1f4f6e", "8a9c5a", [], ["sea_garden_deep", "fern_sparse"], .8, .7, agua_chicos=[("goniatite", 14, 4, 8), ("iniopteryx", 6, 2, 4)],
      agua_grandes=[("stethacanthus", 10, 1, 2), ("orthocone", 6, 1, 2), ("edestus", 4, 1, 1), ("listracanthus", 3, 1, 1)], hondo="0a2638")
bioma("ash_valley", "c0d0d8", "d8d6cc", "6a8c8a", "8f9a5c", [],
      ["hoodoo", "spheres", "dicroidium", "horsetail_patch", "large_fern_patch", "fern_patch", "cycad_sparse", "dry_fern_sparse"], 1.1, .5, "lagoon")
bioma("gypsum_flats", "a6cfe8", "f0dccb", "7fb0a8", "a09a58", [],
      ["cheirolepis", "ginkgo_grove", "ginkgo_sparse", "clathropteris_patch", "horsetail_patch", "dry_fern_patch", "cycad_sparse"], 1.3, .3, "lagoon")
bioma("polar_forest", "8fb4cc", "c2d2d6", "3f7480", "5c8a5a", [],
      ["basalt_columns", "hot_spring", "podocarp", "ginkgo_sparse", "fallen_log", "tree_fern_patch", "clathropteris_patch", "large_fern_patch", "clubmoss_patch",
       "horsetail_patch", "fern_patch", "cycad_patch"], .4, .8, "lagoon")
bioma("fern_savanna", "86c4ec", "dfe4cc", "4f8f8a", "a4a650", [],
      ["sequoia", "araucaria_grove", "ginkgo", "ginkgo_sparse", "fallen_log", "gastrolith_patch", "tree_fern_patch", "bennettite_patch", "large_fern_patch", "fern_patch", "dry_fern_patch",
       "cycad_sparse", "horsetail_patch"], 1.0, .4, "lagoon")
bioma("primeval_sea", "92c8e2", "d8e4dc", "3c8a86", "8a9c5a", [], ["fern_sparse"], .8, .5, peces=1)
bioma("coal_lagoon", "9db8a4", "a9b894", "46553a", "5f7f3a", [], ["fern_sparse"], .9, .95)
bioma("tidal_shore", "a8c4b4", "bcc8a8", "4a7468", "7a8f4a", [], ["fern_sparse", "horsetail_patch"], .9, .7, vida=.12, hondo="1e4a48")
bioma("red_plain", "9ecbe0", "f0d4ac", "6a8c70", "b8a452", [MAMIFERO],
      ["boulder", "araucaria_grove", "cheirolepis", "ginkgo", "ginkgo_sparse", "carcass", "tar_pit", "nest_colony", "bennettite_patch", "dry_fern_patch",
       "cycad_sparse", "herd_plain"], 1.2, .2, "lagoon_rare")
bioma("araucaria_forest", "86c2e4", "bcd6c6", "46806e", "5f9444", [TORTUGA, MAMIFERO],
      ["giant_araucaria", "araucaria", "ginkgo_sparse", "fallen_log", "tree_fern_patch", "large_fern_patch", "clubmoss_patch", "fern_patch",
       "horsetail_patch", "cycad_patch", "herd_forest"], .75, .9, "lagoon_common", peces=1)
bioma("kokorkom", "a8cfe6", "f4e2bc", "4fa39a", "a8a65a", [MAMIFERO],
      ["petrified_log", "carcass_common", "dry_fern_patch", "herd_desert"], 2.0, 0.0, "lagoon_oasis",
      polvo={"type": "minecraft:dust", "color": [.91, .82, .6], "scale": .7})
bioma("kawas_coast", "8ac6ea", "d3e6e6", "3f8c94", "7fa352", [TORTUGA_DE_AGUA, MAMIFERO],
      ["nothofagus_grove", "palm", "carcass", "gunnera_patch", "fern_patch", "clubmoss_patch", "cycad_sparse", "herd_coast"], .8, .7, "lagoon", peces=1)
bioma("kawas_forest", "86c2e4", "c6dccb", "46806e", "6f9a4c", [TORTUGA_DE_AGUA, MAMIFERO],
      ["boulder", "araucaria", "nothofagus", "nothofagus_grove", "palm_sparse", "fallen_log", "carcass", "tree_fern_patch", "gunnera_patch",
       "large_fern_patch", "clubmoss_patch", "fern_patch", "cycad_sparse", "herd_kawas_forest"], .75, .8, "lagoon_common", peces=1)
bioma("ancient_sea", "92c8e2", "d8e4dc", "3c8a86", "8a9c5a", [], ["dry_fern_sparse", "fern_sparse"], .8, .5, mar=["seagrass_normal", "kelp_cold"], peces=1)
bioma("kawas_sea", "8ac6ea", "cfe2e4", "3f8c94", "8a9c5a", [TORTUGA_DE_AGUA], ["palm_sparse", "dry_fern_sparse", "fern_sparse"], .8, .5,
      mar=["seagrass_normal", "kelp_cold"], peces=1)

EN |= {"block.finalera.araucaria_log": "Araucaria Log", "block.finalera.araucaria_planks": "Araucaria Planks",
       "block.finalera.araucaria_leaves": "Araucaria Leaves", "block.finalera.cycad": "Cycad", "block.finalera.horsetail": "Horsetail",
       "block.finalera.rift": "Rift", "biome.finalera.araucaria_forest": "Flooded Forest", "biome.finalera.red_plain": "Red Plain",
       "biome.finalera.calamites_marsh": "Flooded Reedbed", "biome.finalera.last_refuge": "Last Refuge", "biome.finalera.crinoid_sea": "Sea of Lilies", "biome.finalera.coal_lagoon": "Black Lagoon", "biome.finalera.burnt_upland": "Dead Forest", "biome.finalera.ash_valley": "Ash Valley", "biome.finalera.gypsum_flats": "Gypsum Flats", "biome.finalera.polar_forest": "Polar Forest", "biome.finalera.fern_savanna": "Fern Savanna", "biome.finalera.primeval_sea": "Primeval Sea", "biome.finalera.coal_swamp": "Coal Swamp", "biome.finalera.kokorkom": "Kokorkom Desert", "biome.finalera.kawas_coast": "Kawas Coast", "biome.finalera.kawas_forest": "Kawas Forest", "biome.finalera.ancient_sea": "Ancient Sea",
       "biome.finalera.kawas_sea": "Kawas Sea",
       "bone.finalera.skull": "skull", "bone.finalera.spine": "spine", "bone.finalera.ribs": "ribs", "bone.finalera.leg": "leg", "bone.finalera.tail": "tail",
       "message.finalera.skeleton_missing": "Still missing: %s. Use those bones on the skeleton to complete it",
       "message.finalera.rift_open": "The complete skeleton opened a rift. Touch it", 
       "message.finalera.not_in_past": "You are already in the present"}
ES |= {"block.finalera.araucaria_log": "Tronco de araucaria", "block.finalera.araucaria_planks": "Tablas de araucaria",
       "block.finalera.araucaria_leaves": "Hojas de araucaria", "block.finalera.cycad": "Cícada", "block.finalera.horsetail": "Cola de caballo",
       "block.finalera.rift": "Grieta", "biome.finalera.araucaria_forest": "Bosque inundable", "biome.finalera.red_plain": "Llanura roja",
       "biome.finalera.calamites_marsh": "Cañaveral inundado", "biome.finalera.last_refuge": "Último refugio", "biome.finalera.crinoid_sea": "Mar de lirios", "biome.finalera.coal_lagoon": "Laguna negra", "biome.finalera.burnt_upland": "Bosque muerto", "biome.finalera.ash_valley": "Valle de ceniza", "biome.finalera.gypsum_flats": "Salina roja", "biome.finalera.polar_forest": "Bosque polar", "biome.finalera.fern_savanna": "Sabana de helechos", "biome.finalera.primeval_sea": "Mar primitivo", "biome.finalera.coal_swamp": "Pantano de carbón", "biome.finalera.kokorkom": "Desierto de Kokorkom", "biome.finalera.kawas_coast": "Costa de Kawas", "biome.finalera.kawas_forest": "Bosque de Kawas", "biome.finalera.ancient_sea": "Mar antiguo",
       "biome.finalera.kawas_sea": "Mar de Kawas",
       "bone.finalera.skull": "cráneo", "bone.finalera.spine": "columna", "bone.finalera.ribs": "costillas", "bone.finalera.leg": "pata", "bone.finalera.tail": "cola",
       "message.finalera.skeleton_missing": "Falta: %s. Usá esos huesos sobre el esqueleto para completarlo",
       "message.finalera.rift_open": "El esqueleto completo abrió una grieta. Probá tocarla", 
       "message.finalera.not_in_past": "Ya estás en el presente"}
FAUNA = ("vincelestes", "patagoniaemys", "yaminuechelys", *(n.lower() for n in CARBONIFERO), "diplocaulus", "actiobates", "eoscorpius", "acantherpestes", "elonichthys", "rhabdoderma", "megalichthys", "gnathorhiza")
TEXTOS = {
"item.raw_meat": ("Raw Meat", "Carne cruda"), "item.cooked_meat": ("Cooked Meat", "Carne asada"),
"block.resin_log": ("Araucaria Log with Resin", "Tronco de araucaria con resina"), "block.dry_fern": ("Dry Fern", "Helecho seco"),
"block.tree_fern": ("Tree Fern", "Helecho arborescente"), "block.cattail": ("Cattail", "Totora"), "block.lotus": ("Lotus", "Loto"),
"block.azolla": ("Water Fern", "Helecho de agua"), "block.nest": ("Nest", "Nido"),
**{f"block.{n}_{q}": (f"{en} {a}", f"{b} de {es}") for n, en, es in (("cheirolepis", "Cheirolepis", "cheirolepis"), ("palm", "Ancient Palm", "palmera antigua"),
   ("nothofagus", "Nothofagus", "haya austral"), ("ginkgo", "Ginkgo", "ginkgo"), ("lepidodendron", "Lepidodendron", "lepidodendro"), ("sigillaria", "Sigillaria", "sigilaria"), ("walchia", "Walchia", "walchia"), ("dicroidium", "Dicroidium", "dicroidium"), ("podocarp", "Podocarp", "podocarpo"), ("sequoia", "Sequoia", "secuoya"), ("cordaites", "Cordaites", "cordaites"))
   for q, a, b in (("log", "Log", "Tronco"), ("planks", "Planks", "Tablas"), ("leaves", "Leaves", "Hojas"))},
**{f"entity.{e}": (e.capitalize(),) * 2 for e in FAUNA},
**{f"item.{e}_spawn_egg": (f"{e.capitalize()} Spawn Egg", f"Generar {e.capitalize()}") for e in FAUNA},
**{f"block.{n}_wood": (f"{n.capitalize()} Wood", f"Corteza de {'haya austral' if n == 'nothofagus' else {'lepidodendron': 'lepidodendro', 'sigillaria': 'sigilaria', 'podocarp': 'podocarpo', 'sequoia': 'secuoya'}.get(n, n)}") for n in CORTEZAS},
"block.palm_trunk": ("Palm Trunk", "Tronco de palmera viva"), "block.palm_crown": ("Palm Crown", "Copa de palmera"), "block.tar": ("Tar", "Brea"),
"block.gunnera": ("Gunnera", "Nalca"), "block.bennettite": ("Bennettite", "Bennettital"), "block.clubmoss": ("Clubmoss", "Licopodio"), "block.crinoid": ("Sea Lily", "Lirio de mar"),
"block.petrified_log": ("Petrified Log", "Tronco petrificado"), "block.coquina": ("Coquina", "Coquina"),
"message.welcome.310": ("Coal Swamp · about 310 million years ago", "Pantano de carbón · hace unos 310 millones de años"),
"message.welcome.305": ("Dead Forest · about 305 million years ago", "Bosque muerto · hace unos 305 millones de años"),
"message.welcome.230": ("Ash Valley · about 230 million years ago", "Valle de ceniza · hace unos 230 millones de años"),
"message.welcome.205": ("Gypsum Flats · about 205 million years ago", "Salina roja · hace unos 205 millones de años"),
"message.welcome.190": ("Polar Forest · about 190 million years ago", "Bosque polar · hace unos 190 millones de años"),
"message.welcome.150": ("Fern Savanna · about 150 million years ago", "Sabana de helechos · hace unos 150 millones de años"),
"message.welcome.125": ("Red Plain · about 125 million years ago", "Llanura roja · hace unos 125 millones de años"),
"message.welcome.100": ("Flooded Forest · about 100 million years ago", "Bosque inundable · hace unos 100 millones de años"),
"message.welcome.95": ("Kokorkom Desert · about 95 million years ago", "Desierto de Kokorkom · hace unos 95 millones de años"),
"message.welcome.70": ("Kawas Coast · about 70 million years ago", "Costa de Kawas · hace unos 70 millones de años"),
"message.nest_taken": ("You took an egg", "Te llevaste un huevo"), "message.nest_seen": ("They saw you take the egg!", "¡Te vieron sacar el huevo!"),
"message.wild_hatched": ("It hatched wild: it will not recognize you", "Nació salvaje: no te va a reconocer"),
"tooltip.wild": ("Wild egg: it cannot be tamed", "Huevo salvaje: no se domestica")}
import interior; interior.generar(globals())
import salas; salas.generar(globals())
mar.generar(globals()); TEXTOS |= mar.TEXTOS
paisaje.generar(globals()); TEXTOS |= paisaje.TEXTOS
import relieve
relieve.generar(globals()); TEXTOS |= relieve.TEXTOS
import cuevas
cuevas.generar(globals()); TEXTOS |= cuevas.TEXTOS
from textos_cuaderno import TEXTOS as TEXTOS_CUADERNO
TEXTOS |= TEXTOS_CUADERNO
import luz; luz.generar(globals()); TEXTOS |= luz.TEXTOS
import fuego; fuego.generar(globals()); TEXTOS |= fuego.TEXTOS
import titanes_juego; titanes_juego.generar(globals()); TEXTOS |= titanes_juego.TEXTOS
import cuaderno_titanes; cuaderno_titanes.generar(globals()); TEXTOS |= cuaderno_titanes.TEXTOS
import cuaderno_libro; cuaderno_libro.generar(globals())
import ruina; ruina.generar(globals()); TEXTOS |= ruina.TEXTOS
import lobby; lobby.generar(globals()); TEXTOS |= lobby.TEXTOS
import salas_nuevas; salas_nuevas.generar(globals()); TEXTOS |= salas_nuevas.TEXTOS
import eventos; eventos.generar(globals()); TEXTOS |= eventos.TEXTOS
import objetos; objetos.generar(globals()); TEXTOS |= objetos.TEXTOS     # al final: pisa los dibujos de 16 con los de 32
for k, (en, es) in (luz.OPCIONES | titanes_juego.OPCIONES | eventos.OPCIONES).items(): EN[f"{MOD}.configuration.{k}"] = en; ES[f"{MOD}.configuration.{k}"] = es
for k, (en, es) in TEXTOS.items():
    tipo, resto = k.split(".", 1); EN[f"{tipo}.{MOD}.{resto}"] = en; ES[f"{tipo}.{MOD}.{resto}"] = es
for e in FAUNA: js(ASSETS / f"models/item/{e}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
# Sonidos: un evento por grupo de archivos (roar1, roar2 -> carnotaurus.roar), con su subtítulo.
SUBTITULOS = {"roar": ("roars", "ruge"), "ambient": ("growls", "gruñe"), "hurt": ("hurts", "se queja de dolor"), "death": ("dies", "muere"),
              "stunned": ("is stunned", "queda aturdido"), "snort": ("snorts", "resopla"), "snap": ("bites", "muerde"), "baby": ("chick squeaks", "(cría) chilla")}
CAVERNA = {"drip": ("Water drips", "Gotea agua"), "echo": ("Cavern echoes", "Eco en la caverna"), "rumble": ("Distant collapse", "Derrumbe a lo lejos")}
# Los titanes. Lo que empieza con mayúscula no lleva el nombre adelante.
TITAN = {"roar": ("awakens", "se despierta"), "charge_warn": ("scrapes the ground", "rasca el piso"), "charge": ("charges", "embiste"),
         "step": ("scurries", "corretea"), "crash": ("crashes", "se estrella"), "stunned": ("is stunned", "queda aturdido"),
         "dig": ("digs in", "se entierra"), "tunnel": ("tunnels", "avanza bajo tierra"), "erupt_warn": ("The ground trembles", "El piso tiembla"),
         "siege_warn": ("The ground trembles", "El piso tiembla"), "burst": ("bursts out", "sale de abajo"), "thrash_warn": ("rattles", "cascabelea"),
         "thrash": ("thrashes", "se sacude"), "curl_warn": ("curls up", "se enrosca"), "roll": ("rolls", "rueda"),
         "trapped": ("is trapped", "queda en el pozo"), "wildfire_warn": ("kindles", "se enciende"), "wildfire": ("The peat blazes", "Arde la turba"),
         "crust": ("Crust breaks", "Se quiebra una costra"), "clang": ("Blow glances off", "El golpe rebota"), "hurt": ("hurts", "se queja de dolor"),
         "death": ("dies", "muere"), "bite_warn": ("rattles its throat", "hace un traqueteo"), "bite": ("bites", "muerde"),
         "leap_warn": ("crouches", "se encoge"), "leap": ("leaps", "salta"), "land": ("lands", "cae"), "stranded": ("flounders", "patina"),
         "tail_warn": ("raises its tail", "levanta la cola"), "tail": ("lashes its tail", "da un coletazo"), "wave_warn": ("puffs up", "se infla"),
         "wave": ("raises a wave", "levanta una ola"), "wave_run": ("Mud wave rolls", "Avanza la ola"), "spit_warn": ("gargles", "hace gárgaras"),
         "spit": ("spits", "escupe"), "splat": ("Mud splats", "Se estrella el barro"), "eat": ("eats", "come"), "drag": ("drags", "arrastra"),
         "release": ("lets go", "te suelta"), "breathe": ("breathes", "toma aire"), "swat": ("swats", "da un manotazo"),
         "gas_burst": ("Gas bursts", "Revienta el gas"), "beached": ("groans", "gime"), "whirl": ("Whirlpool churns", "Gira el remolino"),
         "bubbles": ("Bubbles rise", "Suben burbujas"), "swerve_warn": ("clicks its wings", "chasquea las alas"), "swerve": ("swerves", "pega un volantazo"),
         "dive_warn": ("buzzes", "zumba"), "dive": ("dives", "se tira en picada"), "snatch": ("snatches", "atrapa"), "perch": ("perches", "se posa"),
         "flap": ("flaps", "aletea"), "gust_warn": ("beats its wings", "bate las alas"), "gust": ("blows a gust", "larga un ventarrón"),
         "discharge_warn": ("charges up", "se carga"), "discharge": ("discharges", "se descarga"), "tip": ("A branch tip hums", "Zumba una punta"),
         "bolt": ("Lightning strikes", "Cae un rayo"), "charged": ("Electricity crackles", "Chisporrotea la electricidad"),
         "chase": ("Sparks gather", "Se juntan chispas"), "spark": ("Spark strikes", "Cae un chispazo"),
         "tempest_warn": ("gathers the storm", "junta la tormenta"), "buck_warn": ("shakes", "se sacude"), "scream": ("screeches", "chilla")}
def subtitulo(bicho, clase):
    if bicho == "cavern": return CAVERNA[clase]
    nombre = bicho.removeprefix("titan_").capitalize()
    return tuple(x if x[0].isupper() else f"{nombre} {x}" for x in (TITAN if bicho.startswith("titan_") else SUBTITULOS)[clase])
sonidos = {}
for f in sorted((ASSETS / "sounds").glob("*/*.ogg")):
    bicho, clase = f.parent.name, f.stem.rstrip("0123456789")
    if bicho == "music":  # cada capa va aparte y sin subtítulo
        sonidos[f"music.{f.stem}"] = {"sounds": [f"{MOD}:music/{f.stem}"]}; continue
    sonidos.setdefault(f"{bicho}.{clase}", {"subtitle": f"subtitles.{MOD}.{bicho}.{clase}", "sounds": []})["sounds"].append(f"{MOD}:{bicho}/{f.stem}")
    EN[f"subtitles.{MOD}.{bicho}.{clase}"], ES[f"subtitles.{MOD}.{bicho}.{clase}"] = subtitulo(bicho, clase)
js(ASSETS / "sounds.json", sonidos)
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
