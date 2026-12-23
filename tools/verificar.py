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
if not especies or not huesos: sys.exit("ERROR: no encontré las especies o los huesos")
objetos = [o for o in objetos if not o.startswith("_")]
for e in especies:
    objetos += [f"{e}_{t}" for t in huesos + ["dna", "egg", "spawn_egg"]]
    bloques.append(f"{e}_fossil")
for b in bloques: existe("blockstates", f"finalera:{b}")
con_objeto = [c.lower() for c in re.findall(r"registerSimpleBlockItem\(ModBlocks\.(\w+)\)", items)]
for o in objetos + con_objeto: existe("models", f"finalera:item/{o}")
codigo = "".join(p.read_text(encoding="utf8") for p in J.rglob("*.java"))
claves = [f"item.finalera.{o}" for o in objetos] + [f"block.finalera.{b}" for b in bloques]
claves += re.findall(r'"(message\.finalera\.\w+)"', codigo)
for e in especies:
    claves += [f"entity.finalera.{e}", f"message.finalera.hungry.{e}", f"message.finalera.imprinted.{e}"]
    existe("textures", f"finalera:entity/{e}")
for l, t in idiomas.items():
    mal += [f"{l}: falta {c}" for c in claves if c not in t]
    if set(t) != set(idiomas["en_us"]): mal.append(f"{l}: no tiene las mismas claves que en_us")
print(f"{len(objetos) + len(con_objeto)} objetos y {len(bloques)} bloques revisados")
if mal: sys.exit("\n".join(["ERROR de recursos:"] + ["ERROR " + m for m in sorted(set(mal))]))
