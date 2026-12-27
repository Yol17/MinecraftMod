"""El mar del Carbonífero: goniatites, nautiloideos, trilobites y el tiburón del yunque, y lo que crece en el fondo.
Los animales se suman a los de carbonifero.py; generar() lo llama generar_recursos.py, que presta sus funciones."""
import json, math, random
from types import SimpleNamespace
from PIL import Image
from carbonifero import *
from carbonifero import s
import carbonifero


def brazos(n, y, z, L, ancho, hacia, zona="brazo"):
    """Corona de brazos de dos tramos alrededor de la boca. hacia: -1 si salen adelante, 1 si salen atrás."""
    p = {}
    for i in range(n):
        a = TAU * (i + .5) / n; x, yy = ancho * math.cos(a), ancho * .8 * math.sin(a)
        caja = lambda l: [(-.5, -.5, 0 if hacia > 0 else -l, 1, 1, l)]
        p[f"a{i + 1}"] = ("face", (x, y + yy, z), (-hacia * .35 * math.sin(a), hacia * .35 * math.cos(a), 0), caja(L), zona)
        p[f"t{i + 1}"] = (f"a{i + 1}", (0, 0, hacia * (L - .5)), (0, 0, 0), caja(L), zona)
    return p


def espiral(cara, x, y, z):
    """La vuelta de la concha: un surco en espiral, rayas que nacen del centro y el lomo a bandas."""
    r, a = math.hypot(y, z), math.atan2(y, z)
    if cara in ("east", "west"):
        u = (r - 2.9 * a / TAU) / 2.9 % 1
        if r < 1.2: return (120, 70, 52)
        if u < .3: return (134, 80, 56)
        return (178, 112, 72) if math.sin(a * 9 + r * .5) > .55 else (226, 194, 144) if u < .7 else (206, 168, 118)
    return (178, 112, 72) if math.sin(a * 9 + r * .5) > .45 else (222, 186, 134)


NUEVAS = {
# La concha va adelante: nada de espaldas, a chorro, como el nautilo.
"Goniatite": dict(tam=(128, 64), escala=.42, partes={
      "body": ("root", (0, 15, 0), 0, [(-3, -7, -4, 6, 14, 8), (-3, -4, -7, 6, 8, 14), (-3, -6, -6, 6, 12, 12), (-3.5, -3, -3, 7, 6, 6), (-4, -1.5, -1.5, 8, 3, 3)], "concha"),
      "mouth": ("body", (0, 3, 5), -.25, [(-3.5, -3.5, -1, 7, 7, 4)], "labio"),
      "face": ("mouth", (0, 0, 3), 0, [(-2.5, -2.5, -1, 5, 5, 3)], "carne"), "eyes": ("face", (0, 0, 0), 0, [(-3, -1.5, 0, 1, 2, 2), (2, -1.5, 0, 1, 2, 2)], "ojo"),
      "siphon": ("face", (0, 2.4, 0), .5, [(-1, 0, 0, 2, 2, 3)], "carne"), **brazos(8, 0, 1.6, 4, 1.7, 1)}, zonas={
    "concha": dict(c=(214, 178, 128), dibujo=espiral), "labio": dict(c=(232, 204, 160), motas=(.1, (196, 142, 98))),
    "carne": dict(c=(206, 118, 104), motas=(.18, (168, 78, 78))), "brazo": dict(c=(222, 140, 120), banda=(2, 1, (184, 92, 88))), "ojo": dict(c=(240, 224, 150), pupila=(14, 12, 14))}),
"Orthocone": dict(tam=(128, 128), escala=.75, partes={
      "body": ("root", (0, 15, -6), 0, [(-4, -4, -4, 8, 8, 10)], "concha"),
      "cone1": ("body", (0, 0, 6), 0, [(-3.5, -3.5, 0, 7, 7, 9)], "concha"), "cone2": ("cone1", (0, 0, 9), 0, [(-2.5, -2.5, 0, 5, 5, 9)], "concha"),
      "cone3": ("cone2", (0, 0, 9), 0, [(-1.5, -1.5, 0, 3, 3, 8)], "concha"), "cone4": ("cone3", (0, 0, 8), 0, [(-.5, -.5, 0, 1, 1, 4)], "punta"),
      "face": ("body", (0, 0, -4), 0, [(-3, -3, -4, 6, 6, 5)], "carne"), "hood": ("face", (0, -3, 1), .12, [(-3.5, -1, -4, 7, 2, 4)], "capucha"),
      "eyes": ("face", (0, 0, 0), 0, [(-3.8, -1.2, -3, 1, 2, 2), (2.8, -1.2, -3, 1, 2, 2)], "ojo"), "siphon": ("face", (0, 3, -1), -.3, [(-1, -.5, -4, 2, 2, 4)], "carne"),
      **brazos(10, 0, -3.6, 6, 2.2, -1)}, zonas={
    "concha": dict(c=(226, 208, 172), banda=(5, 2, (156, 92, 62)), motas=(.05, (204, 180, 140)), brillo=.1), "punta": dict(c=(148, 96, 70)), "capucha": dict(c=(150, 92, 74), motas=(.25, (226, 190, 150))),
    "carne": dict(c=(208, 142, 118), motas=(.2, (164, 92, 84))), "brazo": dict(c=(218, 156, 130), banda=(3, 1, (170, 96, 88))), "ojo": dict(c=(236, 214, 130), pupila=(14, 12, 14))}),
"Trilobite": dict(tam=(64, 64), escala=.5, partes={
      "body": ("root", (0, 21.5, -1), 0, [(-5, -1.5, -2, 10, 2, 3), (-1.5, -2.5, -2, 3, 1, 3)], "placa"),
      "head": ("body", (0, 0, -1.6), 0, [(-6, -1.5, -4, 12, 2, 4), (-5, -1.2, -5.5, 10, 2, 2), (-2, -3, -4.5, 4, 2, 5)], "escudo"),
      "eyes": ("head", (0, 0, 0), 0, [(-3.6, -2.6, -2.6, 1, 1, 2), (2.6, -2.6, -2.6, 1, 1, 2)], "ojo"),
      "b1": ("body", (0, 0, 1), 0, [(-5, -1.5, 0, 10, 2, 3), (-1.5, -2.5, 0, 3, 1, 3)], "placa"), "b2": ("b1", (0, 0, 3), 0, [(-4.5, -1.5, 0, 9, 2, 3), (-1.5, -2.5, 0, 3, 1, 3)], "placa"),
      "b3": ("b2", (0, 0, 3), 0, [(-4, -1.5, 0, 8, 2, 4), (-1, -2.4, 0, 2, 1, 4)], "escudo"),
      **espejo({**{f"r_leg{i + 1}": (h, (-3, .4, z), (0, 0, -.45), [(-3, 0, -.5, 3, 1, 1)], "pata") for i, (h, z) in enumerate((("body", -1), ("b1", .5), ("b1", 2.2), ("b2", 1.2)))},
                "r_feeler": ("head", (-1.5, .2, -5), (.1, .35, 0), [(-.5, 0, -6, 1, 1, 6)], "pata")})}, zonas={
    "placa": dict(c=(126, 104, 82), banda=(3, 1, (80, 62, 50)), motas=(.08, (156, 132, 104)), borde=.8), "escudo": dict(c=(112, 90, 72), motas=(.2, (146, 120, 94)), borde=.75),
    "pata": dict(c=(176, 132, 92)), "ojo": dict(c=(34, 26, 28), brillo=.4)}),
"Stethacanthus": dict(tam=(256, 128), escala=.95, partes={
      "body": ("root", (0, 15, -6), 0, [(-4, -4, -6, 8, 9, 13)], "cuerpo"),
      "head": ("body", (0, 0, -5.5), 0, [(-3.5, -3.5, -6, 7, 7, 7), (-2.5, -2, -9, 5, 5, 4)], "cabeza"), "eyes": ojos(3.5, -2, -5, 2, .4), "jaw": ("head", (0, 3, -.5), .08, [(-2.5, 0, -7.5, 5, 2, 7)], "panza"),
      "teeth": ("head", (0, 2.6, 0), 0, [(-2, 0, -8.6, 4, 1, 6)], "diente"), "cap": ("head", (0, -3.5, -1), 0, [(-2.5, -1, -4, 5, 1, 5)], "lija"),
      # El yunque: una columna que se abre en una chapa cubierta de dentículos.
      "brush": ("body", (0, -3.6, -1), .1, [(-1, -4, -2, 2, 5, 6), (-1.5, -6, -3, 3, 2, 8)], "columna"), "anvil": ("brush", (0, -6, 1), .08, [(-3, -1, -5, 6, 1, 11), (-2.5, -1.9, -4.5, 5, 1, 10)], "lija"),
      **cadena("b", 6.5, [(7, 8, 0, 0), (5, 6, 0, 0), (3, 4, 0, 0), (2, 3, 0, 0)], 6, "cuerpo"),
      "d2": aleta("b2", (0, -2.5, 0), -.6, (-.5, -5, 0, 1, 5, 4)),
      "caudal": aleta("b4", (0, 0, 4), .75, (-.5, -1.5, 0, 1, 3, 10)), "caudal2": aleta("b4", (0, 0, 4), -.75, (-.5, -1.5, 0, 1, 3, 9)),
      **espejo({"r_fin": ("body", (-3.6, 3, -4), (0, .3, -.25), [(-9, -.5, -2, 9, 1, 5)], "aleta"), "r_whip": ("body", (-5, 3.2, 0), (0, .25, 0), [(-.5, -.4, 0, 1, 1, 13)], "aleta"),
                "r_pelvic": ("b1", (-2.5, 2.5, 2), (0, .4, -.4), [(-4, -.5, -1, 4, 1, 3)], "aleta")})}, zonas={
    "cuerpo": dict(c=(92, 104, 112), panza=(214, 212, 200), motas=(.1, (70, 80, 90)), brillo=.08), "cabeza": dict(c=(84, 96, 106), panza=(214, 212, 200), motas=(.08, (66, 76, 88))),
    "columna": dict(c=(120, 104, 92), motas=(.15, (96, 82, 74))), "lija": dict(c=(222, 206, 172), motas=(.45, (150, 122, 92))), "aleta": dict(c=(70, 80, 92), rayas=.86), "diente": dict(c=(240, 236, 220)),
    "ojo": dict(c=(196, 208, 120), pupila=(12, 14, 16)), "panza": dict(c=(212, 210, 198))}),
}


def cefalopodo(n, g, rapido):
    """Los brazos ondulan de a uno y el cuerpo avanza a los tirones, con cada chorro."""
    def nado(dur, amp, tiron):
        r = {"body.p": lambda f: (0, .35 * s(TAU * f), tiron * s(TAU * f)), "body.r": lambda f: (.05 * s(TAU * f + 1), .03 * s(TAU * f), 0), "siphon.r": lambda f: (.25 * s(TAU * f), 0, 0)}
        for i in range(n):
            a = TAU * (i + .5) / n
            r[f"a{i + 1}.r"] = lambda f, a=a: (-g * math.sin(a) * amp * s(TAU * f + 2 * a), g * math.cos(a) * amp * s(TAU * f + 2 * a), 0)
            r[f"t{i + 1}.r"] = lambda f, a=a: (-g * math.sin(a) * amp * 1.6 * s(TAU * f + 2 * a - 1), g * math.cos(a) * amp * 1.6 * s(TAU * f + 2 * a - 1), 0)
        return ciclo(dur, r)
    return {"swim": nado(1.4, .16, .8), "run": nado(rapido, .1, 1.6), "idle": nado(3.0, .22, .2)}


def goniatite(p):
    A = cefalopodo(8, 1, .5)
    # Se mete entero y queda la concha sola, hamacándose.
    A["hide"] = ciclo(2.4, {"face.p": lambda f: (0, 0, -4), "body.r": lambda f: (.14 * s(TAU * f), 0, .1 * s(TAU * f + 1)), "mouth.r": lambda f: (0, 0, 0),
                            **{f"a{i + 1}.p": (lambda f: (0, 0, -3)) for i in range(8)}, **{f"t{i + 1}.p": (lambda f: (0, 0, -3.5)) for i in range(8)}})
    return A


def nautiloide(p):
    A = cefalopodo(10, -1, .55)
    abre = {}
    for i in range(10):
        a = TAU * (i + .5) / 10; x, y = math.sin(a), -math.cos(a)
        abre[f"a{i + 1}.r"] = [(0, (0, 0, 0)), (.15, (x * .5, y * .5, 0), SALE), (.3, (x * -.45, y * -.45, 0), ENTRA), (.7, (0, 0, 0))]
        abre[f"a{i + 1}.p"] = [(0, (0, 0, 0)), (.15, (0, 0, 1)), (.3, (0, 0, -2), ENTRA), (.7, (0, 0, 0))]
    A["attack"] = golpe(.7, abre)
    return A


def trilobite(p):
    def marcha(dur, amp):
        r = {"body.p": lambda f: (0, -.15 * abs(s(TAU * f)), 0), "body.r": lambda f: (0, .04 * s(TAU * f), 0), "head.r": lambda f: (.03 * s(TAU * f), 0, 0)}
        for i in range(4):
            for l, g in (("r", 1), ("l", -1)): r[f"{l}_leg{i + 1}.r"] = lambda f, i=i, g=g: (0, g * amp * s(TAU * (f - i * .22)), g * .2 * max(0, math.cos(TAU * (f - i * .22))))
        for l, g in (("r", 1), ("l", -1)): r[f"{l}_feeler.r"] = lambda f, g=g: (.12 * s(TAU * f + g), g * .15 * s(TAU * f), 0)
        return ciclo(dur, r)
    A = {"walk": marcha(.8, .5), "run": marcha(.45, .6), "idle": marcha(4.0, .06)}
    # Enrollado: la cola le tapa la cara y las patas quedan adentro.
    A["curl"] = golpe(.35, {"head.r": [(0, (0, 0, 0)), (.35, (1.15, 0, 0))], "b1.r": [(0, (0, 0, 0)), (.35, (-1.05, 0, 0))], "b2.r": [(0, (0, 0, 0)), (.35, (-1.1, 0, 0))], "b3.r": [(0, (0, 0, 0)), (.35, (-1.0, 0, 0))],
                            "body.p": [(0, (0, 0, 0)), (.35, (0, -3.5, 0))], **{f"{l}_leg{i}.r": [(0, (0, 0, 0)), (.2, (0, 0, g * -1.2))] for l, g in (("r", 1), ("l", -1)) for i in range(1, 5)},
                            **{f"{l}_leg{i}.p": [(0, (0, 0, 0)), (.2, (g, -.6, 0))] for l, g in (("r", 1), ("l", -1)) for i in range(1, 5)},
                            **{f"{l}_feeler.p": [(0, (0, 0, 0)), (.2, (0, -.8, 6))] for l in "rl"}})
    return A


carbonifero.FORMAS |= NUEVAS
carbonifero.ANIMACIONES |= {"Goniatite": goniatite, "Orthocone": nautiloide, "Trilobite": trilobite, "Stethacanthus": lambda p: nadador(p, .15, 1.4)}


# ---------- bloques, objetos y textos ----------
PLANTADOS = ("phylloid_algae", "horn_coral", "bryozoan", "brachiopods", "sea_urchin")
MACIZOS = ("chaetetid", "fusulinid_limestone")
TEXTOS = {
"block.phylloid_algae": ("Leaf Algae", "Alga de hojas"), "block.horn_coral": ("Horn Coral", "Coral cuerno"), "block.bryozoan": ("Lace Bryozoan", "Briozoo de encaje"),
"block.brachiopods": ("Brachiopods", "Braquiópodos"), "block.sea_urchin": ("Spiny Sea Urchin", "Erizo de púas largas"), "block.chaetetid": ("Stony Sponge", "Esponja de piedra"),
"block.fusulinid_limestone": ("Fusulinid Limestone", "Caliza de fusulínidos"), "item.nacre_shell": ("Nacre Shell", "Concha nacarada"), "item.diver_helmet": ("Nacre Diving Helmet", "Escafandra de nácar"),
"tooltip.diver": ("Underwater: air lasts seven times longer, you see farther and dig as on land", "Bajo el agua: el aire dura siete veces más, ves más lejos y picás como en tierra"),
"craft.diver_helmet": ("Underwater, air lasts seven times longer and you see farther.", "Bajo el agua, el aire dura siete veces más y ves más lejos."),
"biome.panthalassa": ("Panthalassa", "Panthalassa"),
"notebook.panthalassa": ("Panthalassa", "Panthalassa"),
"notebook.panthalassa.text": ("The ocean that covered half the planet. The Rheic Ocean, between the two great continents, was closing: their crash raised mountains.",
    "El océano que cubría medio planeta. El mar Reico, entre los dos continentes grandes, se estaba cerrando: del choque salieron montañas."),
"notebook.shallow_sea": ("Borrowed Sea", "Mar prestado"),
"notebook.shallow_sea.text": ("Warm, shallow water over the continent. Each time the southern ice grew, the sea level dropped and all this dried out.",
    "Agua tibia y playa encima del continente. Cada vez que crecía el hielo del sur, bajaba el nivel del mar y todo esto quedaba seco."),
"notebook.reef": ("Algae Reef", "Arrecife de algas"),
"notebook.reef.text": ("After an extinction 20 million years earlier, corals built little. Leaf algae and stony sponges made these mounds.",
    "Tras una extinción de unos 20 millones de años antes, los corales construían poco. Estos montes los hacían algas y esponjas."),
"notebook.fusulinid": ("Fusulinids", "Fusulínidos"),
"notebook.fusulinid.text": ("Each grain, like a grain of rice, was the shell of a single cell. There were so many that they became whole layers of rock.",
    "Cada granito, como de arroz, fue la concha de una sola célula. Eran tantos que formaron capas enteras de roca."),
"notebook.horn_coral": ("Horn Coral", "Coral cuerno"),
"notebook.horn_coral.text": ("Each horn was one animal, with its tentacles up. This group of corals disappeared at the end of the Permian.",
    "Cada cuerno era un solo animal, con los tentáculos arriba. Este grupo de corales desapareció al final del Pérmico."),
"notebook.brachiopod": ("Brachiopods", "Braquiópodos"),
"notebook.brachiopod.text": ("They look like clams, but they are not: they are closer to the bryozoans, the lace fans that grow beside them.",
    "Parecen almejas y no lo son: están más cerca de los briozoos, los abanicos de encaje que crecen al lado."),
"notebook.sea_urchin": ("Archaeocidaris", "Archaeocidaris"),
"notebook.sea_urchin.text": ("A sea urchin with long spines. The loose spines are common fossils in Kansas and Texas. Do not step on it.",
    "Un erizo de púas largas. Las púas sueltas son fósiles comunes en Kansas y en Texas. No lo pises."),
"notebook.goniatite": ("Goniatite", "Goniatite"),
"notebook.goniatite.text": ("A relative of ammonites, with zigzag lines inside the shell. It swam backwards. In real life it was hand sized or smaller.",
    "Pariente de los amonites, con líneas en zigzag dentro de la concha. Nadaba para atrás. En la realidad entraba en una mano."),
"notebook.orthocone": ("Straight Nautiloid", "Nautiloideo recto"),
"notebook.orthocone.text": ("Its shell was a cone full of gas chambers. Most were small, but Rayonnoceras, a bit older, passed two meters.",
    "Su concha era un cono con cámaras de gas. La mayoría eran chicos, pero el Rayonnoceras, algo más viejo, pasaba los dos metros."),
"notebook.trilobite": ("Ditomopyge", "Ditomopyge"),
"notebook.trilobite.text": ("One of the last trilobites: by now few kinds were left. It rolled up to hide its legs. In real life it was about 2 cm long.",
    "De los últimos trilobites: ya quedaban pocas clases. Se enroscaba para tapar las patas. En la realidad medía unos 2 cm."),
"notebook.stethacanthus": ("Stethacanthus", "Stethacanthus"),
"notebook.stethacanthus.text": ("Relative of sharks and chimaeras. The anvil on its back seems to have been only for males, perhaps to show off.",
    "Pariente de tiburones y quimeras. El yunque del lomo parece haber sido solo de los machos, quizá para lucirse."),
}


def generar(prestado):
    g = SimpleNamespace(**prestado)
    js, save, MOD, ASSETS, DATA, RES = g.js, g.save, g.MOD, g.ASSETS, g.DATA, g.RES
    m = lambda n: f"{MOD}:{n}"
    r = random.Random(3105)
    def por(c, k): return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)
    def lienzo(): return Image.new("RGBA", (16, 16))
    def pon(img, x, y, c, k=1.0):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 16 and 0 <= y < 16: img.putpixel((x, y), por(c, k * r.uniform(.94, 1.06)))

    # Algas: hojas anchas y onduladas, verdes con el borde de cal.
    im = lienzo()
    for cx, alto, cae in ((3, 9, -2), (12, 10, 2), (8, 13, .6), (5, 6, -1), (10, 6, 2)):
        for q in range(alto * 2):
            k = q / (alto * 2); ancho = 2.6 * math.sin(min(1, k * 1.25) * math.pi * .85) + .6; x0, y = cx + cae * k * k * 1.6, 15 - alto * k
            for d in range(-3, 4):
                if abs(d) <= ancho: pon(im, x0 + d, y, (196, 206, 158) if abs(d) > ancho - .9 else (96, 146, 84) if d else (74, 118, 70))
    save(im, "block/phylloid_algae")
    # Corales cuerno: conos curvos con estrías y la corona de tentáculos.
    im = lienzo()
    for cx, alto, cae in ((3.5, 8, -1.4), (11.5, 9, 1.6), (7.5, 6, .3)):
        for q in range(alto * 2):
            k = q / (alto * 2); a = .5 + 1.9 * k; x0, y = cx + cae * k * k, 15 - (alto - 2) * k
            for d in range(-3, 4):
                if abs(d) <= a: pon(im, x0 + d, y, (206, 170, 126) if (q // 2) % 2 else (172, 130, 94), 1.12 - .1 * (d + 2))
        for d in (-3, -2, -1, 0, 1, 2, 3):
            for h in range(2 if d % 2 else 3): pon(im, cx + cae + d * (.75 + .15 * h), 15 - (alto - 2) - 1 - h, (242, 134, 84) if h else (226, 98, 70))
    save(im, "block/horn_coral")
    # Briozoo: un abanico de encaje, con ventanitas.
    im = lienzo()
    for y in range(3, 15):
        for x in range(16):
            dx, dy = x - 7.5, 15 - y; R = math.hypot(dx, dy); a = math.atan2(dx, dy)
            if R < 12.4 and abs(a) < 1.05 + .05 * math.sin(R):
                if int((a + 2) * (5 + R * .5)) % 2 == 0 or int(R) % 3 == 0: pon(im, x, y, (206, 164, 206) if R > 9 else (164, 116, 170))
    pon(im, 7, 15, (120, 84, 124)); pon(im, 8, 15, (120, 84, 124))
    save(im, "block/bryozoan")
    # Conchas: costillas en abanico.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            a = math.atan2(x - 7.5, 17 - y); R = math.hypot(x - 7.5, 17 - y)
            pon(im, x, y, (150, 118, 92) if int((a + 2) * 9) % 2 else (212, 190, 156), .82 if int(R) % 5 == 0 else 1)
    save(im, "block/brachiopods")
    # Erizo: cuerpo a gajos, y las púas aparte.
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (112, 70, 92) if (x // 2 + y // 2) % 2 else (86, 50, 74)); (x % 4 == 1 and y % 4 == 1) and pon(im, x, y, (210, 186, 176))
    save(im, "block/sea_urchin")
    im = lienzo()
    for i in range(13):
        a = math.pi * (i + .5) / 13; L = 9 + 2 * (i % 2)
        for q in range(L * 2): pon(im, 7.5 + math.cos(a) * q / 2, 12 - math.sin(a) * q / 2, (208, 176, 160) if q // 4 % 2 else (134, 84, 104))
    save(im, "block/sea_urchin_spines")
    # Esponja de piedra: capas finas y poros.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            capa = (y + round(1.4 * math.sin(x * TAU / 16))) % 5
            pon(im, x, y, (150, 82, 58) if capa == 0 else (206, 132, 88) if (x + capa) % 3 else (184, 112, 74))
    save(im, "block/chaetetid")
    # Caliza: granos como de arroz, cada uno para su lado.
    im = lienzo()
    for y in range(16):
        for x in range(16): pon(im, x, y, (188, 180, 158), r.uniform(.96, 1.04))
    for i in range(15):
        x, y, a = r.uniform(0, 16), r.uniform(0, 16), r.uniform(0, math.pi)
        for q in (-1.5, -.75, 0, .75, 1.5):
            X, Y = int(round(x + math.cos(a) * q)) % 16, int(round(y + math.sin(a) * q)) % 16
            im.putpixel((X, Y), por((228, 220, 198), 1.0 if abs(q) < 1 else .93)); X2, Y2 = X, (Y + 1) % 16
            if im.getpixel((X2, Y2))[0] < 200: im.putpixel((X2, Y2), por((146, 134, 112), 1))
    save(im, "block/fusulinid_limestone")

    cruz = lambda n: {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": m(f"block/{n}")}}
    for n in ("phylloid_algae", "horn_coral", "bryozoan"): js(ASSETS / f"models/block/{n}.json", cruz(n))
    def caja(a, b, giro=None):
        return {"from": a, "to": b, **({"rotation": {"origin": [(p + q) / 2 for p, q in zip(a, b)], "axis": "y", "angle": giro}} if giro else {}), "faces": {c: {"texture": "#t"} for c in ("up", "down", "north", "south", "east", "west")}}
    js(ASSETS / "models/block/brachiopods.json", {"parent": "minecraft:block/block", "textures": {"t": m("block/brachiopods"), "particle": m("block/brachiopods")}, "elements": [
        caja([2, 0, 3], [7, 2, 7], 22.5), caja([3, 2, 4], [6, 3, 6], 22.5), caja([9, 0, 2], [13, 2, 5], -22.5), caja([8, 0, 8], [14, 3, 13]), caja([9, 3, 9], [13, 4, 12]), caja([3, 0, 10], [6, 2, 13], 45)]})
    pua = lambda giro: {"from": [1, 0, 8], "to": [15, 14, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": giro}, "shade": False, "faces": {c: {"uv": [0, 0, 16, 16], "texture": "#p"} for c in ("north", "south")}}
    js(ASSETS / "models/block/sea_urchin.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": m("block/sea_urchin"), "p": m("block/sea_urchin_spines"), "particle": m("block/sea_urchin")},
        "elements": [caja([5, 0, 5], [11, 5, 11]), pua(45), pua(-45), pua(0), {**pua(0), "from": [8, 0, 1], "to": [8, 14, 15], "faces": {c: {"uv": [0, 0, 16, 16], "texture": "#p"} for c in ("east", "west")}}]})
    for n in MACIZOS: js(ASSETS / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": m(f"block/{n}")}})
    for n in PLANTADOS + MACIZOS:
        # Cada mata mira para un lado distinto.
        js(ASSETS / f"blockstates/{n}.json", {"variants": {"": [{"model": m(f"block/{n}"), **({"y": y} if y else {})} for y in ((0, 90, 180, 270) if n in PLANTADOS[3:] else (0,))]}})
        js(ASSETS / f"models/item/{n}.json", {"parent": m(f"block/{n}")} if n in PLANTADOS[3:] + MACIZOS else {"parent": "minecraft:item/generated", "textures": {"layer0": m(f"block/{n}")}})
        js(DATA / f"loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [g.entrega(m(n), g.sobrevive)]})
    p = RES / "data/minecraft/tags/block/mineable/pickaxe.json"; t = json.loads(p.read_text()); t["values"] += [m(n) for n in MACIZOS if m(n) not in t["values"]]; js(p, t)

    # Concha nacarada: una espiral con brillo.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5; R, a = math.hypot(dx, dy), math.atan2(dy, dx); borde = 6.9 - .5 * a / math.pi
            if R > borde and not (x > 9 and 9 < y < 14 and x < 15): continue
            u = (R - 2.7 * a / TAU) / 2.7 % 1; irisa = .5 + .5 * math.sin(a * 2 + R)
            pon(im, x, y, (122, 84, 78) if R > borde - 1 or u < .22 else tuple(p + (q - p) * irisa for p, q in zip((246, 226, 214), (206, 218, 232))))
    save(im, "item/nacre_shell"); js(ASSETS / "models/item/nacre_shell.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/nacre_shell")}})
    # Escafandra: casco de nácar con un vidrio redondo.
    im = lienzo()
    for y in range(16):
        for x in range(16):
            R = math.hypot(x - 7.5, (y - 7.5) * 1.02); V = math.hypot(x - 7.5, y - 7.8)
            if y >= 12 and 2 <= x <= 13 and y < 15: pon(im, x, y, (176, 112, 66) if y == 12 else (138, 84, 52))
            elif R < 6.8: pon(im, x, y, (176, 112, 66) if 3.4 < V < 4.5 else (158, 214, 220) if V <= 3.4 and x + y < 14 else (104, 168, 184) if V <= 3.4 else (150, 112, 102) if R > 5.9 else (238, 220, 210) if (x + 2 * y) % 5 else (208, 216, 230))
    save(im, "item/diver_helmet"); js(ASSETS / "models/item/diver_helmet.json", {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/diver_helmet")}})
    puesto = Image.new("RGBA", (64, 32))
    for y in range(16):
        for x in range(32):
            if not (y >= 8 or 8 <= x < 24): continue
            c = (238, 220, 210) if (x + 2 * y) % 5 else (208, 216, 230)
            if y >= 14 or y == 8: c = (176, 112, 66)
            if 8 <= x < 16 and 9 <= y < 14:
                if 9 <= x < 15 and 10 <= y < 14: continue
                c = (176, 112, 66)
            puesto.putpixel((x, y), por(c, r.uniform(.95, 1.05)))
    save(puesto, "models/armor/nacre_layer_1"); save(Image.new("RGBA", (64, 32)), "models/armor/nacre_layer_2")
    p = DATA.parent / "minecraft/tags/item/head_armor.json"; t = json.loads(p.read_text()); t["values"].append(m("diver_helmet")); js(p, t)
    # Con las conchas que sobran se hacen bloques como los de la máquina.
    js(DATA / "recipe/ammonite_shell_from_nacre.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["CC", "CC"], "key": {"C": {"item": m("nacre_shell")}}, "result": {"id": m("ammonite_shell"), "count": 4}})
    nac = m("nacre_shell")
    g.botin("goniatite", (nac, 1, 1, .8)); g.botin("orthocone", (nac, 1, 3, 1), (g.CARNE, 1, 2, 1)); g.botin("trilobite", (m("chitin"), 1, 1, .5)); g.botin("stethacanthus", (g.CARNE, 2, 5, 1), (g.HUESO, 1, 2, 1))
    for etiqueta, nuevos in (("can_breathe_under_water", ("goniatite", "orthocone", "trilobite", "stethacanthus")), ("aquatic", ("goniatite", "orthocone", "stethacanthus")), ("arthropod", ("trilobite",))):
        p = RES / f"data/minecraft/tags/entity_type/{etiqueta}.json"; t = json.loads(p.read_text()); t["values"] += [m(n) for n in nuevos if m(n) not in t["values"]]; js(p, t)
