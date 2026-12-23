package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Reparte los grupos por territorio: nunca hay dos manadas de la misma especie amontonadas. */
public class HerdFeature extends Feature<HerdConfiguration> {
    /** Franja libre entre territorios vecinos, en chunks. */
    private static final int MARGIN = 3;

    public HerdFeature() {
        super(HerdConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<HerdConfiguration> context) {
        HerdConfiguration config = context.config();
        WorldGenLevel level = context.level();
        int chunkX = context.origin().getX() >> 4;
        int chunkZ = context.origin().getZ() >> 4;
        int cellX = Math.floorDiv(chunkX, config.territory());
        int cellZ = Math.floorDiv(chunkZ, config.territory());
        // Bien mezclado: con una semilla correlativa, territorios vecinos sorteaban siempre la misma especie.
        RandomSource cell = RandomSource.create(RandomSupport.mixStafford13(RandomSupport.mixStafford13(level.getSeed() + cellX) + cellZ));
        if (cell.nextFloat() >= config.chance()) {
            return false;
        }
        // El primer lugar seco del territorio, entre varios sorteados: así no se pierde el grupo por caer en un río.
        boolean here = false;
        for (int attempt = 0; attempt < 6 && !here; attempt++) {
            int homeX = cellX * config.territory() + cell.nextInt(config.territory() - MARGIN);
            int homeZ = cellZ * config.territory() + cell.nextInt(config.territory() - MARGIN);
            ServerLevel world = level.getLevel();
            if (world.getChunkSource().getGenerator().getBaseHeight((homeX << 4) + 8, (homeZ << 4) + 8, Heightmap.Types.OCEAN_FLOOR_WG, level,
                    world.getChunkSource().randomState()) > level.getSeaLevel() + 1) {
                if (homeX != chunkX || homeZ != chunkZ) {
                    return false;
                }
                here = true;
            }
        }
        if (!here) {
            return false;
        }
        BlockPos center = new BlockPos((chunkX << 4) + 8, 80, (chunkZ << 4) + 8);
        // Los biomas comparten los territorios: en el límite, manda el del centro.
        if (!level.getBiome(center).is(config.biome())) {
            return false;
        }
        HerdConfiguration.Group group = config.pick(cell.nextInt(1 << 20));
        int size = group.min() + cell.nextInt(group.max() - group.min() + 1);
        double turn = cell.nextDouble() * Math.PI * 2.0;
        int placed = 0;
        for (int i = 0; i < size; i++) {
            // Uno al centro y el resto en ronda, separados.
            double angle = turn + i * Math.PI * 2.0 / Math.max(1, size - 1);
            double distance = i == 0 ? 0.0 : Math.min(20.0, group.spacing() * (0.9 + cell.nextDouble() * 0.4));
            BlockPos ideal = center.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
            Dinosaur dinosaur = group.species().type().create(level.getLevel());
            if (dinosaur == null) {
                continue;
            }
            // En los grupos grandes siempre viaja alguna cría.
            if (size >= 3 && i == size - 1) {
                dinosaur.setAge(-dinosaur.species().growthTicks / 2);
            }
            // Si hay un árbol justo ahí, prueba a pocos pasos.
            BlockPos pos = null;
            for (int attempt = 0; attempt < 24 && pos == null; attempt++) {
                BlockPos near = ground(level, attempt == 0 ? ideal : near(ideal, cell, 3 + attempt / 6));
                if (near != null) {
                    dinosaur.moveTo(near.getX() + 0.5, highest(level, near, dinosaur.getBbWidth()), near.getZ() + 0.5, cell.nextFloat() * 360.0F, 0.0F);
                    pos = level.noCollision(dinosaur) ? near : null;
                }
            }
            if (pos != null) {
                dinosaur.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(dinosaur);
                placed++;
            }
        }
        if (placed > 0 && cell.nextFloat() < group.nestChance()) {
            BlockPos nest = ground(level, center.offset(3, 0, -4));
            if (nest != null && level.isEmptyBlock(nest)) {
                level.setBlock(nest, ModBlocks.NEST.get().defaultBlockState().setValue(NestBlock.SPECIES, group.species())
                        .setValue(NestBlock.EGGS, 1 + cell.nextInt(3)), 2);
            }
        }
        return placed > 0;
    }

    private static BlockPos near(BlockPos pos, RandomSource random, int reach) {
        return pos.offset(random.nextInt(reach * 2 + 1) - reach, 0, random.nextInt(reach * 2 + 1) - reach);
    }

    /** Un animal ancho en una pendiente se apoya en la parte más alta. */
    private static int highest(WorldGenLevel level, BlockPos pos, float width) {
        int reach = (int) Math.ceil(width / 2.0F);
        int top = pos.getY();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + dx, pos.getZ() + dz));
            }
        }
        return top <= pos.getY() + 3 ? top : pos.getY();
    }

    static BlockPos ground(WorldGenLevel level, BlockPos pos) {
        BlockPos top = new BlockPos(pos.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), pos.getZ());
        return level.getBlockState(top.below()).is(ModTags.PAST_GROUND) && level.getFluidState(top).isEmpty() ? top : null;
    }
}
