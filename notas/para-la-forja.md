# Para el chat de la forja

Pedido de Dai del 27/12/2026. **No cambiarlo hasta que existan el pico de quitina y la forja.**

1. **La siderita no tiene que fundirse en cualquier horno, sino con antracita.**
   Hoy se funde en el horno común y en el alto horno, para que el hierro no quede imposible.
   Cuando esté la forja: sacar `iron_from_siderite_smelting` e `iron_from_siderite_blasting` (se escriben en `tools/cuevas.py`, en «Recetas»)
   y agregar la receta de la forja con antracita de combustible.
   Lo mismo vale para la siderita tostada (`iron_from_roasted_siderite_*`), que da **2 lingotes** en vez de 1: que en la forja siga rindiendo el doble.
2. **La antracita se saca con pico de quitina.**
   Hoy sale con pico de hierro o mejor. Se cambia en un solo lugar: la etiqueta `mines_anthracite` (en `tools/cuevas.py`, en «Etiquetas»).

Las dos van juntas: si la antracita pide un pico que todavía no se puede hacer, no hay hierro.
Pruebas que hay que actualizar, en `CuevasTests`: `laSideritaDaHierro` y `laAntracitaPidePicoDeHierro`.
