package io.github.yol17.finalera.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import software.bernie.geckolib.animation.AnimatableManager;

/** Anfibio chico de las orillas. Anda en grupos, canta y se tira al agua si alguien se acerca. */
public class Amphibamus extends WildAnimal implements AirBreather {
    /** Cuántos ticks aguanta abajo del agua. */
    private static final int LUNGS = 1500;

    public Amphibamus(EntityType<? extends Amphibamus> type, Level level) {
        super(type, level, Motion.land(0.15), "attack", "breathe");
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.MOVEMENT_SPEED, 0.15);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new DivingGoal<>(this));
        goalSelector.addGoal(1, new BreatheGoal<>(this));
        goalSelector.addGoal(1, new DiveGoal());
        goalSelector.addGoal(2, new PanicGoal(this, 2.0));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 4.0F, 1.3, 1.7, WildAnimal::scary));
        goalSelector.addGoal(5, new CompanyGoal());
        goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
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
        return isEyeInFluid(FluidTags.WATER) && getAirSupply() < LUNGS * 0.4F;
    }

    @Override
    public void breathed() {
        setAirSupply(LUNGS);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        motion().register(this, controllers, true, false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FROG_AMBIENT;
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
        return 1.5F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }
}
