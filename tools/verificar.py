"""Revisa que cada objeto y bloque registrado tenga modelo, texturas y nombre."""
import json, re, sys
from pathlib import Path

A, J = Path("src/main/resources/assets/finalera"), Path("src/main/java/io/github/yol17/finalera")
mal = []


def existe(tipo, ref):
    if ref.startswith("finalera:") and not (A / f"{tipo}/{ref[9:]}.{'png' if tipo == 'textures' else 'json'}").exists():
        mal.append(f"falta {tipo}/{ref[9:]}")


for f in A.rglob("models/**/*.json"):
    m = json.loads(f.read_text(encoding="utf8"))
    existe("models", m.get("parent", ""))
    for t in m.get("textures", {}).values(): existe("textures", t)
for f in (A / "blockstates").glob("*.json"):
    for r in re.findall(r'"model": "([^"]+)"', f.read_text()): existe("models", r)
idiomas = {l: json.loads((A / f"lang/{l}.json").read_text(encoding="utf8")) for l in ("en_us", "es_es", "es_ar")}
items = (J / "registry/ModItems.java").read_text()
bloques = re.findall(r'register(?:Simple)?Block\(\s*"(\w+)"', (J / "registry/ModBlocks.java").read_text())
objetos = re.findall(r'(?:registerSimpleItem|registerItem)\(\s*"(\w+?)"', items)
huesos = re.findall(r'[A-Z]+\("(\w+)"\)', (J / "fossil/FossilBone.java").read_text())
especies = re.findall(r'^    [A-Z]+\("(\w+)", 0x', (J / "entity/Species.java").read_text(), re.M)
if len(especies) < 6: sys.exit("ERROR: faltan especies: " + ", ".join(especies))
if not especies or not huesos: sys.exit("ERROR: no encontré las especies o los huesos")
objetos = [o for o in objetos if not o.startswith("_")]
for e in especies:
    objetos += [f"{e}_{t}" for t in huesos + ["dna", "egg", "spawn_egg"]]
    bloques.append(f"{e}_fossil")
for b in bloques: existe("blockstates", f"finalera:{b}")
con_objeto = [c.lower() for c in re.findall(r"registerSimpleBlockItem\(ModBlocks\.(\w+)\)", items)]
for o in objetos + con_objeto: existe("models", f"finalera:item/{o}")
codigo = "".join(p.read_text(encoding="utf8") for p in J.rglob("*.java"))
claves = [f"item.finalera.{o}" for o in objetos if o not in bloques] + [f"block.finalera.{b}" for b in bloques]
claves += re.findall(r'"(message\.finalera\.\w+)"', codigo)
for e in especies:
    claves += [f"entity.finalera.{e}", f"message.finalera.hungry.{e}", f"message.finalera.imprinted.{e}"]
    existe("textures", f"finalera:entity/{e}")
epocas = re.findall(r'^    [A-Z]+\((\d+), "', (J / "world/Era.java").read_text(), re.M)
assert len(epocas) == 10
claves += [f"message.finalera.welcome.{e}" for e in epocas]
D = Path("src/main/resources/data/finalera")
fauna = re.findall(r'ENTITIES\.register\("(\w+)"', (J / "registry/ModEntities.java").read_text())
fauna = [f for f in fauna if f not in ("bolas", "gas_bottle", "dna_dart", "tar_bomb", "stranded", "falling_tree")]  # se dibuja con su objeto
for a in fauna:
    claves.append(f"entity.finalera.{a}"); existe("textures", f"finalera:entity/{a}")
rasgos = re.findall(r'FEATURES\.register\("(\w+)"', (J / "registry/ModFeatures.java").read_text())
for f in (D / "worldgen/configured_feature").glob("*.json"):
    for r in re.findall(r'"type": "finalera:(\w+)"', f.read_text()):
        if r not in rasgos: mal.append(f"{f.name}: no existe el rasgo {r}")
usados = set()
for e in (D / "dimension").glob("*.json"):
    orden = []
    for b in dict.fromkeys(re.findall(r'"biome": "finalera:(\w+)"', e.read_text())):
        usados.add(b); claves.append(f"biome.finalera.{b}")
        pasos = json.loads((D / f"worldgen/biome/{b}.json").read_text())["features"]
        orden.append([f for f in sum(pasos, []) if f.startswith("finalera:")])
        for f in orden[-1]:
            if not (D / f"worldgen/placed_feature/{f[9:]}.json").exists(): mal.append(f"{b}: falta el rasgo {f}")
    # Minecraft no carga el mundo si dos biomas de la misma dimensión ordenan distinto sus rasgos.
    for i in range(len(orden)):
        for k in range(i):
            c = [f for f in orden[i] if f in orden[k]]
            if c != [f for f in orden[k] if f in orden[i]]: mal.append(f"{e.name}: rasgos en distinto orden")
for f in (D / "worldgen/biome").glob("*.json"):
    if f.stem not in usados: mal.append(f"el bioma {f.stem} no se usa")
for b in re.findall(r'"finalera:(\w+)"', "".join(f.read_text() for f in D.rglob("*.json") if "loot_table" in f.parts or "tags/block" in f.as_posix())):
    if b != "charge" and b not in bloques + objetos + [c.lower() for c in con_objeto]: mal.append(f"datos: no existe {b}")
for l, t in idiomas.items():
    mal += [f"{l}: falta {c}" for c in claves if c not in t]
    if set(t) != set(idiomas["en_us"]): mal.append(f"{l}: no tiene las mismas claves que en_us")
# Sonidos: los registrados y los del archivo tienen que ser los mismos
pedidos = set(re.findall(r'sound\("([\w.]+)"\)', (J / "registry/ModSounds.java").read_text()))
if pedidos != set(json.loads((A / "sounds.json").read_text())): mal.append("ModSounds.java y sounds.json no coinciden")
usados = set(re.findall(r'ModSounds\.titan\("([\w.]+)"\)', "".join(f.read_text() for f in J.rglob("*.java"))))
if usados != {p for p in pedidos if p.startswith("titan_")}: mal.append(f"sonidos de titanes sin registrar o sin usar: {usados ^ {p for p in pedidos if p.startswith('titan_')}}")
# Cuaderno: cada página con su título y un texto que entre en la hoja
paginas = [p.lower() for p in re.findall(r"^    ([A-Z_0-9]+)\(Era", (J / "notebook/Page.java").read_text(), re.M)]
hojas = int(re.search(r"SHEETS = (\d+)", (J / "client/screen/NotebookScreen.java").read_text())[1])
from PIL import ImageFont
letra = {t: ImageFont.truetype(str(A / "font/caveat.ttf"), t * 10) for t in (12, 13)}
def renglones(texto, t, ancho=164):
    """Cuántos renglones ocupa con la letra del cuaderno, cortando por palabras como el juego."""
    n, fila = 1, ""
    for q in texto.replace("%%", "%").split():
        if letra[t].getlength((fila + " " + q).strip()) / 10 > ancho - 2: n, fila = n + 1, q
        else: fila = (fila + " " + q).strip()
    return n
for p in paginas + [f"sheet{i}" for i in range(hojas)]:
    for l, t in idiomas.items():
        for c in (f"notebook.finalera.{p}", f"notebook.finalera.{p}.text"):
            if c not in t: mal.append(f"{l}: falta {c}")
        largo = renglones(t.get(f"notebook.finalera.{p}.text", ""), 13)
        if largo > (8 if p[:5] == "sheet" else 6): mal.append(f"{l}: {p} tiene {largo} renglones")
for l, t in idiomas.items():
    for e in re.findall(r'"era\.finalera\.(\d+)\.text"', json.dumps(t)):
        if renglones(t[f"era.finalera.{e}.text"], 12, 74) > 7: mal.append(f"{l}: la época {e} no entra al lado de la foto")
    for c in [c for c in t if c.startswith("notebook.finalera.") and c.endswith(".how")]:
        largo = renglones(t[c], 13) + renglones(t[c[:-4] + ".clue"], 13)
        if largo > 8: mal.append(f"{l}: {c} con su pista tiene {largo} renglones")
    for c in [c for c in t if c.startswith("notebook.finalera.") and c.endswith((".found", ".hint"))]:
        if renglones(t[c], 13) > 8: mal.append(f"{l}: {c} no entra")
    for c in [c for c in t if c.startswith("notebook.finalera.titan.") and c.endswith(".real")]:
        largo = renglones(t[c], 13) + renglones(t[c[:-5] + ".invented"], 13)
        if largo > 15: mal.append(f"{l}: {c} con lo inventado tiene {largo} renglones")
# Las láminas (tools/cuaderno_laminas.py) y cada animal con su dibujo
for d in [f"sheet{i}" for i in range(hojas)] + ["cover", "carboniferous", "triassic", "jurassic", "cretaceous"]: existe("textures", f"finalera:gui/notebook/art/{d}")
for p in re.findall(r"^    ([A-Z_0-9]+)\(Era\.\w+, ModEntities", (J / "notebook/Page.java").read_text(), re.M):
    for d in ("art", "small"): existe("textures", f"finalera:gui/notebook/{d}/{p.lower()}")
claves += re.findall(r'"(screen\.finalera\.\w+)"', codigo) + [f"era.finalera.{e}{s}" for e in epocas for s in ("", ".text")] + [f"period.finalera.{p.lower()}{s}" for p in re.findall(r"^    ([A-Z]+)\(\d", (J / "world/Period.java").read_text(), re.M) for s in ("", ".text")]
salas = re.findall(r'^    [A-Z]+\("(\w+)".*?new int\[\] \{([\d, ]+)\}', (J / "ship/Room.java").read_text(), re.M)
assert len(salas) == 5
claves += [f"room.finalera.{s}" for s, _ in salas] + [f"room.finalera.{s}.{n + 1}" for s, r in salas if s != "titans" for n in range(len(r.split(",")))]
genes = re.findall(r'^    [A-Z]+\("(\w+)"\)', (J / "entity/Trait.java").read_text(), re.M)
assert len(genes) == 5
claves += [f"trait.finalera.{x}{s}" for x in genes for s in ("", ".text")] + [f"craft.finalera.{x.lower()}" for x in re.findall(r"make\(Room\.WORKSHOP, \d, ModItems\.(\w+)", (J / "ship/Craft.java").read_text())]
fuentes = re.findall(r'^    [A-Z]+\("(\w+)", \d+\)', (J / "world/Source.java").read_text(), re.M)
assert len(fuentes) == 7
claves += [f"source.finalera.{f}" for f in fuentes]
for l, t in idiomas.items(): mal += [f"{l}: falta {c}" for c in claves if c not in t]
# GeckoLib: lo que pide el código tiene que existir en los archivos
for f in (A / "animations/entity").glob("*.animation.json"):
    n = f.name.split(".")[0]
    anims = json.loads(f.read_text())["animations"]
    huesos = {b["name"] for b in json.loads((A / f"geo/entity/{n}.geo.json").read_text())["minecraft:geometry"][0]["bones"]}
    if n.startswith("titan_"):      # la clase la escribe quien programa la pelea; acá se cuida que lo dibujado esté entero
        mal += [f"{n}: falta la animación {a}" for a in ("idle", "roar", "death") if a not in anims] + [f"{n}: {a} mueve un hueso que no existe: {h}" for a, x in anims.items() for h in x["bones"] if h not in huesos]
        mal += [f"{n}: falta {x}.png" for x in (n, n + "_glowmask") if not (A / f"textures/entity/{x}.png").exists()]
        clase = J / f"entity/{''.join(q.capitalize() for q in n.split('_'))}.java"
        if clase.exists(): mal += [f"{n}: falta la animación {a}" for a in re.findall(r'\.then\w+\("(\w+)"\)', clase.read_text()) if a not in anims]
        continue
    chico = n in ("vincelestes", "patagoniaemys", "yaminuechelys")      # comparten la clase
    java = (J / f"entity/{'AncientAnimal' if chico else n.capitalize()}.java").read_text()
    if "then" not in java:  # fauna que usa Motion.java: marcha fija más las acciones que nombra
        pide = {"idle", *(("fly",) if "fly" in anims else ("swim", "run") if re.search("extends Water", java) else ("walk", "run")), *re.findall(r'"(attack|warn|eat|hide|curl|lurk|grab|walk)"', java)}
        if "motion().register(this, controllers, true" in java: pide.add("swim")
        if n == "vincelestes": pide.discard("hide")
        if "extends AnimatedDinosaur" in java: pide |= {"lie", "sleep", "sit", "death"}
        mal += [f"{n}: falta la animación {a}" for a in pide if a not in anims]
    mal += [f"{n}: falta la animación {a}" for a in re.findall(r'\.then\w+\("(\w+)"\)', java) if a not in anims]
    mal += [f"{n}: {a} mueve un hueso que no existe: {h}" for a, x in anims.items() for h in x["bones"] if h not in huesos]
print(f"{len(objetos) + len(con_objeto)} objetos y {len(bloques)} bloques revisados")
if mal: sys.exit("\n".join(["ERROR de recursos:"] + ["ERROR " + m for m in sorted(set(mal))]))
