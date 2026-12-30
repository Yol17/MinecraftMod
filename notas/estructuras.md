# Estructuras: la ruina y la base

Rama `estructuras-0.43`, sale de `cuevas-0.35` (unida hasta a653a93, versión 0.43.0). No se une a main sin que Dai lo pida. Una etapa por vez, con su visto bueno.

**Regla más importante:** en mundos ya empezados no se pierde nada (cofres, muebles, animales, niveles y cargas).

- [x] **Etapa 1, diseño.** Van las tres: cada mundo sortea una con su semilla (`Shell.shapeOf`), y la ruina y la concha del pasado son la misma. Salen de `tools/amonite.py`.
- [x] **Etapa 2, la ruina y la grieta.** Aprobada. `Ruin.java` elige el lugar y arma la ruina; `RiftTear*` es la grieta; `StormCloud` dibuja la tormenta; `tools/ruina.py` genera bloques, piezas y textos.
  - En un mundo de antes la concha chica pasa a grande donde está solo si no pisa nada de nadie (`Shell.fits`); si no, ahí sigue chica.
  - La máquina ya no tiene receta, pero el bloque sigue andando en los mundos que ya la tenían. El ámbar de grieta tampoco se consigue más.
  - Para probar: `/finalera ruina` (con trucos).
- [ ] **Etapa 3, el lobby.** Hecha, falta el visto bueno. `Lobby.java` tiene la forma, `tools/lobby.py` los bloques.
  - Un interior de antes se pasa solo la primera vez que se carga (`Lobby.renew`): lo del jugador queda donde estaba y solo se guarda en barriles lo que choca con la rampa, las columnas o los balcones.
  - Los mandos del puente (dial, palanca y mesa de rumbo) usan la misma máquina; el núcleo se sigue pudiendo usar.
  - Las tres grietas: ver `notas/para-los-titanes.md`. Para verlas: `/finalera grietas 0..3` (con trucos), `-1` vuelve a la normalidad.
- [ ] **Etapa 4, las salas (pedido nuevo, reemplaza al anterior).** De a una y en este orden, con visto bueno entre cada una:
  camarote, almacenamiento propio, taller con fundición y forja, laboratorio con incubación, galería.
  La forja la hace este chat; la clonación, otro. La sala de titanes va debajo del laboratorio, no es una sala aparte.
- [ ] **Etapa 5, puerta giratoria y cámaras.**

Ojo: la concha nueva mide unas tres veces más que la anterior (8 x 6 x 5).
