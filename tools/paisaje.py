"""El paisaje del Carbonífero: las plantas, los corales y las rocas que se sumaron con el mapa de la época.
generar_recursos.py llama a dibujos() antes de repartir las plantas y a generar() al final, y presta sus funciones."""
import json, math, random
from types import SimpleNamespace
from PIL import Image

TAU = 2 * math.pi
TEXTOS = {
"block.sphenophyllum": ("Sphenophyllum", "Sphenophyllum"), "block.mariopteris": ("Mariopteris", "Mariopteris"), "block.syringopora": ("Organ Pipe Coral", "Coral de tubos"),
"block.glass_sponge": ("Glass Sponge", "Esponja de vidrio"), "block.black_shale": ("Black Shale", "Lutita negra"),
"biome.pangea_range": ("Pangean Range", "Cordillera de Pangea"), "biome.pangea_range_305": ("Pangean Range", "Cordillera de Pangea"),
"notebook.range": ("Pangean Range", "Cordillera de Pangea"),
"notebook.range.text": ("Two continents crashed and folded the rock. Its remains are the Appalachians and old hills of Europe. The dry slopes had Cordaites and the first conifers.",
    "Chocaron dos continentes y la roca se plegó. Lo que queda son los Apalaches y sierras viejas de Europa. En las laderas secas había Cordaites y las primeras coníferas."),
"notebook.cyclothem": ("Layers that Repeat", "Capas que se repiten"),
"notebook.cyclothem.text": ("Sandstone, coal, black shale, limestone, and again. River, swamp, deep sea, clear sea: the sea came and went as the southern ice melted and grew.",
    "Arenisca, carbón, lutita negra, caliza, y otra vez. Río, pantano, mar hondo, mar claro: el mar iba y venía según se derretía o crecía el hielo del sur."),
"notebook.sphenophyllum": ("Sphenophyllum", "Sphenophyllum"),
"notebook.sphenophyllum.text": ("A small relative of horsetails, with wedge leaves in wheels. It crept over the ground and leaned on other plants.",
    "Pariente chico de las colas de caballo, con hojas como cuñas puestas en rueda. Se arrastraba y se apoyaba en otras plantas."),
"notebook.mariopteris": ("Mariopteris", "Mariopteris"),
"notebook.mariopteris.text": ("It looks like a fern but had seeds. It climbed trunks looking for light: the coal forests already had lianas. You can climb it.",
    "Parece un helecho, pero tenía semillas. Trepaba por los troncos buscando luz: los bosques de carbón ya tenían lianas. Se puede trepar."),
"notebook.glass_sponge": ("Glass Sponge", "Esponja de vidrio"),
"notebook.glass_sponge.text": ("Its skeleton is made of silica needles, like glass. In the dark bottom there is little oxygen, and almost nothing else lives here.",
    "Su esqueleto es de agujas de sílice, como vidrio. En el fondo oscuro hay poco oxígeno, y casi nada más vive acá."),
"notebook.syringopora": ("Syringopora", "Syringopora"),
"notebook.syringopora.text": ("A colony of stone tubes, with one animal in each. This group, the tabulate corals, disappeared at the end of the Permian.",
    "Una colonia de tubos de piedra, con un animal en cada uno. Este grupo, el de los corales tabulados, desapareció al final del Pérmico."),
}


def color(c, k=1.0): return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)


def dibujos(g):
    """Sphenophyllum: tallos finos con ruedas de hojitas en cuña. Devuelve los modelos."""
    g = SimpleNamespace(**g); nombres = []
    for i in range(3):
        r = random.Random(f"spheno{i}"); im = Image.new("RGBA", (32, 32))
        def pon(x, y, c, k=1.0):
            if 0 <= int(x) < 32 and 0 <= int(y) < 32: im.putpixel((int(x), int(y)), color(c, k * r.uniform(.94, 1.06)))
        for n in range(6):
            lado = (n / 5 * 2 - 1) + r.uniform(-.1, .1); alto = r.uniform(9, 17) * (1 - .35 * abs(lado)); ancho = lado * r.uniform(9, 13)
            tono = r.choice([(104, 150, 66), (88, 134, 60), (122, 164, 78)])
            for q in range(30):
                k = q / 29; x, y = 15.5 + lado * 2 + ancho * k ** 1.3, 31 - alto * math.sin(k * math.pi * .62)
                pon(x, y, (112, 104, 56))
                if q % 6 == 4:
                    # La rueda, vista de costado: hojas más anchas en la punta.
                    for d in (-3, -2, -1, 1, 2, 3):
                        pon(x + d, y - (abs(d) == 3), tono, 1.18 if abs(d) == 3 else .95)
                        if abs(d) >= 2: pon(x + d, y + 1 - (abs(d) == 3), tono, .8)
                    pon(x, y - 2, tono, 1.1); pon(x, y - 1, tono)
        t = "sphenophyllum" + (f"_{i}" if i else ""); g.save(im, f"block/{t}"); g.cruz(t, t, 32, 0, 28, render_type="minecraft:cutout"); nombres.append(t)
    return nombres


def generar(prestado):
    g = SimpleNamespace(**prestado); js, save, MOD, ASSETS, DATA, RES = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.RES
    m = lambda n: f"{MOD}:{n}"; r = random.Random(3101); lienzo = lambda: Image.new("RGBA", (16, 16))
    def pon(img, x, y, c, k=1.0):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 16 and 0 <= y < 16: img.putpixel((x, y), color(c, k * r.uniform(.94, 1.06)))

    # Mariopteris: tallos que suben y frondas de helecho a los costados. Empalma arriba y abajo.
    im = lienzo()
    for cx, fase in ((4, 0), (11, 5)):
        for y in range(16):
            x = cx + 1.4 * math.sin(TAU * (y + fase) / 16); pon(im, x, y, (104, 88, 52))
        for y0, lado in ((1 + fase, 1), (5 + fase, -1), (9 + fase, 1), (13 + fase, -1)):
            x0 = cx + 1.4 * math.sin(TAU * (y0 + fase) / 16); tono = r.choice([(86, 134, 58), (104, 152, 66), (74, 120, 54)])
            for q in range(1, 6):
                X, Y = (x0 + lado * q) % 16, (y0 + q * .35) % 16
                pon(im, X, Y, tono, 1.12)
                if q > 1: pon(im, X, (Y + 1) % 16, tono, .82); q < 5 and pon(im, X, (Y - 1) % 16, tono)
    save(im, "block/mariopteris")
    # El modelo de la enredadera del juego, con otro dibujo.
    js(ASSETS / "models/block/mariopteris.json", {"parent": "minecraft:block/vine", "render_type": "minecraft:cutout", "textures": {"vine": m("block/mariopteris"), "particle": m("block/mariopteris")}})
    caras = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}}
    partes = []
    for c, giro in caras.items():
        modelo = {"model": m("block/mariopteris"), **giro, **({"uvlock": True} if giro else {})}
        partes += [{"when": {c: "true"}, "apply": modelo}, {"when": {k: "false" for k in caras}, "apply": modelo}]
    js(ASSETS / "blockstates/mariopteris.json", {"multipart": partes})
    # Coral de tubos: caños verticales con su anillo de tentáculos.
    im = lienzo()
    for i, x in enumerate((1, 3, 5, 7, 9, 11, 13)):
        top = 3 + [7, 3, 1, 5, 0, 4, 8][i]
        for y in range(top, 16):
            pon(im, x, y, (222, 196, 130), 1.08 if (y + i * 2) % 5 else .84); pon(im, x + 1, y, (184, 152, 96), 1 if (y + i * 2) % 5 else .84)
        for d in (-1, 0, 1, 2): pon(im, x + d, top - 1 - (d in (-1, 2)), (122, 196, 168) if d in (0, 1) else (164, 226, 196))
    save(im, "block/syringopora")
    # Esponja de vidrio: un florero de reja, claro y casi transparente.
    im = lienzo()
    for y in range(1, 15):
        a = 1.2 + 3.6 * math.sin(min(1, (15 - y) / 13) * math.pi * .62)
        for x in range(16):
            d = x - 7.5
            if abs(d) <= a and ((x + y) % 3 == 0 or (x - y) % 3 == 0 or abs(d) > a - 1 or y == 1): pon(im, x, y, (226, 236, 232) if abs(d) > a - 1 else (186, 208, 206))
    for d, y in ((-1, 15), (0, 15), (1, 15), (2, 15), (-2, 15), (3, 15)): pon(im, 7 + d, y, (206, 214, 206))
    save(im, "block/glass_sponge")
    for n in ("syringopora", "glass_sponge"):
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": m(f"block/{n}")}})
        js(ASSETS / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}})
    # Lutita negra: láminas finísimas, con algún nódulo de fosfato.
    im = lienzo()
    for y in range(16):
        base = r.choice([(44, 44, 50), (52, 52, 58), (38, 38, 44), (60, 59, 64)])
        for x in range(16): pon(im, x, y, base, .8 if (x + y * 5) % 11 == 0 else 1)
    for x, y in ((3, 4), (4, 4), (11, 10), (12, 10), (12, 11), (7, 14)): pon(im, x, y, (112, 98, 82))
    save(im, "block/black_shale")
    js(ASSETS / "models/block/black_shale.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/black_shale")}})
    js(ASSETS / "blockstates/black_shale.json", {"variants": {"": {"model": m("block/black_shale")}}})
    js(ASSETS / "models/item/black_shale.json", {"parent": m("block/black_shale")})
    for n in ("mariopteris", "syringopora", "glass_sponge"): js(ASSETS / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"block/{n}")}})
    for n in ("mariopteris", "syringopora", "glass_sponge", "black_shale"): js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [g.entrega(m(n), g.sobrevive)]})
    # Lirios de mar de tres colores. El tallo es el mismo.
    lirio = Image.open(ASSETS / "textures/block/crinoid.png").convert("RGBA"); modelos = [{"model": m("block/crinoid")}]
    for i, mezcla in enumerate((lambda a, b, c: (a * .93, b * 1.2, c * .8), lambda a, b, c: (a * .82, b * 1.02, c * 1.36)), 1):
        im = lirio.copy()
        for y in range(16):
            for x in range(16):
                a, b, c, q = lirio.getpixel((x, y))
                if q and not (y >= 11 and x in (7, 8)): im.putpixel((x, y), color(mezcla(a, b, c)))
        save(im, f"block/crinoid_{i}"); js(ASSETS / f"models/block/crinoid_{i}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": m(f"block/crinoid_{i}")}})
        modelos.append({"model": m(f"block/crinoid_{i}")})
    js(ASSETS / "blockstates/crinoid.json", {"variants": {f"crown={c},tone={i}": modelos[i] if c == "true" else {"model": m("block/crinoid_stem")} for c in ("true", "false") for i in range(3)}})
    for ruta, nuevos in (("data/minecraft/tags/block/mineable/pickaxe.json", ["black_shale"]), ("data/minecraft/tags/block/climbable.json", ["mariopteris"]), ("data/finalera/tags/block/past_ground.json", ["minecraft:granite", "minecraft:calcite"])):
        p = RES / ruta; t = json.loads(p.read_text()); t["values"] += [n if ":" in n else m(n) for n in nuevos if (n if ":" in n else m(n)) not in t["values"]]; js(p, t)
