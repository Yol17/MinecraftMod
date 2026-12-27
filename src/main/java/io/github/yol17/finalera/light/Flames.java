package io.github.yol17.finalera.light;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * Llamas abiertas, las que hacen explotar el gas de las cuevas. Para el gas alcanza con {@code Flames.isNear(level, pos, 1)}.
 * Qué cuenta está en las etiquetas open_flames, de bloques y de objetos. El farol de ámbar no es una llama.
 */
public final class Flames {
    public static boolean isNear(Level level, BlockPos pos, int radius) {
        return find(level, pos, radius) != null;
    }

    /** Dónde está una de las llamas a esa distancia o menos en cada eje, o nulo si no hay. */
    public static BlockPos find(Level level, BlockPos pos, int radius) {
        for (BlockPos near : BlockPos.withinManhattan(pos, radius, radius, radius)) {
            if (level.isLoaded(near) && isFlame(level.getBlockState(near))) {
                return near.immutable();
            }
        }
        for (LivingEntity holder : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(radius), Flames::holdsFlame)) {
            return holder.blockPosition();
        }
        return null;
    }

    /** Una fogata apagada no cuenta. */
    public static boolean isFlame(BlockState state) {
        return state.is(ModTags.OPEN_FLAMES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }

    public static boolean holdsFlame(LivingEntity holder) {
        return holder.isAlive() && !holder.isSpectator() && !holder.isUnderWater()
                && (holder.getMainHandItem().is(ModTags.HELD_FLAMES) || holder.getOffhandItem().is(ModTags.HELD_FLAMES));
    }

    private Flames() {
    }
}
