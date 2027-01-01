"""Recursos de la caída del comienzo.
Uso: python3 tools/caida.py            rehace el ruido y las fichas (.json) de los shaders
     python3 tools/caida.py carpeta    además, empaqueta los paisajes sacados por FotosPaisajes: color y cercanía en un solo PNG."""
import json, re, sys
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, zoom
from scipy.spatial import cKDTree

RAIZ = Path(__file__).resolve().parent.parent / "src/main/resources/assets/finalera"
SHADERS = RAIZ / "shaders/core"
SALIDA = RAIZ / "textures/fall"
# Cada época: tres paisajes, el primero es el del vidrio grande. Luz, contraste, saturación y tinte (de cerca y de lejos).
PAISAJES = {
    "presente": (["presente_12", "presente_00", "presente_03"], .95, 1.1, 1.1, (1.05, 1.0, .95), (1.06, 1.0, .96)),
    "cretacico": (["cretacico_23", "cretacico_13", "cretacico_04"], .86, 1.1, 1.15, (1.1, 1.0, .84), (1.16, .98, .74)),
    "jurasico": (["jurasico_02", "jurasico_03", "jurasico_01"], .93, 1.12, 1.1, (.92, 1.06, 1.0), (.84, 1.1, 1.06)),
    "triasico": (["triasico_11", "triasico_10", "triasico_12"], .92, 1.14, 1.15, (1.1, .97, .88), (1.14, .95, .86)),
    "erupcion": (["erupcion_00", "erupcion_03", "erupcion_01"], 1.05, 1.3, 1.1, (1.1, .72, .55), (1.25, .58, .38)),
    "carbonifero": (["carbonifero_04", "carbonifero_12", "carbonifero_04"], .84, 1.2, 1.1, (.96, 1.03, .92), (.9, 1.02, .9)),
}


def ruido():
    n = 512; azar = np.random.default_rng(310)
    def capas(base, octavas, filo=False):
        total = np.zeros((n, n)); peso = 1.0; suma = 0
        for o in range(octavas):
            k = base * 2 ** o
            if k > n // 2: break
            g = azar.normal(size=(k, k)); g = np.tile(g, (3, 3))
            z = zoom(g, n / k, order=3)[n:2 * n, n:2 * n]
            z = z / z.std()
            total += peso * (1 - abs(z) if filo else z); suma += peso; peso *= .52
        # Reparte parejo: así los umbrales de los shaders significan siempre lo mismo.
        lugar = total.ravel().argsort().argsort().reshape(n, n) / (n * n)
        return .5 + (lugar - .5) * (.6 + .4 * abs(lugar * 2 - 1))
    p = azar.random((90, 2)); todos = np.concatenate([p + [i, j] for i in (-1, 0, 1) for j in (-1, 0, 1)])
    yy, xx = np.mgrid[0:n, 0:n] / n
    torcido = np.stack([yy, xx], -1)
    d, i = cKDTree(todos).query(torcido, k=2)
    borde = np.clip((d[..., 1] - d[..., 0]) * 9, 0, 1)
    tono = azar.random(90)[i[..., 0] % 90]
    im = np.stack([capas(4, 6), capas(6, 5, True), borde, .1 + .9 * tono], -1)
    Image.fromarray((np.clip(im, 0, 1) * 255).astype(np.uint8), "RGBA").save(SALIDA / "noise.png")


def paisajes(carpeta):
    for epoca, (nombres, luz, contraste, color, cerca, lejos) in PAISAJES.items():
        for i, nombre in enumerate(nombres):
            hallado = sorted(carpeta.rglob(nombre + ".jpg"))
            if not hallado:
                print("falta", nombre); continue
            w = np.asarray(Image.open(hallado[0].with_name(nombre + "_lejos.png"))).astype(float)
            w = (w[..., 0] * 256 + w[..., 1]) / 65535
            im = np.asarray(Image.open(hallado[0]).convert("RGB").resize((1280, 720), Image.LANCZOS)) / 255.0
            # Uno de cada tantos, sin promediar: en el contorno de las cosas no hay distancias intermedias.
            alto, ancho = w.shape
            w = w[((np.arange(720) + .5) * alto / 720).astype(int)][:, ((np.arange(1280) + .5) * ancho / 1280).astype(int)]
            k = np.clip(w * 14, 0, 1)[..., None]
            im = im * (np.array(cerca) * k + np.array(lejos) * (1 - k))
            gris = im @ [.299, .587, .114]
            im = gris[..., None] + (im - gris[..., None]) * color
            # El cañaveral es casi todo bruma: suelto en un vidrio quedaría como un papel verde.
            im = np.clip(im * luz * (.66 if nombre == "carbonifero_12" else 1), 0, 1.4)
            im = np.clip(.42 + (im - .42) * contraste, 0, 1)
            # Un resplandor suave en lo claro.
            brillo = np.stack([gaussian_filter(np.clip(im[..., c] - .68, 0, 1), 14) for c in range(3)], -1)
            im = 1 - (1 - im) * (1 - np.clip(brillo, 0, 1) * .3)
            a = np.sqrt(np.clip(w * 2, 0, 1))
            Image.fromarray((np.clip(np.concatenate([im, a[..., None]], -1), 0, 1) * 255 + .5).astype(np.uint8), "RGBA").save(SALIDA / f"{epoca}_{i}.png", optimize=True)


def fichas():
    largo = {"float": 1, "vec2": 2, "vec3": 3, "vec4": 4, "mat4": 16}
    for f in sorted(SHADERS.glob("fall_*.fsh")):
        v = f.with_suffix(".vsh") if f.with_suffix(".vsh").exists() else SHADERS / "fall_screen.vsh"
        texto = v.read_text() + f.read_text(); uniformes = {}
        for tipo, nombre in re.findall(r"^uniform (\w+) (\w+);", texto, re.M):
            uniformes[nombre] = tipo
        datos = {"vertex": f"finalera:{v.stem}", "fragment": f"finalera:{f.stem}",
                 "samplers": [{"name": n} for n, t in uniformes.items() if t == "sampler2D"],
                 "uniforms": [{"name": n, "type": "matrix4x4" if t == "mat4" else "float", "count": largo[t],
                               "values": [1.0 if i % 5 == 0 else 0.0 for i in range(16)] if t == "mat4" else [0.0] * largo[t]} for n, t in uniformes.items() if t != "sampler2D"]}
        f.with_suffix(".json").write_text(json.dumps(datos, indent=2) + "\n")


if __name__ == "__main__":
    SALIDA.mkdir(parents=True, exist_ok=True)
    fichas(); ruido()
    if len(sys.argv) > 1:
        paisajes(Path(sys.argv[1]))
