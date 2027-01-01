"""El sonido de la caída del comienzo: fall/descent (el viaje), fall/hold (el tramo que se repite si el otro lado tarda) y fall/ending.
Los tiempos son los de client/fall/Descent.java. Uso: python3 tools/sonidos/caida.py [mezcla.wav]   (necesita ffmpeg, numpy y scipy)
Todo es sintetizado, salvo el rugido, las alas y los truenos, que ya eran del mod."""
import subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve

SR = 44100
SALIDA = Path(__file__).resolve().parents[2] / "src/main/resources/assets/finalera/sounds"
GOLPES = [1.9, 3.75, 5.35, 6.75, 8.0]
HOLD, FIN, BLANCO = 8.75, 10.4, 10.1
RAYOS = [6.95, 7.45, 8.28, 8.5, 8.82, 9.0, 9.22, 9.4, 9.6]
LARGO = 13.0
azar = np.random.default_rng(252)
N = int(LARGO * SR); T = np.arange(N) / SR


def leer(nombre, tono=1.0):
    crudo = subprocess.run(["ffmpeg", "-v", "error", "-i", str(SALIDA / f"{nombre}.ogg"), "-ac", "1", "-ar", str(int(SR / tono)), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(crudo, np.float32).astype(float); return x / (abs(x).max() + 1e-9)


def filtro(x, tipo, f, orden=2):
    return sosfilt(butter(orden, f, tipo, fs=SR, output="sos"), x, axis=0)


def rampa(a, b, t=T):
    k = np.clip((t - a) / (b - a), 0, 1); return k * k * (3 - 2 * k)


def eco(x, cola, brillo=5000):
    n = int(cola * 1.6 * SR); t = np.arange(n) / SR
    sala = azar.normal(size=(n, 2)) * np.exp(-t * 6.9 / cola)[:, None] * np.minimum(t / .012, 1)[:, None]
    sala = filtro(filtro(sala, "low", brillo), "high", 120); sala /= np.sqrt((sala ** 2).sum(0))
    return np.stack([fftconvolve(x[:, c], sala[:, c])[:len(x)] for c in (0, 1)], 1)


mezcla = np.zeros((N, 2)); humedo = np.zeros((N, 2))


def poner(x, t, fuerza=1.0, lado=0.0, mojado=.3):
    i = int(t * SR); x = x[:max(N - i, 0)]
    if x.ndim == 1: x = np.stack([x * np.sqrt((1 - lado) / 2), x * np.sqrt((1 + lado) / 2)], 1) * 1.2
    if i < 0: x = x[-i:]; i = 0
    mezcla[i:i + len(x)] += x * fuerza * (1 - mojado * .5); humedo[i:i + len(x)] += x * fuerza * mojado


def velocidad(t):
    e = lambda a, b: (lambda k: k ** 3 * (k * (k * 6 - 15) + 10))(np.clip((t - a) / (b - a), 0, 1))
    v = 5 + 10.5 * e(0, 1.1) + 5 * e(3, 7) + 17 * e(8.2, 10.2)
    for g in GOLPES:
        d = (t - g - .1) / np.where(t < g + .1, .16, .34); v = v * (1 - .62 * np.exp(-d * d))
    return v


def viento(t, v):
    """Ruido en bandas que se abren con la velocidad, distinto en cada oído."""
    total = np.zeros((len(t), 2)); k = (v - 5) / 32
    for c in (0, 1):
        r = azar.normal(size=len(t) + SR)
        for banda, curva in (((60, 220), .9 + k * .8), ((220, 700), .32 + k * 1.3), ((700, 2200), .04 + k ** 1.4 * 1.0), ((2200, 7000), k ** 2.2 * .8)):
            b = filtro(r, "band", banda)[SR:]; b /= b.std()
            lento = filtro(azar.normal(size=len(t) + SR), "low", 1.6)[SR:]; lento /= lento.std()
            total[:, c] += b * curva * (1 + .28 * np.clip(lento, -2, 2)) * .07
    return total


def caer(t):
    """Una escalera que baja y nunca termina: cada voz baja una octava y la tapa la que viene de arriba."""
    y = np.zeros(len(t)); 
    for i in range(7):
        p = (i / 7 - t / 14) % 1; f = 38 * 2 ** (p * 5); amp = np.sin(np.pi * p) ** 2
        fase = np.cumsum(f) / SR * 2 * np.pi; y += amp * (np.sin(fase) + .35 * np.sin(2.01 * fase) + .15 * np.sin(3.02 * fase))
    return y / 4


def vidrio(cuantos, dura, agudo=1.0, parejo=False):
    """Astillas: cada una suena como un vasito, con sus modos desafinados."""
    n = int((dura + 1.2) * SR); y = np.zeros((n, 2))
    for _ in range(cuantos):
        t0 = azar.random() * dura if parejo else min(azar.exponential(dura * .28), dura)
        f = azar.uniform(1500, 6800) * agudo; m = int(azar.uniform(.06, .5) * SR); t = np.arange(m) / SR
        s = sum(a * np.sin(2 * np.pi * f * r * t + azar.random() * 6) * np.exp(-t * d) for r, a, d in ((1, 1, 11), (1.83, .6, 17), (2.71, .4, 26)) if f * r < 17000)
        s[:40] *= np.linspace(0, 1, 40); s *= azar.uniform(.15, 1) * np.exp(-t0 / (dura * .8)) * np.minimum(1, (m - np.arange(m)) / 200)
        i = int(t0 * SR); p = azar.uniform(.1, .9); y[i:i + m, 0] += s * np.sqrt(1 - p); y[i:i + m, 1] += s * np.sqrt(p)
    return y / (abs(y).max() + 1e-9)


def estallido(grave=52):
    n = int(1.5 * SR); t = np.arange(n) / SR
    f = grave * (1 + 2.6 * np.exp(-t * 26)); golpe = np.sin(np.cumsum(f) / SR * 2 * np.pi) * np.exp(-t * 4.2)
    r = filtro(azar.normal(size=n), "band", (900, 9000)) * np.exp(-t * 22); r /= abs(r).max()
    cuerpo = filtro(azar.normal(size=n), "band", (120, 900)) * np.exp(-t * 10); cuerpo /= abs(cuerpo).max()
    return np.tanh((golpe * 1.3 + r * .6 + cuerpo * .6) * 1.4)


def trueno(cerca):
    n = int(2.6 * SR); t = np.arange(n) / SR
    chas = filtro(azar.normal(size=n), "high", 1400) * np.exp(-t * 24) * (1 + np.sign(np.sin(t * 190 + 3 * np.sin(t * 61)))) * .5
    lento = np.interp(t, np.linspace(0, 2.6, 40), azar.uniform(.2, 1, 40)); ruedo = filtro(azar.normal(size=n), "low", 190, 3) * np.exp(-t * 1.7) * lento * np.minimum(t / .03, 1)
    return np.tanh(chas / abs(chas).max() * .8 * cerca + ruedo / abs(ruedo).max() * 1.1)


def todo():
    v = velocidad(T); mezcla[:] += viento(T, v) * (rampa(0, .5) * (1 - rampa(BLANCO - .1, BLANCO + .25)))[:, None] * 1.1
    baja = caer(T) * .3 * rampa(.1, 1) * (1 - rampa(9.9, 10.2)); poner(baja, 0, .85, 0, .35)
    # Un acorde grave por época; cambia justo en el golpe.
    notas = [(55, 82.4, 110, 164.8), (49, 73.4, 98, 146.8), (51.9, 77.8, 103.8, 155.6), (46.2, 69.3, 92.5, 110), (41.2, 43.7, 82.4, 87.3), (36.7, 55, 73.4, 77.8)]
    cortes = [0] + GOLPES + [BLANCO + .1]
    for acorde, a, b in zip(notas, cortes, cortes[1:]):
        env = rampa(a - .02, a + .25) * (1 - rampa(b - .12, b + .06)); y = np.zeros((N, 2))
        for f in acorde:
            for c in (0, 1):
                d = 1 + azar.uniform(-.003, .003); fase = 2 * np.pi * f * d * T + azar.random() * 6
                y[:, c] += sum(np.sin(fase * k) / k ** 1.5 for k in range(1, 8))
        poner(y * env[:, None] * .034, 0, 1, 0, .6)
    for i, g in enumerate(GOLPES):
        # El aire se mete para adentro, el vidrio se queja y revienta.
        n = int(.85 * SR); t = np.arange(n) / SR; s = filtro(azar.normal(size=n), "band", (500, 6000)); s = s / abs(s).max() * (t / .85) ** 3.2
        poner(s, g - .85, .5, 0, .2)
        crujido = vidrio(26, .55, 1.25, True)[:int(.58 * SR)][::1]; crujido *= np.linspace(.1, 1, len(crujido))[:, None] ** 2; poner(crujido, g - .58, .3, 0, .3)
        poner(estallido(52 - 3 * i), g - .01, 1.0, 0, .35)
        poner(vidrio(150, .8), g, .62, 0, .45); poner(vidrio(60, 1.6, .7), g + .12, .3, 0, .6)
    # Los sueltos que pasan rozando.
    for t0, lado in ((.75, -.7), (2.75, .8), (4.5, -.8), (6.1, .7), (7.35, -.6), (8.6, .8)):
        n = int(.5 * SR); t = np.arange(n) / SR; s = filtro(azar.normal(size=n), "band", (700, 4500)) * np.exp(-((t - .25) / .07) ** 2); s /= abs(s).max()
        tono = np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, .5], [2600, 1500])) / SR) * np.exp(-((t - .25) / .09) ** 2)
        poner(np.stack([(s + .25 * tono) * np.interp(t, [.15, .35], [.9, .25 if lado > 0 else .9]), (s + .25 * tono) * np.interp(t, [.15, .35], [.25 if lado > 0 else .9, .9])], 1), t0 - .25, .36, 0, .25)
    rugido = leer("carnotaurus/roar1", .92); poner(filtro(rugido, "low", 3600), .62, .34, .15, .6)
    poner(filtro(leer("cavern/rumble1", .8), "low", 900), 5.5, .8, 0, .3); poner(filtro(leer("cavern/rumble2", .7), "low", 900), 6.75, .9, 0, .3)
    alas = leer("titan_meganeura/flap1", 1.25)
    for k in range(6): poner(alas, 6.95 + k * .17, .16 + .05 * k, -.4 + .15 * k, .3)
    # Lluvia y truenos.
    lluvia = np.stack([filtro(azar.normal(size=N), "band", (1800, 9000)) for _ in (0, 1)], 1); lluvia /= abs(lluvia).max()
    mezcla[:] += lluvia * (rampa(8.0, 8.5) * (1 - rampa(BLANCO - .1, BLANCO + .15)))[:, None] * .3
    for i, r in enumerate(RAYOS): poner(trueno(.5 if i < 2 else 1), r + .03, .42 if i < 2 else .6 + .04 * i, azar.uniform(-.6, .6), .4)
    # Sube hasta el blanco y corta; queda un pitido que se va.
    t = T; sube = rampa(8.9, BLANCO) ** 2 * (1 - rampa(BLANCO - .01, BLANCO + .05))
    fase = 2 * np.pi * np.cumsum(180 * 2 ** (np.clip((t - 8.9) / 1.2, 0, 1) * 2.6)) / SR
    poner((np.sin(fase) + .6 * np.sin(fase * 1.504) + .4 * np.sin(fase * 2.01)) * sube, 0, .26, 0, .4)
    poner(estallido(38), BLANCO - .02, 1.0, 0, .5)
    pito = np.sin(2 * np.pi * 3650 * t) * rampa(BLANCO, BLANCO + .15) * (1 - rampa(11.2, 12.9)); mezcla[:] += pito[:, None] * .035


def guardar(x, nombre, calidad="5"):
    p = SALIDA / f"fall/{nombre}.ogg"; p.parent.mkdir(exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", calidad, str(p)], input=x.astype(np.float32).tobytes(), check=True)


if __name__ == "__main__":
    todo()
    y = mezcla + eco(humedo, 1.9) * 1.5; y = filtro(y, "high", 26)
    
    # Un suspiro de silencio justo antes de cada golpe: por contraste, pega el doble.
    for g in GOLPES + [BLANCO]: y *= (1 - .82 * np.exp(-((T - g + .055) / .034) ** 2))[:, None]
    y = np.tanh(y * .72); y *= .9 / abs(y).max()
    # Se parte en HOLD: la cola de uno se funde con el principio del otro.
    c = int(HOLD * SR); f = int(.12 * SR)
    uno = y[:c + f].copy(); uno[-f:] *= np.cos(np.linspace(0, np.pi / 2, f))[:, None]
    dos = y[c:].copy(); dos[:f] *= np.sin(np.linspace(0, np.pi / 2, f))[:, None]; dos[-SR // 2:] *= np.linspace(1, 0, SR // 2)[:, None]
    guardar(uno, "descent"); guardar(dos, "ending")
    # El tramo: viento, lluvia y truenos lejos, cerrado en redondo.
    n = 6 * SR; m = SR; t = np.arange(n + m) / SR; v = np.full(n + m, 23.0)
    b = viento(t, v) * 1.1 + np.stack([filtro(azar.normal(size=n + m), "band", (1800, 9000)) for _ in (0, 1)], 1) * .035
    for t0 in (.9, 2.6, 4.1):
        q = trueno(.5); i = int(t0 * SR); b[i:i + len(q)] += q[:, None] * .3
    k = np.linspace(0, np.pi / 2, m)[:, None]; b[:m] = b[:m] * np.sin(k) + b[n:n + m] * np.cos(k); guardar(np.tanh(b[:n] * 1.1) * .8, "hold")
    if len(sys.argv) > 1:
        subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", sys.argv[1]], input=y.astype(np.float32).tobytes(), check=True)
