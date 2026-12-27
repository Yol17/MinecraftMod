package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;

/** El de cabeza de búmeran. Se tapa en el barro del fondo y sube de un envión sobre lo que pasa. Tiene pulmones: cada tanto respira afuera. */
public class Diplocaulus extends WaterFauna implements AirBreather {
    /** Tres minutos abajo del agua. */
    private static final int LUNGS = 3600;
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(Diplocaulus.class, EntityDataSerializers.BOOLEAN);
    private int nextRest;

    public Diplocaulus(EntityType<? extends Diplocaulus> type, Level level) {
        super(type, level, 0.6);
        nextRest = 200 + random.nextInt(600);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.6).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 10.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BURIED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new BreatheGoal<>(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Orthacanthus.class, 6.0F, 1.3, 1.7, prey -> !isBuried()));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.8, true));
        goalSelector.addGoal(4, new BuryGoal());
        goalSelector.addGoal(6, new RandomSwimmingGoal(this, 1.0, 40));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, WaterFauna.class, 60, true, false,
                prey -> (prey instanceof Amphicentrum || prey instanceof Tullimonstrum || prey instanceof Bandringa) && distanceToSqr(prey) < 25.0));
    }

    public boolean isBuried() {
        return entityData.get(BURIED);
    }

    /** Las ganas de taparse, para no esperar. */
    public void sleepy() {
        nextRest = 0;
    }

    @Override
    public String pose() {
        return isBuried() ? "hide" : null;
    }

    @Override
    public int getMaxAirSupply() {
        return LUNGS;
    }

    @Override
    protected int increaseAirSupply(int air) {
        return LUNGS;
    }

    @Override
    public boolean needsAir() {
        return getAirSupply() < LUNGS / 3;
    }

    @Override
    public void breathed() {
        setAirSupply(LUNGS);
    }

    /** Respira aire: fuera del agua no se ahoga. */
    @Override
    protected void handleAirSupply(int airSupply) {
    }

    @Override
    public boolean flopsAshore() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + random.nextFloat() * 0.1F;
    }

    /** Baja al fondo y se queda tapado hasta que lo molestan, pasa una presa o le falta el aire. */
    private class BuryGoal extends Goal {
        private int left;
        private int sinking;

        BuryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return tickCount >= nextRest && isInWater() && !needsAir() && getTarget() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && sinking < 300 && isInWater() && !needsAir() && getTarget() == null && hurtTime == 0
                    && level().getNearestPlayer(getX(), getY(), getZ(), 2.0, entity -> entity instanceof net.minecraft.world.entity.LivingEntity living && WildAnimal.scary(living)) == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            left = 500 + random.nextInt(900);
            sinking = 0;
            navigation.stop();
        }

        @Override
        public void tick() {
            if (onGround()) {
                left--;
                setDeltaMovement(0.0, -0.02, 0.0);
                if (!isBuried()) {
                    entityData.set(BURIED, true);
                }
            } else {
                sinking++;
                setDeltaMovement(getDeltaMovement().x * 0.8, -0.06, getDeltaMovement().z * 0.8);
            }
        }

        @Override
        public void stop() {
            entityData.set(BURIED, false);
            nextRest = tickCount + 400 + random.nextInt(900);
            setDeltaMovement(getDeltaMovement().add(0.0, 0.12, 0.0));
        }
    }
}
