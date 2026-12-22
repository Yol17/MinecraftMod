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
       "g": (122, 146, 74, 255), "G": (196, 220, 120, 255)}
ITEMS = {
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
for name, art in ITEMS.items():
    rows = art.split()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            img.putpixel((x, y), PAL[c])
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
ESCOMBRO = [caja((3, 1.5, 4), (6, 3.5, 6)), caja((8, 1.5, 3), (10, 3, 6)), caja((10, 1.5, 9), (13, 3.5, 11)),
            caja((5, 1.5, 9), (7, 3, 13)), caja((7, 1.5, 7), (9, 4, 8.5)), caja((2, 1.5, 11), (3.5, 2.8, 12.5))]
TEX = lambda h: {"hueso": f"{MOD}:block/{h}", "oscuro": f"{MOD}:block/fossil_dark", "particle": f"{MOD}:block/{h}"}
for n, cajas in PIEZAS.items():
    for sufijo, h in (("", "fossil_bone"), ("_cracked", "fossil_bone_cracked")):
        js(ASSETS / f"models/block/fossil/gasparinisaura_{n}{sufijo}.json",
           {"parent": "minecraft:block/block", "textures": TEX(h), "elements": cajas})
js(ASSETS / "models/block/fossil/broken.json",
   {"parent": "minecraft:block/block", "textures": TEX("fossil_bone_cracked"), "elements": ESCOMBRO})


def capa(nombre, alto):
    js(ASSETS / f"models/block/{nombre}.json",
       {"parent": "minecraft:block/block", "textures": {"t": f"{MOD}:block/sediment", "particle": f"{MOD}:block/sediment"},
        "elements": [{"from": [0, 0, 0], "to": [16, alto, 16], "faces":
                      {f: {"texture": "#t", **({} if f == "up" and alto < 16 else {"cullface": f})} for f in CARAS}}]})


for i in range(1, 5): capa(f"sediment_{i}", i * 4)
ALTOS = [2, 5, 9, 13, 16]
for i, alto in enumerate(ALTOS): capa(f"fossil/cover_{i}", alto)
for e in ("wet", "dry"):
    js(ASSETS / f"models/block/fossil/plaster_{e}.json",
       {"parent": "minecraft:block/block", "textures": {"y": f"{MOD}:block/plaster_{e}", "particle": f"{MOD}:block/plaster_{e}"},
        "elements": [caja((0, 1, 3), (16, 7, 13), "y"), caja((1, 2, 1), (15, 5, 15), "y"), caja((2, 7, 5), (14, 8.5, 11), "y")]})
js(ASSETS / "blockstates/sediment.json",
   {"variants": {f"height={i}": {"model": f"{MOD}:block/sediment_{i}"} for i in range(1, 5)}})
partes = [{"when": {"cover": str(i)}, "apply": {"model": f"{MOD}:block/fossil/cover_{i}"}} for i in range(5)]
for f, giro in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    ap = lambda m: {"model": f"{MOD}:block/fossil/{m}", **({"y": giro} if giro else {})}
    for n in PIEZAS:
        for est, suf in (("intact", ""), ("cracked", "_cracked")):
            partes.append({"when": {"facing": f, "bone": n, "condition": est, "plaster": "none", "cover": "0|1|2"},
                           "apply": ap(f"gasparinisaura_{n}{suf}")})
    partes.append({"when": {"facing": f, "condition": "broken", "plaster": "none", "cover": "0|1|2"}, "apply": ap("broken")})
    for e in ("wet", "dry"):
        partes.append({"when": {"facing": f, "plaster": e}, "apply": ap(f"plaster_{e}")})
js(ASSETS / "blockstates/gasparinisaura_fossil.json", {"multipart": partes})
js(ASSETS / "models/item/sediment.json", {"parent": f"{MOD}:block/sediment_4"})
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
textura("machine_metal", [(112, 116, 118), (124, 128, 130), (136, 140, 142), (148, 152, 154)], 61, .3)
textura("machine_amber", [(176, 92, 22), (206, 120, 30), (232, 150, 44), (250, 186, 84)], 71, .3)
textura("machine_dim", [(88, 62, 40), (100, 72, 46), (112, 82, 54)], 71, .3)
textura("clay_basin", [(150, 86, 58), (162, 95, 65), (174, 104, 72)], 81, .4)
textura("straw", [(176, 140, 58), (198, 162, 74), (216, 182, 94), (230, 200, 116)], 91, .9)
textura("dino_egg", [(196, 182, 136), (222, 210, 170), (236, 226, 192), (142, 158, 96)], 95, .7)
for suf, luz in (("", "machine_dim"), ("_on", "machine_amber")):
    js(ASSETS / f"models/block/dna_extractor{suf}.json",
       {"parent": "minecraft:block/block",
        "textures": {"m": f"{MOD}:block/machine_metal", "a": f"{MOD}:block/{luz}", "particle": f"{MOD}:block/machine_metal"},
        "elements": [caja((0, 0, 0), (16, 6, 16), "m"), caja((2, 6, 2), (14, 8, 14), "m"), caja((5, 8, 5), (11, 14, 11), "a"),
                     caja((4, 14, 4), (12, 16, 12), "m"), caja((4, 2, -.2), (12, 4.5, 16.2), "a"),
                     caja((-.2, 2, 4), (16.2, 4.5, 12), "a")]
                    + [caja((x, 8, z), (x + 1, 14, z + 1), "m") for x in (4, 11) for z in (4, 11)]})
cuna = [caja((1, 0, 1), (15, 3, 15), "c"), caja((0, 3, 0), (16, 9, 2), "c"), caja((0, 3, 14), (16, 9, 16), "c"),
        caja((0, 3, 2), (2, 9, 14), "c"), caja((14, 3, 2), (16, 9, 14), "c"), caja((2, 3, 2), (14, 6, 14), "s")]
huevo = [caja((5.5, 6, 5.5), (10.5, 7, 10.5), "e"), caja((5, 7, 5), (11, 11, 11), "e"), caja((6, 11, 6), (10, 13, 10), "e")]
for suf, extra in (("", []), ("_egg", huevo)):
    js(ASSETS / f"models/block/incubator{suf}.json",
       {"parent": "minecraft:block/block",
        "textures": {"c": f"{MOD}:block/clay_basin", "s": f"{MOD}:block/straw", "e": f"{MOD}:block/dino_egg",
                     "particle": f"{MOD}:block/clay_basin"}, "elements": cuna + extra})
js(ASSETS / "blockstates/dna_extractor.json", {"variants": {
    "lit=false": {"model": f"{MOD}:block/dna_extractor"}, "lit=true": {"model": f"{MOD}:block/dna_extractor_on"}}})
js(ASSETS / "blockstates/incubator.json", {"variants": {
    "egg=false": {"model": f"{MOD}:block/incubator"}, "egg=true": {"model": f"{MOD}:block/incubator_egg"}}})
for b in ("dna_extractor", "incubator"): js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"})
js(ASSETS / "models/item/gasparinisaura_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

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
js(DATA / "recipe/gasparinisaura_egg.json",
   {"type": "minecraft:crafting_shapeless", "category": "misc",
    "ingredients": [{"item": f"{MOD}:gasparinisaura_dna"}, {"item": "minecraft:egg"}],
    "result": {"id": f"{MOD}:gasparinisaura_egg", "count": 1}})
js(DATA / "tags/item/gasparinisaura_food.json",
   {"values": [f"minecraft:{i}" for i in ("sweet_berries", "glow_berries", "apple", "carrot", "wheat", "fern", "melon_slice")]})
js(DATA / "tags/block/grazeable.json",
   {"values": [f"minecraft:{i}" for i in ("grass_block", "short_grass", "tall_grass", "fern", "large_fern", "moss_block")]})
js(DATA / "tags/block/incubator_heat.json",
   {"values": ["#minecraft:campfires", "#minecraft:fire"]
              + [f"minecraft:{i}" for i in ("magma_block", "lava", "furnace", "blast_furnace", "smoker")]})
js(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:dna_extractor", f"{MOD}:incubator"]})
js(RES / "data/minecraft/tags/block/mineable/shovel.json",
   {"values": [f"{MOD}:sediment", f"{MOD}:gasparinisaura_fossil"]})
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
CAPA, FILA, X0 = 2, 4, 4
SITIOS = {"completo": HUESOS, "parcial_1": ["skull", "spine", "ribs"], "parcial_2": ["leg", "tail"],
          "parcial_3": ["ribs", "leg"]}
W, H, D = 13, 4, 9
for n, (sitio, huesos) in enumerate(SITIOS.items()):
    r = random.Random(100 + n)
    celdas = {}
    for y in range(H):
        for x in range(W):
            for z in range(D):
                d = math.hypot((x - 6) / 6.4, (z - 4) / 4.4) + (H - 1 - y) * .08 + r.uniform(-.09, .09)
                if d < 1:
                    if y == H - 1 and r.random() < (.12 if d < .6 else .5):
                        celdas[x, y, z] = ("minecraft:coarse_dirt", None, None)
                    else:
                        celdas[x, y, z] = (f"{MOD}:sediment", {"height": "4"}, None)
    for h in huesos:
        x = X0 + HUESOS.index(h)
        # El primer hueso queda a la vista en un hueco, para que el yacimiento se reconozca desde arriba.
        pista = h == huesos[0]
        celdas[x, CAPA, FILA] = (f"{MOD}:gasparinisaura_fossil",
                                 {"bone": h, "condition": "intact", "plaster": "none", "facing": "north",
                                  "cover": "1" if pista else "4"}, None)
        celdas[x, H - 1, FILA] = ("minecraft:air", None, None) if pista else (f"{MOD}:sediment", {"height": "3"}, None)
    plantilla(f"gasparinisaura_site/{sitio}", (W, H, D), celdas)
plantilla("prueba_vacia", (5, 5, 5), {(0, 4, 0): ("minecraft:air", None, None)})

# ---------- generación en el mundo ----------
SITE = f"{MOD}:gasparinisaura_site"
js(DATA / "worldgen/template_pool/gasparinisaura_site.json",
   {"fallback": "minecraft:empty", "elements": [
       {"weight": 1 if s == "completo" else 2,
        "element": {"element_type": "minecraft:single_pool_element", "location": f"{SITE}/{s}",
                    "projection": "rigid", "processors": "minecraft:empty"}} for s in SITIOS]})
js(DATA / "worldgen/structure/gasparinisaura_site.json",
   {"type": "minecraft:jigsaw", "biomes": f"#{MOD}:has_structure/gasparinisaura_site",
    "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none",
    "start_pool": SITE, "size": 1, "start_height": {"absolute": -(H - 1)},
    "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80, "use_expansion_hack": False})
js(DATA / "worldgen/structure_set/gasparinisaura_site.json",
   {"structures": [{"structure": SITE, "weight": 1}],
    "placement": {"type": "minecraft:random_spread", "spacing": 20, "separation": 8, "salt": 760319425}})
js(DATA / "tags/worldgen/biome/has_structure/gasparinisaura_site.json",
   {"values": ["#minecraft:is_badlands", "#minecraft:is_savanna", "minecraft:desert", "minecraft:plains",
               "minecraft:sunflower_plains", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills"]})

# ---------- idiomas ----------
EN = {"itemGroup.finalera": "Final Era", "item.finalera.amber": "Amber", "block.finalera.sediment": "Sediment",
      "block.finalera.gasparinisaura_fossil": "Gasparinisaura Fossil",
      "block.finalera.preparation_table": "Preparation Table", "item.finalera.plaster": "Plaster",
      "item.finalera.plastered_fossil": "Plastered Fossil", "block.finalera.dna_extractor": "DNA Extractor", "block.finalera.incubator": "Incubator",
      "item.finalera.gasparinisaura_dna": "Gasparinisaura Fossil DNA", "item.finalera.gasparinisaura_egg": "Gasparinisaura Egg",
      "item.finalera.gasparinisaura_spawn_egg": "Wild Gasparinisaura Spawn Egg", "entity.finalera.gasparinisaura": "Gasparinisaura",
      "message.finalera.extractor": "DNA: %s%% · Amber: %s", "message.finalera.extractor_busy": "Extracting… DNA: %s%% · Amber: %s",
      "message.finalera.needs_amber": "It needs amber to work. DNA: %s%%", "message.finalera.incubator_empty": "Place a cloned egg",
      "message.finalera.incubator": "Incubating: %s%%", "message.finalera.incubator_cold": "The egg is cold: put a heat source below (%s%%)",
      "message.finalera.imprinted": "It looked at you as soon as it hatched. Now you are its family",
      "message.finalera.status": "Trust: %s · Food: %s · Living DNA: %s%%", "message.finalera.no_trust": "It does not trust you enough to obey yet",
      "condition.finalera.intact": "Intact",
      "condition.finalera.cracked": "Cracked", "item.finalera.bone_fragment": "Broken Fossil",
      "item.finalera.gasparinisaura_skull": "Gasparinisaura Skull",
      "item.finalera.gasparinisaura_spine": "Gasparinisaura Spine",
      "item.finalera.gasparinisaura_ribs": "Gasparinisaura Ribs",
      "item.finalera.gasparinisaura_leg": "Gasparinisaura Leg",
      "item.finalera.gasparinisaura_tail": "Gasparinisaura Tail"}
ES = {"itemGroup.finalera": "Final Era", "item.finalera.amber": "Ámbar", "block.finalera.sediment": "Sedimento",
      "block.finalera.gasparinisaura_fossil": "Fósil de Gasparinisaura",
      "block.finalera.preparation_table": "Mesa de preparación", "item.finalera.plaster": "Yeso",
      "item.finalera.plastered_fossil": "Fósil enyesado", "block.finalera.dna_extractor": "Extractor de ADN", "block.finalera.incubator": "Incubadora",
      "item.finalera.gasparinisaura_dna": "ADN fósil de Gasparinisaura", "item.finalera.gasparinisaura_egg": "Huevo de Gasparinisaura",
      "item.finalera.gasparinisaura_spawn_egg": "Generar Gasparinisaura salvaje", "entity.finalera.gasparinisaura": "Gasparinisaura",
      "message.finalera.extractor": "ADN: %s%% · Ámbar: %s", "message.finalera.extractor_busy": "Extrayendo… ADN: %s%% · Ámbar: %s",
      "message.finalera.needs_amber": "Necesita ámbar para funcionar. ADN: %s%%", "message.finalera.incubator_empty": "Poné un huevo clonado",
      "message.finalera.incubator": "Incubando: %s%%", "message.finalera.incubator_cold": "El huevo está frío: poné una fuente de calor debajo (%s%%)",
      "message.finalera.imprinted": "Te miró apenas nació. Ahora sos su familia",
      "message.finalera.status": "Confianza: %s · Comida: %s · ADN vivo: %s%%", "message.finalera.no_trust": "Todavía no confía tanto en vos como para obedecer",
      "condition.finalera.intact": "Intacto",
      "condition.finalera.cracked": "Agrietado", "item.finalera.bone_fragment": "Fósil roto",
      "item.finalera.gasparinisaura_skull": "Cráneo de Gasparinisaura",
      "item.finalera.gasparinisaura_spine": "Columna de Gasparinisaura",
      "item.finalera.gasparinisaura_ribs": "Costillas de Gasparinisaura",
      "item.finalera.gasparinisaura_leg": "Pata de Gasparinisaura",
      "item.finalera.gasparinisaura_tail": "Cola de Gasparinisaura"}
for l, t in (("en_us", EN), ("es_es", ES), ("es_ar", ES)):
    js(ASSETS / f"lang/{l}.json", t)
