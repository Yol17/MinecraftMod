"""Los eventos del mundo (paquete event): el agua de la crecida, lo que deja en el barro, el tronco herido por el rayo, las huevas y los textos.
Lo llama generar_recursos.py, antes de objetos.py."""
import json, random
from PIL import Image

OPCIONES = {"quake_shake": ("Shake the camera in earthquakes", "Sacudir la cámara en los temblores")}
TEXTOS = {
"block.flood_water": ("Flood Water", "Agua de la crecida"), "block.flood_find": ("Flood Mud", "Barro de la crecida"),
"block.resin_scar": ("Lightning-scarred Log", "Tronco herido por el rayo"), "block.amphibian_eggs": ("Amphibian Spawn", "Huevas de anfibio"),
"item.amphibian_eggs": ("Amphibian Spawn", "Huevas de anfibio"),
"message.event_started": ("Started: %s", "Empezó: %s"), "message.event_stopped": ("The event was cut short", "Se cortó el evento"),
"message.event_none": ("Nothing is happening right now", "Ahora no está pasando nada"), "message.event_busy": ("Something is already happening. Stop it with /finalera evento cortar", "Ya está pasando algo. Cortalo con /finalera evento cortar"),
"message.event_no_place": ("There is no good place around here. Try a few blocks away", "Por acá no hay lugar para eso. Probá unos bloques más allá"),
"message.event_wrong_era": ("That only happens %s million years ago", "Eso solo pasa hace %s millones de años"),
"screen.hint.event": ("Something that happens every now and then. You have to live through it.", "Algo que pasa cada tanto. Hay que vivirlo para anotarlo."),
"notebook.giant_storm": ("Giant storm", "Tormenta gigante"),
"notebook.giant_storm.text": ("Silence and a green sky come first: that is the time to run to a cave or a hollow trunk. Lightning sparks before it strikes. Later, look for burnt trees: amber and resin show on the bark.",
    "Primero silencio y cielo verde: ahí hay que correr a una cueva o a un tronco hueco. Antes de cada rayo, el suelo chispea. Después, buscar los árboles quemados: tienen ámbar y resina a la vista."),
"notebook.rising_water": ("Flood", "Crecida"),
"notebook.rising_water.text": ("After the big storm the water rises two blocks, and the hunters come in with it. Wait on high ground. When it drops, check the mud: it leaves fossils, amber and fish.",
    "Después de la tormenta grande el agua sube dos bloques, y con ella entran los cazadores. Conviene esperar en lo alto. Cuando baja, revisar el barro: deja fósiles, ámbar y peces."),
"notebook.earthquake": ("Earthquake", "Temblor"),
"notebook.earthquake.text": ("The animals get restless and the ground growls. Stay away from walls and cave roofs: dust falls before the rocks. The crack has ores and lasts four minutes. When it creaks, get out.",
    "Los animales se inquietan y el suelo gruñe. Lejos de paredes y techos de cueva: antes de las piedras cae polvo. La grieta tiene minerales y dura cuatro minutos. Cuando cruje, hay que salir."),
"notebook.amphibian_night": ("Night of the amphibians", "Noche de los anfibios"),
"notebook.amphibian_night.text": ("If a choir grows at dusk after the rain, dozens come down to a lagoon that night, with hunters behind. They leave spawn in the water, easy to gather. At dawn they are gone.",
    "Si al atardecer, después de llover, crece un coro, esa noche bajan de a decenas a una laguna, con cazadores atrás. Dejan huevas en el agua, que se juntan con la mano. Al amanecer no queda nadie."),
"notebook.dry_storm": ("Dry storm", "Tormenta seca"),
"notebook.dry_storm.text": ("Brown sky and lightning without rain. The smoke shows where the fire comes from. Follow the animals: they all run to water, and even the hunters ignore you. Later: charcoal, sprouts and fossils.",
    "Cielo marrón y rayos sin lluvia. El humo muestra de dónde viene el fuego. Seguir a los animales: corren todos al agua y ni los cazadores atacan. Después quedan carbón, brotes y fósiles."),
"notebook.last_pool": ("The last pool", "El último charco"),
"notebook.last_pool.text": ("With the drought they all walk to the same pool and drink without fighting. The best moment to take blood with the dart. But a big hunter always comes: when it roars, leave before the stampede.",
    "Con la sequía van todos al mismo charco y toman sin pelearse. Es el mejor momento para sacar sangre con el dardo. Pero siempre llega un cazador grande: cuando ruge, hay que irse."),
}


def generar(g):
    g = type("G", (), g)
    js, m, r = g.js, lambda n: f"{g.MOD}:{n}", random.Random(57)
    abre = lambda n: Image.open(g.ASSETS / f"textures/{n}.png").convert("RGBA")
    # ---------- crecida ----------
    js(g.ASSETS / "blockstates/flood_water.json", {"variants": {"": {"model": "minecraft:block/water"}}})
    caras = lambda t, arriba=True: {c: {"texture": t} for c in ("north", "south", "east", "west") + (("up",) if arriba else ())}
    cosas = {"fossil": m("item/perfect_fossil"), "amber": m("item/amber"), "fish": "minecraft:item/cod"}
    for n, t in cosas.items():
        # Un montón de barro en dos escalones y la cosa clavada, inclinada.
        plano = lambda y: {"from": [3, 1, 8], "to": [13, 11, 8], "rotation": {"origin": [8, 2, 8], "axis": "y", "angle": y},
                           "shade": False, "faces": {c: {"texture": "#cosa", "uv": [0, 0, 16, 16]} for c in ("north", "south")}}
        js(g.ASSETS / f"models/block/flood_find_{n}.json", {"render_type": "minecraft:cutout", "textures": {"particle": "minecraft:block/mud", "barro": "minecraft:block/mud", "cosa": t}, "elements": [
            {"from": [1, 0, 2], "to": [15, 1.5, 14], "faces": caras("#barro")}, {"from": [3, 1.5, 3.5], "to": [13, 3, 12.5], "faces": caras("#barro")}, plano(22.5), plano(-45)]})
    js(g.ASSETS / "blockstates/flood_find.json", {"variants": {f"find={n}": [{"model": m(f"block/flood_find_{n}"), "y": a} for a in (0, 90, 180, 270)] for n in cosas}})
    solo = lambda n: {"condition": "minecraft:block_state_property", "block": m("flood_find"), "properties": {"find": n}}
    pila = lambda item, a, b, n: {"rolls": 1, "conditions": [solo(n)], "entries": [{"type": "minecraft:item", "name": item, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]}]}
    js(g.DATA / "loot_table/blocks/flood_find.json", {"type": "minecraft:block", "pools": [pila(m("perfect_fossil"), 1, 1, "fossil"), pila(m("amber"), 1, 3, "amber"), pila("minecraft:cod", 1, 3, "fish")]})
    # ---------- tronco herido ----------
    lado = abre("block/charred_log")
    AMB = [(122, 52, 10), (186, 92, 16), (232, 142, 34), (255, 196, 84), (255, 236, 168)]
    for x0, y0, largo in ((4, 1, 9), (5, 3, 11), (10, 5, 8), (11, 2, 6)):
        x = x0
        for i in range(largo):
            y = y0 + i
            if y > 15: break
            k = 3 if i in (1, 2) else 2 if i < largo - 2 else 1
            lado.putpixel((x, y), AMB[min(4, k + (r.random() < .25))] + (255,))
            if i % 3 == 0 and x + 1 < 16: lado.putpixel((x + 1, y), AMB[k - 1] + (255,))
            if r.random() < .18: x = max(1, min(14, x + r.choice((-1, 1))))
        # La gota de la punta
        for dx, dy, c in ((0, 0, 3), (1, 0, 2), (0, 1, 2), (1, 1, 1), (0, -1, 4)):
            if 0 <= x + dx < 16 and 0 <= y0 + largo - 1 + dy < 16: lado.putpixel((x + dx, y0 + largo - 1 + dy), AMB[c] + (255,))
    g.save(lado, "block/resin_scar")
    js(g.ASSETS / "models/block/resin_scar.json", {"parent": "minecraft:block/cube_column", "textures": {"end": m("block/charred_log_top"), "side": m("block/resin_scar")}})
    js(g.ASSETS / "blockstates/resin_scar.json", {"variants": {"axis=y": {"model": m("block/resin_scar")}, "axis=x": {"model": m("block/resin_scar"), "x": 90, "y": 90}, "axis=z": {"model": m("block/resin_scar"), "x": 90}}})
    js(g.ASSETS / "models/item/resin_scar.json", {"parent": m("block/resin_scar")})
    js(g.DATA / "loot_table/blocks/resin_scar.json", {"type": "minecraft:block", "pools": [g.entrega(m("charred_log"), g.sobrevive), g.entrega(m("amber"), g.sobrevive), g.entrega(m("resin"), g.sobrevive)]})
    for t in ("logs", "logs_that_burn", "mineable/axe"):
        p = g.RES / f"data/minecraft/tags/block/{t}.json"; d = json.loads(p.read_text())
        if m("resin_scar") not in d["values"]: d["values"].append(m("resin_scar"))
        js(p, d)
    # ---------- huevas: gelatina con un punto oscuro en cada una ----------
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            cx, cy = (x // 4) * 4 + 1.5, (y // 4) * 4 + 1.5
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** .5
            c = (34, 38, 30) if d < .8 else (196, 210, 168) if d < 1.7 else (150, 172, 132)
            k = r.uniform(.94, 1.06) + (.12 if (x % 4, y % 4) == (0, 0) else 0)
            im.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
    g.save(im, "block/amphibian_eggs")
    bolas = ((3, 9, 3, 5), (8, 8, 2, 6), (2, 8, 8, 5), (7, 10, 8, 5), (11, 9, 9, 4), (5, 7, 5, 6), (9, 7, 11, 4), (12, 11, 5, 3))
    js(g.ASSETS / "models/block/amphibian_eggs.json", {"render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"particle": m("block/amphibian_eggs"), "t": m("block/amphibian_eggs")},
        "elements": [{"from": [x, y, z], "to": [x + a, y + a, z + a], "faces": {c: {"texture": "#t", "uv": [4 * (i % 2), 4 * (i % 3), 4 * (i % 2) + 2 * ((a + 1) // 2), 4 * (i % 3) + 2 * ((a + 1) // 2)]} for c in ("north", "south", "east", "west", "up", "down")}} for i, (x, y, z, a) in enumerate(bolas)]})
    js(g.ASSETS / "blockstates/amphibian_eggs.json", {"variants": {"": [{"model": m("block/amphibian_eggs"), "y": a} for a in (0, 90, 180, 270)]}})
    js(g.DATA / "loot_table/blocks/amphibian_eggs.json", {"type": "minecraft:block", "pools": [g.entrega(m("amphibian_eggs"), g.sobrevive)]})
    js(g.ASSETS / "models/item/amphibian_eggs.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/amphibian_eggs")}})
