# Titanes: las peleas

Rama `titanes-0.44`, sale de `estructuras-0.43`. No se une a main sin que Dai lo pida. Una etapa por vez, con su visto bueno.

- [x] **Etapa 1:** lo común y el Arthropleura.
- [ ] **Etapa 2:** el Pholiderpeton. Hecha; falta el visto bueno de Dai y que elija el premio.
- [x] **Etapa 3:** la Meganeura (0.49.0; falta el visto bueno de Dai).

## Para el chat «Refinar Carbonífero»: cómo marcar un campo de batalla

La clase es `titan/TitanArena`. Con el terreno ya puesto, desde el Feature:

```java
TitanArena.at(TitanKind.ARTHROPLEURA, centro, 36)
        .with(TitanArena.TREE, baseDelTronco1, baseDelTronco2)
        .with(TitanArena.SHORE, puntosDelBorde)
        .register(context.level());
```

- Se puede llamar desde el hilo que genera el mundo. Si el campo sale por partes, cada chunk anota lo suyo con **el mismo titán y el mismo centro**, y se junta.
- `centro` es el bloque vacío justo arriba del piso. **No hay que poner al titán:** aparece solo cuando alguien se acerca.
- El titán mide 21 bloques de largo por 9 de ancho con las patas. Conviene un radio de 32 a 40.

| Nombre | Qué es | Quién lo usa |
|---|---|---|
| `TREE` («arbol») | Base de un tronco grande: 2 x 2 o más, y 5 de alto o más | Arthropleura |
| `SHORE` («orilla») | Borde firme del cráter, o hasta dónde llega el barro al empezar | Arthropleura, Pholiderpeton |
| `FLOOD` («desborde») | Hasta dónde puede crecer la laguna | Pholiderpeton |
| `CLIMB` («trepar») | Dónde clavar el gancho para subir | Meganeura |
| `TIP` («punta») | Puntas donde cae el rayo | Meganeura |
| `PERCH` («posadero») | Donde se posa a descansar | Meganeura |
| `BRANCH` («rama») | Ramas y copas que frenan la caída | Meganeura |

**Cráter de turba:** los troncos tienen que ser de bloques de la etiqueta `minecraft:logs`. Entre tronco y tronco, 12 bloques libres o más, para que pueda embestir. El piso, parejo: escalones de 1 bloque.

**Laguna de barro** (en `/finalera titan pholiderpeton` se ve un ejemplo de juguete):
- El barro es el bloque `swamp_mud` (`ModBlocks.SWAMP_MUD`): se nada, no corre y no se puede levantar con un balde. También sirve agua.
- `centro` es el bloque vacío **justo arriba del barro**, en el medio. Radio de la laguna: 12 o más. Hondo: 6 bloques.
- `FLOOD` es un anillo que rodea la laguna, con 8 marcas o más repartidas. El piso del anillo va **un bloque más abajo** que la orilla y vacío: el juego lo llena solo (`flood_mud`) y lo vacía al terminar. Donde haya una planta o un bloque, no lo toca.
- Más allá de `FLOOD` hacen falta 12 bloques de tierra firme y pareja: ahí cae cuando lo saca el gas. El radio de la arena los incluye.
- Las lomitas secas adentro del anillo, de un bloque más que la orilla, sirven de refugio.

## Las animaciones de pelea (hechas, rama titanes-animaciones)

Están todas, con estos nombres, y ya reemplazan a las provisorias. «Golpe» es el momento en que el juego hace el daño. Las que dicen «bucle» se repiten; las demás se quedan en el último cuadro.

- Se hacen en `tools/titanes_ataques.py`. Cada titán elige la suya en `clip()`, según lo que esté haciendo.
- **No se tocó ningún tiempo de la pelea ni de la configuración.** Donde el juego y la lista no coinciden, la animación se estira o se apura sola para que su golpe caiga en el del juego (`TitanClip.hit`). Si se cambia un aviso en `config/finalera-titanes.toml`, la animación lo sigue.
- Van a otra velocidad que la de la tabla: `bite` (golpe a los 0,9 s), `tail_sweep` (1 s), `gust` (1,3 s), `lunge` (0,55 s), `eat` (2 s), `shocked` (0,7 s) y `drag` (una sacudida cada 1,5 s, que es cuando duele).
- Hay tres de más, porque esos avisos no tenían animación: `lunge_warn` (Pholiderpeton, 1,5 s: saca la cabeza del barro y abre la boca), `dive_warn` (Meganeura, 1,6 s: se para en el aire con las patas abiertas) y `buck_warn` (Meganeura, 1,1 s: se sacude antes de corcovear).
- La panza del Arthropleura y el abdomen de la Meganeura tienen una capa de luz aparte (`titan_*_exposed.png`, `TitanGlowLayer`) que late solo cuando hay que pegarles ahí.
- Para verlas de cerca, las escenas `titan_actos_arthropleura`, `titan_actos_pholiderpeton` y `titan_actos_meganeura` del fotógrafo.

### Titan_Arthropleura
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `sleep` | 6.0 s, bucle | | Echado, las patas plegadas, las brasas laten despacio |
| `windup` | 1.5 s | | Baja la cabeza, raspa con las patas de adelante y se encoge como un resorte |
| `charge` | 0.46 s, bucle | todo el tiempo | Corre con la cabeza baja y las mandíbulas abiertas (hoy uso `run` al doble) |
| `crash` | 0.6 s | 0.0 s | La cabeza rebota y el cuerpo se arruga de adelante para atrás |
| `stunned` | 2.0 s, bucle | | Tambalea, antenas caídas |
| `dig` | 1.2 s | | Se entierra de cabeza, el cuerpo entra en ola |
| `emerge` | 1.8 s | 0.1 s | Brota para arriba con el tercio de adelante y cae sobre las patas |
| `curl` | 1.8 s | | Se enrosca hasta cerrar la rueda (radio 59 px, centro de la rueda sobre el origen) |
| `roll` | 1.0 s, bucle | todo el tiempo | Enroscado y quieto: el giro lo pone el juego |
| `uncurl` | 0.6 s | | Se abre de golpe |
| `exposed` | 3.0 s, bucle | | Mareado, el tercio de adelante levantado y la panza encendida a la vista |

La panza tiene que brillar mucho más que el resto en `exposed`: es donde hay que pegarle. En `titanes.py` ensanché un poco sus grietas; si se rehace, que no se pierda.

### Titan_Pholiderpeton
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `bite` | 1.0 s | 0.55 s | Abre la boca, tira la cabeza para atrás y cierra |
| `lunge` | 1.4 s | 0.7 s | Salta del barro a la orilla con la boca abierta |
| `eat` | 2.4 s | | Agarra la carne del piso y la traga |
| `sniff` | 2.0 s | | Huele la carne y la deja: aprendió |
| `grab` | 0.6 s | 0.3 s | Atrapa al jugador con la boca |
| `drag` | 1.2 s, bucle | cada 1.2 s | Se lo lleva al fondo sacudiendo la cabeza |
| `release` | 0.7 s | | Lo suelta de dolor |
| `tail_sweep` | 1.3 s | 0.7 s | Coletazo de lado a lado, en tierra |
| `submerge` | 1.0 s | | Se hunde hasta dejar solo los ojos |
| `gas_burst` | 1.2 s | | Sale despedido del barro por la explosión |
| `beached` | 2.5 s, bucle | | Panza arriba en la orilla, lo que hay que pegarle queda a la vista |

### Titan_Meganeura
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `dive` | 0.8 s, bucle | todo el tiempo | En picada, las alas para atrás y las patas para adelante |
| `gust` | 1.6 s | 0.8 s | Frena en el aire y manda viento con las cuatro alas |
| `land` | 0.8 s | | Se posa en una rama |
| `rest` | 4.0 s, bucle | | Posada, alas bajas, abdomen encendido: ahí se le pega |
| `takeoff` | 0.6 s | | Salta y arranca |
| `shocked` | 1.0 s | 0.0 s | Le cae el rayo: se pone tiesa y las venas de las alas destellan |
| `fall` | 0.6 s, bucle | | Cae dando vueltas |
| `stunned` | 2.0 s, bucle | | En el piso o en una rama, las alas temblando |
| `snatch` | 0.7 s | 0.35 s | Atrapa al jugador con la canasta de patas |
| `carry` | 0.4 s, bucle | | Vuela con algo entre las patas |
| `buck` | 1.2 s, bucle | | Corcovea para sacarse de encima al que tiene enganchado |

## Cosas decididas en la etapa 1

- Las costras valen la primera mitad de la vida y los golpes de la fase 3, la segunda. Con más jugadores, 60% más de vida por cada uno.
- La grieta de titán es de todo el mundo, porque hay un solo titán de cada uno. El ámbar se gasta y queda anotado en `TitanRifts`; no es un objeto que se pueda perder.
- Desde la 0.49 el Triásico pide las tres grietas (`pide_las_tres_grietas`, prendido). Al que ya llegó más lejos no se le pide.
- **Para el chat de la forja:** la quitina negra necesita unos 19 puntos de armadura y 4 de dureza en total para aguantar 9 o 10 golpes. La placa es `arthropleura_plate` y deja cuatro por jugador.
- El fuego del titán es `titan_fire`: no se propaga ni quema bloques.

## Para probar

`/finalera titan arthropleura` arma el campo llano y lleva ahí · `/finalera titan equipo` · `/finalera titan fase 1|2|3` · `/finalera titan borrar` lo saca y devuelve a donde estabas.

## Cosas decididas en la etapa 2

- El frasco de gas ahora también se tira. Contra algo duro suelta el gas ahí; en barro o agua se hunde y revienta a los 1,3 segundos.
- Las costras del Pholiderpeton no protegen: se le caen a medida que pierde vida.
- `flood_mud` se borra solo si no hay un titán peleando, así que cerrar el juego en el medio no deja la laguna crecida para siempre.
- Deja 5 `pholiderpeton_hide` por jugador. Con eso, las botas de quitina y 4 de resina, en el taller se hacen las **botas de barro** (`mud_boots`, elegidas por Dai): se camina arriba de `swamp_mud`, se nada más rápido y siguen contando como quitina. La brea no: ahí se hunde uno igual.

## Cosas decididas en la etapa 3

- `TitanMeganeura`. Da vueltas, hace dos pasadas y después se posa: en todas las fases hay un momento para pegarle.
- El rayo de la pelea es de mentira para el mundo (no prende fuego); el daño lo hace el titán. Con la quitina completa no hace nada, y sin ella mata.
- La alcanza el rayo solo si está a menos de 9 bloques de la punta. Cae en el `posadero` más cercano que tenga abajo.
- Subirse: usar el gancho mientras te lleva, o apuntándole desde 32 bloques en la fase 3. En el corcoveo hay que tener apretado el gancho.
- Mientras está despierta, caerse saca como mucho 8 de vida (`caida`). Dormida, es una caída cualquiera.
- Deja 4 `meganeura_wing` por jugador. Con 4 alas, 4 de quitina y 4 de resina, en el taller se hace el **planeador** (`glider`): en cualquier mano, se cae planeando; agachado se cierra.
- `/finalera titan meganeura` arma el mismo `StormTree` en el aire (`world/TestTree`).

## Los campos de verdad (rama arenas-0.45)

- **Cráter de turba** (Arthropleura, 310): `world/TitanSites` elige el lugar, uno por mundo, cuando alguien llega a la época; `world/Crater` lo hace. Se anota solo con `TitanArena.register`:
  radio 36, 9 puntos `arbol` (el centro de la base; 5 bloques de ancho) y 24 `orilla` en el borde de arriba, a 50 bloques del centro.
- El piso es parejo hasta los 34 bloques, con 12 de turba maciza abajo. De ahí sube 9 u 11 bloques, de a uno, hasta el borde. Tres rampas salen por los surcos.
- El campo está quieto mientras el titán no se ganó: no aparecen animales, se callan los sonidos y el aire se oscurece (`ArenaMoodPayload`, `client/ArenaMood`). Con `isBeaten()` se termina.
- **Laguna de barro** (Pholiderpeton, 310, cañaveral): `world/MudLagoon`. El barro llega a unos 15 bloques del centro y puede crecer hasta unos 24, los dos con el borde ondulado: 24 puntos `orilla` y 24 `desborde`.
  Seis lomas secas adentro del anillo, una por lado de cada camino. Firme y parejo hasta los 39. Radio 38. El barro del borde (dos bloques) usa niveles bajos de `swamp_mud`, para que no quede un escalón.
- **Árbol de los rayos** (Meganeura, 305, meseta quemada): `world/StormTree`. Un árbol hueco abierto en dos: `center` es el piso del medio del tajo, con el cielo abierto arriba y unos 13 bloques de ancho; se entra por el frente y por el fondo.
  Si la Meganeura no entra ahí dormida, el primer `posadero` tiene más lugar. Radio 40. Una mitad mide 84 y la otra 53.
  - `trepar`: bloques macizos, los tocones de cada plataforma (4 por plataforma, 8 plataformas entre 11 y 67 de alto). `punta`: el lugar vacío justo arriba de las 6 puntas, con el cielo abierto; la primera es la más alta.
  - `posadero`: 6 lugares donde pararse, con 5 bloques libres encima. `rama`: el medio de los 8 colchones de `dead_boughs`, entre 7 y 9 de alto; caer ahí hace el 12% del daño.
  - La tormenta es de adorno: la lluvia y el cielo oscuro son solo del cliente (`ArenaMood`), y los rayos (`TitanSites.strike`) no queman ni lastiman. Se frenan solos mientras el titán está despierto, y se terminan cuando se le gana.
- Todos salen de `world/TitanField`. Desde el primer camino siguen huellas sueltas hasta 60 bloques de la llegada, donde el terreno no estaba generado.
- `/finalera campo turba|laguna|arbol` lleva a la entrada, desde cualquier época.
- `[solo campos]` en el mensaje del commit corre solo `CamposTests`. Fotos: `sitio_turba`, `sitio_laguna`, `sitio_arbol`, y los mismos con `_lejos`.
