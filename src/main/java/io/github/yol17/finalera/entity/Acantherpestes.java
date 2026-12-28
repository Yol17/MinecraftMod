package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Milpiés con púas de la cordillera. Raspa troncos caídos, y si lo molestan se enrosca: el que lo muerde, se pincha. */
public class Acantherpestes extends WildAnimal {
    private static final float PRICK = 2.0F;
    private int curled;
    private int calm;
    private boolean hungry;
    private int meals;

    public Acantherpestes(EntityType<? extends Acantherpestes> type, Level level) {
        super(type, level, Motion.land(0.1), "eat");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new LogGoal());
        goalSelector.addGoal(5, new EatGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    public String pose() {
        return isLow() ? "curl" : null;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isLow();
    }

    public void curlUp() {
        curled = 100;
        if (!isLow()) {
            navigation.stop();
            setLow(true);
            playSound(SoundEvents.ARMADILLO_ROLL, 0.6F, 1.5F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return super.hurt(source, amount);
        }
        boolean ready = isLow();
        boolean hit = super.hurt(source, ready ? amount * 0.4F : amount);
        if (hit && isAlive()) {
            if (ready && source.getDirectEntity() instanceof LivingEntity biter && biter != this && !(biter instanceof Player player && !player.getMainHandItem().isEmpty())) {
                prick(biter);
            }
            curlUp();
        }
        return hit;
    }

    /** Se pincha el que muerde o pega con la mano vacía. Los animales se van y lo dejan tranquilo. */
    private void prick(LivingEntity biter) {
        biter.hurt(damageSources().thorns(this), PRICK);
        if (biter instanceof WildAnimal animal) {
            animal.setTarget(null);
            animal.setLastHurtByMob(null);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        calm--;
        if (tickCount % 5 == 0 && (isLow() || calm <= 0)) {
            // Se asusta del que llega corriendo o parado; agachado se lo puede mirar de cerca.
            boolean near = level().getNearestPlayer(getX(), getY(), getZ(), isLow() ? 4.0 : 2.5, entity -> entity instanceof LivingEntity living && scary(living)) != null;
            if (near && (!isLow() || curled < 20)) {
                curlUp();
            }
        }
        if (isLow() && --curled <= 0) {
            setLow(false);
            calm = 60;
        }
    }

    /** Para las pruebas: que vaya ya a buscar un tronco. */
    public void starve() {
        hungry = true;
    }

    /** Cuántas veces comió de un tronco. */
    public int meals() {
        return meals;
    }

    /** Un tronco tirado: acostado, no uno de pie. */
    public static boolean fallenLog(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.LOGS) && state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y;
    }

    /** Va hasta un tronco caído y lo raspa un rato. */
    private class LogGoal extends Goal {
        private BlockPos log;
        private BlockPos spot;
        private int ticks;
        private int chewing;

        LogGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isLow() || !onGround() || random.nextInt(reducedTickDelay(hungry ? 10 : 300)) != 0) {
                return false;
            }
            log = BlockPos.findClosestMatch(blockPosition(), 10, 3, pos -> fallenLog(level(), pos) && beside(pos) != null).map(BlockPos::immutable).orElse(null);
            if (log == null) {
                return false;
            }
            spot = beside(log);
            return navigation.moveTo(navigation.createPath(spot, 0), 1.0) || blockPosition().equals(spot);
        }

        private BlockPos beside(BlockPos pos) {
            BlockPos best = null;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos near = pos.relative(side);
                if (level().getBlockState(near).getCollisionShape(level(), near).isEmpty() && level().getFluidState(near).isEmpty() && level().getBlockState(near.below()).isSolid()
                        && (best == null || near.distSqr(blockPosition()) < best.distSqr(blockPosition()))) {
                    best = near;
                }
            }
            return best;
        }

        @Override
        public boolean canContinueToUse() {
            return !isLow() && ticks < 400 && chewing < 150 && fallenLog(level(), log);
        }

        @Override
        public void start() {
            ticks = 0;
            chewing = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (chewing == 0) {
                ticks++;
                if (navigation.isDone()) {
                    // El camino se da por terminado un paso antes: el último tramo va derecho.
                    moveControl.setWantedPosition(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
                }
                if (distanceToSqr(spot.getX() + 0.5, getY(), spot.getZ() + 0.5) > 0.12 || Math.abs(getY() - spot.getY()) > 0.6) {
                    return;
                }
                navigation.stop();
            }
            lookControl.setLookAt(log.getX() + 0.5, log.getY() + 0.3, log.getZ() + 0.5);
            // De frente al tronco.
            float toward = (float) (Math.atan2(log.getZ() + 0.5 - getZ(), log.getX() + 0.5 - getX()) * 180.0 / Math.PI) - 90.0F;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), toward, 8.0F));
            yBodyRot = getYRot();
            if (chewing++ % 50 == 0) {
                triggerAnim("action", "eat");
            }
            if (chewing % 12 == 6) {
                playSound(SoundEvents.WOOD_HIT, 0.25F, 1.8F);
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(log)), getX() + (log.getX() + 0.5 - getX()) * 0.5, getY() + 0.2, getZ() + (log.getZ() + 0.5 - getZ()) * 0.5, 4, 0.08, 0.05, 0.08, 0.0);
            }
            if (chewing == 150) {
                meals++;
                hungry = false;
                heal(2.0F);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.12F, 1.3F);
    }
}
