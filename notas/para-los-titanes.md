# Las tres grietas del lobby

`CoreRifts` lee `TitanRifts` directo: se encienden solas al atrapar cada una (desde la 0.56.0). Para los titanes de otro período se agrega un renglón en `CoreRifts.TITANS`; mientras un período no tenga, se siguen viendo las del anterior. `/finalera grietas` dice cuántas hay.

# Para el chat de titanes: la música de la tormenta de la Meganeura

`client/TitanMusic` cambia de tema con el estado de ella, sin mandar nada por la red:

- `Act.SUMMON` (junta la tormenta): se callan las capas y suena `music.meganeura_gather`, que crece durante 4,2 segundos y después se queda arriba, hasta los 9.
- `Act.TEMPEST` (caen los rayos): entra de golpe `music.meganeura_tempest`, en bucle, el tiempo que dure. Tiene un golpe cada 14 ticks, igual que las tandas de rayos de hoy.
- Al salir vuelve la música de la pelea.

Si la tormenta pasa a tener otros estados, se agregan en `TitanMusic.stormOf`. Si cambia el ritmo de los rayos, hay que avisar para rehacer el golpe en `tools/sonidos/musica.py`.
