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
| `HOLLOW` («hueco») | Huecos del tronco donde no llega la tempestad | Meganeura |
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
- **No se tocó ningún tiempo de la pelea ni de la configuración.** Donde el juego y la lista no coinciden, la animación se estira o se apura sola para que su golpe caiga en el del juego (`TitanClip.hit`). Si se cambia un aviso en `config/finalera-titanes-v2.toml`, la animación lo sigue.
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

## Las animaciones de los ataques nuevos (0.50, hechas, rama titanes-animaciones-0.50)

Las 23 están, con estos nombres, y ya reemplazan a las provisorias en `clip()`. **No se tocó ningún tiempo de la pelea ni de la configuración.** Los avisos duran lo que diga `span()`: si se acortan con la fase, la animación se apura, y la pose ya está armada en el primer tercio.

**Los ataques se leen solo por el cuerpo y el sonido: no hay carteles ni rayas en el piso.** La silueta de cada aviso no se repite. Los dibujos del cuaderno usan esas mismas poses (`tools/cuaderno_titanes.py`) y se rehacen solos al correr `generar_recursos.py`, después de `generar_criaturas.py`.

- Las grietas del Arthropleura se encienden por partes en `KINDLE`: cuatro texturas (`titan_arthropleura_kindle1` a `4`, de la cola a la cabeza) y `kindled()`.
- El Pholiderpeton tiene tres huesos nuevos, escondidos adentro de la cabeza y el cuello: `r_cheek`, `l_cheek` y `buche`. Salen al inflarse. El paladar ahora es rosado, para que la boca abierta se vea de lejos.
- `coil` y `leap` son del salto; `heave` termina de caer justo cuando sale la ola. En `LASH` la cola está parada hasta tres ticks antes del golpe, y ahí engancha con `tail_sweep`.
- `TitanClip.beat` es una animación que se repite pero empieza cada vuelta con el reloj del juego: la usan `spit` (una por escupida) y `tempest` (un sacudón por tanda de rayos).
- `charge_up` también va en `SHED`, cuando se descarga con el jinete arriba: alas juntas para arriba quiere decir soltarse, y alas abiertas y cola alta (`buck_warn`), agarrarse. El abdomen titila cada vez más rápido.
- En el segundo corcoveo seguido el estado no cambia, así que en el cliente el reloj sigue de largo: por eso `clip()` cuenta desde `GRIP_WARNING + GRIP`. En la vuelta entera, el jinete gira con ella (solo en la pantalla).
- El volantazo siempre dobla a la derecha, y la animación se vuelca para ese lado.
- Para verlas de cerca: `titan_extra_arthropleura`, `titan_extra_pholiderpeton` y `titan_extra_meganeura`. Se filman en cámara lenta, un cuadro por tick.

### Titan_Arthropleura
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `breach` | 1.1 s | 0.1 s | Asoma el tercio de adelante, muerde el aire y se vuelve a meter de cabeza |
| `hiss` | 0.6 s | | Aviso de la sacudida: se arquea, siseando, y le tiembla todo |
| `thrash` | 0.6 s | 0.0 s | Latigazo de punta a punta, para los dos lados |
| `kindle` | 3.2 s | | Se para sobre la mitad de atrás y las grietas se le encienden de abajo hacia arriba |
| `blaze` | 1.5 s, bucle | todo el tiempo | Erguida, abierta, echando fuego por las grietas |
| `snared` | 3.0 s, bucle | | Trabada en el pozo: medio cuerpo abajo, las patas de adelante pataleando en el aire |

### Titan_Pholiderpeton
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `coil` | 0.9 s | | Aviso del salto: se junta como un resorte, el lomo arqueado y los ojos encendidos |
| `leap` | 0.85 s | 0.85 s | En el aire, las patas abiertas; cae de pecho |
| `stranded` | 1.2 s, bucle | | Panza en el barro seco, patina con las cuatro patas sin avanzar |
| `heave` | 1.2 s | 1.2 s | Se para, infla el cuello y cae de panza (sale la ola) |
| `spit_warn` | 0.8 s | | La cabeza para atrás, los cachetes llenos, la boca cerrada: que no se confunda con el mordisco |
| `spit` | 0.35 s | 0.05 s | La cabeza va para adelante y escupe. Se repite hasta tres veces |
| `tail_warn` | 0.8 s | | De espaldas en el barro, la cola se levanta y se dobla |
| `breathe` | 1.8 s | | Saca la cabeza derecha para arriba, la boca bien abierta, y la garganta late tragando aire |
| `swat` | 0.7 s | 0.25 s | Coletazo cortito, como quien devuelve una pelota |
| `whirl` | 1.0 s, bucle | | Nada en círculo cerrado, el cuerpo curvado como una medialuna |

### Titan_Meganeura
| Nombre | Dura | Golpe | Qué se ve |
|---|---|---|---|
| `charge_up` | 1.0 s | | Aviso de la descarga, posada: se eriza, las alas para arriba y juntas, el abdomen titila cada vez más rápido |
| `discharge` | 0.5 s | 0.0 s | Abre todo de golpe |
| `swerve` | 1.2 s | 0.5 s | Se vuelca de costado y dobla casi en el lugar |
| `chase` | 0.4 s, bucle | | Vuela con el abdomen doblado hacia abajo, apuntando los rayos |
| `summon` | 4.2 s | | Arriba de todo, las cuatro alas en cruz, el abdomen para arriba juntando la tormenta |
| `tempest` | 1.0 s, bucle | todo el tiempo | Lo mismo, sacudiéndose con cada rayo |
| `buck_roll` | 1.0 s | | El segundo corcoveo: un giro entero sobre sí misma |

`sniff` y `eat` de la carne quedan; `sniff` ya no se usa.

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
- Subirse: usar el gancho mientras te lleva, o apuntándole desde 32 bloques en la fase 3, cuando está cansada. En el corcoveo hay que tener apretado el gancho.
- Mientras está despierta, caerse saca como mucho 8 de vida (`caida`). Dormida, es una caída cualquiera.
- Deja 4 `meganeura_wing` por jugador. Con 4 alas, 4 de quitina y 4 de resina, en el taller se hace el **planeador** (`glider`): en cualquier mano, se cae planeando; agachado se cierra.
- `/finalera titan meganeura` arma el mismo `StormTree` en el aire (`world/TestTree`).

## Las peleas difíciles (0.50)

Dai probó las tres y eran fáciles. Lo que cambió, además de lo que dice cada etapa de arriba (si se contradicen, vale esto):

- **Sin carteles.** Se sacaron todos los mensajes de la pelea, las rayas del piso y el aviso del juego al subirse a algo. Lo que haya que explicar va en el cuaderno. `Titan.isFighting(jugador)` dice si está en una.
- La configuración pasó a `config/finalera-titanes-v2.toml`, para que los valores viejos guardados no tapen los nuevos.
- 8 de daño: con la quitina común, cinco golpes matan. Un escudo para uno solo y queda abajo cinco segundos.
- `TitanMove` es la lista de los ataques y `TitanSecret` la de los puntos débiles. Cada ataque se anuncia con `begin`, `landed` y `finish`: con eso el cuaderno sabe qué se vio, qué pegó, qué se esquivó y qué mató. **Un ataque nuevo se suma ahí, en `force()` y en `tools/cuaderno_titanes.py`** (texto en dos idiomas y dibujo); `TitanLibroTests` falla si falta algo.
- `TitanScars` guarda en el mundo lo que rompe cada pelea y lo devuelve al terminar, al irse todos, o al volver a cargar. Lo que puso un jugador encima se respeta.
- **Arthropleura:** rodando rompe los troncos (queda el tocón) y solo la traba un pozo de los que deja al salir. Hasta 5 pozos; cada uno sirve una vez. Al que se le pega al costado más de un segundo, le tira una sacudida, en todas las fases. El incendio solo respeta la madera: parado o saltando arriba de un tronco, tocón o raíz.
- **Pholiderpeton:** hecho de nuevo. Las lomas las encuentra solo, mirando lo seco adentro del desborde. El gas sirve únicamente a 3 bloques de la boca mientras respira. El remolino mira `HookItem.isHooked`.
- **Meganeura:** el rayo de una punta carga al que tenga las cuatro piezas de quitina (`ModEffects.CHARGED`). Los rayos que persiguen y la tempestad son de ella, no del cielo: la quitina no los para.
- **Los huecos del árbol** (para «Refinar Carbonífero»): `world/StormTree` ahora hace un nudo hueco al lado de cada plataforma y uno en la base de cada mitad. Se anotan como puntos `hueco`. A los árboles que ya estaban generados se los agrega `TitanWatch` cuando alguien se acerca. Valen tres paredes y techo: cualquier otro lugar así también protege.
- **El gancho:** la soga viaja, se clava y arrastra; la ven todos (`ModAttachments.ROPE`). A la Meganeura se corta si hay un bloque en el medio o si pega un volantazo.
- **La fase 3 de la Meganeura (0.51):** Dai la enganchaba apenas empezaba y volvía a subir cada vez que se caía, así que nunca atacaba. Ahora `owed` cuenta los ataques que debe: mientras deba alguno tiene las venas encendidas y se sacude la soga (`isSteady`). Siempre arranca viniendo a agarrarlo. Después de dos ataques se cansa: venas apagadas, más lenta, derecho unos dos segundos. Al que tira del lomo lo persigue enseguida (`hunt`). `rides` se acuerda de cuántas veces se le subieron: cada vez corcovea antes. El corcoveo sacude la vista del jinete (`shaking`), porque desde arriba la animación no se ve. De las patas al lomo se pasa recién después de un segundo largo.
- **El cuaderno:** lo aprendido va en `ModAttachments.TITAN_LORE`, por jugador, con nombres y números: no se pierde al morir ni al cambiar de versión. El cuaderno ya no se cae al morir. La letra es Caveat (licencia OFL, en `assets/finalera/font`).
- Bots: `TitanBot`, `PholiBot` y `MegaBot` saben los trucos y ganan; `NovatoBot` no sabe ninguno y no pasa de ahí.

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
