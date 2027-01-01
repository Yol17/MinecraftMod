# El cuaderno de campo

- **Pantalla:** `client/screen/NotebookScreen.java`. Todo va en las medidas del libro (400 x 226) y se achica entero si la ventana es más chica.
- **Dibujos:** `tools/cuaderno_libro.py` hace el cuero, las hojas, las solapas, las láminas del capítulo 1 y de las eras, y **un dibujo a lápiz de cada animal sacado de su modelo**. Lo llama `generar_recursos.py`: un animal nuevo en `Page.java` tiene el suyo al regenerar. `verificar.py` avisa si falta.
- **Letra:** Caveat en tres tamaños: `handwriting` (12, notas), `handwriting_page` (13, lectura) y `handwriting_title` (21).
- **Largo de los textos:** `verificar.py` los mide con la letra de verdad. Una página, hasta 6 renglones; una hoja del capítulo 1, hasta 8; pista más solución de un titán, hasta 8.
- **Entrega:** `FieldNotebookItem.give`, llamada desde `Interior.cross`. La primera vez que un jugador entra a la máquina aparece en su inventario, una sola vez por jugador (`ModAttachments.NOTEBOOK_GIVEN`). Si ya tenía uno, no da otro. Con el inventario lleno, queda a sus pies. La receta sigue, por si lo pierde.
- **Dónde se abre:** si hay algo nuevo de un titán, ahí; si hay páginas nuevas, en una de ellas; si no, donde quedó. Recién caído, en "La caída".
- En el CI, `[solo cuaderno]` corre solo sus pruebas. Fotos: escenas `cuaderno` y `titan_libro`.
