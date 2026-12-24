package io.github.yol17.finalera.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Tiburón de agua dulce con cuerpo de anguila. Pega un mordisco, se aleja y da la vuelta. */
public class Orthacanthus extends WaterFauna {
    private int rest;
    private Vec3 retreat;

    public Orthacanthus(EntityType<? extends Orthacanthus> type, Level level) {
        super(type, level, 1.0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 1.0).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.9, true));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false, player -> rest <= 0 && player.isInWater() && distanceToSqr(player) < 100.0));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WaterFauna.class, 600, true, false, prey -> rest <= 0 && !(prey instanceof Orthacanthus)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (--rest == 86 && retreat != null) {
            navigation.moveTo(retreat.x, retreat.y, retreat.z, 1.2);
        }
        LivingEntity target = getTarget();
        if (target != null && !target.isInWater() && level().getFluidState(target.blockPosition()).isEmpty()) {
            setTarget(null);
        }
    }

    /** Muerde lo que tiene adelante del hocico, también un poco más arriba o más abajo. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(0.2, 0.6, 0.2);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            rest = 90;
            setTarget(null);
            setLastHurtByMob(null);
            retreat = position().subtract(target.position()).normalize().scale(9.0).add(position());
            playSound(SoundEvents.DOLPHIN_EAT, 1.0F, 0.6F);
        }
        return hit;
    }
}
