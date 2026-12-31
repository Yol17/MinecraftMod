# Objetos

Rama `items-0.50`, sale de `titanes-animaciones` y tiene unida `titanes-0.44` (hasta be0c496). No se une a main sin que Dai lo pida.

- **Los dibujos** están en `tools/objetos.py`, uno por función, en 32 x 32. `python3 tools/objetos.py hoja.png [filtro]` hace una hoja para mirarlos. El motor es `tools/pincel.py` (pide numpy y scipy).
- Se generan al final de `generar_recursos.py` y pisan los viejos de 16. Para un objeto nuevo: una función y una línea en `DIBUJOS`.
- Falta pasar a 32 los huesos, el ADN y los huevos de cada especie. Las armaduras puestas (`puesta`) van al doble de detalle; las botas de barro y la escafandra puestas siguen con el dibujo viejo.

## Para el chat de la clonación
- `dna_dart` pincha a un animal salvaje del mod y da `blood_dart`, que guarda `ANIMAL` (qué animal) y `GENOME` (cuánta sangre: 40 a mano, 15 tirado; están en `DnaDartItem`). Todavía no se usa en ninguna máquina: eso es de la clonación.
- El mismo animal se pincha una vez por día. No sirve con titanes ni con clones.

## Para el chat de la forja
- Ya existe el pico de quitina (`chitin_pickaxe`) y saca antracita. Los de hierro también la siguen sacando: cambiarlo cuando esté la forja (ver `para-la-forja.md`).
- La quitina negra se hace en el taller, nivel 1: la pieza de quitina, 1 placa del titán, 4 antracitas y 2 resinas. Conserva los encantamientos (`Craft.inherit`). Al unir con el depósito: `inherit` mira solo lo que el jugador lleva encima.
- La lista del taller ahora se mueve con la rueda (`StationScreen`).

## Para el chat de los titanes
- Cualquier escudo, no solo el de escamas, le frena la mitad a un titán y queda abajo 5 segundos (`ScaleShieldItem.onBlock`).
- La quitina negra suma 19 de armadura y 4 de dureza. Quema al que pega de cerca, menos a los inmunes al fuego.

## Objetos de campo (0.51.0)
- **Capa de helecho** (`FernCapeItem`): agacharse ya calmaba a los animales; con la capa alcanza con no correr. Lo miran `WildAnimal.scary`, `AncientAnimal`, `Archaeothyris.scares`, `Dinosaur.WarnGoal` y el evento de visibilidad. Un animal nuevo que use `scary` ya la respeta.
- **Carnada** (`BaitItem`, `BaitGoal`): la siguen los de la etiqueta de entidades `takes_bait`. Comen 7 segundos y no vuelven a picar por un minuto. Los acuáticos solo van a la que está en el agua.
- **Silbato** (`BoneWhistleItem`): solo a los clones propios con confianza de obedecer, a 48 bloques.
- **Bomba de brea** (`ThrownTarBomb`, `TarPuddleBlock`): el charco dura unos 45 segundos, y prendido 8. No frena a los titanes ni sale adentro de la máquina.
- **Máscara de musgo** (`MossMaskItem`, `SmokeBreath`): para el humo del carbón. El gas de la veta no asfixia: explota.
