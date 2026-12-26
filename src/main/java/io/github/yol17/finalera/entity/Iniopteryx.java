package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pez con aletas como alas, puestas arriba. Cuando está cerca de la superficie, salta y planea. */
public class Iniopteryx extends WaterFauna {
    public Iniopteryx(EntityType<? extends Iniopteryx> type, Level level) {
        super(type, level, 0.75);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.75);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, WaterHunter.class, 7.0F, 1.3, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 4.0F, 1.2, 1.5, WildAnimal::scary));
        goalSelector.addGoal(4, new GlideGoal());
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Las aletas lo sostienen: cae despacio. */
    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 way = getDeltaMovement();
        if (!isInWater() && !onGround() && way.y < -0.08) {
            setDeltaMovement(way.x, way.y * 0.75, way.z);
        }
    }

    private class GlideGoal extends Goal {
        GlideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || random.nextInt(reducedTickDelay(hurtTime > 0 ? 4 : 160)) != 0) {
                return false;
            }
            // Tiene que haber agua donde cae.
            Vec3 way = Vec3.directionFromRotation(0.0F, getYRot());
            for (int i = 1; i <= 6; i++) {
                BlockPos ahead = BlockPos.containing(getX() + way.x * i, getY(), getZ() + way.z * i);
                if (!level().getFluidState(ahead).is(FluidTags.WATER)) {
                    return false;
                }
            }
            return level().isEmptyBlock(blockPosition().above()) || level().isEmptyBlock(blockPosition().above(2));
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            Vec3 way = Vec3.directionFromRotation(0.0F, getYRot());
            setDeltaMovement(way.x * 0.55, 0.62, way.z * 0.55);
            hasImpulse = true;
            playSound(SoundEvents.DOLPHIN_JUMP, 0.4F, 1.6F);
        }
    }
}
