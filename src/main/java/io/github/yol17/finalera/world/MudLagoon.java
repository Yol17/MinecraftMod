package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.CrushedReedsBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * La laguna de barro del cañaveral, donde vive el Pholiderpeton. De adentro hacia afuera: el barro; un anillo un escalón más abajo, que la laguna
 * inunda en la pelea, con lomas que quedan secas; la orilla firme y ancha; y alrededor, cañas volteadas, huesos y troncos ahogados.
 */
public final class MudLagoon extends TitanField {
    /** Hasta dónde se pelea. */
    public static final int RADIUS = 38;
    /** El lugar vacío justo arriba del barro: un bloque por arriba del agua del pantano. */
    static final int LEVEL = 64;
    private static final double FIRM = 39.0;
    private static final double END = 54.0;
    private static final double TRAIL = 104.0;
    private static final int DEEP = 6;

    /** Una loma seca adentro del anillo. */
    public record Hill(BlockPos middle, boolean tall) {
    }

    public final List<Hill> hills = new ArrayList<>();
    /** Los esqueletos de los que comió: dónde está el medio y para dónde apunta el lomo. */
    public final List<BlockPos> carcasses = new ArrayList<>();
    /** Donde el suelo tiene que ser firme aunque quede afuera de la orilla. */
    private final List<BlockPos> pads = new ArrayList<>();
    private final List<BlockPos> smokes = new ArrayList<>();

    MudLagoon(TitanSites.Spot spot) {
        super(spot, 22.0, TRAIL);
        for (int i = 0; i < 6; i++) {
            double angle = ways[i / 2] + Math.toRadians(i % 2 == 0 ? 36.0 : 82.0);
            double far = (pool(angle) + flood(angle)) / 2.0 + 0.6;
            hills.add(new Hill(spot(angle, far), i % 2 == 0));
        }
        for (int i = 0; i < 3; i++) {
            double angle = ways[i] + Math.toRadians(58.0);
            BlockPos middle = spot(angle, 45.0);
            carcasses.add(middle);
            pads.add(middle);
            carcass(middle, angle + Math.PI / 2.0 + (random.nextDouble() - 0.5) * 0.4, i == 0 ? 1.25 : 0.85 + random.nextDouble() * 0.3);
            for (int side = -1; side <= 1; side += 2) {
                double gate = ways[i] + Math.toRadians(17.0) * side;
                BlockPos base = spot(gate, 44.0 + random.nextInt(3));
                pads.add(base);
                drowned(base, 21 + random.nextInt(10), gate);
            }
        }
        smokes.add(spot(ways[0] + 1.0, 6.0));
        smokes.add(spot(ways[0] + 3.4, 8.0));
    }

    private BlockPos spot(double angle, double far) {
        return center.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far));
    }

    @Override
    public double end() {
        return END;
    }

    @Override
    int depth() {
        return 18;
    }

    @Override
    public List<BlockPos> smokes() {
        return smokes;
    }

    /** Hasta dónde llega el barro para ese lado. */
    public double pool(double angle) {
        return 15.6 + Math.sin(angle * 3.0 + shift) * 0.8 + Math.sin(angle * 5.0 - shift) * 0.5;
    }

    /** Hasta dónde puede crecer. */
    public double flood(double angle) {
        return 24.6 + Math.sin(angle * 2.0 - shift) * 0.9 + Math.sin(angle * 5.0 + shift) * 0.5;
    }

    /** Manos anchas de cinco dedos, a un lado y al otro, y en el medio la panza arrastrada. */
    @Override
    boolean isPrint(double along, double side) {
        if (Math.abs(side) < 0.9) {
            return true;
        }
        double step = Mth.positiveModulo(along + (side > 0.0 ? 4.5 : 0.0), 9.0) - 4.0;
        double wide = Math.abs(side) - 2.9;
        double far = Math.hypot(step, wide);
        // Camina hacia afuera de la laguna: los dedos apuntan para donde va.
        return far < 1.3 || step > 0.0 && far < 3.0 && Math.cos(Math.atan2(wide, step) * 5.0) > 0.35;
    }

    private double angle(int x, int z) {
        return Math.atan2(z - center.getZ(), x - center.getX());
    }

    /** Cuánto se levanta la loma en ese lugar, o -1 si no hay ninguna. */
    private int hill(int x, int z) {
        int best = -1;
        for (Hill hill : hills) {
            double far = Math.hypot(x - hill.middle.getX(), z - hill.middle.getZ()) + Dunes.noise(x / 2.5 + shift, z / 2.5) * 0.4;
            int up = hill.tall ? far < 1.5 ? 2 : far < 2.7 ? 1 : far < 3.8 ? 0 : -1 : far < 2.1 ? 1 : far < 3.3 ? 0 : -1;
            best = Math.max(best, up);
        }
        return best;
    }

    /** El primer lugar libre de esa columna. En la laguna, el de arriba del barro. O NONE, si no la toca. */
    int feet(int x, int z, int natural) {
        double far = far(x, z);
        if (far < FIRM) {
            double angle = angle(x, z);
            if (far < pool(angle) || far >= flood(angle)) {
                return LEVEL;
            }
            return LEVEL + hill(x, z);
        }
        double trail = trail(x, z);
        for (BlockPos pad : pads) {
            if (Math.hypot(x - pad.getX(), z - pad.getZ()) < (carcasses.contains(pad) ? 10.0 : 4.6) && trail > 3.0) {
                return LEVEL;
            }
        }
        // Más de 70, el cañaveral no se inunda y queda el terreno de siempre.
        if (natural > 70) {
            return far < END ? (int) Math.round(Mth.lerp(smooth(FIRM, END, far), LEVEL, natural)) : trail < 3.2 ? natural : NONE;
        }
        // El camino va a ras del agua.
        int ragged = far < END ? (int) Math.round(LEVEL + 0.4 + Dunes.noise(x / 6.0 + shift, z / 6.0) * 1.5 - (far - FIRM) / 6.0) : 0;
        return ragged >= 63 ? Math.min(ragged, LEVEL + 1) : trail < 3.2 && far < TRAIL ? 63 : NONE;
    }

    private BlockState skin(int x, int z, int feet) {
        double far = far(x, z);
        double angle = angle(x, z);
        double noise = Dunes.noise(x / 5.0 + shift, z / 5.0);
        double roll = roll(x, 0, z, 1);
        if (far >= pool(angle) && far < flood(angle)) {
            if (feet >= LEVEL) {
                return (feet > LEVEL || roll < 0.4 ? Blocks.MOSS_BLOCK : Blocks.COARSE_DIRT).defaultBlockState();
            }
            // El fondo del anillo: barro que se secó y se rajó.
            double crack = Math.abs(Dunes.noise(x / 2.2 + 70.0, z / 2.2 + shift));
            return (crack < 0.14 || far < pool(angle) + 1.5 && roll < 0.6 ? Blocks.MUD : Blocks.PACKED_MUD).defaultBlockState();
        }
        double lane = trail(x, z);
        if (lane < 1.7) {
            return Blocks.MUD.defaultBlockState();
        }
        if (far < FIRM && roll > 0.22 && bones(x, z)) {
            return Blocks.BONE_BLOCK.defaultBlockState();
        }
        return (noise > 0.42 ? Blocks.MOSS_BLOCK : noise < -0.35 ? ModBlocks.PEAT.get() : roll < 0.14 ? Blocks.COARSE_DIRT : Blocks.MUD).defaultBlockState();
    }

    /** Esqueletos chicos a ras del suelo: un espinazo y las costillas a los lados. */
    private boolean bones(int x, int z) {
        for (int i = 0; i < 7; i++) {
            double at = shift + i * 0.9;
            double way = at * 2.7;
            double cx = center.getX() + Math.cos(at) * (29.0 + i % 3 * 3.0);
            double cz = center.getZ() + Math.sin(at) * (29.0 + i % 3 * 3.0);
            double along = (x - cx) * Math.cos(way) + (z - cz) * Math.sin(way);
            double side = Math.abs((z - cz) * Math.cos(way) - (x - cx) * Math.sin(way));
            if (Math.abs(along) < 4.5 && (side < 0.5 || along < 2.0 && side < 2.6 && Math.floorMod(Mth.floor(along), 2) == 0)) {
                return true;
            }
        }
        return false;
    }

    // --- lo que se levanta del suelo ---

    /** Un costillar medio enterrado, más alto que una persona: se le pasa por adentro. */
    private void carcass(BlockPos middle, double way, double size) {
        double cos = Math.cos(way);
        double sin = Math.sin(way);
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        Direction.Axis along = Math.abs(cos) > 0.7 ? Direction.Axis.X : Direction.Axis.Z;
        Direction.Axis across = along == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        for (double s = -9.0; s <= 7.0; s += 0.5) {
            double tall = (6.6 - s * s * 0.055) * size;
            put(middle.offset((int) Math.round(cos * s), (int) Math.round(tall), (int) Math.round(sin * s)), bone.setValue(RotatedPillarBlock.AXIS, along));
        }
        for (int rib = -2; rib <= 2; rib++) {
            double s = rib * 2.6;
            double tall = (6.6 - s * s * 0.055) * size;
            double wide = (4.4 - Math.abs(rib) * 0.4) * size;
            for (int side = -1; side <= 1; side += 2) {
                // Alguna está quebrada.
                double stop = roll(rib, side, middle.getX(), 3) < 0.25 ? 0.9 : 1.75;
                for (double turn = 0.15; turn < stop; turn += 0.08) {
                    double out = Math.sin(turn) * wide * side;
                    int y = (int) Math.round(Math.cos(turn) * tall);
                    put(middle.offset((int) Math.round(cos * s - sin * out), Math.max(y, -1), (int) Math.round(sin * s + cos * out)), bone.setValue(RotatedPillarBlock.AXIS, turn < 0.7 ? across : Direction.Axis.Y));
                }
            }
        }
        // El cráneo, chato y apoyado en el suelo, con los dos ojos.
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double s = dx * cos + dz * sin;
                double out = Math.abs(dz * cos - dx * sin);
                for (int y = 0; y < 3; y++) {
                    double shape = s * s / 12.0 + out * out / (s > 0.0 ? 4.6 : 7.0) + y * y / 6.5;
                    boolean eye = y >= 1 && s > -1.6 && s < 0.1 && out > 0.9 && out < 2.1;
                    if (shape < 1.0 && !eye) {
                        put(middle.offset((int) Math.round(cos * 10.5) + dx, y, (int) Math.round(sin * 10.5) + dz), bone.setValue(RotatedPillarBlock.AXIS, along));
                    }
                }
            }
        }
    }

    /** Un árbol escama ahogado: pelado, sin copa, volcado hacia el barro. Se ve por arriba de las cañas. */
    private void drowned(BlockPos base, int height, double angle) {
        BlockState log = ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState();
        BlockState dead = ModBlocks.CHARRED_LOG.get().defaultBlockState();
        double lean = 0.10 + random.nextDouble() * 0.10;
        double turn = random.nextDouble() * 6.0;
        for (int y = -2; y < height; y++) {
            double cx = -Math.cos(angle) * lean * Math.max(0, y) * y / height;
            double cz = -Math.sin(angle) * lean * Math.max(0, y) * y / height;
            double radius = 1.75 - 0.6 * y / height + Math.max(0, 2 - y) * 0.35;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.hypot(dx, dz) < radius && y < height - 4.0 * (0.5 + 0.5 * Math.sin(dx * 2.0 + dz * 3.0 + turn))) {
                        BlockPos pos = base.offset((int) Math.round(cx) + dx, y, (int) Math.round(cz) + dz);
                        // Hasta donde llegó el barro alguna vez, está negro.
                        put(pos, y < 3 || roll(pos.getX(), y / 3, pos.getZ(), 4) < 0.12 ? dead : log);
                    }
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            int y = height - 5 - i * 4;
            Direction side = Direction.from2DDataValue((int) turn + i);
            BlockPos from = base.offset((int) Math.round(-Math.cos(angle) * lean * y * y / height), y, (int) Math.round(-Math.sin(angle) * lean * y * y / height));
            for (int out = 1; out < 4 + i; out++) {
                put(from.relative(side, out).above(out / 3), log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
    }

    // --- lo que hace cada chunk ---

    @Override
    void dig(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int feet = feet(x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
                if (feet == NONE) {
                    continue;
                }
                for (int y = Math.max(66, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)) + 1; y >= feet; y--) {
                    if (!level.isEmptyBlock(pos.set(x, y, z))) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                double inside = pool(angle(x, z)) - far(x, z);
                int mud = inside > 0.0 ? (int) Math.min(DEEP, 2.0 + inside * 0.7) : 0;
                for (int y = feet - 1; y > LEVEL - depth(); y--) {
                    pos.set(x, y, z);
                    if (y < LEVEL && LEVEL - 1 - y < mud) {
                        // El borde baja hacia el anillo: si no, quedaría un escalón de barro en el aire.
                        int slope = y < LEVEL - 1 ? 0 : inside < 1.0 ? 5 : inside < 2.0 ? 2 : 0;
                        set(level, pos, ModBlocks.SWAMP_MUD.get().defaultBlockState().setValue(LiquidBlock.LEVEL, slope));
                    } else if (y >= feet - 3 || !level.getBlockState(pos).isSolid() || !level.getFluidState(pos).isEmpty()) {
                        set(level, pos, y == feet - 1 ? skin(x, z, feet) : (inside > 0.0 && roll(x, y, z, 6) < 0.3 ? Blocks.CLAY : Blocks.MUD).defaultBlockState());
                    }
                }
            }
        }
    }

    @Override
    void finish(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // También lo que un vecino dejó caer de este lado, o lo que cayó del lado de un vecino ya hecho.
        for (int x = startX - 10; x < startX + 26; x++) {
            for (int z = startZ - 10; z < startZ + 26; z++) {
                boolean lane = far(x, z) >= FIRM;
                if (lane && trail(x, z) > 2.8) {
                    continue;
                }
                int floor = lane ? level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) : LEVEL - 1;
                for (int y = floor + 7; y >= floor; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.blocksMotion() && state.getFluidState().isEmpty() && !state.is(ModBlocks.CRUSHED_REEDS.get())) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int feet = feet(x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
                double far = far(x, z);
                boolean firm = far < FIRM;
                if (feet == NONE || !firm && trail(x, z) > 3.2) {
                    continue;
                }
                for (int y = feet + (firm ? 30 : 6); y >= feet; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir()) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                if (far >= pool(angle(x, z))) {
                    set(level, pos.set(x, feet - 1, z), skin(x, z, feet));
                }
            }
        }
        build(level, startX, startZ);
        reeds(level, startX, startZ);
        List<BlockPos> shore = new ArrayList<>();
        List<BlockPos> edge = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12.0;
            BlockPos in = spot(angle, pool(angle));
            BlockPos out = spot(angle, flood(angle));
            if (isIn(in, startX, startZ)) {
                shore.add(in);
            }
            if (isIn(out, startX, startZ)) {
                edge.add(out);
            }
        }
        if (!shore.isEmpty() || !edge.isEmpty()) {
            TitanArena.at(TitanKind.PHOLIDERPETON, center, RADIUS).with(TitanArena.SHORE, shore).with(TitanArena.FLOOD, edge).register(level);
        }
    }

    /** Las cañas volteadas: todas para afuera, como las dejó al salir a comer. */
    private void reeds(WorldGenLevel level, int startX, int startZ) {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                double far = far(x, z);
                double lane = trail(x, z);
                boolean ring = far > 30.0 && far < END && Dunes.noise(x / 4.0 + shift, z / 4.0 + 30.0) > (far < FIRM ? 0.38 : 0.05);
                boolean side = far > FIRM && lane > 1.8 && lane < 4.6 && roll(x, 0, z, 7) < 0.6;
                if (!ring && !side || lane < 1.8) {
                    continue;
                }
                BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
                BlockState state = ModBlocks.CRUSHED_REEDS.get().defaultBlockState().setValue(CrushedReedsBlock.AXIS, Math.abs(x - center.getX()) > Math.abs(z - center.getZ()) ? Direction.Axis.X : Direction.Axis.Z);
                if (level.isEmptyBlock(at) && at.getY() <= LEVEL + 1 && !level.getBlockState(at.below()).is(Blocks.BONE_BLOCK) && state.canSurvive(level, at)) {
                    set(level, at, state);
                }
            }
        }
    }
}
