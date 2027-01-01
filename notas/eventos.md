# Eventos del mundo (Carbonífero)

Rama `eventos-0.57`, sale de `cuaderno-0.55`. No se une a main sin que Dai lo pida. El código está en el paquete `event`.

## Cómo funciona
- `EventDirector` decide: uno solo a la vez en todo el juego, cada 2 o 3 días (dormir cuenta), sin repetir el último. Espera 5 minutos desde que se llega a una época. No empieza si alguien pelea con un titán ni cerca de la máquina o de un campo.
- Cada evento es un `WorldEvent` con su propia cuenta de ticks. Se guarda y sigue. Lo que cambia del terreno queda en un `Patch`; si se corta, el director lo devuelve a medida que se carga ese lugar.
- `Spared` dice dónde no llega nada: la máquina (30 bloques), los campos de los titanes y los lugares de carga.
- `EventGround.isBuilt`: lo que puso un jugador. Ahora `gas/PlayerBuilt` anota **todos** los bloques puestos en 310 y 305, no solo las rocas. Lo construido antes de la 0.57 no está anotado: se lo reconoce por el material (tablones, puertas, vidrio, antorchas, camas, cofres). Una pared vieja de piedra o de troncos, no.
- Los animales que trae un evento llevan su número (`Guests`) y se van solos al terminar. `HerdGoal` es la conducta de ir todos juntos; vale para los de tierra salvajes.
- Lo que se ve, el viento y el temblor son del cliente: `client/EventSky`. La sacudida se apaga en las opciones del mod (`quake_shake`).

## Los seis
| Comando | Dónde | Qué mirar |
|---|---|---|
| `/finalera evento tormenta` | 310 | 30 s de silencio, 3 min de tormenta. Diez árboles quemados como mucho. |
| `/finalera evento crecida` | 310 | Sube 1,5 min, se queda 3,5 y baja. 17 de cada 20 veces viene después de la tormenta. |
| `/finalera evento temblor` | 310 y 305 | En la cordillera sale tres veces más. La grieta dura 4 min. |
| `/finalera evento incendio` | 305 | Un incendio de `Wildfires` con viento: límite 220, radio 30. |
| `/finalera evento anfibios` | 310 | Solo al atardecer y si llovió. Con el comando, a cualquier hora. |
| `/finalera evento charco` | 305 | Sequía, 16 animales, y un Ophiacodon enorme. |

`/finalera evento cortar` lo corta y devuelve el terreno.

## Para otros chats
- **Terreno:** los árboles que se caen con la tormenta quedaron afuera. Cuando estén, se llaman desde `Sky.scorch` o `GiantStorm.step`.
- **Clonación:** las huevas son el objeto `amphibian_eggs`. Todavía no hacen nada.
- **Sonidos:** no hay sonidos propios. Se usan `cavern.rumble`, ranas, viento de la brisa y los de Minecraft, por el canal WEATHER.
- **Cuaderno:** las páginas son de la clase `EVENT` y van en el estante "Lugares", porque una cuarta solapa no entra en el renglón.

En el CI, `[solo eventos]` corre los eventos, el fuego y el cuaderno. `[sin fotos]` saltea las fotos. Escenas: `evento_` más el nombre.
