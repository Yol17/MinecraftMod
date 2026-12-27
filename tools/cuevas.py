"""Minerales y formaciones de las cuevas del Carbonífero: dibujos, modelos, botín, recetas, etiquetas y textos.
generar_recursos.py llama a generar() al final y presta sus funciones. Dónde sale cada cosa está en BasinRocks.java y CaveDressingFeature.java."""
import json, math, random
from types import SimpleNamespace
from PIL import Image

FORMACIONES = ("vivianite", "pyrite_sun", "cave_pearls", "sulfur_crust", "sal_ammoniac", "vein_quartz", "gypsum_flower", "stalactite", "cave_column", "stone_curtain")
TEXTOS = {
"block.siderite_nodule": ("Siderite Nodule", "Bocha de siderita"), "block.pyrite_ore": ("Pyrite in Coal", "Pirita en carbón"),
"block.anthracite_ore": ("Anthracite", "Antracita"), "block.iridescent_anthracite": ("Peacock Anthracite", "Antracita tornasolada"), "block.clinker": ("Baked Rock", "Roca cocida"),
"block.vivianite": ("Vivianite", "Vivianita"), "block.pyrite_sun": ("Pyrite Sun", "Sol de pirita"), "block.cave_pearls": ("Cave Pearls", "Perlas de cueva"),
"block.sulfur_crust": ("Sulfur Crust", "Costra de azufre"), "block.sal_ammoniac": ("Sal Ammoniac Needles", "Agujas de sal amoniacal"), "block.vein_quartz": ("Rock Quartz", "Cuarzo de roca"),
"block.gypsum_flower": ("Gypsum Flower", "Flor de yeso"), "block.stalactite": ("Stalactite", "Estalactita"), "block.cave_column": ("Cave Column", "Columna de cueva"), "block.stone_curtain": ("Stone Curtain", "Cortina de piedra"),
"item.siderite": ("Siderite", "Siderita"), "item.pyrite": ("Pyrite", "Pirita"), "item.anthracite": ("Anthracite Lump", "Trozo de antracita"), "item.chisel": ("Chisel", "Cincel"),
"item.perfect_fossil": ("Perfect Fossil", "Fósil perfecto"), "item.ancient_dna": ("Carboniferous DNA", "ADN del Carbonífero"),
"tooltip.unidentified": ("Unidentified: take it to the DNA extractor", "Sin identificar: llevalo al extractor de ADN"),
"tooltip.not_yet": ("It cannot be cloned yet", "Todavía no se puede clonar"),
"message.extractor_perfect": ("Reading a perfect fossil…", "Leyendo un fósil perfecto…"),
"notebook.siderite": ("Siderite", "Siderita"),
"notebook.siderite.text": ("Iron carbonate that hardened in the mud around dead animals. At Mazon Creek, Illinois, these nodules kept whole soft bodies, like the Tullimonstrum.",
    "Carbonato de hierro que se endureció en el barro alrededor de animales muertos. En Mazon Creek, Illinois, guardó cuerpos blandos enteros, como el Tullimonstrum."),
"notebook.pyrite": ("Pyrite", "Pirita"),
"notebook.pyrite.text": ("Iron and sulfur in golden cubes: fool's gold. It is common in coal of swamps that the sea covered. Struck with flint, it throws sparks.",
    "Hierro y azufre en cubos dorados: el oro de los tontos. Es común en el carbón de pantanos que tapó el mar. Golpeada con pedernal, saca chispas."),
"notebook.pyrite_sun": ("Pyrite Sun", "Sol de pirita"),
"notebook.pyrite_sun.text": ("A disc with rays, grown flat between sheets of black shale, just above the coal. It is not a fossil. The big ones come from Sparta, Illinois.",
    "Disco con rayos que creció aplastado entre láminas de lutita negra, justo arriba del carbón. No es un fósil. Los grandes son de Sparta, Illinois."),
"notebook.vivianite": ("Vivianite", "Vivianita"),
"notebook.vivianite.text": ("It grows on buried bone and wood. In the dark it is clear; light rusts its iron and turns it blue forever. It was used as a pigment.",
    "Crece sobre huesos y maderas enterrados. A oscuras es transparente; la luz oxida su hierro y la pone azul para siempre. Se usó como pigmento."),
"notebook.anthracite": ("Anthracite", "Antracita"),
"notebook.anthracite.text": ("Coal squeezed and heated as the mountains folded. It is hard, shiny, and burns hotter for longer. Some has a thin film with rainbow colors.",
    "Carbón apretado y calentado cuando se plegó la cordillera. Es dura, brillante y rinde mucho más. A veces tiene una película con colores de arcoíris."),
"notebook.vein_quartz": ("Rock Quartz", "Cuarzo de roca"),
"notebook.vein_quartz.text": ("Hot water ran through the cracks of the folding mountains and left silica behind. That is how these six-sided points grew.",
    "Agua caliente corrió por las grietas de la cordillera que se plegaba y dejó sílice. Así crecieron estas puntas de seis caras."),
"notebook.dripstone": ("Stalactites", "Estalactitas"),
"notebook.dripstone.text": ("Each drop leaves a little limestone. From the ceiling, stalactites; from the floor, stalagmites; joined, a column; along a line, a curtain.",
    "Cada gota deja un poquito de caliza. Del techo, estalactitas; del piso, estalagmitas; si se juntan, una columna; en línea, una cortina."),
"notebook.cave_pearls": ("Cave Pearls", "Perlas de cueva"),
"notebook.cave_pearls.text": ("A grain of sand in a puddle, under a drip. The falling drop turns it, and limestone covers it layer by layer, like a real pearl.",
    "Un grano de arena en un charco, abajo de una gotera. La caída lo mueve y la caliza lo cubre capa por capa, como a una perla de verdad."),
"notebook.gypsum_flower": ("Gypsum Flower", "Flor de yeso"),
"notebook.gypsum_flower.text": ("It only grows in the dry parts of a cave. The gypsum comes out of the pores of the rock and curls like petals.",
    "Crece solo en las partes secas de la cueva. El yeso sale por los poros de la roca y se enrula como si fueran pétalos."),
"notebook.clinker": ("Baked Rock", "Roca cocida"),
"notebook.clinker.text": ("A coal seam caught fire underground and baked the shale above it like a brick. Miners in the United States call it red dog.",
    "Una veta de carbón se prendió fuego bajo tierra y coció la lutita de arriba como un ladrillo. Los mineros de Estados Unidos la llaman «perro rojo»."),
"notebook.sulfur_crust": ("Sulfur Crust", "Costra de azufre"),
"notebook.sulfur_crust.text": ("The burning coal lets out sulfur as gas. When it reaches cold rock it turns solid at once, in yellow crusts.",
    "El carbón que arde larga azufre en forma de gas. Al tocar la roca fría se vuelve sólido de golpe, en costras amarillas."),
"notebook.sal_ammoniac": ("Sal Ammoniac", "Sal amoniacal"),
"notebook.sal_ammoniac.text": ("White needles that go from gas to crystal without being liquid. They form at the mouths of burning seams, and rain dissolves them.",
    "Agujas blancas que pasan de gas a cristal sin ser líquidas. Se forman en las bocas de las vetas que arden, y la lluvia las disuelve."),
}


def color(c, k=1.0, a=255): return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (a,)


def generar(prestado):
    g = SimpleNamespace(**prestado); js, save, MOD, ASSETS, DATA, RES = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.RES
    m = lambda n: f"{MOD}:{n}"; r = random.Random(3500); lienzo = lambda: Image.new("RGBA", (16, 16))
    bloque = lambda n: Image.open(ASSETS / f"textures/block/{n}.png").convert("RGBA")
    def pon(img, x, y, c, k=1.0, a=255, ruido=.05):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 16 and 0 <= y < 16: img.putpixel((x, y), color(c, k * r.uniform(1 - ruido, 1 + ruido), a))

    # ---------------- Minerales en la roca
    # Siderita: una bocha con capas, partida al medio como las que se abren en Mazon Creek.
    im = bloque("black_shale")
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.6) / 6.6, (y - 7.8) / 5.7)
            if d < 1:
                capa = (150, 98, 58) if d > .78 else (176, 124, 78) if d > .56 else (134, 90, 58) if d > .46 else (188, 146, 100)
                pon(im, x, y, capa, 1.16 - .34 * (x + y) / 30 - (.22 if d > .9 else 0))
            elif d < 1.16: pon(im, x, y, (24, 24, 28))
    for x, y in ((5, 6), (6, 7), (7, 7), (8, 8), (9, 8), (10, 9), (7, 9), (6, 10)): pon(im, x, y, (96, 62, 42))
    save(im, "block/siderite_nodule")
    # Pirita: cubos con tres caras y las estrías finas de verdad, en carbón.
    im = lienzo()
    for y in range(16):
        b = r.choice([(30, 30, 34), (38, 38, 43), (25, 25, 29)])
        for x in range(16): pon(im, x, y, b, 1.35 if (x * 3 + y * 7) % 23 == 0 else 1)
    for cx, cy, t in ((2, 2, 5), (9, 1, 4), (8, 8, 6), (1, 10, 4), (13, 6, 3)):
        for y in range(t):
            for x in range(t):
                k = 1.18 if y == 0 else .62 if x == t - 1 or y == t - 1 else 1.0 if y % 2 else .88
                pon(im, cx + x, cy + y, (222, 184, 84), k, ruido=.02)
        pon(im, cx + 1, cy, (255, 244, 190), ruido=0)
    save(im, "block/pyrite_ore")
    # Antracita: fractura en conchas, con brillo casi de metal.
    def antracita(tono):
        im = lienzo()
        centros = [(2, 3), (10, 1), (6, 8), (14, 7), (1, 12), (10, 13)]
        for y in range(16):
            for x in range(16):
                ds = sorted((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2, i) for i, (a, b) in enumerate(centros))
                d, i = ds[0]; borde = ds[1][0] - d < 7; aro = int(math.sqrt(d) * 1.35) % 3
                pon(im, x, y, tono(x, y, i, math.sqrt(d)), (.55 if borde else 1.0) * (1.28 if aro == 0 else .92), ruido=.03)
        for x, y in ((3, 2), (4, 2), (11, 1), (6, 7), (7, 7), (13, 6), (10, 12)): pon(im, x, y, tono(x, y, 0, 0), 2.1, ruido=0)
        return im
    save(antracita(lambda x, y, i, d: (52, 56, 66)), "block/anthracite_ore")
    ARCO = [(64, 92, 176), (106, 74, 176), (176, 70, 138), (206, 128, 60), (190, 180, 70), (64, 160, 118), (54, 128, 178)]
    def tornasol(x, y, i, d):
        q = (d * .85 + i * 1.7) % len(ARCO); a, b = ARCO[int(q)], ARCO[(int(q) + 1) % len(ARCO)]; k = q % 1
        return tuple(a[j] * (1 - k) + b[j] * k for j in range(3))
    save(antracita(lambda x, y, i, d: tuple(v * .78 for v in tornasol(x, y, i, d))), "block/iridescent_anthracite")
    # Roca cocida: ladrillo natural, con láminas, grietas y burbujas.
    im = lienzo()
    for y in range(16):
        b = r.choice([(172, 82, 54), (188, 96, 60), (156, 70, 50), (200, 116, 74), (146, 62, 48)])
        for x in range(16): pon(im, x, y, b, .84 if (x // 3 + y * 2) % 7 == 0 else 1)
    for x0, y0 in ((3, 0), (11, 5), (6, 10)):
        x = x0
        for y in range(y0, min(16, y0 + 6)): pon(im, x, y, (84, 38, 34)); x += r.choice((-1, 0, 1))
    for x, y in ((8, 3), (13, 2), (2, 8), (9, 12), (14, 13), (4, 14)): pon(im, x, y, (92, 46, 40)); pon(im, x, y + 1, (222, 146, 98))
    save(im, "block/clinker")

    # ---------------- Formaciones
    # Sol de pirita: rayos finos que salen del centro, con el borde irregular.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5; d = math.hypot(dx, dy); an = math.atan2(dy, dx)
            if d < 7.1 + .5 * math.sin(an * 5 + 1) + .3 * math.sin(an * 11):
                rayo = math.sin(an * 11 + .4) > 0
                aro = .84 if 3.4 < d < 4.3 or 5.7 < d < 6.3 else 1.0
                pon(im, x, y, (214, 172, 78), (1.22 if rayo else .66 if d > 1.5 else 1) * aro * (1.12 - .012 * (x + y)), ruido=.02)
    pon(im, 7, 7, (255, 238, 172)); pon(im, 8, 7, (246, 220, 140)); pon(im, 7, 8, (246, 220, 140)); pon(im, 8, 8, (206, 168, 84))
    save(im, "block/pyrite_sun")
    # Costra de azufre.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 7.6, (y - 7.5) / 7.2) + .16 * math.sin(x * 1.7 + y) + .1 * math.sin(y * 2.3)
            if d < .96: pon(im, x, y, r.choice([(236, 212, 62), (246, 228, 96), (220, 188, 44), (250, 238, 140)]), .8 if d > .82 else 1)
    save(im, "block/sulfur_crust")
    # Agujas y cristales: cada uno es una línea con lado de luz y lado de sombra.
    def aguja(img, x0, y0, an, largo, ancho, c, punta=None, a=255):
        for q in range(int(largo * 2)):
            t = q / 2; w = ancho * (1 if t < largo - ancho * 1.4 else max(.0, (largo - t) / (ancho * 1.4)))
            for s in range(-3, 4):
                if abs(s) <= w / 2 + .01:
                    k = 1.2 if s < 0 else .78 if s > 0 else 1.0
                    pon(img, x0 + math.sin(an) * t + math.cos(an) * s, y0 - math.cos(an) * t + math.sin(an) * s, punta if punta and t > largo - 2 else c, k, a, .02)
    im = lienzo()
    for i in range(15): aguja(im, 7.5 + r.uniform(-3, 3), 15, r.uniform(-.95, .95), r.uniform(5, 10), 1, (232, 230, 220), (250, 246, 212))
    for x in range(3, 13): pon(im, x, 15, (214, 204, 168))
    save(im, "block/sal_ammoniac")
    im = lienzo()
    for x, an, l, w in ((4, -.5, 8, 2), (12, .55, 8, 2), (6, -.2, 12, 3), (10, .22, 11, 3), (8, .02, 14, 3)): aguja(im, x, 15, an, l, w, (206, 214, 222), (244, 248, 252))
    save(im, "block/vein_quartz")
    # Flor de yeso: pétalos que se enrulan hacia afuera.
    im = lienzo()
    for giro, l in ((-.10, 17), (.10, 17), (-.19, 15), (.19, 15), (-.31, 12), (.31, 12)):
        x, y, a = 7.5, 15.0, .25 * (1 if giro > 0 else -1)
        for q in range(l):
            k = 1.04 - .02 * abs(q - l * .5) - (.12 if giro > 0 else 0)
            pon(im, x, y, (250, 246, 238), k, ruido=.01); pon(im, x + (1 if giro > 0 else -1), y, (206, 196, 182), k, ruido=.01)
            x += math.sin(a) * .95; y -= math.cos(a) * .95; a += giro * (.55 + q * .09)
    save(im, "block/gypsum_flower")
    # Vivianita: láminas en abanico. Cuatro tonos, del transparente al azul de tinta.
    TONOS = [((206, 232, 222), 92), ((120, 196, 190), 160), ((52, 128, 172), 220), ((34, 62, 140), 255)]
    for n, (c, a) in enumerate(TONOS):
        im = lienzo()
        for x, an, l, w in ((5, -.85, 8, 2), (11, .85, 8, 2), (6, -.42, 10, 3), (10, .45, 10, 3), (8, 0, 12, 3), (3, -.3, 5, 1), (13, .3, 5, 1)):
            aguja(im, x, 15, an, l, w, c, tuple(min(255, v * 1.35 + 14) for v in c), a)
        save(im, f"block/vivianite_{n}")
    # Caliza de goteo: crema, con vetas verticales más oscuras y un brillo de mojado.
    im = lienzo()
    for x in range(16):
        b = r.choice([(206, 184, 146), (218, 200, 166), (190, 164, 124), (226, 212, 184), (200, 172, 132)])
        for y in range(16): pon(im, x, y, b, 1 + .07 * math.sin(y * .8 + x) - (.13 if (y + x * 5) % 13 == 0 else 0), ruido=.02)
    for x, y in ((3, 2), (3, 3), (9, 6), (9, 7), (13, 11), (6, 12)): pon(im, x, y, (246, 238, 220), ruido=0)
    save(im, "block/flowstone")
    # Cortina: franjas como panceta, que por eso se llama así. La de abajo, desflecada.
    def cortina(desfleca):
        im = lienzo()
        for x in range(16):
            fin = 10 + 3 * math.sin(x * .9) + 1.6 * math.sin(x * 2.1) if desfleca else 16
            for y in range(16):
                if y > fin: continue
                f = (y + 1.4 * math.sin(x * math.pi / 8)) % 8
                c = (166, 92, 58) if f < 1.4 else (206, 158, 112) if f < 2.6 else (230, 212, 180) if f < 5.4 else (216, 190, 150)
                pon(im, x, y, c, .93 + .1 * math.sin(x * math.pi / 4), ruido=.02)
        return im
    save(cortina(False), "block/stone_curtain"); save(cortina(True), "block/stone_curtain_hem")
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (240, 232, 214), 1.05 - .28 * ((x % 4) + (y % 4)) / 6, ruido=.02)
    save(im, "block/cave_pearl")

    # ---------------- Modelos
    todas = lambda t, menos=(): {f: {"texture": t} for f in ("up", "down", "north", "south", "east", "west") if f not in menos}
    def cubo_(a, b, t="#t", menos=()): return {"from": a, "to": b, "faces": todas(t, menos)}
    def modelo(n, texturas, elementos, tipo="cutout", **mas): js(ASSETS / f"models/block/{n}.json", {"render_type": f"minecraft:{tipo}", "textures": {**texturas, "particle": next(iter(texturas.values()))}, "elements": elementos, **mas})
    GIROS = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}
    def caras(n, modelos, extra=""):
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={f}{extra}": ([{"model": m(f"block/{x}"), **q} for x in modelos] if len(modelos) > 1 else {"model": m(f"block/{modelos[0]}"), **q}) for f, q in GIROS.items()}})
    def disco(alto): return [{"from": [0, 0, 0], "to": [16, alto, 16], "faces": {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}, "down": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]
    # El disco lleva canto: se dibuja en tres láminas pegadas.
    modelo("pyrite_sun", {"t": m("block/pyrite_sun")}, [e for h in (.6, 1.1, 1.6) for e in disco(h)], ambientocclusion=False); caras("pyrite_sun", ["pyrite_sun"])
    grumo = lambda x, z, w, h: cubo_([x, 0, z], [x + w, h, z + w], menos=("down",))
    modelo("sulfur_crust", {"t": m("block/sulfur_crust")}, disco(.6) + disco(1.0) + [grumo(3, 4, 4, 2.4), grumo(8, 6, 5, 3), grumo(6, 10, 3, 2)]); caras("sulfur_crust", ["sulfur_crust"])
    for n in ("sal_ammoniac", "vein_quartz", "gypsum_flower"):
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": m(f"block/{n}")}}); caras(n, [n])
    for i in range(4): js(ASSETS / f"models/block/vivianite_{i}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:translucent", "textures": {"cross": m(f"block/vivianite_{i}")}})
    js(ASSETS / "blockstates/vivianite.json", {"variants": {f"facing={f},tone={i}": {"model": m(f"block/vivianite_{i}"), **q} for f, q in GIROS.items() for i in range(4)}})
    # Perlas: bolitas sueltas de distinto tamaño. Tres repartos.
    for i in range(3):
        q = random.Random(f"perla{i}"); puestas = []
        while len(puestas) < 9:
            t = q.choice((1.4, 2, 2, 2.8)); x, z = q.uniform(2, 14 - t), q.uniform(2, 14 - t)
            if all(abs(x - a) > (t + b) / 2 + .5 or abs(z - c) > (t + b) / 2 + .5 for a, c, b in puestas): puestas.append((x, z, t))
        f = lambda v: round(v, 2)
        modelo(f"cave_pearls_{i}", {"t": m("block/cave_pearl")}, [e for x, z, t in puestas for e in (
            {"from": [f(x), f(t * .15), f(z)], "to": [f(x + t), f(t * .85), f(z + t)], "faces": {c: {"texture": "#t", "uv": [0, 0, 4, 4]} for c in ("up", "north", "south", "east", "west")}},
            {"from": [f(x + t * .17), 0, f(z + t * .17)], "to": [f(x + t * .83), f(t), f(z + t * .83)], "faces": {c: {"texture": "#t", "uv": [0, 0, 3, 3]} for c in ("up", "north", "south", "east", "west")}})], "solid")
    caras("cave_pearls", [f"cave_pearls_{i}" for i in range(3)])
    # Estalactita colgando: la roca está arriba. La parada es la misma, dada vuelta.
    PARTES = [[(6, 4, 10, 16), (7, 0, 9, 4)], [(5, 6, 11, 16), (5.6, 0, 10.4, 6)], [(3, 11, 13, 16), (4, 4, 12, 11), (4.6, 0, 11.4, 4)]]
    for i, p in enumerate(PARTES): modelo(f"stalactite_{i}", {"t": m("block/flowstone")}, [cubo_([a, y0, a], [b, y1, b]) for a, y0, b, y1 in p], "solid")
    js(ASSETS / "blockstates/stalactite.json", {"variants": {f"hanging={h},size={i}": {"model": m(f"block/stalactite_{i}"), **({} if h == "true" else {"x": 180})} for h in ("true", "false") for i in range(3)}})
    modelo("cave_column", {"t": m("block/flowstone")}, [cubo_([4, 0, 4], [12, 16, 12])], "solid")
    modelo("cave_column_end", {"t": m("block/flowstone")}, [cubo_([2, 13, 2], [14, 16, 14]), cubo_([3, 10, 3], [13, 13, 13])], "solid")
    js(ASSETS / "blockstates/cave_column.json", {"multipart": [{"apply": {"model": m("block/cave_column")}}, {"when": {"up": "true"}, "apply": {"model": m("block/cave_column_end")}},
                                                             {"when": {"down": "true"}, "apply": {"model": m("block/cave_column_end"), "x": 180}}]})
    # La cortina ondula: cuatro paños corridos un poco cada uno.
    for n in ("stone_curtain", "stone_curtain_hem"):
        paños = [{"from": [i * 4, 0, 7 + d], "to": [i * 4 + 4, 16, 9 + d], "faces": {"north": {"texture": "#t", "uv": [12 - i * 4, 0, 16 - i * 4, 16]}, "south": {"texture": "#t", "uv": [i * 4, 0, i * 4 + 4, 16]},
                  "east": {"texture": "#t", "uv": [i * 4 + 2, 0, i * 4 + 4, 16]}, "west": {"texture": "#t", "uv": [i * 4, 0, i * 4 + 2, 16]}, "up": {"texture": "#t", "uv": [i * 4, 0, i * 4 + 4, 2]}}} for i, d in enumerate((0, 1, 0, -1))]
        modelo(n, {"t": m(f"block/{n}")}, paños)
    js(ASSETS / "blockstates/stone_curtain.json", {"variants": {f"axis={e},bottom={b}": {"model": m("block/stone_curtain" + ("_hem" if b == "true" else "")), **({"y": 90} if e == "z" else {})} for e in "xz" for b in ("true", "false")}})
    MACIZOS = ("siderite_nodule", "pyrite_ore", "anthracite_ore", "iridescent_anthracite", "clinker")
    for n in MACIZOS:
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}}); js(ASSETS / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}})
        js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")})
    plano = lambda n, t: js(ASSETS / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(t)}})
    for n in ("pyrite_sun", "sulfur_crust", "sal_ammoniac", "vein_quartz", "gypsum_flower", "stone_curtain"): plano(n, f"block/{n}")
    plano("vivianite", "block/vivianite_1")

    # ---------------- Objetos
    def piedra(tonos, forma, brillo):
        im = lienzo()
        for y in range(16):
            for x in range(16):
                d = math.hypot((x - 7.5) / forma[0], (y - 8) / forma[1]) + .1 * math.sin(x * 1.3 + y * 2.1)
                if d < 1: pon(im, x, y, tonos[(x // 3 + y // 3 + (x * y) % 3) % len(tonos)], (1.22 - (x + y) * .025) * (.6 if d > .84 else 1))
        for x, y in brillo: pon(im, x, y, tonos[0], 1.7, ruido=0)
        return im
    save(piedra([(168, 114, 70), (146, 96, 60), (188, 138, 88)], (6.2, 5.2), ((5, 5), (6, 5))), "item/siderite")
    save(piedra([(58, 62, 74), (44, 47, 57), (74, 80, 94)], (6.3, 5.6), ((5, 5), (6, 4), (9, 7), (10, 7))), "item/anthracite")
    im = lienzo()
    for cx, cy, t in ((2, 6, 7), (7, 2, 6), (8, 8, 6)):
        for y in range(t):
            for x in range(t): pon(im, cx + x, cy + y, (222, 184, 84), 1.2 if y == 0 or x == 0 else .56 if x == t - 1 or y == t - 1 else .98 if y % 2 else .86, ruido=.02)
        pon(im, cx + 1, cy + 1, (255, 246, 196), ruido=0)
    save(im, "item/pyrite")
    # Media bocha abierta, con la silueta de un animal chico.
    im = piedra([(150, 100, 62), (134, 88, 56)], (7.2, 6.2), ())
    for y in range(16):
        for x in range(16):
            if math.hypot((x - 7.5) / 5.5, (y - 8) / 4.5) < 1: pon(im, x, y, (204, 166, 118), 1.05 - .01 * (x + y))
    for q in range(20):
        t = q / 19; x, y = 3.8 + 7.4 * t, 8.2 + 1.6 * math.sin(t * 4.6)
        pon(im, x, y, (64, 38, 30)); t < .45 and pon(im, x, y + 1, (84, 52, 38))
    for x, y in ((4, 7), (5, 10), (7, 11), (8, 6), (9, 5), (10, 9)): pon(im, x, y, (84, 52, 38))
    save(im, "item/perfect_fossil")
    im = lienzo()
    for y in range(2, 15):
        for x in range(5, 11):
            if y < 4: pon(im, x, y, (120, 84, 56)); continue
            pon(im, x, y, (214, 232, 236) if x in (5, 10) or y == 14 else (188, 136, 74) if y > 6 else (228, 238, 240), 1, 255 if x in (5, 10) or y in (14, 6) or y > 6 else 150)
    for y in range(7, 14): pon(im, 7 + (y % 4 in (1, 2)), y, (252, 226, 150)); pon(im, 8 - (y % 4 in (1, 2)), y, (110, 66, 40))
    save(im, "item/ancient_dna")
    im = lienzo()
    for q in range(6): pon(im, 3 + q, 12 - q, (122, 84, 48), 1.15); pon(im, 4 + q, 12 - q, (122, 84, 48), .8); pon(im, 3 + q, 13 - q, (122, 84, 48), .65)
    for q in range(5): pon(im, 8 + q, 7 - q, (226, 134, 92), 1.2, ruido=.02); pon(im, 9 + q, 7 - q, (206, 112, 76), ruido=.02); pon(im, 9 + q, 8 - q, (156, 78, 56), ruido=.02)
    pon(im, 13, 2, (248, 190, 150)); pon(im, 2, 13, (90, 60, 36)); pon(im, 3, 14, (70, 46, 30)); pon(im, 2, 14, (80, 54, 34))
    save(im, "item/chisel")
    for n in ("siderite", "pyrite", "anthracite", "perfect_fossil", "ancient_dna"): plano(n, f"item/{n}")
    js(ASSETS / "models/item/chisel.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": m("item/chisel")}})
    # Las que tienen cuerpo se muestran dibujadas, que en miniatura el modelo no se entiende.
    im = lienzo()
    for x, l in ((3, 7), (6, 13), (9, 10), (12, 6)):
        for y in range(1, 1 + l): w = 1 if y > l * .6 else 2; [pon(im, x + s, y, (212, 190, 152), 1.12 if s == 0 else .74) for s in range(w)]
    for x in range(2, 15): pon(im, x, 0, (176, 150, 114)); pon(im, x, 1, (212, 190, 152))
    save(im, "item/stalactite"); plano("stalactite", "item/stalactite")
    im = lienzo()
    for x, y, t in ((3, 9, 4), (8, 10, 4), (6, 5, 4), (11, 6, 3), (2, 5, 3)):
        for a in range(t):
            for b in range(t):
                if t < 4 or (a, b) not in ((0, 0), (0, 3), (3, 0), (3, 3)): pon(im, x + a, y + b, (240, 232, 214), 1.06 - .13 * (a + b), ruido=.01)
    save(im, "item/cave_pearls"); plano("cave_pearls", "item/cave_pearls")
    js(ASSETS / "models/item/cave_column.json", {"parent": "minecraft:block/block", "textures": {"t": m("block/flowstone"), "particle": m("block/flowstone")},
        "elements": [cubo_([4, 3, 4], [12, 13, 12]), cubo_([2, 13, 2], [14, 16, 14]), cubo_([2, 0, 2], [14, 3, 14])]})

    # ---------------- Botín: con cincel, entero. La vivianita se acuerda del tono que tenía.
    con = lambda etiqueta: {"condition": "minecraft:match_tool", "predicate": {"items": f"#{MOD}:{etiqueta}"}}
    seda = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    item = lambda n, *f, **k: {"type": "minecraft:item", "name": n if ":" in n else m(n), **({"functions": list(f)} if f else {}), **k}
    alguno = lambda *e: {"type": "minecraft:alternatives", "children": list(e)}
    botin = lambda n, *pozos: js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": c} for e, c in pozos]})
    cuantos = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}
    fortuna = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}
    for n in FORMACIONES:
        if n == "vivianite":      # molida se usó de pigmento
            botin(n, (alguno(item(n, {"function": "minecraft:copy_state", "block": m(n), "properties": ["tone"]}, conditions=[con("chisels")]), item("minecraft:blue_dye")), []))
        else: botin(n, (item(n), [con("chisels")]))
    botin("siderite_nodule", (alguno(item("siderite_nodule", conditions=[seda]), item("siderite", fortuna)), []),
          (item("perfect_fossil"), [{"condition": "minecraft:inverted", "term": seda}, {"condition": "minecraft:random_chance", "chance": .06}]))
    botin("pyrite_ore", (alguno(item("pyrite_ore", conditions=[seda]), item("pyrite", cuantos(1, 3), fortuna)), []))
    botin("anthracite_ore", (alguno(item("anthracite_ore", conditions=[seda]), item("anthracite", fortuna)), []))
    botin("iridescent_anthracite", (alguno(item("iridescent_anthracite", conditions=[con("chisels")]), item("iridescent_anthracite", conditions=[seda]), item("anthracite", fortuna)), []))
    js(DATA / "loot_table/blocks/clinker.json", {"type": "minecraft:block", "pools": [g.entrega(m("clinker"), g.sobrevive)]})

    # ---------------- Recetas
    for forma, ticks in (("smelting", 200), ("blasting", 100)):
        js(DATA / f"recipe/iron_from_siderite_{forma}.json", {"type": f"minecraft:{forma}", "category": "misc", "cookingtime": ticks, "experience": .7,
            "ingredient": [{"item": m("siderite")}, {"item": m("siderite_nodule")}], "result": {"id": "minecraft:iron_ingot"}})
    js(DATA / "recipe/chisel.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["C", "S"], "key": {"C": {"item": "minecraft:copper_ingot"}, "S": {"item": "minecraft:stick"}}, "result": {"id": m("chisel"), "count": 1}})
    js(DATA / "recipe/flint_and_steel_from_pyrite.json", {"type": "minecraft:crafting_shapeless", "category": "equipment", "ingredients": [{"item": m("pyrite")}, {"item": "minecraft:flint"}], "result": {"id": "minecraft:flint_and_steel", "count": 1}})

    # ---------------- Etiquetas
    def sumar(ruta, nuevos):
        p = RES / ruta; t = json.loads(p.read_text()) if p.exists() else {"values": []}
        t["values"] += [n for n in ((x if ":" in x else m(x)) for x in nuevos) if n not in t["values"]]; js(p, t)
    js(DATA / "tags/item/chisels.json", {"values": [m("chisel")]})
    # Cuando exista el pico de quitina, se cambia acá.
    js(DATA / "tags/item/mines_anthracite.json", {"values": ["minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe"]})
    js(DATA / "tags/block/formations.json", {"values": [m(n) for n in FORMACIONES + ("iridescent_anthracite",)]})
    sumar("data/minecraft/tags/block/mineable/pickaxe.json", MACIZOS + ("cave_column", "stalactite", "stone_curtain"))
    js(RES / "data/minecraft/tags/block/needs_stone_tool.json", {"values": [m("siderite_nodule")]})
    sumar("data/minecraft/tags/item/enchantable/durability.json", ["chisel"])
    sumar("data/minecraft/tags/item/enchantable/mining.json", ["chisel"])
    p = RES / "data/neoforge/data_maps/item/furnace_fuels.json"; t = json.loads(p.read_text())
    t["values"][m("anthracite")] = {"burn_time": 6400}; js(p, t)
