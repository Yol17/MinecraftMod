"""Define las criaturas una sola vez y genera su modelo en Java y su textura.
Uso, desde la raíz del repo: python3 tools/generar_criaturas.py [vista_previa.png]"""
import math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(Path(__file__).parent))

# parte: (padre, pivote, rotación en x, [cajas (x, y, z, ancho, alto, largo)], zona)
# En los modelos de criaturas "y" crece hacia abajo, el suelo está en 24 y la cabeza mira a -z.
def patas(x, alto, base, zona="pata"):
    r = {}
    for lado, s in (("right", -1), ("left", 1)):
        r[f"{lado}_thigh"] = ("root", (s * x, alto, 1), -.35, [(-1, -1, -1.5, 2, 5, 3)], zona)
        r[f"{lado}_shin"] = (f"{lado}_thigh", (0, 4, 0), .6, [(-.5, -.5, -.5, 1, 5, 1)], zona)
        r[f"{lado}_foot"] = (f"{lado}_shin", (0, 4.3, 0), -.25, [(-1, 0, -2.5, 2, 1, 3)], zona)
    return r


CRIATURAS = {"Gasparinisaura": {
    "tam": (64, 64), "colores": {"lomo": (104, 122, 62), "raya": (66, 80, 40), "panza": (214, 200, 150)},
    "partes": {
        "body": ("root", (0, 15, 0), 0, [(-2.5, -2.5, -5, 5, 5, 10)], "cuerpo"),
        "neck": ("body", (0, -.5, -4), .55, [(-1.5, -5, -1.5, 3, 6, 3)], "cuello"),
        "head": ("neck", (0, -4.5, 0), -.55, [(-2, -3, -3, 4, 4, 4), (-1.5, -1.5, -6, 3, 2, 3)], "cabeza"),
        "tail1": ("body", (0, -1.5, 4.5), -.08, [(-1.5, -1, 0, 3, 3, 7)], "cola"),
        "tail2": ("tail1", (0, 0, 6.5), .05, [(-1, -.75, 0, 2, 2, 7)], "cola"),
        "tail3": ("tail2", (0, 0, 6.5), .05, [(-.5, -.5, 0, 1, 1, 6)], "cola"),
        "right_arm": ("body", (-2.2, 1, -4), .35, [(-.5, 0, -.5, 1, 4, 1)], "pata"),
        "left_arm": ("body", (2.2, 1, -4), .35, [(-.5, 0, -.5, 1, 4, 1)], "pata"),
        **patas(2, 15, 24)}}}


def empaquetar(c):
    """Ubica cada caja en la textura, por filas."""
    W, H = c["tam"]; uv = {}; x = y = alto = 0
    todas = [(n, i, b) for n, p in c["partes"].items() for i, b in enumerate(p[3])]
    for n, i, b in sorted(todas, key=lambda t: -(t[2][4] + t[2][5])):
        w, h, d = (math.ceil(v) for v in b[3:])
        if x + 2 * (w + d) > W: x, y, alto = 0, y + alto, 0
        uv[n, i] = (x, y); x += 2 * (w + d); alto = max(alto, h + d)
        assert y + h + d <= H, "La textura es chica"
    return uv


def caras(u, v, w, h, d):
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def pintar(c, uv):
    img = Image.new("RGBA", c["tam"]); r = random.Random(3); col = c["colores"]
    for n, p in c["partes"].items():
        for i, b in enumerate(p[3]):
            w, h, d = (math.ceil(t) for t in b[3:])
            for cara, (x0, y0, cw, ch) in caras(*uv[n, i], w, h, d).items():
                for y in range(ch):
                    for x in range(cw):
                        largo = {"up": y, "down": y, "west": x, "east": cw - 1 - x}.get(cara, 0)
                        k = 0 if cara == "up" else 1 if cara == "down" else (y + .5) / ch
                        base = col["panza"] if k > .66 and p[4] != "pata" else col["lomo"]
                        if p[4] in ("cuerpo", "cola", "cuello") and k < .6 and largo % 3 == 1: base = col["raya"]
                        if p[4] == "pata" and h == 1: base = col["raya"]
                        f = 1 + (r.random() - .5) * .16 - (.06 if cara in ("east", "west") else 0)
                        img.putpixel((x0 + x, y0 + y), tuple(min(255, int(t * f)) for t in base) + (255,))
            if p[4] == "cabeza" and i == 0:
                for cara, ex in (("west", 1), ("east", d - 2)):
                    x0, y0, *_ = caras(*uv[n, i], w, h, d)[cara]
                    adelante = 1 if cara == "east" else 0
                    img.putpixel((x0 + ex, y0 + 1), (30, 22, 16, 255))
                    img.putpixel((x0 + ex + (1 if cara == "west" else -1), y0 + 1), (226, 168, 58, 255))
    return img


def java(nombre, c, uv):
    s = [f"""package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class {nombre}Mesh {{
    public static LayerDefinition create() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();"""]
    cam = lambda n: "".join(t.capitalize() if i else t for i, t in enumerate(n.split("_")))
    F = lambda v: f"{float(v)}F"
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        cubos = "".join(f"\n                        .texOffs({uv[n, i][0]}, {uv[n, i][1]}).addBox({', '.join(map(F, b))})"
                        for i, b in enumerate(cajas))
        s.append(f"""        PartDefinition {cam(n)} = {cam(padre)}.addOrReplaceChild("{n}", CubeListBuilder.create(){cubos},
                PartPose.offsetAndRotation({', '.join(map(F, piv))}, {F(rx)}, 0.0F, 0.0F));""")
    s.append(f"""        return LayerDefinition.create(mesh, {c['tam'][0]}, {c['tam'][1]});
    }}

    private {nombre}Mesh() {{
    }}
}}
""")
    return "\n".join(s)


def dibujar(esc, c, uv, img, pos=(0, 0, 0), escala=1.0, giros=None):
    """Dibuja la criatura en una Escena de ver_modelos, con la misma jerarquía que usa el juego."""
    from ver_modelos import LUZ
    t = np.asarray(img).astype(float); M = {"root": np.eye(4)}
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        a = rx + (giros or {}).get(n, 0); m = np.eye(4); ca, sa = math.cos(a), math.sin(a)
        m[1, 1:3] = ca, -sa; m[2, 1:3] = sa, ca; m[:3, 3] = piv; M[n] = M[padre] @ m
        for i, b in enumerate(cajas):
            o = np.array(b[:3], float); w, h, d = b[3:]; W, H, D = (math.ceil(v) for v in b[3:])
            T = lambda p: (np.array([[1, 0, 0], [0, -1, 0], [0, 0, -1]]) @ (M[n] @ np.append(p, 1))[:3] + (0, 24, 0)) * escala + pos
            q = {"up": (o, (w, 0, 0), (0, 0, d), 0), "down": (o + (0, h, 0), (w, 0, 0), (0, 0, d), 0),
                 "north": (o, (w, 0, 0), (0, h, 0), 0), "south": (o + (w, 0, d), (-w, 0, 0), (0, h, 0), 0),
                 "west": (o + (0, 0, d), (0, 0, -d), (0, h, 0), 0), "east": (o + (w, 0, 0), (0, 0, d), (0, h, 0), 0)}
            for cara, (p, du, dv, _) in q.items():
                x0, y0, cw, ch = caras(*uv[n, i], W, H, D)[cara]
                P = T(p); U = T(np.array(p) + du) - P; V = T(np.array(p) + dv) - P
                k = 16 / t.shape[1]; k2 = 16 / t.shape[0]
                esc.cara(P, U, V, t, (x0 * k, y0 * k2, (x0 + cw) * k, (y0 + ch) * k2), LUZ[cara])


if __name__ == "__main__":
    hechas = {}
    for nombre, c in CRIATURAS.items():
        uv = empaquetar(c); img = pintar(c, uv); hechas[nombre] = (c, uv, img)
        p = RAIZ / f"src/main/resources/assets/finalera/textures/entity/{nombre.lower()}.png"
        p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
        p = RAIZ / f"src/main/java/io/github/yol17/finalera/client/model/{nombre}Mesh.java"
        p.parent.mkdir(parents=True, exist_ok=True); p.write_text(java(nombre, c, uv), encoding="utf8")
    if len(sys.argv) > 1:
        from ver_modelos import Escena
        s = Escena(1400, 620, 13, yaw=55, pitch=18, centro=(0, 9, 0))
        c, uv, img = hechas["Gasparinisaura"]
        dibujar(s, c, uv, img, (-26, 0, 26))
        dibujar(s, c, uv, img, (0, 0, 0), giros={"neck": .9, "head": .5, "right_thigh": .5, "left_thigh": -.5})
        dibujar(s, c, uv, img, (22, 0, -22), .55)
        s.guardar(sys.argv[1])
