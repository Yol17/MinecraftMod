"""Láminas a lápiz de escenas armadas con bloques y modelos de verdad: se calcula la luz y la sombra, y recién ahí se dibuja.

Una Escena3 tiene una grilla de bloques y cajas sueltas (muñecos, animales, huesos). La usan cuaderno_laminas.py y cuaderno_titanes.py.
"""
import json, math, random
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/finalera"
TINTA = np.array((58, 40, 26), np.float32)
AMBAR, BRASA, RAYO, VERDE = (214, 128, 34), (178, 62, 26), (52, 96, 146), (52, 124, 100)


def giro(e, g):
    c, s = math.cos(math.radians(g)), math.sin(math.radians(g))
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[e], np.float32)


def gris(t):
    t = np.asarray(t).astype(np.float32); return t[..., :3] @ np.array((.3, .59, .11), np.float32) / 255


class Escena3:
    def __init__(self, nx, ny, nz):
        self.g = np.zeros((nx, ny, nz), np.uint8); self.mat = {}; self.tono = [np.ones((16, 16), np.float32)]; self.alfa = [np.zeros((16, 16), bool)]; self.brillo = [None]; self.cajas = []

    def m(self, nombre, tono=None, brillo=None, contraste=1.):
        """El número de un material. tono: un gris de 0 a 1, o nada para usar la textura del mod."""
        if nombre not in self.mat:
            if tono is None:
                t = np.asarray(Image.open(A / f"textures/block/{nombre}.png").convert("RGBA").crop((0, 0, 16, 16))); q = gris(t); a = t[..., 3] > 60
            else: q = np.clip(tono + np.random.default_rng(len(self.mat)).normal(0, .035, (16, 16)), 0, 1).astype(np.float32); a = np.ones((16, 16), bool)
            med = q[a].mean() if a.any() else .5
            self.mat[nombre] = len(self.tono); self.tono.append(np.clip(med + (q - med) * contraste, 0, 1)); self.alfa.append(a); self.brillo.append(brillo)
        return self.mat[nombre]

    def caja(self, centro, medio, R=None, tono=.6, brillo=None, caras=None):
        """caras: seis recortes de textura (x-, x+, y-, y+, z-, z+), como (gris, alfa)."""
        self.cajas.append((np.array(centro, np.float32), np.array(medio, np.float32), np.eye(3, dtype=np.float32) if R is None else np.array(R, np.float32), tono, brillo, caras))

    def palo(self, a, b, w, **k):
        a, b = np.array(a, float), np.array(b, float); d = b - a; L = np.linalg.norm(d) or 1; z = d / L; x = np.cross((0, 1, 0) if abs(z[1]) < .95 else (1, 0, 0), z); x /= np.linalg.norm(x); self.caja((a + b) / 2, (w / 2, w / 2, L / 2 + w * .2), np.stack([x, np.cross(z, x), z], 1), **k)

    # ------------------------------------------------ rayos
    def tira(self, O, D, lejos, sombra=False):
        """Lanza rayos. Devuelve distancia, normal, tono y brillo (índice). Con sombra=True, solo si choca con algo."""
        n = len(D); T = np.full(n, np.inf, np.float32); Nn = np.zeros((n, 3), np.float32); tono = np.ones(n, np.float32); luz = np.full(n, -1, np.int16); quien = np.zeros(n, np.int32)
        dim = np.array(self.g.shape); inv = 1 / np.where(np.abs(D) < 1e-7, 1e-7, D)
        t0, t1 = (0 - O) * inv, (dim - O) * inv; ent = np.maximum(np.minimum(t0, t1).max(1), 0) + 1e-3; sal = np.minimum(np.maximum(t0, t1).min(1), lejos)
        i = np.flatnonzero(ent < sal)
        if len(i) and self.g.any():
            o, d, v = O[i], D[i], inv[i]; t = ent[i]; P = o + d * t[:, None]; c = np.clip(np.floor(P).astype(np.int32), 0, dim - 1); paso = np.where(d > 0, 1, -1).astype(np.int32)
            sig = ((c + (d > 0)) - o) * v; dl = np.abs(v); eje = np.argmax(np.minimum(t0[i], t1[i]), 1); s = sal[i]; al = np.stack(self.alfa); to = np.stack(self.tono)
            while len(i):
                b = self.g[c[:, 0], c[:, 1], c[:, 2]]; h = np.flatnonzero(b)
                muere = np.zeros(len(i), bool)
                if len(h):
                    p = o[h] + d[h] * t[h, None]; e = eje[h]; f = p - np.floor(p); uu = np.where(e == 0, f[:, 2], f[:, 0]); vv = np.where(e == 1, f[:, 2], 1 - f[:, 1]); x, y = (np.clip(q * 16, 0, 15).astype(int) for q in (uu, vv)); ok = al[b[h], y, x]; h2 = h[ok]; k = i[h2]
                    T[k] = t[h2]; Nn[k, eje[h2]] = -paso[h2, eje[h2]]; tono[k] = to[b[h2], y[ok], x[ok]]; luz[k] = b[h2]; quien[k] = b[h2]; muere[h2] = True
                eje = np.argmin(sig, 1); r = np.arange(len(i)); t = sig[r, eje]; c[r, eje] += paso[r, eje]; sig[r, eje] += dl[r, eje]
                vivo = ~muere & (t < s) & (c >= 0).all(1) & (c < dim).all(1)
                if not vivo.all(): i, o, d, t, c, paso, sig, dl, eje, s = (q[vivo] for q in (i, o, d, t, c, paso, sig, dl, eje, s))
        for q, (cen, med, R, to_, br, caras) in enumerate(self.cajas):
            # Solo los rayos que pasan cerca de la caja.
            w = cen - O; r = np.linalg.norm(med) + .01; a = np.einsum("ij,ij->i", w, D); i = np.flatnonzero((a > -r) & (np.einsum("ij,ij->i", w, w) - a * a < r * r))
            if not len(i): continue
            o, d = (O[i] - cen) @ R, D[i] @ R; v = 1 / np.where(np.abs(d) < 1e-7, 1e-7, d); a, b = (-med - o) * v, (med - o) * v; lo, hi = np.minimum(a, b), np.maximum(a, b); e = lo.argmax(1); t = lo.max(1); ok = (t < hi.min(1)) & (t > 1e-3) & (t < T[i]) & (t < lejos); i, d, o, e, t = i[ok], d[ok], o[ok], e[ok], t[ok]
            if not len(i): continue
            val = np.full(len(i), to_, np.float32); s = np.sign(d[np.arange(len(i)), e])
            if caras is not None:
                p = (o + d * t[:, None]) / np.maximum(med, 1e-6) * .5 + .5; vis = np.ones(len(i), bool)
                for cara in range(6):
                    k = np.flatnonzero((e == cara // 2) & ((s > 0) == (cara % 2 == 0)))
                    if not len(k): continue
                    G, Al = caras[cara]; H, W = G.shape; u = p[k, 2] if cara < 2 else p[k, 0]; z = p[k, 2] if cara in (2, 3) else 1 - p[k, 1]
                    x, y = np.clip(u * W, 0, W - 1).astype(int), np.clip(z * H, 0, H - 1).astype(int); val[k] = G[y, x]; vis[k] = Al[y, x]
                i, e, s, t, val = i[vis], e[vis], s[vis], t[vis], val[vis]
            T[i] = t; Nn[i] = -s[:, None] * R.T[e]; tono[i] = val; quien[i] = 300 + q; luz[i] = -1 if br is None else 300 + q
        return T, Nn, tono, luz, quien

    # ------------------------------------------------ el dibujo
    def lamina(self, ojo, mira, campo=50, ancho=512, alto=288, sol=(-.5, .8, -.45), lampara=None, niebla=None, noche=0., semilla=1, cielo=0., vineta=1., exposicion=1.):
        """El dibujo terminado, en tinta sobre transparente."""
        K = 2; W, H = ancho * K, alto * K; ojo, mira = np.array(ojo, np.float32), np.array(mira, np.float32); f = mira - ojo; f /= np.linalg.norm(f); r = np.cross(f, (0, 1, 0)); r /= np.linalg.norm(r); u = np.cross(r, f); e = math.tan(math.radians(campo / 2))
        Y, X = np.mgrid[0:H, 0:W].astype(np.float32); D = (f + ((X + .5) / W * 2 - 1)[..., None] * r * e * W / H + (1 - (Y + .5) / H * 2)[..., None] * u * e).reshape(-1, 3).astype(np.float32); D /= np.linalg.norm(D, axis=1, keepdims=True); O = np.broadcast_to(ojo, D.shape).astype(np.float32)
        T, N, tono, luz, quien = self.tira(O, D, 600.); hay = np.isfinite(T); i = np.flatnonzero(hay); P = O[i] + D[i] * T[i, None] + N[i] * .012
        L = np.zeros(len(T), np.float32)
        # Luz: sol o lámpara, con sombra, más la del cielo, tapada en los rincones.
        if lampara is None:
            s = np.array(sol, np.float32); s /= np.linalg.norm(s); nl = np.clip(N[i] @ s, 0, 1); k = np.flatnonzero(nl > 0); q = np.zeros(len(i), np.float32)
            q[k] = nl[k] * ~np.isfinite(self.tira(P[k], np.broadcast_to(s, (len(k), 3)).astype(np.float32), 160.)[0])
        else:
            q = np.zeros(len(i), np.float32)
            for lp, fuerza in lampara:
                v = np.array(lp, np.float32) - P; dd = np.linalg.norm(v, axis=1); v /= dd[:, None]; nl = np.clip(np.einsum("ij,ij->i", v, N[i]), 0, 1); k = np.flatnonzero(nl > .01); tt = np.full(len(i), np.inf, np.float32); tt[k] = self.tira(P[k], v[k].astype(np.float32), 160.)[0]; q += nl * (tt > dd - 1.0) * np.clip(fuerza / (dd + 1), 0, 1.3)
        rng = np.random.default_rng(semilla); ab = np.zeros(len(i), np.float32); R = 5
        for _ in range(R):
            v = rng.normal(0, 1, (len(i), 3)).astype(np.float32); v /= np.linalg.norm(v, axis=1, keepdims=True); v = v + N[i] * 1.02; v /= np.linalg.norm(v, axis=1, keepdims=True); ab += np.minimum(self.tira(P, v.astype(np.float32), 7.)[0], 7.) / 7 / R
        ab_ = np.ones(len(T), np.float32); ab_[i] = ab; ab = np.asarray(Image.fromarray((ab_.reshape(H, W) * 255).astype("uint8")).filter(ImageFilter.BoxBlur(3))).reshape(-1)[i] / 255.
        L[i] = np.clip((.30 + .70 * tono[i]) * ((.62 - .4 * noche) * ab * (.8 + .2 * N[i][:, 1]) + .74 * q) * 1.12 * exposicion, 0, 1)
        L, T, hay, luz, quien = (v.reshape(H, W) for v in (L, T, hay, luz, quien)); N = N.reshape(H, W, 3); prof = np.where(hay, T, 600.)
        lejos = np.zeros((H, W), np.float32) if niebla is None else np.where(hay, np.clip((T - niebla[0]) / (niebla[1] - niebla[0]), 0, .86), 0)
        # Contornos: fuertes donde cambia la profundidad, finos en los cantos.
        B = np.zeros((H, W), np.float32)
        for dx, dy in ((1, 0), (0, 1)):
            z = np.roll(prof, (dy, dx), (0, 1)); n = np.roll(N, (dy, dx), (0, 1)); qq = np.roll(quien, (dy, dx), (0, 1)); rel = np.abs(z - prof) / np.minimum(z, prof); plano = np.abs(((z - prof)[..., None] * D.reshape(H, W, 3) * N).sum(-1))
            B = np.maximum(B, np.clip((plano - .5) / 1.2, 0, 1) * np.clip(rel / .03, 0, 1)); B = np.maximum(B, .42 * ((n * N).sum(-1) < .7) * (hay & np.roll(hay, (dy, dx), (0, 1)))); B = np.maximum(B, .5 * ((qq != quien) & ((qq >= 300) | (quien >= 300))))
        B[:2] = B[-2:] = 0; B[:, :2] = B[:, -2:] = 0; B = np.asarray(Image.fromarray((B * 255).astype("uint8")).filter(ImageFilter.MaxFilter(3))).astype(np.float32) / 255
        # El lápiz: un gris con el grano del papel, y rayitas cruzadas que se suman donde hay menos luz.
        fino = np.asarray(Image.fromarray(np.clip(rng.normal(128, 60, (H, W)), 0, 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1.2))).astype(np.float32) / 255 - .5; osc = np.where(hay, 1 - L, cielo); tiem = 2.4 * np.sin(Y / 31 + semilla) + 2. * np.sin(X / 43)
        raya = lambda s, paso, w: np.clip((w - np.abs(np.mod(X * .72 + s * Y * .7 + tiem, paso) - paso / 2)) * 1.2, 0, 1)
        a = np.clip(osc - .16, 0, 1) ** 1.25 * .74 + fino * .62 * np.clip(osc, 0, .6); a = np.maximum(a, 0)
        a += raya(1, 7.5, 1.9) * np.clip((osc - .34) * 1.5, 0, .30) + raya(-1.15, 8.3, 1.9) * np.clip((osc - .56) * 1.7, 0, .32) + raya(.12, 6.7, 1.5) * np.clip((osc - .76) * 2, 0, .3)
        a = np.maximum(a, B * (.90 + fino * .5)); a = np.where(hay, a * (1 - lejos), a); a = np.clip(a, 0, .97)
        C = np.broadcast_to(TINTA, (H, W, 3)).copy()
        # Lo que brilla va en lápiz de color, y tiñe lo que tiene alrededor.
        for col in {tuple(b) for b in self.brillo if b} | {tuple(c[4]) for c in self.cajas if c[4]}:
            ids = [k for k, b in enumerate(self.brillo) if b and tuple(b) == col] + [300 + k for k, c in enumerate(self.cajas) if c[4] and tuple(c[4]) == col]; M = np.isin(luz, ids).astype(np.float32); G = np.zeros((H, W), np.float32)
            for rad, k in ((5, .7), (20, .7), (56, .75)): G = np.maximum(G, np.asarray(Image.fromarray((M * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(rad))).astype(np.float32) / 255 * k)
            G = np.clip(G * 1.5, 0, .75) * (1 - M); c = np.array(col, np.float32); a_col = np.maximum(M * (.66 + .5 * fino + .24 * raya(1, 6, 1.6)), 0); m = np.clip(np.maximum(M, G * (1.15 + fino)), 0, 1)[..., None]; C = C * (1 - m) + c * m; a = np.where(M > 0, np.maximum(a_col, B * .9), np.maximum(a * (1 - G * .35), G * .55))
        # Se pierde hacia los bordes, como un apunte.
        if vineta:
            v = np.asarray(Image.fromarray((rng.random((9, 16)) * 255).astype("uint8")).resize((W, H), Image.BICUBIC)).astype(np.float32) / 255; bx, by = np.minimum(X, W - 1 - X) / W, np.minimum(Y, H - 1 - Y) / H; q = np.minimum(bx / .13, by / .13) - .55 * v * vineta + .12 * raya(1, 14, 5); a = a * np.clip(q * 1.5, 0, 1)
        im = np.concatenate([C, np.clip(a, 0, 1)[..., None] * 255], -1); al = im[..., 3:] / 255; pre = Image.fromarray(np.clip(np.concatenate([im[..., :3] * al, im[..., 3:]], -1), 0, 255).astype("uint8")); p = np.asarray(pre.resize((ancho, alto), Image.BOX)).astype(np.float32)
        p[..., :3] = np.where(p[..., 3:] > 0, p[..., :3] / np.maximum(p[..., 3:] / 255, 1e-3), TINTA); return Image.fromarray(np.clip(p, 0, 255).astype("uint8"))


# ================================================================ cosas para poner
def muneco(e, pos, yaw=0, k=1., brazos=(8, -8), piernas=(6, -6), torso=0, cabeza=0, abre=(6, 6), abre_p=(1, 1), color=None, vuelta=None):
    """Yo, con las medidas de un jugador. pos: los pies. k: cuánto mide de alto. Los ángulos, en grados: positivo es para adelante. Mira hacia -z."""
    G = giro("y", yaw) if vuelta is None else vuelta; u = k / 32.; base = np.array(pos, np.float32); T = giro("x", torso); cad = np.array((0, 12, 0), np.float32)
    def pon(p, R, med, ton): e.caja(base + G @ (np.array(p, np.float32) * u), np.array(med) * u, G @ R, ton, color)
    for s, ang, ab in ((-1, piernas[0], abre_p[0]), (1, piernas[1], abre_p[1])): R = giro("z", s * ab) @ giro("x", -ang); pon(cad + (s * 2, 0, 0) + R @ (0, -5, 0), R, (1.95, 5, 1.95), .30); pon(cad + (s * 2, 0, 0) + R @ (0, -11, 0), R, (2.1, 1, 2.1), .14)
    pon(cad + T @ (0, 6, 0), T, (4, 6, 2), .56); hom = cad + T @ (0, 11, 0); pon(cad + T @ (0, 3, 2.6), T, (2.6, 3, 1.2), .34)      # la mochila
    for s, ang, ab in ((-1, brazos[0], abre[0]), (1, brazos[1], abre[1])): R = T @ giro("z", s * ab) @ giro("x", -ang); q = hom + T @ (s * 5.6, 0, 0); pon(q + R @ (0, -2, 0), R, (1.7, 3, 1.9), .56); pon(q + R @ (0, -7, 0), R, (1.6, 2.4, 1.7), .82)
    C = T @ giro("x", cabeza); q = cad + T @ (0, 12, 0); pon(q + C @ (0, 4, 0), C, (4, 4, 4), .84); pon(q + C @ (0, 6.4, .5), C, (4.3, 2.1, 4.2), .16); mano = lambda s, ang, ab: base + G @ ((hom + T @ (s * 5.6, 0, 0) + T @ giro("z", s * ab) @ giro("x", -ang) @ np.array((0, -10, 0), np.float32)) * u)
    return mano(-1, brazos[0], abre[0]), mano(1, brazos[1], abre[1])


def animal(e, nombre, pos, yaw=0, k=1 / 16., clip="idle", t=.3, claro=.72):
    """Un animal del mod, hecho con las mismas cajas. pos: el suelo debajo de él."""
    from cuaderno_titanes import Bicho, giro as g3
    b = Bicho.__new__(Bicho); b.geo = json.loads((A / f"geo/entity/{nombre}.geo.json").read_text())["minecraft:geometry"][0]; b.anim = json.loads((A / f"animations/entity/{nombre}.animation.json").read_text())["animations"]
    tex = np.asarray(Image.open(A / f"textures/entity/{nombre}.png").convert("RGBA")); W, H = b.geo["description"]["texture_width"], b.geo["description"]["texture_height"]; esc = tex.shape[1] / W; Gt, At = gris(tex), tex[..., 3] > 60; med = Gt[At].mean(); Gt = np.clip(claro + (Gt - med) * 1.3, .08, 1)
    G = giro("y", yaw); base = np.array(pos, np.float32); mat = {}; huesos = b.anim[clip]["bones"]
    for h in b.geo["bones"]:
        q = huesos.get(h["name"], {}); p = np.array(h.get("pivot", (0, 0, 0)), float) * (-1, 1, 1); r = np.array(h.get("rotation", (0, 0, 0)), float) + b._valor(q.get("rotation"), t); d = b._valor(q.get("position"), t) * (-1, 1, 1); R = g3(-r[0], -r[1], r[2]); PR, PT = mat.get(h.get("parent"), (np.eye(3), np.zeros(3))); mat[h["name"]] = PR @ R, PT + PR @ (p + d - R @ p)
        for c in h.get("cubes", []):
            R, Tt = mat[h["name"]]; o, s = np.array(c["origin"], float), np.array(c["size"], float); f = c.get("inflate", 0); u, v = c["uv"]; w, a, l = s; cen = np.array((-(o[0] + s[0] / 2), o[1] + s[1] / 2, o[2] + s[2] / 2))
            if "rotation" in c: z = np.array(c.get("pivot", (0, 0, 0)), float) * (-1, 1, 1); x = c["rotation"]; C = g3(-x[0], -x[1], x[2]); Tt = Tt + R @ (z - C @ z); R = R @ C
            def rec(x, y, ww, hh, volteo=False):
                X0, Y0, X1, Y1 = (int(round(q * esc)) for q in (x, y, x + ww, y + hh)); X1, Y1 = max(X1, X0 + 1), max(Y1, Y0 + 1); g, al = Gt[Y0:Y1, X0:X1], At[Y0:Y1, X0:X1]
                if not g.size: return np.full((1, 1), .5, np.float32), np.zeros((1, 1), bool)
                return (g[:, ::-1], al[:, ::-1]) if volteo else (g, al)
            caras = [rec(u + l + w, v + l, l, a), rec(u, v + l, l, a, True), rec(u + l + w, v, w, l, True), rec(u + l, v, w, l, True), rec(u + l, v + l, w, a, True), rec(u + 2 * l + w, v + l, w, a)]
            e.caja(base + G @ ((Tt + R @ cen) * k).astype(np.float32), np.maximum(s / 2 + f, .02) * k, G @ R.astype(np.float32), caras=caras)


def rayo(e, a, b, w, semilla, color=RAYO, desvio=.09, ramas=3):
    r = random.Random(semilla); a, b = np.array(a, float), np.array(b, float); L = np.linalg.norm(b - a); n = max(4, int(L / (w * 7))); ps = [a + (b - a) * i / n + (np.array([r.gauss(0, 1), r.gauss(0, .4), r.gauss(0, 1)]) * L * desvio if 0 < i < n else 0) for i in range(n + 1)]
    for p, q in zip(ps, ps[1:]): e.palo(p, q, w, brillo=color)
    for _ in range(ramas):
        p = ps[r.randint(1, n - 1)]
        for j in range(3): q = p + np.array([r.gauss(0, 1), -abs(r.gauss(.6, .5)), r.gauss(0, 1)]) * L * .07; e.palo(p, q, w * (.6 - j * .12), brillo=color); p = q
