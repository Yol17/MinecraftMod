"""Las páginas de los titanes en el cuaderno: los apuntes, escritos como a mano, y los dibujos a lápiz, hechos con los modelos y las animaciones de verdad.
Lo llama generar_recursos.py. Cada ataque es un TitanMove y cada punto débil un TitanSecret: tienen que estar todos."""
import json, math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from ver_modelos import Escena, A

# ataque: nombre, pista (la primera vez que te mata), cómo evitarlo (inglés, castellano)
ATAQUES = {
"charge": (("Charge", "Embestida"), ("Just before, it raised its tail and scraped the peat.", "Justo antes levantó la cola y raspó la turba."),
    ("Once it scrapes, it no longer turns. I wait for the last moment and step aside.", "Cuando raspa ya no dobla más. Espero hasta lo último y me corro al costado.")),
"eruption": (("From below", "Desde abajo"), ("It got me from below. Next time I watch the embers.", "Me agarró desde abajo. La próxima, miro las brasas."),
    ("The embers trail me and close in a ring. When the ring closes, I run out of it.", "El rastro de brasas me sigue y se cierra en un círculo. Cuando se cierra, salgo corriendo de ahí.")),
"siege": (("The siege", "El acoso"), ("It goes in and out, in and out. It came up right where I was heading.", "Entra y sale, entra y sale. Salió justo donde yo iba."),
    ("Nothing stops it. It guesses where I'm going, so I run and change direction every time it shakes. About twelve seconds and it's over.", "No hay con qué pararla. Adivina para dónde voy: corro, y cambio de rumbo cada vez que tiembla. Son unos doce segundos.")),
"roll": (("The wheel", "La rueda"), ("It curls up slowly, and then nothing stops it: it ran over the trees.", "Se enrosca despacio y después no la para nada: se llevó los árboles por delante."),
    ("It turns wide. I let it come and cross to the other side at the last moment, never straight ahead of it.", "Dobla abierta. La dejo venir y cruzo para el otro lado a último momento. Nunca corro derecho adelante.")),
"thrash": (("The thrashing", "La sacudida"), ("I stayed glued to its side. It hissed and shook all over.", "Me quedé pegado a su costado. Siseó y se sacudió entera."),
    ("A couple of seconds beside it and out. When it hisses, I should already be far away.", "Un par de segundos al lado y afuera. Cuando sisea, ya tengo que estar lejos.")),
"wildfire": (("The peat burns", "Arde la turba"), ("It stood up, and the embers ran along the ground to the edge. There was no way out on the ground.", "Se paró, y las brasas corrieron por el suelo hasta el borde. Por el piso no había salida."),
    ("Running is useless: the whole crater burns. I climb onto a stump or a root. Wood holds, peat doesn't.", "Correr no sirve: arde el cráter entero. Me subo a un tocón o a una raíz. La madera aguanta, la turba no.")),
"bite": (("Bite", "Mordisco"), ("Just before, the mud stopped bubbling.", "Justo antes, el barro dejó de burbujear."),
    ("When it swims, it bubbles. If the bubbles stop close by, I jump sideways: it bites in a straight line.", "Nadando hace burbujas. Si se cortan cerca, salto de costado: muerde derecho.")),
"leap": (("The leap", "El salto"), ("It hunched up like a spring, its eyes lit. I thought dry land was safe.", "Se juntó como un resorte, con los ojos encendidos. Pensé que en lo seco estaba a salvo."),
    ("It lands where I was going to be. I get out from under it sideways, just before it falls.", "Cae donde yo iba a estar. Salgo de abajo de costado, justo antes de que caiga.")),
"wave": (("Mud wave", "Ola de barro"), ("It stood up, puffed its throat and dropped on its belly.", "Se paró, infló el cuello y cayó de panza."),
    ("I can't outrun the wave, but it's low: I jump when it reaches me. Later on, there are two.", "A la ola no le gano corriendo, pero es bajita: la salto cuando llega. Más adelante vienen dos.")),
"spit": (("Spit", "Escupida"), ("It threw its head back, cheeks swollen and mouth shut. Then I couldn't see a thing.", "Echó la cabeza para atrás, con los cachetes inflados y la boca cerrada. Después no vi nada."),
    ("It aims ahead of me. I stop or change direction when it spits. If it hits, water washes it off.", "Me apunta adelantado. Freno o cambio de rumbo cuando escupe. Si me da, el agua lo lava.")),
"tail": (("Tail sweep", "Coletazo"), ("It turned its back on me. It wasn't leaving.", "Me dio la espalda. No era para irse."),
    ("It sweeps everything except what's in front of its snout. Either I back off, or I get in front.", "Barre todo menos lo que tiene adelante de la trompa. O me alejo, o me le pongo de frente.")),
"feint": (("False bubbles", "Burbujas falsas"), ("I was watching the bubbles. It came out behind me.", "Estaba mirando las burbujas. Salió por atrás."),
    ("Too many bubbles, all in one place, are a trick. I turn my back on them: it comes from the other side.", "Muchas burbujas juntas y quietas son un engaño. Les doy la espalda: viene del otro lado.")),
"drag": (("To the bottom", "Al fondo"), ("Now it doesn't let go. It took me under and I ran out of air.", "Ahora no suelta. Me llevó abajo y me quedé sin aire."),
    ("Three hits on the head and it lets go. Or I hook onto something and it can't hold me.", "Tres golpes en la cabeza y me suelta. O clavo el gancho en algo, y no me puede llevar.")),
"swat": (("It throws it back", "Me lo devuelve"), ("I threw several bottles in a row. The last one came back.", "Le tiré varios frascos seguidos. El último volvió."),
    ("It lets one go by; the second it sends back with its tail. Bottles are not to be wasted: one, and at the right moment.", "Uno lo deja pasar; el segundo lo devuelve de un coletazo. Los frascos no se tiran por tirar: uno, y en el momento justo.")),
"whirlpool": (("The whirlpool", "El remolino"), ("It went to the middle and spun faster and faster. It dragged me even on the shore.", "Se fue al medio y giró cada vez más rápido. Me arrastró hasta en la orilla."),
    ("It pulls harder than I run. I drive the hook into something firm and hold on until it stops.", "Tira más fuerte de lo que corro. Clavo el gancho en algo firme y aguanto apretado hasta que para.")),
"pass": (("The dive", "La pasada"), ("It stopped in mid-air with its four wings open. It was aiming.", "Se paró en el aire con las cuatro alas abiertas. Estaba apuntando."),
    ("It comes straight. I move aside at the end, crouched so the wind doesn't take me. Sometimes it comes back two or three times.", "Viene derecho. Me corro al final, agachado para que el viento no me lleve. A veces vuelve dos o tres veces.")),
"flap": (("Wing beat", "Aletazo"), ("I was too close when it raised its wings.", "Estaba muy cerca cuando levantó las alas."),
    ("If the wings go up, I crouch and hold on, or I get away before they come down.", "Si levanta las alas, me agacho y aguanto, o me voy antes de que las baje.")),
"discharge": (("Discharge", "Descarga"), ("My hair stood on end. It hummed higher and higher.", "Se me erizó el pelo. Zumbaba cada vez más agudo."),
    ("It reaches about five blocks all around. When it hums, I get away; if I'm on its back, I let go.", "Llega a unos cinco bloques alrededor. Cuando zumba, me alejo; si estoy en su lomo, me tiro.")),
"bolt": (("The lit tip", "La punta encendida"), ("The tip of the branch glowed blue. I went to look.", "La punta de la rama se puso celeste. Fui a mirar."),
    ("The lightning strikes there. Without the full chitin armour it kills: I stay away.", "Ahí cae el rayo. Sin la quitina completa, mata: no me acerco.")),
"chaser": (("The lightning follows me", "Los rayos me siguen"), ("Sparks at my feet, and then the bolt. I had stood still.", "Chispas a mis pies, y después el rayo. Me había quedado quieto."),
    ("They fall where I was. I keep moving without going back over my steps.", "Caen donde yo estaba. No paro de moverme, y no vuelvo sobre mis pasos.")),
"carry": (("It takes me", "Me lleva"), ("It came with its legs open. It dropped me from very high.", "Vino con las patas abiertas. Me soltó desde muy arriba."),
    ("Three hits and it lets go sooner. Better still: hold the hook down and climb onto its back.", "Tres golpes y me suelta antes. Mejor todavía: aprieto el gancho y me paso a su lomo.")),
"buck": (("It bucks", "Corcovea"), ("It shrieked and shook. I was holding the spear, not the hook.", "Chilló y se sacudió. Yo tenía la lanza en la mano, y no el gancho."),
    ("At the shriek, I hold the hook down until it calms. It may do it twice in a row. If it throws me, it comes straight for me.", "Al chillido, aprieto el gancho hasta que se calma. A veces lo hace dos veces seguidas. Si me tira, viene derecho a buscarme.")),
"tempest": (("The tempest", "La tempestad"), ("All the tips lit up at once. Nowhere on the branches was safe.", "Se encendieron todas las puntas juntas. En las ramas no había dónde estar."),
    ("It can't be dodged. There are hollows in the trunk, beside every platform and at the base: I get in and wait.", "No se esquiva. Hay huecos en el tronco, al lado de cada plataforma y en la base: me meto y espero.")),
}
# punto débil: título, pista (tres muertes en esa fase), lo descubierto
SECRETOS = {
"trunk": (("Its crust", "Las costras"), ("My spear bounces off the crust. Something harder than me has to break it. The trees here are huge…", "La lanza rebota en las costras. Las tiene que romper algo más duro que yo. Los árboles de acá son enormes…"),
    ("When it charges into a big trunk, a crust comes off. I stand so that the tree is behind me, not in front.", "Si embiste un tronco grande, se le cae una costra. Me paro con el árbol atrás mío, no adelante.")),
"gas": (("Under the peat", "Abajo de la turba"), ("It moves lit up under the ground. Swamp gas and embers don't get along.", "Va encendida por abajo del suelo. El gas del pantano y las brasas no se llevan bien."),
    ("I leave a bottle of gas open in its path and move away. It bursts, throws it out and takes two crusts.", "Le dejo un frasco de gas destapado en el camino y me corro. Revienta, la saca y le arranca dos costras.")),
"pit": (("The belly", "La panza"), ("Trees don't stop it any more. And those pits it leaves every time it comes out?", "Los árboles ya no la frenan. ¿Y esos pozos que deja cada vez que sale?"),
    ("I stand behind one of its pits. The wheel falls in, gets stuck and shows its burning belly. Each pit works once.", "Me paro atrás de uno de sus pozos. La rueda se cae adentro, se traba y muestra la panza encendida. Cada pozo sirve una vez.")),
"meat": (("Hunger", "El hambre"), ("In the mud nothing hurts it. It has to come out by itself. What would it come out for, if it saw nobody?", "En el barro no le entra nada. Tiene que salir solo. ¿Por qué saldría, si no viera a nadie?"),
    ("I leave raw meat on the shore and hide far away, crouched. It comes out to eat and doesn't look around. It lasts a few seconds.", "Dejo carne cruda en la orilla y me escondo lejos, agachado. Sale a comer y no mira nada. Dura pocos segundos.")),
"stranded": (("I'm the bait", "La carnada soy yo"), ("It no longer wants meat. It wants me. It throws itself at the dry mounds with everything it has.", "Ya no quiere carne. Me quiere a mí. Se tira con todo a las lomas secas."),
    ("If I wait for it and move at the very last moment, it's left floundering on dry land. The mound falls apart: next time, another one.", "Si lo espero y me corro a último momento, queda pataleando en lo seco. La loma se deshace: la próxima, en otra.")),
"breath": (("It breathes", "Respira"), ("It doesn't come out any more. But it's an amphibian: it has to breathe.", "No sale más. Pero es un anfibio: tiene que respirar."),
    ("Every so often it puts its head out and opens its mouth. A bottle of gas in there and it flies ashore, belly up. Outside of that, it does nothing.", "Cada tanto saca la cabeza y abre la boca. Un frasco de gas ahí adentro y sale volando, panza arriba. Fuera de eso, no le hace nada.")),
"perch": (("It gets tired", "Se cansa"), ("In the air I can't reach it. It can't fly for ever.", "En el aire no la alcanzo. No puede volar para siempre."),
    ("After a few dives it lands on a branch. I climb with the hook and hit it. After three hits it changes branch.", "Después de unas pasadas se posa en una rama. Subo con el gancho y le pego. A los tres golpes cambia de rama.")),
"charged": (("The lightning, in me", "El rayo, en mí"), ("Lightning only makes it stronger. And what if I were the one who took it? Chitin doesn't conduct.", "A ella los rayos la hacen más fuerte. ¿Y si el que lo recibe soy yo? La quitina no conduce."),
    ("With the full chitin armour I stand on the lit tip. I'm left charged for a few seconds: if it dives at me then, it falls stunned.", "Con la quitina completa me paro en la punta encendida. Quedo cargado unos segundos: si me embiste así, cae aturdida.")),
"rope": (("On its back", "En el lomo"), ("It no longer lands. If it won't come down, I'll have to go up.", "No se posa más. Si ella no baja, voy a tener que subir yo."),
    ("While its wings glow it shakes the hook off. After two attacks they go dark and it flies slowly: then the hook holds and reels me in.", "Con las alas encendidas se sacude el gancho. Después de dos ataques se le apagan y vuela despacio: ahí aguanta y me arrastra.")),
}
# titán: lo real, lo inventado
FINAL = {
"arthropleura": (("REAL: it was the largest land arthropod known, over two metres long, a relative of millipedes. It ate plants and lived in these forests.", "REAL: fue el artrópodo terrestre más grande que se conoce, de más de dos metros, pariente de los milpiés. Vivía en estos bosques y comía plantas."),
    ("INVENTED: this one. None measured twenty metres, had embers inside or rolled into a wheel to run people over.", "INVENTADO: este. Ninguno medía veinte metros, tenía brasas adentro ni se hacía rueda para atropellar a nadie.")),
"pholiderpeton": (("REAL: an amphibian up to four metres long, with an eel's body and small legs. One was found inside a hollow Lepidodendron trunk.", "REAL: un anfibio de hasta cuatro metros, con cuerpo de anguila y patas chiquitas. A uno lo encontraron adentro de un tronco hueco de Lepidodendron."),
    ("INVENTED: its size, the whirlpool, the bubbles to fool me. And no fossil tells us whether it spat.", "INVENTADO: el tamaño, el remolino y las burbujas para engañarme. Y ningún fósil cuenta si escupía.")),
"meganeura": (("REAL: a relative of dragonflies about 70 centimetres from wing to wing, one of the largest insects ever. It hunted other insects in flight.", "REAL: pariente de las libélulas, de unos 70 centímetros de ala a ala, uno de los insectos más grandes que hubo. Cazaba otros insectos en vuelo."),
    ("INVENTED: this one is twenty times bigger. And no insect calls lightning, luckily.", "INVENTADO: esta es veinte veces más grande. Y por suerte ningún insecto llama a los rayos.")),
}
TEXTOS = {f"notebook.move.{k}{s}": v for k, q in ATAQUES.items() for s, v in zip(("", ".clue", ".how"), q)}
TEXTOS |= {f"notebook.secret.{k}{s}": v for k, q in SECRETOS.items() for s, v in zip(("", ".hint", ".found"), q)}
TEXTOS |= {f"notebook.titan.{k}{s}": v for k, q in FINAL.items() for s, v in zip((".real", ".invented"), q)}
TEXTOS |= {
"screen.titans": ("Titans", "Titanes"), "screen.titan_attacks": ("What it does", "Lo que hace"), "screen.titan_secrets": ("Where it hurts", "Dónde le duele"),
"screen.titan_empty": ("I haven't seen it yet. Only its outline.", "Todavía no lo enfrenté. Solo le conozco la sombra."),
"screen.titan_seen": ("This is how it gets ready.", "Así se prepara."), "screen.titan_new": ("new", "nuevo"), "screen.titan_done": ("Beaten", "Vencido"), "screen.titan_facts": ("What it was like", "Cómo era de verdad"),
"effect.mud_eyes": ("Mud in the Eyes", "Barro en los ojos"), "effect.charged": ("Charged", "Cargado"),
}

# ================================================================ dibujos
ANCHO, ALTO = 384, 216
TINTA = np.array((62, 42, 26), float)


def giro(x, y, z):
    x, y, z = (math.radians(v) for v in (x, y, z)); s, c = math.sin, math.cos
    X = np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]]); Y = np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]]); Z = np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]])
    return Z @ Y @ X


class Bicho:
    """Un titán con una animación congelada en un instante, en las mismas coordenadas que el juego: la cabeza a -z, "y" para arriba."""
    def __init__(self, nombre):
        self.geo = json.loads((A / f"geo/entity/titan_{nombre}.geo.json").read_text())["minecraft:geometry"][0]
        self.anim = json.loads((A / f"animations/entity/titan_{nombre}.animation.json").read_text())["animations"]
        t = Image.open(A / f"textures/entity/titan_{nombre}.png").convert("RGBA"); self.tex = np.asarray(t).astype(float); self.k = self.geo["description"]["texture_width"], self.geo["description"]["texture_height"]

    def _valor(self, canal, t):
        if canal is None: return np.zeros(3)
        if isinstance(canal, (list, int, float)): return np.array(canal if isinstance(canal, list) else [canal] * 3, float)
        ks = sorted((float(k), v) for k, v in canal.items() if k.replace(".", "").isdigit())
        if not ks: return np.array(canal.get("vector", (0, 0, 0)), float)
        v = lambda q: np.array(q["vector"] if isinstance(q, dict) else q, float)
        antes = [q for q in ks if q[0] <= t] or ks[:1]; desp = [q for q in ks if q[0] >= t] or ks[-1:]; a, b = antes[-1], desp[0]
        return v(a[1]) if b[0] == a[0] else v(a[1]) + (v(b[1]) - v(a[1])) * (t - a[0]) / (b[0] - a[0])

    def dibuja(self, esc, clip, t, mover=(0, 0, 0), esconde=()):
        huesos = self.anim[clip]["bones"]; mat = {}
        for b in self.geo["bones"]:
            n = b["name"]; q = huesos.get(n, {}); p = np.array(b.get("pivot", (0, 0, 0)), float) * (-1, 1, 1)
            r0 = np.array(b.get("rotation", (0, 0, 0)), float); r = r0 + self._valor(q.get("rotation"), t); d = self._valor(q.get("position"), t) * (-1, 1, 1)
            R = giro(-r[0], -r[1], r[2]); PR, PT = mat.get(b.get("parent"), (np.eye(3), np.array(mover, float)))
            # Se gira alrededor de su pivote y se corre.
            mat[n] = PR @ R, PT + PR @ (p + d - R @ p)
            if any(n.startswith(e) for e in esconde): continue
            for c in b.get("cubes", []):
                self._cubo(esc, c, *mat[n])

    def _cubo(self, esc, c, R, T):
        o, s = np.array(c["origin"], float), np.array(c["size"], float); f = c.get("inflate", 0); u, v = c["uv"] if isinstance(c["uv"], list) else (0, 0); w, h, d = s
        a = np.array([-(o[0] + s[0]) - f, o[1] - f, o[2] - f]); b = np.array([-o[0] + f, o[1] + s[1] + f, o[2] + s[2] + f])
        if "rotation" in c:
            q = np.array(c.get("pivot", (0, 0, 0)), float) * (-1, 1, 1); r = c["rotation"]; C = giro(-r[0], -r[1], r[2]); T = T + R @ (q - C @ q); R = R @ C
        X, Y, Z = (R @ e for e in np.diag(b - a)); P = lambda x, y, z: T + R @ np.array([x, y, z]); W, H = self.k; uv = lambda x, y, dx, dy: (x * 16 / W, y * 16 / H, (x + dx) * 16 / W, (y + dy) * 16 / H)
        for p0, du, dv, t in ((P(a[0], b[1], a[2]), X, Z, uv(u + d, v, w, d)), (P(a[0], a[1], a[2]), X, Z, uv(u + d + w, v, w, d)), (P(b[0], b[1], a[2]), -X, -Y, uv(u + d, v + d, w, h)),
                              (P(a[0], b[1], b[2]), X, -Y, uv(u + 2 * d + w, v + d, w, h)), (P(a[0], b[1], a[2]), Z, -Y, uv(u + d + w, v + d, d, h)), (P(b[0], b[1], b[2]), -Z, -Y, uv(u, v + d, d, h))):
            n = np.cross(du, dv); n = n / (np.linalg.norm(n) or 1); luz = .55 + .45 * abs(n @ np.array([.35, .85, .4]))
            esc.cara(p0, du, dv, self.tex, t, luz)


def escena(bicho, clip, t, zoom, yaw, pitch, centro, **mas):
    e = Escena(ANCHO * 2, ALTO * 2, zoom * 2, yaw, pitch, centro); e.img[:] = 0; e.img[..., 0] = -1; bicho.dibuja(e, clip, t, **mas); return e


def lapiz(e, semilla, sombra=False, fondo=1.):
    """De la escena a un dibujo a lápiz: contornos donde cambia la profundidad, y rayitas donde es oscuro."""
    r = random.Random(semilla); hay = e.z > -1e8; H, W = hay.shape
    e.z = np.where(hay, e.z * fondo, e.z)       # en los bichos chicos, la misma profundidad se nota menos
    if sombra:
        a = np.where(hay, 205., 0.); a = np.asarray(Image.fromarray(a.astype("uint8")).filter(ImageFilter.GaussianBlur(1.2)).resize((ANCHO, ALTO), Image.LANCZOS)).astype(float)
        im = np.zeros((ALTO, ANCHO, 4)); im[..., :3] = TINTA; im[..., 3] = a; return Image.fromarray(im.astype("uint8"))
    g = np.where(hay, np.clip(e.img @ (.3, .59, .11), 0, 255), 255); z = np.where(hay, e.z, e.z[hay].min() - 60 if hay.any() else 0)
    borde = np.zeros((H, W))
    for dx, dy in ((1, 0), (0, 1), (1, 1), (1, -1)):
        q = np.roll(z, (dy, dx), (0, 1)); borde = np.maximum(borde, np.clip((np.abs(z - q) - 2.2) / 7, 0, 1)); f = np.roll(hay, (dy, dx), (0, 1)); borde = np.maximum(borde, (hay != f) * 1.0)
        m = np.roll(g, (dy, dx), (0, 1)); borde = np.maximum(borde, np.clip((np.abs(g - m) - 45) / 160, 0, .45) * (hay & f))
    borde[:3] = borde[-3:] = 0; borde[:, :3] = borde[:, -3:] = 0      # la vuelta de np.roll
    borde = np.asarray(Image.fromarray((borde * 255).astype("uint8")).filter(ImageFilter.MaxFilter(3))).astype(float) / 255
    med = np.median(g[hay]) if hay.any() else 128; tono = np.clip(g / max(30, med) * 128, 0, 255)
    Y, X = np.mgrid[0:H, 0:W]; temblor = 2.2 * np.sin(Y / 23 + r.random() * 6) + 1.6 * np.sin(X / 31)
    raya = lambda s, paso, ancho: (np.mod(X + s * Y + temblor, paso) < ancho)
    tinta = np.zeros((H, W))
    tinta = np.where(hay & (tono < 135) & raya(1, 9, 2.4), .50, tinta); tinta = np.where(hay & (tono < 85) & raya(-1, 10, 2.6), .66, tinta); tinta = np.where(hay & (tono < 48), np.maximum(tinta, .42), tinta)
    papel = np.where(hay, .16, 0)      # una aguada pálida, para que se despegue de la hoja
    a = np.maximum(np.maximum(borde * .95, tinta), papel); rug = np.random.default_rng(semilla).uniform(.8, 1.1, (H, W)); a = np.clip(a * rug, 0, 1) * 255
    a = np.asarray(Image.fromarray(a.astype("uint8")).resize((ANCHO, ALTO), Image.LANCZOS)).astype(float)
    im = np.zeros((ALTO, ANCHO, 4)); im[..., :3] = TINTA; im[..., 3] = a; return Image.fromarray(im.astype("uint8"))


_yo = {}


def yo(corre, color):
    """El muñeco, una sola vez por pose. Se dibuja grande y se achica al ponerlo."""
    if (corre, color) not in _yo:
        from grabado import Escena3, muneco
        e = Escena3(1, 1, 1); muneco(e, (0, 0, 0), 62 if corre >= 0 else -62, 10, brazos=(-42 * corre - 8, 46 * corre + 10), piernas=(38 * corre + 9, -34 * corre - 9), torso=-7 * abs(corre), abre=(9, 9)); im = e.lamina((0, 7, 25), (0, 5, 0), 26, 160, 160, sol=(-.4, .8, .7), vineta=0., semilla=3)
        if color: a = np.asarray(im).copy(); a[..., :3] = (a[..., :3] * .25 + np.array(color) * .75).astype("uint8"); im = Image.fromarray(a)
        a = np.asarray(im).astype(float).copy(); a[..., 3] = np.clip(a[..., 3] * 1.25 + 26 * (a[..., 3] > 8), 0, 255); _yo[corre, color] = (lambda q: q.crop(q.getbbox()))(Image.fromarray(a.astype("uint8")))
    return _yo[corre, color]


class Trazo:
    """Lo que se dibuja a mano alrededor: el suelo, las brasas, las chispas."""
    def __init__(self, im, semilla): self.im, self.r = im, random.Random(semilla); self.d = ImageDraw.Draw(im)
    def linea(self, ps, a=200, w=2, color=None):
        c = (*(color or (62, 42, 26)), a); ps = [(x + self.r.uniform(-.8, .8), y + self.r.uniform(-.8, .8)) for x, y in ps]; self.d.line(ps, fill=c, width=w, joint="curve")
    def suelo(self, y, x0=10, x1=ANCHO - 10, a=170):
        self.linea([(x, y + 2.5 * math.sin(x / 17) + self.r.uniform(-1, 1)) for x in range(int(x0), int(x1), 8)], a)
        for _ in range(int((x1 - x0) / 22)): x = self.r.uniform(x0, x1); q = y + self.r.uniform(5, 18); self.linea([(x, q), (x + self.r.uniform(6, 16), q - 1)], a // 2, 1)
    def barro(self, y, a=190):
        for k in range(4):
            q = y + k * 11
            for _ in range(9 - k): x = self.r.uniform(0, ANCHO - 60); L = self.r.uniform(22, 70); self.linea([(x + t * L, q + 3 * math.sin(t * math.pi)) for t in (0, .25, .5, .75, 1)], a - k * 32, 2)
    def brasa(self, x, y, n=1, ancho=8):
        for _ in range(n): q = x + self.r.uniform(-ancho, ancho); h = self.r.uniform(6, 15); self.linea([(q - 3, y), (q - 1, y - h * .6), (q + 1, y - h), (q + 3, y - h * .5), (q + 4, y)], 230, 2, (176, 78, 24))
    def humo(self, x, y, k=1):
        for i in range(4): self.d.arc((x - 7 * k + i * 4, y - 13 * i * k - 14 * k, x + 7 * k + i * 4, y - 13 * i * k), 30 + 60 * i, 250 + 60 * i, fill=(62, 42, 26, 130), width=2)
    def burbuja(self, x, y, r): self.d.ellipse((x - r, y - r, x + r, y + r), outline=(62, 42, 26, 210), width=2); self.d.arc((x - r * .5, y - r * .6, x + r * .4, y + r * .2), 180, 270, fill=(62, 42, 26, 160), width=1)
    def rayo(self, x, y0, y1, w=3):
        ps = [(x, y0)]; n = max(3, int((y1 - y0) / 16))
        for i in range(1, n): ps.append((x + self.r.uniform(-9, 9), y0 + (y1 - y0) * i / n))
        ps.append((x, y1)); self.linea(ps, 240, w, (52, 96, 140))
    def chispa(self, x, y, k=6):
        for i in range(5): a = i * 1.257 + self.r.uniform(-.3, .3); self.linea([(x + math.cos(a) * k * .5, y + math.sin(a) * k * .5), (x + math.cos(a) * k * 1.4, y + math.sin(a) * k * 1.4)], 230, 2, (52, 96, 140))
    def flecha(self, a, b, curva=0):
        (x0, y0), (x1, y1) = a, b; mx, my = (x0 + x1) / 2 + (y1 - y0) * curva, (y0 + y1) / 2 - (x1 - x0) * curva; ps = [((1 - t) ** 2 * x0 + 2 * t * (1 - t) * mx + t * t * x1, (1 - t) ** 2 * y0 + 2 * t * (1 - t) * my + t * t * y1) for t in np.linspace(0, 1, 12)]
        self.linea(ps, 235, 3, (166, 60, 26)); q = math.atan2(ps[-1][1] - ps[-3][1], ps[-1][0] - ps[-3][0])
        for s in (-1, 1): self.linea([(x1, y1), (x1 - 13 * math.cos(q + s * .5), y1 - 13 * math.sin(q + s * .5))], 235, 3, (166, 60, 26))
    def persona(self, x, y, k=1., corre=0, color=None):
        """Yo, con los pies en (x, y): el muñeco del juego, sombreado igual que el resto."""
        im = yo(round(corre, 1), color); h = max(8, round(39 * k)); q = im.resize((max(1, round(im.width * h / im.height)), h), Image.LANCZOS); self.im.alpha_composite(q, (max(0, round(x - q.width / 2)), max(0, round(y - h + k))))
    def tronco(self, x, y, w, h, corte=False):
        self.linea([(x - w / 2 - 5, y), (x - w / 2, y - 14), (x - w / 2 + 2, y - h)], 220, 3); self.linea([(x + w / 2 + 5, y), (x + w / 2, y - 14), (x + w / 2 - 2, y - h)], 220, 3)
        if corte: self.linea([(x - w / 2 + 2 + i * (w - 4) / 6, y - h - (7 if i % 2 else 0)) for i in range(7)], 220, 3)
        for _ in range(int(w * h / 180)): q = x + self.r.uniform(-w / 2 + 4, w / 2 - 4); v = y - self.r.uniform(8, h - 6); self.linea([(q, v), (q + 1, v - self.r.uniform(6, 14))], 130, 1)
    def frasco(self, x, y, k=1.):
        self.linea([(x - 3 * k, y - 18 * k), (x - 3 * k, y - 11 * k), (x - 8 * k, y - 4 * k), (x - 7 * k, y), (x + 7 * k, y), (x + 8 * k, y - 4 * k), (x + 3 * k, y - 11 * k), (x + 3 * k, y - 18 * k), (x - 3 * k, y - 18 * k)], 240, 2)
        for i in range(3): self.burbuja(x + (i - 1) * 4 * k, y - (4 + i % 2 * 3) * k, 1.6 * k)


def tapa(im, y):
    """Lo de abajo de esa línea queda en el barro."""
    a = np.asarray(im).copy(); a[int(y):, :, 3] = (a[int(y):, :, 3] * .1).astype("uint8"); return Image.fromarray(a)


def dibujos(g):
    ar, ph, me = Bicho("arthropleura"), Bicho("pholiderpeton"), Bicho("meganeura"); vacio = lambda: Image.new("RGBA", (ANCHO, ALTO), (62, 42, 26, 0)); R = {}
    def hace(n, im, fn=None):
        if fn: fn(Trazo(im, n))
        R[n] = im
    AR = lambda clip, t, zoom=1.02, yaw=-62, pitch=14, c=(0, 30, 12), **m: lapiz(escena(ar, clip, t, zoom, yaw, pitch, c, **m), 7)
    PH = lambda clip, t, zoom=1.35, yaw=-58, pitch=12, c=(0, 30, 0), **m: lapiz(escena(ph, clip, t, zoom, yaw, pitch, c, **m), 8)
    ME = lambda clip, t, zoom=1.35, yaw=-50, pitch=16, c=(0, 42, 12), **m: lapiz(escena(me, clip, t, zoom, yaw, pitch, c, **m), 9)
    # ---- Arthropleura
    hace("charge", AR("windup", 1.35), lambda d: (d.suelo(150), d.humo(300, 150), d.humo(318, 152)))
    def circulo(d, cx, cy, rx, ry, n=18):
        for i in range(n): q = i * math.tau / n; d.brasa(cx + math.cos(q) * rx, cy + math.sin(q) * ry, 1, 3)
    def bajo(d):
        d.suelo(70, a=90)
        for i in range(9): d.brasa(36 + i * 17, 176 - i * 5 + 4 * math.sin(i), 1, 3); d.humo(36 + i * 17, 170 - i * 5, .5) if i % 3 == 0 else None
        circulo(d, 252, 128, 72, 30); d.persona(252, 138, 1.5); d.flecha((285, 128), (350, 92), .2)
    hace("eruption", vacio(), bajo)
    def acoso(d):
        d.suelo(192, a=110)
        for x, y in ((66, 150), (300, 168)): circulo(d, x, y, 40, 15, 11)
        d.persona(338, 118, 1.3, 1); d.flecha((70, 122), (178, 62), .35); d.flecha((206, 100), (300, 140), .25)
    hace("siege", AR("breach", .4, zoom=.66, c=(0, 40, 0)), acoso)
    hace("roll", AR("roll", 0, zoom=1.25, yaw=-68, c=(0, 58, 10)), lambda d: (d.suelo(192), [d.brasa(40 + 14 * i, 190, 1, 4) for i in range(6)], d.tronco(338, 194, 34, 22, True), d.flecha((300, 60), (360, 74), .15)))
    hace("thrash", AR("hiss", .5, zoom=.98, c=(0, 28, 12)), lambda d: (d.suelo(150), [d.linea([(60 + 58 * i, 60 - 8 * (i % 2)), (70 + 58 * i, 48 - 8 * (i % 2)), (84 + 58 * i, 60 - 8 * (i % 2))], 200, 2) for i in range(5)], d.persona(320, 196, 1.2, 1), d.flecha((332, 180), (372, 186), 0)))
    hace("wildfire", AR("kindle", 2.6, zoom=.8, c=(0, 48, 6)), lambda d: (d.suelo(140), [d.brasa(d.r.uniform(8, 376), d.r.uniform(146, 208), 1, 2) for _ in range(46)], d.tronco(338, 196, 40, 34, True), d.persona(338, 158, 1.2)))
    hace("trunk", AR("crash", .12, zoom=.9, c=(0, 34, -26)), lambda d: (d.suelo(158), d.tronco(62, 162, 44, 150), [d.linea([(96 + d.r.uniform(-4, 10), 92 + 9 * i), (110 + d.r.uniform(0, 12), 86 + 9 * i)], 220, 2) for i in range(5)]))
    hace("gas", vacio(), lambda d: (d.suelo(150), d.frasco(262, 150, 2.6), [d.brasa(40 + 18 * i, 152 + 3 * math.sin(i), 1, 3) for i in range(9)], [d.humo(262 + dx, 96, .8) for dx in (-16, 6, 26)], d.flecha((60, 118), (190, 118), .12), d.persona(350, 152, 1.3, 1)))
    hace("pit", AR("snared", .4, zoom=.8, c=(0, 64, 0)), lambda d: (d.suelo(140, 10, 96), d.suelo(140, 290, 374), d.linea([(96, 140), (112, 156), (124, 176), (250, 178), (270, 158), (290, 140)], 230, 3), d.persona(338, 140, 1.4)))
    # ---- Pholiderpeton: lo que está abajo del barro no se ve
    def en(im, y, fn): im = tapa(im, y); hace_ = Trazo(im, 3); hace_.barro(y); fn(hace_); return im
    hace("bite", en(PH("lunge_warn", 1.35, zoom=1.7, c=(0, 40, -30)), 132, lambda d: (d.flecha((70, 100), (24, 112), 0))))
    hace("leap", en(PH("coil", .8, zoom=1.25, c=(-22, 40, 0)), 150, lambda d: (d.suelo(158, 10, 84), d.persona(40, 156, 1.3), d.flecha((150, 62), (52, 98), -.35))))
    hace("wave", en(PH("heave", .9, zoom=1.1, c=(0, 40, 0)), 150, lambda d: ([d.linea([(x0 + s * (i * 6), 150 - 26 * math.sin(i / 11 * math.pi) * (1 if i < 8 else .6)) for i in range(12)], 235, 3) for x0, s in ((330, 1), (54, -1))], d.persona(350, 112, 1.1, 1))))
    def saliva(d):
        for i in range(7): t = i / 6; d.burbuja(118 - 92 * t, 84 - 44 * math.sin(t * 2.6) + 40 * t, 7 - 3 * abs(t - .5))
    hace("spit", en(PH("spit_warn", .74, zoom=1.45, c=(0, 36, -14)), 142, saliva))
    hace("tail", en(PH("tail_warn", .74, zoom=1.2, yaw=-128, pitch=12, c=(0, 48, 14)), 158, lambda d: (d.flecha((92, 52), (48, 118), -.4), d.persona(40, 200, 1.4))))
    def falsas(d):
        d.barro(92, 150)
        for _ in range(26): d.burbuja(d.r.gauss(92, 24), d.r.gauss(110, 12), d.r.uniform(3, 9))
        d.persona(206, 112, 1.6); d.linea([(196, 66), (150, 80)], 160, 1); d.linea([(196, 70), (150, 100)], 160, 1); d.flecha((352, 160), (232, 110), .2)
    im = tapa(lapiz(escena(ph, "lurk", 0, 1.0, 118, 10, (0, 30, -60)), 8), 0); hace("feint", im, falsas)
    hace("drag", PH("drag", .2, zoom=1.35, c=(0, 24, -10)), lambda d: (d.barro(26), [d.burbuja(d.r.uniform(24, 110), d.r.uniform(44, 110), d.r.uniform(2, 6)) for _ in range(12)], d.persona(66, 150, 1.2, 0), d.flecha((40, 60), (56, 196), .1)))
    hace("swat", PH("swat", .3, zoom=1.05, yaw=-140, pitch=14, c=(0, 30, 10)), lambda d: (d.frasco(44, 84, 1.5), d.flecha((110, 120), (36, 104), .3)))
    def remolino(d):
        for b in range(3): d.linea([(192 + math.cos(b * 2.09 + q) * (12 + q * 17), 116 + math.sin(b * 2.09 + q) * (5 + q * 9)) for q in np.linspace(0, 9, 60)], 200, 3)
        d.tronco(352, 72, 22, 64); d.persona(286, 118, 1.3, -1); d.linea([(296, 92), (344, 44)], 240, 2); d.flecha((60, 172), (120, 150), .15)
    hace("whirlpool", PH("whirl", .2, zoom=.62, yaw=-60, pitch=48, c=(0, 24, 0)), remolino)
    hace("meat", PH("eat", .6, zoom=1.2, c=(0, 28, 0)), lambda d: (d.suelo(150), d.persona(356, 96, .8)))
    hace("stranded", PH("stranded", .25, zoom=1.2, c=(0, 26, 0)), lambda d: (d.suelo(152), [d.humo(120 + 50 * i, 158, .7) for i in range(4)], d.persona(40, 154, 1.3, 1)))
    hace("breath", en(PH("breathe", .9, zoom=1.5, c=(0, 42, -56)), 146, lambda d: (d.frasco(44, 64, 1.5), d.flecha((58, 60), (124, 104), -.3))))
    # ---- Meganeura
    hace("pass", ME("dive_warn", 1.2, zoom=.98, c=(0, 48, 12)), lambda d: d.flecha((92, 150), (30, 196), .1))
    hace("flap", ME("gust", .66, zoom=.92, c=(0, 72, 12)), lambda d: (d.suelo(190), [d.linea([(30 + 10 * i, 120 + 16 * i), (60 + 10 * i, 112 + 16 * i), (84 + 10 * i, 122 + 16 * i)], 180, 2) for i in range(3)], d.persona(350, 190, 1.2)))
    hace("discharge", ME("charge_up", .8, zoom=.78, c=(0, 78, 12)), lambda d: (d.suelo(170), [d.chispa(192 + math.cos(q) * 158, 112 + math.sin(q) * 78, 8) for q in np.linspace(0, math.tau, 13)[:-1]]))
    hace("bolt", vacio(), lambda d: (d.linea([(10, 206), (90, 176), (170, 160), (196, 128), (198, 112)], 230, 7), d.linea([(120, 170), (150, 140)], 220, 4), d.rayo(198, 4, 108, 4), [d.chispa(198 + math.cos(q) * 42, 112 + math.sin(q) * 14, 6) for q in np.linspace(0, math.tau, 9)[:-1]], d.persona(300, 170, 1.4), d.linea([(262, 182), (350, 176)], 220, 5)))
    hace("chaser", ME("chase", .1, zoom=.8, c=(0, -4, 12)), lambda d: (d.suelo(196), [d.rayo(110 + 48 * i, 118 + 4 * i, 192, 2) for i in range(4)], [d.chispa(110 + 48 * i, 194, 6) for i in range(5)], d.persona(334, 194, 1.2, 1)))
    hace("carry", ME("carry", .1, zoom=1.15, c=(0, 24, 6)), lambda d: (d.persona(182, 168, 1.2), d.flecha((330, 170), (330, 70), 0)))
    hace("buck", ME("buck", .3, zoom=1.1, c=(0, 58, 12)), lambda d: (d.persona(168, 116, 1.1, 1, (166, 60, 26)), [d.linea([(40 + i * 8, 60 + i * 16), (60 + i * 8, 48 + i * 16), (74 + i * 8, 62 + i * 16)], 190, 2) for i in range(3)]))
    def tempestad(d):
        for x in (30, 92, 330): d.rayo(x, 4, 190, 3)
        d.tronco(230, 210, 96, 150); d.d.ellipse((204, 128, 256, 206), outline=(62, 42, 26, 240), width=3); d.d.ellipse((208, 132, 252, 204), fill=(62, 42, 26, 70)); d.persona(230, 200, 1.2); d.suelo(206)
    hace("tempest", ME("summon", 3.0, zoom=.5, c=(0, -76, 12)), tempestad)
    hace("perch", ME("rest", .3, zoom=1.0), lambda d: (d.linea([(14, 168), (120, 158), (250, 160), (374, 150)], 230, 8), d.linea([(30, 178), (130, 170), (250, 172)], 150, 2), d.persona(350, 150, 1.2)))
    hace("charged", ME("dive", .2, zoom=.8, yaw=-70, c=(-30, 30, 90)), lambda d: (d.persona(66, 176, 1.9, 0, (52, 96, 140)), [d.chispa(66 + math.cos(q) * 30, 140 + math.sin(q) * 42, 6) for q in np.linspace(0, math.tau, 8)[:-1]], d.linea([(16, 180), (124, 178)], 230, 6)))
    hace("rope", ME("fly", .1, zoom=.95, c=(0, 26, -10)), lambda d: (d.persona(44, 206, 1.2, 1), d.linea([(56, 184), (110, 146), (176, 104)], 235, 3)))
    # ---- enteros, y en sombra
    for n, b, clip, q in (("arthropleura", ar, "idle", dict(zoom=1.08, yaw=-55, pitch=20, centro=(0, 26, 14))), ("pholiderpeton", ph, "idle", dict(zoom=1.42, yaw=-52, pitch=18, centro=(0, 26, 4))), ("meganeura", me, "hover", dict(zoom=1.35, yaw=-42, pitch=30, centro=(0, 40, 20)))):
        e = escena(b, clip, .4, **q); R[f"{n}_full"] = lapiz(e, 5); R[f"{n}_shadow"] = lapiz(e, 5, True)
    for n, im in R.items(): g.save(im, f"gui/titans/{n}")
    return R


def generar(g):
    g = type("G", (), g); dibujos(g)
    m = json.dumps
    g.js(g.ASSETS / "font/handwriting.json", {"providers": [{"type": "ttf", "file": f"{g.MOD}:caveat.ttf", "size": 12.0, "oversample": 6.0, "shift": [0.0, 0.5]}, {"type": "reference", "id": "minecraft:include/default"}]})
    # Barro en los ojos: manchones que chorrean, más tupidos en los bordes.
    r = random.Random(88); W, H = 480, 270; a = np.zeros((H, W)); Y, X = np.mgrid[0:H, 0:W]
    for i in range(95):
        borde = i % 3; x, y = (r.uniform(0, W), r.uniform(0, H)) if borde == 0 else (r.choice((r.uniform(-20, 90), r.uniform(W - 90, W + 20))), r.uniform(0, H)) if borde == 1 else (r.uniform(0, W), r.choice((r.uniform(-20, 60), r.uniform(H - 60, H + 20))))
        k = r.uniform(12, 44); dx, dy = X - x, Y - y; q = np.arctan2(dy, dx); lim = k * (1 + .18 * np.sin(3 * q + i) + .1 * np.sin(7 * q + 2 * i)); largo = r.uniform(1, 2.6)
        d = np.hypot(dx, np.where(dy > 0, dy / largo, dy)); a = np.maximum(a, np.clip((lim - d) / 5, 0, 1))
    ruido = np.asarray(Image.fromarray(np.random.default_rng(5).integers(0, 255, (68, 120), "uint8")).resize((W, H), Image.BICUBIC)).astype(float) / 255
    im = np.zeros((H, W, 4)); im[..., :3] = np.array((78, 56, 36)) * (.62 + .55 * ruido[..., None]); im[..., 3] = a * (232 + 20 * ruido); g.save(Image.fromarray(np.clip(im, 0, 255).astype("uint8")), "gui/mud_eyes")
    # La soga: dos cabos trenzados.
    p = Image.new("RGBA", (8, 16))
    for y in range(16):
        for x in range(8):
            v = (x + y) % 8; p.putpixel((x, y), ((196, 160, 104, 255) if v < 3 else (150, 114, 70, 255) if v < 6 else (92, 66, 42, 255)))
    g.save(p, "entity/rope")
    for n, c in (("mud_eyes", (96, 70, 46)), ("charged", (140, 216, 255))):
        p = Image.new("RGBA", (18, 18)); d = ImageDraw.Draw(p)
        if n == "charged": d.polygon([(10, 1), (4, 10), (8, 10), (6, 17), (14, 7), (10, 7), (12, 1)], fill=(*c, 255), outline=(40, 80, 120, 255))
        else: d.ellipse((2, 3, 15, 14), fill=(*c, 255), outline=(50, 34, 22, 255)); d.ellipse((6, 6, 10, 10), fill=(230, 220, 200, 255)); d.rectangle((8, 12, 10, 17), fill=(*c, 255))
        g.save(p, f"mob_effect/{n}")


if __name__ == "__main__":
    import sys
    from types import SimpleNamespace
    fs = dibujos(SimpleNamespace(save=lambda im, n: None)); hoja = Image.new("RGB", (ANCHO * 5, (ALTO + 14) * -(-len(fs) // 5)), (232, 214, 178))
    for i, (n, im) in enumerate(fs.items()): x, y = i % 5 * ANCHO, i // 5 * (ALTO + 14); hoja.paste(im, (x, y), im); ImageDraw.Draw(hoja).text((x + 6, y + ALTO), n, fill=(166, 60, 26))
    hoja.save(sys.argv[1])
