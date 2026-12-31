# Para el chat de titanes: las tres grietas del lobby

Alrededor del núcleo hay tres grietas, una por titán de la época. Se encienden al vencerlo, pero la rama `estructuras-0.43` no sabe qué titanes cayeron. Al unir las ramas falta una línea, al iniciar el mod:

    CoreRifts.listen(server -> /* nombres de los titanes vencidos */);

- Los nombres son los de `TitanKind`: `arthropleura`, `meganeura`, `pholiderpeton`. El dato ya está en `TitanRifts.has(...)`.
- El orden y los titanes de cada período están en `CoreRifts.TITANS`; para el Triásico se agrega otro renglón.
- Las grietas solo muestran: no frenan ningún viaje. Si hay que pedirlas para viajar (`pide_grietas`), la palanca pasa por `TimeMachineBlockEntity.pull`.

# Para el chat de titanes: la música de la tormenta de la Meganeura

`client/TitanMusic` cambia de tema con el estado de ella, sin mandar nada por la red:

- `Act.SUMMON` (junta la tormenta): se callan las capas y suena `music.meganeura_gather`, que crece durante 4,2 segundos y después se queda arriba, hasta los 9.
- `Act.TEMPEST` (caen los rayos): entra de golpe `music.meganeura_tempest`, en bucle, el tiempo que dure. Tiene un golpe cada 14 ticks, igual que las tandas de rayos de hoy.
- Al salir vuelve la música de la pelea.

Si la tormenta pasa a tener otros estados, se agregan en `TitanMusic.stormOf`. Si cambia el ritmo de los rayos, hay que avisar para rehacer el golpe en `tools/sonidos/musica.py`.
