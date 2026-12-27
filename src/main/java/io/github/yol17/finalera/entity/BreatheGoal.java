package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sube hasta sacar la cabeza, resopla, se queda un momento y vuelve a bajar. */
public class BreatheGoal<T extends net.minecraft.world.entity.PathfinderMob & AirBreather & Wildlife> extends Goal {
    private static final int BREATH = 34;

    private final T animal;
    /** El aire que hay sobre el agua, en el lugar al que va. */
    private BlockPos air;
    private int ticks;
    private int breathing;

    public BreatheGoal(T animal) {
        this.animal = animal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!animal.isInWater() || !animal.needsAir()) {
            return false;
        }
        air = surface();
        return air != null;
    }

    @Override
    public boolean canContinueToUse() {
        return animal.isInWater() && ticks < 600 && breathing < BREATH;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean isInterruptable() {
        return breathing == 0;
    }

    @Override
    public void start() {
        ticks = 0;
        breathing = 0;
        animal.getNavigation().stop();
    }

    /** Primero justo arriba; si hay techo, el hueco más cercano. */
    private BlockPos surface() {
        BlockPos best = open(animal.blockPosition());
        for (int i = 0; best == null && i < 30; i++) {
            best = open(animal.blockPosition().offset(animal.getRandom().nextInt(17) - 8, 0, animal.getRandom().nextInt(17) - 8));
        }
        return best;
    }

    private BlockPos open(BlockPos from) {
        Level level = animal.level();
        BlockPos.MutableBlockPos pos = from.mutable();
        if (!level.getFluidState(pos).is(FluidTags.WATER)) {
            return null;
        }
        for (int i = 0; i < 40 && level.getFluidState(pos).is(FluidTags.WATER); i++) {
            pos.move(0, 1, 0);
        }
        return level.isEmptyBlock(pos) ? pos.immutable() : null;
    }

    @Override
    public void tick() {
        ticks++;
        double x = air.getX() + 0.5 - animal.getX();
        double z = air.getZ() + 0.5 - animal.getZ();
        if (x * x + z * z > 4.0) {
            if (ticks % 10 == 1) {
                animal.getNavigation().moveTo(air.getX() + 0.5, air.getY() - 1.0, air.getZ() + 0.5, 1.3);
            }
            if (ticks % 100 == 99) {
                BlockPos other = surface();
                air = other == null ? air : other;
            }
            return;
        }
        animal.getNavigation().stop();
        // Los ojos quedan apenas por encima del agua, que llega a poco menos de un bloque.
        double rise = air.getY() - 0.02 - animal.getEyeY();
        Vec3 way = animal.getDeltaMovement();
        Vec3 nose = Vec3.directionFromRotation(0.0F, animal.getYRot()).scale(rise > 0.6 ? 0.012 : 0.002);
        animal.setDeltaMovement(way.x * 0.9 + nose.x, Mth.clamp(rise * 0.14, -0.05, 0.13), way.z * 0.9 + nose.z);
        if (animal.isEyeInFluid(FluidTags.WATER)) {
            return;
        }
        if (breathing++ == 0) {
            animal.triggerAnim("action", "breathe");
            animal.breathed();
            boolean big = animal.getBbWidth() > 0.8F;
            animal.playSound(big ? SoundEvents.DOLPHIN_AMBIENT_WATER : SoundEvents.PUFFER_FISH_BLOW_OUT, big ? 0.7F : 0.25F, big ? 0.45F : 1.4F);
            if (animal.level() instanceof ServerLevel level) {
                Vec3 snout = animal.getEyePosition().add(Vec3.directionFromRotation(0.0F, animal.getYRot()).scale(animal.getBbWidth() * 0.9));
                level.sendParticles(ParticleTypes.CLOUD, snout.x, snout.y + 0.1, snout.z, big ? 5 : 1, 0.05, 0.04, 0.05, 0.015);
                level.sendParticles(ParticleTypes.SPLASH, snout.x, air.getY(), snout.z, big ? 24 : 6, 0.3, 0.0, 0.3, 0.05);
            }
        }
    }

    @Override
    public void stop() {
        if (breathing > 0 && animal.isInWater()) {
            animal.setDeltaMovement(animal.getDeltaMovement().add(0.0, -0.1, 0.0));
        }
    }
}
