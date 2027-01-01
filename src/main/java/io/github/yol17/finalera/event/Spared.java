package io.github.yol17.finalera.event;

import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

/** Los lugares a los que no llega ningún evento: las máquinas, los campos de los titanes y donde se cargan las celdas. */
public final class Spared {
    /** Alrededor de la máquina, en bloques. */
    public static final int SHIP = 30;
    private static final int FIELD = 12;
    private static final int SOURCE = 22;

    private record Circle(double x, double z, double radius) {
    }

    private final List<Circle> circles = new ArrayList<>();

    private Spared() {
    }

    /** Cómo están ahora. Se arma una vez y se pregunta muchas. */
    public static Spared of(ServerLevel level) {
        Spared spared = new Spared();
        for (TitanArenas.Site site : TitanArenas.get(level).all()) {
            BlockPos center = site.arena().center();
            spared.circles.add(new Circle(center.getX() + 0.5, center.getZ() + 0.5, site.arena().radius() + FIELD));
        }
        for (GlobalPos ship : Fleet.get(level.getServer()).places()) {
            if (ship.dimension() == level.dimension()) {
                spared.circles.add(new Circle(ship.pos().getX() + 0.5, ship.pos().getZ() + 0.5, SHIP));
            }
        }
        Era era = Era.of(level.dimension());
        if (era != null) {
            for (BlockPos source : Sources.get(level.getServer()).of(era)) {
                spared.circles.add(new Circle(source.getX() + 0.5, source.getZ() + 0.5, SOURCE));
            }
        }
        return spared;
    }

    public boolean covers(double x, double z) {
        return covers(x, z, 0.0);
    }

    /** "extra" agranda cada lugar. */
    public boolean covers(double x, double z, double extra) {
        for (Circle circle : circles) {
            double reach = circle.radius + extra;
            if ((x - circle.x) * (x - circle.x) + (z - circle.z) * (z - circle.z) < reach * reach) {
                return true;
            }
        }
        return false;
    }

    public boolean covers(BlockPos pos) {
        return covers(pos.getX() + 0.5, pos.getZ() + 0.5);
    }
}
