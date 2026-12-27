package io.github.yol17.finalera.entity;

import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Los anfibios chicos bucean en vez de flotar como corchos: se mantienen a media agua hasta que les falta el aire. */
public class DivingGoal<T extends WildAnimal & AirBreather> extends Goal {
    private final T animal;
    private double depth = 0.8;

    public DivingGoal(T animal) {
        this.animal = animal;
        animal.getNavigation().setCanFloat(true);
    }

    @Override
    public boolean canUse() {
        return animal.isInWater();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // Al subir a respirar, o contra la orilla para salir, no se mete.
        if (animal.needsAir() || animal.horizontalCollision) {
            return;
        }
        if (animal.tickCount % 100 == 0) {
            depth = 0.6 + animal.getRandom().nextDouble() * 1.6;
        }
        double top = Mth.floor(animal.getY());
        for (int i = 0; i < 6 && animal.level().getFluidState(net.minecraft.core.BlockPos.containing(animal.getX(), top, animal.getZ())).is(FluidTags.WATER); i++) {
            top++;
        }
        Vec3 way = animal.getDeltaMovement();
        animal.setDeltaMovement(way.x, way.y + Mth.clamp((top - depth - animal.getY()) * 0.03, -0.015, 0.02) + 0.004, way.z);
    }
}
