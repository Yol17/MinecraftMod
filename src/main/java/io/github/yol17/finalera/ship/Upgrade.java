package io.github.yol17.finalera.ship;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Algo de la base que crece dándole materiales. La pantalla es la misma para todos. */
public interface Upgrade {
    Component title();

    int stage();

    int levels();

    /** Lo que trae ese nivel. */
    Component describe(int level);

    /** Lo que pide para el nivel que sigue; vacío si ya está completo. */
    List<Supply> needs();

    int loaded(int kind);

    /** Toma de lo que tiene el jugador lo que haga falta. Con todo puesto, crece. */
    boolean load(Player player);

    default boolean isGrowing() {
        return false;
    }

    /** Falso si todavía no se puede ni empezar. */
    default boolean isOpen() {
        return true;
    }

    default boolean canGrow() {
        return !isGrowing() && isOpen() && stage() < levels();
    }

    /** Algo más que se gana con cualquier nivel, o nulo. */
    default Component perk() {
        return null;
    }
}
