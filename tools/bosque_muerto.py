"""Los animales del bosque muerto (305 millones de años) y de su mar, más un pez para el pantano. Se suman a los de carbonifero.py."""
from carbonifero import *
from carbonifero import s
import carbonifero

AL = ("wing", "hind")


def alas(z1, z2, largo, ancho, extra=()):
    """Dos pares de alas largas, siempre abiertas hacia los costados."""
    return espejo({"r_wing": ("body", (-2, -2, z1), (0, .06, .1), [(-largo, -.5, -ancho / 2, largo, 1, ancho)] + list(extra), "ala"),
                   "r_hind": ("body", (-2, -2, z2), (0, -.1, .05), [(-largo + 2, -.5, -ancho / 2, largo - 2, 1, ancho + 1)] + list(extra), "ala")})


def patitas(ancho, y, L, zs):
    return espejo({f"r_leg{i + 1}": ("body", (-ancho, y, z), (0, g, -.6), [(-L, 0, -.5, L, 1, 1)], "pata") for i, (z, g) in enumerate(zs)})


def vela(d, altos, y):
    """Espinas del lomo con travesaños y la piel entre ellas."""
    n = len(altos); paso = d / n
    p = {"sail": ("body", (0, y, 0), 0, [(-.5, -h, round(-d / 2 + paso * i), 1, h, round(paso)) for i, h in enumerate(altos)], "vela")}
    p["bars"] = ("body", (0, y, 0), 0, [(-1.5, -h * k, round(-d / 2 + paso * i) + .5, 3, 1, 1) for i, h in enumerate(altos) if h > 4 for k in (.45, .85)], "espina")
    return p


def puas(hueso, w, h, d, filas):
    """Púas inclinadas hacia atrás, repartidas por el lomo y los costados."""
    r = random.Random(hueso); arriba = []; lados = []
    for i in range(filas):
        z = d * (i + .3) / filas
        arriba += [(-.5 + dx, -h / 2 - r.choice((2, 3)), z, 1, 3, 1) for dx in ((0,) if w < 4 else (-w / 3, w / 3) if i % 2 else (0,))]
        lados += [(-w / 2 - 2, r.uniform(-h / 3, h / 4), z, 2, 1, 1), (w / 2, r.uniform(-h / 3, h / 4), z, 2, 1, 1)]
    return {f"p_{hueso}": (hueso, (0, 0, 0), 0, arriba, "pua"), f"q_{hueso}": (hueso, (0, 0, 0), 0, lados, "pua")}


NUEVAS = {
"Ophiacodon": dict(tam=(256, 128), escala=.46, partes=lagarto((10, 11, 24), (7, 8, 7, -1, -.12), [(-3.5, -5, -8, 7, 8, 9), (-2.5, -3.5, -17, 5, 6, 9)],
      (9, [(7, 8, -1, -.1), (6, 6, 0, -.06), (4, 5, 0, 0), (3, 4, 0, .05), (2, 3, 0, .05), (1, 2, 0, .04)]),
      [(("arm", 4.5, -8, 5, 8), dict(pie=(5, 5), t=4)), (("leg", 4.5, 8, 5, 8), dict(pie=(5, 5), t=4))], 11,
      {"jaw": mandibula(5, 2, 16, 2.6), "eyes": ojos(3.5, -3.5, -5, 2), "teeth": ("head", (0, 2.2, 0), 0, [(-2, 0, -16.6, 4, 1, 14)], "diente"),
       "fangs": ("head", (0, 2.2, 0), 0, [(-2.4, 0, -14.5, 1, 2, 1), (1.4, 0, -14.5, 1, 2, 1)], "diente"), "ridge": ("body", (0, -5.5, 0), 0, [(-1, -1, -11, 2, 1, 22)], "cresta")}), zonas={
    "cuerpo": dict(c=(128, 72, 44), panza=(210, 172, 116), banda=(6, 2, (72, 40, 30)), motas=(.1, (158, 96, 56))), "cabeza": dict(c=(112, 58, 38), panza=(214, 176, 120), motas=(.1, (72, 40, 30))),
    "pata": dict(c=(104, 60, 40), motas=(.12, (72, 40, 30))), "cresta": dict(c=(60, 34, 28)), "ojo": dict(c=(236, 190, 50), pupila=(16, 12, 10)), "diente": dict(c=(244, 238, 214)), "panza": dict(c=(208, 168, 114))}),
"Limnoscelis": dict(tam=(256, 128), escala=.5, partes=lagarto((13, 9, 22), (10, 8, 4, 0, 0), [(-5, -3.5, -8, 10, 7, 9), (-4, -2.5, -13, 8, 5, 5)],
      (8, [(9, 7, 0, -.1), (7, 6, 0, -.05), (5, 4, 0, 0), (3, 3, 0, .05), (2, 2, 0, .05)]),
      [(("arm", 6, -7, 5, 4), dict(pie=(5, 5), t=4)), (("leg", 6, 7, 5, 4), dict(pie=(5, 5), t=4))], 16,
      {"jaw": mandibula(8, 2, 12, 2.4), "eyes": ojos(5, -2.5, -5, 1), "teeth": ("head", (0, 2, 0), 0, [(-3.5, 0, -12.6, 7, 1, 10)], "diente")}), zonas={
    "cuerpo": dict(c=(78, 84, 92), panza=(188, 182, 164), motas=(.2, (54, 58, 68))), "cabeza": dict(c=(70, 76, 86), panza=(192, 186, 166), motas=(.2, (106, 110, 112))),
    "pata": dict(c=(68, 74, 82), motas=(.16, (48, 52, 60))), "ojo": dict(c=(200, 90, 40)), "diente": dict(c=(238, 232, 210)), "panza": dict(c=(186, 180, 162))}),
"Desmatodon": dict(tam=(256, 128), escala=.62, partes=lagarto((15, 13, 22), (9, 8, 4, 0, .05), [(-4.5, -4, -7, 9, 7, 8), (-3.5, -2, -10, 7, 5, 3)],
      (6, [(8, 7, -1, -.15), (5, 5, 0, -.1), (3, 3, 0, 0), (2, 2, 0, .1)]),
      [(("arm", 6.5, -7, 5, 6), dict(pie=(5, 5), t=5)), (("leg", 6.5, 7, 5, 6), dict(pie=(5, 5), t=5))], 12,
      {"jaw": mandibula(7, 2, 9, 2.6), "eyes": ojos(4.5, -2, -5, 1), "teeth": ("head", (0, 2, 0), 0, [(-2.5, 0, -10.6, 5, 1, 1)], "diente"), "ridge": ("body", (0, -6.5, 0), 0, [(-1.5, -1, -9, 3, 1, 18)], "cresta")}), zonas={
    "cuerpo": dict(c=(118, 112, 70), panza=(204, 190, 142), banda=(7, 2, (88, 80, 50)), motas=(.12, (142, 134, 88))), "cabeza": dict(c=(104, 92, 58), panza=(206, 190, 142)),
    "pata": dict(c=(98, 88, 56), motas=(.12, (74, 66, 42))), "cresta": dict(c=(84, 66, 42)), "ojo": dict(c=(22, 18, 14)), "diente": dict(c=(238, 230, 206)), "panza": dict(c=(200, 184, 136))}),
"Ianthasaurus": dict(tam=(128, 128), escala=.42, partes=lagarto((6, 6, 16), (4, 4, 4, -.5, -.05), [(-2.5, -2.5, -5, 5, 4, 6), (-1.5, -1.5, -7, 3, 3, 2)],
      (6, [(4, 5, 0, -.1), (3, 4, 0, -.03), (2, 2, 0, .05), (1, 1, 0, .05)]),
      [(("arm", 2.5, -5, 4, 5), dict(pie=(3, 3))), (("leg", 2.5, 5, 4, 5), dict(pie=(3, 3)))], 16.5,
      {"jaw": mandibula(3, 1, 6, 1.5), "eyes": ojos(2.5, -1.5, -3.5), **vela(16, (5, 9, 12, 13, 13, 12, 9, 5), -2.8)}), zonas={
    "cuerpo": dict(c=(84, 104, 88), panza=(212, 204, 156), banda=(5, 1, (52, 68, 62))), "cabeza": dict(c=(76, 96, 82), panza=(212, 204, 156)), "pata": dict(c=(74, 92, 78), motas=(.1, (52, 68, 62))),
    "vela": dict(c=(198, 92, 48), rayas=.8, motas=(.12, (232, 156, 70))), "espina": dict(c=(70, 52, 44)), "ojo": dict(c=(22, 18, 14)), "panza": dict(c=(210, 200, 152))}),
"Ianthodon": dict(tam=(128, 64), escala=.45, partes=lagarto((6, 7, 14), (4, 5, 4, -.5, -.15), [(-2.5, -3, -6, 5, 5, 7), (-1.5, -2, -10, 3, 4, 4)],
      (6, [(4, 5, 0, -.1), (3, 4, 0, -.05), (2, 3, 0, .03), (1, 2, 0, .04)]),
      [(("arm", 2.5, -4.5, 4, 6), dict(pie=(3, 3))), (("leg", 2.5, 4.5, 4, 6), dict(pie=(3, 3)))], 15.5,
      {"jaw": mandibula(3, 1, 9, 2), "eyes": ojos(2.5, -2, -4), "teeth": ("head", (0, 1.7, 0), 0, [(-1.2, 0, -9.7, 1, 2, 1), (.2, 0, -9.7, 1, 2, 1)], "diente")}), zonas={
    "cuerpo": dict(c=(168, 124, 66), panza=(228, 208, 158), banda=(4, 1, (92, 58, 36)), motas=(.1, (198, 152, 88))), "cabeza": dict(c=(154, 108, 58), panza=(230, 210, 160)),
    "pata": dict(c=(148, 104, 56), motas=(.1, (92, 58, 36))), "ojo": dict(c=(30, 20, 14)), "diente": dict(c=(244, 238, 216)), "panza": dict(c=(226, 204, 154))}),
"Petrolacosaurus": dict(tam=(64, 64), escala=.4, partes=lagarto((4, 4, 11), (3, 3, 5, -.5, -.25), [(-2, -2, -4, 4, 3, 4), (-1, -1, -6, 2, 2, 2)],
      (6, [(3, 3, 0, -.05), (2, 2, 0, 0), (2, 2, 0, .03), (1, 1, 0, .03), (1, 1, 0, .03)]),
      [(("arm", 1.5, -4, 5, 6), dict(pie=(3, 3), t=1)), (("leg", 1.5, 4, 6, 6), dict(pie=(3, 4), t=1))], 15.5,
      {"jaw": mandibula(2, 1, 5, 1), "eyes": ojos(2, -1.5, -3)}), zonas={
    "cuerpo": dict(c=(148, 130, 82), panza=(232, 220, 178), banda=(11, 1, (52, 78, 72)), motas=(.16, (60, 88, 80))), "cabeza": dict(c=(70, 104, 92), panza=(232, 220, 178)),
    "pata": dict(c=(136, 118, 74), motas=(.14, (60, 88, 80))), "ojo": dict(c=(20, 16, 12)), "panza": dict(c=(230, 216, 174))}),
"Meganeura": dict(tam=(128, 64), escala=.46, partes={
      "body": ("root", (0, 18, 0), 0, [(-2.5, -3, -4, 5, 6, 8)], "cuerpo"),
      "head": ("body", (0, -.5, -4), .1, [(-2, -2, -2, 4, 4, 2)], "cabeza"), "eyes": ("head", (0, 0, 0), 0, [(-3.5, -2.5, -2.5, 3, 4, 3), (.5, -2.5, -2.5, 3, 4, 3)], "ojo"),
      "jaw": ("head", (0, 1.5, -1), .2, [(-1, 0, -1, 2, 2, 1)], "pata"),
      **cadena("b", 3.5, [(3, 3, -.5, -.03), (2, 2, 0, -.02), (2, 2, 0, 0), (2, 2, 0, .02), (3, 2, 0, .02)], 6, "cuerpo"),
      **alas(-1.5, 2.5, 25, 5, [(-24, -.6, -3.2, 3, 1, 1)]), **patitas(1.5, 2, 6, ((-3, -.8), (-1, -.3), (1, .3)))}, zonas={
    "cuerpo": dict(c=(52, 96, 74), panza=(178, 172, 96), banda=(6, 2, (24, 40, 38)), brillo=.2), "cabeza": dict(c=(40, 70, 58)), "ojo": dict(c=(92, 40, 34), motas=(.2, (150, 70, 50)), brillo=.5),
    "pata": dict(c=(34, 40, 36)), "ala": dict(c=(196, 204, 186), ala=((88, 88, 70), (222, 228, 208)))}),
"Stenodictya": dict(tam=(128, 64), escala=.44, partes={
      "body": ("root", (0, 18, 0), 0, [(-2.5, -2.5, -5, 5, 5, 10)], "cuerpo"),
      "head": ("body", (0, 0, -5), .1, [(-1.5, -1.5, -3, 3, 3, 3)], "cabeza"), "eyes": ("head", (0, 0, 0), 0, [(-2.5, -1.2, -2.5, 2, 2, 2), (.5, -1.2, -2.5, 2, 2, 2)], "ojo"),
      "beak": ("head", (0, 1, -2), .5, [(-.5, 0, -1, 1, 5, 1)], "pata"),
      **cadena("b", 4.5, [(6, 3, 0, -.04), (6, 3, 0, -.03), (4, 3, 0, 0), (2, 2, 0, 0)], 4, "cuerpo"), **alas(-2.5, 3, 19, 7),
      **espejo({"r_lobe": ("body", (-2, -2, -4.5), (0, .5, .15), [(-6, -.5, -2, 6, 1, 4)], "ala"), "r_thread": ("b4", (-.5, 0, 4), (0, -.15, 0), [(-.5, -.5, 0, 1, 1, 16)], "pata")}),
      **patitas(1.5, 2, 6, ((-3.5, -.5), (0, 0), (3, .5)))}, zonas={
    "cuerpo": dict(c=(70, 58, 70), panza=(150, 128, 120), banda=(4, 1, (212, 176, 96)), borde=.85), "cabeza": dict(c=(56, 46, 58)), "ojo": dict(c=(28, 24, 34), brillo=.4), "pata": dict(c=(50, 42, 50)),
    "ala": dict(c=(172, 118, 104), ala=((66, 40, 50), (220, 178, 140)))}),
"Dracopristis": dict(tam=(128, 128), escala=.7, partes={
      "body": ("root", (0, 17, -3), 0, [(-5, -4, -7, 10, 8, 14)], "cuerpo"),
      "head": ("body", (0, 0, -6.5), 0, [(-4.5, -3.5, -7, 9, 6, 8), (-3.5, -2.5, -9, 7, 4, 2)], "cabeza"), "eyes": ojos(4.5, -2.5, -5, 1),
      "jaw": ("head", (0, 1.5, 0), .06, [(-3.5, 0, -8.5, 7, 2, 8)], "panza"), "teeth": ("head", (0, 1.2, 0), 0, [(-3, 0, -8.8, 6, 1, 6)], "diente"),
      **cadena("b", 6.5, [(8, 7, 0, 0), (6, 5, 0, 0), (4, 4, 0, 0), (2, 3, 0, 0)], 6, "cuerpo"),
      "spine1": ("body", (0, -3.5, -3), -.95, [(-1, -13, -1, 2, 13, 2)], "diente"), "d1": aleta("body", (0, -3.5, -1), -.7, (-.5, -8, 0, 1, 8, 4)),
      "spine2": ("b1", (0, -3, 3), -.95, [(-1, -12, -1, 2, 12, 2)], "diente"), "d2": aleta("b1", (0, -3, 5), -.7, (-.5, -7, 0, 1, 7, 4)),
      "caudal": aleta("b4", (0, 0, 4), .55, (-.5, -1.5, 0, 1, 3, 13)), "caudal2": aleta("b4", (0, 0, 4), -.8, (-.5, -1, 0, 1, 2, 7)),
      **espejo({"r_fin": ("body", (-4.5, 3, -3), (0, .35, -.2), [(-9, -.5, -2, 9, 1, 6)], "aleta"), "r_pelvic": ("b1", (-3, 2.5, 3), (0, .4, -.4), [(-4, -.5, -1, 4, 1, 4)], "aleta")})}, zonas={
    "cuerpo": dict(c=(74, 82, 96), panza=(206, 202, 186), motas=(.16, (48, 54, 68)), banda=(9, 2, (56, 62, 78)), brillo=.08), "cabeza": dict(c=(70, 78, 92), panza=(208, 204, 188), motas=(.14, (48, 54, 68))),
    "aleta": dict(c=(56, 64, 78), rayas=.82), "diente": dict(c=(226, 214, 180), motas=(.12, (176, 156, 116))), "ojo": dict(c=(212, 206, 90)), "panza": dict(c=(206, 200, 182))}),
"Megarachne": dict(tam=(128, 64), escala=.5, partes={
      "body": ("root", (0, 18, -2), 0, [(-6, -2.5, -6, 12, 4, 10), (-4, -3.5, -4, 8, 1, 7), (-4, -2, -8, 8, 3, 2)], "placa"),
      "head": ("body", (0, 0, -4), 0, [(-2, -4.2, -1, 4, 1, 3)], "placa"), "eyes": ("head", (0, 0, 0), 0, [(-1.8, -5, 0, 1, 1, 1), (.8, -5, 0, 1, 1, 1)], "ojo"),
      "b1": ("body", (0, -.5, 3.5), 0, [(-6, -2.5, 0, 12, 4, 6), (-4, -3.5, 0, 8, 1, 6)], "placa"), "b2": ("b1", (0, 0, 6), 0, [(-5, -2, 0, 10, 4, 4)], "placa"), "b3": ("b2", (0, 0, 4), 0, [(-3, -1.5, 0, 6, 3, 3)], "placa"),
      "telson": ("b3", (0, 0, 3), 0, [(-1, -.5, 0, 2, 1, 6)], "placa"),
      **{k: v for i, (z, L, H, g) in enumerate([(-4, 7, 8, -.55), (-1, 6, 7, -.1), (2, 7, 8, .45)]) for k, v in pata_arana(f"leg{i + 1}", 4.5, z, L, H, g, 18, .55, .35, 1).items()},
      **espejo({f"r_blade{i}": ("body", (-x, .5, -7), (-.3, g, 0), [(-.5, 0, -1, 1, 5, 1)], "pata") for i, x, g in ((1, 1.5, .1), (2, 3.5, .35))})}, zonas={
    "placa": dict(c=(122, 88, 62), panza=(168, 134, 98), borde=.68, motas=(.22, (92, 62, 44))), "pata": dict(c=(148, 110, 74), banda=(4, 1, (104, 72, 50))), "ojo": dict(c=(14, 12, 12))}),
"Iniopteryx": dict(tam=(64, 64), escala=.5, partes={
      "body": ("root", (0, 17, 0), 0, [(-3, -3, -4, 6, 6, 9)], "cuerpo"),
      "head": ("body", (0, 0, -3.5), 0, [(-3.5, -3, -5, 7, 6, 5), (-2.5, -1.5, -7, 5, 4, 2)], "cabeza"), "eyes": ojos(3.5, -2, -4, 2, .5),
      "jaw": ("head", (0, 2.5, -1), .05, [(-2, 0, -5.5, 4, 1, 5)], "panza"),
      **cadena("b", 4.5, [(4, 4, 0, 0), (2, 3, 0, 0)], 5, "cuerpo"), "caudal": aleta("b2", (0, 0, 4), 0, (-.5, -3.5, 0, 1, 7, 4), (-.5, -2, 4, 1, 4, 2)), "d1": aleta("body", (0, -2.7, 1), .35, (-.5, -4, 0, 1, 4, 3)),
      **espejo({"r_fin": ("body", (-2.5, -2.5, -2.5), (0, .3, .45), [(-13, -.5, -1, 13, 1, 2), (-11, -.4, 1, 10, 1, 3)], "aleta"), "r_pelvic": ("b1", (-1.5, 1.5, 1), (0, .4, -.5), [(-3, -.5, -1, 3, 1, 2)], "aleta")})}, zonas={
    "cuerpo": dict(c=(176, 140, 92), panza=(234, 224, 196), motas=(.14, (128, 88, 58)), brillo=.12), "cabeza": dict(c=(164, 124, 82), panza=(234, 224, 196), motas=(.14, (128, 88, 58))),
    "aleta": dict(c=(196, 112, 66), rayas=.78), "ojo": dict(c=(44, 92, 96), pupila=(12, 14, 16)), "panza": dict(c=(232, 220, 190))}),
"Edestus": dict(tam=(256, 256), escala=1.35, partes={
      "body": ("root", (0, 13, -8), 0, [(-7, -7, -10, 14, 14, 20)], "cuerpo"),
      "head": ("body", (0, 0, -9.5), 0, [(-6, -6, -8, 12, 11, 9), (-4, -4, -15, 8, 7, 7)], "cabeza"), "eyes": ojos(6, -3, -6, 2, .4),
      "jaw": ("head", (0, 4, -1), .1, [(-3, 0, -13, 6, 3, 13)], "panza"),
      # Una sola fila de dientes en el medio de cada mandíbula, curvada hacia afuera.
      "saw1": ("head", (0, 2.5, -10), -.28, [(-1, -1, -9, 2, 2, 11)] + [(-.5, 1, -9 + 2 * i, 1, 2, 1) for i in range(5)], "diente"),
      "saw2": ("jaw", (0, 1, -9), .28, [(-1, -1, -9, 2, 2, 11)] + [(-.5, -3, -8 + 2 * i, 1, 2, 1) for i in range(5)], "diente"),
      **cadena("b", 9.5, [(12, 12, 0, 0), (9, 9, 0, 0), (6, 6, 0, 0), (3, 4, 0, 0)], 9, "cuerpo"),
      "d1": aleta("body", (0, -6.5, 1), .45, (-.5, -10, 0, 1, 10, 7), (-.5, -13, 3, 1, 3, 4)),
      "caudal": aleta("b4", (0, 0, 7), .85, (-.5, -2, 0, 1, 4, 15), (-.5, -1, 15, 1, 2, 4)), "caudal2": aleta("b4", (0, 0, 7), -.85, (-.5, -2, 0, 1, 4, 13)),
      **espejo({"r_fin": ("body", (-6, 4, -4), (0, .5, -.3), [(-13, -.5, -3, 13, 1, 7)], "aleta"), "r_pelvic": ("b1", (-5, 4.5, 4), (0, .4, -.4), [(-3, -.5, -1, 3, 1, 3)], "aleta")})}, zonas={
    "cuerpo": dict(c=(70, 86, 104), panza=(218, 218, 208), motas=(.07, (56, 70, 88)), brillo=.06), "cabeza": dict(c=(66, 82, 100), panza=(218, 218, 208), motas=(.05, (56, 70, 88))),
    "aleta": dict(c=(56, 70, 88), rayas=.9), "diente": dict(c=(240, 236, 220)), "ojo": dict(c=(12, 14, 18)), "panza": dict(c=(216, 214, 202))}),
"Listracanthus": dict(tam=(256, 128), escala=.75, partes={
      "body": ("root", (0, 18, -10), 0, [(-3, -3, -5, 6, 6, 9)], "cuerpo"),
      "head": ("body", (0, 0, -4.5), 0, [(-3, -2.5, -6, 6, 4, 7)], "cabeza"), "eyes": ojos(3, -1.5, -4.5, 1), "jaw": ("head", (0, 1, 0), .08, [(-2.5, 0, -6, 5, 2, 6)], "panza"),
      **cadena("b", 3.5, [(6, 6, 0, 0), (5, 6, 0, 0), (5, 5, 0, 0), (4, 5, 0, 0), (3, 4, 0, 0), (2, 3, 0, 0), (1, 2, 0, 0)], 7, "cuerpo"),
      **puas("body", 6, 6, 4, 2), **{k: v for i, (w, h) in enumerate(((6, 6), (5, 6), (5, 5), (4, 5), (3, 4), (2, 3))) for k, v in puas(f"b{i + 1}", w, h, 7, 3).items()}}, zonas={
    "cuerpo": dict(c=(96, 74, 86), panza=(178, 152, 148), motas=(.16, (66, 50, 64))), "cabeza": dict(c=(86, 66, 78), panza=(178, 152, 148)), "pua": dict(c=(228, 206, 164)), "ojo": dict(c=(214, 190, 70)), "panza": dict(c=(176, 150, 146))}),
"Amphicentrum": dict(tam=(64, 64), escala=.45, partes={
      "body": ("root", (0, 15, 0), 0, [(-1.5, -6, -4, 3, 12, 9), (-1.5, -8, -1, 3, 2, 5), (-1.5, 6, -1, 3, 2, 5)], "cuerpo"),
      "head": ("body", (0, 0, -3.5), 0, [(-1.5, -4, -3, 3, 8, 3), (-1, -1.5, -5, 2, 4, 2)], "cabeza"), "eyes": ojos(1.5, -2, -2.5, 1, .4), "jaw": ("head", (0, 1.5, -2), .1, [(-.5, 0, -3.2, 1, 1, 3)], "panza"),
      **cadena("b", 4.5, [(3, 8, 0, 0), (2, 4, 0, 0)], 3, "cuerpo"), "caudal": aleta("b2", (0, 0, 2.5), -.6, (-.5, -1.5, 0, 1, 3, 6)), "caudal2": aleta("b2", (0, 0, 2.5), .6, (-.5, -1.5, 0, 1, 3, 6)),
      "d1": aleta("body", (0, -6, 4), .3, (-.5, -4, 0, 1, 4, 4)), "anal": aleta("body", (0, 6, 4), -.3, (-.5, 0, 0, 1, 4, 4)),
      **espejo({"r_fin": ("body", (-1.5, 2, -2), (0, .5, -.5), [(-3, -.5, 0, 3, 1, 2)], "aleta"), "r_pelvic": ("body", (-1.5, 4, 1), (0, .5, -.8), [(-2, -.5, 0, 2, 1, 2)], "aleta")})}, zonas={
    "cuerpo": dict(c=(186, 160, 84), panza=(228, 214, 158), escamas=.66, motas=(.1, (214, 192, 120))), "cabeza": dict(c=(122, 100, 58), panza=(220, 204, 150)), "aleta": dict(c=(150, 96, 56), rayas=.8),
    "ojo": dict(c=(18, 16, 16)), "panza": dict(c=(220, 204, 150))}),
}


def solo(A, p):
    """Saca de las animaciones prestadas los huesos que este animal no tiene."""
    for a in A.values(): a["huesos"] = {h: v for h, v in a["huesos"].items() if h in p}
    return A


def cazadora(p):
    A = solo(animar_mazothairos(p), p); A.pop("eat")
    A["attack"] = golpe(.4, {"head.r": [(0, (0, 0, 0)), (.12, (-.4, 0, 0)), (.24, (.3, 0, 0), ENTRA), (.4, (0, 0, 0))], "jaw.r": [(0, (0, 0, 0)), (.12, (.8, 0, 0)), (.24, (0, 0, 0)), (.4, (0, 0, 0))],
                             **{f"{l}_leg1.r": [(0, (0, 0, 0)), (.15, (0, g * -.9, 0)), (.4, (0, 0, 0))] for l, g in (("r", 1), ("l", -1))}})
    return A


def ofiacodonte(p):
    A = lagartija(p, 1.0, .5, .5, .45, .6)
    # Baja la cabeza, abre la boca y resopla.
    A["warn"] = golpe(1.6, {"f1.r": [(0, (0, 0, 0)), (.3, (.25, 0, 0)), (1.2, (.22, .1, 0)), (1.6, (0, 0, 0))], "head.r": [(0, (0, 0, 0)), (.3, (-.4, 0, 0)), (.8, (-.38, .15, 0)), (1.2, (-.4, -.1, 0)), (1.6, (0, 0, 0))],
                            "jaw.r": [(0, (0, 0, 0)), (.3, (.55, 0, 0), SALE), (1.2, (.5, 0, 0)), (1.6, (0, 0, 0))], "body.r": [(0, (0, 0, 0)), (.3, (.06, 0, 0)), (1.2, (.06, 0, 0)), (1.6, (0, 0, 0))]})
    return A


carbonifero.FORMAS |= NUEVAS
carbonifero.ANIMACIONES |= {
    "Ophiacodon": ofiacodonte, "Limnoscelis": lambda p: lagartija(p, 1.3, .5, .55, .4, pasta=True), "Desmatodon": lambda p: lagartija(p, 1.2, .45, .55, .4, pasta=True),
    "Ianthasaurus": lambda p: lagartija(p, .7, .5, .55), "Ianthodon": lambda p: lagartija(p, .7, .55, .5), "Petrolacosaurus": lambda p: lagartija(p, .5, .6, .5),
    "Meganeura": cazadora, "Stenodictya": lambda p: solo(animar_mazothairos(p), p),
    "Dracopristis": lambda p: nadador(p, .18, 1.3), "Megarachne": lambda p: solo(animar_hibbertopterus(p), p), "Iniopteryx": lambda p: nadador(p, .2, .9, aletas=.75),
    "Edestus": lambda p: nadador(p, .13, 2.0, aletas=.15), "Listracanthus": lambda p: nadador(p, .24, 1.6, 1.1, crece=.1), "Amphicentrum": lambda p: nadador(p, .22, .8, aletas=.4)}
