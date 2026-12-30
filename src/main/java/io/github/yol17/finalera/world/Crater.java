package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.ScorchedGroundBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

/**
 * El cráter de turba, donde vive el Arthropleura: una hondonada ancha y pareja, con troncos quemados enormes para que choque, y tres surcos
 * que salen por los costados y guían desde lejos. Está descrito con cuentas: cada chunk hace solo su pedazo.
 */
public final class Crater {
    /** Hasta dónde se pelea. */
    public static final int RADIUS = 36;
    /** Hasta dónde el piso es parejo. */
    static final double FLAT = 34.5;
    /** El borde de arriba. */
    static final double RIM = 50.0;
    /** Donde empalma con el terreno. */
    private static final double END = 68.0;
    /** Cuánto baja del borde al piso, y cuánto sobresale el borde del terreno. */
    static final int DEEP = 9;
    static final int RAISED = 2;
    /** Hasta dónde llegan los surcos, desde el centro. */
    private static final double TRAIL = 130.0;
    private static final int NONE = Integer.MIN_VALUE;

    /** Un tronco gigante: su base, cuánto mide y para dónde se inclina. */
    public record Trunk(BlockPos base, int height, double leanX, double leanZ, double crack) {
    }

    /** Un palo seco de los de afuera, o un tronco volteado al lado del surco. */
    private record Snag(int x, int z, int size, boolean fallen, boolean alongX) {
    }

    final TitanSites.Spot spot;
    public final BlockPos center;
    /** Hacia dónde sale cada surco. El primero apunta a la llegada. */
    public final double[] ways = new double[3];
    public final List<Trunk> trunks = new ArrayList<>();
    private final List<Snag> snags = new ArrayList<>();
    private final double shift;
    private final double spin;
    /** Los bloques de los troncos, por chunk. */
    private final Map<Long, Map<BlockPos, BlockState>> wood = new HashMap<>();

    Crater(TitanSites.Spot spot) {
        this.spot = spot;
        this.center = spot.center();
        SingleThreadedRandomSource random = new SingleThreadedRandomSource(spot.seed());
        random.nextLong();
        shift = random.nextInt(4000);
        for (int i = 0; i < 3; i++) {
            ways[i] = spot.way() + i * Math.PI * 2.0 / 3.0 + (i == 0 ? 0.0 : (random.nextDouble() - 0.5) * 0.5);
        }
        // Los troncos quedan corridos de las entradas: por ahí se entra derecho.
        spin = spot.way() + Math.toRadians(30.0);
        for (int i = 0; i < 9; i++) {
            boolean inner = i < 3;
            double angle = spin + Math.toRadians(inner ? 30.0 + i * 120.0 : (i - 3) * 60.0) + (random.nextDouble() - 0.5) * 0.06;
            double far = inner ? 15.0 : 31.0;
            BlockPos base = center.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far));
            int height = inner ? 17 + random.nextInt(6) : 29 + random.nextInt(11);
            // Se inclinan para afuera: el medio queda despejado.
            double lean = 0.03 + random.nextDouble() * 0.05;
            trunks.add(new Trunk(base, height, Math.cos(angle) * lean, Math.sin(angle) * lean, random.nextDouble() * Math.PI * 2.0));
        }
        trunks.forEach(this::grow);
        for (int i = 0; i < 26; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double far = 50.0 + random.nextDouble() * 14.0;
            int x = Mth.floor(center.getX() + Math.cos(angle) * far);
            int z = Mth.floor(center.getZ() + Math.sin(angle) * far);
            if (trail(x, z) > 7.0) {
                snags.add(new Snag(x, z, 5 + random.nextInt(11), false, random.nextBoolean()));
            }
        }
        for (double way : ways) {
            for (double along = 52.0; along < TRAIL - 6.0; along += 6.0 + random.nextInt(7)) {
                double side = (random.nextBoolean() ? 1.0 : -1.0) * (6.0 + random.nextDouble() * 2.5) + sway(way, along);
                snags.add(new Snag(Mth.floor(center.getX() + Math.cos(way) * along - Math.sin(way) * side), Mth.floor(center.getZ() + Math.sin(way) * along + Math.cos(way) * side),
                        random.nextInt(3) == 0 ? 2 + random.nextInt(3) : 4 + random.nextInt(4), random.nextInt(3) != 0, Math.abs(Math.sin(way)) > 0.7));
            }
        }
    }

    // --- las cuentas ---

    public double far(double x, double z) {
        return Math.hypot(x - center.getX(), z - center.getZ());
    }

    private double sway(double way, double along) {
        return Math.sin(along / 19.0 + shift + way * 3.0) * 6.0 * Mth.clamp((along - 44.0) / 30.0, 0.0, 1.0);
    }

    /** A cuántos bloques está del medio del surco más cercano. */
    public double trail(double x, double z) {
        double best = 999.0;
        for (double way : ways) {
            double dx = x - center.getX();
            double dz = z - center.getZ();
            double along = dx * Math.cos(way) + dz * Math.sin(way);
            double side = dz * Math.cos(way) - dx * Math.sin(way);
            if (along > 28.0 && along < TRAIL) {
                best = Math.min(best, Math.abs(side - sway(way, along)));
            }
        }
        return best;
    }

    /** Un lugar de ese surco, a esa distancia del centro. */
    public BlockPos onTrail(int trail, double along) {
        double side = sway(ways[trail], along);
        return BlockPos.containing(center.getX() + 0.5 + Math.cos(ways[trail]) * along - Math.sin(ways[trail]) * side, center.getY(), center.getZ() + 0.5 + Math.sin(ways[trail]) * along + Math.cos(ways[trail]) * side);
    }

    boolean touches(int startX, int startZ) {
        return startX + 15 >= center.getX() - TitanSites.REACH && startX <= center.getX() + TitanSites.REACH && startZ + 15 >= center.getZ() - TitanSites.REACH && startZ <= center.getZ() + TitanSites.REACH;
    }

    boolean isCleared(int x, int z) {
        double far = far(x, z);
        return far < 63.0 || far < TRAIL + 4.0 && trail(x, z) < 7.0;
    }

    /** Si una cueva queda abajo, o su boca cae en un surco. */
    boolean meets(CaveSite site) {
        List<BlockPos> all = new ArrayList<>(site.nodes);
        all.add(site.mouth);
        all.add(site.heart);
        for (BlockPos pos : all) {
            if (far(pos.getX(), pos.getZ()) < END + 26.0 || trail(pos.getX(), pos.getZ()) < 22.0) {
                return true;
            }
        }
        return false;
    }

    private static double smooth(double from, double to, double value) {
        double t = Mth.clamp((value - from) / (to - from), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /** El primer lugar libre de esa columna, sabiendo a qué altura estaba. O NONE, si no la toca. */
    int feet(int x, int z, int natural) {
        double far = far(x, z);
        double trail = trail(x, z);
        if (far >= END) {
            if (trail >= 5.0 || natural < 54) {
                return NONE;
            }
            if (natural < 63) {
                return trail < 3.2 ? 63 : NONE;
            }
            if (trail < 2.8) {
                return Math.max(63, natural - 1);
            }
            return trail > 3.4 && Dunes.noise(x / 3.0 + shift, z / 3.0) > -0.15 ? natural + 1 : natural;
        }
        if (far <= FLAT) {
            return center.getY();
        }
        double angle = Math.atan2(z - center.getZ(), x - center.getX());
        double wave = Math.sin(angle * 3.0 + shift) * 0.9 + Math.sin(angle * 7.0 - shift) * 0.6;
        double wall = smooth(3.5, 15.0, trail);
        double rim = center.getY() + Mth.lerp(wall, 5.0, DEEP + wave);
        double height;
        if (far < RIM) {
            // Empieza y termina suave, y nunca sube más de un bloque por paso.
            // Desparejo, como tierra que se fue desmoronando y no como gradas.
            double edge = Math.min(far - FLAT, RIM - far);
            double crumble = Dunes.noise(x / 8.0 + shift, z / 8.0 + 60.0) * 3.4 * Mth.clamp(edge / 5.0, 0.0, 1.0) * wall;
            height = Mth.lerp(Mth.clamp((far + crumble - FLAT) / (RIM - FLAT), 0.0, 1.0), center.getY(), rim);
        } else {
            height = Mth.lerp(smooth(RIM + 1.0, END, far), rim, natural - (trail < 2.8 ? 1 : 0));
        }
        int feet = (int) Math.round(height);
        // El borde nunca queda por abajo del agua de los pantanos.
        return far > 40.0 && feet < 63 ? natural < 63 && far > 56.0 && trail > 3.2 ? natural : 63 : feet;
    }

    private double roll(int x, int y, int z, int salt) {
        return (Mth.getSeed(x, y * 31 + salt, z) * 0x9E3779B97F4A7C15L + spot.seed() * 31L >>> 40) / (double) (1 << 24);
    }

    /** El suelo: turba, y encima el dibujo de las huellas, que da vueltas alrededor del medio. */
    private BlockState skin(int x, int z) {
        double far = far(x, z);
        double noise = Dunes.noise(x / 5.0 + shift, z / 5.0);
        double roll = roll(x, 0, z, 1);
        double lane = far > 27.0 ? trail(x, z) : 99.0;
        if (far < 38.0) {
            double angle = Math.floorMod((long) ((Math.atan2(z - center.getZ(), x - center.getX()) - spin - Math.toRadians(50.0)) * 1000.0), 6283L) / 1000.0;
            double wobble = Math.sin(angle * 4.0 + shift) * 0.7;
            lane = Math.min(lane, Math.abs(far - 23.0 - wobble));
            lane = Math.min(lane, Math.abs(far - 8.5 - angle / 6.283 * 14.5 - wobble));
        }
        if (lane < 1.9) {
            // El barro alisado por la panza.
            return (roll < 0.93 ? Blocks.MUD : ModBlocks.PEAT.get()).defaultBlockState();
        }
        if (lane > 2.4 && lane < 3.7 && Math.floorMod(x + z, 3) == 0) {
            // A cada lado, una hilera de pisadas.
            return Blocks.MUD.defaultBlockState();
        }
        if (far > FLAT + 1.0 && far < RIM + 4.0 && noise > 0.1) {
            return ModBlocks.SCORCHED_GROUND.get().defaultBlockState().setValue(ScorchedGroundBlock.VENT, roll < 0.03);
        }
        if (far > RIM + 4.0) {
            return (noise > 0.3 ? Blocks.MOSS_BLOCK : noise < -0.45 ? Blocks.MUD : roll < 0.3 ? Blocks.COARSE_DIRT : ModBlocks.PEAT.get()).defaultBlockState();
        }
        return (noise < -0.72 ? Blocks.COARSE_DIRT : ModBlocks.PEAT.get()).defaultBlockState();
    }

    // --- los troncos ---

    private void put(BlockPos pos, BlockState state) {
        wood.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(pos), key -> new HashMap<>()).put(pos.immutable(), state);
    }

    private void grow(Trunk trunk) {
        BlockState bark = ModBlocks.CHARRED_LOG.get().defaultBlockState();
        BlockState alive = ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState();
        BlockState ember = ModBlocks.COAL_EMBERS.get().defaultBlockState();
        for (int y = -1; y < trunk.height; y++) {
            double radius = 2.75 - 0.7 * y / trunk.height + Math.max(0, 3 - y) * 0.2;
            double cx = trunk.leanX * y;
            double cz = trunk.leanZ * y;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int x = trunk.base.getX() + (int) Math.round(cx) + dx;
                    int z = trunk.base.getZ() + (int) Math.round(cz) + dz;
                    double far = Math.hypot(dx, dz);
                    double angle = Math.atan2(dz, dx);
                    if (far >= radius) {
                        continue;
                    }
                    // La punta: astillas de distinto largo, y hueca por adentro.
                    double left = trunk.height - y;
                    if (left < 7.0 && far < 1.1 && left > 0.0) {
                        if (left >= 6.0) {
                            put(new BlockPos(x, center.getY() + y, z), ember);
                        }
                        continue;
                    }
                    if (left < 1.0 + 5.0 * (0.5 + 0.5 * Math.sin(angle * 2.0 + trunk.crack) * Math.cos(angle * 3.0 - trunk.crack * 2.0)) + roll(x, 0, z, 5)) {
                        continue;
                    }
                    double turn = Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - trunk.crack - Math.sin(y / 2.5) * 0.35)));
                    boolean outer = far > radius - 1.2;
                    // La grieta por la que se ve el fuego de adentro.
                    if (outer && y >= 5 && y < trunk.height * 0.6 && turn < 17.0) {
                        put(new BlockPos(x, center.getY() + y, z), ember);
                    } else {
                        put(new BlockPos(x, center.getY() + y, z), Dunes.noise(angle * 2.0 + trunk.crack * 9.0, y / 4.0) > 0.45 && turn > 60.0 ? alive : bark);
                    }
                }
            }
        }
        // Raíces: un escalón bajo, que no hace tropezar.
        for (int i = 0; i < 5; i++) {
            double angle = trunk.crack + 0.5 + i * Math.PI * 0.4;
            put(BlockPos.containing(trunk.base.getX() + 0.5 + Math.cos(angle) * 3.4, center.getY(), trunk.base.getZ() + 0.5 + Math.sin(angle) * 3.4), bark);
        }
        // Lo que queda de las ramas.
        for (int i = 0; i < 4; i++) {
            int y = (int) (trunk.height * (0.5 + i * 0.1));
            Direction side = Direction.from2DDataValue((int) (trunk.crack * 10.0) + i * 3);
            BlockPos from = new BlockPos(trunk.base.getX() + (int) Math.round(trunk.leanX * y), center.getY() + y, trunk.base.getZ() + (int) Math.round(trunk.leanZ * y));
            for (int out = 2; out < 4 + (i * 7 + trunk.height) % 4; out++) {
                put(from.relative(side, out).above(out > 4 ? 1 : 0), bark.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
    }

    /** De dónde sale el humo que se ve de lejos. */
    public List<BlockPos> smokes() {
        return List.of(3, 5, 7).stream().map(i -> trunks.get(i)).map(trunk -> trunk.base.offset((int) Math.round(trunk.leanX * trunk.height), trunk.height - 2, (int) Math.round(trunk.leanZ * trunk.height))).toList();
    }

    // --- lo que hace cada chunk ---

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    /** Antes que nada: excava, apisona el piso y tapa las cuevas de abajo. */
    void dig(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int natural = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                int feet = feet(x, z, natural);
                if (feet == NONE) {
                    continue;
                }
                double far = far(x, z);
                boolean same = feet == natural && far > RIM && trail(x, z) > 3.2;
                for (int y = Math.max(feet, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)) + 1; y >= feet; y--) {
                    if (!level.isEmptyBlock(pos.set(x, y, z)) && !(same && !level.getFluidState(pos).isEmpty())) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                if (same) {
                    // Un charco a esta altura se volcaría en el surco.
                    if (natural > 63 && !level.getFluidState(pos.set(x, feet - 1, z)).isEmpty()) {
                        fill(level, x, z, feet, natural - 5);
                    }
                    continue;
                }
                fill(level, x, z, feet, Math.min(natural, feet) - 4);
                for (int y = feet - 1; far < RIM + 4.0 && y > feet - 12; y--) {
                    if (!level.getBlockState(pos.set(x, y, z)).isSolid() || !level.getFluidState(pos).isEmpty()) {
                        set(level, pos, ModBlocks.PEAT.get().defaultBlockState());
                    }
                }
            }
        }
    }

    private void fill(WorldGenLevel level, int x, int z, int feet, int bottom) {
        set(level, new BlockPos(x, feet - 1, z), skin(x, z));
        for (int y = feet - 2; y >= bottom; y--) {
            set(level, new BlockPos(x, y, z), ModBlocks.PEAT.get().defaultBlockState());
        }
    }

    /** Al final, cuando ya crecieron las plantas: despeja, planta los troncos y anota el campo. */
    void finish(WorldGenLevel level, int startX, int startZ) {
        clear(level, startX, startZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockPos> shore = new ArrayList<>();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int feet = feet(x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
                boolean lane = trail(x, z) < 3.4;
                double far = far(x, z);
                if (feet == NONE || far > RIM && !lane) {
                    continue;
                }
                for (int y = feet + (far > RIM ? 5 : 48); y >= feet; y--) {
                    if (!level.isEmptyBlock(pos.set(x, y, z))) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                set(level, pos.set(x, feet - 1, z), skin(x, z));
                for (int y = feet - 2; far < RIM && y > feet - 9; y--) {
                    if (!level.getBlockState(pos.set(x, y, z)).blocksMotion()) {
                        set(level, pos, ModBlocks.PEAT.get().defaultBlockState());
                    }
                }
            }
        }
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12.0;
            int x = Mth.floor(center.getX() + 0.5 + Math.cos(angle) * RIM);
            int z = Mth.floor(center.getZ() + 0.5 + Math.sin(angle) * RIM);
            if (x >> 4 == startX >> 4 && z >> 4 == startZ >> 4) {
                shore.add(new BlockPos(x, feet(x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z)), z));
            }
        }
        wood.getOrDefault(net.minecraft.world.level.ChunkPos.asLong(startX >> 4, startZ >> 4), Map.of()).forEach((spot, state) -> set(level, spot, state));
        for (Snag snag : snags) {
            if (snag.x >> 4 == startX >> 4 && snag.z >> 4 == startZ >> 4) {
                snag(level, snag);
            }
        }
        List<BlockPos> trees = trunks.stream().map(Trunk::base).filter(base -> base.getX() >> 4 == startX >> 4 && base.getZ() >> 4 == startZ >> 4).toList();
        if (!trees.isEmpty() || !shore.isEmpty()) {
            TitanArena.at(TitanKind.ARTHROPLEURA, center, RADIUS).with(TitanArena.TREE, trees).with(TitanArena.SHORE, shore).register(level);
        }
    }

    /** También lo que el vecino dejó caer de este lado, o lo que cayó del lado de un vecino ya hecho. */
    private void clear(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX - 10; x < startX + 26; x++) {
            for (int z = startZ - 10; z < startZ + 26; z++) {
                double far = far(x, z);
                if (far > FLAT + 4.0 && trail(x, z) > 2.8) {
                    continue;
                }
                int floor = far <= FLAT ? center.getY() : level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int y = floor + 6; y >= floor; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.blocksMotion() && level.getFluidState(pos).isEmpty()) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    private void snag(WorldGenLevel level, Snag snag) {
        BlockState log = ModBlocks.CHARRED_LOG.get().defaultBlockState();
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, snag.x, snag.z);
        BlockPos base = new BlockPos(snag.x, ground, snag.z);
        if (!level.getFluidState(base).isEmpty() || !level.getBlockState(base.below()).isSolid()) {
            return;
        }
        if (snag.fallen) {
            Direction.Axis axis = snag.alongX ? Direction.Axis.X : Direction.Axis.Z;
            for (int i = -snag.size / 2; i <= snag.size / 2; i++) {
                BlockPos at = base.relative(axis, i);
                int here = level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
                // Apoyado en todo el largo, y nunca atravesado en el surco.
                if (here > ground + 1 || here < ground - 1 || trail(at.getX(), at.getZ()) < 4.0) {
                    continue;
                }
                for (int y = here; y <= ground; y++) {
                    set(level, at.atY(y), log.setValue(RotatedPillarBlock.AXIS, axis));
                }
            }
            return;
        }
        for (int y = 0; y < snag.size; y++) {
            set(level, base.above(y), log);
            if (snag.size > 9 && y < snag.size * 0.6) {
                set(level, base.above(y).east(), log);
                if (y == 0) {
                    for (int down = 1; down < 4 && !level.getBlockState(base.below(down).east()).isSolid(); down++) {
                        set(level, base.below(down).east(), log);
                    }
                }
            }
        }
        for (int i = 0; i < snag.size / 5; i++) {
            Direction side = Direction.from2DDataValue(snag.size + i * 3);
            BlockPos branch = base.above(snag.size - 2 - i * 3);
            for (int out = 1; out <= 1 + i % 2 + (snag.size > 9 ? 1 : 0); out++) {
                set(level, branch.relative(side, out), log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
    }
}
