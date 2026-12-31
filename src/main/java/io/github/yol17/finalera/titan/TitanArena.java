package io.github.yol17.finalera.titan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;

/**
 * El campo de batalla de un titán. El terreno lo hace quien genera el mundo; acá solo se dice dónde quedó. Con anotarlo una vez alcanza: el titán
 * aparece solo, durmiendo en el centro, cuando alguien se acerca.
 *
 * <pre>
 * // Desde un Feature, con el terreno ya puesto (se puede llamar desde el hilo que genera):
 * TitanArena.at(TitanKind.ARTHROPLEURA, centro, 36).with(TitanArena.TREE, base1, base2).with(TitanArena.SHORE, borde).register(context.level());
 * </pre>
 *
 * Si el campo se genera por partes, cada chunk puede anotar sus puntos con el mismo titán y el mismo centro: se juntan.
 *
 * @param center el lugar vacío justo arriba del piso, en el medio (en la laguna, justo arriba del barro). Ahí duerme el titán
 * @param radius hasta dónde se pelea, en bloques a lo largo del piso
 * @param points lugares con nombre; los nombres están acá abajo
 */
public record TitanArena(TitanKind titan, BlockPos center, int radius, Map<String, List<BlockPos>> points) {
    /** Dónde se puede clavar el gancho para subir. */
    public static final String CLIMB = "trepar";
    /** La base de un tronco grande: por lo menos 2 x 2 y 5 de alto, para que el Arthropleura lo note al chocarlo. */
    public static final String TREE = "arbol";
    /** El borde firme del agua o del cráter. En la laguna: hasta dónde llega el barro al empezar. */
    public static final String SHORE = "orilla";
    /** Hasta dónde puede crecer la laguna durante la pelea. */
    public static final String FLOOD = "desborde";
    /** Una punta del árbol donde cae el rayo. */
    public static final String TIP = "punta";
    /** Donde la Meganeura se posa a descansar. */
    public static final String PERCH = "posadero";
    /** Ramas y copas que frenan una caída. */
    public static final String BRANCH = "rama";

    /** Un hueco en el tronco donde se entra parado: ahí no llegan los rayos. */
    public static final String HOLLOW = "hueco";

    public static final Codec<TitanArena> CODEC = RecordCodecBuilder.create(all -> all.group(
            TitanKind.CODEC.fieldOf("titan").forGetter(TitanArena::titan),
            BlockPos.CODEC.fieldOf("center").forGetter(TitanArena::center),
            Codec.INT.fieldOf("radius").forGetter(TitanArena::radius),
            Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf()).fieldOf("points").forGetter(TitanArena::points)).apply(all, TitanArena::new));

    public TitanArena {
        center = center.immutable();
        Map<String, List<BlockPos>> copy = new LinkedHashMap<>();
        points.forEach((name, spots) -> copy.put(name, spots.stream().map(BlockPos::immutable).distinct().toList()));
        points = Map.copyOf(copy);
    }

    public static TitanArena at(TitanKind titan, BlockPos center, int radius) {
        return new TitanArena(titan, center, radius, Map.of());
    }

    /** La misma, con esos lugares sumados a los que ya tenía con ese nombre. */
    public TitanArena with(String name, BlockPos... spots) {
        return with(name, List.of(spots));
    }

    public TitanArena with(String name, List<BlockPos> spots) {
        Map<String, List<BlockPos>> all = new LinkedHashMap<>(points);
        LinkedHashSet<BlockPos> joined = new LinkedHashSet<>(points(name));
        spots.forEach(spot -> joined.add(spot.immutable()));
        all.put(name, List.copyOf(joined));
        return new TitanArena(titan, center, radius, all);
    }

    /** Los lugares con ese nombre, o una lista vacía. */
    public List<BlockPos> points(String name) {
        return points.getOrDefault(name, List.of());
    }

    /** Si queda adentro, midiendo a lo largo del piso. "extra" agranda o achica el borde. */
    public boolean contains(double x, double z, double extra) {
        double dx = x - center.getX() - 0.5;
        double dz = z - center.getZ() - 0.5;
        return dx * dx + dz * dz <= (radius + extra) * (radius + extra);
    }

    public boolean isSame(TitanArena other) {
        return titan == other.titan && center.equals(other.center);
    }

    /** La anota en su mundo. Se puede llamar mientras se genera el terreno: espera al hilo del juego. */
    public void register(WorldGenLevel level) {
        ServerLevel world = level.getLevel();
        if (world.getServer().isSameThread()) {
            TitanArenas.get(world).add(this);
        } else {
            world.getServer().execute(() -> TitanArenas.get(world).add(this));
        }
    }
}
