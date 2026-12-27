package io.github.yol17.finalera.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Nautiloideo de concha recta. Flota despacio cerca del fondo buscando trilobites; si lo molestan, sale disparado para atrás. */
public class Orthocone extends WaterFauna {
    private int jet;

    public Orthocone(EntityType<? extends Orthocone> type, Level level) {
        super(type, level, 0.45);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.45).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 30));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Trilobite.class, 200, true, false, prey -> prey instanceof Trilobite trilobite && !trilobite.isLow()));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // Enroscado no lo puede abrir: lo deja.
        if (getTarget() instanceof Trilobite trilobite && trilobite.isLow()) {
            setTarget(null);
        }
        if (jet > 0) {
            jet--;
            navigation.stop();
            Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-0.16);
            setDeltaMovement(getDeltaMovement().add(back.x, 0.01, back.z));
            Vec3 mouth = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.9)).add(0.0, getBbHeight() * 0.5, 0.0);
            ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, mouth.x, mouth.y, mouth.z, 6, 0.15, 0.15, 0.15, 0.05);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide && isInWater() && source.getEntity() != null) {
            // Le da la cara al que lo atacó, así el chorro lo aleja.
            Vec3 away = source.getEntity().position().subtract(position());
            setYRot((float) (Mth.atan2(away.z, away.x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = yHeadRot = getYRot();
            jet = 14;
            setTarget(null);
            playSound(SoundEvents.SQUID_SQUIRT, 0.8F, 1.3F);
        }
        return hurt;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + random.nextFloat() * 0.1F;
    }
}
