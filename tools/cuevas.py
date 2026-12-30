"""Minerales y formaciones de las cuevas del Carbonífero: dibujos, modelos, botín, recetas, etiquetas y textos.
generar_recursos.py llama a generar() al final y presta sus funciones. Dónde sale cada cosa está en BasinRocks.java y CaveDressingFeature.java."""
import json, math, random
from types import SimpleNamespace
from PIL import Image

FORMACIONES = ("vivianite", "pyrite_sun", "cave_pearls", "sulfur_crust", "sal_ammoniac", "vein_quartz", "gypsum_flower", "stalactite", "cave_column", "stone_curtain")
TEXTOS = {
"block.siderite_nodule": ("Siderite Nodule", "Bocha de siderita"), "block.pyrite_ore": ("Pyrite in Coal", "Pirita en carbón"),
"block.anthracite_ore": ("Anthracite", "Antracita"), "block.iridescent_anthracite": ("Peacock Anthracite", "Antracita tornasolada"), "block.clinker": ("Baked Rock", "Roca cocida"),
"block.vivianite": ("Vivianite", "Vivianita"), "block.pyrite_sun": ("Pyrite Sun", "Sol de pirita"), "block.cave_pearls": ("Cave Pearls", "Perlas de cueva"),
"block.sulfur_crust": ("Sulfur Crust", "Costra de azufre"), "block.sal_ammoniac": ("Sal Ammoniac Needles", "Agujas de sal amoniacal"), "block.vein_quartz": ("Rock Quartz", "Cuarzo de roca"),
"block.gypsum_flower": ("Gypsum Flower", "Flor de yeso"), "block.stalactite": ("Stalactite", "Estalactita"), "block.cave_column": ("Cave Column", "Columna de cueva"), "block.stone_curtain": ("Stone Curtain", "Cortina de piedra"),
"item.siderite": ("Siderite", "Siderita"), "item.pyrite": ("Pyrite", "Pirita"), "item.anthracite": ("Anthracite Lump", "Trozo de antracita"), "item.chisel": ("Chisel", "Cincel"),
"item.perfect_fossil": ("Perfect Fossil", "Fósil perfecto"), "item.ancient_dna": ("Carboniferous DNA", "ADN del Carbonífero"),
"tooltip.unidentified": ("Unidentified: take it to the DNA extractor", "Sin identificar: llevalo al extractor de ADN"),
"tooltip.not_yet": ("It cannot be cloned yet", "Todavía no se puede clonar"),
"message.extractor_perfect": ("Reading a perfect fossil…", "Leyendo un fósil perfecto…"),
"notebook.siderite": ("Siderite", "Siderita"),
"notebook.siderite.text": ("Iron carbonate that hardened in the mud around dead animals. At Mazon Creek, Illinois, these nodules kept whole soft bodies, like the Tullimonstrum.",
    "Carbonato de hierro que se endureció en el barro alrededor de animales muertos. En Mazon Creek, Illinois, guardó cuerpos blandos enteros, como el Tullimonstrum."),
"notebook.pyrite": ("Pyrite", "Pirita"),
"notebook.pyrite.text": ("Iron and sulfur in golden cubes: fool's gold. It is common in coal of swamps that the sea covered. Struck with flint, it throws sparks.",
    "Hierro y azufre en cubos dorados: el oro de los tontos. Es común en el carbón de pantanos que tapó el mar. Golpeada con pedernal, saca chispas."),
"notebook.pyrite_sun": ("Pyrite Sun", "Sol de pirita"),
"notebook.pyrite_sun.text": ("A disc with rays, grown flat between sheets of black shale, just above the coal. It is not a fossil. The big ones come from Sparta, Illinois.",
    "Disco con rayos que creció aplastado entre láminas de lutita negra, justo arriba del carbón. No es un fósil. Los grandes son de Sparta, Illinois."),
"notebook.vivianite": ("Vivianite", "Vivianita"),
"notebook.vivianite.text": ("It grows on buried bone and wood. In the dark it is clear; light rusts its iron and turns it blue forever. It was used as a pigment.",
    "Crece sobre huesos y maderas enterrados. A oscuras es transparente; la luz oxida su hierro y la pone azul para siempre. Se usó como pigmento."),
"notebook.anthracite": ("Anthracite", "Antracita"),
"notebook.anthracite.text": ("Coal squeezed and heated as the mountains folded. It is hard, shiny, and burns hotter for longer. Some has a thin film with rainbow colors.",
    "Carbón apretado y calentado cuando se plegó la cordillera. Es dura, brillante y rinde mucho más. A veces tiene una película con colores de arcoíris."),
"notebook.vein_quartz": ("Rock Quartz", "Cuarzo de roca"),
"notebook.vein_quartz.text": ("Hot water ran through the cracks of the folding mountains and left silica behind. That is how these six-sided points grew.",
    "Agua caliente corrió por las grietas de la cordillera que se plegaba y dejó sílice. Así crecieron estas puntas de seis caras."),
"notebook.dripstone": ("Stalactites", "Estalactitas"),
"notebook.dripstone.text": ("Each drop leaves a little limestone. From the ceiling, stalactites; from the floor, stalagmites; joined, a column; along a line, a curtain.",
    "Cada gota deja un poquito de caliza. Del techo, estalactitas; del piso, estalagmitas; si se juntan, una columna; en línea, una cortina."),
"notebook.cave_pearls": ("Cave Pearls", "Perlas de cueva"),
"notebook.cave_pearls.text": ("A grain of sand in a puddle, under a drip. The falling drop turns it, and limestone covers it layer by layer, like a real pearl.",
    "Un grano de arena en un charco, abajo de una gotera. La caída lo mueve y la caliza lo cubre capa por capa, como a una perla de verdad."),
"notebook.gypsum_flower": ("Gypsum Flower", "Flor de yeso"),
"notebook.gypsum_flower.text": ("It only grows in the dry parts of a cave. The gypsum comes out of the pores of the rock and curls like petals.",
    "Crece solo en las partes secas de la cueva. El yeso sale por los poros de la roca y se enrula como si fueran pétalos."),
"block.stigmaria_root": ("Hanging Scale-tree Root", "Raíz colgante"), "block.fossil_nodule": ("Split Nodule with Fossil", "Bocha partida con fósil"),
"block.bubbling_mud": ("Bubbling Mud", "Barro que burbujea"), "block.swamp_gas": ("Firedamp", "Gas de la veta"), "block.nacre_bed": ("Nacre Shells", "Conchas nacaradas"),
"item.gas_bottle": ("Bottle of Firedamp", "Frasco de gas"),
"message.gas_warning": ("The flame turned blue: gas! Put it out or run.", "La llama se puso azul: ¡hay gas! Apagala o corré."),
"message.no_cave": ("There is no such cave nearby in this era", "No hay ninguna de esas cuevas cerca en esta época"),
"block.dead_boughs": ("Tangled Dead Boughs", "Ramas secas enredadas"),
"block.crushed_reeds": ("Crushed Giant Horsetails", "Cañas gigantes aplastadas"),
"message.no_arena": ("There is no room left for it near here", "No quedó lugar para ese campo cerca de acá"),
"notebook.stigmaria": ("Scale-tree Roots", "Raíces de árbol escama"),
"notebook.stigmaria.text": ("Called Stigmaria. They forked again and again and grew thousands of rootlets, more like leaves than roots. Hanging in a cave is our invention.",
    "Se llaman Stigmaria. Se abrían en dos una y otra vez, con miles de raicillas, más parecidas a hojas. Que cuelguen en una cueva es invento."),
"notebook.firedamp": ("Firedamp", "Gas de la veta"),
"notebook.firedamp.text": ("Methane from the coal. It is lighter than air and gathers at the roof. Miners' lamps burned blue near it. The real one cannot be seen.",
    "Metano que sale del carbón. Pesa menos que el aire y se junta en el techo. Cerca de él, las lámparas ardían azul. El de verdad no se ve."),
"notebook.nacre_bed": ("Nacre Shells", "Conchas nacaradas"),
"notebook.nacre_bed.text": ("Shells of nautiloids and goniatites that still shine. The oldest known nacre is from this time: the Buckhorn quarry, in Oklahoma.",
    "Conchas de nautiloideos y goniatites que todavía brillan. El nácar más viejo que se conoce es de esta época: la cantera Buckhorn, en Oklahoma."),
"block.loose_rocks": ("Fallen Rocks", "Piedras caídas"), "block.seep": ("Drip", "Gotera"), "block.rust_stain": ("Rust Stain", "Mancha de óxido"),
"block.rippled_sandstone": ("Rippled Sandstone", "Arenisca ondulada"), "block.rooted_clay": ("Rooted Clay", "Arcilla con raíces"), "block.fern_shale": ("Shale with Ferns", "Lutita con helechos"),
"block.cast_log": ("Stone Trunk", "Tronco de piedra"), "block.milky_quartz": ("Milky Quartz", "Cuarzo lechoso"), "block.footprints": ("Footprints", "Huellas"),
"notebook.fern_shale": ("Ferns in Shale", "Helechos en la lutita"),
"notebook.fern_shale.text": ("The leaves fell on the mud above the peat and were pressed thin as paper. That is why they show up on the roofs of coal mines.",
    "Las hojas cayeron en el barro que tapó la turba y quedaron finas como papel. Por eso aparecen en el techo de las minas de carbón."),
"notebook.cast_log": ("Stone Trunks", "Troncos de piedra"),
"notebook.cast_log.text": ("Sand buried these trees standing up. The inside rotted and small animals ended up there. In Joggins, Canada, the oldest known reptile was found in one.",
    "La arena los tapó parados. El centro se pudrió y ahí quedaron animales chicos. En Joggins, Canadá, el reptil más antiguo conocido salió de uno."),
"notebook.footprints": ("Footprints on the Roof", "Huellas en el techo"),
"notebook.footprints.text": ("An animal crossed the mud, and the next layer filled its prints. The mud is gone and the filling sticks out. Miners in Alabama saw them overhead.",
    "Un animal cruzó el barro y la capa siguiente rellenó sus pisadas. El barro ya no está y el relleno sobresale. Las vieron mineros de Alabama."),
"block.cracked_rock": ("Loose Rock", "Roca floja"), "block.coal_embers": ("Burning Coal", "Brasas de carbón"), "block.coal_smoke": ("Coal Smoke", "Humo de carbón"),
"block.scorched_ground": ("Scorched Ground", "Suelo quemado"), "block.roasted_siderite_nodule": ("Roasted Siderite Nodule", "Bocha de siderita tostada"), "item.roasted_siderite": ("Roasted Siderite", "Siderita tostada"),
"notebook.cracked_rock": ("Loose Rock", "Roca floja"),
"notebook.cracked_rock.text": ("It creaks before it falls. Miners listened to the roof \"talk\", tapped it, and held it up with logs. Walk crouched, or put a log up to the roof.",
    "Cruje antes de caer. Los mineros escuchaban «hablar» al techo, lo golpeaban y lo sostenían con troncos. Pasá agachado o poné un tronco hasta arriba."),
"notebook.coal_embers": ("Burning Coal", "Carbón que arde"),
"notebook.coal_embers.text": ("A seam can smolder underground for thousands of years. Mount Wingen, in Australia, still does. The ground sinks, and smoke comes out of the cracks.",
    "Una veta puede arder sin llama bajo tierra miles de años. El monte Wingen, en Australia, sigue así. El suelo se hunde y sale humo por las grietas."),
"notebook.roasted_siderite": ("Roasted Siderite", "Siderita tostada"),
"notebook.roasted_siderite.text": ("The heat drove off its carbon dioxide and left the iron. Ironworks did the same on purpose, in roasting kilns. It gives twice the iron.",
    "El calor le sacó el dióxido de carbono y le dejó el hierro. Las fundiciones hacían lo mismo a propósito, en hornos de tostar. Rinde el doble."),
"block.dunkleosteus_fossil": ("Dunkleosteus Fossil", "Fósil de Dunkleosteus"), "block.bothriolepis_fossil": ("Bothriolepis Fossil", "Fósil de Bothriolepis"),
"block.hynerpeton_fossil": ("Hynerpeton Fossil", "Fósil de Hynerpeton"), "block.eurypterus_fossil": ("Eurypterus Fossil", "Fósil de Eurypterus"), "block.americaspis_fossil": ("Americaspis Fossil", "Fósil de Americaspis"),
"block.red_mudstone": ("Red Mudstone", "Fangolita roja"), "block.petrified_seabed": ("Petrified Seabed", "Fondo de mar petrificado"),
"message.needs_chisel": ("It would break. You need a chisel to take it out whole", "Se rompería. Para sacarlo entero hace falta un cincel"),
"message.too_old": ("It is from an era older than anything known", "Es de una época más antigua que todo lo conocido"),
"notebook.petrified_sea": ("Petrified Sea", "Mar petrificado"),
"notebook.petrified_sea.text": ("The deeper, the older. Black shale from the last Devonian sea; below it, red mud from its rivers; at the bottom, a Silurian sea.",
    "Cuanto más hondo, más viejo. Lutita negra del último mar del Devónico; abajo, barro rojo de sus ríos; en el fondo, un mar del Silúrico."),
"notebook.dunkleosteus": ("Dunkleosteus", "Dunkleosteus"),
"notebook.dunkleosteus.text": ("360 million years ago. An armored fish over 4 meters long. It had no teeth: its jaws were blades of bone that sharpened each other.",
    "Hace 360 millones de años. Un pez acorazado de más de 4 metros. No tenía dientes: sus mandíbulas eran cuchillas de hueso que se afilaban solas."),
"notebook.bothriolepis": ("Bothriolepis", "Bothriolepis"),
"notebook.bothriolepis.text": ("A small armored fish from rivers and coasts, found all over the world. Its fins were two jointed arms covered in bone.",
    "Un pez acorazado chico, de ríos y costas, que vivió en todo el mundo. Sus aletas eran dos brazos con articulación, cubiertos de hueso."),
"notebook.hynerpeton": ("Hynerpeton", "Hynerpeton"),
"notebook.hynerpeton.text": ("365 million years ago. One of the first animals with four legs. It lived in the rivers of what is now Pennsylvania.",
    "Hace 365 millones de años. Uno de los primeros animales con cuatro patas. Vivía en los ríos de lo que hoy es Pensilvania."),
"notebook.eurypterus": ("Eurypterus", "Eurypterus"),
"notebook.eurypterus.text": ("A sea scorpion that lived 420 million years ago. It swam with its two back legs, shaped like paddles.",
    "Un escorpión de mar de hace 420 millones de años. Nadaba con las dos patas de atrás, que tenían forma de remo."),
"notebook.americaspis": ("Americaspis", "Americaspis"),
"notebook.americaspis.text": ("About 420 million years ago. A fish with no jaws and no fins at its sides, inside a shell of bone. The rarest of them all.",
    "Hace unos 420 millones de años. Un pez sin mandíbula ni aletas a los costados, metido en un estuche de hueso. El más raro de todos."),
"notebook.clinker": ("Baked Rock", "Roca cocida"),
"notebook.clinker.text": ("A coal seam caught fire underground and baked the shale above it like a brick. Miners in the United States call it red dog.",
    "Una veta de carbón se prendió fuego bajo tierra y coció la lutita de arriba como un ladrillo. Los mineros de Estados Unidos la llaman «perro rojo»."),
"notebook.sulfur_crust": ("Sulfur Crust", "Costra de azufre"),
"notebook.sulfur_crust.text": ("The burning coal lets out sulfur as gas. When it reaches cold rock it turns solid at once, in yellow crusts.",
    "El carbón que arde larga azufre en forma de gas. Al tocar la roca fría se vuelve sólido de golpe, en costras amarillas."),
"notebook.sal_ammoniac": ("Sal Ammoniac", "Sal amoniacal"),
"notebook.sal_ammoniac.text": ("White needles that go from gas to crystal without being liquid. They form at the mouths of burning seams, and rain dissolves them.",
    "Agujas blancas que pasan de gas a cristal sin ser líquidas. Se forman en las bocas de las vetas que arden, y la lluvia las disuelve."),
}


def color(c, k=1.0, a=255): return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (a,)


def generar(prestado):
    g = SimpleNamespace(**prestado); js, save, MOD, ASSETS, DATA, RES = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.RES
    m = lambda n: f"{MOD}:{n}"; r = random.Random(3500); lienzo = lambda: Image.new("RGBA", (16, 16))
    bloque = lambda n: Image.open(ASSETS / f"textures/block/{n}.png").convert("RGBA")
    def pon(img, x, y, c, k=1.0, a=255, ruido=.05):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 16 and 0 <= y < 16: img.putpixel((x, y), color(c, k * r.uniform(1 - ruido, 1 + ruido), a))

    # ---------------- Minerales en la roca
    # Siderita: bochas irregulares medio hundidas en la lutita. Cada cara lleva una o dos, de distinto tamaño, y sobresalen de verdad.
    BOCHAS = []
    for n in range(6):
        q = random.Random(7100 + n); im = bloque("black_shale")
        grandes = [(q.uniform(6, 10), q.uniform(6, 10), q.uniform(4.2, 5.6))] if n % 3 != 1 else [(q.uniform(4, 6), q.uniform(5, 11), q.uniform(2.6, 3.4)), (q.uniform(10.5, 12), q.uniform(4, 11), q.uniform(1.6, 2.6))]
        if n == 5: grandes = [(q.uniform(4, 11), q.uniform(5, 11), 2.3)]
        nivel = [[0] * 16 for _ in range(16)]
        for cx, cy, tam in grandes:
            fase, chato, giro = [q.uniform(0, 6.28) for _ in range(3)], q.uniform(.66, .86), q.uniform(-.5, .5)
            for y in range(16):
                for x in range(16):
                    dx, dy = x + .5 - cx, y + .5 - cy; u, v = dx * math.cos(giro) + dy * math.sin(giro), (dy * math.cos(giro) - dx * math.sin(giro)) / chato
                    an = math.atan2(v, u); d = math.hypot(u, v) / (tam * (1 + .15 * math.sin(an * 2 + fase[0]) + .10 * math.sin(an * 3 + fase[1]) + .06 * math.sin(an * 5 + fase[2])))
                    if d < 1:
                        nivel[y][x] = 3 if d < .42 else 2 if d < .76 else 1
                        c = q.choice([(108, 84, 68), (98, 76, 62), (118, 92, 72), (90, 70, 58)])
                        if math.sin(x * 1.1 + y * .7 + fase[0]) > .82: c = (142, 100, 66)      # manchas de óxido
                        pon(im, x, y, c, (1.2 - .30 * d - .22 * (dx + dy) / tam) * (.72 if d > .88 else 1), ruido=.05)
                    elif d < 1.22 and nivel[y][x] == 0: pon(im, x, y, (20, 20, 24), 1 if d < 1.12 else 1.25)
        BOCHAS.append(nivel); save(im, f"block/siderite_nodule_{n}")
    # Pirita: cubos con tres caras y las estrías finas de verdad, en carbón.
    im = lienzo()
    for y in range(16):
        b = r.choice([(30, 30, 34), (38, 38, 43), (25, 25, 29)])
        for x in range(16): pon(im, x, y, b, 1.35 if (x * 3 + y * 7) % 23 == 0 else 1)
    for cx, cy, t in ((2, 2, 5), (9, 1, 4), (8, 8, 6), (1, 10, 4), (13, 6, 3)):
        for y in range(t):
            for x in range(t):
                k = 1.18 if y == 0 else .62 if x == t - 1 or y == t - 1 else 1.0 if y % 2 else .88
                pon(im, cx + x, cy + y, (222, 184, 84), k, ruido=.02)
        pon(im, cx + 1, cy, (255, 244, 190), ruido=0)
    save(im, "block/pyrite_ore")
    # Antracita: fractura en conchas, con brillo casi de metal.
    def antracita(tono):
        im = lienzo()
        centros = [(2, 3), (10, 1), (6, 8), (14, 7), (1, 12), (10, 13)]
        for y in range(16):
            for x in range(16):
                ds = sorted((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2, i) for i, (a, b) in enumerate(centros))
                d, i = ds[0]; borde = ds[1][0] - d < 7; aro = int(math.sqrt(d) * 1.35) % 3
                pon(im, x, y, tono(x, y, i, math.sqrt(d)), (.55 if borde else 1.0) * (1.28 if aro == 0 else .92), ruido=.03)
        for x, y in ((3, 2), (4, 2), (11, 1), (6, 7), (7, 7), (13, 6), (10, 12)): pon(im, x, y, tono(x, y, 0, 0), 2.1, ruido=0)
        return im
    save(antracita(lambda x, y, i, d: (52, 56, 66)), "block/anthracite_ore")
    ARCO = [(64, 92, 176), (106, 74, 176), (176, 70, 138), (206, 128, 60), (190, 180, 70), (64, 160, 118), (54, 128, 178)]
    def tornasol(x, y, i, d):
        q = (d * .85 + i * 1.7) % len(ARCO); a, b = ARCO[int(q)], ARCO[(int(q) + 1) % len(ARCO)]; k = q % 1
        return tuple(a[j] * (1 - k) + b[j] * k for j in range(3))
    # Casi negra: el color es una película finísima, que apenas asoma en el borde de cada concha.
    def pelicula(x, y, i, d):
        # El tono corre en diagonal de una concha a otra, y se nota solo en manchas.
        q_ = (x + y + 2 * math.sin(y * math.pi / 8)) / 16 * len(ARCO) % len(ARCO); a_, b_ = ARCO[int(q_)], ARCO[(int(q_) + 1) % len(ARCO)]
        c = tuple(a_[j] * (1 - q_ % 1) + b_[j] * (q_ % 1) for j in range(3)); base = (42, 45, 54)
        k = .05 + .30 * max(0, math.sin((x - y) * math.pi / 8 + 1) * math.sin((x + 2 * y) * math.pi / 8))
        return tuple(base[j] * (1 - k) + c[j] * k for j in range(3))
    save(antracita(pelicula), "block/iridescent_anthracite")
    # Roca cocida: ladrillo natural, con láminas, grietas y burbujas.
    im = lienzo()
    for y in range(16):
        b = r.choice([(172, 82, 54), (188, 96, 60), (156, 70, 50), (200, 116, 74), (146, 62, 48)])
        for x in range(16): pon(im, x, y, b, .84 if (x // 3 + y * 2) % 7 == 0 else 1)
    for x0, y0 in ((3, 0), (11, 5), (6, 10)):
        x = x0
        for y in range(y0, min(16, y0 + 6)): pon(im, x, y, (84, 38, 34)); x += r.choice((-1, 0, 1))
    for x, y in ((8, 3), (13, 2), (2, 8), (9, 12), (14, 13), (4, 14)): pon(im, x, y, (92, 46, 40)); pon(im, x, y + 1, (222, 146, 98))
    save(im, "block/clinker")

    # ---------------- Formaciones
    # Sol de pirita: rayos finos que salen del centro, con el borde irregular.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5; d = math.hypot(dx, dy); an = math.atan2(dy, dx)
            if d < 7.1 + .5 * math.sin(an * 5 + 1) + .3 * math.sin(an * 11):
                rayo = math.sin(an * 11 + .4) > 0
                aro = .84 if 3.4 < d < 4.3 or 5.7 < d < 6.3 else 1.0
                pon(im, x, y, (214, 172, 78), (1.22 if rayo else .66 if d > 1.5 else 1) * aro * (1.12 - .012 * (x + y)), ruido=.02)
    pon(im, 7, 7, (255, 238, 172)); pon(im, 8, 7, (246, 220, 140)); pon(im, 7, 8, (246, 220, 140)); pon(im, 8, 8, (206, 168, 84))
    save(im, "block/pyrite_sun")
    # Costra de azufre.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 7.6, (y - 7.5) / 7.2) + .16 * math.sin(x * 1.7 + y) + .1 * math.sin(y * 2.3)
            if d < .96: pon(im, x, y, r.choice([(236, 212, 62), (246, 228, 96), (220, 188, 44), (250, 238, 140)]), .8 if d > .82 else 1)
    save(im, "block/sulfur_crust")
    # Vivianita: láminas en abanico. Cuatro tonos, del transparente al azul de tinta.
    TONOS = [((206, 232, 222), 92), ((120, 196, 190), 160), ((52, 128, 172), 220), ((34, 62, 140), 255)]
    # Caliza de goteo: crema, con vetas verticales más oscuras y un brillo de mojado.
    im = lienzo()
    for x in range(16):
        b = r.choice([(206, 184, 146), (218, 200, 166), (190, 164, 124), (226, 212, 184), (200, 172, 132)])
        for y in range(16): pon(im, x, y, b, 1 + .07 * math.sin(y * .8 + x) - (.13 if (y + x * 5) % 13 == 0 else 0), ruido=.02)
    for x, y in ((3, 2), (3, 3), (9, 6), (9, 7), (13, 11), (6, 12)): pon(im, x, y, (246, 238, 220), ruido=0)
    save(im, "block/flowstone")
    # Cortina: crema, con bandas muy suaves que siguen el borde. La de abajo termina en ondas.
    def cortina(desfleca):
        im = lienzo()
        for x in range(16):
            onda = 1.3 * math.sin(x * math.pi / 8 + .6) + .6 * math.sin(x * math.pi / 4)
            for y in range(16):
                if desfleca and y > 12.4 + 1.5 * onda: continue
                b = sum(f * math.exp(-(((y + onda - at + 8) % 16 - 8) / an) ** 2) for at, an, f in ((3, 1.5, .55), (9.5, 1.0, .35), (13, 1.8, .45)))
                c = tuple(p * (1 - b * .42) + s * b * .42 for p, s in zip((228, 212, 184), (176, 122, 84)))
                pon(im, x, y, c, 1 + .045 * math.sin(x * math.pi / 4 + 1), ruido=.012)
        return im
    save(cortina(False), "block/stone_curtain"); save(cortina(True), "block/stone_curtain_hem")
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (240, 232, 214), 1.05 - .28 * ((x % 4) + (y % 4)) / 6, ruido=.02)
    save(im, "block/cave_pearl")

    # ---------------- Modelos
    todas = lambda t, menos=(): {f: {"texture": t} for f in ("up", "down", "north", "south", "east", "west") if f not in menos}
    def cubo_(a, b, t="#t", menos=()): return {"from": a, "to": b, "faces": todas(t, menos)}
    def modelo(n, texturas, elementos, tipo="cutout", **mas): js(ASSETS / f"models/block/{n}.json", {"render_type": f"minecraft:{tipo}", "textures": {**texturas, "particle": next(iter(texturas.values()))}, "elements": elementos, **mas})
    GIROS = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}
    def caras(n, modelos, extra=""):
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={f}{extra}": ([{"model": m(f"block/{x}"), **q} for x in modelos] if len(modelos) > 1 else {"model": m(f"block/{modelos[0]}"), **q}) for f, q in GIROS.items()}})
    def disco(alto): return [{"from": [0, 0, 0], "to": [16, alto, 16], "faces": {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}, "down": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]
    # El disco lleva canto: se dibuja en tres láminas pegadas.
    modelo("pyrite_sun", {"t": m("block/pyrite_sun")}, [e for h in (.6, 1.1, 1.6) for e in disco(h)], ambientocclusion=False); caras("pyrite_sun", ["pyrite_sun"])
    grumo = lambda x, z, w, h: cubo_([x, 0, z], [x + w, h, z + w], menos=("down",))
    modelo("sulfur_crust", {"t": m("block/sulfur_crust")}, disco(.6) + disco(1.0) + [grumo(3, 4, 4, 2.4), grumo(8, 6, 5, 3), grumo(6, 10, 3, 2)]); caras("sulfur_crust", ["sulfur_crust"])
    # Cristales con volumen, en racimo. Cada textura de caras tiene cuatro columnas: clara, media, oscura y punta.
    def caras_de(n, tonos, a=255, vetas=0):
        im = lienzo()
        for y in range(16):
            for x in range(16):
                c, k = tonos[min(3, x // 4)], (1.10 - .018 * y) * (1 - vetas * (x % 2))
                pon(im, x, y, c, k * (1.12 if x % 4 == 0 and x < 12 else 1), a, .02)
        save(im, f"block/{n}")
    CLARO = lambda c: [tuple(min(255, v * k + s) for v in c) for k, s in ((1.12, 10), (1.0, 0), (.78, 0), (1.18, 22))]
    caras_de("vein_quartz_faces", CLARO((182, 190, 202))); caras_de("gypsum_faces", CLARO((216, 207, 192)), vetas=.10); caras_de("sal_ammoniac_faces", CLARO((208, 202, 176)))
    for i, (c, a) in enumerate(TONOS): caras_de(f"vivianite_faces_{i}", CLARO(c), a)
    f2 = lambda v: round(v, 2)
    def caja(x, y, z, w, h, d, giro=None, tapa=False):
        """Una caja parada en (x, y, z), centrada. giro: eje y ángulo, alrededor de donde nace el cristal."""
        uv = lambda k, an: [k * 4, 0, f2(k * 4 + min(4, an)), f2(min(16, h))]
        e = {"from": [f2(x - w / 2), f2(y), f2(z - d / 2)], "to": [f2(x + w / 2), f2(y + h), f2(z + d / 2)],
             "faces": {"north": {"texture": "#t", "uv": uv(1, w)}, "south": {"texture": "#t", "uv": uv(1, w)}, "east": {"texture": "#t", "uv": uv(0, d)}, "west": {"texture": "#t", "uv": uv(2, d)},
                       "up": {"texture": "#t", "uv": [12, 0, f2(12 + min(4, w)), f2(min(4, d))]}}}
        if giro: e["rotation"] = {"origin": [f2(v) for v in giro[2]], "axis": giro[0], "angle": giro[1]}
        return e
    def cristal(x, z, w, h, d, inclina=None, hexagonal=False):
        """Prisma con punta de tres escalones. Nace un poco adentro de la roca, para que inclinado no quede en el aire."""
        g_ = (*inclina, (x, .5, z)) if inclina else None; r_ = []
        for a, b, y0, alto in ((1, 1, -.6, h * .74), (.68, .72, h * .74 - .6, h * .14), (.34, .42, h * .88 - .6, h * .12)):
            if hexagonal: r_ += [caja(x, y0, z, w * a, alto, d * b * .56, g_), caja(x, y0, z, w * a * .6, alto + .02, d * b, g_)]
            else: r_.append(caja(x, y0, z, w * a, alto, d * b, g_))
        return r_
    LADOS = (("z", -1), ("x", 1), ("z", 1), ("x", -1))     # hacia el este, el sur, el oeste y el norte
    PASO = ((1, 0), (0, 1), (-1, 0), (0, -1))
    def racimo(q, tipo):
        r_ = []
        if tipo == "vein_quartz":
            r_ += cristal(8 + q.uniform(-.6, .6), 8 + q.uniform(-.6, .6), 3.6, q.uniform(11, 13.5), 3.6, None, True)
            for i in range(4):
                (ex, s), (px, pz) = LADOS[i], PASO[i]; w = q.uniform(2.1, 3.0)
                r_ += cristal(8 + px * 2.4 + pz * q.uniform(-1.5, 1.5), 8 + pz * 2.4 + px * q.uniform(-1.5, 1.5), w, q.uniform(6, 9.5), w, (ex, 22.5 * s), True)
            for i in q.sample(range(4), 3):
                (ex, s), (px, pz) = LADOS[i], PASO[i]
                r_ += cristal(8 + px * 3.8 + pz * q.uniform(-3, 3), 8 + pz * 3.8 + px * q.uniform(-3, 3), 1.6, q.uniform(3.5, 5.5), 1.6, (ex, 45 * s), True)
        elif tipo == "vivianite":      # láminas chatas que se abren en abanico
            r_ += cristal(8, 8, 3.2, q.uniform(9.5, 11), 1.3) + cristal(8.8, 7.0, 1.3, q.uniform(7, 9), 3.0)
            for i in range(4):
                (ex, s), (px, pz) = LADOS[i], PASO[i]
                for an, l in ((22.5, q.uniform(7.5, 9.5)), (45, q.uniform(5, 7.5))):
                    lado = q.uniform(-2.2, 2.2); w, d = (1.1, q.uniform(2.2, 3.2)) if px else (q.uniform(2.2, 3.2), 1.1)
                    r_ += cristal(8 + px * 1.4 + pz * lado, 8 + pz * 1.4 + px * lado, w, l, d, (ex, an * s))
        elif tipo == "sal_ammoniac":   # agujas finas con ramitas, como plumas
            for i in range(15):
                (ex, s), (px, pz) = LADOS[i % 4], PASO[i % 4]; an = (0, 22.5, 45)[i % 3]; x, z = 8 + px * q.uniform(.3, 3) + pz * q.uniform(-3.4, 3.4), 8 + pz * q.uniform(.3, 3) + px * q.uniform(-3.4, 3.4)
                h = q.uniform(5, 9.5) * (1 if an < 40 else .75); giro = (ex, an * s, (x, .5, z)) if an else None
                r_.append(caja(x, -.5, z, .7, h, .7, giro))
                for k in (.42, .66): r_.append(caja(x, h * k, z, *((2.0, .55, .5) if i % 2 else (.5, .55, 2.0)), giro))
            r_ += [caja(8 + q.uniform(-2.5, 2.5), -.1, 8 + q.uniform(-2.5, 2.5), q.uniform(2.5, 5), q.uniform(.4, 1), q.uniform(2.5, 5)) for _ in range(5)]
        else:                          # yeso: cintas que nacen juntas y se enrulan hacia afuera
            for alto, ancho_, dx, dz in ((4.5, 2.2, 0, 0), (3.2, 1.8, 1.6, 1.4), (3.6, 1.8, -1.5, 1.5), (2.8, 1.6, 1.3, -1.6), (3.0, 1.6, -1.6, -1.2)):
                r_.append(caja(8 + dx, -.4, 8 + dz, ancho_, alto + q.uniform(-.5, 1), .9, ("y", q.choice((45, -45, 22.5, -22.5)), (8 + dx, 0, 8 + dz))))
            for i in range(14):
                (ex, s), (px, pz) = LADOS[i % 4], PASO[i % 4]; lado = (-2.9, 0, 2.8, 1.2)[i // 4] + q.uniform(-.6, .6); ancho = q.uniform(1.3, 2.0); corto = i >= 4 and q.random() < .75
                x, y, z = 8 + px * .7 + pz * lado, -.4, 8 + pz * .7 + px * lado
                for a, l in zip((0, 22.5, 45, 67.5, 90, 112.5, 135) if not corto else (22.5, 45, 67.5, 112.5), (q.uniform(1, 3.4), 2.0, 1.9, 1.6, 1.4, 1.2, 1.0) if not corto else (1.8, 1.7, 1.5, 1.2)):
                    sa, ca = math.sin(math.radians(a)), math.cos(math.radians(a)); l_ = l + .35
                    if a <= 45: e = caja(x, y, z, *((.7, l_, ancho) if px else (ancho, l_, .7)), (ex, a * s, (x, y, z)) if a else None)
                    else:       # acostada: la caja nace horizontal y se inclina lo que falta
                        cx, cz = x + px * l_ / 2, z + pz * l_ / 2
                        e = caja(cx, y - .35, cz, *((l_, .7, ancho) if px else (ancho, .7, l_)), (ex, (a - 90) * s, (x, y, z)) if a != 90 else None)
                    e["faces"]["down"] = {"texture": "#t", "uv": [8, 0, 11, 2]}; r_.append(e)
                    x, y, z = x + px * sa * l, y + ca * l, z + pz * sa * l; ancho *= .93
        return r_
    MUESTRA = {"gui": {"rotation": [24, 35, 0], "translation": [0, 1.5, 0], "scale": [.95] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.5] * 3}, "fixed": {"rotation": [-90, 0, 0], "translation": [0, 0, -6], "scale": [.9] * 3},
               "thirdperson_righthand": {"translation": [0, 2.5, 0], "scale": [.45] * 3}, "firstperson_righthand": {"rotation": [0, 30, 0], "translation": [0, 3, 0], "scale": [.6] * 3}}
    def en_racimo(n, textura, tipo, extra="", capa="cutout"):
        lista = []
        for i in range(3):
            nombre = f"{n}_{i}" if not extra else f"{n}_{extra[-1]}_{i}"; lista.append(nombre)
            modelo(nombre, {"t": m(f"block/{textura}")}, racimo(random.Random(f"{tipo}{i}"), tipo), capa, ambientocclusion=False, display=MUESTRA)
        # En el piso y en el techo además gira, así no se repite.
        return {f"facing={f}{extra}": [{"model": m(f"block/{x}"), **q, **({"y": y} if y else {})} for x in lista for y in ((0, 90, 180, 270) if f in ("up", "down") else (0,))] for f, q in GIROS.items()}
    for n, textura in (("sal_ammoniac", "sal_ammoniac_faces"), ("vein_quartz", "vein_quartz_faces"), ("gypsum_flower", "gypsum_faces")):
        js(ASSETS / f"blockstates/{n}.json", {"variants": en_racimo(n, textura, n)})
        js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}_0")})
    # Los dos primeros tonos dejan pasar la luz.
    js(ASSETS / "blockstates/vivianite.json", {"variants": {k: v for i in range(4) for k, v in en_racimo("vivianite", f"vivianite_faces_{i}", "vivianite", f",tone={i}", "translucent" if i < 3 else "cutout").items()}})
    js(ASSETS / "models/item/vivianite.json", {"parent": m("block/vivianite_1_0")})
    # Perlas: bolitas sueltas de distinto tamaño. Tres repartos.
    for i in range(3):
        q = random.Random(f"perla{i}"); puestas = []
        while len(puestas) < 9:
            t = q.choice((1.4, 2, 2, 2.8)); x, z = q.uniform(2, 14 - t), q.uniform(2, 14 - t)
            if all(abs(x - a) > (t + b) / 2 + .5 or abs(z - c) > (t + b) / 2 + .5 for a, c, b in puestas): puestas.append((x, z, t))
        f = lambda v: round(v, 2)
        modelo(f"cave_pearls_{i}", {"t": m("block/cave_pearl")}, [e for x, z, t in puestas for e in (
            {"from": [f(x), f(t * .15), f(z)], "to": [f(x + t), f(t * .85), f(z + t)], "faces": {c: {"texture": "#t", "uv": [0, 0, 4, 4]} for c in ("up", "north", "south", "east", "west")}},
            {"from": [f(x + t * .17), 0, f(z + t * .17)], "to": [f(x + t * .83), f(t), f(z + t * .83)], "faces": {c: {"texture": "#t", "uv": [0, 0, 3, 3]} for c in ("up", "north", "south", "east", "west")}})], "solid")
    caras("cave_pearls", [f"cave_pearls_{i}" for i in range(3)])
    # Estalactita colgando: la roca está arriba. La parada es la misma, dada vuelta.
    PARTES = [[(6, 4, 10, 16), (7, 0, 9, 4)], [(5, 6, 11, 16), (5.6, 0, 10.4, 6)], [(3, 11, 13, 16), (4, 4, 12, 11), (4.6, 0, 11.4, 4)]]
    for i, p in enumerate(PARTES): modelo(f"stalactite_{i}", {"t": m("block/flowstone")}, [cubo_([a, y0, a], [b, y1, b]) for a, y0, b, y1 in p], "solid")
    js(ASSETS / "blockstates/stalactite.json", {"variants": {f"hanging={h},size={i}": {"model": m(f"block/stalactite_{i}"), **({} if h == "true" else {"x": 180})} for h in ("true", "false") for i in range(3)}})
    modelo("cave_column", {"t": m("block/flowstone")}, [cubo_([4, 0, 4], [12, 16, 12])], "solid")
    modelo("cave_column_end", {"t": m("block/flowstone")}, [cubo_([2, 13, 2], [14, 16, 14]), cubo_([3, 10, 3], [13, 13, 13])], "solid")
    js(ASSETS / "blockstates/cave_column.json", {"multipart": [{"apply": {"model": m("block/cave_column")}}, {"when": {"up": "true"}, "apply": {"model": m("block/cave_column_end")}},
                                                             {"when": {"down": "true"}, "apply": {"model": m("block/cave_column_end"), "x": 180}}]})
    # Una lámina de un píxel que ondula: ocho paños sobre una onda que empalma con el bloque de al lado.
    for n in ("stone_curtain", "stone_curtain_hem"):
        paños = []
        for i in range(8):
            d = 1.7 * math.sin((i + .5) * math.pi / 4); a, u = round(7.4 + d, 2), i * 2
            paños.append({"from": [u, 0, a], "to": [u + 2, 16, round(a + 1.25, 2)], "faces": {"north": {"texture": "#t", "uv": [u + 2, 0, u, 16]}, "south": {"texture": "#t", "uv": [u, 0, u + 2, 16]},
                "east": {"texture": "#t", "uv": [u + 1, 0, u + 2, 16]}, "west": {"texture": "#t", "uv": [u, 0, u + 1, 16]}, "up": {"texture": "#t", "uv": [u, 0, u + 2, 1]}}})
        modelo(n, {"t": m(f"block/{n}")}, paños, ambientocclusion=False)
    js(ASSETS / "blockstates/stone_curtain.json", {"variants": {f"axis={e},bottom={b}": {"model": m("block/stone_curtain" + ("_hem" if b == "true" else "")), **({"y": 90} if e == "z" else {})} for e in "xz" for b in ("true", "false")}})
    MACIZOS = ("siderite_nodule", "pyrite_ore", "anthracite_ore", "iridescent_anthracite", "clinker")
    for n in MACIZOS[1:]:
        js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}}); js(ASSETS / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}})
        js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")})
    def relieve(nivel, cara):
        """Los escalones de la bocha, en franjas de dos filas: sobresalen de la cara con el mismo dibujo."""
        r_ = []
        for alto in (1, 2, 3):
            for y in range(0, 16, 2):
                xs = [x for x in range(16) if nivel[y][x] >= alto and nivel[y + 1][x] >= alto] or []
                if len(xs) < 2: continue
                a, b, h = min(xs), max(xs) + 1, (.5, 1.1, 1.6)[alto - 1]; y0, y1 = 14 - y, 16 - y
                caja_ = {"north": ([16 - b, y0, -h], [16 - a, y1, 0]), "south": ([a, y0, 16], [b, y1, 16 + h]), "west": ([-h, y0, a], [0, y1, b]), "east": ([16, y0, 16 - b], [16 + h, y1, 16 - a]),
                         "up": ([a, 16, y], [b, 16 + h, y + 2]), "down": ([a, -h, 14 - y], [b, 0, 16 - y])}[cara]
                contra = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "down", "down": "up"}[cara]
                frente = [a, y, b, y + 2]
                r_.append({"from": caja_[0], "to": caja_[1], "faces": {f: {"texture": f"#{cara}", "uv": frente if f == cara else [a, y, a + 1, y + 1], "cullface": cara} for f in GIROS if f != contra}})
        return r_
    for i in range(4):
        reparto = [(i + k * (1 + i % 2)) % 6 for k in range(6)]; orden = ("north", "east", "south", "west", "up", "down")
        js(ASSETS / f"models/block/siderite_nodule_{i}.json", {"parent": "minecraft:block/block", "textures": {**{c: m(f"block/siderite_nodule_{reparto[k]}") for k, c in enumerate(orden)}, "particle": m("block/siderite_nodule_0")},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {c: {"texture": f"#{c}", "cullface": c} for c in orden}}] + [e for k, c in enumerate(orden) for e in relieve(BOCHAS[reparto[k]], c)]})
    js(ASSETS / "blockstates/siderite_nodule.json", {"variants": {"": [{"model": m(f"block/siderite_nodule_{i}"), **({"y": y} if y else {})} for i in range(4) for y in (0, 90, 180, 270)]}})
    js(ASSETS / "models/item/siderite_nodule.json", {"parent": m("block/siderite_nodule_0")})
    plano = lambda n, t: js(ASSETS / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(t)}})
    for n in ("pyrite_sun", "sulfur_crust", "stone_curtain"): plano(n, f"block/{n}")

    # ---------------- Objetos
    def piedra(tonos, forma, brillo):
        im = lienzo()
        for y in range(16):
            for x in range(16):
                d = math.hypot((x - 7.5) / forma[0], (y - 8) / forma[1]) + .1 * math.sin(x * 1.3 + y * 2.1)
                if d < 1: pon(im, x, y, tonos[(x // 3 + y // 3 + (x * y) % 3) % len(tonos)], (1.22 - (x + y) * .025) * (.6 if d > .84 else 1))
        for x, y in brillo: pon(im, x, y, tonos[0], 1.7, ruido=0)
        return im
    save(piedra([(168, 114, 70), (146, 96, 60), (188, 138, 88)], (6.2, 5.2), ((5, 5), (6, 5))), "item/siderite")
    save(piedra([(58, 62, 74), (44, 47, 57), (74, 80, 94)], (6.3, 5.6), ((5, 5), (6, 4), (9, 7), (10, 7))), "item/anthracite")
    im = lienzo()
    for cx, cy, t in ((2, 6, 7), (7, 2, 6), (8, 8, 6)):
        for y in range(t):
            for x in range(t): pon(im, cx + x, cy + y, (222, 184, 84), 1.2 if y == 0 or x == 0 else .56 if x == t - 1 or y == t - 1 else .98 if y % 2 else .86, ruido=.02)
        pon(im, cx + 1, cy + 1, (255, 246, 196), ruido=0)
    save(im, "item/pyrite")
    # Media bocha abierta, con la silueta de un animal chico.
    im = piedra([(150, 100, 62), (134, 88, 56)], (7.2, 6.2), ())
    for y in range(16):
        for x in range(16):
            if math.hypot((x - 7.5) / 5.5, (y - 8) / 4.5) < 1: pon(im, x, y, (204, 166, 118), 1.05 - .01 * (x + y))
    for q in range(20):
        t = q / 19; x, y = 3.8 + 7.4 * t, 8.2 + 1.6 * math.sin(t * 4.6)
        pon(im, x, y, (64, 38, 30)); t < .45 and pon(im, x, y + 1, (84, 52, 38))
    for x, y in ((4, 7), (5, 10), (7, 11), (8, 6), (9, 5), (10, 9)): pon(im, x, y, (84, 52, 38))
    save(im, "item/perfect_fossil")
    im = lienzo()
    for y in range(2, 15):
        for x in range(5, 11):
            if y < 4: pon(im, x, y, (120, 84, 56)); continue
            pon(im, x, y, (214, 232, 236) if x in (5, 10) or y == 14 else (188, 136, 74) if y > 6 else (228, 238, 240), 1, 255 if x in (5, 10) or y in (14, 6) or y > 6 else 150)
    for y in range(7, 14): pon(im, 7 + (y % 4 in (1, 2)), y, (252, 226, 150)); pon(im, 8 - (y % 4 in (1, 2)), y, (110, 66, 40))
    save(im, "item/ancient_dna")
    im = lienzo()
    for q in range(6): pon(im, 3 + q, 12 - q, (122, 84, 48), 1.15); pon(im, 4 + q, 12 - q, (122, 84, 48), .8); pon(im, 3 + q, 13 - q, (122, 84, 48), .65)
    for q in range(5): pon(im, 8 + q, 7 - q, (226, 134, 92), 1.2, ruido=.02); pon(im, 9 + q, 7 - q, (206, 112, 76), ruido=.02); pon(im, 9 + q, 8 - q, (156, 78, 56), ruido=.02)
    pon(im, 13, 2, (248, 190, 150)); pon(im, 2, 13, (90, 60, 36)); pon(im, 3, 14, (70, 46, 30)); pon(im, 2, 14, (80, 54, 34))
    save(im, "item/chisel")
    for n in ("siderite", "pyrite", "anthracite", "perfect_fossil", "ancient_dna"): plano(n, f"item/{n}")
    js(ASSETS / "models/item/chisel.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": m("item/chisel")}})
    # Las que tienen cuerpo se muestran dibujadas, que en miniatura el modelo no se entiende.
    im = lienzo()
    for x, l in ((3, 7), (6, 13), (9, 10), (12, 6)):
        for y in range(1, 1 + l): w = 1 if y > l * .6 else 2; [pon(im, x + s, y, (212, 190, 152), 1.12 if s == 0 else .74) for s in range(w)]
    for x in range(2, 15): pon(im, x, 0, (176, 150, 114)); pon(im, x, 1, (212, 190, 152))
    save(im, "item/stalactite"); plano("stalactite", "item/stalactite")
    im = lienzo()
    for x, y, t in ((3, 9, 4), (8, 10, 4), (6, 5, 4), (11, 6, 3), (2, 5, 3)):
        for a in range(t):
            for b in range(t):
                if t < 4 or (a, b) not in ((0, 0), (0, 3), (3, 0), (3, 3)): pon(im, x + a, y + b, (240, 232, 214), 1.06 - .13 * (a + b), ruido=.01)
    save(im, "item/cave_pearls"); plano("cave_pearls", "item/cave_pearls")
    js(ASSETS / "models/item/cave_column.json", {"parent": "minecraft:block/block", "textures": {"t": m("block/flowstone"), "particle": m("block/flowstone")},
        "elements": [cubo_([4, 3, 4], [12, 13, 12]), cubo_([2, 13, 2], [14, 16, 14]), cubo_([2, 0, 2], [14, 3, 14])]})

    cuevas_propias(SimpleNamespace(**{**locals(), "todas": todas}))
    cuevas_comunes(SimpleNamespace(**{**locals(), "todas": todas}))

    # ---------------- Botín: con cincel, entero. La vivianita se acuerda del tono que tenía.
    con = lambda etiqueta: {"condition": "minecraft:match_tool", "predicate": {"items": f"#{MOD}:{etiqueta}"}}
    seda = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    item = lambda n, *f, **k: {"type": "minecraft:item", "name": n if ":" in n else m(n), **({"functions": list(f)} if f else {}), **k}
    alguno = lambda *e: {"type": "minecraft:alternatives", "children": list(e)}
    botin = lambda n, *pozos: js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": c} for e, c in pozos]})
    cuantos = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}
    fortuna = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}
    cuevas_dificiles(SimpleNamespace(**{**locals(), "todas": todas}))
    mar_petrificado(SimpleNamespace(**{**locals(), "todas": todas}))
    for n in FORMACIONES:
        if n == "vivianite":      # molida se usó de pigmento
            botin(n, (alguno(item(n, {"function": "minecraft:copy_state", "block": m(n), "properties": ["tone"]}, conditions=[con("chisels")]), item("minecraft:blue_dye")), []))
        else: botin(n, (item(n), [con("chisels")]))
    botin("siderite_nodule", (alguno(item("siderite_nodule", conditions=[seda]), item("siderite", fortuna)), []),
          (item("perfect_fossil"), [{"condition": "minecraft:inverted", "term": seda}, {"condition": "minecraft:random_chance", "chance": .06}]))
    botin("pyrite_ore", (alguno(item("pyrite_ore", conditions=[seda]), item("pyrite", cuantos(1, 3), fortuna)), []))
    botin("anthracite_ore", (alguno(item("anthracite_ore", conditions=[seda]), item("anthracite", fortuna)), []))
    botin("iridescent_anthracite", (alguno(item("iridescent_anthracite", conditions=[con("chisels")]), item("iridescent_anthracite", conditions=[seda]), item("anthracite", fortuna)), []))
    js(DATA / "loot_table/blocks/clinker.json", {"type": "minecraft:block", "pools": [g.entrega(m("clinker"), g.sobrevive)]})

    # ---------------- Recetas
    for forma, ticks in (("smelting", 200), ("blasting", 100)):
        js(DATA / f"recipe/iron_from_siderite_{forma}.json", {"type": f"minecraft:{forma}", "category": "misc", "cookingtime": ticks, "experience": .7,
            "ingredient": [{"item": m("siderite")}, {"item": m("siderite_nodule")}], "result": {"id": "minecraft:iron_ingot"}})
    js(DATA / "recipe/chisel.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["C", "S"], "key": {"C": {"item": "minecraft:copper_ingot"}, "S": {"item": "minecraft:stick"}}, "result": {"id": m("chisel"), "count": 1}})
    js(DATA / "recipe/flint_and_steel_from_pyrite.json", {"type": "minecraft:crafting_shapeless", "category": "equipment", "ingredients": [{"item": m("pyrite")}, {"item": "minecraft:flint"}], "result": {"id": "minecraft:flint_and_steel", "count": 1}})

    # ---------------- Etiquetas
    def sumar(ruta, nuevos):
        p = RES / ruta; t = json.loads(p.read_text()) if p.exists() else {"values": []}
        t["values"] += [n for n in ((x if ":" in x else m(x)) for x in nuevos) if n not in t["values"]]; js(p, t)
    js(DATA / "tags/item/chisels.json", {"values": [m("chisel")]})
    # Cuando exista el pico de quitina, se cambia acá.
    js(DATA / "tags/item/mines_anthracite.json", {"values": ["minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe"]})
    js(DATA / "tags/block/formations.json", {"values": [m(n) for n in FORMACIONES + ("iridescent_anthracite",)]})
    sumar("data/minecraft/tags/block/mineable/pickaxe.json", MACIZOS + ("cave_column", "stalactite", "stone_curtain", "fossil_nodule", "nacre_bed", "rippled_sandstone", "fern_shale", "cast_log", "milky_quartz", "loose_rocks", "cracked_rock", "coal_embers", "roasted_siderite_nodule", "red_mudstone", "petrified_seabed", "dunkleosteus_fossil", "bothriolepis_fossil", "hynerpeton_fossil", "eurypterus_fossil", "americaspis_fossil"))
    js(RES / "data/minecraft/tags/block/needs_stone_tool.json", {"values": [m("siderite_nodule"), m("fossil_nodule"), m("roasted_siderite_nodule")]})
    sumar("data/minecraft/tags/item/enchantable/durability.json", ["chisel"])
    sumar("data/minecraft/tags/item/enchantable/mining.json", ["chisel"])
    js(DATA / "tags/block/crumbles.json", {"values": [m(n) for n in ("black_shale", "siderite_nodule", "fossil_nodule", "pyrite_ore", "clinker", "fusulinid_limestone", "peat", "rippled_sandstone", "rooted_clay", "fern_shale", "cast_log", "milky_quartz")]
        + ["#minecraft:base_stone_overworld", "#minecraft:coal_ores", "minecraft:sandstone", "minecraft:clay", "minecraft:mud", "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:gravel"]})
    js(DATA / "tags/block/natural_ground.json", {"values": [f"#{MOD}:crumbles", f"#{MOD}:past_ground", "#c:ores", m("anthracite_ore"), m("iridescent_anthracite"), m("smoldering_peat"), m("cracked_rock"), m("roasted_siderite_nodule"), m("scorched_ground"), m("red_mudstone"), m("petrified_seabed")]})
    sumar("data/minecraft/tags/block/climbable.json", ["stigmaria_root"]); sumar("data/minecraft/tags/block/mineable/shovel.json", ["bubbling_mud", "rooted_clay", "scorched_ground"]); sumar("data/minecraft/tags/block/mineable/axe.json", ["stigmaria_root"])
    p = RES / "data/neoforge/data_maps/item/furnace_fuels.json"; t = json.loads(p.read_text())
    t["values"][m("gas_bottle")] = {"burn_time": 800}
    t["values"][m("anthracite")] = {"burn_time": 6400}; js(p, t)


def cuevas_propias(v):
    """Lo que es de una cueva sola: raíces colgantes, bochas partidas, barro que burbujea, gas y conchas."""
    js, save, m, pon, lienzo, modelo, bloque = v.js, v.save, v.m, v.pon, v.lienzo, v.modelo, v.bloque; ASSETS, DATA = v.ASSETS, v.DATA
    # Raíz: corteza con las cicatrices redondas en espiral, que es lo que distingue a Stigmaria.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            pon(im, x, y, (92, 66, 44), 1.12 - .035 * abs(x - 6) + .05 * math.sin(x * 2.1), ruido=.05)
    for y in range(0, 16, 4):
        for x in range(0, 16, 4):
            a, b = (x + (y // 4) * 2) % 16, y + 1; pon(im, a, b, (46, 32, 24)); pon(im, (a + 1) % 16, b, (134, 100, 68)); pon(im, a, b + 1, (128, 96, 66))
    save(im, "block/stigmaria_root")
    q = random.Random(912)
    for n, tope in (("stigmaria_root", 0), ("stigmaria_root_tip", 6)):      # raicillas: hilos que salen para los costados y caen
        im = lienzo()
        for i in range(15 if not tope else 10):
            y = q.randrange(0, 13) if not tope else q.randrange(0, 8); lado = 1 if i % 2 else -1; x = 7.5 + lado; largo = q.uniform(3, 6.5) * (1 if not tope else 1 - y / 14)
            for k in range(int(largo * 2)): pon(im, x + lado * k * .5, y + (k * .5) ** 1.6 * .22, (150, 116, 78) if k % 3 else (118, 88, 58), 1.1 - k * .03, ruido=.04)
        save(im, f"block/{n}_hairs")
    pelos = lambda: [{"from": [0, 0, 8], "to": [16, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": a}, "shade": False, "faces": {f: {"texture": "#h", "uv": [0, 0, 16, 16]} for f in ("north", "south")}} for a in (45, -45)]
    palo = lambda a, b, y0, y1: {"from": [a, y0, a], "to": [b, y1, b], "faces": v.todas("#t")}
    modelo("stigmaria_root", {"t": m("block/stigmaria_root"), "h": m("block/stigmaria_root_hairs")}, [palo(6.2, 9.8, 0, 16)] + pelos())
    modelo("stigmaria_root_tip", {"t": m("block/stigmaria_root"), "h": m("block/stigmaria_root_tip_hairs")}, [palo(6.5, 9.5, 11, 16), palo(7, 9, 7, 11), palo(7.5, 8.5, 4, 7)] + pelos())
    js(ASSETS / "blockstates/stigmaria_root.json", {"variants": {f"tip={t}": [{"model": m("block/stigmaria_root" + ("_tip" if t == "true" else "")), **({"y": y} if y else {})} for y in (0, 90, 180, 270)] for t in ("true", "false")}})
    js(ASSETS / "models/item/stigmaria_root.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("block/stigmaria_root_hairs")}})
    # Bocha partida: la misma siderita, abierta al medio, con un helecho (son lo más común en Mazon Creek).
    im = bloque("black_shale")
    for y in range(16):
        for x in range(16):
            an = math.atan2(y - 7.5, x - 7.5); d = math.hypot((x - 7.5) / 6.7, (y - 7.6) / 5.6) / (1 + .07 * math.sin(an * 3 + 1) + .05 * math.sin(an * 5))
            if d < 1: pon(im, x, y, (104, 78, 60) if d > .82 else (168, 132, 98), 1.1 - .012 * (x + y), ruido=.04)
            elif d < 1.16: pon(im, x, y, (20, 20, 24))
    for k in range(10):
        x, y = 3.4 + k, 10.2 - k * .52; pon(im, x, y, (52, 36, 30), ruido=.02)
        if k % 2 == 0 and 0 < k < 9:
            for s in (-1, 1):
                for j in range(1, 4 if k < 6 else 3): pon(im, x + j * .35, y + s * j * .95, (66, 46, 36), ruido=.02)
    save(im, "block/fossil_nodule")
    js(ASSETS / "models/block/fossil_nodule.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/fossil_nodule")}})
    js(ASSETS / "blockstates/fossil_nodule.json", {"variants": {"": {"model": m("block/fossil_nodule")}}}); js(ASSETS / "models/item/fossil_nodule.json", {"parent": m("block/fossil_nodule")})
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (58, 54, 50), 1 + .10 * math.sin(x * .8 + 2 * math.sin(y * .5)), ruido=.06)
    for a, b, t in ((3, 4, 2), (11, 3, 1.4), (8, 10, 2.4), (2, 12, 1.3), (13, 13, 1.7)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - a, y - b)
                if d <= t: pon(im, x, y, (28, 26, 26))
                elif d <= t + 1: pon(im, x, y, (92, 84, 72), 1.15 if y < b else .85)
    save(im, "block/bubbling_mud")
    js(ASSETS / "models/block/bubbling_mud.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/bubbling_mud")}})
    js(ASSETS / "blockstates/bubbling_mud.json", {"variants": {"": {"model": m("block/bubbling_mud")}}}); js(ASSETS / "models/item/bubbling_mud.json", {"parent": m("block/bubbling_mud")})
    # El gas no se dibuja: solo partículas.
    js(ASSETS / "models/block/swamp_gas.json", {"textures": {"particle": m("block/bubbling_mud")}}); js(ASSETS / "blockstates/swamp_gas.json", {"variants": {"": {"model": m("block/swamp_gas")}}})
    # Conchas: espirales de goniatites y conos rectos de nautiloideos, con reflejos rosados y verdes sobre blanco.
    im = lienzo(); NACAR = [(236, 224, 218), (226, 206, 214), (206, 224, 216), (240, 232, 210), (212, 212, 230)]
    for y in range(16):
        for x in range(16): pon(im, x, y, NACAR[int((x + 1.6 * math.sin(y * .7)) / 2.2 + y * .4) % 5], .93 + .07 * math.cos(x * 1.57), ruido=.02)
    save(im, "block/nacre_bed")
    im = lienzo()
    for k in range(150):
        t = k / 150 * 4.6 * math.pi; rr = .5 + 6.3 * (t / (4.6 * math.pi)) ** 1.35; x, y = 7.5 + math.cos(t) * rr, 7.5 + math.sin(t) * rr
        for s in range(2 if rr > 3 else 1): pon(im, x + math.cos(t) * s, y + math.sin(t) * s, NACAR[(k // 9) % 5], .82 if k % 9 == 0 else 1.04, ruido=.01)
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0 and math.hypot(x - 7.5, y - 7.5) < 6.4: pon(im, x, y, (150, 128, 120), ruido=.03)
    save(im, "block/nacre_spiral")
    for i in range(3):
        q = random.Random(f"concha{i}"); partes = []; puestas = []
        while len(puestas) < 5:
            t = q.choice((3, 4, 5.5)); x, z = q.uniform(1, 15 - t), q.uniform(1, 15 - t)
            if all(max(abs(x + t / 2 - a), abs(z + t / 2 - c)) > (t + b) / 2 + .2 for a, c, b in puestas): puestas.append((x + t / 2, z + t / 2, t))
        for k, (x, z, t) in enumerate(puestas):
            f = lambda n: round(n, 2)
            if k < 3:   # espiral acostada, más gorda en el medio
                for ancho, y0, y1 in ((t, .2, 1.0), (t * .7, 0, 1.5)):
                    partes.append({"from": [f(x - ancho / 2), y0, f(z - ancho / 2)], "to": [f(x + ancho / 2), y1, f(z + ancho / 2)], "rotation": {"origin": [f(x), 0, f(z)], "axis": "y", "angle": q.choice((0, 22.5, 45, -22.5))},
                        "faces": {**{c: {"texture": "#t", "uv": [0, 0, 6, 2]} for c in ("north", "south", "east", "west")}, "up": {"texture": "#s", "uv": [f(8 - 8 * ancho / t), f(8 - 8 * ancho / t), f(8 + 8 * ancho / t), f(8 + 8 * ancho / t)]}}})
            else:       # cono recto
                for j in range(4):
                    g_ = 2.0 - j * .42; partes.append({"from": [f(x - 4 + j * 2), 0, f(z - g_ / 2)], "to": [f(x - 2 + j * 2), f(g_), f(z + g_ / 2)], "rotation": {"origin": [f(x), 0, f(z)], "axis": "y", "angle": (22.5, -45)[k % 2]}, "faces": {c: {"texture": "#t", "uv": [j * 3, 0, j * 3 + 2, 2]} for c in v.GIROS}})
        modelo(f"nacre_bed_{i}", {"t": m("block/nacre_bed"), "s": m("block/nacre_spiral")}, partes)
    js(ASSETS / "blockstates/nacre_bed.json", {"variants": {f"facing={f}": [{"model": m(f"block/nacre_bed_{i}"), **({"y": y} if y else {})} for i in range(3) for y in (0, 90, 180, 270)] for f in v.GIROS}})
    js(ASSETS / "models/item/nacre_bed.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("block/nacre_spiral")}})
    # Frasco: el de vidrio del juego, con una nube adentro.
    im = lienzo()
    for x, y in ((6, 1), (7, 1), (8, 1), (9, 1)): pon(im, x, y, (128, 92, 60))
    for y in range(2, 15):
        a, b = (6, 9) if y < 5 else (4, 11) if y in (5, 14) else (3, 12)
        for x in range(a, b + 1):
            if x in (a, b) or y == 14: pon(im, x, y, (206, 222, 226), ruido=.02)
            elif y > 5: pon(im, x, y, (158, 178, 92), 1 + .22 * math.sin(x * .9 + y * 1.1), 205)
            else: pon(im, x, y, (190, 206, 170), 1, 120)
    pon(im, 5, 7, (244, 250, 250)); pon(im, 5, 8, (244, 250, 250)); save(im, "item/gas_bottle"); js(ASSETS / "models/item/gas_bottle.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/gas_bottle")}})
    # Botín
    uno = lambda n, **k: {"rolls": 1, "entries": [{"type": "minecraft:item", "name": m(n), **k}]}
    tabla = lambda n, *pozos: js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": list(pozos)})
    sobrevive = v.g.sobrevive
    tabla("stigmaria_root", {**uno("stigmaria_root"), "conditions": sobrevive}); tabla("bubbling_mud", {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:mud"}]})
    tabla("fossil_nodule", uno("siderite"), uno("perfect_fossil"))
    tabla("nacre_bed", uno("nacre_shell", functions=[{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}]))


def cuevas_comunes(v):
    """Lo que tienen todas las cuevas: piedras caídas, goteras, óxido, y lo propio de cada roca."""
    js, save, m, pon, lienzo, modelo, bloque = v.js, v.save, v.m, v.pon, v.lienzo, v.modelo, v.bloque; ASSETS, DATA = v.ASSETS, v.DATA
    f = lambda n: round(n, 2)
    # Piedras sueltas. Lajas chatas en la lutita; en el resto, cascotes. La textura es la de la roca de arriba.
    ROCAS = {"shale": m("block/black_shale"), "sandstone": "minecraft:block/sandstone_top", "limestone": m("block/fusulinid_limestone"), "clinker": m("block/clinker"), "stone": "minecraft:block/stone", "deepslate": "minecraft:block/deepslate",
             "granite": "minecraft:block/granite", "andesite": "minecraft:block/andesite", "tuff": "minecraft:block/tuff", "calcite": "minecraft:block/calcite"}
    formas = {}
    for laja in (True, False):
        for i in range(4):
            q = random.Random(f"piedras{laja}{i}"); partes = []
            for k in range(5 if laja else 7):
                a = q.uniform(3.5, 7.5) if laja else q.uniform(1.4, 4.4); b = a * q.uniform(.6, .95); h = q.uniform(.6, 1.2) if laja else a * q.uniform(.45, .8)
                x, z = q.uniform(a / 2 + .5, 15.5 - a / 2), q.uniform(b / 2 + .5, 15.5 - b / 2); y = q.choice((0, 0, .7, 1.2)) if laja else 0; u, w = q.uniform(0, 16 - a), q.uniform(0, 16 - b)
                lado = lambda n: {"texture": "#t", "uv": [f(u), f(w), f(u + n), f(min(16, w + max(1, h)))]}
                partes.append({"from": [f(x - a / 2), y - .3, f(z - b / 2)], "to": [f(x + a / 2), f(y + h), f(z + b / 2)], "rotation": {"origin": [f(x), 0, f(z)], "axis": "y" if not laja or k % 3 else "x", "angle": q.choice((-45, -22.5, 0, 22.5, 45)) if not laja or k % 3 else q.choice((-22.5, 22.5))},
                    "faces": {"up": {"texture": "#t", "uv": [f(u), f(w), f(u + a), f(w + b)]}, "north": lado(a), "south": lado(a), "east": lado(b), "west": lado(b)}})
            formas[laja, i] = partes
    variantes = {}
    for n, t in ROCAS.items():
        for i in range(4): modelo(f"loose_rocks_{n}_{i}", {"t": t}, formas[n == "shale", i], "solid")
        variantes[f"rock={n}"] = [{"model": m(f"block/loose_rocks_{n}_{i}"), **({"y": y} if y else {})} for i in range(4) for y in (0, 90, 180, 270)]
    js(ASSETS / "blockstates/loose_rocks.json", {"variants": variantes}); js(ASSETS / "models/item/loose_rocks.json", {"parent": m("block/loose_rocks_stone_0")})
    # Manchas: láminas pegadas a la roca.
    def mancha(n, cuantas, color_, borde, a=255, chorrea=False):
        for i in range(cuantas):
            q = random.Random(f"{n}{i}"); im = lienzo(); fase = [q.uniform(0, 6.28) for _ in range(4)]
            for y in range(16):
                for x in range(16):
                    an = math.atan2(y - 7.5, x - 7.5); d = math.hypot(x - 7.5, y - 7.5) / (6.2 * (1 + .22 * math.sin(an * 2 + fase[0]) + .16 * math.sin(an * 3 + fase[1]) + .1 * math.sin(an * 7 + fase[2])))
                    if chorrea and abs(x - 7.5 - 2 * math.sin(fase[3] + y * .3)) < 1.6 + .5 * math.sin(x): d = min(d, .7)
                    if d < 1 and (d < .72 or q.random() < 1.9 - 1.6 * d): pon(im, x, y, q.choice(color_ if d < .75 else borde), 1, int(a * (1 if d < .7 else .72)), ruido=.06)
            save(im, f"block/{n}_{i}")
            modelo(f"{n}_{i}", {"t": m(f"block/{n}_{i}")}, [{"from": [0, .12, 0], "to": [16, .12, 16], "faces": {c: {"texture": "#t", "uv": [0, 0, 16, 16]} for c in ("up", "down")}}], "translucent", ambientocclusion=False)
        js(ASSETS / f"blockstates/{n}.json", {"variants": {f"facing={k}": [{"model": m(f"block/{n}_{i}"), **g_, **({"y": y} if y else {})} for i in range(cuantas) for y in ((0, 90, 180, 270) if k in ("up", "down") else (0,))] for k, g_ in v.GIROS.items()}})
        js(ASSETS / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"block/{n}_0")}})
    mancha("rust_stain", 4, [(168, 84, 36), (190, 104, 44), (142, 66, 32), (206, 128, 60)], [(150, 88, 50), (128, 70, 42)], 225, True)
    mancha("seep", 2, [(34, 40, 44), (44, 54, 60), (28, 32, 38)], [(52, 58, 60)], 165)
    # Arenisca con ondas de corriente: lomos parejos, apenas torcidos, claros del lado de donde venía el agua.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            o = math.sin((y + 1.1 * math.sin(x * math.pi / 8)) * math.pi / 2); pon(im, x, y, (216, 202, 154), 1 + .17 * o - (.10 if o < -.8 else 0), ruido=.025)
    save(im, "block/rippled_sandstone_top")
    js(ASSETS / "models/block/rippled_sandstone.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": m("block/rippled_sandstone_top"), "side": "minecraft:block/sandstone", "bottom": "minecraft:block/sandstone_bottom"}})
    js(ASSETS / "blockstates/rippled_sandstone.json", {"variants": {"": {"model": m("block/rippled_sandstone")}}}); js(ASSETS / "models/item/rippled_sandstone.json", {"parent": m("block/rippled_sandstone")})
    # Arcilla gris con raicillas negras que se abren hacia abajo.
    for i in range(3):
        q = random.Random(f"raices{i}"); im = lienzo()
        for y in range(16):
            for x in range(16): pon(im, x, y, (150, 156, 168), 1 + .05 * math.sin(x * .9 + y * .4), ruido=.03)
        for _ in range(4):
            x, y, a = q.uniform(2, 14), q.uniform(0, 5), q.uniform(-.5, .5)
            for k in range(q.randrange(7, 14)):
                pon(im, x % 16, y, (54, 46, 42), 1.1 if k % 4 else .8, ruido=.05); x += a; y += .9; a += q.uniform(-.35, .35)
                if k % 3 == 1:
                    s = q.choice((-1, 1)); [pon(im, (x + s * j) % 16, y + j * .5, (92, 80, 72), ruido=.04) for j in (1, 2)]
        save(im, f"block/rooted_clay_{i}"); js(ASSETS / f"models/block/rooted_clay_{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/rooted_clay_{i}")}})
    js(ASSETS / "blockstates/rooted_clay.json", {"variants": {"": [{"model": m(f"block/rooted_clay_{i}")} for i in range(3)]}}); js(ASSETS / "models/item/rooted_clay.json", {"parent": m("block/rooted_clay_0")})
    # Helechos marcados: el carbón de la hoja brilla gris sobre la lutita negra.
    for i in range(4):
        q = random.Random(f"helecho{i}"); im = bloque("black_shale")
        for x0, y0, an, largo in ([(2, 14, .75, 15)], [(13, 14, -.6, 14), (4, 6, .2, 6)], [(1, 5, 1.35, 13)], [(8, 15, .05, 14)])[i]:
            for k in range(int(largo)):
                x, y = x0 + math.sin(an) * k, y0 - math.cos(an) * k; pon(im, x, y, (128, 126, 120), ruido=.04)
                hoja = 3.6 * math.sin(math.pi * (k + 1.5) / (largo + 2))
                if k % 2 == 0:
                    for s in (-1, 1):
                        for j in [n * .5 for n in range(2, int(hoja * 2) + 1)]: pon(im, x + math.cos(an) * s * j + math.sin(an) * j * .5, y + math.sin(an) * s * j - math.cos(an) * j * .5, (146, 144, 136), 1.08 - .10 * j, ruido=.04)
        save(im, f"block/fern_shale_{i}"); js(ASSETS / f"models/block/fern_shale_{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/fern_shale_{i}")}})
    js(ASSETS / "blockstates/fern_shale.json", {"variants": {"": [{"model": m(f"block/fern_shale_{i}"), **({"y": y} if y else {})} for i in range(4) for y in (0, 90, 180, 270)]}}); js(ASSETS / "models/item/fern_shale.json", {"parent": m("block/fern_shale_0")})
    # Tronco de piedra: los rombos del Lepidodendron en arenisca, con restos de corteza hecha carbón.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            a, b = (x + y) % 8, (x - y) % 8; borde = a in (0,) or b in (0,)
            pon(im, x, y, (92, 78, 60) if borde else (186, 160, 112), 1.12 if (a, b) in ((4, 4), (3, 4), (4, 3)) else .95 + .02 * a, ruido=.04)
    for x, y in ((3, 2), (4, 2), (12, 9), (12, 10), (7, 13)): pon(im, x, y, (40, 36, 34))
    save(im, "block/cast_log")
    im = lienzo()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5); pon(im, x, y, (48, 42, 38) if d > 7.2 else (110, 90, 66) if d > 6.2 else (204, 184, 136) if d > 2.2 else (150, 126, 88), 1 + .05 * math.sin(d * 3), ruido=.04)
    save(im, "block/cast_log_top")
    js(ASSETS / "models/block/cast_log.json", {"parent": "minecraft:block/cube_column", "textures": {"end": m("block/cast_log_top"), "side": m("block/cast_log")}})
    js(ASSETS / "blockstates/cast_log.json", {"variants": {"axis=y": {"model": m("block/cast_log")}, "axis=z": {"model": m("block/cast_log"), "x": 90}, "axis=x": {"model": m("block/cast_log"), "x": 90, "y": 90}}}); js(ASSETS / "models/item/cast_log.json", {"parent": m("block/cast_log")})
    im = lienzo(); q = random.Random(77)
    for y in range(16):
        for x in range(16): pon(im, x, y, q.choice([(222, 220, 214), (232, 230, 226), (210, 208, 204)]), 1 + .05 * math.sin(x * .7 + y * 1.1), ruido=.02)
    # Fisuras cortas y torcidas, sin dibujo que se repita de un bloque a otro.
    for x0, y0, pasos in ((3, 2, ((1, 0), (1, 1), (0, 1))), (10, 6, ((1, 1), (1, 0), (1, 1), (0, 1))), (5, 11, ((1, 0), (1, 1)))):
        x, y = x0, y0
        for a, b in pasos: pon(im, x, y, (188, 184, 180), ruido=.03); x += a; y += b
    pon(im, 12, 3, (204, 176, 146)); pon(im, 4, 12, (204, 176, 146))
    save(im, "block/milky_quartz"); js(ASSETS / "models/block/milky_quartz.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/milky_quartz")}})
    js(ASSETS / "blockstates/milky_quartz.json", {"variants": {"": {"model": m("block/milky_quartz")}}}); js(ASSETS / "models/item/milky_quartz.json", {"parent": m("block/milky_quartz")})
    # Huellas de anfibio: manos de cuatro dedos y pies de cinco, en dos filas. Salen de la roca.
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (70, 68, 72) if (x + y) % 5 else (58, 56, 60), ruido=.05)
    save(im, "block/footprints"); partes = []
    def pisada(cx, cz, s, dedos):
        partes.append({"from": [f(cx - .8 * s), 15.2, f(cz - .7 * s)], "to": [f(cx + .8 * s), 16, f(cz + .7 * s)]})
        for k in range(dedos):
            x = cx + (k - (dedos - 1) / 2) * .62 * s; largo = (1.5 - abs(k - (dedos - 1) / 2) * .28) * s
            partes.append({"from": [f(x - .2 * s), 15.4, f(cz - .7 * s - largo)], "to": [f(x + .2 * s), 16, f(cz - .7 * s)]})
    for z in (3.8, 11.8): pisada(4.4, z, .95, 4); pisada(4.0, z + 2.6, 1.2, 5)
    for z in (7.8, ): pisada(11.6, z, .95, 4); pisada(12.0, z + 2.6, 1.2, 5)
    pisada(11.6, 15.0, .95, 4)
    for k in range(5): partes.append({"from": [f(7.8 + .5 * math.sin(k)), 15.7, k * 3.3], "to": [f(8.2 + .5 * math.sin(k)), 16, f(k * 3.3 + 2.2)]})      # la cola, arrastrada
    for p in partes: p["faces"] = {c: {"texture": "#t", "uv": [2, 2, 5, 4]} for c in ("down", "north", "south", "east", "west")}
    modelo("footprints", {"t": m("block/footprints")}, partes, "solid")
    js(ASSETS / "blockstates/footprints.json", {"variants": {f"facing={c}": {"model": m("block/footprints"), **({"y": y} if y else {})} for c, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    im = lienzo()
    for cx, cy, s in ((4, 11, 1), (11, 6, 1)):
        for x in range(-2, 3):
            for y in range(0, 3): pon(im, cx + x, cy + y, (108, 104, 110))
        for k in (-2, 0, 2): pon(im, cx + k, cy - 1, (108, 104, 110)); pon(im, cx + k, cy - 2, (88, 84, 90)); k == 0 and pon(im, cx, cy - 3, (88, 84, 90))
    save(im, "item/footprints"); js(ASSETS / "models/item/footprints.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/footprints")}})
    # Botín
    sobrevive = v.g.sobrevive; vacio = lambda n: js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": []})
    vacio("seep"); vacio("rust_stain")
    for n in ("rippled_sandstone", "rooted_clay", "cast_log", "milky_quartz", "footprints"): js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [v.g.entrega(m(n), sobrevive)]})
    js(DATA / "loot_table/blocks/loose_rocks.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": m("loose_rocks"), "functions": [{"function": "minecraft:copy_state", "block": m("loose_rocks"), "properties": ["rock"]}]}], "conditions": sobrevive}]})
    js(DATA / "loot_table/blocks/fern_shale.json", {"type": "minecraft:block", "pools": [v.g.entrega(m("fern_shale"), sobrevive)]})


def cuevas_dificiles(v):
    """La mina de la cordillera y el carbón que arde."""
    js, save, m, pon, lienzo, bloque = v.js, v.save, v.m, v.pon, v.lienzo, v.bloque; ASSETS, DATA = v.ASSETS, v.DATA
    simple = lambda n: (js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}}), js(ASSETS / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}}), js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")}))
    # Roca floja: la textura de cada roca y encima las grietas, bien abiertas, con el borde gastado claro.
    for i in range(3):
        q = random.Random(f"grieta{i}"); im = lienzo(); cx, cy = q.uniform(5, 11), q.uniform(5, 11)
        for rama in range(5):
            an = rama * 6.283 / 5 + q.uniform(-.4, .4); x, y = cx, cy
            for k in range(13):
                pon(im, x, y, (22, 20, 20), a=255, ruido=.05)
                if k < 5: pon(im, x + 1, y, (30, 27, 26), a=255, ruido=.05)
                lx, ly = int(round(x)), int(round(y)) + 1
                if 0 <= lx < 16 and 0 <= ly < 16 and im.getpixel((lx, ly))[3] == 0 and k % 3: pon(im, lx, ly, (158, 152, 144), a=255, ruido=.05)
                x += math.cos(an) * .95; y += math.sin(an) * .95; an += q.uniform(-.55, .55)
        save(im, f"block/crack_overlay_{i}")
    ROCAS = {"shale": m("block/black_shale"), "sandstone": "minecraft:block/sandstone_top", "limestone": m("block/fusulinid_limestone"), "clinker": m("block/clinker"), **{n: f"minecraft:block/{n}" for n in ("stone", "deepslate", "granite", "andesite", "tuff", "calcite")}}
    lados = lambda t: {f: {"texture": t, "cullface": f} for f in ("up", "down", "north", "south", "east", "west")}
    for n, t in ROCAS.items():
        for i in range(3):
            js(ASSETS / f"models/block/cracked_rock_{n}_{i}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"base": t, "crack": m(f"block/crack_overlay_{i}"), "particle": t},
                "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": lados("#base")}, {"from": [0, 0, 0], "to": [16, 16, 16], "faces": lados("#crack")}]})
    js(ASSETS / "blockstates/cracked_rock.json", {"variants": {f"rock={n}": [{"model": m(f"block/cracked_rock_{n}_{i}"), **({"y": y} if y else {})} for i in range(3) for y in (0, 90, 180, 270)] for n in ROCAS}})
    js(ASSETS / "models/item/cracked_rock.json", {"parent": m("block/cracked_rock_stone_0")})
    # Brasas: carbón negro partido en trozos, con lo rojo en las juntas. Late despacio, en cuatro cuadros.
    q = random.Random(404); trozos = [(q.uniform(0, 16), q.uniform(0, 16)) for _ in range(6)]; tira = Image.new("RGBA", (16, 64))
    for cuadro in range(4):
        im = lienzo(); calor = (.82, 1.0, 1.14, .98)[cuadro]
        for y in range(16):
            for x in range(16):
                ds = sorted((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2) ** .5 for a, b in trozos); junta = ds[1] - ds[0]
                if junta < .42: pon(im, x, y, (240, 128, 44), calor, ruido=.04)
                elif junta < 1.0: pon(im, x, y, (176, 58, 22), calor, ruido=.05)
                elif junta < 1.5: pon(im, x, y, (84, 34, 24), calor, ruido=.05)
                else: pon(im, x, y, (44, 38, 38) if (x * 5 + y * 3) % 7 else (96, 90, 86), ruido=.05)
        tira.paste(im, (0, cuadro * 16))
    save(tira, "block/coal_embers"); js(ASSETS / "textures/block/coal_embers.png.mcmeta", {"animation": {"interpolate": True, "frametime": 14}}); simple("coal_embers")
    js(ASSETS / "models/block/coal_smoke.json", {"textures": {"particle": m("block/scorched_ground")}}); js(ASSETS / "blockstates/coal_smoke.json", {"variants": {"": {"model": m("block/coal_smoke")}}})
    # Cañas aplastadas: tubos acostados, unos arriba de otros, con los anillos de hojas del Calamites.
    def tubo(z, y, g, x0, x1, giro=0):
        cara = {"texture": "#t", "uv": [5, x0, 5 + g, x1], "rotation": 90}
        return {"from": [x0, y, z], "to": [x1, y + g, z + g], **({"rotation": {"origin": [8, y, 8], "axis": "y", "angle": giro}} if giro else {}),
                "faces": {**{f: cara for f in ("north", "south", "up", "down")}, **{f: {"texture": "#t", "uv": [5, 5, 5 + g, 5 + g]} for f in ("east", "west")}}}
    for i, tubos in enumerate(([(1, 0, 3, 0, 16), (6, 0, 3, 0, 16, 22.5), (11, .3, 3, 0, 14, -22.5)], [(2, 0, 3, 2, 16, -22.5), (8, 0, 3, 0, 16), (11, 1.5, 3, 1, 15, 22.5)], [(0, 0, 3, 0, 16, 22.5), (5, .6, 3, 0, 12), (12, 0, 3, 0, 16)])):
        js(ASSETS / f"models/block/crushed_reeds_{i}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": m("block/calamites"), "particle": m("block/calamites")}, "elements": [tubo(*t) for t in tubos]})
    js(ASSETS / "blockstates/crushed_reeds.json", {"variants": {f"axis={e}": [{"model": m(f"block/crushed_reeds_{i}"), **({"y": y} if y else {})} for i in range(3) for y in giros] for e, giros in (("x", (0, 180)), ("z", (90, 270)))}})
    js(ASSETS / "models/item/crushed_reeds.json", {"parent": m("block/crushed_reeds_0")})
    js(DATA / "loot_table/blocks/crushed_reeds.json", {"type": "minecraft:block", "pools": [v.g.entrega(m("crushed_reeds"), v.g.sobrevive)]})
    # Ramas secas enredadas: palitos cruzados, los de atrás más oscuros, con huecos.
    im = lienzo(); q = random.Random(812)
    for tono, cuantos in (((44, 36, 30), 13), ((74, 61, 49), 11), ((108, 92, 74), 8)):
        for _ in range(cuantos):
            x, y, a = q.uniform(0, 16), q.uniform(0, 16), q.uniform(0, 6.28)
            for _ in range(q.randint(6, 13)):
                f = q.uniform(.9, 1.1); im.putpixel((int(x) % 16, int(y) % 16), tuple(int(k * f) for k in tono) + (255,))
                x += math.cos(a) * .9; y += math.sin(a) * .9; a += q.uniform(-.3, .3)
    save(im, "block/dead_boughs")
    js(ASSETS / "models/block/dead_boughs.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout", "textures": {"all": m("block/dead_boughs")}})
    js(ASSETS / "blockstates/dead_boughs.json", {"variants": {"": {"model": m("block/dead_boughs")}}})
    js(ASSETS / "models/item/dead_boughs.json", {"parent": m("block/dead_boughs")})
    js(DATA / "loot_table/blocks/dead_boughs.json", {"type": "minecraft:block", "pools": [v.g.entrega(m("dead_boughs"), v.g.sobrevive)]})
    # Suelo quemado: negro, con ceniza clara y algo de tierra roja. La boca de humo tiene una grieta que se ve caliente en el fondo.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            o = math.sin(x * .7 + 1.7 * math.sin(y * .45)) + math.sin(y * .9 + x * .2); pon(im, x, y, (40, 35, 33) if o < .9 else (98, 92, 88) if o > 1.45 else (62, 45, 38), ruido=.09)
    save(im, "block/scorched_ground"); simple("scorched_ground")
    y = 7.5
    for x in range(1, 15):
        for s in (-2, -1, 0, 1, 2):
            if abs(s) <= 2.2 - abs(x - 7.5) * .24: pon(im, x, y + s, (206, 78, 24) if s == 0 and 4 < x < 11 else (18, 14, 13) if abs(s) < 2 else (178, 160, 96), ruido=.05)
        y += (.5, -.3, .4, -.6)[x % 4]
    save(im, "block/scorched_vent")
    js(ASSETS / "models/block/scorched_vent.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": m("block/scorched_vent"), "side": m("block/scorched_ground"), "bottom": m("block/scorched_ground")}})
    js(ASSETS / "blockstates/scorched_ground.json", {"variants": {**{"vent=false": [{"model": m("block/scorched_ground"), **({"y": g_} if g_ else {})} for g_ in (0, 90, 180, 270)]}, "vent=true": [{"model": m("block/scorched_vent"), **({"y": g_} if g_ else {})} for g_ in (0, 90)]}})
    # Siderita tostada: la misma bocha, roja oscura y partida en gajos por el calor, metida en la roca cocida.
    for n in range(6):
        vieja = Image.open(ASSETS / f"textures/block/siderite_nodule_{n}.png").convert("RGBA"); im = bloque("clinker"); q = random.Random(8200 + n)
        for y in range(16):
            for x in range(16):
                if v.BOCHAS[n][y][x]:
                    p = vieja.getpixel((x, y)); luz_ = (p[0] + p[1] + p[2]) / 262
                    # Se rajó en gajos, y por la raja se ve el rojo vivo del óxido.
                    raja = abs(math.sin(x * .55 + 1.3 * math.sin(y * .5 + n) + n)) < .16
                    pon(im, x, y, (196, 74, 48) if raja else q.choice([(74, 30, 32), (84, 34, 34), (64, 28, 32)]), luz_, ruido=.05)
                elif any(0 <= x + a < 16 and 0 <= y + b < 16 and v.BOCHAS[n][y + b][x + a] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): pon(im, x, y, (44, 20, 20))
        save(im, f"block/roasted_siderite_nodule_{n}")
    for i in range(4):
        viejo = (ASSETS / f"models/block/siderite_nodule_{i}.json").read_text()
        js(ASSETS / f"models/block/roasted_siderite_nodule_{i}.json", json.loads(viejo.replace("siderite_nodule", "roasted_siderite_nodule")))
    js(ASSETS / "blockstates/roasted_siderite_nodule.json", {"variants": {"": [{"model": m(f"block/roasted_siderite_nodule_{i}"), **({"y": g_} if g_ else {})} for i in range(4) for g_ in (0, 90, 180, 270)]}})
    js(ASSETS / "models/item/roasted_siderite_nodule.json", {"parent": m("block/roasted_siderite_nodule_0")})
    save(v.piedra([(132, 50, 40), (104, 36, 34), (158, 72, 54)], (6.2, 5.2), ((5, 5), (6, 5), (9, 8))), "item/roasted_siderite"); v.plano("roasted_siderite", "item/roasted_siderite")
    # Botín: la roca floja se deshace en piedras.
    piedras = [{"type": "minecraft:item", "name": m("loose_rocks"), "functions": [{"function": "minecraft:copy_state", "block": m("cracked_rock"), "properties": ["rock"]}]}]
    js(DATA / "loot_table/blocks/cracked_rock.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": piedras, "conditions": v.g.sobrevive}]})
    v.botin("coal_embers", (v.item("minecraft:charcoal"), []))
    js(DATA / "loot_table/blocks/scorched_ground.json", {"type": "minecraft:block", "pools": [v.g.entrega(m("scorched_ground"), v.g.sobrevive)]})
    v.botin("roasted_siderite_nodule", (v.alguno(v.item("roasted_siderite_nodule", conditions=[v.seda]), v.item("roasted_siderite", v.fortuna)), []))
    for forma, ticks in (("smelting", 200), ("blasting", 100)):
        js(DATA / f"recipe/iron_from_roasted_siderite_{forma}.json", {"type": f"minecraft:{forma}", "category": "misc", "cookingtime": ticks, "experience": 1.0,
            "ingredient": [{"item": m("roasted_siderite")}, {"item": m("roasted_siderite_nodule")}], "result": {"id": "minecraft:iron_ingot", "count": 2}})
    js(DATA / "tags/block/pit_props.json", {"values": ["#minecraft:logs", "#minecraft:fences"]})


def mar_petrificado(v):
    """La roca del Devónico y del Silúrico, y los cinco animales enteros en su losa."""
    js, save, m, pon, lienzo = v.js, v.save, v.m, v.pon, v.lienzo; ASSETS, DATA = v.ASSETS, v.DATA
    from PIL import ImageDraw
    fondo = lambda n, x, y, q: {"red": (112, 52, 42), "black": (43, 44, 50), "lime": (108, 107, 98)}[n]
    def roca(n, w, h, semilla):
        """Barro o caliza en capas finas."""
        q = random.Random(semilla); im = Image.new("RGBA", (w, h)); capa = [q.uniform(.88, 1.1) for _ in range(h // 2 + 2)]
        for y in range(h):
            for x in range(w):
                k = capa[int(y + 1.2 * math.sin(x * math.pi / 8 + 1)) // 2 % len(capa)] * q.uniform(.94, 1.06); c = fondo(n, x, y, q)
                im.putpixel((x, y), tuple(min(255, int(a * k)) for a in c) + (255,))
        return im
    def cubo(n): js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}}); js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")})
    im = roca("red", 16, 16, 5)
    for x, y in ((3, 4), (10, 9), (6, 13), (13, 2)): im.putpixel((x, y), (146, 124, 100, 255)); im.putpixel((x + 1, y), (132, 106, 86, 255))      # nódulos claros de suelo seco
    save(im, "block/red_mudstone"); cubo("red_mudstone"); js(ASSETS / "blockstates/red_mudstone.json", {"variants": {"": {"model": m("block/red_mudstone")}}})
    # Fondo de mar: valvas de braquiópodo, tallos de crinoideo en rodajas, un trilobites y coral cuerno.
    for i in range(3):
        q = random.Random(70 + i); im = roca("lime", 16, 16, 40 + i); d = ImageDraw.Draw(im); claro, osc = (146, 143, 129, 255), (66, 64, 58, 255)
        # Abanicos con costillas, coral cuerno y rodajas de tallo, en distintas poses.
        SELLOS = (("..a.a..", ".aababa", "abababa", ".ababa.", "..aba..", "...a..."), ("..aa", ".aba", "abba", "aba.", ".a.."), (".aa.", "abba", "a.ba", ".aa."), ("a....", "aa...", ".aba.", "..aba", "...aa"))
        for k_, (sx, sy) in enumerate(((1 + i, 1), (10 - i, 2 + i), (2, 10 - i), (9, 9 + i % 2))):
            sello = SELLOS[(k_ + i) % 4]
            for fy, fila in enumerate(sello if (k_ + i) % 3 else sello[::-1]):
                for fx, c in enumerate(fila):
                    if c != "." and sx + fx < 16 and sy + fy < 16: im.putpixel((sx + fx, sy + fy), claro if c == "a" else (120, 116, 103, 255))
        save(im, f"block/petrified_seabed_{i}"); js(ASSETS / f"models/block/petrified_seabed_{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/petrified_seabed_{i}")}})
    js(ASSETS / "blockstates/petrified_seabed.json", {"variants": {"": [{"model": m(f"block/petrified_seabed_{i}"), **({"y": y} if y else {})} for i in range(3) for y in (0, 90, 180, 270)]}}); js(ASSETS / "models/item/petrified_seabed.json", {"parent": m("block/petrified_seabed_0")})

    # ---- Los animales. Se dibujan al cuádruple y se achican, así las curvas quedan limpias; el relieve sale de comparar con el vecino.
    E = 4
    class Losa:
        def __init__(s, w, h): s.w, s.h = w, h; s.im = Image.new("L", (w * E, h * E), 0); s.d = ImageDraw.Draw(s.im)
        def p(s, pts, a): s.d.polygon([(x * E, y * E) for x, y in pts], fill=a)
        def o(s, x, y, rx, ry, a): s.d.ellipse(((x - rx) * E, (y - ry) * E, (x + rx) * E, (y + ry) * E), fill=a)
        def l(s, pts, g, a): s.d.line([(x * E, y * E) for x, y in pts], fill=a, width=max(1, int(g * E)), joint="curve"); [s.o(x, y, g / 2, g / 2, a) for x, y in pts]
        def color(s, hueso, semilla):
            a = s.im.resize((s.w, s.h), Image.BOX); q = random.Random(semilla); sale = Image.new("RGBA", (s.w, s.h)); A = lambda x, y: a.getpixel((x, y)) if 0 <= x < s.w and 0 <= y < s.h else 0
            for y in range(s.h):
                for x in range(s.w):
                    n = A(x, y)
                    if n > 70:
                        k = .42 + .58 * n / 230 + (A(x, y) - A(x - 1, y - 1)) / 420 - (A(x, y) - A(x + 1, y + 1)) / 520; sale.putpixel((x, y), tuple(max(0, min(255, int(c * k * q.uniform(.95, 1.05)))) for c in hueso) + (255,))
                    elif max(A(x - 1, y - 1), A(x - 1, y), A(x, y - 1)) > 110: sale.putpixel((x, y), (0, 0, 0, 120))      # sombra: el hueso sobresale
            return sale
    def dunkleosteus():
        s = Losa(48, 32)
        s.p([(24, 6), (31, 3.5), (40, 4), (46.5, 8), (47, 22), (42, 27), (33, 28), (27, 25), (25, 17)], 190)      # coraza del tronco
        s.l([(29, 5), (30.5, 14), (28.5, 25)], .9, 90); s.l([(38, 4), (39, 14), (36, 27)], .9, 95); s.l([(30, 14.5), (47, 15.5)], .9, 100)
        s.p([(2, 13), (5, 8), (11, 4.5), (18, 3.5), (23.5, 6), (24.4, 13), (23, 19), (17, 20), (12, 17.5), (6, 18), (2.5, 17)], 225)      # techo del cráneo
        s.l([(12, 5), (14, 11), (22, 13)], .8, 120); s.l([(14, 11), (12, 17)], .8, 120)
        s.o(8.6, 11.2, 3.3, 3.2, 40); s.o(8.6, 11.2, 2.4, 2.3, 200); s.o(8.6, 11.2, 1.2, 1.2, 25)      # ojo con su anillo de hueso
        s.p([(2.2, 16.5), (6.5, 17.5), (6.2, 20.5), (4.4, 24), (3.2, 20)], 250); s.p([(6.6, 17.6), (13, 17.8), (12, 20.4), (7.4, 20)], 235)      # colmillo y cuchilla de arriba
        s.p([(5.6, 20.8), (7.2, 25), (12, 23.2), (20, 22), (24, 21), (25, 24), (18, 28), (9, 29.6), (5, 27.5)], 240)      # mandíbula, con su punta
        return s
    def bothriolepis():
        s = Losa(32, 16)
        s.p([(27.5, 7), (31.5, 5.5), (31, 8), (31.5, 10.5), (27.5, 9.4)], 120); s.p([(20, 5.6), (28, 7), (28, 9.2), (20, 10.6)], 130)      # cola, con escamas flojas
        for x in (22, 24, 26): s.l([(x, 6), (x, 10)], .5, 80)
        s.p([(9, 3.4), (13, 2.6), (19, 3.6), (22, 6), (22, 10.2), (19, 12.6), (13, 13.5), (9, 12.7)], 215); s.l([(9.5, 8), (21.5, 8)], .7, 130); s.l([(14.5, 3), (15.5, 8), (14.5, 13)], .7, 120)
        s.p([(1.2, 6), (3, 3.6), (8.4, 3), (8.4, 13), (3, 12.4), (1.2, 10)], 235); s.o(4.9, 8, 1.3, 2.2, 45); s.o(4.9, 7, .6, .6, 200); s.o(4.9, 9, .6, .6, 200)      # los dos ojos juntos, arriba
        for a in (-1, 1):
            q = 8 + a * 5; s.l([(10, q), (13.4, q + a * 1.9)], 1.7, 245); s.l([(14.2, q + a * 2), (20.5, q + a * .9)], 1.2, 225)      # brazo con codo
        return s
    def hynerpeton():
        s = Losa(48, 32)
        eje = lambda t: (12 + t * 34, 16 + 3.2 * math.sin(t * 4.4))
        for i in range(7):      # costillas cortas
            x, y = eje(.13 + i * .058); g = 5.2 * math.sin(math.pi * (i + 2) / 10)
            for a in (-1, 1): s.l([(x, y), (x + .9, y + a * g)], .8, 200)
        for i in range(7):      # aleta de la cola
            t = .64 + i * .055; x, y = eje(t); g = 5 * math.sin(math.pi * min(1, (i + 2) / 8.5)); s.l([(x, y), (x + 1.2, y - g)], .7, 165); s.l([(x, y), (x + 1.2, y + g * .75)], .7, 165)
        for i in range(40): x, y = eje(i / 39); s.o(x, y, .55, .95 - i * .008, 245)
        s.p([(1.5, 16), (2.6, 12.8), (6, 10.4), (10, 9.9), (12.2, 11.6), (12.2, 20.6), (10, 22.2), (6, 21.6), (2.6, 19.2)], 230)      # cráneo chato
        s.o(6.6, 13.9, 1.2, 1.2, 25); s.o(6.6, 18.1, 1.2, 1.2, 25); s.l([(3.4, 16), (11.4, 16)], .5, 140)
        for x0, a, dx in ((14.5, -1, -1.6), (14.5, 1, -1.6), (31.5, -1, 1.8), (31.5, 1, 1.8)):
            y0 = 16 + (0 if x0 < 20 else 1.6); s.l([(x0, y0 + a * 1.4), (x0 + dx, y0 + a * 6)], 1.5, 240); s.l([(x0 + dx, y0 + a * 6.4), (x0 + dx * .1, y0 + a * 9.8)], 1.1, 225)
            for k in range(4): s.l([(x0 + dx * .1, y0 + a * 9.8), (x0 - 3.4 + k * 2.1, y0 + a * (12 + .8 * math.sin(k * 1.05)))], .65, 225)
        s.o(14.6, 16.2, 1.5, 4.2, 200); s.o(31.6, 17.6, 1.3, 2.6, 195)      # cinturas
        for i in range(40): x, y = eje(i / 39); s.o(x, y, .4, .55, 250)
        return s
    def eurypterus():
        s = Losa(32, 32)
        for a in (-1, 1):
            X = lambda d: 16 + a * d
            for k, (y, g) in enumerate(((5.6, 5), (7, 6.6), (8.6, 8))): s.l([(X(4.5), y), (X(g + 1), y - 1.6 + k * .7), (X(g + 2.4), y + .6 + k)], .75, 165)
            s.l([(X(4.6), 10), (X(8.4), 12), (X(11), 15.4)], 1.5, 200); s.p([(X(10.2), 14.4), (X(13.6), 16), (X(14.2), 19.6), (X(12), 21), (X(10), 18.6)], 225)      # el remo
        ancho = [5.4, 6, 6, 5.6, 4.8, 3.6, 2.9, 2.4]      # ocho anillos: los doce de verdad no entran en esta escala
        for i, w in enumerate(ancho):
            y = 11 + i * 2; s.p([(16 - w, y + 1), (16 + w, y + 1), (16 + w * .9, y + 2), (16 - w * .9, y + 2)], 105); s.p([(16 - w, y), (16 + w, y), (16 + w * .96, y + 1.25), (16 - w * .96, y + 1.25)], 235)
        s.p([(14.9, 26.8), (17.1, 26.8), (16, 32)], 240)      # el aguijón, que en este animal no pica
        s.p([(10.8, 10.9), (10.8, 5), (12.4, 2.6), (16, 1.8), (19.6, 2.6), (21.2, 5), (21.2, 10.9)], 220)
        for a in (-1, 1): s.o(16 + a * 2.6, 5.8, 1, 1.5, 40); s.o(16 + a * 2.7, 5.8, .5, .9, 180)
        return s
    def americaspis():
        s = Losa(16, 16); s.p([(7, 12), (9, 12), (9.4, 14.4), (10.6, 15.8), (5.6, 15.8), (6.7, 14.4)], 140)
        s.o(8, 7, 4.4, 6.4, 225)
        for d in (-3, -1.5, 0, 1.5, 3): s.l([(8 + d * .55, 1.8 + abs(d) * .5), (8 + d, 7), (8 + d * .6, 12.4 - abs(d) * .4)], .7, 90)      # estrías a lo largo
        for a in (-1, 1): s.o(8 + a * 3.3, 4.2, .9, .9, 5)
        return s
    HUESO = {"black": (226, 206, 168), "red": (232, 220, 196), "lime": (122, 88, 64)}
    ESPECIES = {"dunkleosteus": (3, 2, "black", dunkleosteus), "bothriolepis": (2, 1, "red", bothriolepis), "hynerpeton": (3, 2, "red", hynerpeton), "eurypterus": (2, 2, "lime", eurypterus), "americaspis": (1, 1, "lime", americaspis)}
    for i, (n, (w, h, donde, hacer)) in enumerate(ESPECIES.items()):
        animal = hacer().color(HUESO[donde], 900 + i); losa = roca(donde, w * 16, h * 16, 300 + i); losa.alpha_composite(animal); save(roca(donde, 16, 16, 500 + i), f"block/{n}_fossil_side")
        variantes = {}
        for parte in range(6):
            a, b = parte % w, parte // w
            if parte < w * h:
                save(losa.crop((a * 16, (h - 1 - b) * 16, a * 16 + 16, (h - b) * 16)), f"block/{n}_fossil_{parte}")
                js(ASSETS / f"models/block/{n}_fossil_{parte}.json", {"parent": "minecraft:block/orientable", "textures": {"front": m(f"block/{n}_fossil_{parte}"), "side": m(f"block/{n}_fossil_side"), "top": m(f"block/{n}_fossil_side")}})
            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)): variantes[f"facing={f},part={parte}"] = {"model": m(f"block/{n}_fossil_{parte if parte < w * h else 0}"), **({"y": y} if y else {})}
        js(ASSETS / f"blockstates/{n}_fossil.json", {"variants": variantes})
        lado = max(w, h) * 16; icono = Image.new("RGBA", (lado, lado)); icono.paste(losa, ((lado - w * 16) // 2, (lado - h * 16) // 2)); save(icono, f"item/{n}_fossil")
        js(ASSETS / f"models/item/{n}_fossil.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"item/{n}_fossil")}})
        v.botin(f"{n}_fossil", (v.item(f"{n}_fossil"), [v.con("chisels")]))
    js(DATA / "tags/item/ancient_fossils.json", {"values": [m(f"{n}_fossil") for n in ESPECIES]})
    for n in ("red_mudstone", "petrified_seabed"): js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [v.g.entrega(m(n), v.g.sobrevive)]})
