# Sonidos

Rama `sonidos-0.53`, sale de `junta-0.52`. No se une a main sin que Dai lo pida.

- [x] **Titanes.** `tools/sonidos/titanes.py` hace 86 archivos; van en `assets/finalera/sounds/titan_*` y se piden con `ModSounds.titan("titan_x.nombre")`. Conectados. Aprobados todos por Dai (31/12/2026).
- [ ] Ambiente de los biomas del Carbonífero.
- [ ] Animales del Carbonífero.
- [ ] Máquina y viaje.
- [ ] Cretácico, ítems y música.

Reglas: cada aviso de un titán tiene un ritmo y una altura que no se repiten dentro de esa pelea. Los bichos no tienen voz.

El Arthropleura no puede tener raspados con notas de menos de 1500 Hz: suenan a garganta (Dai lo marcó). Se usa `silaba`, `chirrin` y `silbido`.
Los avisos se apuran con el tono cuando el ataque avisa menos tiempo, así terminan justo en el golpe.

**En el campo de un titán se callan los canales AMBIENT y NEUTRAL** (`client/ArenaMood`). Un `Mob` cualquiera es NEUTRAL, y por eso los titanes no se oían en su propio campo hasta la 0.53.1. Todo lo que tenga que oírse ahí va por HOSTILE, PLAYERS, BLOCKS o WEATHER.

## Música de las peleas (0.54)

`tools/sonidos/musica.py` hace tres capas por titán, del mismo largo. `client/TitanMusic` las arranca juntas y la fase decide cuáles se oyen. Va por el volumen de Música.
Baja al 42% cuando suena cualquier `titan_*..._warn` o `breathe`. Antes de arrancar carga los archivos en silencio, para que las capas no queden corridas entre sí.

Cada tema tiene que decir contra qué se pelea y dónde (pedido de Dai): el del Pholiderpeton, aprobado, suena a pantano y a algo pesado. El primero del Arthropleura era una marcha épica y no servía; ahora son olas de patas, algo que repta y turba encendida (aprobado). El de la Meganeura se rehízo igual: dos pares de alas a destiempo, el árbol que silba, corridas y caídas.
Los dos primeros quedaron guardados para un tráiler en `tools/sonidos/guardadas`.

Música de los tres titanes aprobada por Dai (31/12/2026), con el tema de la tormenta de la Meganeura (`meganeura_gather` y `meganeura_tempest`). Los sonidos del Arthropleura, el Pholiderpeton y la Meganeura, también.
