package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Cazador pesado y lento que también come carroña: si hay carne tirada, va primero a eso. */
public class Limnoscelis extends WildAnimal {
    private int full;

    public Limnoscelis(EntityType<? extends Limnoscelis> type, Level level) {
        super(type, level, Motion.land(0.17), "attack", "eat");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 36.0).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ScavengeGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5, true));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, player -> full <= 0 && scary(player) && distanceToSqr(player) < 49.0));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WildAnimal.class, 500, true, false, prey -> full <= 0 && (prey instanceof Ianthasaurus || prey instanceof Ianthodon)));
    }

    public boolean isFull() {
        return full > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        full--;
        if (getTarget() != null && distanceToSqr(getTarget()) > 196.0) {
            setTarget(null);
        }
    }

    /** Va hasta la carne tirada y se la come. Lleno, no ataca por un buen rato. */
    private class ScavengeGoal extends Goal {
        private ItemEntity meal;
        private int chewing;

        ScavengeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (full > 0 || random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }
            meal = null;
            for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(14.0, 5.0, 14.0), item -> item.getItem().is(ItemTags.MEAT))) {
                if (meal == null || distanceToSqr(item) < distanceToSqr(meal)) {
                    meal = item;
                }
            }
            return meal != null;
        }

        @Override
        public boolean canContinueToUse() {
            return meal != null && meal.isAlive() && full <= 0 && distanceToSqr(meal) < 400.0;
        }

        @Override
        public void start() {
            chewing = 0;
            setTarget(null);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            lookControl.setLookAt(meal);
            if (distanceToSqr(meal) > 3.2) {
                if (tickCount % 10 == 0) {
                    navigation.moveTo(meal, 1.4);
                }
                return;
            }
            navigation.stop();
            if (chewing++ == 0) {
                triggerAnim("action", "eat");
            }
            if (chewing % 10 == 5) {
                playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.6F);
            }
            if (chewing >= 45) {
                meal.getItem().shrink(1);
                if (meal.getItem().isEmpty()) {
                    meal.discard();
                }
                heal(6.0F);
                full = 1800;
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + (random.nextFloat() - 0.5F) * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }
}
