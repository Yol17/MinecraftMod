package io.github.yol17.finalera.event;

import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.world.Era;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** Los eventos del Carbonífero. El nombre es el del comando y el que queda guardado. */
public enum EventKind {
    STORM("tormenta", List.of(Era.PANTANO), 3, GiantStorm::new, () -> Page.GIANT_STORM),
    /** Casi siempre viene atada a la tormenta: sola, es rara. */
    FLOOD("crecida", List.of(Era.PANTANO), 1, Flood::new, () -> Page.RISING_WATER),
    QUAKE("temblor", List.of(Era.PANTANO, Era.QUEMADO), 2, Quake::new, () -> Page.EARTHQUAKE),
    DRY_STORM("incendio", List.of(Era.QUEMADO), 3, DryStorm::new, () -> Page.DRY_STORM),
    AMPHIBIANS("anfibios", List.of(Era.PANTANO), 3, AmphibianNight::new, () -> Page.AMPHIBIAN_NIGHT),
    LAST_POOL("charco", List.of(Era.QUEMADO), 3, LastPool::new, () -> Page.LAST_POOL);

    public final String id;
    public final List<Era> eras;
    /** Qué tan seguido sale, comparado con los demás. */
    final int weight;
    private final Supplier<WorldEvent> maker;
    private final Supplier<Page> page;

    EventKind(String id, List<Era> eras, int weight, Supplier<WorldEvent> maker, Supplier<Page> page) {
        this.id = id;
        this.eras = eras;
        this.weight = weight;
        this.maker = maker;
        this.page = page;
    }

    WorldEvent create() {
        return maker.get();
    }

    public Page page() {
        return page.get();
    }

    /** Nulo si no existe. */
    public static EventKind find(String id) {
        return Arrays.stream(values()).filter(kind -> kind.id.equals(id)).findFirst().orElse(null);
    }
}
