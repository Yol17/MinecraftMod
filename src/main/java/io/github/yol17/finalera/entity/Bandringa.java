package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Tiburón chico con hocico de cuchara, que revolvía el fondo de los ríos. */
public class Bandringa extends WaterFauna {
    public Bandringa(EntityType<? extends Bandringa> type, Level level) {
        super(type, level, 0.8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.8);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Orthacanthus.class, 7.0F, 1.3, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 4.0F, 1.2, 1.5, WildAnimal::scary));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }
}
