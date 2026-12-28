package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** El gran cazador del bosque muerto. No ataca de frente: si lo mirás se queda lejos y resopla; si le das la espalda, se acerca. */
public class Ophiacodon extends WildAnimal {
    private int chase = 220;
    private int rest;
    private int bites;

    public Ophiacodon(EntityType<? extends Ophiacodon> type, Level level) {
        super(type, level, Motion.land(0.2), "attack", "warn");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 36.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.ARMOR, 2.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.75, true));
        goalSelector.addGoal(2, new StalkGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, WildAnimal.class, 500, true, false, prey -> rest <= 0 && (prey instanceof Desmatodon || prey instanceof Petrolacosaurus || prey instanceof Ianthasaurus)));
    }

    @Override
    protected int hugeOnes() {
        return 8;
    }

    /** Si ese jugador lo tiene a la vista. */
    public boolean watchedBy(Player player) {
        Vec3 toward = position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 view = player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
        return view.dot(toward) > 0.45 && player.hasLineOfSight(this);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        rest--;
        if (getTarget() != null && --chase <= 0) {
            giveUp();
        } else if (getTarget() == null) {
            chase = 220;
        }
    }

    private void giveUp() {
        bites = 0;
        chase = 220;
        rest = 240;
        setTarget(null);
        setLastHurtByMob(null);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player && ++bites >= 2) {
            giveUp();
        }
        return hit;
    }

    /** Sigue al jugador a distancia y espera a que se descuide. */
    private class StalkGoal extends Goal {
        private Player player;
        private int ticks;

        StalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (rest > 0 || getTarget() != null) {
                return false;
            }
            player = level().getNearestPlayer(getX(), getY(), getZ(), 20.0, entity -> entity instanceof LivingEntity living && scary(living));
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && rest <= 0 && player.isAlive() && distanceToSqr(player) < 676.0;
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
            ticks++;
            lookControl.setLookAt(player, 30.0F, 30.0F);
            double distance = distanceTo(player);
            if (!watchedBy(player)) {
                if (distance < 6.0 && hasLineOfSight(player)) {
                    setTarget(player);
                    playSound(SoundEvents.RAVAGER_ROAR, 0.7F, 1.5F);
                } else if (ticks % 10 == 0) {
                    navigation.moveTo(player, 1.25);
                }
                return;
            }
            if (distance < 8.0) {
                if (ticks % 10 == 0) {
                    Vec3 back = position().add(position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().scale(6.0));
                    navigation.moveTo(back.x, back.y, back.z, 1.2);
                }
            } else if (distance > 15.0) {
                if (ticks % 10 == 0) {
                    navigation.moveTo(player, 1.0);
                }
            } else {
                navigation.stop();
                if (ticks % 90 == 1) {
                    triggerAnim("action", "warn");
                    playSound(SoundEvents.CAT_HISS, 1.0F, 0.5F);
                }
            }
        }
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
        return 1.5F + (random.nextFloat() - 0.5F) * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }
}
