# Menú creativo

Rama `menu-0.59`: une el terreno de `relieve-0.48` (bbcd3c2), `estructuras-0.56` y `cuaderno-0.55`. No se une a main sin que Dai lo pida.

## Si agregás un objeto o bloque
- Sumá su nombre a la lista de su sección en `registry/CreativeSection.java`, en el lugar donde querés que se vea. Nada más.
- Si te olvidás no se pierde: lo que se reconoce (huevos, huesos, armaduras, herramientas, maderas, plantas) se acomoda solo, y el resto aparece en «Sin ordenar».
- «Novedades» tampoco se anota: cada jugador tiene en `config/finalera-menu.txt` lo que ya conoce, y lo que no está ahí es nuevo (`client/MenuMemory.java`). `menu_base.txt` es lo que había en la 0.49: no hay que tocarlo.

## Cómo está hecho
- `client/CreativeMenu.java`: botones, cartel, rueda y Shift. `mixin/CreativeScreenMixin.java` lo llama cada vez que el juego llena la pestaña.
- El dibujo sale de `tools/menu_creativo.py`, al doble de detalle.
- Pruebas: `[solo menu]`. Fotos: escena `menu`.
