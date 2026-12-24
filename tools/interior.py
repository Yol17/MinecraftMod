"""La máquina por dentro: bloques de nácar, consolas, hornos y cofres mejorados, y el mundo donde están los interiores.
Lo llama generar_recursos.py, que presta sus funciones."""
import math, random
from types import SimpleNamespace
from PIL import Image

T = 16


def generar(prestado):
    g = SimpleNamespace(**prestado)
    js, save, MOD, ASSETS, DATA, ruido = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.ruido

    def pintar(f, alto=T):
        img = Image.new("RGBA", (T, alto))
        for y in range(alto):
            for x in range(T):
                c = f(x, y)
                img.putpixel((x, y), tuple(max(0, min(255, int(v))) for v in (c if len(c) == 4 else (*c, 255))))
        return img

    def mezcla(a, b, k): return tuple(p + (q - p) * k for p, q in zip(a, b))
    def por(c, k): return tuple(v * k for v in c[:3])

    # ---------- nácar ----------
    r = random.Random(410)
    n1, n2 = ruido(410, 8), ruido(411, 8)
    def nacre(x, y):
        c = (240, 230, 218)
        c = mezcla(c, (238, 206, 214), .55 * max(0, n1(x, y) - .35) * 2)
        c = mezcla(c, (204, 226, 222), .55 * max(0, n2(x, y) - .4) * 2)
        onda = math.sin((y + 1.4 * math.sin(x * math.tau / 16)) * math.tau / 8)
        return por(c, .975 + .025 * onda + r.uniform(-.008, .008))
    save(pintar(nacre), "block/nacre")
    n3 = ruido(412, 4)
    def costilla(x, y):
        c = mezcla((150, 92, 58), (196, 132, 84), n3(x, y))
        return por(c, (1.12 if x % 8 in (2, 3) else .8 if x % 8 in (6, 7) else 1) * r.uniform(.97, 1.03))
    save(pintar(costilla), "block/nacre_rib")
    # Piso: escamas de madera oscura pulida con filete de cobre.
    n4 = ruido(413, 8)
    def piso(x, y):
        fila = y // 8
        u = (x + 8 * fila) % 16 - 7.5
        borde = math.hypot(u, (y % 8) - 0.5)
        if 7.0 < borde <= 8.0: return por((138, 94, 70), r.uniform(.96, 1.03))
        return por(mezcla((92, 68, 58), (116, 88, 74), n4(x, y)), (1.05 if borde < 7 else .9) * r.uniform(.98, 1.02))
    save(pintar(piso), "block/nacre_floor")
    def lampara(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if x in (0, 15) or y in (0, 15): return por((176, 112, 66), r.uniform(.94, 1.04))
        return mezcla((255, 240, 186), (240, 158, 52), min(1, d / 9.5))
    save(pintar(lampara), "block/nacre_lamp")
    brasa = ruido(414, 4)
    def tibio(x, y):
        q = abs(brasa(x, y) - .5)
        return (255, 176, 64) if q < .035 else (226, 98, 30) if q < .08 else por((62, 56, 60), r.uniform(.9, 1.1))
    save(pintar(tibio), "block/warm_floor")
    def vidrio(x, y):
        return (255, 236, 228, 16 if (x + y) % 16 > 2 else 34)
    save(pintar(vidrio), "block/nacre_glass")
    # Puerta: un velo que ondula.
    cuadros = 16
    def velo(x, y):
        c, y = y // T, y % T
        f = c * math.tau / cuadros
        a = math.sin((x * .8 + 2 * math.sin(y * math.tau / 16 + f)) * math.tau / 16 + f)
        b = math.sin(y * math.tau / 8 - f + 1.3 * math.sin(x * math.tau / 16))
        base = mezcla(mezcla((255, 238, 222), (236, 186, 214), .5 + .5 * a), (176, 218, 226), max(0, b) * .6)
        return (*base, 205 + 30 * a)
    save(pintar(velo, T * cuadros), "block/shell_door")
    (ASSETS / "textures/block/shell_door.png.mcmeta").write_text('{"animation": {"frametime": 3, "interpolate": true}}\n')
    for b in ("nacre", "nacre_rib", "nacre_floor", "nacre_lamp", "warm_floor"):
        js(ASSETS / f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{b}"}})
    js(ASSETS / "models/block/nacre_glass.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent", "textures": {"all": f"{MOD}:block/nacre_glass"}})
    js(ASSETS / "models/block/shell_door.json", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"t": f"{MOD}:block/shell_door", "particle": f"{MOD}:block/nacre"},
        "elements": [{"from": [7, 0, 0], "to": [9, 16, 16], "shade": False, "faces": {c: {"texture": "#t", "uv": [0, 0, 16, 16]} for c in ("east", "west")}}]})
    for b in ("nacre", "nacre_rib", "nacre_floor", "nacre_lamp", "warm_floor", "nacre_glass", "shell_door", "room_console"):
        js(ASSETS / f"blockstates/{b}.json", {"variants": {"": {"model": f"{MOD}:block/{b}"}}})
    # Consola: panel de cobre remachado con una ventanita de ámbar y tres teclas.
    def consola(x, y):
        if x in (0, 15) or y in (0, 15): return por((120, 72, 46), r.uniform(.95, 1.05))
        if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)): return (246, 190, 140)
        if 4 <= x <= 11 and 3 <= y <= 8:
            if x in (4, 11) or y in (3, 8): return (84, 50, 34)
            return mezcla((255, 214, 110), (222, 126, 30), (y - 4) / 4 + .12 * ((x + y) % 2))
        if y in (11, 12) and x in (4, 5, 7, 8, 10, 11): return ((126, 202, 176), (240, 226, 196), (222, 108, 84))[(x - 4) // 3] if y == 11 else (90, 58, 42)
        return por((198, 122, 78), (1.06 if y < 3 else .95 if y > 12 else 1) * r.uniform(.97, 1.03))
    save(pintar(consola), "block/room_console")
    js(ASSETS / "models/block/room_console.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/room_console"}})

    # ---------- hornos ----------
    giro = {"north": 0, "east": 90, "south": 180, "west": 270}
    def ladrillos(claro, oscuro, junta, semilla):
        rr, v = random.Random(semilla), ruido(semilla, 4)
        def f(x, y):
            fila = y // 4
            if y % 4 == 3 or (x + 4 * (fila % 2)) % 8 == 7: return por(junta, rr.uniform(.93, 1.05))
            return por(mezcla(oscuro, claro, v(x, y)), (1.08 if y % 4 == 0 else 1) * rr.uniform(.95, 1.05))
        return f
    def boca(base, fuego, marco):
        def f(x, y):
            dentro = 3 <= x <= 12 and 7 <= y <= 14 and math.hypot(x - 7.5, (y - 12) * 1.0) < 6.2
            if dentro:
                if not fuego: return por((26, 20, 18), r.uniform(.8, 1.2))
                k = (y - 6) / 8 + .28 * math.sin(x * 1.9)
                return (255, 222, 110) if k > .85 else (250, 150, 40) if k > .5 else (196, 72, 22) if k > .22 else (60, 28, 20)
            if 2 <= x <= 13 and 6 <= y <= 14 and math.hypot(x - 7.5, y - 12) < 7.4: return por(marco, r.uniform(.94, 1.06))
            return base(x, y)
        return f
    turba = ladrillos((92, 68, 46), (58, 42, 30), (128, 122, 114), 420)
    ceniza = ladrillos((178, 172, 164), (136, 130, 126), (226, 216, 206), 421)
    basalto = ladrillos((84, 82, 90), (56, 54, 62), (38, 36, 42), 422)
    for n, base, marco in (("peat_furnace", turba, (122, 118, 112)), ("volcanic_furnace", ceniza, (232, 222, 212))):
        save(pintar(base), f"block/{n}_side")
        save(pintar(lambda x, y: por(base(x, y), .9) if 2 < x < 13 and 2 < y < 13 else por(marco, r.uniform(.95, 1.03))), f"block/{n}_top")
        save(pintar(boca(base, False, marco)), f"block/{n}_front"); save(pintar(boca(base, True, marco)), f"block/{n}_front_on")
        for s in ("", "_on"):
            js(ASSETS / f"models/block/{n}{s}.json", {"parent": "minecraft:block/orientable", "textures": {"top": f"{MOD}:block/{n}_top", "front": f"{MOD}:block/{n}_front{s}", "side": f"{MOD}:block/{n}_side"}})
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={d},lit={l}": {"model": f"{MOD}:block/{n}{'_on' if l == 'true' else ''}", "y": a} for d, a in giro.items() for l in ("false", "true")}})
        js(ASSETS / f"models/item/{n}.json", {"parent": f"{MOD}:block/{n}{'_on' if n[0] == 'v' else ''}"})
    n = "hot_stone_oven"
    cantos = [(4, 4, 2.6, (206, 108, 58)), (11, 4, 2.9, (232, 134, 60)), (4, 11, 2.9, (240, 156, 72)), (11, 11, 2.6, (196, 92, 50)), (7.5, 7.5, 2.4, (252, 190, 96))]
    def arriba(x, y):
        for cx, cy, rad, c in cantos:
            d = math.hypot(x - cx, y - cy)
            if d < rad: return por(c, 1.12 - .35 * d / rad)
        return por(basalto(x, y), 1.0) if x in (0, 15) or y in (0, 15) else (70, 26, 16)
    def frente(x, y):
        for f_ in range(2):
            for c_ in range(3):
                x0, y0 = 1 + c_ * 5, 2 + f_ * 7
                if x0 <= x < x0 + 4 and y0 <= y < y0 + 5:
                    return por((186, 160, 132), .8) if y == y0 else (255, 196, 84) if y == y0 + 4 else (214, 90, 30) if y == y0 + 3 else (52, 24, 20)
        return basalto(x, y)
    save(pintar(basalto), f"block/{n}_side"); save(pintar(arriba), f"block/{n}_top"); save(pintar(frente), f"block/{n}_front")

    # ---------- cofres ----------
    rc = random.Random(430)
    def quitina(x, y):
        k = y % 5
        c = mezcla((74, 36, 26), (150, 82, 46), {0: .95, 1: .7, 2: .45, 3: .25, 4: 0}[k])
        return por(c, (1.2 if k == 0 and 3 < x < 8 else .82 if x in (0, 15) else 1) * rc.uniform(.96, 1.04))
    def hueso(x, y):
        k = x % 4
        return por(mezcla((226, 214, 184), (170, 152, 116), {0: 0, 1: .15, 2: .5, 3: 1}[k]), (.86 if y in (0, 15) else 1) * rc.uniform(.96, 1.04))
    veta = ruido(431, 8)
    def rojizo(x, y):
        return por(mezcla((146, 70, 44), (182, 98, 62), veta(x, y)), (.72 if y % 5 == 4 else 1) * (.8 if x in (0, 15) else 1) * rc.uniform(.96, 1.04))
    def tapa_(lado, herraje, broche):
        def f(x, y):
            if 6 <= x <= 9 and 5 <= y <= 9: return por(herraje, .7) if x in (6, 9) or y in (5, 9) else broche
            if y == 6: return por(lado(x, y), .5)
            return lado(x, y)
        return f
    for n, lado, herraje, broche in (("chitin_chest", quitina, (196, 124, 80), (240, 200, 150)), ("bone_chest", hueso, (120, 98, 70), (244, 238, 226)), ("sequoia_chest", rojizo, (198, 122, 78), (250, 176, 60))):
        save(pintar(lado), f"block/{n}_side"); save(pintar(tapa_(lado, herraje, broche)), f"block/{n}_front")
        save(pintar(lambda x, y: por(herraje, rc.uniform(.94, 1.05)) if x in (0, 15) or y in (0, 15) else lado(x, y)), f"block/{n}_top")
    for n in ("hot_stone_oven", "chitin_chest", "bone_chest", "sequoia_chest"):
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/orientable", "textures": {"top": f"{MOD}:block/{n}_top", "front": f"{MOD}:block/{n}_front", "side": f"{MOD}:block/{n}_side"}})
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={d}": {"model": f"{MOD}:block/{n}", "y": a} for d, a in giro.items()}})
        js(ASSETS / f"models/item/{n}.json", {"parent": f"{MOD}:block/{n}"})
    for n in ("peat_furnace", "volcanic_furnace", "hot_stone_oven", "chitin_chest", "bone_chest", "sequoia_chest"):
        js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [g.entrega(f"{MOD}:{n}", g.sobrevive)]})
    m = lambda n: f"{MOD}:{n}"
    g.receta("peat_furnace", ["PPP", "PFP", "CCC"], {"P": m("peat"), "F": "minecraft:furnace", "C": "minecraft:cobblestone"})
    g.receta("volcanic_furnace", ["AAA", "AFA", "GGG"], {"A": m("ash"), "F": m("peat_furnace"), "G": m("gypsum")})
    g.receta("hot_stone_oven", ["GGG", "SFS", "BBB"], {"G": m("gastrolith"), "S": m("sulfur"), "F": m("volcanic_furnace"), "B": "minecraft:basalt"})
    g.receta("chitin_chest", ["QQQ", "QCQ", "QQQ"], {"Q": m("chitin"), "C": "minecraft:chest"})
    g.receta("bone_chest", ["HYH", "HCH", "HYH"], {"H": "minecraft:bone_block", "Y": m("gypsum"), "C": m("chitin_chest")})
    g.receta("sequoia_chest", ["TAT", "TCT", "TAT"], {"T": m("sequoia_log"), "A": m("amber"), "C": m("bone_chest")})

    # ---------- la carga ----------
    rp = random.Random(450)
    def metal(x, y): return por((198, 122, 78), (1.15 if y % 8 == 0 else .82 if y % 8 == 7 else 1) * rp.uniform(.95, 1.05))
    save(pintar(metal), "block/rift_cell_copper")
    save(pintar(lambda x, y: por((52, 48, 50), rp.uniform(.8, 1.25))), "block/rift_cell_coal")
    save(pintar(lambda x, y: (210, 226, 224, 150) if x in (0, 15) or y in (0, 15) else (214, 232, 230, 54 if (x - y) % 11 else 120)), "block/rift_cell_glass")
    save(pintar(lambda x, y: mezcla((255, 226, 130), (238, 146, 34), y / 15 + .1 * math.sin(x * 1.3))), "block/rift_cell_glow")
    def cubo(a, b, t, caras=("up", "down", "north", "south", "east", "west"), **k):
        return {"from": a, "to": b, **k, "faces": {c: {"texture": t, "uv": [a[0], a[2], b[0], b[2]] if c in ("up", "down") else [a[0], 16 - b[1], b[0], 16 - a[1]]} for c in caras}}
    for n in range(5):
        partes = [cubo([4, 0, 4], [12, 2, 12], "#c"), cubo([4, 11, 4], [12, 12.5, 12], "#c"), cubo([7, 12.5, 7], [9, 13.5, 9], "#c"),
                  cubo([6, 2, 7.4], [7.2, 11, 8.6], "#k"), cubo([8.8, 2, 7.4], [10, 11, 8.6], "#k"), cubo([4.6, 2, 4.6], [11.4, 11, 11.4], "#g", ("north", "south", "east", "west"))]
        if n: partes.insert(5, cubo([5.2, 2, 5.2], [10.8, 2 + 2.2 * n, 10.8], "#l", ("up", "north", "south", "east", "west"), shade=False))
        js(ASSETS / f"models/block/rift_cell_{n}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"c": m("block/rift_cell_copper"), "k": m("block/rift_cell_coal"),
            "g": m("block/rift_cell_glass"), "l": m("block/rift_cell_glow"), "particle": m("block/rift_cell_copper")}, "elements": partes})
    js(ASSETS / "blockstates/rift_cell.json", {"variants": {f"fill={n}": {"model": m(f"block/rift_cell_{n}")} for n in range(5)}})
    js(ASSETS / "models/item/rift_cell.json", {"parent": m("block/rift_cell_2")})
    js(DATA / "loot_table/blocks/rift_cell.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": m("rift_cell"), "functions": [
        {"function": "minecraft:copy_components", "source": "block_entity", "include": [m("charge")]}]}]}]})
    g.receta("rift_cell", ["CCC", "KKK", "CCC"], {"C": "minecraft:copper_ingot", "K": "minecraft:coal"})
    def luz(encendida):
        def f(x, y):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 6.2: return por(piso(x, y), .95)
            if d > 4.8: return por((186, 118, 72), rp.uniform(.94, 1.05))
            return mezcla((255, 240, 180), (244, 156, 44), d / 4.8) if encendida else por((58, 44, 40), 1.2 - d * .08)
        return f
    for n, on in (("charge_light", False), ("charge_light_on", True)):
        save(pintar(luz(on)), f"block/{n}")
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": m(f"block/{n}"), "bottom": m("block/nacre_floor"), "side": m("block/nacre_floor")}})
    js(ASSETS / "blockstates/charge_light.json", {"variants": {"lit=false": {"model": m("block/charge_light")}, "lit=true": {"model": m("block/charge_light_on")}}})

    # ---------- muda de Arthropleura ----------
    rq = random.Random(440)
    def muda(x, y):
        k = y % 4
        c = mezcla((196, 142, 92), (112, 66, 44), {0: 0, 1: .3, 2: .55, 3: 1}[k])
        return por(c, (1.12 if x in (7, 8) else 1) * rq.uniform(.94, 1.06))
    save(pintar(muda), "block/exuvia")
    partes = []
    for i in range(5):
        z = 1 + i * 2.8; ancho = (3.2, 4.4, 5, 4.6, 3.4)[i]; alto = (1.6, 2.4, 2.8, 2.4, 1.6)[i]
        partes.append({"from": [8 - ancho, 0, z], "to": [8 + ancho, alto, z + 2.4], "faces": {c: {"texture": "#t", "uv": [8 - ancho, 0, 8 + ancho, 4] if c in ("up", "down") else [0, 0, 3, 3]} for c in ("up", "north", "south", "east", "west")}})
        for s in (-1, 1):
            a, b = sorted((8 + s * ancho, 8 + s * (ancho + 2)))
            partes.append({"from": [a, 0, z + .8], "to": [b, .4, z + 1.4], "faces": {c: {"texture": "#t", "uv": [0, 2, 2, 3]} for c in ("up", "north", "south", "east", "west")}})
    js(ASSETS / "models/block/exuvia.json", {"parent": "minecraft:block/block", "textures": {"t": m("block/exuvia"), "particle": m("block/exuvia")}, "elements": partes})
    js(ASSETS / "blockstates/exuvia.json", {"variants": {"": [{"model": m("block/exuvia"), "y": a} for a in (0, 90, 180, 270)]}})
    js(ASSETS / "models/item/exuvia.json", {"parent": m("block/exuvia")})
    js(DATA / "loot_table/blocks/exuvia.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": m("chitin"), "functions": [
        {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}]}], "conditions": g.sobrevive}]})
    # Entre los tallos huecos de los calamites también se escondían bichos.
    js(DATA / "loot_table/blocks/calamites.json", {"type": "minecraft:block", "pools": [g.entrega(m("calamites"), g.sobrevive),
        g.entrega(m("chitin"), g.sobrevive + [{"condition": "minecraft:random_chance", "chance": .15}])]})
    icono = Image.new("RGBA", (16, 16)); ri = random.Random(441)
    for i, (x0, x1, y0) in enumerate(((5, 10, 2), (3, 12, 5), (3, 12, 8), (5, 10, 11))):
        for y in range(3):
            for x in range(x0, x1 + 1):
                borde = x in (x0, x1) or y == 2
                icono.putpixel((x, y0 + y), (70, 36, 26, 255) if borde else tuple(int(v * ri.uniform(.95, 1.05)) for v in ((224, 160, 100) if y == 0 and x < 8 else (176, 104, 62))) + (255,))
    save(icono, "item/chitin")
    js(ASSETS / "models/item/chitin.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/chitin")}})

    # ---------- el mundo de los interiores ----------
    tipo = {"ultrawarm": False, "natural": True, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.06,
            "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 256, "min_y": 0,
            "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld",
            "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0}
    js(DATA / "dimension_type/interior.json", tipo)
    js(DATA / "dimension/interior.json", {"type": m("interior"), "generator": {"type": "minecraft:flat", "settings": {
        "biome": m("time_shell"), "lakes": False, "features": False, "layers": [], "structure_overrides": []}}})
    js(DATA / "worldgen/biome/time_shell.json", {"has_precipitation": False, "temperature": .8, "downfall": 0.0,
        "effects": {"sky_color": 0x9ECBE0, "fog_color": 0xE8DCD0, "water_color": 0x3F8C94, "water_fog_color": 0x173A34, "grass_color": 0x7FA352, "foliage_color": 0x7FA352},
        "spawners": {k: [] for k in ("monster", "ambient", "axolotls", "underground_water_creature", "water_creature", "misc", "water_ambient", "creature")},
        "spawn_costs": {}, "carvers": {}, "features": []})
