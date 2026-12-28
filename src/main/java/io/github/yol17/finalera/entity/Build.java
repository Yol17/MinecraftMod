package io.github.yol17.finalera.entity;

import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** El tamaño propio de cada animal: no hay dos iguales, y de los grandes cazadores a veces aparece uno viejo y enorme. */
final class Build {
    /** Cuánto más grande que lo común es un ejemplar enorme. */
    static final double HUGE = 1.2;

    private Build() {
    }

    /** Al nacer en el mundo. Los que ya tienen un tamaño propio no se tocan. */
    static void pick(Mob mob, RandomSource random, int oneHugeIn) {
        if (mob.getAttributeBaseValue(Attributes.SCALE) != 1.0) {
            return;
        }
        if (oneHugeIn > 0 && random.nextInt(oneHugeIn) == 0) {
            huge(mob);
        } else {
            mob.getAttribute(Attributes.SCALE).setBaseValue(Mth.clamp(1.0 + random.nextGaussian() * 0.05, 0.88, 1.1));
            mob.refreshDimensions();
        }
    }

    static void huge(Mob mob) {
        mob.getAttribute(Attributes.SCALE).setBaseValue(HUGE);
        multiply(mob, Attributes.MAX_HEALTH, 1.25);
        multiply(mob, Attributes.ATTACK_DAMAGE, 1.3);
        mob.setHealth(mob.getMaxHealth());
        mob.refreshDimensions();
    }

    private static void multiply(Mob mob, Holder<Attribute> attribute, double by) {
        mob.getAttribute(attribute).setBaseValue(mob.getAttributeBaseValue(attribute) * by);
    }
}
