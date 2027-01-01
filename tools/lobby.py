"""El lobby de la base: escalón, baranda, mandos del puente y soporte de las tres grietas. Lo llama generar_recursos.py. La forma de la sala está en Lobby.java."""
import math, random
from types import SimpleNamespace
from PIL import Image

TEXTOS = {
"block.nacre_step": ("Polished Shell Step", "Escalón de concha pulida"), "block.shell_rail": ("Copper Rail", "Baranda de cobre"), "block.era_dial": ("Era Dial", "Dial de épocas"),
"block.travel_lever": ("Travel Lever", "Palanca de viaje"), "block.chart_table": ("Course Table", "Mesa de rumbo"), "block.core_rift": ("Titan Rift Stand", "Soporte de grieta de titán"),
"message.dial": ("%s My · %s · costs %s%% of the battery", "%s Ma · %s · gasta %s%% de batería"), "message.core_rifts": ("Titan rifts caught: %s of 3", "Grietas de titán atrapadas: %s de 3"),
"message.dial_home": ("The present · costs %s%% of the battery", "El presente · gasta %s%% de batería"),
"message.lever_supplies": ("Materials of this time are missing: load them at the course table", "Faltan materiales de esta época: cargalos en la mesa de rumbo"),
"message.lever_energy": ("Not enough charge: there is %s%% and the trip needs %s%%. Plug a charged cell in next to the lever", "No alcanza la carga: hay %s%% y el viaje pide %s%%. Enchufá una celda cargada al lado de la palanca"),
"block.cell_dock": ("Cell Dock", "Enchufe de celdas"), "block.cabin_chest": ("Personal Chest", "Cofre personal"), "block.log_desk": ("Log Desk", "Mesa del cuaderno"),
"message.dock_put": ("Cell plugged in. Battery: %s%%", "Celda enchufada. Batería: %s%%"), "message.dock_full": ("All three sockets are taken. Empty your hand to pull out a cell", "Los tres enchufes están ocupados. Con la mano vacía sacás una celda"),
"message.dock_empty": ("There are no cells. Battery: %s%%", "No hay celdas puestas. Batería: %s%%"),
"block.depot_mouth": ("Storage Mouth", "Boca del depósito"), "block.nacre_drawer": ("Nacre Drawer", "Cajón de nácar"),
"screen.depot": ("Storage", "Depósito"), "screen.improve": ("Improve", "Mejorar"),
"screen.depot.1": ("The first drawers and their search box: one storage for the whole base.", "Los primeros cajones y su buscador: un solo depósito para toda la base."),
"screen.depot.2": ("More drawers, a mouth in every room, and the workshop, the laboratory and the consoles take materials straight from here.", "Más cajones, una boca en cada sala, y el taller, el laboratorio y las consolas toman los materiales directo de acá."),
"screen.depot.3": ("The whole fan of drawers, and you can craft with what is stored.", "El abanico completo, y se puede fabricar con lo guardado."),
"screen.cabin_chest.2": ("A second trunk on top: 54 spaces for each player.", "Un segundo baúl encima: 54 lugares para cada jugador."),
"screen.cabin_chest.3": ("Reinforced to the ceiling: 108 spaces for each player.", "Reforzado hasta arriba: 108 lugares para cada jugador."),
"screen.depot_search": ("Search", "Buscar"), "screen.depot_used": ("%s of %s spaces", "%s de %s lugares"), "screen.depot_count": ("Stored: %s", "Guardados: %s"),
"screen.depot_sort.0": ("By type", "Por tipo"), "screen.depot_sort.1": ("By amount", "Por cantidad"), "screen.depot_sort.2": ("By name", "Por nombre"),
"screen.depot_stash": ("Store repeats", "Repetidos"), "screen.depot_stash.about": ("Stores what you carry that is already in here. It leaves the bottom row alone", "Guarda lo que llevás y ya está repetido acá adentro. No toca la barra de abajo"),
"screen.depot_sweep": ("Empty chests", "Traer cofres"), "screen.depot_sweep.about": ("Brings here what is in every chest and barrel of the base. Not the personal chest", "Trae acá lo que hay en todos los cofres y barriles de la base. El cofre personal no"),
"screen.depot_craft": ("Craft", "Fabricar"), "screen.depot_craft.how": ("Click: one · Shift: a stack", "Clic: una vez · Mayús: una pila"), "screen.depot_locked": ("Storage level %s", "Depósito nivel %s"),
"screen.depot_kind.all": ("Everything", "Todo"), "screen.depot_kind.blocks": ("Blocks", "Bloques"), "screen.depot_kind.minerals": ("Minerals", "Minerales"), "screen.depot_kind.fossils": ("Fossils and samples", "Fósiles y muestras"),
"screen.depot_kind.food": ("Food", "Comida"), "screen.depot_kind.gear": ("Gear and parts", "Equipo y piezas"),
"message.depot_full": ("The storage is full", "El depósito está lleno"), "message.depot_stashed": ("Stored: %s", "Guardaste %s"), "message.depot_swept": ("Brought from the chests: %s", "Se trajeron %s de los cofres"),
"message.depot_swept_part": ("Brought %s. There was no room for %s: they stay in their chests", "Se trajeron %s. No entraron %s: siguen en sus cofres"),
"screen.present_short": ("Present", "Presente"), "screen.dial_cost": ("%s%% charge", "%s%% de carga"),
}


def generar(prestado):
    g = SimpleNamespace(**prestado); js, save, A = g.js, g.save, g.ASSETS; m = lambda n: f"{g.MOD}:{n}"; r = random.Random(46)
    por = lambda c, k: tuple(max(0, min(255, int(v * k))) for v in c)
    CARAS = ("up", "down", "north", "south", "east", "west")
    def cubo(a, b, t, caras=CARAS, **k):
        def lim(*q):   # lo que pasa del bloque toma la textura desde el principio
            p = [q[0], q[1] % 16 if q[1] < 0 else q[1], q[2], q[3] % 16 if q[1] < 0 else q[3]]
            return [max(0, min(16, v)) for v in p]
        return {"from": a, "to": b, **k, "faces": {c: {"texture": t, "uv": lim(a[0], a[2], b[0], b[2]) if c in ("up", "down") else lim(a[0], 16 - b[1], b[0], 16 - a[1]) if c in ("north", "south") else lim(a[2], 16 - b[1], b[2], 16 - a[1])} for c in caras}}
    cobre, nacar, piso, ambar = m("block/rift_cell_copper"), m("block/nacre"), m("block/nacre_floor"), m("block/nacre_lamp")
    luz = dict(shade=False, neoforge_data={"block_light": 15, "sky_light": 15})
    # ---------- rampa y baranda ----------
    t = {k: piso for k in ("bottom", "top", "side")}
    js(A / "models/block/nacre_step.json", {"parent": "minecraft:block/slab", "textures": t}); js(A / "models/block/nacre_step_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
    js(A / "blockstates/nacre_step.json", {"variants": {"type=bottom": {"model": m("block/nacre_step")}, "type=top": {"model": m("block/nacre_step_top")}, "type=double": {"model": piso}}})
    # Un parante con perilla, y entre parantes dos caños y varillas finas.
    parante = [cubo([7, 0, 7], [9, 14, 9], "#c"), cubo([6.5, 14, 6.5], [9.5, 16, 9.5], "#n")]
    tramo = [cubo([7.2, 12, 0], [8.8, 13.6, 7], "#c"), cubo([7.4, 2, 0], [8.6, 3, 7], "#c"), cubo([7.6, 3, 1.5], [8.4, 12, 2.3], "#c", ("north", "south", "east", "west")), cubo([7.6, 3, 4.6], [8.4, 12, 5.4], "#c", ("north", "south", "east", "west"))]
    tx = {"c": cobre, "n": ambar, "particle": cobre}
    js(A / "models/block/shell_rail_post.json", {"parent": "minecraft:block/block", "textures": tx, "elements": parante}); js(A / "models/block/shell_rail_side.json", {"parent": "minecraft:block/block", "textures": tx, "elements": tramo})
    js(A / "blockstates/shell_rail.json", {"multipart": [{"apply": {"model": m("block/shell_rail_post")}}, *[{"when": {d: "true"}, "apply": {"model": m("block/shell_rail_side"), "y": a, "uvlock": True}} for d, a in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]]})
    # ---------- mandos: miran al oeste, que es donde se para el piloto ----------
    pie = [cubo([1, 0, 1], [15, 2, 15], "#c"), cubo([3, 2, 3], [13, 10, 13], "#n"), cubo([2, 9, 2], [14, 11, 14], "#c")]
    giro = {"origin": [8, 12.8, 8], "axis": "z", "angle": 22.5}
    tablero = lambda t_: [cubo([.5, 11.8, .5], [15.5, 13.8, 15.5], t_, rotation=giro)]
    marco = [cubo(a, b, "#c", rotation=giro) for a, b in (([0, 11.4, 0], [16, 14.3, .8]), ([0, 11.4, 15.2], [16, 14.3, 16]), ([0, 11.4, .8], [.8, 14.3, 15.2]), ([15.2, 11.4, .8], [16, 14.3, 15.2]))]
    base = {"c": cobre, "n": nacar, "a": ambar, "particle": cobre}
    js(A / "models/block/era_dial.json", {"parent": "minecraft:block/block", "textures": {**base, "d": m("block/dial_face")}, "elements": pie + tablero("#d") + marco})
    def cara(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        return por((44, 34, 32), r.uniform(.92, 1.08)) if d < 9.5 and not (y in (0, 15) or x in (0, 15)) else por((222, 208, 196), r.uniform(.96, 1.03))
    im = Image.new("RGBA", (16, 16)); [im.putpixel((x, y), (*cara(x, y), 255)) for x in range(16) for y in range(16)]; save(im, "block/dial_face")
    # Rumbo: la línea del tiempo, con un color por período.
    im = Image.new("RGBA", (16, 16)); tonos = ((86, 118, 66), (178, 92, 56), (70, 128, 120), (198, 160, 84))
    for x in range(16):
        for y in range(16):
            c = por((226, 206, 168), r.uniform(.94, 1.04))
            if 1 <= y <= 14 and 6 <= x <= 9: c = por(tonos[(y - 1) * 4 // 14], r.uniform(.92, 1.06))
            if y in (2, 5, 8, 11, 13) and x in (4, 5, 10, 11): c = (104, 72, 50)
            if x in (0, 15) or y in (0, 15): c = (150, 112, 76)
            im.putpixel((x, y), (*c, 255))
    save(im, "block/chart_face")
    js(A / "models/block/chart_table.json", {"parent": "minecraft:block/block", "textures": {**base, "d": m("block/chart_face")}, "elements": pie + tablero("#d") + marco + [cubo([11.5, 14, 2.5], [13, 15.6, 4], "#a", rotation=giro, **luz)]})
    def perilla(mango):
        q = cubo([6.2, 21, 5], [9.8, 24, 11], "#a", rotation=mango, **luz)
        for c in q["faces"].values(): c["uv"] = [4, 4, 12, 12]
        return q
    for sufijo, ang in (("", -22.5), ("_on", 45)):
        mango = {"origin": [8, 11, 8], "axis": "z", "angle": ang}
        js(A / f"models/block/travel_lever{sufijo}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": base, "elements": pie + [cubo([1, 11, 3], [15, 12.5, 7], "#n"), cubo([1, 11, 9], [15, 12.5, 13], "#n"), cubo([1, 11, 7], [15, 11.6, 9], "#c"),
            cubo([7.2, 10, 7.3], [8.8, 16, 8.7], "#c", rotation=mango), cubo([7.2, 16, 7.3], [8.8, 22, 8.7], "#c", ("north", "south", "east", "west"), rotation=mango), perilla(mango)]})
    js(A / "blockstates/era_dial.json", {"variants": {"": {"model": m("block/era_dial")}}}); js(A / "blockstates/chart_table.json", {"variants": {"": {"model": m("block/chart_table")}}})
    js(A / "blockstates/travel_lever.json", {"variants": {f"powered={v}": {"model": m(f"block/travel_lever{s}")} for v, s in (("false", ""), ("true", "_on"))}})
    # ---------- soporte de las grietas: un cuenco de cobre con cuatro garras ----------
    for sufijo, centro in (("", "#n"), ("_on", "#a")):
        garras = [cubo(a, b, "#c", rotation={"origin": o, "axis": e, "angle": g_}) for a, b, o, e, g_ in (([7, 3, 1.5], [9, 11, 3], [8, 3, 2.2], "x", -22.5), ([7, 3, 13], [9, 11, 14.5], [8, 3, 13.8], "x", 22.5), ([1.5, 3, 7], [3, 11, 9], [2.2, 3, 8], "z", 22.5), ([13, 3, 7], [14.5, 11, 9], [13.8, 3, 8], "z", -22.5))]
        js(A / f"models/block/core_rift{sufijo}.json", {"parent": "minecraft:block/block", "textures": base, "elements": [cubo([2, 0, 2], [14, 2, 14], "#c"), cubo([3.5, 2, 3.5], [12.5, 4, 12.5], "#c"), cubo([5, 4, 5], [11, 4.6, 11], centro, **(luz if sufijo else {}))] + garras})
    js(A / "blockstates/core_rift.json", {"variants": {f"lit={v}": {"model": m(f"block/core_rift{s}")} for v, s in (("false", ""), ("true", "_on"))}})
    # ---------- enchufe de celdas: tres casquillos y un respaldo de nácar ----------
    casquillos = [c for i in range(3) for z in [3.2 + i * 4.8] for c in (cubo([4.6, 11, z - 2.2], [9.8, 11.6, z + 2.2], "#a", **luz), cubo([4, 11, z - 2.3], [4.6, 13, z + 2.3], "#c"), cubo([9.8, 11, z - 2.3], [10.4, 13, z + 2.3], "#c"))]
    js(A / "models/block/cell_dock.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": base, "elements": pie + casquillos + [cubo([12, 11, .5], [13.5, 19, 15.5], "#n"), cubo([11.6, 19, 0], [14, 20.2, 16], "#c"),
        cubo([11.7, 13, 1.5], [12, 17, 2.5], "#a", **luz), cubo([11.7, 13, 13.5], [12, 17, 14.5], "#a", **luz)]})
    js(A / "blockstates/cell_dock.json", {"variants": {"": {"model": m("block/cell_dock")}}})
    # ---------- el camarote ----------
    madera = {**base, "w": m("block/lepidodendron_planks"), "p": m("block/chart_face"), "particle": m("block/lepidodendron_planks")}
    flejes = [cubo([.8, 0, z], [14.2, 12.2, z + 1.6], "#c") for z in (2.2, 12.2)]
    js(A / "models/block/cabin_chest.json", {"parent": "minecraft:block/block", "textures": madera, "elements": [cubo([1, 0, 0], [14, 8, 16], "#w"), cubo([1.4, 8, .4], [13.6, 11, 15.6], "#w"), cubo([2.6, 11, .6], [12.4, 12, 15.4], "#w"), *flejes,
        cubo([.7, 7.4, -.1], [14.3, 8.4, 16.1], "#c"), cubo([14, 6, 6.5], [15, 9.6, 9.5], "#n"), cubo([15, 7, 7.4], [15.3, 8.4, 8.6], "#a", **luz)]})
    baul = lambda y, h, t_: [cubo([1.4, y, .4], [13.6, y + h, 15.6], t_), cubo([1.2, y + h - .6, .2], [13.8, y + h, 15.8], "#c"), cubo([13.6, y + h / 2 - 1, 6], [14.4, y + h / 2 + 1, 10], "#a", **luz), *[cubo([1.2, y, z], [13.9, y + h, z + 1.4], "#c") for z in (2.2, 12.4)]]
    js(A / "models/block/cabin_chest_2.json", {"parent": "minecraft:block/block", "textures": madera, "elements": baul(0, 8, "#w") + baul(8, 8, "#w")})
    js(A / "models/block/cabin_chest_3.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": madera, "elements": baul(0, 8, "#w") + baul(8, 7, "#n") + baul(15, 7, "#n") + [cubo([3, 22, 3], [12, 23, 13], "#c")]})
    js(A / "blockstates/cabin_chest.json", {"variants": {f"level={i}": {"model": m("block/cabin_chest" + ("" if i == 1 else f"_{i}"))} for i in (1, 2, 3)}})
    # ---------- la pared del depósito ----------
    def cajon(hueco):
        im = Image.new("RGBA", (16, 16))
        for x in range(16):
            for y in range(16):
                rayo = abs(math.sin(math.atan2(16.5 - y, x - 7.5) * 6.0))
                c = por((226, 212, 200), (.84 + .16 * rayo) * r.uniform(.97, 1.03))
                if hueco: c = por((74, 58, 52), (.6 + .3 * y / 15) * r.uniform(.92, 1.08))
                elif y in (12, 13) and x in (3, 6, 9, 12): c = (70, 52, 44)
                elif 6 <= y <= 7 and 5 <= x <= 10: c = por((206, 128, 82), 1.1 if y == 6 else .7)
                if x in (0, 15) or y in (0, 15): c = por((186, 112, 72), (1.12 if x == 0 or y == 0 else .74) * r.uniform(.95, 1.05))
                elif x == 1 or y == 1: c = por(c, .78)
                im.putpixel((x, y), (*c, 255))
        return im
    save(cajon(True), "block/nacre_drawer_hollow"); save(cajon(False), "block/nacre_drawer")
    cuadrado = lambda t_, caras=("north", "south", "east", "west"): cubo([0, 0, 0], [16, 16, 16], t_, caras)
    for i in range(6):
        partes = [cuadrado("#f"), cuadrado("#n", ("up", "down"))]
        tx = {"f": m("block/nacre_drawer" + ("_hollow" if i == 0 else "")), "n": nacar, "particle": nacar}
        if i > 1:
            im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            for q in range(i - 1):
                for y in (12, 13): im.putpixel((3 + q * 3, y), ((255, 214, 120) if y == 12 else (244, 158, 52)) + (255,))
            save(im, f"block/nacre_drawer_light_{i}"); tx["l"] = m(f"block/nacre_drawer_light_{i}")
            partes.append({**cuadrado("#l"), **luz})
        js(A / f"models/block/nacre_drawer_{i}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tx, "elements": partes})
    js(A / "blockstates/nacre_drawer.json", {"variants": {f"fill={i}": {"model": m(f"block/nacre_drawer_{i}")} for i in range(6)}})
    # La boca: un aro de cobre y adentro un remolino de nácar que brilla.
    fondo, brillo = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5; d = math.hypot(dx, dy)
            giro_ = math.sin(math.atan2(dy, dx) + d * 1.1)
            c = por((226, 212, 200), r.uniform(.95, 1.03)) if d > 7.6 else por((198, 122, 78), 1.15 if dx + dy < 0 else .72) if d > 6 else tuple(int(a_ + (b_ - a_) * (giro_ + 1) / 2) for a_, b_ in zip((70, 58, 92), (244, 206, 214)))
            if d <= 6 and giro_ > .35: brillo.putpixel((x, y), (*por(c, 1.08), 255))
            fondo.putpixel((x, y), (*c, 255))
    save(fondo, "block/depot_mouth"); save(brillo, "block/depot_mouth_glow")
    js(A / "models/block/depot_mouth.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"f": m("block/depot_mouth"), "l": m("block/depot_mouth_glow"), "n": nacar, "particle": nacar},
        "elements": [cuadrado("#f"), cuadrado("#n", ("up", "down")), {**cuadrado("#l"), **luz}]})
    js(A / "blockstates/depot_mouth.json", {"variants": {"": {"model": m("block/depot_mouth")}}})
    # Mira al sur: el que lee está de espaldas a la puerta.
    hoja = lambda x, ang: cubo([x, 13.1, 5], [x + 4, 13.5, 11], "#h", rotation={"origin": [8, 13.1, 8], "axis": "z", "angle": ang})
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16): im.putpixel((x, y), (*(por((112, 84, 62), r.uniform(.9, 1.1)) if y % 2 == 0 and r.random() < .75 and 5 <= y <= 10 else por((236, 222, 190), r.uniform(.96, 1.03))), 255))
    save(im, "block/log_page")
    js(A / "models/block/log_desk.json", {"parent": "minecraft:block/block", "textures": {**madera, "h": m("block/log_page")}, "elements": [cubo([0, 11, 0], [16, 13, 16], "#w"), cubo([0, 0, 1], [3, 11, 15], "#w"), cubo([13, 0, 1], [16, 11, 15], "#w"),
        cubo([3, 6, 2], [13, 11, 13], "#w"), cubo([7, 8, 13], [9, 9, 13.8], "#c"), cubo([3.6, 13, 4.6], [12.4, 13.2, 11.4], "#c"), hoja(4, -22.5), hoja(8, 22.5),
        cubo([12.6, 13, 1.6], [15.2, 13.8, 4.2], "#c"), cubo([13, 13.8, 2], [14.8, 17, 3.8], "#a", **luz), cubo([12.6, 17, 1.6], [15.2, 17.8, 4.2], "#c")]})
    js(A / "blockstates/log_desk.json", {"variants": {"": {"model": m("block/log_desk")}}})
