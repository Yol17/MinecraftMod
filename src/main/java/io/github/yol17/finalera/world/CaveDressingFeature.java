package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.ColumnBlock;
import io.github.yol17.finalera.block.CurtainBlock;
import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.SpikeBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Lo que crece en las cuevas del Carbonífero. Baja por unas cuantas columnas del chunk y, en cada cueva que atraviesa, mira qué roca
 * hay en el techo y en el piso: cada formación sale solo en la suya. Lo que no tiene suelo natural encima no es cueva (CaveRoof).
 */
public class CaveDressingFeature extends Feature<NoneFeatureConfiguration> {
    private static final int COLUMNS = 40;
    private static final int TALLEST = 10;

    public CaveDressingFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int startX = context.origin().getX() & ~15;
        int startZ = context.origin().getZ() & ~15;
        boolean dressed = false;
        for (int i = 0; i < COLUMNS; i++) {
            int x = startX + random.nextInt(16);
            int z = startZ + random.nextInt(16);
            int top = CaveRoof.ground(level, x, z) - 4;
            Holder<Biome> biome = level.getBiome(new BlockPos(x, Math.max(64, top), z));
            boolean range = ModBiomes.isRange(biome);
            if (!range && !BasinRocks.isBasin(biome)) {
                continue;
            }
            int bottom = range ? 0 : 20;
            int highest = Math.min(top, range ? 130 : 70);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, highest, z);
            while (pos.getY() > bottom) {
                if (!level.isEmptyBlock(pos)) {
                    pos.move(Direction.DOWN);
                    continue;
                }
                BlockPos air = pos.immutable();
                while (pos.getY() > bottom && level.isEmptyBlock(pos)) {
                    pos.move(Direction.DOWN);
                }
                // En una cueva muy alta, el techo y el piso no se ven juntos: el piso queda en nulo.
                BlockPos roof = air.getY() == highest ? null : reach(level, air, Direction.UP);
                BlockPos floor = air.getY() - pos.getY() > TALLEST && roof != null && random.nextBoolean() ? null : reach(level, pos.above(), Direction.DOWN);
                if (floor != null && roof != null && roof.getY() - floor.getY() >= TALLEST) {
                    roof = null;
                }
                if (range) {
                    dressed |= range(level, random, roof, floor);
                } else {
                    dressed |= basin(level, random, roof, floor, biome.is(ModBiomes.BURNT_UPLAND));
                }
            }
        }
        return dressed;
    }

    /** El último bloque de aire en esa dirección, o nulo si la roca queda lejos. */
    private static BlockPos reach(WorldGenLevel level, BlockPos air, Direction way) {
        BlockPos pos = air;
        for (int i = 0; i < TALLEST; i++) {
            BlockPos next = pos.relative(way);
            if (!level.isEmptyBlock(next)) {
                return level.getBlockState(next).isFaceSturdy(level, next, way.getOpposite()) ? pos : null;
            }
            pos = next;
        }
        return null;
    }

    private static boolean range(WorldGenLevel level, RandomSource random, BlockPos roof, BlockPos floor) {
        BlockPos from = random.nextBoolean() ? roof : floor;
        if (from == null || random.nextInt(12) != 0) {
            return false;
        }
        scatter(level, random, from, ModBlocks.VEIN_QUARTZ.get(), 3 + random.nextInt(5), 2, null);
        return true;
    }

    private static boolean basin(WorldGenLevel level, RandomSource random, BlockPos roof, BlockPos floor, boolean burnt) {
        BlockState above = roof == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(roof.above());
        BlockState below = floor == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(floor.below());
        if (burnt && random.nextInt(3) == 0 && (above.is(ModBlocks.CLINKER.get()) || below.is(ModBlocks.CLINKER.get()))) {
            BlockPos from = above.is(ModBlocks.CLINKER.get()) ? roof : floor;
            scatter(level, random, from, (random.nextInt(3) > 0 ? ModBlocks.SULFUR_CRUST : ModBlocks.SAL_AMMONIAC).get(), 3 + random.nextInt(5), 2, ModBlocks.CLINKER.get());
            return true;
        }
        if (above.is(ModBlocks.BLACK_SHALE.get()) && random.nextInt(7) == 0) {
            // Solo en el techo: se aplastaron entre las láminas de la lutita, justo arriba del carbón.
            for (int i = random.nextInt(4); i >= 0; i--) {
                BlockPos pos = roof.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                if (level.isEmptyBlock(pos) && level.getBlockState(pos.above()).is(ModBlocks.BLACK_SHALE.get()) && CaveRoof.covers(level, pos)) {
                    stick(level, pos, ModBlocks.PYRITE_SUN.get(), Direction.DOWN);
                }
            }
            return true;
        }
        if (isLimestone(above) || isLimestone(below)) {
            return limestone(level, random, roof, floor, isLimestone(above));
        }
        if (floor != null && floor.getY() > 32 && random.nextInt(14) == 0) {
            return buried(level, random, floor);
        }
        return false;
    }

    private static boolean isLimestone(BlockState state) {
        return state.is(ModBlocks.FUSULINID_LIMESTONE.get());
    }

    /** El agua que atraviesa la caliza la va dejando de a gotas. */
    private static boolean limestone(WorldGenLevel level, RandomSource random, BlockPos roof, BlockPos floor, boolean dripping) {
        if (!dripping) {
            if (random.nextInt(4) == 0) {
                pool(level, random, floor);
            }
            return true;
        }
        int pick = random.nextInt(8);
        if (pick == 0) {
            // En las partes secas no gotea: crece yeso.
            scatter(level, random, roof, ModBlocks.GYPSUM_FLOWER.get(), 2 + random.nextInt(4), 2, null);
            return true;
        }
        int room = floor == null ? TALLEST : roof.getY() - floor.getY() + 1;
        if (pick < 3 && floor != null && room >= 3) {
            for (int y = floor.getY(); y <= roof.getY(); y++) {
                level.setBlock(roof.atY(y), ModBlocks.CAVE_COLUMN.get().defaultBlockState().setValue(ColumnBlock.TOP, y == roof.getY()).setValue(ColumnBlock.BOTTOM, y == floor.getY()), 2);
            }
        } else if (pick < 5) {
            curtain(level, random, roof, room);
        }
        for (int i = 3 + random.nextInt(5); i > 0; i--) {
            BlockPos pos = roof.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            int most = Math.max(1, Math.min(4, room / 2));
            spike(level, pos, true, 1 + random.nextInt(most));
            if (floor != null && random.nextInt(3) == 0) {
                spike(level, pos.atY(floor.getY()), false, 1 + random.nextInt(Math.max(1, most - 1)));
            }
        }
        if (floor != null && random.nextInt(3) == 0) {
            pool(level, random, floor);
        }
        return true;
    }

    static void spike(WorldGenLevel level, BlockPos start, boolean hanging, int length) {
        Direction grow = hanging ? Direction.DOWN : Direction.UP;
        BlockPos rock = start.relative(grow.getOpposite());
        if (!level.getBlockState(rock).isFaceSturdy(level, rock, grow) || !CaveRoof.covers(level, start)) {
            return;
        }
        int free = 0;
        while (free < length && level.isEmptyBlock(start.relative(grow, free))) {
            free++;
        }
        for (int i = 0; i < free; i++) {
            level.setBlock(start.relative(grow, i), ModBlocks.STALACTITE.get().defaultBlockState().setValue(SpikeBlock.HANGING, hanging).setValue(SpikeBlock.SIZE, Math.min(2, free - 1 - i)), 2);
        }
    }

    private static void curtain(WorldGenLevel level, RandomSource random, BlockPos roof, int room) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int width = 3 + random.nextInt(4);
        int most = Math.max(1, Math.min(4, room - 2));
        for (int i = 1; i <= width; i++) {
            BlockPos start = roof.relative(way, i);
            if (!level.getBlockState(start.above()).isFaceSturdy(level, start.above(), Direction.DOWN) || !CaveRoof.covers(level, start)) {
                continue;
            }
            // Más larga en el medio, y se va acortando hacia las puntas.
            int long_ = 1 + (int) Math.round((most - 1) * Math.sin(Math.PI * i / (width + 1.0)));
            for (int y = 0; y < long_ && level.isEmptyBlock(start.below(y)); y++) {
                boolean last = y == long_ - 1 || !level.isEmptyBlock(start.below(y + 1));
                level.setBlock(start.below(y), ModBlocks.STONE_CURTAIN.get().defaultBlockState().setValue(CurtainBlock.AXIS, way.getAxis()).setValue(CurtainBlock.HEM, last), 2);
            }
        }
    }

    /** Un charco de un bloque de hondo, cerrado por los cuatro costados, con perlas en el fondo. */
    private static void pool(WorldGenLevel level, RandomSource random, BlockPos floor) {
        boolean pearls = false;
        java.util.List<BlockPos> wet = new java.util.ArrayList<>();
        for (int i = 0; i < 16 && wet.size() < 8; i++) {
            // Crece de un bloque a otro pegado, para que sea un solo charco.
            BlockPos cell = wet.isEmpty() ? floor.offset(random.nextInt(3) - 1, -1, random.nextInt(3) - 1) : wet.get(random.nextInt(wet.size())).relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (wet.contains(cell) || cell.distManhattan(floor) > 5) {
                continue;
            }
            if (!level.isEmptyBlock(cell.above()) || !CaveRoof.covers(level, cell.above()) || !level.getBlockState(cell).isSolid() || !level.getBlockState(cell.below()).isFaceSturdy(level, cell.below(), Direction.UP)) {
                continue;
            }
            boolean closed = true;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState wall = level.getBlockState(cell.relative(side));
                closed &= wall.isFaceSturdy(level, cell.relative(side), side.getOpposite()) || wall.is(ModBlocks.CAVE_PEARLS.get()) || wall.is(Blocks.WATER) && wall.getFluidState().isSource();
            }
            if (closed) {
                level.setBlock(cell.below(), Blocks.DRIPSTONE_BLOCK.defaultBlockState(), 2);
                boolean here = !pearls || random.nextInt(3) == 0;
                level.setBlock(cell, here ? ModBlocks.CAVE_PEARLS.get().defaultBlockState().setValue(FormationBlock.WATERLOGGED, true) : Blocks.WATER.defaultBlockState(), 2);
                pearls = true;
                wet.add(cell);
            }
        }
    }

    /** Un tronco o un hueso grande a medio desenterrar en el piso de la cueva. La vivianita crece encima. */
    private static boolean buried(WorldGenLevel level, RandomSource random, BlockPos floor) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockState relic = (random.nextInt(3) == 0 ? Blocks.BONE_BLOCK : ModBlocks.LEPIDODENDRON_LOG.get()).defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
        int laid = 0;
        for (int i = 0; i < 2 + random.nextInt(3); i++) {
            BlockPos pos = floor.relative(way, i);
            if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isSolid() || !CaveRoof.covers(level, pos)) {
                break;
            }
            level.setBlock(pos.below(), relic, 2);
            if (laid++ == 0 || random.nextInt(3) == 0) {
                stick(level, pos, ModBlocks.VIVIANITE.get(), Direction.UP);
            }
        }
        return laid > 0;
    }

    /** Reparte alrededor, en cualquier cara libre. Si se pide una roca, solo sobre esa. */
    private static void scatter(WorldGenLevel level, RandomSource random, BlockPos center, Block block, int count, int spread, Block rock) {
        for (int i = 0; i < count * 6 && count > 0; i++) {
            BlockPos pos = center.offset(random.nextInt(spread * 2 + 1) - spread, random.nextInt(3) - 1, random.nextInt(spread * 2 + 1) - spread);
            Direction facing = Direction.getRandom(random);
            BlockPos behind = pos.relative(facing.getOpposite());
            BlockState support = level.getBlockState(behind);
            if (level.isEmptyBlock(pos) && CaveRoof.covers(level, pos) && (rock == null ? support.isFaceSturdy(level, behind, facing) : support.is(rock))) {
                stick(level, pos, block, facing);
                count--;
            }
        }
    }

    private static void stick(WorldGenLevel level, BlockPos pos, Block block, Direction facing) {
        level.setBlock(pos, block.defaultBlockState().setValue(FormationBlock.FACING, facing), 2);
    }
}
