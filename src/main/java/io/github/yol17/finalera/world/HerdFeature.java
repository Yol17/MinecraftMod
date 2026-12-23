package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Reparte los grupos por territorio: nunca hay dos manadas de la misma especie amontonadas. */
public class HerdFeature extends Feature<HerdConfiguration> {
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
        RandomSource cell = RandomSource.create(level.getSeed() + cellX * 341873128712L + cellZ * 132897987541L + config.species().ordinal() * 7919L);
        cell.nextInt();
        if (cell.nextFloat() >= config.chance()
                || cellX * config.territory() + cell.nextInt(config.territory()) != chunkX
                || cellZ * config.territory() + cell.nextInt(config.territory()) != chunkZ) {
            return false;
        }
        int size = config.min() + cell.nextInt(config.max() - config.min() + 1);
        BlockPos center = new BlockPos((chunkX << 4) + 8, 0, (chunkZ << 4) + 8);
        double turn = cell.nextDouble() * Math.PI * 2.0;
        int placed = 0;
        for (int i = 0; i < size; i++) {
            // Uno al centro y el resto en ronda, separados.
            double angle = turn + i * Math.PI * 2.0 / Math.max(1, size - 1);
            double distance = i == 0 ? 0.0 : Math.min(20.0, config.spacing() * (0.8 + cell.nextDouble() * 0.5));
            BlockPos pos = ground(level, center.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance)));
            if (pos == null) {
                continue;
            }
            Dinosaur dinosaur = config.species().type().create(level.getLevel());
            if (dinosaur == null) {
                continue;
            }
            // En los grupos grandes siempre viaja alguna cría.
            if (size >= 3 && i == size - 1) {
                dinosaur.setAge(-dinosaur.species().growthTicks / 2);
            }
            dinosaur.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, cell.nextFloat() * 360.0F, 0.0F);
            if (level.noCollision(dinosaur)) {
                dinosaur.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(dinosaur);
                placed++;
            }
        }
        if (placed > 0 && cell.nextFloat() < config.nestChance()) {
            BlockPos nest = ground(level, center.offset(3, 0, -4));
            if (nest != null && level.isEmptyBlock(nest)) {
                level.setBlock(nest, ModBlocks.NEST.get().defaultBlockState().setValue(NestBlock.SPECIES, config.species())
                        .setValue(NestBlock.EGGS, 1 + cell.nextInt(3)), 2);
            }
        }
        return placed > 0;
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos pos) {
        BlockPos top = new BlockPos(pos.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), pos.getZ());
        return level.getBlockState(top.below()).is(ModTags.PAST_GROUND) && level.getFluidState(top).isEmpty() ? top : null;
    }
}
