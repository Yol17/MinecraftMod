"""Kit para modelos detallados: patas que pisan de verdad y pintura que sigue la forma del animal.

- pata_completa(): brazo, antebrazo, mano y dedos, cada uno en su hueso.
- mover(): animación en la que se dice por dónde pasa el cuerpo y dónde pisa cada pie; las patas se resuelven solas.
- pintar(): los dibujos (bandas, vientre, escamas) se calculan en el espacio, así siguen de largo entre una caja y otra.
Los ejes son los de generar_criaturas.py: "y" crece hacia abajo, el suelo está en 24 y la cabeza mira a -z.
"""
import math, random
import numpy as np
from PIL import Image
from animaciones import RECTO, SUAVE, TAU, valor

s, c = math.sin, math.cos
TOBILLO = 2.0                 # altura del tobillo con el pie apoyado
NUDILLO = (0, 1.5, -1.5)      # donde se doblan los dedos, desde el tobillo


def rot(x, y, z):
    X = np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]]); Y = np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]])
    return np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ Y @ X


def angulos(m): return math.atan2(m[2, 1], m[2, 2]), -math.asin(max(-1, min(1, m[2, 0]))), math.atan2(m[1, 0], m[0, 0])


def armazon(partes, giros=None, corre=None):
    """Giro y lugar de cada hueso en el mundo. giros: lo que se suma al reposo."""
    R, P = {"root": np.eye(3)}, {"root": np.zeros(3)}
    for n, (padre, piv, r, _, _) in partes.items():
        g = (giros or {}).get(n, (0, 0, 0)); q = (corre or {}).get(n, (0, 0, 0))
        P[n] = P[padre] + R[padre] @ (np.array(piv, float) + q); R[n] = R[padre] @ rot(*(a + b for a, b in zip(r, g)))
    return R, P


def pata_completa(n, padre, piv, L1, L2, grosor, dedos):
    """Las dos patas de un par. piv es el del lado derecho (-x); grosor: (muslo, canilla); dedos: largos, del de adentro al de afuera."""
    r = {}; g1, g2 = grosor; a = len(dedos)
    for l, sg in (("r", 1), ("l", -1)):
        q = f"{l}_{n}"; k = -a / 2
        r[q] = (padre, (sg * piv[0], piv[1], piv[2]), (0, 0, 0), [(-g1 / 2, -g1 / 2 + .5, -g1 / 2, g1, L1 + 1, g1), (-g1 / 2 - .5, 0, -g1 / 2 - .5, g1 + 1, L1 // 2, g1 + 1)], "pata")
        r[q + "2"] = (q, (0, L1, 0), (0, 0, 0), [(-g2 / 2, -.5, -g2 / 2, g2, L2 + 1, g2), (-g2 / 2 - .5, .5, -g2 / 2 + .3, g2 + 1, L2 // 2, g2 + 1)], "pata")
        r[q + "3"] = (q + "2", (0, L2, 0), (0, 0, 0), [(k + .5, 0, -2, a - 1, 2, 4)], "pie")
        # El dedo de adentro va hacia la panza: del lado derecho es +x.
        largo = [(-k - 1 - i if sg > 0 else k + i, d) for i, d in enumerate(dedos)]
        r[q + "4"] = (q + "3", NUDILLO, (0, 0, 0), [(x, -.5 - .04 * (i % 2), -d, 1, 1, d + 1) for i, (x, d) in enumerate(largo)], "pie")
        r[q + "5"] = (q + "4", (0, 0, 0), (0, 0, 0), [(x, -.15, -d - 1, 1, 1, 1) for x, d in largo], "garra")
    return r


def resolver(partes, q, R, P, tobillo, pie, dedos, polo):
    """Giros de la pata q para dejar el tobillo en su lugar, con el pie y los dedos orientados como se pide."""
    padre = partes[q][0]; S = P[padre] + R[padre] @ np.array(partes[q][1], float)
    a, b = partes[q + "2"][1][1], partes[q + "3"][1][1]; u = tobillo - S; d = np.linalg.norm(u); u = u / d; falta = max(0, d - (a + b) * .995); d = min(d, (a + b) * .995)
    n = np.array(polo, float); n -= n @ u * u; n /= np.linalg.norm(n)
    k = (a * a + d * d - b * b) / (2 * d); codo = S + u * k + n * math.sqrt(max(0, a * a - k * k)); fin = S + u * d
    def marco(e):
        # Referencia a lo largo del animal: una pata abierta queda casi acostada hacia el costado y nunca hacia adelante.
        e = e / np.linalg.norm(e); z = np.array([0, 0, 1.]) - e[2] * e; z /= np.linalg.norm(z); return np.stack([np.cross(e, z), e, z], 1)
    m1, m2 = marco(codo - S), marco(fin - codo)
    return [angulos(m) for m in (R[padre].T @ m1, m1.T @ m2, m2.T @ pie, pie.T @ dedos)], falta


def pisada(x, z, guinada, talon=0.0, alto=0.0, garras=0.0):
    """Pie con los dedos apoyados en (x, z) y el talón levantado "talon"; o en el aire, a "alto" del suelo."""
    F = rot(0, guinada, 0); nudillo = np.array([x, 24 - TOBILLO + NUDILLO[1] - alto, z]) + F @ (0, 0, NUDILLO[2]); pie = F @ rot(talon, 0, 0)
    return nudillo - pie @ np.array(NUDILLO), pie, F @ rot(garras, 0, 0)


def quieto(partes, patas):
    """Acomoda el reposo del modelo parado. patas: {hueso: (x, z, guiñada, polo)}, del lado derecho."""
    p = dict(partes); R, P = armazon(p)
    for q, v in lados(patas).items():
        a, _ = resolver(p, q, R, P, *pisada(*v[:3]), v[3])
        for h, g in zip((q, q + "2", q + "3", q + "4"), a): p[h] = (*p[h][:2], g, *p[h][3:])
    return p


def lados(patas):
    return {f"{l}_{n}": (sg * x, z, sg * g, (sg * o[0], *o[1:])) for n, (x, z, g, o) in patas.items() for l, sg in (("r", 1), ("l", -1))}


def mover(partes, patas, dur, loop, cuerpo, pies=None, n=24, **mas):
    """cuerpo(f) -> {"hueso.r" o "hueso.p": (x, y, z)}; pies(f, q, x, z, guiñada) -> argumentos de pisada(). f va de 0 a 1."""
    ps = lados(patas); H = {}; antes = {}; peor = 0
    for i in range(n + 1):
        f = i / n; t = round(dur * f, 4); g, q_ = {}, {}
        for k, v in cuerpo(f).items():
            h, que = k.split("."); (g if que == "r" else q_)[h] = v; H.setdefault(h, {}).setdefault(que, []).append((t, tuple(float(e) for e in v), RECTO))
        R, P = armazon(partes, g, q_)
        for q, (x, z, gi, polo) in ps.items():
            a, falta = resolver(partes, q, R, P, *pisada(*(pies(f, q, x, z, gi) if pies else (x, z, gi))), polo); peor = max(peor, falta)
            for h, v in zip((q, q + "2", q + "3", q + "4"), a):
                v = [e - r for e, r in zip(v, partes[h][2])]; w = antes.get(h, (0, 0, 0))
                v = antes[h] = tuple(e - TAU * round((e - o) / TAU) for e, o in zip(v, w)); H.setdefault(h, {}).setdefault("r", []).append((t, v, RECTO))
    assert peor < .6, f"Una pata no llega al suelo por {peor:.2f} px"
    return {"dur": dur, "loop": loop, "huesos": H, **mas}


def ciclo_pie(k, viaje, apoyo, alza, talon=.75, abre=1.5):
    """Marcha: (corrimiento en z, hacia afuera, talón, alto, garras) en la fase k. Apoyado, retrocede parejo con el suelo."""
    k %= 1
    if k < apoyo:
        e = k / apoyo; h = max(0, (e - .55) / .45)
        return viaje * (e - .5), 0, talon * h * h, 0, 0
    e = (k - apoyo) / (1 - apoyo); m = viaje * (1 - apoyo) / apoyo      # sale y llega a la velocidad del suelo
    h00, h10, h01, h11 = 2 * e**3 - 3 * e**2 + 1, e**3 - 2 * e**2 + e, -2 * e**3 + 3 * e**2, e**3 - e**2
    z = h00 * viaje / 2 + h10 * m - h01 * viaje / 2 + h11 * m; arco = s(math.pi * e)
    return z, abre * arco, talon * (1 - e) ** 2 * (1 + e) - .25 * s(math.pi * e) * e, alza * arco ** 1.15, .8 * s(math.pi * min(1, e * 1.35)) * (1 - e)


def marcha(partes, patas, vel, dur, apoyo, alza, fases, cuerpo, talon=.75, n=24):
    """vel: píxeles por segundo que avanza el animal en el juego. El pie apoyado retrocede justo eso, así no patina."""
    viaje = vel * dur * apoyo
    def pies(f, q, x, z, g):
        dz, fuera, tal, alto, garras = ciclo_pie(f + fases[q], viaje, apoyo, alza, talon)
        return x + (-fuera if x < 0 else fuera), z + dz, g, tal, alto, garras
    return mover(partes, patas, dur, True, cuerpo, pies, n, velocidad=vel)


# ---------- pintura ----------
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - .47


def rampa(base, n=7):
    """De sombra fría a luz cálida."""
    b = np.array(base, float); r = []
    for i in range(n):
        k = i / (n - 1) * 2 - 1
        r.append(b * (1 + .52 * k) + np.array((-4, -2, 14)) * -min(0, k) if k < 0 else b + (np.array((255, 238, 196)) - b) * k * .42)
    return [tuple(int(max(0, min(255, v))) for v in q) for q in r]


def ruido(x, y, z, semilla=0):
    """Manchas suaves en el espacio."""
    i = [math.floor(v) for v in (x, y, z)]; f = [(v - j) for v, j in zip((x, y, z), i)]; f = [v * v * (3 - 2 * v) for v in f]; t = 0
    for a in (0, 1):
        for b in (0, 1):
            for d in (0, 1):
                r = random.Random((i[0] + a) * 73856093 ^ (i[1] + b) * 19349663 ^ (i[2] + d) * 83492791 ^ semilla).random()
                t += r * (f[0] if a else 1 - f[0]) * (f[1] if b else 1 - f[1]) * (f[2] if d else 1 - f[2])
    return t


def pintar(m, uv, caras):
    """m["piel"](punto) -> (color, luz extra) decide el dibujo; acá se le suman volumen, escamas y sombras de contacto."""
    img = Image.new("RGBA", m["tam"]); R, P = armazon(m["partes"]); ramp = {}
    NORMAL = {"up": (0, -1, 0), "down": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
    alto = {n: (min(b[1] for b in p[3]), max(b[1] + b[4] for b in p[3])) for n, p in m["partes"].items() if p[3]}
    for n, p in m["partes"].items():
        for i, b in enumerate(p[3]):
            w, h, d = (int(v) for v in b[3:]); o = np.array(b[:3], float)
            for cara, (x0, y0, cw, ch) in caras(*uv[n, i], w, h, d).items():
                N = R[n] @ np.array(NORMAL[cara], float)
                for y in range(ch):
                    for x in range(cw):
                        u, v = x + .5, y + .5
                        q = o + {"up": (u, 0, v), "down": (u, h, v), "north": (u, v, 0), "south": (w - u, v, d), "west": (0, v, d - u), "east": (w, v, u)}[cara]
                        mundo = P[n] + R[n] @ q; a, z = alto[n]
                        info = dict(hueso=n, zona=p[4], caja=i, cara=cara, x=x, y=y, cw=cw, ch=ch, k=(q[1] - a) / (z - a), local=q, p=mundo, N=N)
                        col, luz = m["piel"](info)
                        if col is None: continue
                        if len(col) == 4: img.putpixel((x0 + x, y0 + y), col); continue      # color directo, sin sombrear
                        l = .5 - .17 * N[1] - .05 * abs(N[2]) + luz
                        if y == ch - 1 and cara not in ("up", "down") and h > 3: l -= .1
                        if cara == "up" and x in (0, cw - 1) and cw > 4: l += .07
                        r = ramp.setdefault(col, rampa(col)); j = l * 6 + BAYER[y % 4, x % 4] * .6
                        img.putpixel((x0 + x, y0 + y), (*r[max(0, min(6, round(j)))], 255))
    return img
