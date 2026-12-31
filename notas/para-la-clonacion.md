# Para el chat de clonación: el laboratorio nuevo

Está en `ship/Lab.java` (forma y lugares) y `tools/salas_nuevas.py` (modelos). La incubación va adentro; la sala de incubación aparte queda solo en las bases que ya la tenían.

- **Muebles listos y apagados:** `lab_computer` y `embryo_tube` (nivel 1), `centrifuge` (nivel 2). Son `LabMachineBlock`, de dos bloques de alto y sin entidad: al tocarlos avisan que están apagados. Para que anden alcanza con cambiar esa clase; los lugares están en `Lab.machine`.
- **Las de siempre siguen andando:** mesa de preparación y extractor (nivel 1), dos incubadoras sobre piso caliente (nivel 2) y mesa de genes (nivel 3).
- `Interior.nursery(level, pos)` dice cuánto ayuda a incubar ese lugar, de 0 a 3. Reemplaza a preguntar por `Room.INCUBATOR`.
- **Cámara de titanes:** nivel 4 del laboratorio, hecha y probada, pero sellada. Se abre subiendo `Lab.OPEN` a 4 y poniendo el iridio en `Room.needs`.
- El depósito de nivel 3 conserva muestras y comida: ver `Depot.preserves()`.
