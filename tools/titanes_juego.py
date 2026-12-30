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
"entity.titan_meganeura": ("Titan Meganeura", "Meganeura titán"), "boss.titan_meganeura": ("Titan Meganeura", "Meganeura titán"),
"item.meganeura_wing": ("Titan Meganeura Wing", "Ala de Meganeura titán"), "item.glider": ("Meganeura Glider", "Planeador de Meganeura"),
"tooltip.glider": ("Hold it in either hand to glide where you look. Sneak to close it.", "Con él en la mano planeás hacia donde mirás. Agachate para cerrarlo."),
"craft.glider": ("In your hand, you glide instead of falling.", "En la mano, planeás en vez de caer."),
"message.titan_sky_wait": ("Out of reach! Wait until it lands to rest.", "¡Volando no le entra! Esperá a que se pose a descansar."),
"message.titan_sky_lure": ("Out of reach! Make the lightning do it.", "¡Volando no le entra! Que la baje un rayo."),
"message.titan_sky_hook": ("Hook onto it and hit it from above!", "¡Enganchate a ella y pegale desde arriba!"),
"message.titan_sky_storm": ("The storm answers: lightning is coming to the tips of the tree.", "La tormenta le responde: van a caer rayos en las puntas del árbol."),
"message.titan_sky_tip": ("A tip lights up! Draw it there and get away in time.", "¡Se encendió una punta! Atraela hasta ahí y corréte a tiempo."),
"message.titan_sky_struck": ("The lightning brought it down: go after it!", "¡El rayo la bajó! Andá a buscarla."),
"message.titan_sky_rests": ("It has landed to rest: hit it!", "Se posó a descansar: ¡pegale!"),
"message.titan_sky_crouch": ("It's raising its wings! Crouch against the wind.", "¡Levanta las alas! Agachate para aguantar el viento."),
"message.titan_sky_grab": ("Now it wants to carry you off.", "Ahora te quiere llevar por el aire."),
"message.titan_sky_carried": ("It's lifting you! Use the hook to climb onto its back.", "¡Te levanta! Usá el gancho para pasarte a su lomo."),
"message.titan_sky_mounted": ("You're on its back: hit it!", "Estás en su lomo: ¡pegale!"),
"message.titan_sky_grip": ("It's going to buck! Hold the hook down.", "¡Va a corcovear! Mantené apretado el gancho."),
"message.titan_sky_hit": ("It calmed down: hit it!", "Se calmó: ¡pegale!"),
"message.titan_sky_thrown": ("It threw you off!", "¡Te tiró!"),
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
"pide_las_tres_grietas": ("The Triassic needs the rifts", "El Triásico pide las grietas"), "vida": ("Health", "Vida"), "golpe": ("Hit damage", "Daño del golpe"), "golpe_rodando": ("Rolling damage", "Daño de la rueda"),
"fuego": ("Fire damage", "Daño del fuego"), "costras_fase_2": ("Crusts for phase 2", "Costras para la fase 2"), "costras_por_gas": ("Crusts per gas bottle", "Costras por frasco de gas"),
"aviso_embestida": ("Charge warning", "Aviso de la embestida"), "velocidad_embestida": ("Charge speed", "Velocidad de la embestida"), "aturdido": ("Stun time", "Tiempo aturdido"),
"velocidad_enterrado": ("Burrowing speed", "Velocidad enterrado"), "aviso_salida": ("Eruption warning", "Aviso de la salida"), "aviso_rueda": ("Curl warning", "Aviso de la rueda"),
"velocidad_rueda": ("Rolling speed", "Velocidad de la rueda"), "tiempo_rueda": ("Rolling time", "Tiempo rodando"), "mareado": ("Dizzy time", "Tiempo mareado"),
"mareado_por_tronco": ("Dizzy time after a trunk", "Tiempo mareado por un tronco"), "dura_el_fuego": ("Fire lasts", "Dura el fuego"),
"pholiderpeton": ("Pholiderpeton", "Pholiderpeton"), "golpe_en_el_fondo": ("Damage while held", "Daño mientras te tiene"), "golpes_para_soltarse": ("Hits to break free", "Golpes para soltarse"),
"aviso_mordisco": ("Bite warning", "Aviso del mordisco"), "descanso_mordisco": ("Rest between bites", "Descanso entre mordiscos"), "velocidad_en_el_barro": ("Speed in mud", "Velocidad en el barro"),
"velocidad_en_tierra": ("Speed on land", "Velocidad en tierra"), "tiempo_en_tierra": ("Time on land", "Tiempo en tierra"), "sin_hambre": ("Time without hunger", "Tiempo sin hambre"),
"desconfia_a": ("Suspicion distance", "Distancia a la que desconfía"), "alcance_del_gas": ("Reach of the gas", "Alcance del gas"), "panza_arriba": ("Time belly up", "Tiempo panza arriba"), "crece_por_tick": ("Lagoon growth", "Crecida de la laguna"),
"meganeura": ("Meganeura", "Meganeura"), "viento": ("Wind strength", "Fuerza del viento"), "velocidad_volando": ("Flying speed", "Velocidad volando"), "velocidad_pasada": ("Dive speed", "Velocidad de la pasada"),
"vueltas": ("Time circling", "Tiempo dando vueltas"), "aviso_pasada": ("Dive warning", "Aviso de la pasada"), "descanso_posada": ("Time landed", "Tiempo posada"), "aviso_rayo": ("Lightning warning", "Aviso del rayo"),
"golpe_rayo": ("Lightning damage", "Daño del rayo"), "alcance_rayo": ("Lightning reach (player)", "Alcance del rayo (jugador)"), "alcance_rayo_titan": ("Lightning reach (titan)", "Alcance del rayo (titán)"),
"aturdida": ("Stunned time", "Tiempo aturdida"), "caida": ("Most a fall can hurt", "Lo máximo que lastima caerse"), "entre_corcoveos": ("Time between bucks", "Tiempo entre corcoveos"),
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
    # Ala de Meganeura: larga, transparente, con venas de ámbar que se encienden.
    def ala(x, y, w, h):
        u, v = x / w, y / h * 2 - 1; ancho = .95 * math.sin(math.pi * min(1, .08 + u * .97)) ** .5 * (1 - .25 * u)
        if abs(v) > ancho: return None
        borde = abs(v) > ancho - 2.2 / h * 1.2; vena = abs(v + .35 - u * .2) < 1.3 / h or abs(v - .2 + u * .25) < 1.3 / h or int(x + abs(y - h / 2) * .6) % 6 == 0
        return (92, 52, 26, 255) if borde else (255, 176, 62, 255) if vena and (int(x) * 7 + int(y)) % 5 else (196, 104, 40, 255) if vena else (226, 206, 160, 120)
    p = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            a, b = (x + 15 - y) / 30 * 16, (x - (15 - y)) * .5 + 3.5; q = ala(a, b, 16, 7) if 0 <= b < 7 else None
            if q: p.putpixel((x, y), q)
    g.save(p, "item/meganeura_wing"); js(g.ASSETS / "models/item/meganeura_wing.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/meganeura_wing")}})
    # El planeador abierto lo dibuja GliderClient arriba de la cabeza; en la mano, de afuera, no se ve.
    # El planeador: cuatro alas sobre un armazón de quitina. En la mano es un modelo; en el inventario, un dibujo.
    p = Image.new("RGBA", (64, 32))
    for y in range(24):
        for x in range(64):
            q = ala(x, y, 64, 24)
            if q: p.putpixel((x, y), q)
    for y in range(24, 32):
        for x in range(64): p.putpixel((x, y), (*(int(w * r.uniform(.9, 1.1)) for w in (74, 38, 32)), 255))
    g.save(p, "item/glider_wings")
    p = Image.new("RGBA", (16, 16))
    for lado in (-1, 1):
        for y in range(16):
            for x in range(16):
                a = lado * (x - 7.5)
                for base, alto, inc in ((5, 5, -.35), (10, 4, .3)):
                    q = ala(a * 2, (y - base - inc * a * .5) * 1 + alto / 2, 16, alto) if a > 0 else None
                    if q and 0 <= (y - base - inc * a * .5) + alto / 2 < alto: p.putpixel((x, y), q)
    for y in range(2, 14):
        for x in (7, 8): p.putpixel((x, y), (74, 38, 32, 255) if y % 3 else (40, 22, 22, 255))
    g.save(p, "item/glider")
    cara = lambda uv: {"uv": uv, "texture": "#a"}
    alas = []
    for lado in (-1, 1):
        for z, ang, y in ((1, 8 * lado, 15.2), (9, -4 * lado, 14.6)):
            x0, x1 = (8, 32) if lado > 0 else (-16, 8); uv = [0, 0, 16, 12] if lado > 0 else [16, 0, 0, 12]
            alas.append({"from": [x0, y, z - 2], "to": [x1, y + .1, z + 7], "rotation": {"origin": [8, y, 8], "axis": "y", "angle": 22.5 * lado * (1 if z < 5 else -1) * .0}, "shade": False, "faces": {c: cara(uv) for c in ("up", "down")}})
    madera = lambda a, b: {"from": a, "to": b, "faces": {c: cara([0, 12.5, 8, 15.5]) for c in ("north", "south", "east", "west", "up", "down")}}
    arma = [madera([7.4, 14.2, -2], [8.6, 15.2, 17]), madera([4, 6, 7.4], [4.8, 14.6, 8.2]), madera([11.2, 6, 7.4], [12, 14.6, 8.2]), madera([3, 5.4, 7.2], [13, 6.4, 8.4])]
    fuera = lambda rot, tr, esc: {"rotation": rot, "translation": tr, "scale": [esc] * 3}
    js(g.ASSETS / "models/item/glider_open.json", {"render_type": "minecraft:translucent", "ambientocclusion": False, "textures": {"a": m("item/glider_wings"), "particle": m("item/glider_wings")}, "elements": alas + arma,
        "display": {"gui": fuera([80, 0, 0], [0, 0, 0], .34), "thirdperson_righthand": fuera([0, 0, 0], [0, 0, 0], .001), "thirdperson_lefthand": fuera([0, 0, 0], [0, 0, 0], .001), "firstperson_righthand": fuera([0, 0, 0], [-9, 5, -8], 1.3), "firstperson_lefthand": fuera([0, 0, 0], [-9, 5, -8], 1.3)}})
    js(g.ASSETS / "models/item/glider.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/glider")}, "overrides": [{"predicate": {m("gliding"): 1}, "model": m("item/glider_open")}]})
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
