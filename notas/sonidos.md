# Sonidos

Rama `sonidos-0.53`, sale de `junta-0.52`. No se une a main sin que Dai lo pida.

- [ ] **Titanes.** `tools/sonidos/titanes.py` hace 86 archivos; van en `assets/finalera/sounds/titan_*` y se piden con `ModSounds.titan("titan_x.nombre")`. Conectados. Dai aprobó 29 de 34 ataques; los otros cinco están rehechos y esperan su visto bueno.
- [ ] Ambiente de los biomas del Carbonífero.
- [ ] Animales del Carbonífero.
- [ ] Máquina y viaje.
- [ ] Cretácico, ítems y música.

Reglas: cada aviso de un titán tiene un ritmo y una altura que no se repiten dentro de esa pelea. Los bichos no tienen voz.

El Arthropleura no puede tener raspados con notas de menos de 1500 Hz: suenan a garganta (Dai lo marcó). Se usa `silaba`, `chirrin` y `silbido`.
Los avisos se apuran con el tono cuando el ataque avisa menos tiempo, así terminan justo en el golpe.
