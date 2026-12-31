package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.CrushedReedsBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

/**
 * El campo de batalla de un titán. Está descrito con cuentas y no con bloques: cada chunk hace solo su pedazo y los pedazos coinciden.
 * De todos salen tres caminos; el primero apunta a donde llega la máquina, y sigue en huellas sueltas hasta cerca de ahí.
 */
public abstract class TitanField {
    static final int NONE = Integer.MIN_VALUE;

    final TitanSites.Spot spot;
    public final BlockPos center;
    /** Hacia dónde sale cada camino. El primero apunta a la llegada. */
    public final double[] ways = new double[3];
    /** Hasta dónde llegan los caminos, y desde dónde empiezan, contando desde el centro. */
    public final double trail;
    private final double inner;
    final SingleThreadedRandomSource random;
    final double shift;
    /** Los bloques de lo que se levanta del suelo, por chunk. */
    private final Map<Long, Map<BlockPos, BlockState>> built = new HashMap<>();
    private volatile boolean grown;

    TitanField(TitanSites.Spot spot, double inner, double trail) {
        this.spot = spot;
        this.center = spot.center();
        this.inner = inner;
        this.trail = trail;
        random = new SingleThreadedRandomSource(spot.seed());
        random.nextLong();
        shift = random.nextInt(4000);
        for (int i = 0; i < 3; i++) {
            ways[i] = spot.way() + i * Math.PI * 2.0 / 3.0 + (i == 0 ? 0.0 : (random.nextDouble() - 0.5) * 0.5);
        }
    }

    static TitanField of(TitanSites.Spot spot) {
        return switch (spot.titan()) {
            case ARTHROPLEURA -> new Crater(spot);
            case PHOLIDERPETON -> new MudLagoon(spot);
            case MEGANEURA -> new StormTree(spot);
        };
    }

    public final TitanKind titan() {
        return spot.titan();
    }

    /** Hasta dónde se cambia el terreno, sin contar los caminos. */
    public abstract double end();

    /** Hasta qué profundidad necesita roca maciza, contando desde el centro. */
    abstract int depth();

    /** De dónde sale el humo, o el vapor, que se ve de lejos. */
    public abstract List<BlockPos> smokes();

    /** Antes que nada: excava y tapa las cuevas de abajo. */
    abstract void dig(WorldGenLevel level, int startX, int startZ);

    /** Al final, cuando ya crecieron las plantas: despeja, pone lo que va encima y anota el campo. */
    abstract void finish(WorldGenLevel level, int startX, int startZ);

    // --- las cuentas ---

    /** Todo lo que toca, con sus caminos, entra en este radio. */
    public final int reach() {
        return (int) trail + 6;
    }

    public final double far(double x, double z) {
        return Math.hypot(x - center.getX(), z - center.getZ());
    }

    final double sway(double way, double along) {
        return Math.sin(along / 19.0 + shift + way * 3.0) * 6.0 * Mth.clamp((along - 44.0) / 30.0, 0.0, 1.0);
    }

    /** A cuántos bloques está del medio del camino más cercano. */
    public final double trail(double x, double z) {
        double best = 999.0;
        for (double way : ways) {
            double dx = x - center.getX();
            double dz = z - center.getZ();
            double along = dx * Math.cos(way) + dz * Math.sin(way);
            double side = dz * Math.cos(way) - dx * Math.sin(way);
            if (along > inner && along < trail) {
                best = Math.min(best, Math.abs(side - sway(way, along)));
            }
        }
        return best;
    }

    /** Un lugar de ese camino, a esa distancia del centro. */
    public final BlockPos onTrail(int trail, double along) {
        double side = sway(ways[trail], along);
        return BlockPos.containing(center.getX() + 0.5 + Math.cos(ways[trail]) * along - Math.sin(ways[trail]) * side, center.getY(), center.getZ() + 0.5 + Math.sin(ways[trail]) * along + Math.cos(ways[trail]) * side);
    }

    final boolean touches(int startX, int startZ) {
        return startX + 15 >= center.getX() - reach() && startX <= center.getX() + reach() && startZ + 15 >= center.getZ() - reach() && startZ <= center.getZ() + reach();
    }

    /** Donde no crece ningún árbol ni se abre ninguna laguna. */
    final boolean isCleared(int x, int z) {
        double far = far(x, z);
        return far < end() - 5.0 || far < trail + 4.0 && trail(x, z) < 7.0 || !Double.isNaN(track(x, z)) && Math.abs(track(x, z)) < 5.0;
    }

    /** Si una cueva queda abajo, o su boca cae en un camino. */
    final boolean meets(CaveSite site) {
        List<BlockPos> all = new ArrayList<>(site.nodes);
        all.add(site.mouth);
        all.add(site.heart);
        for (BlockPos pos : all) {
            if (far(pos.getX(), pos.getZ()) < end() + 26.0 || trail(pos.getX(), pos.getZ()) < 22.0) {
                return true;
            }
        }
        return false;
    }

    static double smooth(double from, double to, double value) {
        double t = Mth.clamp((value - from) / (to - from), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    final double roll(int x, int y, int z, int salt) {
        return (Mth.getSeed(x, y * 31 + salt, z) * 0x9E3779B97F4A7C15L + spot.seed() * 31L >>> 40) / (double) (1 << 24);
    }

    // --- las huellas sueltas ---

    /** Cuánto avanzó hacia la llegada ese lugar. */
    private double along(double x, double z) {
        return (x - center.getX()) * Math.cos(ways[0]) + (z - center.getZ()) * Math.sin(ways[0]);
    }

    private double bend(double along) {
        return sway(ways[0], Math.min(along, trail)) + Math.sin((along - trail) / 41.0) * 11.0;
    }

    /** De cuánto está al costado del rastro, con signo; NaN donde no hay huellas. Van por tramos: se pierden y vuelven a aparecer. */
    final double track(double x, double z) {
        double along = along(x, z);
        if (along <= trail || along >= spot.length() - 60.0 || Mth.positiveModulo(along - trail, 30.0) > 19.0) {
            return Double.NaN;
        }
        double side = (z - center.getZ()) * Math.cos(ways[0]) - (x - center.getX()) * Math.sin(ways[0]) - bend(along);
        return Math.abs(side) > 6.0 ? Double.NaN : side;
    }

    /** Un lugar del rastro, para las pruebas y las fotos. */
    public final BlockPos onTrack(double along) {
        double side = bend(along);
        return BlockPos.containing(center.getX() + Math.cos(ways[0]) * along - Math.sin(ways[0]) * side, 80, center.getZ() + Math.sin(ways[0]) * along + Math.cos(ways[0]) * side);
    }

    public final int length() {
        return (int) spot.length();
    }

    /** Si ahí va un bloque hundido. */
    abstract boolean isPrint(double along, double side);

    /** Qué bloque queda ahí, o nulo si no cambia nada. */
    BlockState mark(double along, double side, double roll) {
        return (isPrint(along, side) ? Blocks.MUD : roll < 0.25 ? Blocks.COARSE_DIRT : ModBlocks.PEAT.get()).defaultBlockState();
    }

    /** Las huellas que llevan desde cerca de la llegada hasta el campo. No cambian la forma del suelo: solo lo que se ve arriba. */
    final void tracks(WorldGenLevel level, int startX, int startZ) {
        double middle = along(startX + 8, startZ + 8);
        double aside = (startZ + 8 - center.getZ()) * Math.cos(ways[0]) - (startX + 8 - center.getX()) * Math.sin(ways[0]);
        if (middle < trail - 30.0 || middle > spot.length() || Math.abs(aside) > 50.0) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX - 8; x < startX + 24; x++) {
            for (int z = startZ - 8; z < startZ + 24; z++) {
                double side = track(x, z);
                if (Double.isNaN(side) || Math.abs(side) > 4.8) {
                    continue;
                }
                int feet = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                // Las cañas que pisó no están más.
                while (level.getBlockState(pos.set(x, feet - 1, z)).is(ModBlocks.CALAMITES.get())) {
                    set(level, pos, (feet - 1 < level.getSeaLevel() ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                    feet--;
                }
                for (int y = feet + 3; y >= feet; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.blocksMotion() && state.getFluidState().isEmpty() && !state.is(ModBlocks.CRUSHED_REEDS.get())) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                boolean own = x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16;
                BlockState ground = level.getBlockState(pos.set(x, feet - 1, z));
                // Donde hay un solo bloque de agua, el barro que empujó asoma, con cañas aplastadas encima.
                if (own && feet == level.getSeaLevel() - 1 && Math.abs(side) < 2.6 && ground.blocksMotion() && level.getBlockState(pos.above()).is(Blocks.WATER) && level.isEmptyBlock(pos.above(2))) {
                    set(level, pos.setY(feet), Blocks.MUD.defaultBlockState());
                    if (Math.abs(side) > 1.0 && roll(x, 0, z, 8) < 0.55) {
                        set(level, pos.setY(feet + 1), ModBlocks.CRUSHED_REEDS.get().defaultBlockState().setValue(CrushedReedsBlock.AXIS, Math.abs(Math.cos(ways[0])) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
                    }
                    continue;
                }
                if (own && ground.is(ModTags.PAST_GROUND) && level.getFluidState(pos.above()).isEmpty()) {
                    BlockState mark = mark(along(x, z), side, roll(x, 0, z, 9));
                    if (mark != null) {
                        set(level, pos, mark);
                    }
                }
            }
        }
    }

    // --- los bloques ---

    final void put(BlockPos pos, BlockState state) {
        built.computeIfAbsent(ChunkPos.asLong(pos), key -> new HashMap<>()).put(pos.immutable(), state);
    }

    /** Arma lo que se levanta del suelo. Recién la primera vez que hace falta: al buscar lugar se descartan muchos. */
    void grow() {
    }

    final void ready() {
        if (!grown) {
            synchronized (this) {
                if (!grown) {
                    grow();
                    grown = true;
                }
            }
        }
    }

    final boolean isBuilt(BlockPos pos) {
        return built.getOrDefault(ChunkPos.asLong(pos), Map.of()).containsKey(pos);
    }

    /** Lo que va en ese lugar, o aire. */
    final BlockState at(BlockPos pos) {
        return built.getOrDefault(ChunkPos.asLong(pos), Map.of()).getOrDefault(pos, Blocks.AIR.defaultBlockState());
    }

    final void remove(BlockPos pos) {
        built.getOrDefault(ChunkPos.asLong(pos), new HashMap<>()).remove(pos);
    }

    final void build(WorldGenLevel level, int startX, int startZ) {
        ready();
        built.getOrDefault(ChunkPos.asLong(startX >> 4, startZ >> 4), Map.of()).forEach((at, state) -> set(level, at, state));
    }

    static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    static boolean isIn(BlockPos pos, int startX, int startZ) {
        return pos.getX() >> 4 == startX >> 4 && pos.getZ() >> 4 == startZ >> 4;
    }
}
