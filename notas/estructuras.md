# Estructuras: la ruina y la base

Rama `estructuras-0.43`, sale de `cuevas-0.35` (unida hasta a653a93, versión 0.43.0). No se une a main sin que Dai lo pida. Una etapa por vez, con su visto bueno.

**Regla más importante:** en mundos ya empezados no se pierde nada (cofres, muebles, animales, niveles y cargas).

- [x] **Etapa 1, diseño.** Van las tres: cada mundo sortea una con su semilla (`Shell.shapeOf`), y la ruina y la concha del pasado son la misma. Salen de `tools/amonite.py`.
- [x] **Etapa 2, la ruina y la grieta.** Aprobada. `Ruin.java` elige el lugar y arma la ruina; `RiftTear*` es la grieta; `StormCloud` dibuja la tormenta; `tools/ruina.py` genera bloques, piezas y textos.
  - En un mundo de antes la concha chica pasa a grande donde está solo si no pisa nada de nadie (`Shell.fits`); si no, ahí sigue chica.
  - La máquina ya no tiene receta, pero el bloque sigue andando en los mundos que ya la tenían. El ámbar de grieta tampoco se consigue más.
  - Para probar: `/finalera ruina` (con trucos).
- [x] **Etapa 3, el lobby.** Aprobada. `Lobby.java` tiene la forma, `tools/lobby.py` los bloques.
  - Un interior de antes se pasa solo la primera vez que se carga (`Lobby.renew`): lo del jugador queda donde estaba y solo se guarda en barriles lo que choca con la rampa, las columnas o los balcones.
  - Los mandos del puente (dial, palanca y mesa de rumbo) usan la misma máquina; el núcleo se sigue pudiendo usar.
  - Enchufe de celdas (`CellDock*`), a la derecha de la palanca: tres celdas que se vacían solas en la batería; lo que sobra queda de reserva.
  - `TimeMachineBlockEntity.LAYOUT` dice qué forma tiene el interior guardado. Si se cambia la forma del lobby, se suma uno y `Lobby.renew` lo pone al día.
  - Las tres grietas: ver `notas/para-los-titanes.md`. Para verlas: `/finalera grietas 0..3` (con trucos), `-1` vuelve a la normalidad.
- [ ] **Etapa 4, las salas (pedido nuevo, reemplaza al anterior).** De a una y en este orden, con visto bueno entre cada una:
  camarote, almacenamiento propio, taller con fundición y forja, laboratorio con incubación, galería.
  La forja la hace este chat; la clonación, otro. La sala de titanes va debajo del laboratorio, no es una sala aparte.
  - [x] **4A, camarote.** Aprobado. `Cabin.java`: sale del lobby al lado de la ventana y está desde el principio. El cofre guarda lo de cada jugador por separado. La cama original del lobby se muda sola.
    El cofre personal se mejora: 27, 54 y 108 lugares por jugador. Los cajones siempre tienen 108; el nivel dice cuántos se ven.
  - [x] **4B, almacenamiento.** Aprobado.
    - `Depot` es lo guardado (en `Depots`, un archivo del mundo, uno por máquina); `DepotWall`, la pared y las bocas; `DepotMenu` y `DepotPayloads`, la pantalla. Todo pedido se resuelve en el servidor.
    - Lo que crece con materiales usa `Upgrade` y la pantalla `RoomScreen`. `Supply.gather` toma de la mochila y después del depósito (desde el nivel 2).
    - Las bocas van en la pared del pasaje de cada sala. Si 4C o 4D cambian el pasaje, revisar `DepotWall.seek`.
    - Para el chat de clonación: hoy nada se echa a perder. Si las muestras o la comida se empiezan a pudrir, `Depot.preserves()` dice si el depósito las conserva (nivel 3).
  - [ ] **4C, taller; 4D, laboratorio; 4E, galería.** Hechas juntas por pedido de Dai, falta el visto bueno.
    - Taller: `Foundry` (forma), `Smelt` (qué funde cada cámara), `FoundryBlockEntity` y `FoundryMenu`. Para sumar una cámara: combustible y recetas en `Smelt`, y subir `Foundry.WORKING`.
    - Mejorar objetos: `Craft.improve` conserva todo. Si está el objeto `arthropleura_plate` del chat de titanes, la armadura de quitina negra pide una placa por pieza.
    - Óxido: `Rust`. Pasa una sola vez, en la primera caída por la ruina.
    - Laboratorio: ver `notas/para-la-clonacion.md`.
    - Galería: `Gallery`, donde iba la sala de titanes. Los premios de las colecciones los elige Dai; se enganchan en `ShowcaseBlock`, donde avisa que se completó.
    - Bases de antes: `Interior.remodel`. Un mueble que choca se corre al lugar libre más cercano con todo adentro.
- [ ] **Etapa 5, puerta giratoria y cámaras.**

Ojo: la concha nueva mide unas tres veces más que la anterior (8 x 6 x 5).
