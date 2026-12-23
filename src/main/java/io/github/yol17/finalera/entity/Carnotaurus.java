package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Depredador solitario. Embiste en línea recta y dobla mal: si choca contra algo, queda aturdido. */
public class Carnotaurus extends Dinosaur implements PlayerRideableJumping {
    public static final int CHARGE_TICKS = 36;
    public static final int STUN_TICKS = 100;
    private static final int CHARGE_COOLDOWN = 140;
    private static final int RIDER_CHARGE_TICKS = 16;
    private static final int RIDER_COOLDOWN = 60;
    private static final double CHARGE_SPEED = 0.62;

    private int chargeTicks;
    private float chargeYaw;
    private int chargeCooldown;
    private int stunTicks;
    private int riderCharge;
    private int riddenTicks;

    public Carnotaurus(EntityType<? extends Carnotaurus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 9.0).add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public Species species() {
        return Species.CARNOTAURUS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.CARNOTAURUS_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 60.0;
    }

    @Override
    protected boolean isMountSpecies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(4, new WarnGoal(14.0));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new FollowGoal(1.3, 11.0F, 5.0F));
        // Solitario: mantiene lejos a los otros de su especie.
        goalSelector.addGoal(7, new PersonalSpaceGoal(18.0, 1.1));
        goalSelector.addGoal(7, new SleepGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false, this::isPrey));
    }

    /** Con hambre caza animales más chicos, aunque sea un clon bien criado: el instinto no se apaga. */
    private boolean isPrey(LivingEntity target) {
        return getFood() < 50 && !isBaby() && !isOrderedToSit() && !(target instanceof Carnotaurus)
                && target.getBbWidth() < 1.5F && !isFamily(target);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        setFood(getFood() + 60);
        heal(8.0F);
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.6F);
        return super.killedEntity(level, victim);
    }

    /** El hocico llega más lejos que el cuerpo. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(1.2, 0.0, 1.2);
    }

    // --- embestida ---

    public boolean isCharging() {
        return chargeTicks > 0;
    }

    public boolean isStunned() {
        return getAction() == Action.STUN;
    }

    /** Sale corriendo hacia ese ángulo y ya no puede corregir. */
    public void startCharge(float yaw) {
        chargeYaw = yaw;
        chargeTicks = CHARGE_TICKS;
        chargeCooldown = CHARGE_COOLDOWN;
        navigation.stop();
        setAction(Action.CHARGE);
        playSound(SoundEvents.RAVAGER_ROAR, 1.4F, 0.8F);
    }

    private void stun() {
        chargeTicks = 0;
        stunTicks = STUN_TICKS;
        setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
        navigation.stop();
        setTarget(null);
        setAction(Action.STUN);
        playSound(SoundEvents.RAVAGER_STUNNED, 1.4F, 0.9F);
    }

    /** Aturdido no piensa ni se mueve. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isStunned();
    }

    @Override
    public void aiStep() {
        if (chargeCooldown > 0) {
            chargeCooldown--;
        }
        if (level() instanceof ServerLevel server) {
            if (stunTicks > 0) {
                if (stunTicks % 10 == 0) {
                    Vec3 head = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(1.4));
                    server.sendParticles(ParticleTypes.CRIT, head.x, getY() + getBbHeight(), head.z, 6, 0.4, 0.2, 0.4, 0.05);
                }
                if (--stunTicks == 0) {
                    setAction(Action.NONE);
                }
            } else if (isStunned()) {
                setAction(Action.NONE);
            }
            if (chargeTicks > 0) {
                setYRot(chargeYaw);
                yBodyRot = yHeadRot = chargeYaw;
                Vec3 push = Vec3.directionFromRotation(0.0F, chargeYaw).scale(CHARGE_SPEED);
                setDeltaMovement(push.x, getDeltaMovement().y, push.z);
            }
        }
        super.aiStep();
        if (!level().isClientSide && chargeTicks > 0) {
            trample();
            if (horizontalCollision && chargeTicks < CHARGE_TICKS - 1) {
                stun();
            } else if (--chargeTicks == 0) {
                setAction(Action.NONE);
            }
        }
    }

    /** Se lleva por delante lo que tenga adelante. */
    private void trample() {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.4F;
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0, 0.0, 1.0))) {
            if (victim != this && !hasPassenger(victim) && !isFamily(victim) && victim.hurt(damageSources().mobAttack(this), damage)) {
                victim.knockback(1.6, getX() - victim.getX(), getZ() - victim.getZ());
                if (victim.isDeadOrDying()) {
                    setFood(getFood() + 60);
                }
            }
        }
    }

    private class ChargeGoal extends Goal {
        private static final int WINDUP = 18;
        private int windup;

        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || isBaby() || chargeCooldown > 0 || !onGround() || !hasLineOfSight(target)) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 42.0 && distance < 400.0 && Math.abs(target.getY() - getY()) < 2.5;
        }

        @Override
        public boolean canContinueToUse() {
            return !isStunned() && (isCharging() || windup > 0 && getTarget() != null);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            windup = WINDUP;
            navigation.stop();
            setAction(Action.WARN);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (windup > 0 && target != null) {
                getLookControl().setLookAt(target, 40.0F, 30.0F);
                float yaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX()) * 180.0 / Math.PI) - 90.0F;
                setYRot(yaw);
                yBodyRot = yaw;
                if (--windup == 0) {
                    startCharge(yaw);
                }
            }
        }

        @Override
        public void stop() {
            windup = 0;
            if (getAction() == Action.WARN) {
                setAction(Action.NONE);
            }
        }
    }

    // --- montura de guerra: saltar es embestir ---

    @Override
    public boolean canJump() {
        return isRideable() && chargeCooldown == 0;
    }

    @Override
    public void onPlayerJump(int power) {
        beginRiderCharge();
    }

    @Override
    public void handleStartJump(int power) {
        beginRiderCharge();
        setAction(Action.CHARGE);
        playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.8F);
    }

    @Override
    public void handleStopJump() {
    }

    private void beginRiderCharge() {
        riderCharge = RIDER_CHARGE_TICKS;
        chargeCooldown = RIDER_COOLDOWN;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        // Espera a que se vaya el cartel de Minecraft que explica cómo bajarse.
        if (!level().isClientSide && ++riddenTicks == 70) {
            player.displayClientMessage(Component.translatable("message.finalera.charge_hint", Component.keybind("key.jump")), true);
        }
        if (riderCharge > 0) {
            riderCharge--;
            if (isControlledByLocalInstance()) {
                Vec3 push = Vec3.directionFromRotation(0.0F, getYRot()).scale(0.85);
                setDeltaMovement(push.x, getDeltaMovement().y, push.z);
            }
            if (!level().isClientSide) {
                trample();
                if (riderCharge == 0) {
                    setAction(Action.NONE);
                }
            }
        }
    }

    @Override
    protected void removePassenger(net.minecraft.world.entity.Entity passenger) {
        super.removePassenger(passenger);
        riderCharge = 0;
        riddenTicks = 0;
        if (!level().isClientSide && getAction() == Action.CHARGE && chargeTicks == 0) {
            setAction(Action.NONE);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() || isStunned() ? null : isBaby() ? SoundEvents.FOX_AMBIENT : SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.85F;
    }
}
