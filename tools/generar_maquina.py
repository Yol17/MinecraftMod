"""Máquina del tiempo (modelo, animaciones, textura e ícono) y dibujos del cuaderno de campo."""
import json, math, random
from pathlib import Path
import numpy as np
from PIL import Image
from ver_modelos import Escena

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/finalera"
MATERIALES = {"cobre": (0, 0), "hierro": (16, 0), "ambar": (32, 0), "piedra": (48, 0), "panel": (0, 16), "bronce": (16, 16)}


def js(ruta, d):
    p = A / ruta; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, separators=(",", ":")), encoding="utf8")


def textura():
    r = random.Random(41); img = Image.new("RGBA", (64, 64)); luz = Image.new("RGBA", (64, 64))
    def tela(n, f):
        ox, oy = MATERIALES[n]
        for y in range(16):
            for x in range(16): img.putpixel((ox + x, oy + y), tuple(max(0, min(255, int(v))) for v in f(x, y)) + (255,))
    def metal(base, borde):
        def f(x, y):
            k = r.uniform(.94, 1.05) * (1.12 if y in (0, 1) else .82 if y == 15 else 1)
            if (x, y) in ((2, 3), (13, 3), (2, 12), (13, 12)): return [v * 1.25 for v in base]
            if (x, y) in ((2, 4), (13, 4), (2, 13), (13, 13)): return [v * .6 for v in base]
            return [v * k for v in (borde if r.random() < .07 else base)]
        return f
    tela("cobre", metal((186, 106, 72), (98, 150, 122))); tela("hierro", metal((74, 72, 80), (92, 88, 94))); tela("bronce", metal((190, 150, 78), (150, 112, 56)))
    def piedra(x, y):
        k = r.uniform(.9, 1.06) * (.72 if y % 8 == 7 or (x + (8 if y // 8 else 0)) % 16 == 15 else 1)
        return [v * k for v in (150, 128, 108)]
    tela("piedra", piedra)
    def ambar(x, y):
        d = math.hypot(x - 6, y - 5) / 13; k = 1.15 - d * .55 + r.uniform(-.04, .04)
        return (255 * k, 176 * k, 58 * k)
    tela("ambar", ambar)
    # Un bicho atrapado, como corresponde.
    for x, y in ((8, 7), (8, 8), (8, 9), (7, 8), (9, 8), (6, 7), (10, 7), (6, 10), (10, 10)): img.putpixel((32 + x, y), (92, 48, 22, 255))
    def panel(x, y):
        if 2 <= x <= 13 and 3 <= y <= 11: return (30, 40, 44)
        return [v * r.uniform(.93, 1.05) for v in (74, 72, 80)]
    tela("panel", panel)
    ox, oy = MATERIALES["panel"]
    for x in range(3, 13): img.putpixel((ox + x, oy + 7), (120, 92, 40, 255))
    for i, x in enumerate((3, 6, 9, 12)):
        for y in (6, 7, 8):
            c = ((255, 190, 80) if i == 0 else (110, 160, 150)) + (255,); img.putpixel((ox + x, oy + y), c); luz.putpixel((ox + x, oy + y), c)
    for x, c in ((4, (190, 60, 50)), (7, (220, 190, 90)), (10, (90, 160, 110))): img.putpixel((ox + x, oy + 13), c + (255,)); luz.putpixel((ox + x, oy + 13), c + (255,))
    ox, oy = MATERIALES["ambar"]; luz.paste(img.crop((ox, oy, ox + 16, oy + 16)), (ox, oy))
    (A / "textures/block").mkdir(parents=True, exist_ok=True)
    img.save(A / "textures/block/time_machine.png"); luz.save(A / "textures/block/time_machine_glowmask.png")
    return img


def cubo(desde, medida, material, giro=None, pivote=None, frente=None):
    x, y, z = medida
    def uv(m, a, b): u, v = MATERIALES[m]; return {"uv": [u, v], "uv_size": [min(a, 16), min(b, 16)]}
    c = {"origin": list(desde), "size": list(medida), "uv": {**{f: uv(material, x, y) for f in ("north", "south")}, **{f: uv(material, z, y) for f in ("east", "west")},
                                                            **{f: uv(material, x, z) for f in ("up", "down")}}}
    if frente: c["uv"]["north"] = uv(frente, 16, 16)
    if giro: c["rotation"] = list(giro); c["pivot"] = list(pivote)
    return c


CENTRO = 31


def aro(radio, grosor, ancho, material):
    """Octógono parado, hecho con ocho tramos."""
    largo = round(2 * radio * math.tan(math.pi / 8) + .6, 2)
    return [cubo((-largo / 2, CENTRO + radio - grosor, -ancho / 2), (largo, grosor, ancho), material, (0, 0, i * 45), (0, CENTRO, 0)) for i in range(8)]


def modelo():
    base = [cubo((-12, 0, -12), (24, 3, 24), "piedra"), cubo((-9, 3, -9), (18, 2, 18), "hierro"), cubo((-4, 5, -4), (8, 9, 8), "cobre"),
            cubo((-6, 13, -5), (12, 3, 10), "hierro")] + \
           [cubo((x, 3, z), (3, 3, 3), "bronce") for x in (-11.5, 8.5) for z in (-11.5, 8.5)]
    consola = [cubo((-7, 5, -12), (14, 10, 2), "hierro", (-22, 0, 0), (0, 5, -11), frente="panel")]
    pivote = [0, CENTRO, 0]
    return [{"name": "base", "pivot": [0, 0, 0], "cubes": base + consola},
            {"name": "outer", "pivot": pivote, "cubes": aro(16, 2, 4, "cobre")},
            {"name": "middle", "pivot": pivote, "cubes": aro(13, 2, 3, "bronce")},
            {"name": "inner", "parent": "middle", "pivot": pivote, "cubes": aro(10, 1.5, 2, "cobre")},
            {"name": "core", "pivot": pivote, "cubes": [cubo((-3, CENTRO - 3, -3), (6, 6, 6), "ambar", (45, 0, 35), pivote)]}]


def animaciones():
    v = lambda *p: {"vector": list(p)}
    suave = lambda p, e="easeInOutSine": {"vector": list(p), "easing": e}
    return {"idle": {"loop": True, "animation_length": 12, "bones": {
                "middle": {"rotation": {"0.0": v(0, 0, 0), "12": v(0, 360, 0)}}, "inner": {"rotation": {"0.0": v(0, 0, 0), "12": v(720, 0, 0)}},
                "core": {"rotation": {"0.0": v(0, 0, 0), "12": v(0, -720, 0)},
                         "position": {"0.0": v(0, 0, 0), **{str(t): suave((0, .8 if t % 6 == 3 else 0, 0)) for t in (3, 6, 9, 12)}}}}},
            "travel": {"loop": "hold_on_last_frame", "animation_length": 4, "bones": {
                "middle": {"rotation": {"0.0": v(0, 0, 0), "4": suave((0, 2520, 0), "easeInQuad")}},
                "inner": {"rotation": {"0.0": v(0, 0, 0), "4": suave((3600, 0, 0), "easeInQuad")}},
                "core": {"rotation": {"0.0": v(0, 0, 0), "4": suave((720, -2160, 0), "easeInQuad")},
                         "scale": {"0.0": v(1, 1, 1), "3.4": suave((1.5, 1.5, 1.5), "easeInQuad"), "4": suave((2.2, 2.2, 2.2), "easeOutQuad")}}}},
            # Descontrolada: los aros giran sin parar y el centro late.
            "frenzy": {"loop": True, "animation_length": 1, "bones": {
                "middle": {"rotation": {"0.0": v(0, 0, 0), "1": v(0, 1440, 0)}, "position": {"0.0": v(0, 0, 0), "0.25": v(.6, .4, 0), "0.5": v(0, -.5, .6), "0.75": v(-.6, .3, -.4), "1": v(0, 0, 0)}},
                "inner": {"rotation": {"0.0": v(0, 0, 0), "1": v(1800, 0, 360)}},
                "core": {"rotation": {"0.0": v(0, 0, 0), "1": v(720, -1080, 0)}, "scale": {"0.0": v(1.6, 1.6, 1.6), "0.5": v(2.6, 2.6, 2.6), "1": v(1.6, 1.6, 1.6)}}}}}


def giro(e, g):
    c, s = math.cos(g), math.sin(g); m = np.eye(3); i, j = ((1, 2), (2, 0), (0, 1))[e]; m[i, i] = m[j, j] = c; m[i, j] = -s; m[j, i] = s; return m


def dibujar(img, huesos, giros, w, h, zoom, fondo=None, yaw=200, pitch=14):
    s = Escena(w, h, zoom, yaw=yaw, pitch=pitch, centro=(0, 24, 0)); t = np.asarray(img).astype(float)
    if fondo: s.img[:] = fondo
    for b in huesos:
        cad = [b] + [q for q in huesos if q["name"] == b.get("parent")]
        for c in b["cubes"]:
            def M(p):
                p = np.array(p, float)
                if "rotation" in c:
                    v = np.array(c["pivot"], float); g = [math.radians(q) for q in c["rotation"]]; p = giro(2, g[2]) @ giro(1, g[1]) @ giro(0, g[0]) @ (p - v) + v
                for q in cad:
                    g = [math.radians(k) for k in giros.get(q["name"], (0, 0, 0))]; v = np.array(q["pivot"], float); p = giro(2, g[2]) @ giro(1, g[1]) @ giro(0, g[0]) @ (p - v) + v
                return p
            o, d = np.array(c["origin"], float), np.array(c["size"], float); x, y, z = d
            for f, (p, du, dv) in {"up": ((0, y, 0), (x, 0, 0), (0, 0, z)), "north": ((x, y, 0), (-x, 0, 0), (0, -y, 0)), "south": ((0, y, z), (x, 0, 0), (0, -y, 0)),
                                   "east": ((x, y, z), (0, 0, -z), (0, -y, 0)), "west": ((0, y, 0), (0, 0, z), (0, -y, 0))}.items():
                a = M(o + p); u = c["uv"][f]; q = [u["uv"][0] / 4, u["uv"][1] / 4, (u["uv"][0] + u["uv_size"][0]) / 4, (u["uv"][1] + u["uv_size"][1]) / 4]
                n = np.cross(M(o + p + du) - a, M(o + p + dv) - a); n = abs(n / (np.linalg.norm(n) + 1e-9)); luz = min(1.0, .62 * n[0] + 1.0 * n[1] + .8 * n[2])
                s.cara(a, M(o + p + du) - a, M(o + p + dv) - a, t, q, 1.0 if "ambar" == next((k for k, m in MATERIALES.items() if list(m) == u["uv"]), "") else luz)
    return s


def maquina():
    img = textura(); huesos = modelo()
    js("geo/block/time_machine.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.time_machine", "texture_width": 64,
       "texture_height": 64, "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.5, 0]}, "bones": huesos}]})
    js("animations/block/time_machine.animation.json", {"format_version": "1.8.0", "animations": animaciones()})
    js("blockstates/time_machine.json", {"variants": {"": {"model": "finalera:block/time_machine"}}})
    js("models/block/time_machine.json", {"textures": {"particle": "minecraft:block/copper_block"}})
    pose = {"middle": (0, 40, 0), "inner": (55, 0, 0)}
    s = dibujar(img, [h for h in huesos if h["name"] != "core"], pose, 256, 256, 5.0, yaw=215, pitch=18); alfa = (s.z > -1e8).astype(float)[..., None] * 255
    ico = Image.fromarray(np.clip(np.concatenate([s.img, alfa], 2), 0, 255).astype("uint8")).resize((64, 64), Image.LANCZOS)
    (A / "textures/item").mkdir(exist_ok=True); ico.save(A / "textures/item/time_machine.png")
    js("models/item/time_machine.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "finalera:item/time_machine"}})
    # Ámbar de grieta: el mismo ámbar, con la grieta violeta adentro en lugar del bicho.
    a = Image.open(A / "textures/item/amber.png").convert("RGBA")
    for y in range(16):
        for x in range(16):
            if a.getpixel((x, y))[:3] == (74, 36, 14): a.putpixel((x, y), (240, 160, 40, 255))
    for y, fila in {4: "9", 5: "89", 6: "789", 7: "6789", 8: "678", 9: "67", 10: "6", 11: "5"}.items():
        for i, x in enumerate(fila): a.putpixel((int(x), y), [(255, 226, 255), (206, 92, 240), (112, 30, 160)][min(2, abs(2 * i + 1 - len(fila)))] + (255,))
    a.save(A / "textures/item/rift_amber.png")
    js("models/item/rift_amber.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "finalera:item/rift_amber"}})
    return img, huesos, pose


def cuaderno():
    r = random.Random(77); g = A / "textures/gui"; g.mkdir(parents=True, exist_ok=True)
    W, H = 320, 200; img = Image.new("RGBA", (512, 256)); v = np.random.default_rng(5); mancha = np.asarray(Image.fromarray((v.random((9, 14)) * 255).astype("uint8")).resize((W, H), Image.BICUBIC)).astype(float) / 255
    for y in range(H):
        for x in range(W):
            if min(x, W - 1 - x) + min(y, H - 1 - y) < 3: continue
            borde = x < 5 or x >= W - 5 or y < 5 or y >= H - 5
            if borde: c = [q * r.uniform(.92, 1.06) * (1.15 if y < 2 or x < 2 else 1) for q in (92, 58, 36)]
            else:
                k = .95 + .07 * mancha[y, x] + r.uniform(-.012, .012); d = abs(x - W / 2 + .5)
                k *= 1 - max(0, 14 - d) / 14 * .28; m = min(x - 5, W - 6 - x, y - 5, H - 6 - y); k *= .9 + min(m, 6) / 60
                c = [q * k for q in (238, 222, 184)]
            img.putpixel((x, y), tuple(max(0, min(255, int(q))) for q in c) + (255,))
    for y in range(6, H - 6): img.putpixel((W // 2, y), (150, 122, 84, 255))
    # Casillero, casillero elegido, candado y signo de pregunta.
    for i, (b, f) in enumerate((((168, 138, 96), (226, 206, 164)), ((176, 84, 40), (250, 232, 184)))):
        for y in range(22):
            for x in range(22): img.putpixel((i * 24 + x, 208 + y), (b if x in (0, 21) or y in (0, 21) else f) + (255,))
    for y, fila in enumerate(("..xxxx..", ".x....x.", ".x....x.", "xxxxxxxx", "xxxooxxx", "xxxooxxx", "xxxxxxxx", "xxxxxxxx")):
        for x, q in enumerate(fila):
            if q != ".": img.putpixel((52 + x, 212 + y), ((238, 206, 120) if q == "x" else (60, 40, 24)) + (255,))
    img.save(g / "field_notebook.png")
    libro = Image.new("RGBA", (16, 16))
    for y in range(2, 15):
        for x in range(3, 14):
            c = (118, 74, 44) if x < 12 else (226, 210, 172)
            if x == 3: c = (82, 48, 28)
            if y in (2, 14): c = (82, 48, 28) if x < 13 else (190, 172, 134)
            libro.putpixel((x, y), tuple(int(q * r.uniform(.94, 1.05)) for q in c) + (255,))
    # Un amonite en la tapa y un señalador.
    for x, y in ((6, 6), (7, 5), (8, 5), (9, 6), (10, 7), (10, 8), (9, 9), (8, 10), (7, 10), (6, 9), (6, 8), (7, 7), (8, 7), (8, 8)): libro.putpixel((x, y), (232, 184, 92, 255))
    for y in range(12, 16): libro.putpixel((5, y), (176, 60, 44, 255))
    libro.save(A / "textures/item/field_notebook.png")
    js("models/item/field_notebook.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "finalera:item/field_notebook"}})


if __name__ == "__main__":
    img, huesos, pose = maquina(); cuaderno()
    import sys
    if len(sys.argv) > 1:
        s = dibujar(img, huesos, pose, 700, 700, 14, yaw=215); Image.fromarray(np.clip(s.img, 0, 255).astype("uint8")).save(sys.argv[1])
