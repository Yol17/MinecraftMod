package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Acorazado enano: no huye ni persigue, se agacha y aguanta. Domesticado, atrae a los monstruos que van por su dueño. */
public class Patagopelta extends AnimatedDinosaur {
    public static final int BRACE_TICKS = 60;
    public static final float BRACED_DAMAGE = 0.25F;
    private static final double GUARD_RANGE = 12.0;
    private int braceTicks;

    public Patagopelta(EntityType<? extends Patagopelta> type, Level level) {
        super(type, level, 0.0407, 0.1267, "graze", "warn");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    public Species species() {
        return Species.PATAGOPELTA;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.PATAGOPELTA_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 40.0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new FollowGoal(1.4, 7.0F, 3.0F));
        goalSelector.addGoal(5, new PersonalSpaceGoal(3.5, 1.0));
        goalSelector.addGoal(5, new SleepGoal());
        goalSelector.addGoal(6, new GrazeGoal(ModTags.GRAZEABLE));
        goalSelector.addGoal(7, new HerdGoal(14.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    public boolean isBraced() {
        return getAction() == Action.WARN;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isBraced();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isBaby() || !(source.getEntity() instanceof LivingEntity) || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return super.hurt(source, amount);
        }
        boolean hurt = super.hurt(source, isBraced() ? amount * BRACED_DAMAGE : amount);
        if (hurt && isAlive()) {
            braceTicks = BRACE_TICKS;
            navigation.stop();
            setAction(Action.WARN);
            playSound(SoundEvents.ARMADILLO_ROLL, 1.0F, 0.6F);
            if (source.getDirectEntity() instanceof LivingEntity attacker && attacker != this && !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)) {
                // Le contesta con la cola.
                act("attack");
                attacker.hurt(damageSources().thorns(this), 2.0F);
            }
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        if (isBraced() && --braceTicks <= 0) {
            setAction(Action.NONE);
        }
        if (tickCount % 20 == 0 && isClone() && !isBaby() && getTrust() >= TRUST_FOLLOW && getOwner() != null) {
            for (Monster monster : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(GUARD_RANGE), Mob::isAlive)) {
                if (monster.getTarget() == getOwner()) {
                    monster.setTarget(this);
                }
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.ARMADILLO_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMADILLO_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }
}
