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
       "b": (212, 190, 148, 255), "w": (238, 224, 190, 255), "k": (48, 36, 26, 255)}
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

# ---------- bloques ----------
TIERRA = [(150, 118, 82), (163, 130, 92), (138, 106, 72), (174, 142, 104), (124, 94, 64)]
rng = random.Random(7)
base = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        capa = [1, 1, 0, 0, 2, 0, 1, 3, 1, 0, 0, 4, 2, 0, 1, 1][(y + (x // 6) % 2) % 16]
        i = capa if rng.random() < .68 else rng.choice([0, 1, 2])
        base.putpixel((x, y), TIERRA[i] + (255,))
save(base, "block/sediment")
HUESO = """
................
................
..dd.......dd...
.dbwd.....dwbd..
.dwwwd...dwwbd..
..dwwbdddbwwd...
...dbwwwwwbd....
...dbwwwwbd.....
....dbwwwbd.....
...dbwwwwwbd....
..dwwbdddbwwd...
.dbwwd...dwwbd..
.dbwd.....dwbd..
..dd.......dd...
................
................""".split()
for nivel, radio in enumerate((2.3, 4.2, 6.2, 99)):
    img = base.copy()
    for y, row in enumerate(HUESO):
        for x, c in enumerate(row):
            if c != "." and math.hypot(x - 7, y - 7.5) <= radio:
                img.putpixel((x, y), PAL[c])
    save(img, f"block/fossil_sediment_{nivel}")
    js(ASSETS / f"models/block/fossil_sediment_{nivel}.json",
       {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/fossil_sediment_{nivel}"}})
js(ASSETS / "models/block/sediment.json",
   {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/sediment"}})
js(ASSETS / "models/item/sediment.json", {"parent": f"{MOD}:block/sediment"})
js(ASSETS / "blockstates/sediment.json", {"variants": {"": {"model": f"{MOD}:block/sediment"}}})
js(ASSETS / "blockstates/fossil_sediment.json",
   {"variants": {f"dusted={i}": {"model": f"{MOD}:block/fossil_sediment_{i}"} for i in range(4)}})

# ---------- botines ----------
HUESOS = ["skull", "spine", "ribs", "leg", "tail"]
for h in HUESOS:
    js(DATA / f"loot_table/archaeology/gasparinisaura_{h}.json",
       {"type": "minecraft:archaeology",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:gasparinisaura_{h}"}]}]})
for bloque, item in (("sediment", "sediment"), ("fossil_sediment", "bone_fragment")):
    js(DATA / f"loot_table/blocks/{bloque}.json",
       {"type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{item}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
js(RES / "data/minecraft/tags/block/mineable/shovel.json",
   {"values": [f"{MOD}:sediment", f"{MOD}:fossil_sediment"]})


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


# El esqueleto queda en orden anatómico: cráneo, columna, costillas, pata y cola.
LUGAR = {"skull": (2, 3, 4), "spine": (5, 2, 4), "ribs": (6, 2, 3), "leg": (7, 1, 5), "tail": (10, 2, 4)}
SITIOS = {"completo": HUESOS, "parcial_1": ["skull", "ribs"], "parcial_2": ["spine", "leg", "tail"],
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
                    raro = y == H - 1 and r.random() < (.12 if d < .6 else .5)
                    celdas[x, y, z] = ("minecraft:coarse_dirt" if raro else f"{MOD}:sediment", None, None)
    for h in huesos:
        x, y, z = LUGAR[h]
        # Siempre asoma al menos un hueso, para que el yacimiento se reconozca desde arriba.
        if h == huesos[0]: y = H - 1
        celdas[x, y, z] = (f"{MOD}:fossil_sediment", {"dusted": "0"},
                           {"id": "minecraft:brushable_block",
                            "LootTable": f"{MOD}:archaeology/gasparinisaura_{h}", "LootTableSeed": Long(0)})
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
      "block.finalera.fossil_sediment": "Fossil-Bearing Sediment", "item.finalera.bone_fragment": "Broken Fossil",
      "item.finalera.gasparinisaura_skull": "Gasparinisaura Skull",
      "item.finalera.gasparinisaura_spine": "Gasparinisaura Spine",
      "item.finalera.gasparinisaura_ribs": "Gasparinisaura Ribs",
      "item.finalera.gasparinisaura_leg": "Gasparinisaura Leg",
      "item.finalera.gasparinisaura_tail": "Gasparinisaura Tail"}
ES = {"itemGroup.finalera": "Final Era", "item.finalera.amber": "Ámbar", "block.finalera.sediment": "Sedimento",
      "block.finalera.fossil_sediment": "Sedimento con fósil", "item.finalera.bone_fragment": "Fósil roto",
      "item.finalera.gasparinisaura_skull": "Cráneo de Gasparinisaura",
      "item.finalera.gasparinisaura_spine": "Columna de Gasparinisaura",
      "item.finalera.gasparinisaura_ribs": "Costillas de Gasparinisaura",
      "item.finalera.gasparinisaura_leg": "Pata de Gasparinisaura",
      "item.finalera.gasparinisaura_tail": "Cola de Gasparinisaura"}
for l, t in (("en_us", EN), ("es_es", ES), ("es_ar", ES)):
    js(ASSETS / f"lang/{l}.json", t)
