package io.github.yol17.finalera.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Base de los que viven en el agua. */
public abstract class WaterFauna extends WaterAnimal implements Wildlife {
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Motion motion;

    protected WaterFauna(EntityType<? extends WaterFauna> type, Level level, double speed) {
        super(type, level);
        motion = new Motion(this, speed * 0.09, "attack", "breathe");
        setPathfindingMalus(PathType.WATER, 0.0F);
        moveControl = new SwimControl(this);
        lookControl = new SmoothSwimmingLookControl(this, 12);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(input);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group) {
        Build.pick(this, random, 0);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            motion.tick(false);
        }
    }

    @Override
    public void aiStep() {
        if (!isInWater() && onGround() && !isNoAi() && !level().isClientSide) {
            stranded();
        }
        super.aiStep();
        if (!level().isClientSide && !isNoAi()) {
            // La inclinación sale de cómo se está moviendo, y nunca llega a ponerse de punta.
            Vec3 way = getDeltaMovement();
            float pitch = isInWater() ? (float) (-Mth.atan2(way.y, Math.max(way.horizontalDistance(), 0.04)) * Mth.RAD_TO_DEG) : 0.0F;
            setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -35.0F, 35.0F), 3.0F));
        }
    }

    /** Qué hace en seco: coletear para volver al agua. */
    protected void stranded() {
        setDeltaMovement(getDeltaMovement().add((random.nextFloat() - 0.5F) * 0.1F, 0.32, (random.nextFloat() - 0.5F) * 0.1F));
        setOnGround(false);
        hasImpulse = true;
        playSound(SoundEvents.COD_FLOP, getSoundVolume(), getVoicePitch());
    }

    /** Si ese animal está metido en el agua. */
    protected static boolean wet(LivingEntity entity) {
        return entity.isInWater() || entity.level().getFluidState(entity.blockPosition()).is(FluidTags.WATER);
    }

    /** Si en seco queda de costado, como un pez. */
    public boolean flopsAshore() {
        return true;
    }

    /** Solo donde hay lugar para un animal grande. */
    public static boolean canSpawnDeep(EntityType<? extends WaterFauna> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return canSpawn(type, level, reason, pos, random) && level.getFluidState(pos.below(3)).is(FluidTags.WATER);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        return super.doHurtTarget(target);
    }

    public static boolean canSpawn(EntityType<? extends WaterFauna> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return pos.getY() > level.getSeaLevel() - 24 && level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.FISH_SWIM;
    }

    /** El cuerpo es más largo que la caja de choque: sin esto desaparecería al borde de la pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.2);
    }

    @Override
    public Motion motion() {
        return motion;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        motion.register(this, controllers, true, false);
    }
}
