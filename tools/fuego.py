"""El fuego que avanza por la vegetación: su dibujo (el de siempre), la turba al rojo y sus etiquetas. Lo llama generar_recursos.py."""
import json, math, random
from PIL import Image

TEXTOS = {"block.wildfire": ("Fire", "Fuego"), "block.smoldering_peat": ("Smoldering Peat", "Turba al rojo")}


def generar(g):
    g = type("G", (), g)
    js, m, r = g.js, lambda n: f"{g.MOD}:{n}", random.Random(36)
    # Mismas piezas que el fuego común, pero avisando que tienen transparencia.
    piezas = [f"{a}{i}" for a in ("floor", "side", "side_alt", "up", "up_alt") for i in (0, 1)]
    for p in piezas: js(g.ASSETS / f"models/block/wildfire_{p}.json", {"parent": f"minecraft:block/fire_{p}", "render_type": "minecraft:cutout"})
    usa = lambda *partes, **giro: [{"model": m(f"block/wildfire_{p}{i}"), **giro} for p in partes for i in (0, 1)]
    nada = {c: "false" for c in ("north", "east", "south", "west", "up")}
    lados = [{"when": {"OR": [{c: "true"}, nada]}, "apply": usa("side", "side_alt", **({"y": a} if a else {}))} for c, a in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]
    js(g.ASSETS / "blockstates/wildfire.json", {"multipart": [{"when": nada, "apply": usa("floor")}, *lados, {"when": {"up": "true"}, "apply": usa("up", "up_alt")}]})
    # Turba con grietas encendidas, que laten.
    turba = Image.open(g.ASSETS / "textures/block/peat.png").convert("RGBA")
    grietas, x = set(), 2
    for x0, y0, dx, dy in ((0, 3, 1, .45), (9, 0, -.35, 1), (15, 9, -1, .3), (4, 15, .5, -1)):
        x, y = x0, y0
        for _ in range(11):
            if 0 <= x < 16 and 0 <= y < 16: grietas.add((int(x), int(y)))
            x += dx + r.uniform(-.4, .4); y += dy + r.uniform(-.4, .4)
    im = Image.new("RGBA", (16, 64))
    for f in range(4):
        for y in range(16):
            for x in range(16):
                a, b, c, _ = turba.getpixel((x, y))
                if (x, y) in grietas:
                    k = .72 + .28 * math.sin(f * math.pi / 2 + (x * 5 + y * 3) % 7)
                    im.putpixel((x, y + f * 16), (int(255 * k), int(118 * k * k), int(24 * k), 255))
                else:
                    cerca = any((x + i, y + j) in grietas for i in (-1, 0, 1) for j in (-1, 0, 1))
                    im.putpixel((x, y + f * 16), (min(255, int(a * .8 + (46 if cerca else 0))), int(b * .7 + (8 if cerca else 0)), int(c * .7), 255))
    g.save(im, "block/smoldering_peat")
    js(g.ASSETS / "textures/block/smoldering_peat.png.mcmeta", {"animation": {"frametime": 9, "interpolate": True}})
    js(g.ASSETS / "models/block/smoldering_peat.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/smoldering_peat")}})
    js(g.ASSETS / "blockstates/smoldering_peat.json", {"variants": {"": {"model": m("block/smoldering_peat")}}})
    js(g.DATA / "loot_table/blocks/smoldering_peat.json", {"type": "minecraft:block", "pools": [g.entrega(m("peat"), g.sobrevive)]})
    js(g.RES / "data/minecraft/tags/block/fire.json", {"values": [m("wildfire")]})
    p = g.RES / "data/minecraft/tags/block/mineable/shovel.json"; t = json.loads(p.read_text())
    if m("smoldering_peat") not in t["values"]: t["values"].append(m("smoldering_peat"))
    js(p, t)
