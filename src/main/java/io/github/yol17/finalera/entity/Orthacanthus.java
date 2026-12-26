package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.level.Level;

/** Tiburón de agua dulce con cuerpo de anguila. */
public class Orthacanthus extends WaterHunter {
    public Orthacanthus(EntityType<? extends Orthacanthus> type, Level level) {
        super(type, level, 1.0, 90);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 1.0).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new AvoidEntityGoal<>(this, Strepsodus.class, 7.0F, 1.2, 1.6));
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Tullimonstrum || prey instanceof Bandringa;
    }
}
