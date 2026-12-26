package io.github.yol17.finalera.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** El tiburón Godzilla: dos metros, y dos espinas enormes en el lomo. */
public class Dracopristis extends WaterHunter {
    public Dracopristis(EntityType<? extends Dracopristis> type, Level level) {
        super(type, level, 0.9, 100);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 28.0).add(Attributes.MOVEMENT_SPEED, 0.9).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Pegarle con la mano o con algo corto es clavarse las espinas. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.isDirect() && source.getEntity() instanceof LivingEntity attacker) {
            attacker.hurt(damageSources().thorns(this), 2.0F);
        }
        return hurt;
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Iniopteryx;
    }

    /** Acecha cerca del fondo: nota menos lejos que otros. */
    @Override
    protected boolean notices(LivingEntity player) {
        return distanceToSqr(player) < 64.0;
    }
}
