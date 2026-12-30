"""La concha del amonite por fuera y la ruina del presente: bloques, piezas, la grieta y sus textos. Lo llama generar_recursos.py.

Las formas y las texturas salen de amonite.py. Cada mundo usa una de las tres: ver Shell.java.
"""
import gzip, json, math, random
import numpy as np
from PIL import Image
import amonite

TEXTOS = {
"block.old_shell": ("Old Shell", "Concha vieja"), "block.weathered_shell": ("Weathered Shell", "Concha gastada"), "block.shell_seam": ("Shell Seam", "Costura de concha"),
"block.old_rib": ("Old Shell Rib", "Costilla de concha vieja"), "block.worn_rib": ("Worn Shell Rib", "Costilla de concha gastada"),
"block.mossy_old_shell": ("Mossy Old Shell", "Concha vieja con musgo"), "block.mossy_old_rib": ("Mossy Shell Rib", "Costilla de concha con musgo"),
"block.iridescent_shell": ("Iridescent Shell", "Concha irisada"), "block.dull_nacre": ("Dull Nacre", "Nácar opaco"), "block.shell_hollow": ("Shell Hollow", "Hueco de concha"),
"block.copper_hoop": ("Copper Hoop", "Aro de cobre"),
"block.glowing_seam_amber": ("Amber Seam", "Costura de ámbar"), "block.glowing_rib_amber": ("Amber-Veined Rib", "Costilla con vetas de ámbar"), "block.rift_glow_amber": ("Amber Glow", "Brillo de ámbar"),
"block.glowing_seam_ember": ("Ember Seam", "Costura de brasa"), "block.glowing_rib_ember": ("Ember-Veined Rib", "Costilla con vetas de brasa"), "block.rift_glow_ember": ("Ember Glow", "Brillo de brasa"),
"block.glowing_seam_storm": ("Storm Seam", "Costura de rayo"), "block.glowing_rib_storm": ("Storm-Veined Rib", "Costilla con vetas de rayo"), "block.rift_glow_storm": ("Storm Glow", "Brillo de rayo"),
"block.fossil_shell": ("Fossil Shell", "Concha de piedra"), "block.dark_fossil_shell": ("Dark Fossil Shell", "Concha de piedra oscura"), "block.fossil_seam": ("Fossil Seam", "Costura de piedra"),
"block.fossil_rib": ("Fossil Shell Rib", "Costilla de piedra"), "block.mossy_fossil_shell": ("Mossy Fossil Shell", "Concha de piedra con musgo"), "block.mossy_fossil_rib": ("Mossy Fossil Rib", "Costilla de piedra con musgo"),
"block.rift_tear": ("Rift", "Grieta"),
"message.rift_unstable": ("The rift closes as you touch it, but it pulled %s. Something bigger is open over there", "La grieta se cierra apenas la tocás, pero tiró hacia el %s. Allá hay algo más grande abierto"),
"message.rift_opening": ("The rift is opening", "La grieta se está abriendo"), "message.no_ruin": ("The ruin has no place yet", "La ruina todavía no tiene lugar"),
**{f"direction.{i}": t for i, t in enumerate((("south", "sur"), ("southwest", "sudoeste"), ("west", "oeste"), ("northwest", "noroeste"), ("north", "norte"), ("northeast", "nordeste"), ("east", "este"), ("southeast", "sudeste")))},
"screen.chapter1": ("How it began", "Cómo empezó todo"),
"notebook.sheet1.text": ("When all five pieces are together, a crack opens above them. It closes as soon as it is touched, but before that it always pulls the same way. Toward what?",
  "Al reunir las cinco piezas, arriba se abre una grieta. Se cierra apenas la tocan, pero antes tira siempre para el mismo lado. ¿Hacia dónde?"),
"notebook.sheet2": ("The storm", "La tormenta"), "notebook.sheet2.text": ("There is a black cloud that never moves. Lightning keeps striking the same spot and nothing burns. At night an amber light rises from the ground. It is a few minutes' walk from where I started.",
  "Hay una nube negra que no se mueve nunca. Los rayos caen siempre en el mismo lugar y no queman nada. De noche sube del suelo una luz ámbar. Está a unos minutos de caminata de donde empecé."),
"notebook.sheet3": ("The stone shell", "La concha de piedra"), "notebook.sheet3.text": ("Under the cloud there is a giant ammonite turned to stone, with copper hoops. Who put them there? In its mouth the air is cracked like glass. On the other side it is raining over a jungle. It pulls. Better to bring food and tools.",
  "Bajo la nube hay un amonite gigante hecho piedra, con aros de cobre. ¿Quién se los puso? En la boca el aire está rajado como un vidrio. Del otro lado llueve sobre una selva. Tira. Mejor llevar comida y herramientas."),
"notebook.sheet4": ("The fall", "La caída"), "notebook.sheet4.text": ("310 million years back, inside that same shell, newly fallen. The rift only pulls this way. The way home is forward, one stop at a time. The shell can always go back to the places it has already been.",
  "Caí 310 millones de años atrás, adentro de esa misma concha recién caída. La grieta tira para un solo lado. A casa se llega yendo para adelante, de a una parada. A las que ya conoce, la concha puede volver siempre."),
"notebook.sheet5": ("The shell", "La concha"), "notebook.sheet5.text": ("The rifts changed this ammonite, as they changed the titans. It is empty and not alive, but it creaks and glows. A fold in time also folds space: inside it is far larger. Rooms grow with materials from each stop.",
  "Las grietas cambiaron a este amonite, igual que a los titanes. Está vacío y no vive, pero cruje y brilla. Un pliegue del tiempo también pliega el espacio: por dentro es mucho más grande. Las salas crecen con materiales de cada parada."),
"notebook.sheet6": ("The charge", "La carga"),
"notebook.sheet6.text": ("Each trip uses the battery, and a longer one uses more. It only fills with the fury of nature: lightning, geysers, lava. A cell in the hand pulls toward the place. Set it down there, wait, and plug it in at the bridge.", "Cada viaje gasta batería, y uno más largo gasta más. Solo se llena con la furia de la naturaleza: rayos, géiseres, lava. Una celda en la mano tira hacia el lugar. Se apoya ahí, se espera y se la enchufa en el puente de mando."),
}
# Material de la maqueta -> bloque del mod.
VIVA = {"costra": "old_shell", "costra_media": "weathered_shell", "costra_oscura": "shell_seam", "costilla": "old_rib", "costilla_gastada": "worn_rib", "costra_musgo": "mossy_old_shell",
    "costilla_musgo": "mossy_old_rib", "irisado": "iridescent_shell", "nacar_viejo": "dull_nacre", "hueco": "shell_hollow", "cobre": "copper_hoop",
    **{f"vena_{a}": f"glowing_seam_{b}" for a, b in (("ambar", "amber"), ("brasa", "ember"), ("rayo", "storm"))}, **{f"vena_{a}_2": f"glowing_rib_{b}" for a, b in (("ambar", "amber"), ("brasa", "ember"), ("rayo", "storm"))},
    **{f"luz_{a}": f"rift_glow_{b}" for a, b in (("ambar", "amber"), ("brasa", "ember"), ("rayo", "storm"))}}
PIEDRA = {"piedra": "fossil_shell", "piedra_oscura": "dark_fossil_shell", "honda": "fossil_seam", "piedra_clara": "fossil_rib", "piedra_musgo": "mossy_fossil_shell", "clara_musgo": "mossy_fossil_rib"}
# La tierra amontonada se cambia por la del lugar al armarla.
OTROS = {"musgo": "minecraft:moss_block", "cobre_verde": "minecraft:oxidized_cut_copper", "barro": "minecraft:packed_mud", "monton": "minecraft:dirt", "monton_arriba": "minecraft:grass_block"}


def selva():
    """Lo que se ve por la grieta, en capas: cielo, árboles lejanos, árboles cercanos, helechos y lluvia. El juego las corre a distinta velocidad."""
    n = 128; R = random.Random(310); capas = {}
    onda = lambda x, s, f=.2: float(amonite.ruido(x * f, 0, 0, s))
    im = np.zeros((n, n, 4), np.uint8)
    for y in range(n):
        for x in range(n):
            k = y / n; c = np.array([92, 112, 112]) * (1 - k) + np.array([176, 190, 172]) * k; nube = float(amonite.ruido(8 * math.cos(x / n * math.tau) + 9, y * .07, 8 * math.sin(x / n * math.tau) + 9, 5)) - .5
            im[y, x] = (*np.clip(c * (1 + nube * .45 * (1 - k)), 0, 255).astype(int), 255)
    capas["sky"] = im
    def vacia(): return np.zeros((n, n, 4), np.uint8)
    def punto(im, x, y, c):
        if 0 <= y < n: im[int(y), int(x) % n] = (*c, 255)
    def arbol(im, x, ancho, copa, tono, base=n):
        # Lepidodendron: un palo larguísimo con escamas y un penacho partido arriba.
        for y in range(int(copa), base):
            for i in range(ancho):
                k = (1.18 if i == 0 else .82 if i == ancho - 1 else 1) * (.86 if (y + i * 2) % 5 == 0 else 1); punto(im, x + i, y, tuple(min(255, int(v * k)) for v in tono))
        for rama in range(9 if ancho > 2 else 6):
            a = -math.pi * (.08 + .84 * rama / (8 if ancho > 2 else 5)); largo = (7 + ancho * 2.6) * (.8 + .3 * R.random()); px, py = x + ancho / 2, copa + 1
            for q in range(int(largo)):
                px += math.cos(a) * 1.0; py += math.sin(a) * .8 + (q / largo) ** 2 * 1.5
                for d in range(-1, 2 + ancho // 3):
                    if R.random() < .8: punto(im, px + R.choice((-1, 0, 1)), py + d, tuple(int(v * (.75 + .4 * R.random())) for v in (tono[0] * .72, tono[1] * 1.06, tono[2] * .66)))
    im = vacia()
    for i in range(11): arbol(im, int(i * 11.6 + R.randint(-3, 3)), 2, 28 + R.randint(-10, 14), (104, 124, 114))
    for x in range(n):
        for y in range(int(96 + 8 * float(amonite.ruido(3 * math.cos(x / n * math.tau) + 4, 0, 3 * math.sin(x / n * math.tau) + 4, 8))), n): im[y, x] = (*(int(v * (.92 + .1 * R.random())) for v in (108, 130, 108)), 255)
    capas["far"] = im
    im = vacia()
    for x, a in ((10, 5), (43, 6), (74, 4), (103, 6)): arbol(im, x, a, 20 + R.randint(-6, 12), (72, 80, 66))
    for x in range(n):
        for y in range(int(108 + 5 * float(amonite.ruido(4 * math.cos(x / n * math.tau) + 5, 0, 4 * math.sin(x / n * math.tau) + 5, 9))), n): im[y, x] = (*(int(v * (.88 + .2 * R.random())) for v in (56, 76, 48)), 255)
    capas["near"] = im
    im = vacia()
    for i in range(15):
        cx, cy = i * 8.6 + R.randint(-2, 2), n - R.randint(0, 6)
        for h in range(R.randint(5, 8)):
            a = -math.pi * (.12 + .76 * R.random()); px, py = cx, cy; largo = R.randint(20, 42)
            for q in range(largo):
                px += math.cos(a) * .9; py += math.sin(a) * .95 + (q / largo) ** 2 * 1.7; hoja = 4.5 * math.sin(math.pi * min(1, .15 + q / largo))
                for d in range(-int(hoja), int(hoja) + 1):
                    if (q + abs(d)) % 2 == 0: punto(im, px + d * math.sin(a) * .8, py + abs(d) * .6 - d * math.cos(a) * .3, tuple(int(v * (.7 + .5 * R.random())) for v in ((44, 74, 34) if i % 3 else (58, 92, 40))))
    capas["ferns"] = im
    im = vacia()
    for _ in range(70):
        x, y, l = R.randrange(n), R.randrange(n), R.randint(6, 15)
        for q in range(l): im[(y + q) % n, (x + q // 7) % n] = (206, 222, 224, 60 + 90 * q // l)
    capas["rain"] = im
    return capas


def generar(g):
    G = type("G", (), g); js, save, tag = G.js, G.save, G.tag; m = lambda n: f"{G.MOD}:{n}"
    tex = dict(zip(amonite.NOMBRES, zip(amonite.AT, amonite.BRILLO)))
    for mat, b in (VIVA | PIEDRA).items():
        color, luz = tex[mat]; save(Image.fromarray(color), f"block/{b}")
        if luz.any():
            # Lo encendido va en una segunda capa, que se dibuja a plena luz.
            capa = np.dstack([luz, np.where(luz.any(2), 255, 0).astype(np.uint8)]); save(Image.fromarray(capa), f"block/{b}_glow")
            cubo = lambda t, **k: {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": t, "cullface": f} for f in G.CARAS}, **k}
            js(G.ASSETS / f"models/block/{b}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": m(f"block/{b}"), "all": m(f"block/{b}"), "glow": m(f"block/{b}_glow")},
                "elements": [cubo("#all"), cubo("#glow", shade=False, neoforge_data={"block_light": 15, "sky_light": 15, "ambient_occlusion": False})]})
        else: js(G.ASSETS / f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{b}")}})
        js(G.ASSETS / f"blockstates/{b}.json", {"variants": {"": {"model": m(f"block/{b}")}}}); js(G.ASSETS / f"models/item/{b}.json", {"parent": m(f"block/{b}")})
        js(G.DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [G.entrega(m(b), G.sobrevive)]})
    js(G.ASSETS / "models/block/rift_tear.json", {"textures": {"particle": m("block/rift_glow_amber")}}); js(G.ASSETS / "blockstates/rift_tear.json", {"variants": {"": {"model": m("block/rift_tear")}}})
    p = G.RES / "data/minecraft/tags/block/mineable/pickaxe.json"; t = json.loads(p.read_text()); t["values"] += [m(b) for b in (VIVA | PIEDRA).values() if m(b) not in t["values"]]; js(p, t)
    for n, im in selva().items(): save(Image.fromarray(im), f"rift/{n}")
    # Las piezas: cuatro números por bloque (x, y, z, cuál), contados desde el núcleo.
    nombres = {k: m(v) for k, v in (VIVA | PIEDRA).items()} | OTROS | {"puerta": m("shell_door")}
    for letra in amonite.VERSIONES:
        for ruina in (False, True):
            pieza = amonite.concha(letra, ruina); pal, celdas = [], []; boca = sorted(k for k, v in pieza.items() if v in ("puerta", "grieta"))
            for (x, y, z), mat in sorted(pieza.items(), key=lambda c: (c[0][1], c[0][2], c[0][0])):
                if mat == "grieta": continue
                b = m("fossil_seam") if ruina and mat == "hueco" else nombres[mat]
                if b not in pal: pal.append(b)
                celdas += [x, y, z, pal.index(b)]
            f = G.DATA / f"shell/{'ruin' if ruina else 'shell'}_{letra.lower()}.nbt"; f.parent.mkdir(parents=True, exist_ok=True)
            raiz = {"palette": [{"Name": b} for b in pal], "cells": celdas, "door": [boca[0][0], 0, 0]}
            f.write_bytes(gzip.compress(b"\x0a\0\0" + tag(raiz)[1], mtime=0))
