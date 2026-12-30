# Titanes: las peleas

Rama `titanes-0.44`, sale de `estructuras-0.43`. No se une a main sin que Dai lo pida. Una etapa por vez, con su visto bueno.

- [ ] **Etapa 1:** lo común y el Arthropleura.
- [ ] **Etapa 2:** el Pholiderpeton.
- [ ] **Etapa 3:** la Meganeura.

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
