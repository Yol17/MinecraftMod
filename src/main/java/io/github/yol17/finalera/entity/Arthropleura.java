package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModBlocks;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** El milpiés gigante. Come helechos y no busca pelea: primero se alza para avisar, y recién después embiste. Lastimado, se enrosca. */
public class Arthropleura extends WildAnimal {
    private int curled;
    private int curlRest;

    public Arthropleura(EntityType<? extends Arthropleura> type, Level level) {
        super(type, level, Motion.land(0.18), "attack", "warn", "eat");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 0.18).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.ARMOR, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.ATTACK_KNOCKBACK, 1.4).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.7, true));
        goalSelector.addGoal(2, new WarnGoal());
        goalSelector.addGoal(4, new EatGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public String pose() {
        return isLow() ? "curl" : null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return super.hurt(source, amount);
        }
        boolean hit = super.hurt(source, isLow() ? amount * 0.15F : amount);
        if (hit && isAlive() && !isLow() && curlRest <= 0 && getHealth() < getMaxHealth() * 0.45F) {
            curled = 100;
            curlRest = 500;
            navigation.stop();
            setTarget(null);
            setLow(true);
            playSound(SoundEvents.ARMADILLO_ROLL, 1.0F, 0.6F);
        }
        return hit;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isLow();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        curlRest--;
        if (isLow() && --curled <= 0) {
            setLow(false);
        }
        // Cada tanto muda la cáscara, y de ahí sale quitina sin lastimarla.
        if (tickCount % 20 == 0 && random.nextInt(900) == 0 && onGround()) {
            shed();
        }
    }

    /** Deja la muda en el suelo. */
    public boolean shed() {
        BlockPos pos = blockPosition();
        BlockState husk = ModBlocks.EXUVIA.get().defaultBlockState();
        if (!level().isEmptyBlock(pos) || !husk.canSurvive(level(), pos)) {
            return false;
        }
        playSound(SoundEvents.ARMADILLO_SCUTE_DROP, 1.0F, 0.7F);
        return level().setBlockAndUpdate(pos, husk);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        // Un topetazo y listo: no persigue hasta matar.
        if (hit && random.nextInt(3) == 0) {
            setTarget(null);
            setLastHurtByMob(null);
        }
        return hit;
    }

    /** Si alguien se le viene encima, se alza y resopla. Si no se corre, embiste. */
    private class WarnGoal extends Goal {
        private Player player;
        private int ticks;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            player = level().getNearestPlayer(getX(), getY(), getZ(), 4.0, entity -> entity instanceof LivingEntity living && scary(living));
            return player != null && hasLineOfSight(player);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 110 && player.isAlive() && distanceToSqr(player) < 30.0 && getTarget() == null;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            navigation.stop();
            lookControl.setLookAt(player, 30.0F, 30.0F);
            yBodyRot = Mth.approachDegrees(yBodyRot, yHeadRot, 6.0F);
            setYRot(yBodyRot);
            if (ticks % 40 == 0) {
                triggerAnim("action", "warn");
                playSound(SoundEvents.CAT_HISS, 1.0F, 0.45F);
            }
            if (++ticks >= 90 && distanceToSqr(player) < 10.0) {
                setTarget(player);
            }
        }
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
        return 0.55F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.9F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.4F, 0.6F);
    }
}
