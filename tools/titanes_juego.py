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
"entity.titan_pholiderpeton": ("Titan Pholiderpeton", "Pholiderpeton titán"), "boss.titan_pholiderpeton": ("Titan Pholiderpeton", "Pholiderpeton titán"),
"entity.gas_bottle": ("Bottle of Firedamp", "Frasco de gas"),
"block.swamp_mud": ("Liquid Mud", "Barro líquido"), "block.flood_mud": ("Risen Mud", "Barro crecido"), "item.pholiderpeton_hide": ("Titan Pholiderpeton Hide", "Cuero de Pholiderpeton titán"),
"tooltip.gas_bottle": ("Opens on a block, or can be thrown. In mud it sinks and bursts.", "Se destapa sobre un bloque, o se tira. En el barro se hunde y revienta."),
"item.mud_boots": ("Mud Boots", "Botas de barro"),
"tooltip.mud_boots": ("Walk on top of liquid mud and swim faster. Sneak to sink.", "Caminás arriba del barro líquido y nadás más rápido. Agachate para hundirte."),
"craft.mud_boots": ("You walk on top of liquid mud and swim faster. They still count as chitin.", "Caminás arriba del barro líquido y nadás más rápido. Siguen contando como quitina."),
"message.titan_bounce_mud": ("It bounces off! The mud protects it: get it out.", "¡Rebota! El barro lo protege: hay que sacarlo."),
"message.titan_mud_out": ("It came out for the meat: on land it is slow!", "Salió por la carne: ¡en tierra es lento!"),
"message.titan_mud_learned": ("It has learned: it won't touch the meat with you beside it.", "Aprendió: con vos al lado, la carne no la toca."),
"message.titan_mud_rises": ("The lagoon is rising!", "¡La laguna está creciendo!"), "message.titan_mud_stays": ("It won't come out for food any more. Something has to throw it out of the mud.", "Ya no sale por comida. Algo tiene que echarlo del barro."),
"message.titan_mud_grab": ("It's dragging you down! Hit it or use the hook.", "¡Te lleva al fondo! Pegale o tirá el gancho."),
"message.titan_mud_deep": ("The burst only startled it: it is still fresh.", "El gas apenas lo asustó: todavía está entero."), "message.titan_mud_beached": ("It's belly up: hit it!", "Quedó panza arriba: ¡pegale!"),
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
"pholiderpeton": ("Pholiderpeton", "Pholiderpeton"), "golpe_en_el_fondo": ("Damage while held", "Daño mientras te tiene"), "golpes_para_soltarse": ("Hits to break free", "Golpes para soltarse"),
"aviso_mordisco": ("Bite warning", "Aviso del mordisco"), "descanso_mordisco": ("Rest between bites", "Descanso entre mordiscos"), "velocidad_en_el_barro": ("Speed in mud", "Velocidad en el barro"),
"velocidad_en_tierra": ("Speed on land", "Velocidad en tierra"), "tiempo_en_tierra": ("Time on land", "Tiempo en tierra"), "sin_hambre": ("Time without hunger", "Tiempo sin hambre"),
"desconfia_a": ("Suspicion distance", "Distancia a la que desconfía"), "alcance_del_gas": ("Reach of the gas", "Alcance del gas"), "panza_arriba": ("Time belly up", "Tiempo panza arriba"), "crece_por_tick": ("Lagoon growth", "Crecida de la laguna"),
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
    # Barro: vetas espesas que se mueven apenas.
    b = Image.new("RGBA", (16, 256))
    for f in range(16):
        for y in range(16):
            for x in range(16):
                a = f * math.tau / 16; q = math.tau / 16
                v = math.sin(x * q + 1.2 * math.sin(y * q + a)) + math.sin(y * 2 * q + 1.5 * math.sin(x * q - a)) * .7 + r.uniform(-.12, .12)
                c = (112, 82, 54) if v > 1.05 else (92, 66, 44) if v > .1 else (76, 54, 36) if v > -.9 else (60, 42, 30)
                b.putpixel((x, y + f * 16), (*c, 255))
    g.save(b, "block/swamp_mud_still"); js(g.ASSETS / "textures/block/swamp_mud_still.png.mcmeta", {"animation": {"frametime": 6, "interpolate": True}})
    for n in ("swamp_mud", "flood_mud"):
        js(g.ASSETS / f"models/block/{n}.json", {"textures": {"particle": m("block/swamp_mud_still")}}); js(g.ASSETS / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}})
    # Cuero: un pedazo irregular, mojado, con dos escudos de hueso.
    p = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            u, v = x - 7.5, y - 7.5; borde = 6.6 + 1.1 * math.sin(3 * math.atan2(v, u) + .6) - math.hypot(u * .92, v)
            if borde < 0: continue
            hueso = min(math.hypot(x - 6, y - 6), math.hypot(x - 10, y - 10)) < 1.7
            c = (190, 174, 122) if hueso else (44, 50, 34) if borde < 1 else (146, 156, 104) if (x + y) % 7 == 0 and v < 0 else (98, 104, 66) if (x * 3 + y * 5) % 4 else (72, 80, 52)
            p.putpixel((x, y), (*(max(0, min(255, int(w * r.uniform(.93, 1.08)))) for w in c), 255))
    g.save(p, "item/pholiderpeton_hide"); js(g.ASSETS / "models/item/pholiderpeton_hide.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/pholiderpeton_hide")}})
    # Botas de barro: cuero moteado, escudos de hueso en la punta y dedos anchos, como la pata del bicho.
    def cuero(x, y, hueso=False):
        c = (190, 174, 122) if hueso else (98, 104, 66) if (x * 3 + y * 5) % 4 else (146, 156, 104) if (x + y) % 7 == 0 else (72, 80, 52)
        return tuple(max(0, min(255, int(w * r.uniform(.93, 1.08)))) for w in c) + (255,)
    dib = ["................", "..####....####..", "..#oo#....#oo#..", "..#oo#....#oo#..", "..#oo#....#oo#..", "..#oo#....#oo#..", "..#oo##..##oo#..", "..#ooo#..#ooo#..",
           ".##ooo#..#ooo##.", ".#oohh#..#hhoo#.", "#ooohh#..#hhooo#", "#ooooo#..#ooooo#", "#o#o#o#..#o#o#o#", "################", "................", "................"]
    p = Image.new("RGBA", (16, 16))
    for y, fila in enumerate(dib):
        for x, q in enumerate(fila):
            if q != ".": p.putpixel((x, y), (40, 44, 30, 255) if q == "#" else cuero(x, y, q == "h"))
    g.save(p, "item/mud_boots"); js(g.ASSETS / "models/item/mud_boots.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/mud_boots")}})
    p = Image.new("RGBA", (64, 32))
    for y in range(24, 32):
        for x in range(16): p.putpixel((x, y), (40, 44, 30, 255) if y == 31 or y == 24 else cuero(x, y, 4 <= x < 8 and y in (28, 29)))
    for y in range(16, 20):
        for x in range(8, 12): p.putpixel((x, y), cuero(x, y))
    g.save(p, "models/armor/mud_boots")
    import json
    q = g.DATA.parent / "minecraft/tags/item/foot_armor.json"; t = json.loads(q.read_text())
    if m("mud_boots") not in t["values"]: t["values"].append(m("mud_boots")); js(q, t)
    # Cuenta como llama abierta: también prende el gas de las cuevas.
    import json
    q = g.DATA / "tags/block/open_flames.json"; t = json.loads(q.read_text())
    if m("titan_fire") not in t["values"]: t["values"].append(m("titan_fire")); js(q, t)
