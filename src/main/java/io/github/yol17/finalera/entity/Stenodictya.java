package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** Pariente del Mazothairos, con seis alas manchadas. Es la presa preferida de la Meganeura. */
public class Stenodictya extends Mazothairos {
    public Stenodictya(EntityType<? extends Stenodictya> type, Level level) {
        super(type, level, "eat");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.5);
    }

}
