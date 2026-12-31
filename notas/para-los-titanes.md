# Para el chat de titanes: las tres grietas del lobby

Alrededor del núcleo hay tres grietas, una por titán de la época. Se encienden al vencerlo, pero la rama `estructuras-0.43` no sabe qué titanes cayeron. Al unir las ramas falta una línea, al iniciar el mod:

    CoreRifts.listen(server -> /* nombres de los titanes vencidos */);

- Los nombres son los de `TitanKind`: `arthropleura`, `meganeura`, `pholiderpeton`. El dato ya está en `TitanRifts.has(...)`.
- El orden y los titanes de cada período están en `CoreRifts.TITANS`; para el Triásico se agrega otro renglón.
- Las grietas solo muestran: no frenan ningún viaje. Si hay que pedirlas para viajar (`pide_grietas`), la palanca pasa por `TimeMachineBlockEntity.pull`.
