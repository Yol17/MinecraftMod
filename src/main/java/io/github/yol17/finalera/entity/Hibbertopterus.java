package io.github.yol17.finalera.entity;

import net.minecraft.world.item.Items;
import net.minecraft.core.particles.BlockParticleOption;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/** Escorpión de agua de dos metros. No nada: camina por el fondo y por la orilla, rastrillando el barro para comer. */
public class Hibbertopterus extends WildAnimal {
    public Hibbertopterus(EntityType<? extends Hibbertopterus> type, Level level) {
        super(type, level, Motion.land(0.16), "attack", "eat");
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        navigation.setCanFloat(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.16).add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.4, true));
        goalSelector.addGoal(4, new RakeGoal());
        // Busca adónde ir casi a su misma altura: más arriba es agua y más abajo, piedra.
        goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0, 60) {
            @Override
            protected Vec3 getPosition() {
                Vec3 spot = null;
                for (int i = 0; i < 4 && spot == null; i++) {
                    spot = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(mob, 10, 2);
                }
                return spot;
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // Lento y sin rencor: a los pocos pasos se olvida.
        if (getTarget() != null && distanceToSqr(getTarget()) > 25.0) {
            setTarget(null);
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public float getPickRadius() {
        return 0.3F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.4F, 0.4F);
    }

    /** Rastrilla el fondo; cada tanto deja arcilla suelta. */
    private class RakeGoal extends Goal {
        private int left;

        RakeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && onGround() && navigation.isDone() && random.nextInt(reducedTickDelay(200)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && hurtTime == 0;
        }

        @Override
        public void start() {
            left = reducedTickDelay(96);
            navigation.stop();
            triggerAnim("action", "eat");
        }

        @Override
        public void tick() {
            left--;
            if (left == reducedTickDelay(48)) {
                triggerAnim("action", "eat");
            }
            if (left % 8 == 0) {
                Vec3 front = position().add(Vec3.directionFromRotation(0.0F, yBodyRot));
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(getOnPos())), front.x, front.y + 0.1, front.z, 6, 0.3, 0.05, 0.3, 0.02);
                playSound(SoundEvents.MUD_HIT, 0.5F, 0.7F);
            }
        }

        @Override
        public void stop() {
            if (left <= 0 && isInWater() && random.nextInt(4) == 0) {
                spawnAtLocation(Items.CLAY_BALL);
            }
        }
    }
}
