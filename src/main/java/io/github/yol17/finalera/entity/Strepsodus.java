package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Pez de tres metros y medio con colmillos. En el agua turbia no ve: siente lo que se mueve. Quieto no te encuentra,
 * y si estás lastimado te siente desde mucho más lejos.
 */
public class Strepsodus extends WaterHunter implements AirBreather {
    private static final double NEAR = 12.0;
    private static final double BLOOD = 22.0;

    private Player tracked;
    private Vec3 mark = Vec3.ZERO;
    private int still;
    /** También tiene branquias: no se ahoga, pero cada tanto sube a tragar aire, como un pez pulmonado. */
    private int gulp = 600;

    public Strepsodus(EntityType<? extends Strepsodus> type, Level level) {
        super(type, level, 0.95, 130);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 44.0).add(Attributes.MOVEMENT_SPEED, 0.95).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new BreatheGoal<>(this));
    }

    @Override
    public boolean needsAir() {
        return tickCount > gulp && getTarget() == null;
    }

    @Override
    public void breathed() {
        gulp = tickCount + 1800 + random.nextInt(1800);
    }

    /** Para las pruebas. */
    public String state() {
        return "sigue a " + tracked + ", quieto " + still + ", descanso " + rest;
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Orthacanthus || prey instanceof Tullimonstrum || prey instanceof Bandringa;
    }

    @Override
    protected boolean notices(LivingEntity player) {
        double reach = player.getHealth() < player.getMaxHealth() * 0.8F ? BLOOD : NEAR;
        return player == tracked && still == 0 && distanceToSqr(player) < reach * reach;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 != 0) {
            return;
        }
        Player player = level().getNearestPlayer(this, BLOOD);
        if (player != tracked || player == null) {
            tracked = player;
            mark = player == null ? Vec3.ZERO : player.position();
            still = 1;
            return;
        }
        still = player.position().distanceToSqr(mark) < 0.04 ? still + 1 : 0;
        mark = player.position();
        // Tres segundos sin moverse y le pierde el rastro, salvo que ya lo tenga encima.
        if (getTarget() == player && still >= 6 && distanceToSqr(player) > 9.0) {
            setTarget(null);
        }
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }

    @Override
    public float getPickRadius() {
        return 0.6F;
    }
}
