package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Araña que caza al acecho: se aplasta contra el suelo y salta si pasa algo cerca. Agachado no te nota. */
public class Arthrolycosa extends WallCrawler {
    public Arthrolycosa(EntityType<? extends Arthrolycosa> type, Level level) {
        super(type, level, Motion.land(0.22), "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.35F));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, false));
        // Entre acecho y acecho pasa poco tiempo: ahí se decide si trepa.
        goalSelector.addGoal(3, new WallGoal(150));
        goalSelector.addGoal(4, new AmbushGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, player -> isLow() && scary(player) && distanceToSqr(player) < 12.0));
    }

    @Override
    public float press() {
        return 10.7F;
    }

    @Override
    public String pose() {
        return isLow() ? "hide" : null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        // No persigue: si se le escapa, vuelve a esperar.
        if (target != null && distanceToSqr(target) > 64.0) {
            setTarget(null);
        }
    }

    /** Quieta y aplastada, a la espera. */
    private class AmbushGoal extends Goal {
        private int left;

        AmbushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && onGround() && !isInWater() && random.nextInt(reducedTickDelay(70)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && getTarget() == null && hurtTime == 0;
        }

        @Override
        public void start() {
            left = reducedTickDelay(600 + random.nextInt(900));
            navigation.stop();
            setLow(true);
        }

        @Override
        public void tick() {
            left--;
        }

        @Override
        public void stop() {
            setLow(false);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.7F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }
}
