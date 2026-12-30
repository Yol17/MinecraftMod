package io.github.yol17.finalera.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;

/** Dónde nacen los peces de los ríos de la cordillera: angostos y muchas veces de un solo bloque de hondo. */
public final class RiverFish {
    private RiverFish() {
    }

    /** Agua quieta o corriente a cielo abierto, a cualquier altura: los ríos de montaña no están al nivel del mar. */
    public static boolean canSpawn(EntityType<? extends WaterFauna> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).isSource() && level.getFluidState(pos).is(FluidTags.WATER) && pos.getY() > level.getSeaLevel() - 16 && depthAbove(level, pos) >= 0;
    }

    /** Un cazador por pozo: hace falta hondura, y que no haya otro cerca. */
    public static boolean canSpawnInPool(EntityType<? extends WaterFauna> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return canSpawn(type, level, reason, pos, random) && depth(level, pos) >= 3
                && level.getEntitiesOfClass(Megalichthys.class, new net.minecraft.world.phys.AABB(pos).inflate(32.0, 12.0, 32.0)).isEmpty();
    }

    /** Bloques de agua que tiene arriba hasta el aire, o -1 si hay techo. */
    private static int depthAbove(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos up = pos.mutable();
        for (int i = 0; i < 16; i++) {
            up.move(Direction.UP);
            if (!level.getFluidState(up).is(FluidTags.WATER)) {
                return level.getBlockState(up).getCollisionShape(level, up).isEmpty() ? i : -1;
            }
        }
        return -1;
    }

    /** Alto total de la columna de agua. */
    public static int depth(LevelReader level, BlockPos pos) {
        int above = Math.max(0, depthAbove(level, pos));
        BlockPos.MutableBlockPos down = pos.mutable();
        int below = 0;
        while (below < 24 && level.getFluidState(down.move(Direction.DOWN)).is(FluidTags.WATER)) {
            below++;
        }
        return above + 1 + below;
    }
}
