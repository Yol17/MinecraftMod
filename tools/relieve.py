"""Bloques del relieve del Carbonífero: arena con ondas, barro rajado, algas varadas y las capas finas de suelo.
La forma del terreno la hace world/relief/Relief.java, y qué suelo va en cada lugar, ReliefGround.java."""
import math, random
from PIL import Image

CAPAS = {"peat_layer": ("Peat Layer", "Capa de turba", None), "mud_layer": ("Mud Layer", "Capa de barro", "minecraft:block/mud"),
         "dry_mud_layer": ("Dry Mud Layer", "Capa de barro seco", None), "litter_layer": ("Leaf Litter", "Hojarasca", "minecraft:block/podzol_top"),
         "sand_layer": ("Sand Layer", "Capa de arena", "minecraft:block/sand"), "ash_layer": ("Ash Layer", "Capa de ceniza", None)}
TEXTOS = {"block.tide_pool": ("Tide Pool", "Charco de marea"), "block.lungfish_burrow": ("Lungfish Burrow", "Cueva de pez pulmonado"), "block.fulgurite": ("Fulgurite", "Vidrio de rayo"),
          "block.ashen_log": ("Ash-Covered Log", "Tronco cubierto de ceniza"), "entity.stranded": ("Stranded Animal", "Animal varado"), "entity.falling_tree": ("Falling Tree", "Árbol que se cae"),
          "block.rippled_sand": ("Rippled Sand", "Arena con ondas"), "block.cracked_mud": ("Cracked Mud", "Barro rajado"), "block.seaweed_wrack": ("Stranded Seaweed", "Algas varadas"),
          "biome.tidal_shore": ("Tidal Shore", "Costa de mareas"), **{f"block.{k}": v[:2] for k, v in CAPAS.items()}}


def generar(g):
    js, save, ASSETS, DATA, MOD = (g[k] for k in ("js", "save", "ASSETS", "DATA", "MOD"))
    suelta = lambda b: {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{b}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    # Ondas: lomitas claras y surcos oscuros que cruzan el bloque y siguen en el de al lado.
    r = random.Random(1201); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            onda = math.sin((y + 1.1 * math.sin(x / 16 * 2 * math.pi)) / 16 * 2 * math.pi * 4)
            k = 1 + .10 * onda + r.uniform(-.03, .03)
            im.putpixel((x, y), tuple(min(255, int(v * k)) for v in (216, 202, 158)) + (255,))
    save(im, "block/rippled_sand")
    # Barro rajado: placas de barro separadas por grietas.
    r = random.Random(1202); centros = [(r.uniform(0, 16), r.uniform(0, 16)) for _ in range(7)]; im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = sorted((math.hypot((x - a + 8) % 16 - 8, (y - b + 8) % 16 - 8), i) for i, (a, b) in enumerate(centros))
            borde = d[1][0] - d[0][0]; tono = 1 + (d[0][1] % 3 - 1) * .05 + r.uniform(-.04, .04)
            c = (84, 66, 50) if borde < 1.0 else (142, 116, 88) if borde < 2.0 else (158, 131, 101)
            im.putpixel((x, y), tuple(int(v * tono) for v in c) + (255,))
    save(im, "block/cracked_mud")
    # Algas: cintas enredadas, con huecos.
    r = random.Random(1203); im = Image.new("RGBA", (16, 16))
    for tono in ((58, 50, 26), (78, 70, 34), (98, 92, 44)):
        for _ in range(6):
            x, y, a = r.uniform(0, 16), r.uniform(0, 16), r.uniform(0, 6.28)
            for _ in range(r.randint(7, 14)):
                im.putpixel((int(x) % 16, int(y) % 16), tuple(int(v * r.uniform(.9, 1.1)) for v in tono) + (255,))
                x += math.cos(a) * .9; y += math.sin(a) * .9; a += r.uniform(-.6, .6)
    save(im, "block/seaweed_wrack")
    for b in ("rippled_sand", "cracked_mud"):
        js(ASSETS / f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{b}"}})
        js(ASSETS / f"blockstates/{b}.json", {"variants": {"": [{"model": f"{MOD}:block/{b}"}] if b == "rippled_sand" else [{"model": f"{MOD}:block/{b}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    js(ASSETS / "models/block/seaweed_wrack.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": f"{MOD}:block/seaweed_wrack", "particle": f"{MOD}:block/seaweed_wrack"},
        "elements": [{"from": [0, .4, 0], "to": [16, .4, 16], "faces": {f: {"texture": "#t", "uv": [0, 0, 16, 16]} for f in ("up", "down")}}]})
    js(ASSETS / "blockstates/seaweed_wrack.json", {"variants": {"": [{"model": f"{MOD}:block/seaweed_wrack", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    for b in ("rippled_sand", "cracked_mud", "seaweed_wrack"):
        js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}"}); js(DATA / f"loot_table/blocks/{b}.json", suelta(b))
    # La cueva del pez pulmonado: el mismo barro rajado, con el agujerito redondo por donde respira.
    barro = Image.open(ASSETS / "textures/block/cracked_mud.png").convert("RGBA"); r = random.Random(1204)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 8.2, y - 7.6)
            if d < 3.6:
                c = (24, 18, 14) if d < 1.9 else (92, 74, 57) if d < 2.6 else (182, 154, 122)
                barro.putpixel((x, y), tuple(int(v * r.uniform(.94, 1.06)) for v in c) + (255,))
    save(barro, "block/lungfish_burrow")
    js(ASSETS / "models/block/lungfish_burrow.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"{MOD}:block/lungfish_burrow", "side": f"{MOD}:block/cracked_mud", "bottom": f"{MOD}:block/cracked_mud"}})
    js(ASSETS / "blockstates/lungfish_burrow.json", {"variants": {"": [{"model": f"{MOD}:block/lungfish_burrow", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    js(ASSETS / "models/item/lungfish_burrow.json", {"parent": f"{MOD}:block/lungfish_burrow"}); js(DATA / "loot_table/blocks/lungfish_burrow.json", suelta("cracked_mud"))
    # Charco de marea: no tiene dibujo propio, se ve el agua que lleva adentro.
    js(ASSETS / "models/block/tide_pool.json", {"textures": {"particle": "minecraft:block/water_still"}})
    js(ASSETS / "blockstates/tide_pool.json", {"variants": {"": {"model": f"{MOD}:block/tide_pool"}}})
    # Vidrio de rayo: costra de arena por afuera y vidrio verdoso donde se partió.
    r = random.Random(1205); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = (70, 62, 52) if x >= 12 and y >= 12 and 12 < x < 15 and 12 < y < 15 else (176, 190, 166) if y >= 12 or r.random() < .16 else r.choice(((168, 150, 116), (150, 134, 104), (188, 170, 134), (134, 120, 96)))
            im.putpixel((x, y), tuple(int(v * r.uniform(.95, 1.05)) for v in c) + (255,))
    save(im, "block/fulgurite")
    def tubo(a, b, giro=None, eje="z", pivote=None):
        alto = min(12, b[1] - a[1]); e = {"from": a, "to": b, "faces": {**{f: {"texture": "#t", "uv": [0, 0, b[0] - a[0], alto]} for f in ("north", "south", "east", "west")}, **{f: {"texture": "#t", "uv": [12, 12, 16, 16]} for f in ("up", "down")}}}
        if giro: e["rotation"] = {"origin": pivote or [8, 0, 8], "axis": eje, "angle": giro}
        return e
    js(ASSETS / "models/block/fulgurite.json", {"parent": "minecraft:block/block", "textures": {"t": f"{MOD}:block/fulgurite", "s": "minecraft:block/sand", "particle": f"{MOD}:block/fulgurite"}, "elements": [
        tubo([6.5, -2, 6.5], [9.5, 8, 9.5], 22.5), tubo([3, 6, 7], [5, 12, 9], -22.5, "x", [4, 6, 8]), tubo([8.5, -1, 7], [10.5, 7, 9], -45, "z", [9.5, 1, 8]),
        tubo([7, 0, 9], [8.6, 7, 10.6], 45, "x", [8, 2, 9]), tubo([12, 4.5, 7.2], [13.4, 9, 8.6], -22.5, "z", [13, 5, 8]), tubo([7, 3, 4], [8.4, 9, 5.4], -22.5, "x", [8, 3, 5]),
        {"from": [3, 0, 3.5], "to": [13, 1, 12.5], "faces": {f: {"texture": "#s", "uv": [3, 3, 13, 13 if f in ("up", "down") else 4]} for f in ("up", "north", "south", "east", "west")}}]})
    js(ASSETS / "blockstates/fulgurite.json", {"variants": {"": [{"model": f"{MOD}:block/fulgurite", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    js(ASSETS / "models/item/fulgurite.json", {"parent": f"{MOD}:block/fulgurite"}); js(DATA / "loot_table/blocks/fulgurite.json", suelta("fulgurite"))
    # Tronco cubierto de ceniza: la corteza del árbol escama, apagada y con ceniza pegada en los huecos.
    r = random.Random(1206); im = Image.open(ASSETS / "textures/block/lepidodendron_log.png").convert("RGBA").crop((0, 0, 16, 16)); punta = Image.open(ASSETS / "textures/block/lepidodendron_log_top.png").convert("RGBA").crop((0, 0, 16, 16))
    for dibujo, n in ((im, "ashen_log"), (punta, "ashen_log_top")):
        for y in range(16):
            for x in range(16):
                a, b, c, _ = dibujo.getpixel((x, y)); g_ = (a + b + c) / 3 * .55 + 92; k = g_ * r.uniform(.94, 1.06) + (26 if r.random() < .12 else 0)
                dibujo.putpixel((x, y), (int(min(235, k * 1.02)), int(min(232, k)), int(min(228, k * .97)), 255))
        save(dibujo, f"block/{n}")
    js(ASSETS / "models/block/ashen_log.json", {"parent": "minecraft:block/cube_column", "textures": {"end": f"{MOD}:block/ashen_log_top", "side": f"{MOD}:block/ashen_log"}})
    js(ASSETS / "blockstates/ashen_log.json", {"variants": {"axis=y": {"model": f"{MOD}:block/ashen_log"}, "axis=x": {"model": f"{MOD}:block/ashen_log", "x": 90, "y": 90}, "axis=z": {"model": f"{MOD}:block/ashen_log", "x": 90}}})
    js(ASSETS / "models/item/ashen_log.json", {"parent": f"{MOD}:block/ashen_log"}); js(DATA / "loot_table/blocks/ashen_log.json", suelta("ashen_log"))
    # Mosquito: un puntito con alas.
    im = Image.new("RGBA", (4, 4)); [im.putpixel(p, c) for p, c in (((1, 1), (18, 16, 14, 255)), ((2, 1), (18, 16, 14, 255)), ((1, 2), (18, 16, 14, 255)), ((2, 2), (30, 27, 24, 255)), ((0, 1), (60, 56, 50, 150)), ((3, 1), (60, 56, 50, 150)))]
    save(im, "particle/gnat"); js(ASSETS / "particles/gnat.json", {"textures": [f"{MOD}:gnat"]})
    for b, (_, _, dibujo) in CAPAS.items():
        t = dibujo or f"{MOD}:block/{b.removesuffix('_layer').replace('dry_mud', 'cracked_mud')}"
        for n in range(1, 8):
            alto = n * 2; lado = {"texture": "#t", "uv": [0, 16 - alto, 16, 16]}
            js(ASSETS / f"models/block/{b}_{n}.json", {"parent": "minecraft:block/block", "textures": {"t": t, "particle": t}, "elements": [{"from": [0, 0, 0], "to": [16, alto, 16], "faces": {
                "up": {"texture": "#t", "uv": [0, 0, 16, 16]}, "down": {"texture": "#t", "uv": [0, 0, 16, 16], "cullface": "down"}, **{f: {**lado, "cullface": f} for f in ("north", "south", "east", "west")}}}]})
        js(ASSETS / f"blockstates/{b}.json", {"variants": {f"layers={n}": {"model": f"{MOD}:block/{b}_{n}"} for n in range(1, 8)}})
        js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}_4"}); js(DATA / f"loot_table/blocks/{b}.json", suelta(b))
    import json
    for lista, bloques in (("minecraft/tags/block/mineable/shovel", ["rippled_sand", "cracked_mud", "lungfish_burrow", *CAPAS]), (f"{MOD}/tags/block/past_ground", ["rippled_sand", "cracked_mud", "lungfish_burrow"]),
                           ("minecraft/tags/block/logs", ["ashen_log"]), ("minecraft/tags/item/logs", ["ashen_log"]), ("minecraft/tags/block/mineable/axe", ["ashen_log"])):
        p = g["RES"] / f"data/{lista}.json"; t = json.loads(p.read_text()); t["values"] += [f"{MOD}:{b}" for b in bloques]; js(p, t)
    js(g["RES"] / "data/minecraft/tags/block/dead_bush_may_place_on.json", {"values": ["minecraft:packed_mud", f"{MOD}:cracked_mud"]})
