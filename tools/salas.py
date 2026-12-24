"""Lo propio de cada sala: forja, mesa de genes, equipo de la forja y adornos. Lo llama generar_recursos.py."""
import math, random
from types import SimpleNamespace
from PIL import Image, ImageDraw


def generar(prestado):
    g = SimpleNamespace(**prestado)
    js, save, MOD, ASSETS, DATA, ruido = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.ruido
    m = lambda n: f"{MOD}:{n}"
    r = random.Random(600)
    def por(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3])
    def mez(a, b, k): return tuple(p + (q - p) * max(0, min(1, k)) for p, q in zip(a, b))
    def pintar(f, w=16, h=16):
        img = Image.new("RGBA", (w, h))
        for y in range(h):
            for x in range(w):
                c = f(x, y); img.putpixel((x, y), tuple(int(max(0, min(255, v))) for v in (c if len(c) == 4 else (*c, 255))))
        return img
    CARAS = ("up", "down", "north", "south", "east", "west")
    def cubo(a, b, t, caras=CARAS, **k):
        return {"from": a, "to": b, **k, "faces": {c: {"texture": t, "uv": ([a[0], a[2], b[0], b[2]] if c in ("up", "down") else [a[0], 16 - b[1], b[0], 16 - a[1]] if c in ("north", "south") else [a[2], 16 - b[1], b[2], 16 - a[1]])} for c in caras}}
    cobre, basalto = m("block/rift_cell_copper"), "minecraft:block/polished_basalt_side"
    giro = {"north": 0, "east": 90, "south": 180, "west": 270}

    # ---------- forja y mesa de genes ----------
    v = ruido(600, 4)
    save(pintar(lambda x, y: (255, 238, 160) if v(x, y) > .62 else (255, 176, 60) if v(x, y) > .42 else (226, 96, 24) if v(x, y) > .25 else (120, 40, 20)), "block/forge_glow")
    js(ASSETS / "models/block/rift_forge.json", {"parent": "minecraft:block/block", "textures": {"b": basalto, "c": cobre, "l": m("block/forge_glow"), "a": m("block/nacre_lamp"), "particle": basalto}, "elements": [
        cubo([0, 0, 0], [16, 3, 16], "#b"), cubo([2, 3, 2], [14, 8, 14], "#b"), cubo([0, 8, 0], [16, 11, 16], "#c"),
        cubo([0, 11, 0], [16, 14, 2], "#c"), cubo([0, 11, 14], [16, 14, 16], "#c"), cubo([0, 11, 2], [2, 14, 14], "#c"), cubo([14, 11, 2], [16, 14, 14], "#c"),
        cubo([2, 11, 2], [14, 12, 14], "#l", ("up",), shade=False), cubo([5, 3.5, 1.8], [11, 7.5, 2], "#l", ("north",), shade=False),
        cubo([6.5, 12, 6.5], [9.5, 15, 9.5], "#a", ("up", "north", "south", "east", "west"), shade=False)]})
    js(ASSETS / "models/block/gene_table.json", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"b": m("block/nacre"), "c": cobre, "g": m("block/rift_cell_glass"), "l": m("block/jar_liquid"), "r": m("block/gene_strand"), "particle": m("block/nacre")}, "elements": [
        cubo([1, 0, 1], [15, 2, 15], "#c"), cubo([3, 2, 3], [13, 7, 13], "#b"), cubo([0, 7, 0], [16, 9, 16], "#c"),
        cubo([5, 9, 5], [11, 15, 11], "#l", ("up", "north", "south", "east", "west"), shade=False), cubo([4.5, 9, 4.5], [11.5, 16, 11.5], "#g", ("up", "north", "south", "east", "west")),
        cubo([1, 9, 1], [4, 12, 4], "#b"), cubo([12, 9, 12], [15, 13, 15], "#c"),
        {"from": [4.4, 9, 4.3], "to": [11.6, 16, 4.3], "shade": False, "faces": {"north": {"texture": "#r", "uv": [0, 0, 16, 16]}, "south": {"texture": "#r", "uv": [0, 0, 16, 16]}}},
        {"from": [4.4, 9, 11.7], "to": [11.6, 16, 11.7], "shade": False, "faces": {"north": {"texture": "#r", "uv": [0, 0, 16, 16]}, "south": {"texture": "#r", "uv": [0, 0, 16, 16]}}}]})
    def hebra(x, y):
        a, b = 7.5 + 5 * math.sin(y * math.tau / 11), 7.5 - 5 * math.sin(y * math.tau / 11)
        if abs(x - a) < .9: return (255, 196, 84, 255)
        if abs(x - b) < .9: return (120, 226, 214, 255)
        if y % 3 == 1 and min(a, b) < x < max(a, b): return (236, 236, 220, 220)
        return (0, 0, 0, 0)
    save(pintar(hebra), "block/gene_strand")
    save(pintar(lambda x, y: (*mez((186, 232, 206), (92, 170, 150), y / 15), 150)), "block/jar_liquid")
    for n in ("rift_forge", "gene_table"):
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={d}": {"model": m(f"block/{n}"), "y": a} for d, a in giro.items()}})
        js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")})
        js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [g.entrega(m(n), g.sobrevive)]})

    # ---------- paredes con fósiles y herramientas ----------
    nacar = Image.open(ASSETS / "textures/block/nacre.png").convert("RGBA")
    def sobre(dib, nombre):
        img = nacar.copy(); marco = ImageDraw.Draw(img)
        marco.rectangle([0, 0, 15, 15], outline=(150, 92, 58, 255))
        for (x, y), c in dib.items():
            if 0 < x < 15 and 0 < y < 15: img.putpixel((x, y), (*c, 255))
        save(img, f"block/{nombre}")
    espiral = {}
    for i in range(420):
        a = i * .045; rad = .55 + .335 * a
        if rad > 6.2: break
        x, y = 7.5 + rad * math.cos(a), 7.5 + rad * math.sin(a)
        espiral[(int(round(x)), int(round(y)))] = (150, 100, 62) if int(a * 3.2) % 2 else (112, 70, 44)
    trilo = {}
    for y in range(2, 14):
        w = (3 if y < 3 else 5 if y < 6 else 4.4 - (y - 6) * .42)
        for x in range(16):
            if abs(x - 7.5) <= w: trilo[(x, y)] = (96, 72, 54) if (y > 5 and y % 2) or abs(abs(x - 7.5) - w) < .8 else (150, 118, 88) if abs(x - 7.5) < 1.2 else (128, 98, 72)
    hoja = {}
    for y in range(2, 14):
        hoja[(7, y)] = (88, 74, 52)
        if y % 2 == 0:
            for k in range(1, max(1, int((y - 1) * .5)) + 1): hoja[(7 - k, y + k // 2)] = hoja[(7 + k, y + k // 2)] = (112, 98, 66)
    for i, d in enumerate((espiral, trilo, hoja)):
        sobre(d, f"fossil_wall_{i}")
    pico = {}
    for i in range(9): pico[(4 + i, 12 - i)] = (122, 82, 48)
    for x, y in ((6, 2), (7, 2), (8, 2), (9, 2), (10, 3), (11, 3), (12, 4), (12, 5), (13, 6), (13, 7), (13, 8), (13, 9), (7, 3), (12, 6)): pico[(x, y)] = (198, 122, 78)
    lanza = {}
    for i in range(11): lanza[(3 + i, 13 - i)] = (104, 72, 46)
    for x, y in ((12, 2), (13, 2), (13, 3), (11, 3), (12, 3), (12, 4), (13, 1), (14, 1)): lanza[(x, y)] = (176, 84, 50)
    cadena = {}
    for y in range(1, 12): cadena[(7 + (y % 2), y)] = (88, 90, 100)
    for x, y in ((5, 11), (5, 12), (6, 13), (7, 13), (8, 13), (9, 13), (10, 12), (10, 11), (10, 10)): cadena[(x, y)] = (196, 200, 210)
    for i, d in enumerate((pico, lanza, cadena)):
        sobre(d, f"tool_wall_{i}")
    for n in ("fossil_wall", "tool_wall"):
        for i in range(3): js(ASSETS / f"models/block/{n}_{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}_{i}")}})
        js(ASSETS / f"blockstates/{n}.json", {"variants": {"": [{"model": m(f"block/{n}_{i}")} for i in range(3)]}})

    # ---------- adornos ----------
    embrion = {0: (214, 160, 120), 1: (190, 196, 130), 2: (170, 130, 160)}
    for i, c in embrion.items():
        def cria(x, y):
            d = math.hypot((x - 7.5) / 4.6, (y - 8.5) / 5.6); a = math.atan2(y - 8.5, x - 7.5)
            if .55 < d < 1 and not (-.5 < a < .7): return (*por(c, .8 + .3 * (1 - d) + (.12 if int(a * 5) % 2 else 0)), 255)
            if math.hypot(x - 9.5, y - 5) < 2.4: return (34, 28, 30, 255) if (x, y) == (10, 5) else (*por(c, 1.12), 255)
            return (0, 0, 0, 0)
        save(pintar(cria), f"block/embryo_{i}")
        js(ASSETS / f"models/block/specimen_jar_{i}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"c": cobre, "l": m("block/jar_liquid"), "g": m("block/rift_cell_glass"), "e": m(f"block/embryo_{i}"), "particle": cobre}, "elements": [
            cubo([3, 0, 3], [13, 2, 13], "#c"), cubo([3, 14, 3], [13, 16, 13], "#c"),
            {"from": [3.5, 2.5, 8], "to": [12.5, 13.5, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45}, "faces": {f: {"texture": "#e", "uv": [0, 0, 16, 16]} for f in ("north", "south")}},
            {"from": [3.5, 2.5, 8], "to": [12.5, 13.5, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": -45}, "faces": {f: {"texture": "#e", "uv": [0, 0, 16, 16]} for f in ("north", "south")}},
            cubo([4, 2, 4], [12, 14, 12], "#l", ("north", "south", "east", "west"), shade=False)]})
    js(ASSETS / "blockstates/specimen_jar.json", {"variants": {"": [{"model": m(f"block/specimen_jar_{i}"), "y": a} for i in range(3) for a in (0, 90)]}})
    js(ASSETS / "models/item/specimen_jar.json", {"parent": m("block/specimen_jar_0")})
    for i, planta in enumerate(("minecraft:block/fern", m("block/clubmoss"), "minecraft:block/azalea_plant")):
        if planta.startswith(MOD) and not (ASSETS / "textures" / f"{planta.split(':')[1]}.png").exists(): planta = "minecraft:block/fern"
        js(ASSETS / f"models/block/planter_{i}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"c": cobre, "d": "minecraft:block/podzol_top", "p": planta, "particle": cobre}, "elements": [
            cubo([4, 0, 4], [12, 1, 12], "#c"), cubo([3, 1, 3], [13, 8, 13], "#c", ("down", "north", "south", "east", "west")), cubo([3, 7, 3], [13, 8.01, 13], "#c", ("up",)), cubo([4, 7, 4], [12, 8.2, 12], "#d", ("up",)),
            *[{"from": [1.5, 8, 8], "to": [14.5, 21, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": a}, "faces": {f: {"texture": "#p", "uv": [0, 0, 16, 16], **({"tintindex": 0} if planta.endswith("fern") else {})} for f in ("north", "south")}} for a in (45, -45)]]})
    js(ASSETS / "blockstates/planter.json", {"variants": {"": [{"model": m(f"block/planter_{i}")} for i in range(3)]}})
    js(ASSETS / "models/item/planter.json", {"parent": m("block/planter_1")})
    js(ASSETS / "models/block/amber_lantern.json", {"parent": "minecraft:block/block", "textures": {"c": cobre, "a": m("block/nacre_lamp"), "particle": cobre}, "elements": [
        cubo([5, 3, 5], [11, 11, 11], "#a", shade=False), cubo([4, 2, 4], [12, 3, 12], "#c"), cubo([4, 11, 4], [12, 12.5, 12], "#c"), cubo([6, 12.5, 6], [10, 14, 10], "#c"), cubo([7.2, 14, 7.2], [8.8, 16, 8.8], "#c"),
        *[cubo([x, 3, z], [x + 1, 11, z + 1], "#c") for x in (4.2, 10.8) for z in (4.2, 10.8)]]})
    def paja(x, y):
        k = r.random()
        if k < .16: return (0, 0, 0, 0)
        return (*por((214, 182, 92), r.uniform(.72, 1.1) * (1.1 if (x + 2 * y) % 5 == 0 else 1)), 255)
    save(pintar(paja), "block/straw")
    js(ASSETS / "models/block/straw.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": m("block/straw"), "particle": m("block/straw")}, "elements": [
        {"from": [0, .4, 0], "to": [16, .4, 16], "faces": {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}}}, {"from": [2, .9, 1], "to": [14, .9, 15], "faces": {"up": {"texture": "#t", "uv": [3, 0, 15, 14], "rotation": 90}}}]})
    js(ASSETS / "models/block/copper_pipe.json", {"parent": "minecraft:block/block", "textures": {"c": cobre, "particle": cobre}, "elements": [cubo([5, 0, 5], [11, 16, 11], "#c"), cubo([4, 6, 4], [12, 10, 12], "#c")]})
    for n in ("amber_lantern", "copper_pipe", "straw"): js(ASSETS / f"blockstates/{n}.json", {"variants": {"": [{"model": m(f"block/{n}"), "y": a} for a in ((0, 90, 180, 270) if n == "straw" else (0,))]}})
    for n in ("amber_lantern", "copper_pipe"): js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")})
    js(ASSETS / "models/item/straw.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("block/straw")}})
    for n in ("specimen_jar", "planter", "amber_lantern", "straw", "copper_pipe"): js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [g.entrega(m(n), g.sobrevive)]})
    C = "minecraft:copper_ingot"
    g.receta("specimen_jar", ["CCC", "GEG", "CCC"], {"C": C, "G": "minecraft:glass", "E": "minecraft:egg"})
    g.receta("planter", ["CFC", " C "], {"C": C, "F": "minecraft:fern"})
    g.receta("amber_lantern", ["C", "A", "C"], {"C": C, "A": m("amber")})
    g.receta("straw", ["FF"], {"F": m("dry_fern")})
    g.receta("copper_pipe", ["C", "C", "C"], {"C": C})

    # ---------- íconos ----------
    CASCO = ["", "", "", "...######...", "..########..", ".##########.", ".##########.", ".###....###.", ".##......##.", ".##......##.", "..#......#.."]
    PECHO = ["", "", ".##......##.", "####....####", "############", "############", "#.########.#", "..########..", "..########..", "..########..", "..########..", "...######..."]
    PIERNAS = ["", "", "..########..", "..########..", "..########..", "..###..###..", "..###..###..", "..##....##..", "..##....##..", "..##....##..", "..##....##..", "..##....##.."]
    BOTAS = ["", "", "", "", "", "..##....##..", "..##....##..", "..###..###..", ".####..####.", ".####..####.", ".####..####."]
    TELAS = {"chitin": ((214, 142, 86), (150, 82, 46), (78, 40, 28)), "volcanic": ((236, 226, 200), (150, 142, 136), (54, 48, 50))}
    for t, (claro, medio, oscuro) in TELAS.items():
        for n, mapa in (("helmet", CASCO), ("chestplate", PECHO), ("leggings", PIERNAS), ("boots", BOTAS)):
            img = Image.new("RGBA", (16, 16)); hay = lambda x, y: 0 <= y < len(mapa) and 0 <= x < len(mapa[y]) and mapa[y][x] == "#"
            for y in range(16):
                for x in range(12):
                    if not hay(x, y): continue
                    borde = not (hay(x - 1, y) and hay(x + 1, y) and hay(x, y - 1) and hay(x, y + 1))
                    c = oscuro if borde else claro if (y % 3 == 0 if t == "chitin" else (x + y) % 5 == 0) else medio
                    if t == "volcanic" and not borde and (x * 3 + y * 5) % 11 == 0: c = (240, 124, 40)
                    img.putpixel((x + 2, y + 2), (*por(c, r.uniform(.95, 1.05)), 255))
            save(img, f"item/{t}_{n}")
            js(ASSETS / f"models/item/{t}_{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"item/{t}_{n}")}})
        def tela(x, y):
            if t == "chitin": return por(mez(claro, oscuro, (y % 4) / 3.2), r.uniform(.94, 1.06) * (1.15 if x % 8 in (3, 4) and y % 4 == 0 else 1))
            c = claro if (x % 8 in (1, 2, 5, 6) and y % 5 < 3) else medio if y % 5 < 4 else oscuro
            return por((240, 124, 40) if (x * 7 + y * 3) % 41 == 0 else c, r.uniform(.94, 1.06))
        def capa(zonas):
            img = Image.new("RGBA", (64, 32))
            for x0, y0, x1, y1 in zonas:
                for y in range(y0, y1):
                    for x in range(x0, x1): img.putpixel((x, y), (*tela(x, y), 255))
            return img
        uno = capa([(0, 8, 32, 14), (8, 0, 16, 8), (16, 20, 40, 32), (20, 16, 28, 20), (40, 20, 56, 27), (44, 16, 48, 20), (0, 26, 16, 32), (8, 16, 12, 20)])
        for y in range(11, 14):
            for x in range(10, 14): uno.putpixel((x, y), (0, 0, 0, 0))
        if t == "chitin":
            for x in (9, 14):
                for y in range(8, 10): uno.putpixel((x, y), (30, 18, 16, 255))
        save(uno, f"models/armor/{t}_layer_1")
        save(capa([(0, 20, 16, 30), (4, 16, 8, 20), (16, 27, 40, 32)]), f"models/armor/{t}_layer_2")
    def dibujo(nombre, puntos, mano):
        img = Image.new("RGBA", (16, 16))
        for (x, y), c in puntos.items():
            if 0 <= x < 16 and 0 <= y < 16: img.putpixel((x, y), (*por(c, r.uniform(.96, 1.04)), 255))
        save(img, f"item/{nombre}"); js(ASSETS / f"models/item/{nombre}.json", {"parent": f"minecraft:item/{mano}", "textures": {"layer0": m(f"item/{nombre}")}})
    d = {}
    for i in range(12): d[(1 + i, 14 - i)] = (120, 84, 54); d[(2 + i, 14 - i)] = (84, 56, 38)
    for x, y in ((11, 3), (12, 2), (13, 1), (14, 0), (15, 0), (14, 1), (13, 2), (12, 3), (13, 3), (12, 4), (14, 2), (15, 1), (11, 2), (12, 1)): d[(x, y)] = (214, 142, 86) if x + y < 15 else (150, 82, 46)
    dibujo("chitin_spear", d, "handheld")
    d = {}
    for i in range(12): d[(2 + i, 14 - i)] = (226, 214, 184); d[(3 + i, 14 - i)] = (170, 152, 116)
    for y in range(1, 9):
        for x in range(5, 13):
            if math.hypot(x - 11.5, y - 6.5) > 3.1 and math.hypot(x - 10, y - 5) < 5.2 and x + y < 15: d[(x, y)] = (240, 124, 40) if math.hypot(x - 10, y - 5) > 4.2 else (58, 44, 78) if (x + y) % 3 else (92, 70, 120)
    dibujo("volcanic_axe", d, "handheld")
    d = {}
    for i in range(7): d[(2 + i, 13 - i)] = (104, 108, 118) if i % 2 else (150, 154, 166)
    for x, y in ((9, 6), (10, 5), (11, 4), (8, 4), (8, 3), (9, 2), (12, 7), (13, 7), (14, 6), (11, 2), (13, 4), (14, 3), (12, 2), (14, 2), (13, 2)): d[(x, y)] = (198, 122, 78)
    for x, y in ((1, 14), (2, 14), (1, 13), (1, 12), (3, 14), (0, 13)): d[(x, y)] = (120, 84, 54)
    dibujo("hook", d, "handheld")
    d = {}
    for cx, cy in ((3, 4), (12, 3), (8, 12)):
        for y in range(16):
            for x in range(16):
                q = math.hypot(x - cx, y - cy)
                if q < 2.6: d[(x, y)] = (158, 152, 144) if q < 1.3 else (104, 98, 94)
        for k in range(20):
            t_ = k / 20; x, y = cx + (8 - cx) * t_, cy + (6.5 - cy) * t_
            if math.hypot(x - cx, y - cy) > 2.2: d[(int(round(x)), int(round(y)))] = (140, 98, 60)
    dibujo("bolas", d, "generated")

    # ---------- etiquetas del juego ----------
    base = DATA.parent / "minecraft/tags"
    js(base / "item/swords.json", {"values": [m("chitin_spear")]}); js(base / "item/axes.json", {"values": [m("volcanic_axe")]})
    for pieza, etiqueta in (("helmet", "head"), ("chestplate", "chest"), ("leggings", "leg"), ("boots", "foot")):
        js(base / f"item/{etiqueta}_armor.json", {"values": [m(f"{t}_{pieza}") for t in TELAS]})
    js(base / "item/enchantable/durability.json", {"values": [m("hook")]})
