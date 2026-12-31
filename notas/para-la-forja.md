# La siderita y la antracita (hecho en `estructuras-0.43`, versión 0.49.0)

El pedido del 27/12/2026 ya está. **Para el chat de cuevas**, al unir las ramas:

1. **La siderita se funde solo en la cámara de antracita del taller.** Se sacaron de `tools/cuevas.py` las recetas `iron_from_siderite_*` e `iron_from_roasted_siderite_*`. Las nuevas están en `ship/Smelt.java`: una siderita da un hierro y la tostada, dos. También sirven las bochas enteras.
2. **La antracita se saca con pico de quitina o de quitina negra.** La etiqueta `mines_anthracite` ahora la escribe `tools/salas_nuevas.py`. El cincel la sigue sacando, como antes.
3. Cambiaron en `CuevasTests`: `laSideritaDaHierro` y `laAntracitaPidePicoDeQuitina`.

El camino queda: pantano (cobre, quitina, turba) → taller nivel 1 → pico de quitina → antracita → taller nivel 2 → hierro y acero. El nivel 2 no pide hierro.
