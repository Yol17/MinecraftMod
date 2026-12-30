"""Lo que las peleas de los titanes necesitan además de los modelos (que están en titanes.py): su fuego, la grieta, la placa y los textos.
Lo llama generar_recursos.py."""
import math, random
from PIL import Image

TEXTOS = {
"entity.titan_arthropleura": ("Titan Arthropleura", "Arthropleura titán"), "boss.titan_arthropleura": ("Titan Arthropleura", "Arthropleura titán"),
"block.titan_fire": ("Titan Embers", "Brasas de titán"), "block.titan_rift": ("Titan Rift", "Grieta de titán"),
"item.arthropleura_plate": ("Titan Arthropleura Plate", "Placa de Arthropleura titán"),
"message.titan_bounce_crust": ("It bounces off! The coal crust has to come off first.", "¡Rebota! Primero hay que sacarle las costras."),
"message.titan_bounce_glow": ("It bounces off! Hit what glows, when it shows it.", "¡Rebota! Pegale a lo que brilla, cuando lo muestre."),
"message.titan_open": ("It is dizzy: hit the glowing belly!", "Quedó mareado: ¡pegale en la panza encendida!"),
"message.titan_rift_waits": ("The rift is not going anywhere. Amber can catch it.", "La grieta no se va a ir. Se atrapa con ámbar."),
"message.titan_rift_caught": ("The titan's rift is caught in amber: %s of 3 from the Carboniferous", "La grieta del titán quedó en el ámbar: %s de 3 del Carbonífero"),
"message.titan_rifts_done": ("The three rifts of the Carboniferous are caught: the way to the Triassic is open", "Ya están las tres grietas del Carbonífero: se abrió el camino al Triásico"),
"message.titan_rifts_missing": ("The Triassic is closed: %s of 3 titan rifts", "El Triásico sigue cerrado: %s de 3 grietas de titán"),
"message.titan_not_yet": ("That fight is not made yet", "Esa pelea todavía no está hecha"),
"message.titan_no_room": ("There is no free space above for the test arena", "No hay lugar libre arriba para el campo de prueba"),
"message.titan_none": ("There is no titan or test arena here", "No hay ningún titán ni campo de prueba acá"),
"message.titan_ready": ("Test arena ready. /finalera titan equipo gives gear, fase 1-3 skips ahead, borrar removes it and takes you back.",
    "Campo de prueba listo. /finalera titan equipo te da equipo, fase 1 a 3 adelanta la pelea, y borrar lo saca y te devuelve."),
}
OPCIONES = {
"section.finalera.titanes.toml": ("Titans", "Titanes"), "section.finalera.titanes.toml.title": ("Final Era: titans", "Final Era: titanes"),
"comun": ("All titans", "Todos los titanes"), "arthropleura": ("Arthropleura", "Arthropleura"),
"vida_por_jugador": ("Extra health per player", "Vida extra por jugador"), "espera_sin_nadie": ("Wait when left alone", "Espera cuando queda solo"), "se_despierta_a": ("Wake distance", "Se despierta a"),
"pide_grietas": ("The Triassic needs the rifts", "El Triásico pide las grietas"), "vida": ("Health", "Vida"), "golpe": ("Hit damage", "Daño del golpe"), "golpe_rodando": ("Rolling damage", "Daño de la rueda"),
"fuego": ("Fire damage", "Daño del fuego"), "costras_fase_2": ("Crusts for phase 2", "Costras para la fase 2"), "costras_por_gas": ("Crusts per gas bottle", "Costras por frasco de gas"),
"aviso_embestida": ("Charge warning", "Aviso de la embestida"), "velocidad_embestida": ("Charge speed", "Velocidad de la embestida"), "aturdido": ("Stun time", "Tiempo aturdido"),
"velocidad_enterrado": ("Burrowing speed", "Velocidad enterrado"), "aviso_salida": ("Eruption warning", "Aviso de la salida"), "aviso_rueda": ("Curl warning", "Aviso de la rueda"),
"velocidad_rueda": ("Rolling speed", "Velocidad de la rueda"), "tiempo_rueda": ("Rolling time", "Tiempo rodando"), "mareado": ("Dizzy time", "Tiempo mareado"),
"mareado_por_tronco": ("Dizzy time after a trunk", "Tiempo mareado por un tronco"), "dura_el_fuego": ("Fire lasts", "Dura el fuego"),
}


def generar(g):
    g = type("G", (), g); js, m, r = g.js, lambda n: f"{g.MOD}:{n}", random.Random(310)
    # Brasas: una lámina con carbones encendidos sueltos, que laten.
    puntos = [(r.uniform(0, 16), r.uniform(0, 16), r.uniform(.8, 2.2), r.uniform(0, math.tau)) for _ in range(15)]
    im = Image.new("RGBA", (16, 64))
    for f in range(4):
        for y in range(16):
            for x in range(16):
                k = max(((1 - math.dist((x + .5, y + .5), (a, b)) / t) * (.75 + .25 * math.sin(f * math.pi / 2 + q)) for a, b, t, q in puntos), default=0)
                if k > .5: c = (255, 224, 120, 255)
                elif k > .25: c = (255, 142, 40, 255)
                elif k > .02: c = (190, 56, 22, 255)
                elif k > -.35 and (x * 7 + y * 5) % 3: c = (44, 30, 30, 255)
                else: continue
                im.putpixel((x, y + f * 16), c)
    g.save(im, "block/titan_embers"); js(g.ASSETS / "textures/block/titan_embers.png.mcmeta", {"animation": {"frametime": 6, "interpolate": True}})
    js(g.ASSETS / "models/block/titan_embers.json", {"render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"particle": m("block/titan_embers"), "all": m("block/titan_embers")},
        "elements": [{"from": [0, .3, 0], "to": [16, .3, 16], "shade": False, "faces": {c: {"uv": [0, 0, 16, 16], "texture": "#all"} for c in ("up", "down")}}]})
    usa = lambda *ps, **giro: [{"model": m(f"block/wildfire_{p}{i}"), **giro} for p in ps for i in (0, 1)]      # las mismas llamas que el fuego que avanza
    js(g.ASSETS / "blockstates/titan_fire.json", {"multipart": [{"apply": {"model": m("block/titan_embers")}}, {"when": {"tall": "true"}, "apply": usa("floor")},
        *({"when": {"tall": "true"}, "apply": usa("side", "side_alt", **({"y": a} if a else {}))} for a in (0, 90, 180, 270))]})
    # La grieta usa por ahora el dibujo de la de siempre.
    js(g.ASSETS / "blockstates/titan_rift.json", {"variants": {"": {"model": m("block/rift")}}})
    # La placa: curva, oscura, con el borde encendido.
    p = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            u, v = (x - 7.5) / 7.5, (y - 8) / 6.5; alto = 1 - .55 * u * u
            if abs(u) > .98 or not -alto * .95 < v < alto * .62: continue
            borde = v > alto * .62 - .22 or v < -alto * .95 + .16 or abs(u) > .86
            grieta = abs(math.sin(x * 1.1 + y * .7) * 2.2 + (y - 7.5)) < .55 and abs(u) < .75
            c = (255, 176, 62) if grieta and (x + y) % 3 else (214, 84, 28) if grieta else (30, 20, 24) if borde else (108, 52, 38) if v < -.25 + .1 * math.sin(x) else (74, 34, 30)
            p.putpixel((x, y), (*(max(0, min(255, int(w * (1 if grieta else r.uniform(.9, 1.12))))) for w in c), 255))
    g.save(p, "item/arthropleura_plate"); js(g.ASSETS / "models/item/arthropleura_plate.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/arthropleura_plate")}})
    # Cuenta como llama abierta: también prende el gas de las cuevas.
    import json
    q = g.DATA / "tags/block/open_flames.json"; t = json.loads(q.read_text())
    if m("titan_fire") not in t["values"]: t["values"].append(m("titan_fire")); js(q, t)
