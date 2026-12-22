"""Dibuja bloques del mod en perspectiva isométrica, para revisarlos sin abrir el juego."""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/finalera"
_tex = {}


def tex(ref):
    if ref not in _tex:
        _tex[ref] = np.asarray(Image.open(A / f"textures/{ref.split(':')[1]}.png").convert("RGBA")).astype(float)
        if _tex[ref].shape[0] > _tex[ref].shape[1]: _tex[ref] = _tex[ref][:_tex[ref].shape[1]]
    return _tex[ref]


LUZ = {"up": 1.0, "south": .8, "east": .62, "north": .8, "west": .62, "down": .5}


class Escena:
    def __init__(self, w=1200, h=700, zoom=5.0, yaw=35, pitch=38, centro=(40, 4, 8)):
        self.img = np.zeros((h, w, 3)) + (120, 165, 215); self.z = np.full((h, w), -1e9)
        self.w, self.h, self.k, self.c = w, h, zoom, np.array(centro, float)
        a, b = math.radians(yaw), math.radians(pitch)
        self.r = np.array([math.cos(a), 0, -math.sin(a)])
        self.f = np.array([-math.sin(a) * math.cos(b), -math.sin(b), -math.cos(a) * math.cos(b)])
        self.u = np.cross(self.r, self.f)

    def cara(self, p0, du, dv, t, uv, luz):
        """p0 + s*du + q*dv, con s y q entre 0 y 1."""
        p0, du, dv = (np.array(v, float) for v in (p0, du, dv))
        if np.linalg.norm(np.cross(du, dv)) == 0: return
        P = lambda p: np.array([(p - self.c) @ self.r * self.k + self.w / 2, self.h / 2 - (p - self.c) @ self.u * self.k])
        o, e, g = P(p0), P(p0 + du) - P(p0), P(p0 + dv) - P(p0)
        det = e[0] * g[1] - e[1] * g[0]
        if abs(det) < 1e-6: return
        q = np.array([o, o + e, o + g, o + e + g])
        x0, y0 = np.maximum(np.floor(q.min(0)).astype(int), 0); x1, y1 = np.minimum(np.ceil(q.max(0)).astype(int) + 1, (self.w, self.h))
        if x0 >= x1 or y0 >= y1: return
        Y, X = np.mgrid[y0:y1, x0:x1]; dx, dy = X + .5 - o[0], Y + .5 - o[1]
        s = (dx * g[1] - dy * g[0]) / det; v = (dy * e[0] - dx * e[1]) / det
        m = (s >= 0) & (s <= 1) & (v >= 0) & (v <= 1)
        z = -((p0 - self.c) @ self.f + s * (du @ self.f) + v * (dv @ self.f))
        H, W = t.shape[:2]
        tu = np.clip((uv[0] + s * (uv[2] - uv[0])) * W / 16, 0, W - 1).astype(int); tv = np.clip((uv[1] + v * (uv[3] - uv[1])) * H / 16, 0, H - 1).astype(int)
        col = t[tv, tu]; m &= (z > self.z[y0:y1, x0:x1]) & (col[..., 3] > 10)
        solido = m & (col[..., 3] > 250); al = col[..., 3:][m] / 255
        self.z[y0:y1, x0:x1][solido] = z[solido]
        self.img[y0:y1, x0:x1][m] = col[..., :3][m] * luz * al + self.img[y0:y1, x0:x1][m] * (1 - al)

    def modelo(self, nombre, pos):
        m = json.loads((A / f"models/block/{nombre}.json").read_text())
        T = m["textures"]
        for e in m["elements"]:
            a, b = np.array(e["from"], float), np.array(e["to"], float); d = b - a; o = a + np.array(pos) * 16
            f = {"up": (o + (0, d[1], 0), (d[0], 0, 0), (0, 0, d[2]), (a[0], a[2], b[0], b[2])),
                 "south": (o + (0, d[1], d[2]), (d[0], 0, 0), (0, -d[1], 0), (a[0], 16 - b[1], b[0], 16 - a[1])),
                 "east": (o + (d[0], d[1], d[2]), (0, 0, -d[2]), (0, -d[1], 0), (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1])),
                 "west": (o + (0, d[1], 0), (0, 0, d[2]), (0, -d[1], 0), (a[2], 16 - b[1], b[2], 16 - a[1])),
                 "north": (o + (d[0], d[1], 0), (-d[0], 0, 0), (0, -d[1], 0), (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]))}
            for n, (p, u, v, uv) in f.items():
                if n in e["faces"]:
                    self.cara(p, u, v, tex(T[e["faces"][n]["texture"][1:]]), e["faces"][n].get("uv", uv), LUZ[n])

    def guardar(self, ruta):
        Image.fromarray(np.clip(self.img, 0, 255).astype("uint8")).save(ruta)


if __name__ == "__main__":
    P = ["skull", "spine", "ribs", "leg", "tail"]
    s = Escena(1400, 900, 8, centro=(40, 0, 24))
    for z in range(-1, 5):
        for x in range(-1, 6):
            if not (0 <= x < 5 and z in (0, 2)): s.modelo("sediment", (x, 0 if z in (-1,) or x == -1 else -.5, z))
    for x, p in enumerate(P):
        for z, suf in ((0, ""), (2, "_cracked")):
            s.modelo("fossil/cover_0", (x, 0, z)); s.modelo(f"fossil/gasparinisaura_{p}{suf}", (x, 0, z))
    s.guardar(sys.argv[1] if len(sys.argv) > 1 else "modelos.png")
