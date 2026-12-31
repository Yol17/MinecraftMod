"""Bloques del relieve del Carbonífero: arena con ondas, barro rajado, algas varadas y las capas finas de suelo.
La forma del terreno la hace world/relief/Relief.java, y qué suelo va en cada lugar, ReliefGround.java."""
import math, random
from PIL import Image

CAPAS = {"peat_layer": ("Peat Layer", "Capa de turba", None), "mud_layer": ("Mud Layer", "Capa de barro", "minecraft:block/mud"),
         "dry_mud_layer": ("Dry Mud Layer", "Capa de barro seco", "minecraft:block/packed_mud"), "litter_layer": ("Leaf Litter", "Hojarasca", "minecraft:block/podzol_top"),
         "sand_layer": ("Sand Layer", "Capa de arena", "minecraft:block/sand"), "ash_layer": ("Ash Layer", "Capa de ceniza", None)}
TEXTOS = {"block.rippled_sand": ("Rippled Sand", "Arena con ondas"), "block.cracked_mud": ("Cracked Mud", "Barro rajado"), "block.seaweed_wrack": ("Stranded Seaweed", "Algas varadas"),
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
    for b, (_, _, dibujo) in CAPAS.items():
        t = dibujo or f"{MOD}:block/{b.removesuffix('_layer')}"
        for n in range(1, 8):
            alto = n * 2; lado = {"texture": "#t", "uv": [0, 16 - alto, 16, 16]}
            js(ASSETS / f"models/block/{b}_{n}.json", {"parent": "minecraft:block/block", "textures": {"t": t, "particle": t}, "elements": [{"from": [0, 0, 0], "to": [16, alto, 16], "faces": {
                "up": {"texture": "#t", "uv": [0, 0, 16, 16]}, "down": {"texture": "#t", "uv": [0, 0, 16, 16], "cullface": "down"}, **{f: {**lado, "cullface": f} for f in ("north", "south", "east", "west")}}}]})
        js(ASSETS / f"blockstates/{b}.json", {"variants": {f"layers={n}": {"model": f"{MOD}:block/{b}_{n}"} for n in range(1, 8)}})
        js(ASSETS / f"models/item/{b}.json", {"parent": f"{MOD}:block/{b}_4"}); js(DATA / f"loot_table/blocks/{b}.json", suelta(b))
    import json
    for lista, bloques in (("minecraft/tags/block/mineable/shovel", ["rippled_sand", "cracked_mud", *CAPAS]), (f"{MOD}/tags/block/past_ground", ["rippled_sand", "cracked_mud"])):
        p = g["RES"] / f"data/{lista}.json"; t = json.loads(p.read_text()); t["values"] += [f"{MOD}:{b}" for b in bloques]; js(p, t)
