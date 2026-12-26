package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** La que se creyó araña gigante, y era un escorpión de agua. Camina por el fondo de las lagunas. */
public class Megarachne extends Hibbertopterus {
    public Megarachne(EntityType<? extends Megarachne> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.16).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    @Override
    public float getVoicePitch() {
        return 1.1F + random.nextFloat() * 0.1F;
    }
}
