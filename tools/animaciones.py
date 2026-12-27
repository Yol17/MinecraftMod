"""Animaciones de las criaturas que usan GeckoLib, y exportación a los archivos que abre Blockbench.

Los ángulos van en radianes y las posiciones en píxeles, con los ejes de generar_criaturas.py:
"y" crece hacia abajo, la cabeza mira a -z. En x, positivo baja la cabeza y sube la cola.
"""
import json, math

SUAVE, ENTRA, SALE, REBOTE, RECTO = "easeInOutSine", "easeInQuad", "easeOutCubic", "easeOutBack", "linear"
CURVAS = {SUAVE: lambda k: (1 - math.cos(math.pi * k)) / 2, ENTRA: lambda k: k * k, SALE: lambda k: 1 - (1 - k) ** 3,
          REBOTE: lambda k: 1 + 2.70158 * (k - 1) ** 3 + 1.70158 * (k - 1) ** 2, RECTO: lambda k: k}
TAU = math.tau
MUESTRAS = 16  # por ciclo en las marchas, y por segundo en las patas apoyadas


def valor(claves, t):
    """Valor de una pista [(tiempo, (x, y, z), curva)] en el instante t."""
    if t <= claves[0][0]: return claves[0][1]
    for (t0, a, _), (t1, b, curva) in zip(claves, claves[1:]):
        if t <= t1:
            k = CURVAS[curva]((t - t0) / (t1 - t0)) if t1 > t0 else 1
            return tuple(p + (q - p) * k for p, q in zip(a, b))
    return claves[-1][1]


def pose(anim, t):
    """{hueso: (giro, corrimiento)} en el instante t."""
    if anim["loop"]: t %= anim["dur"]
    return {h: tuple(valor(p[c], t) if c in p else (0, 0, 0) for c in ("r", "p")) for h, p in anim["huesos"].items()}


def giro(a, v):
    c, s = math.cos(a), math.sin(a)
    return c * v[0] - s * v[1], s * v[0] + c * v[1]


def ondas(dur, *terminos, n=None):
    """Pista cíclica: cada término es (eje, amplitud, ciclos, fase)."""
    n = n or max(8, 8 * max(int(t[2]) for t in terminos))
    return [(dur * i / n, tuple(sum(a * math.sin(TAU * (c * i / n) + f) for e, a, c, f in terminos if e == eje) for eje in range(3)), RECTO) for i in range(n + 1)]


def temblor(t0, t1, base, amp, hz=11):
    n = int((t1 - t0) * hz * 2)
    return [(t0 + (t1 - t0) * i / n, tuple(b + a * (1 if i % 2 else -1) * (1 if i % 3 else .5) for b, a in zip(base, amp)), SUAVE) for i in range(1, n)]


G = lambda v: tuple(round(math.degrees(q), 3) + 0.0 for q in v)


def reposo(rx): return rx if isinstance(rx, tuple) else (rx, 0, 0)


def exportar(nombre, c, uv, anims, carpeta):
    """Escribe geo/ y animations/ con el formato Bedrock que usan GeckoLib y Blockbench."""
    absoluto = {"root": (0, 0, 0)}; huesos = []
    for n, (padre, piv, rx, cajas, _) in c["partes"].items():
        a = absoluto[n] = tuple(p + q for p, q in zip(absoluto[padre], piv))
        cubos = []
        for i, b in enumerate(cajas):
            assert all(float(v).is_integer() for v in b[3:]), f"{n}: medidas enteras, por favor"
            cubos.append({"origin": [a[0] + b[0], 24 - (a[1] + b[1] + b[4]), a[2] + b[2]], "size": list(b[3:]), "uv": list(uv[n, i]),
                          # Un pelito de diferencia entre tramos vecinos, para que las caras que coinciden no titilen.
                          **({"inflate": round(.012 * (len(huesos) % 5) + .006 * i, 3)} if "zonas" in c else {})})
        huesos.append({"name": n, **({"parent": padre} if padre != "root" else {}), "pivot": [a[0], 24 - a[1], a[2]],
                       **({"rotation": [round(math.degrees(v), 3) for v in reposo(rx)]} if any(reposo(rx)) else {}), **({"cubes": cubos} if cubos else {})})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{nombre}", "texture_width": c["tam"][0],
           "texture_height": c["tam"][1], "visible_bounds_width": 8, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": huesos}]}
    salida = {"format_version": "1.8.0", "animations": {}}
    for n, a in anims.items():
        hs = {}
        for h, pistas in a["huesos"].items():
            hs[h] = {}
            for c_, nom, f in (("r", "rotation", G), ("p", "position", lambda v: (round(v[0], 3), round(-v[1], 3) + 0.0, round(v[2], 3)))):
                if c_ in pistas:
                    hs[h][nom] = {f"{t:.4f}".rstrip("0").rstrip(".") if t else "0.0": {"vector": list(f(v)), **({"easing": e} if e != RECTO and t else {})} for t, v, e in pistas[c_]}
        salida["animations"][n] = {**({"loop": True} if a["loop"] else {"loop": "hold_on_last_frame"} if n == "death" else {}), "animation_length": a["dur"], "bones": hs,
                                   **({"sound_effects": {f"{t:g}" if t else "0.0": {"effect": e} for t, e in a["sonidos"].items()}} if a.get("sonidos") else {})}
    for ruta, d in ((f"geo/entity/{nombre}.geo.json", geo), (f"animations/entity/{nombre}.animation.json", salida)):
        p = carpeta / ruta; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, separators=(",", ":")), encoding="utf8")


def comprobar(nombre, c, anims, carpeta):
    """Lee lo exportado con las reglas de GeckoLib y lo compara, vértice por vértice, con nuestro modelo."""
    import numpy as np
    def m(ax, a):
        q = np.eye(4); i, j = ((1, 2), (2, 0), (0, 1))[ax]; q[i, i] = q[j, j] = math.cos(a); q[i, j] = -math.sin(a); q[j, i] = math.sin(a); return q
    def tr(*v): q = np.eye(4); q[:3, 3] = v; return q
    geo = json.loads((carpeta / f"geo/entity/{nombre}.geo.json").read_text())["minecraft:geometry"][0]["bones"]
    todo = json.loads((carpeta / f"animations/entity/{nombre}.animation.json").read_text())["animations"]; peor = 0
    for n, a in anims.items():
        for t in (0, a["dur"] * .31, a["dur"] * .77):
            nuestra = pose(a, t); M, B = {"root": np.eye(4)}, {None: np.eye(4)}
            for h, (padre, piv, rx, cajas, _) in c["partes"].items():
                r, q = nuestra.get(h, ((0, 0, 0), (0, 0, 0)))
                e = reposo(rx); M[h] = M[padre] @ tr(*(u + v for u, v in zip(piv, q))) @ m(2, e[2] + r[2]) @ m(1, e[1] + r[1]) @ m(0, e[0] + r[0])
            for b in geo:
                def lee(que):
                    k = todo[n]["bones"].get(b["name"], {}).get(que)
                    return valor([(float(i), v["vector"], v.get("easing", RECTO)) for i, v in k.items()], t) if k else (0, 0, 0)
                g = [math.radians(u + v) for u, v in zip(b.get("rotation", (0, 0, 0)), lee("rotation"))]; o = lee("position"); v = b["pivot"]
                B[b["name"]] = B[b.get("parent")] @ tr(-o[0], o[1], o[2]) @ tr(-v[0], v[1], v[2]) @ m(2, g[2]) @ m(1, -g[1]) @ m(0, -g[0]) @ tr(v[0], -v[1], -v[2])
                for k, caja in zip(b.get("cubes", ()), c["partes"][b["name"]][3]):
                    juego = B[b["name"]] @ (-(k["origin"][0] + k["size"][0]), k["origin"][1], k["origin"][2], 1)
                    x, y, z, w, alto, _ = caja; propio = M[b["name"]] @ (x + w, y + alto, z, 1)
                    peor = max(peor, *np.abs(juego[:3] - (-propio[0], 24 - propio[1], propio[2])))
    assert peor < .05, f"{nombre}: lo exportado difiere {peor} píxeles"
    return peor


ANIMACIONES = {}
