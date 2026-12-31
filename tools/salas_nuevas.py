"""Taller con horno, laboratorio con incubación y galería: bloques, equipo de quitina negra, acero y óxido. Lo llama generar_recursos.py. Las formas están en Foundry.java, Lab.java y Gallery.java."""
import json, math, random
from types import SimpleNamespace
from PIL import Image

C_ES = "Juego completo: los rayos no hacen nada y las caídas duelen la mitad, igual que la común."
C_EN = "Full set: immune to lightning and falls hurt half, just like the common one."
TEXTOS = {
"block.foundry_brick": ("Foundry Brick", "Ladrillo del horno"), "block.foundry_basalt": ("Foundry Basalt", "Basalto del horno"), "block.foundry_band": ("Foundry Band", "Faja del horno"), "block.foundry_mouth": ("Fire Chamber", "Cámara de fuego"),
"block.lab_shelf": ("Laboratory Shelves", "Estantes del laboratorio"), "block.amber_panel": ("Amber Panel", "Panel de ámbar"), "block.amber_glass": ("Amber Glass", "Vidrio de ámbar"), "block.titan_hatch": ("Sealed Hatch", "Tapa sellada"),
"block.lab_computer": ("DNA Computer", "Computadora de ADN"), "block.embryo_tube": ("Embryo Tube", "Tubo de embriones"), "block.centrifuge": ("Centrifuge", "Centrífuga"),
"block.showcase": ("Display Case", "Vitrina"), "block.collection_board": ("Collection Stand", "Atril de colecciones"),
"item.chitin_pickaxe": ("Chitin Pickaxe", "Pico de quitina"), "item.black_chitin": ("Black Chitin", "Quitina negra"), "item.steel_ingot": ("Steel Ingot", "Lingote de acero"), "item.rusted_iron": ("Rusted Iron", "Hierro oxidado"), "item.rusted_iron.of": ("%s (rusted)", "%s (oxidado)"),
"item.black_chitin_pickaxe": ("Black Chitin Pickaxe", "Pico de quitina negra"), "item.black_chitin_spear": ("Black Chitin Spear", "Lanza de quitina negra"),
"item.black_chitin_helmet": ("Black Chitin Helmet", "Casco de quitina negra"), "item.black_chitin_chestplate": ("Black Chitin Chestplate", "Pechera de quitina negra"),
"item.black_chitin_leggings": ("Black Chitin Leggings", "Grebas de quitina negra"), "item.black_chitin_boots": ("Black Chitin Boots", "Botas de quitina negra"),
"tooltip.rusted": ("Rusted by the fall: the anthracite chamber restores it", "Oxidado por la caída: la cámara de antracita lo restaura"), "tooltip.tempered": ("Tempered: lasts half longer", "Templado: dura la mitad más"),
"message.rusted": ("The fall rusted the iron you were carrying. In the workshop there will be a way to restore it.", "La caída oxidó el hierro que traías. En el taller va a haber cómo restaurarlo."),
"message.chamber_cold": ("Cold. There is still nothing to melt in it", "Está fría. Todavía no hay qué fundir acá"), "message.hatch_sealed": ("Sealed. Something huge fits down there, but opening it takes iridium", "Sellada. Abajo entra algo enorme, pero para abrirla hace falta iridio"),
"message.machine_asleep": ("%s: still switched off", "%s: todavía está apagada"), "message.collection": ("Collection complete: %s", "Colección completa: %s"),
"screen.foundry": ("Foundry", "Fundición"), "screen.chamber.1": ("Peat", "Turba"), "screen.chamber.2": ("Anthracite", "Antracita"), "screen.chamber.3": ("Volcanic", "Volcánica"),
"screen.chamber_locked": ("Workshop level %s", "Taller nivel %s"), "screen.chamber_later": ("Cold for now", "Fría por ahora"), "screen.burns": ("Burns: %s", "Quema: %s"), "screen.restore": ("Restore rusted iron", "Restaurar hierro oxidado"),
"screen.fetch": ("Click: load it from the backpack and the storage", "Clic: lo carga de la mochila y del depósito"),
"screen.needs_hand": ("Hold it in your hand", "Tenelo en la mano"), "screen.needs_base": ("Missing: %s", "Falta: %s"),
"screen.collection.minerals": ("Minerals of the deep", "Minerales de lo hondo"), "screen.collection.fossils": ("Older than the Carboniferous", "Más viejos que el Carbonífero"), "screen.collection.trophies": ("Titans", "Titanes"),
"screen.collection_later": ("Its pieces are not in this version yet", "Sus piezas todavía no están en esta versión"),
"craft.chitin_pickaxe": ("The only one that breaks anthracite out.", "El único que saca la antracita."), "craft.black_chitin_pickaxe": ("Faster, and lasts twice as long.", "Más rápido, y dura el doble."), "craft.black_chitin_spear": ("Same reach, hits harder.", "El mismo alcance, y pega más fuerte."),
**{f"craft.black_chitin_{p}": (C_EN, C_ES) for p in ("helmet", "chestplate", "leggings", "boots")},
"craft.temper.title": ("Temper", "Templar"), "craft.temper": ("What you hold lasts half longer. Only once, and it keeps everything it had.", "Lo que tenés en la mano dura la mitad más. Una sola vez, y conserva todo lo que tenía."),
"room.workshop.1": ("The peat furnace melts copper, and the forge makes chitin gear: the spear, the armor for the hill of lightning and the pickaxe for anthracite.", "El horno de turba funde cobre, y la forja hace equipo de quitina: la lanza, la armadura para el cerro de los rayos y el pico para la antracita."),
"room.workshop.2": ("The anthracite chamber: siderite becomes iron, iron becomes steel, rusted metal is restored. Black chitin gear, the hook, the bolas and tempering.", "La cámara de antracita: la siderita da hierro, el hierro da acero y se restaura lo oxidado. Equipo de quitina negra, gancho, boleadoras y temple."),
"room.workshop.3": ("A third chamber, cold for now. Volcanic gear: an axe that burns, and an armor to walk through fire and survive lava.", "Una tercera cámara, fría por ahora. Equipo volcánico: un hacha que quema y una armadura para caminar por el fuego y aguantar la lava."),
"room.laboratory.1": ("Fossil table, computer and embryo tube, for bugs and amphibians. The DNA extractors in here work twice as fast.", "Mesa de fósiles, computadora y tubo de embriones, para bichos y anfibios. Los extractores de ADN que estén acá trabajan el doble de rápido."),
"room.laboratory.2": ("An upper floor, the centrifuge and two incubators, for reptiles and fish. Half more DNA from each bone; eggs hatch three times as fast and the babies are born fond of you.", "Un entrepiso, la centrífuga y dos incubadoras, para reptiles y peces. La mitad más de ADN por hueso; los huevos nacen tres veces más rápido y las crías, encariñadas."),
"room.laboratory.3": ("The gene editor, for large animals. Double DNA from each bone, eggs four times as fast, and one in four brings twins.", "El editor de genes, para animales grandes. El doble de ADN por hueso, huevos cuatro veces más rápido, y uno de cada cuatro trae mellizos."),
"room.laboratory.4": ("The hatch on the floor leads to a huge chamber, for titans. It asks for iridium, which does not exist in any of these times.", "La tapa del piso lleva a una cámara enorme, para titanes. Pide iridio, que no existe en ninguna de estas épocas."),
"room.gallery": ("Gallery", "Galería"), "room.gallery.1": ("A long hall of display cases. The stand at the entrance keeps track of each collection.", "Un salón largo con vitrinas. El atril de la entrada lleva la cuenta de cada colección."),
"room.gallery.2": ("The hall turns like the tip of the shell, with many more cases.", "El salón sigue en curva, como la punta de la concha, con muchas vitrinas más."),
}


def generar(prestado):
    g = SimpleNamespace(**prestado); js, save, A, DATA = g.js, g.save, g.ASSETS, g.DATA; m = lambda n: f"{g.MOD}:{n}"; r = random.Random(49)
    por = lambda c, k: tuple(max(0, min(255, int(v * k))) for v in c)
    mez = lambda a, b, k: tuple(p + (q - p) * max(0, min(1, k)) for p, q in zip(a, b))
    CARAS = ("up", "down", "north", "south", "east", "west"); LADOS = CARAS[2:]
    luz = dict(shade=False, neoforge_data={"block_light": 15, "sky_light": 15})
    def cubo(a, b, t, caras=CARAS, **k):
        lim = lambda *q: [max(0, min(16, v % 16 if v > 16 else v)) for v in q]
        return {"from": a, "to": b, **k, "faces": {c: {"texture": t, "uv": lim(a[0], a[2], b[0], b[2]) if c in ("up", "down") else lim(a[0], 16 - b[1], b[0], 16 - a[1]) if c in ("north", "south") else lim(a[2], 16 - b[1], b[2], 16 - a[1])} for c in caras}}
    def pintar(f, h=16):
        im = Image.new("RGBA", (16, h))
        for y in range(h):
            for x in range(16):
                c = f(x, y); im.putpixel((x, y), tuple(int(max(0, min(255, v))) for v in (c if len(c) == 4 else (*c, 255))))
        return im
    def entero(n, **k): js(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}, **k})
    def estado(n, v=None): js(A / f"blockstates/{n}.json", {"variants": v or {"": {"model": m(f"block/{n}")}}})
    cobre, nacar, ambar = m("block/rift_cell_copper"), m("block/nacre"), m("block/nacre_lamp")
    # ---------- el horno ----------
    def ladrillo(base, junta):
        tono = {}
        def f(x, y):
            fila = y // 4; col = (x + (4 if fila % 2 else 0)) % 16 // 8
            if y % 4 == 3 or (x + (4 if fila % 2 else 0)) % 8 == 7: return por(junta, r.uniform(.9, 1.1))
            k = tono.setdefault((fila, col), r.uniform(.82, 1.14))
            return por(base, k * r.uniform(.95, 1.05) * (1.12 if y % 4 == 0 else 1))
        return f
    save(pintar(ladrillo((122, 66, 52), (52, 36, 34))), "block/foundry_brick"); save(pintar(ladrillo((74, 70, 76), (34, 32, 38))), "block/foundry_basalt")
    def faja(x, y):
        if y in (0, 15): return por((112, 64, 42), r.uniform(.9, 1.1))
        if x % 5 == 2 and y in (4, 11): return (238, 178, 128)
        if x % 5 == 3 and y in (5, 12): return (96, 52, 34)
        return por((190, 116, 74), (1.14 if y in (1, 2) else .8 if y > 12 else 1) * r.uniform(.95, 1.05))
    save(pintar(faja), "block/foundry_band")
    for n in ("foundry_brick", "foundry_basalt", "foundry_band"): entero(n); estado(n)
    # Una reja de hierro con el fuego atrás. Cada cámara tiene su color.
    reja = lambda x, y: x % 4 == 0 or y % 8 == 0
    FUEGOS = {1: ((255, 236, 150), (255, 164, 48), (206, 74, 20), (70, 22, 14)), 2: ((250, 255, 255), (176, 232, 255), (70, 150, 226), (18, 30, 66)), 3: ((255, 190, 120), (240, 84, 40), (150, 22, 20), (44, 10, 14))}
    save(pintar(lambda x, y: por((60, 58, 62), r.uniform(.85, 1.15)) if reja(x, y) else por((24, 20, 20), r.uniform(.7, 1.4))), "block/foundry_mouth_off")
    for c, (blanco, claro, medio, hondo) in FUEGOS.items():
        CUADROS = 8; im = Image.new("RGBA", (16, 16 * CUADROS)); fase = [r.uniform(0, math.tau) for _ in range(6)]
        for q in range(CUADROS):
            t = q / CUADROS * math.tau
            for x in range(16):
                alto = 8 + 3 * math.sin(x * .8 + fase[0] + t) + 2.2 * math.sin(x * 1.7 + fase[1] - 2 * t) + 1.4 * math.sin(x * 2.9 + fase[2] + 3 * t)
                for y in range(16):
                    k = (15 - y) / alto
                    col = blanco if k < .28 else claro if k < .6 else medio if k < 1 else hondo
                    if reja(x, y): col = por(mez((60, 56, 58), medio, .25), 1)
                    im.putpixel((x, q * 16 + y), tuple(int(v) for v in col) + (255,))
        save(im, f"block/foundry_mouth_{c}"); (A / f"textures/block/foundry_mouth_{c}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3, "interpolate": True}}))
        js(A / f"models/block/foundry_mouth_{c}.json", {"parent": "minecraft:block/block", "textures": {"f": m(f"block/foundry_mouth_{c}"), "particle": m("block/foundry_brick")}, "elements": [cubo([0, 0, 0], [16, 16, 16], "#f", **luz)]})
    entero("foundry_mouth_off")
    estado("foundry_mouth", {f"chamber={c},lit={v}": {"model": m(f"block/foundry_mouth_{c}" if v == "true" else "block/foundry_mouth_off")} for c in (1, 2, 3) for v in ("false", "true")})
    # ---------- el laboratorio ----------
    COSAS = [((196, 240, 214), (92, 170, 150)), ((255, 214, 130), (206, 126, 40)), ((214, 190, 236), (120, 88, 160)), ((236, 226, 200), (166, 142, 104)), ((200, 232, 244), (90, 140, 170))]
    for i in range(4):
        q = random.Random(4900 + i); frascos = []
        for piso in (0, 1):
            x = 1
            while x < 14:
                w = q.choice((2, 2, 3, 4)); h = q.randint(3, 5); frascos.append((x, piso * 8 + 7 - h, min(w, 15 - x), h, q.choice(COSAS), q.random() < .25)); x += w + 1
        def estante(x, y):
            if y % 8 == 7: return por((176, 106, 66), r.uniform(.92, 1.08))
            if x in (0, 15): return por((150, 90, 58), r.uniform(.92, 1.08))
            for fx, fy, w, h, (cl, os), libro in frascos:
                if fx <= x < fx + w and fy <= y < fy + h:
                    if libro: return por(os, 1.1 if x == fx else .85)
                    if y == fy: return (150, 98, 64)
                    return mez(cl, os, (y - fy) / h) if x > fx else por(cl, 1.12)
            return por((62, 48, 46), .8 + .05 * (y % 8))
        save(pintar(estante), f"block/lab_shelf_{i}"); js(A / f"models/block/lab_shelf_{i}.json", {"parent": "minecraft:block/cube_column", "textures": {"side": m(f"block/lab_shelf_{i}"), "end": nacar}})
    estado("lab_shelf", {"": [{"model": m(f"block/lab_shelf_{i}")} for i in range(4)]})
    v = g.ruido(4910, 4)
    save(pintar(lambda x, y: por((176, 108, 66), r.uniform(.9, 1.08)) if x in (0, 15) or y in (0, 15) else mez((255, 206, 110), (232, 138, 40), v(x, y) * .8 + .2 * y / 15)), "block/amber_panel")
    js(A / "models/block/amber_panel.json", {"parent": "minecraft:block/block", "textures": {"f": m("block/amber_panel"), "particle": m("block/amber_panel")}, "elements": [cubo([0, 0, 0], [16, 16, 16], "#f", **luz)]}); estado("amber_panel")
    save(pintar(lambda x, y: (255, 206, 120, 210) if x in (0, 15) or y in (0, 15) else (246, 168, 60, 96 if (x - y) % 13 else 170)), "block/amber_glass"); entero("amber_glass", render_type="minecraft:translucent"); estado("amber_glass")
    def tapa(x, y):
        d = abs(x - 7.5) + abs(y - 7.5)
        if x in (0, 15) or y in (0, 15): return por((122, 74, 48), r.uniform(.9, 1.1))
        if 6.4 < d < 8: return mez((255, 212, 120), (238, 146, 40), r.random())
        if d < 2.2: return (255, 226, 150)
        return por((186, 112, 72), (1.08 if (x + y) % 4 == 0 else .9) * r.uniform(.95, 1.05))
    save(pintar(tapa), "block/titan_hatch"); entero("titan_hatch"); estado("titan_hatch")
    # Las máquinas miran al este.
    blanco = lambda x, y: por((222, 210, 188), (.86 if x in (0, 15) or y in (0, 15) else 1) * r.uniform(.97, 1.03))
    save(pintar(blanco), "block/lab_casing")
    def pantalla(x, y):
        if x < 1 or x > 14 or y < 1 or y > 14: return (40, 30, 26)
        a, b = 7.5 + 4 * math.sin(y * .7), 7.5 - 4 * math.sin(y * .7)
        if abs(x - a) < .8 or abs(x - b) < .8: return (255, 206, 96)
        if y % 2 == 0 and min(a, b) < x < max(a, b): return (196, 128, 40)
        return (58, 34, 16) if y % 2 else (46, 26, 12)
    save(pintar(pantalla), "block/lab_screen")
    save(pintar(lambda x, y: (70, 60, 56) if x % 3 == 2 or y % 3 == 2 else por((238, 214, 160) if r.random() < .8 else (240, 130, 60), r.uniform(.9, 1.05))), "block/lab_keys")
    T = {"w": m("block/lab_casing"), "s": m("block/lab_screen"), "k": m("block/lab_keys"), "c": cobre, "a": ambar, "n": nacar, "l": m("block/jar_liquid"), "g": m("block/rift_cell_glass"), "e": m("block/embryo_1"), "o": m("block/amber_glass"), "particle": m("block/lab_casing")}
    def maquina(n, abajo, arriba, tex=None):
        for mitad, e in (("lower", abajo), ("upper", arriba)): js(A / f"models/block/{n}_{mitad}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:translucent", "textures": {**T, **(tex or {})}, "elements": e})
        estado(n, {f"half={h}": {"model": m(f"block/{n}_{h}")} for h in ("lower", "upper")})
    # Computadora: gabinete ancho, teclado, pantalla ámbar panzona y el tambor de las muestras arriba.
    maquina("lab_computer", [cubo([1, 0, 0], [13, 11, 16], "#w"), cubo([13, 8, 1], [16, 10, 15], "#w"), cubo([13, 10, 2], [15.6, 10.6, 14], "#k"), cubo([1, 11, 0], [13, 12, 16], "#c"), *[cubo([13, y, 2], [13.3, y + 1, 10], "#c", ("east", "up", "down")) for y in (2, 4, 6)], cubo([13, 2, 12], [13.4, 6, 14], "#a", ("east",), **luz), cubo([1, 12, 1], [12, 16, 15], "#w")],
        [cubo([1, 0, 1], [12, 9, 15], "#w"), {**cubo([12, 0, 2], [13, 8.4, 14], "#s", ("east",)), **luz, "faces": {"east": {"texture": "#s", "uv": [0, 0, 16, 16]}}}, cubo([12, 8.4, 1], [13.4, 9.4, 15], "#c"), cubo([12, -1, 1], [13.4, 0, 15], "#c"), cubo([3, 9, 3], [10, 10, 13], "#c"),
         *[{**cubo([4, 10, 4], [9, 15, 12], "#g", LADOS), "rotation": {"origin": [6.5, 12.5, 8], "axis": "z", "angle": a}} for a in (0, 45)], cubo([5.5, 11.5, 3], [7.5, 13.5, 13], "#a", **luz)])
    cria = lambda alto: [{"from": [3, alto, 8], "to": [13, alto + 11, 8], **luz, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": a}, "faces": {f: {"texture": "#e", "uv": [0, 0, 16, 16]} for f in ("north", "south")}} for a in (45, -45)]
    maquina("embryo_tube", [cubo([1, 0, 1], [15, 3, 15], "#c"), cubo([2, 3, 2], [14, 5, 14], "#w"), cubo([3.4, 5, 3.4], [12.6, 6, 12.6], "#a", ("up",), **luz), *cria(6), cubo([3.5, 5, 3.5], [12.5, 16, 12.5], "#o", LADOS, **luz), cubo([14, 3, 6], [15.4, 12, 10], "#c")],
        [cubo([3.5, 0, 3.5], [12.5, 9, 12.5], "#o", LADOS, **luz), cubo([2, 9, 2], [14, 11, 14], "#w"), cubo([1, 11, 1], [15, 13, 15], "#c"), cubo([6, 13, 6], [10, 16, 10], "#c")])
    maquina("centrifuge", [cubo([1, 0, 1], [15, 9, 15], "#w"), cubo([0, 9, 0], [16, 11, 16], "#c"), cubo([15, 3, 4], [15.4, 7, 9], "#s", ("east",), **luz), cubo([15, 3, 11], [15.6, 5, 13], "#a", ("east", "up"), **luz), cubo([7, 11, 7], [9, 16, 9], "#c")],
        [cubo([7, 0, 7], [9, 5, 9], "#c"), cubo([5.5, 3, 5.5], [10.5, 5, 10.5], "#c"), *[{**cubo([x, y0, z], [x + 2, y0 + 6, z + 2], "#l", **luz), "rotation": {"origin": [x + 1, y0 + 5, z + 1], "axis": e, "angle": a}} for x, y0, z, e, a in ((7, -2, 1.5, "x", 22.5), (7, -2, 12.5, "x", -22.5), (1.5, -2, 7, "z", -22.5), (12.5, -2, 7, "z", 22.5))],
         cubo([1.5, 3.4, 7.4], [14.5, 4.4, 8.6], "#c"), cubo([7.4, 3.4, 1.5], [8.6, 4.4, 14.5], "#c"), cubo([.6, -5, .6], [15.4, 7, 15.4], "#g", LADOS), cubo([.6, 7, .6], [15.4, 8, 15.4], "#g", ("up",))])
    # ---------- la galería ----------
    js(A / "models/block/showcase.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:translucent", "textures": {"c": cobre, "g": m("block/rift_cell_glass"), "a": ambar, "n": nacar, "particle": cobre}, "elements": [
        cubo([0, 0, 0], [16, 2, 16], "#c"), cubo([3, 2, 3], [13, 3, 13], "#n"), cubo([0, 14.4, 0], [16, 16, 16], "#c"), cubo([4, 14.2, 4], [12, 14.4, 12], "#a", ("down",), **luz), *[cubo([x, 2, z], [x + 1.2, 14.4, z + 1.2], "#c", LADOS) for x in (0, 14.8) for z in (0, 14.8)], cubo([.6, 2, .6], [15.4, 14.4, 15.4], "#g", LADOS)]}); estado("showcase")
    js(A / "models/block/collection_board.json", {"parent": "minecraft:block/block", "textures": {"c": cobre, "w": m("block/lepidodendron_planks"), "p": m("block/log_page"), "a": ambar, "particle": m("block/lepidodendron_planks")}, "elements": [
        cubo([3, 0, 3], [13, 2, 13], "#c"), cubo([6, 2, 6], [10, 11, 10], "#w"), cubo([1.5, 11, 1.5], [14.5, 13, 14.5], "#w", rotation={"origin": [8, 12, 8], "axis": "x", "angle": 22.5}), cubo([3, 13, 3], [13, 13.4, 13], "#p", rotation={"origin": [8, 12, 8], "axis": "x", "angle": 22.5}), cubo([12.5, 13, 1], [14.5, 16, 3], "#a", **luz)]}); estado("collection_board")
    # ---------- objetos ----------
    def teñir(origen, destino):
        im = Image.open(A / f"textures/{origen}.png").convert("RGBA")
        for x in range(im.width):
            for y in range(im.height):
                R, G_, B, a = im.getpixel((x, y))
                if a: k = (R * .5 + G_ * .35 + B * .15) / 190; im.putpixel((x, y), (*(int(v) for v in mez((20, 18, 28), (128, 138, 172), k ** 1.35)), a))
        save(im, destino)
    for p in ("helmet", "chestplate", "leggings", "boots"):
        teñir(f"item/chitin_{p}", f"item/black_chitin_{p}"); js(A / f"models/item/black_chitin_{p}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"item/black_chitin_{p}")}})
    for c in (1, 2): teñir(f"models/armor/chitin_layer_{c}", f"models/armor/black_chitin_layer_{c}")
    def dibujo(n, puntos, mano="generated"):
        im = Image.new("RGBA", (16, 16))
        for (x, y), c in puntos.items():
            if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), (*por(c, r.uniform(.96, 1.04)), 255))
        save(im, f"item/{n}"); js(A / f"models/item/{n}.json", {"parent": f"minecraft:item/{mano}", "textures": {"layer0": m(f"item/{n}")}})
    d = {}
    for i in range(10): d[(2 + i, 13 - i)] = (120, 84, 54); d[(3 + i, 13 - i)] = (84, 56, 38)
    CABEZA = {(5, 2): 0, (6, 1): 0, (7, 1): 1, (8, 1): 1, (9, 1): 1, (10, 2): 1, (11, 3): 1, (12, 4): 1, (13, 5): 1, (14, 6): 1, (14, 7): 1, (14, 8): 1, (14, 9): 0, (13, 10): 0, (6, 2): 1, (7, 2): 1, (8, 2): 2, (9, 2): 2, (9, 3): 2, (10, 3): 1, (11, 4): 1, (12, 5): 1, (13, 6): 1, (13, 7): 2, (13, 8): 2, (12, 6): 2, (13, 9): 1, (10, 4): 2, (11, 5): 2, (4, 3): 0, (12, 11): 0}
    for q, t in CABEZA.items(): d[q] = ((92, 48, 32), (214, 142, 86), (150, 82, 46))[t]
    for q in ((9, 5), (10, 6)): d[q] = (198, 122, 78)
    dibujo("chitin_pickaxe", d, "handheld")
    teñir("item/chitin_spear", "item/black_chitin_spear"); teñir("item/chitin_pickaxe", "item/black_chitin_pickaxe")
    for n in ("spear", "pickaxe"): js(A / f"models/item/black_chitin_{n}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": m(f"item/black_chitin_{n}")}})
    teñir("item/chitin", "item/black_chitin"); js(A / "models/item/black_chitin.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/black_chitin")}})
    def lingote(claro, medio, oscuro, manchas=()):
        d = {}
        for y in range(5, 13):
            for x in range(16):
                a, b = 5 - (y - 5) * .5, 14 - max(0, (y - 9)) * .4
                if a <= x <= b: d[(x, y)] = claro if y < 7 else medio if y < 10 else oscuro
                if a <= x < a + 1 or b - 1 < x <= b or y in (5, 12): d[(x, y)] = por(oscuro, .7) if a <= x <= b else d.get((x, y), None) or por(oscuro, .7)
        d = {q: c for q, c in d.items() if 5 - (q[1] - 5) * .5 <= q[0] <= 14 - max(0, (q[1] - 9)) * .4}
        for q in list(d):
            if manchas and r.random() < .5: d[q] = r.choice(manchas)
        return d
    dibujo("steel_ingot", lingote((206, 218, 232), (142, 158, 180), (86, 98, 122))); dibujo("rusted_iron", lingote((190, 140, 110), (150, 92, 62), (96, 56, 42), ((186, 92, 40), (142, 62, 30), (112, 48, 28))))
    # ---------- etiquetas ----------
    B = DATA.parent / "minecraft/tags/item"
    def sumar(ruta, nuevos):
        t = json.loads(ruta.read_text()) if ruta.exists() else {"values": []}; t["values"] += [n for n in nuevos if n not in t["values"]]; js(ruta, t)
    for p, e in (("helmet", "head"), ("chestplate", "chest"), ("leggings", "leg"), ("boots", "foot")): sumar(B / f"{e}_armor.json", [m(f"black_chitin_{p}")])
    sumar(B / "swords.json", [m("black_chitin_spear")]); js(B / "pickaxes.json", {"values": [m("chitin_pickaxe"), m("black_chitin_pickaxe")]})
    js(DATA / "tags/item/mines_anthracite.json", {"values": [m("chitin_pickaxe"), m("black_chitin_pickaxe")]})
    MC = [f"minecraft:iron_{n}" for n in ("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots", "ingot", "nugget", "block")] + [f"minecraft:chainmail_{n}" for n in ("helmet", "chestplate", "leggings", "boots")] + ["minecraft:shears"]
    js(DATA / "tags/item/rusts.json", {"values": MC})
