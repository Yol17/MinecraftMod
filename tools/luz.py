"""La luz en movimiento: resina, palo quemado, antorchas del Carbonífero, receta del farol y etiquetas de llamas. Lo llama generar_recursos.py."""
import json
from PIL import Image

TEXTOS = {
"item.resin": ("Resin", "Resina"),
"block.burning_torch": ("Torch", "Antorcha"), "block.burning_wall_torch": ("Torch", "Antorcha"),
"block.burnt_torch": ("Burnt Stick", "Palo quemado"), "block.burnt_wall_torch": ("Burnt Stick", "Palo quemado"),
"notebook.sheet9": ("The fire", "El fuego"),
"notebook.sheet9.text": ("In the Carboniferous a torch lasts about five minutes. The air may have held more oxygen: today it is 21%%, back then an estimated 25 to 35%%. Nobody knows exactly. Keep it off wood and peat. Coal or tar relight the burnt stick.",
    "En el Carbonífero una antorcha dura unos cinco minutos. Quizás el aire tenía más oxígeno: hoy es 21%%; entonces, se estima, de 25 a 35%%. Nadie lo sabe con exactitud. Lejos de la madera y la turba. El palo quemado prende otra vez con carbón o brea."),
}
# La pantalla de opciones arma sus propias claves, sin el orden de las demás.
OPCIONES = {
"title": ("Final Era", "Final Era"),
"section.finalera.client.toml": ("Light", "Luz"), "section.finalera.client.toml.title": ("Final Era: light", "Final Era: luz"),
"moving_light": ("Moving light", "Luz en movimiento"),
"moving_light.tooltip": ("The amber lantern, and torches in the Carboniferous, light the way in the hand. Automatic: turns itself off if another dynamic lights mod is installed.",
    "El farol de ámbar, y las antorchas en el Carbonífero, alumbran en la mano. Automática: se apaga sola si hay otro mod de luces dinámicas instalado."),
"moving_light.auto": ("Automatic", "Automática"), "moving_light.on": ("Always", "Siempre"), "moving_light.off": ("Off", "Apagada"),
"others_distance": ("Other players: distance", "Otros jugadores: distancia"),
"others_distance.tooltip": ("How many blocks away the light carried by others is shown. 0 turns it off.", "Hasta cuántos bloques se ve la luz que llevan los demás. Con 0 se apaga."),
}
RESINA = """
................
.......11.......
.......12.......
......1231......
......1331......
.....123321.....
.....134321.....
....12443321....
....13433321....
....13333221....
....12333221....
.....122221.....
......1111......
................
................
................"""


def generar(g):
    g = type("G", (), g)
    js, save, m, r = g.js, g.save, lambda n: f"{g.MOD}:{n}", g.DATA.parent
    tonos = {".": (0, 0, 0, 0), "1": (132, 92, 28, 255), "2": (206, 158, 62, 255), "3": (238, 204, 112, 255), "4": (255, 244, 200, 255)}
    im = Image.new("RGBA", (16, 16))
    for y, fila in enumerate(RESINA.strip("\n").split("\n")):
        for x, c in enumerate(fila): im.putpixel((x, y), tonos[c])
    save(im, "item/resin")
    js(g.ASSETS / "models/item/resin.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/resin")}})
    # Palo quemado: carbón arriba, con una brasa que ya casi no se ve, y madera abajo.
    im = Image.new("RGBA", (16, 16))
    for y in range(6, 16):
        for x in (7, 8):
            c = (30, 27, 27) if y < 9 else (58, 42, 32) if y < 11 else (112, 82, 48)
            k = (1.0 if x == 7 else .78) * (1.12 if (y * 3 + x) % 4 == 0 else 1)
            im.putpixel((x, y), (*(int(v * k) for v in c), 255))
    im.putpixel((8, 7), (96, 44, 30, 255))
    save(im, "block/burnt_torch")
    js(g.ASSETS / "models/item/burnt_torch.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("block/burnt_torch")}})
    for n, dibujo in (("burning", "minecraft:block/torch"), ("burnt", m("block/burnt_torch"))):
        for pared in ("", "wall_"):
            b = f"{n}_{pared}torch"
            js(g.ASSETS / f"models/block/{b}.json", {"parent": f"minecraft:block/template_torch{'_wall' if pared else ''}", "render_type": "minecraft:cutout", "textures": {"torch": dibujo}})
            js(g.ASSETS / f"blockstates/{b}.json", {"variants": {f"facing={f}": {"model": m(f"block/{b}"), **({"y": a} if a else {})} for f, a in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}
                if pared else {"": {"model": m(f"block/{b}")}}})
            cae = lambda objeto: {"type": "minecraft:item", "name": objeto}
            # En el primer minuto se la puede levantar entera; después ya es un palo quemado.
            nueva = {"type": "minecraft:alternatives", "children": [{**cae("minecraft:torch"), "conditions": [{"condition": "minecraft:block_state_property", "block": m(b), "properties": {"age": {"min": "0", "max": "1"}}}]}, cae(m("burnt_torch"))]}
            js(g.DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [nueva if n == "burning" else cae(m("burnt_torch"))], "conditions": g.sobrevive}]})

    # ---------- de dónde salen los materiales en el Carbonífero ----------
    azar = lambda p: g.sobrevive + [{"condition": "minecraft:random_chance", "chance": p}]
    for b in ("cordaites_log", "cordaites_wood", "walchia_log", "walchia_wood"):
        js(g.DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [g.entrega(m(b), g.sobrevive), g.entrega(m("resin"), azar(.25))]})
    # El ámbar más viejo que se conoce apareció en carbón del Carbonífero. Igual de raro que en el sedimento.
    js(g.DATA / "loot_table/blocks/peat.json", {"type": "minecraft:block", "pools": [g.entrega(m("peat"), g.sobrevive), g.entrega(m("amber"), azar(.04))]})

    # ---------- recetas ----------
    js(g.DATA / "recipe/amber_lantern.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" C ", "CAC", " R "],
        "key": {"C": {"item": "minecraft:copper_ingot"}, "A": {"item": m("amber")}, "R": [{"item": m("resin")}, {"item": m("tar")}]}, "result": {"id": m("amber_lantern"), "count": 1}})
    for n, con, cuantas in (("coal", {"tag": "minecraft:coals"}, 4), ("tar", {"item": m("tar")}, 8)):
        js(g.DATA / f"recipe/torch_from_burnt_{n}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [con] + [{"item": m("burnt_torch")}] * cuantas, "result": {"id": "minecraft:torch", "count": cuantas}})

    # ---------- etiquetas ----------
    js(g.DATA / "tags/block/open_flames.json", {"values": ["#minecraft:fire", "#minecraft:campfires", "minecraft:lava"]
        + [f"minecraft:{n}" for n in ("torch", "wall_torch", "soul_torch", "soul_wall_torch")] + [m("burning_torch"), m("burning_wall_torch")]})
    js(g.DATA / "tags/item/open_flames.json", {"values": ["minecraft:torch", "minecraft:soul_torch"]})
    js(g.DATA / "tags/item/torch_fuel.json", {"values": ["#minecraft:coals", m("tar")]})
    js(g.DATA / "tags/block/torch_ignites.json", {"values": [f"#minecraft:{n}" for n in ("logs_that_burn", "planks", "wooden_stairs", "wooden_slabs", "wooden_fences", "fence_gates", "wooden_doors", "wooden_trapdoors")] + [m("peat")]})
