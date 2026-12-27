package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/** Uno de los últimos trilobites. Camina por el fondo y, si algo lo asusta, se enrosca como un bicho bolita. */
public class Trilobite extends WildAnimal {
    private int curled;

    public Trilobite(EntityType<? extends Trilobite> type, Level level) {
        super(type, level, Motion.land(0.14));
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        navigation.setCanFloat(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.14).add(Attributes.ARMOR, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new CurlGoal());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Orthocone.class, 6.0F, 1.3, 1.6));
        goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0, 40));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public String pose() {
        return isLow() ? "curl" : null;
    }

    private void curl() {
        curled = 100;
        setLow(true);
        playSound(SoundEvents.ARMADILLO_ROLL, 0.5F, 1.6F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean covered = isLow() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        boolean hurt = super.hurt(source, covered ? amount * 0.2F : amount);
        if (hurt && isAlive() && !level().isClientSide && !isLow()) {
            curl();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isLow()) {
            if (--curled <= 0) {
                setLow(false);
            }
        } else if (tickCount % 10 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 2.0, entity -> entity instanceof LivingEntity living && scary(living)) != null) {
            curl();
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Aparece en el agua y baja solo hasta el fondo. */
    public static boolean canSpawnSinking(EntityType<? extends Trilobite> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return pos.getY() > level.getSeaLevel() - 30 && level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_EGG_CRACK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.1F, 1.4F);
    }

    private class CurlGoal extends Goal {
        CurlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isLow();
        }

        @Override
        public void start() {
            navigation.stop();
        }
    }
}
