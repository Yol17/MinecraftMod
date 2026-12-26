package io.github.yol17.finalera.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Pez largo como una anguila, erizado de púas con forma de pluma. No caza a nadie, pero no hay que tocarlo. */
public class Listracanthus extends WaterFauna {
    public Listracanthus(EntityType<? extends Listracanthus> type, Level level) {
        super(type, level, 0.6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.MOVEMENT_SPEED, 0.6).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Pegarle con la mano o con algo corto es clavarse las espinas. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.isDirect() && source.getEntity() instanceof LivingEntity attacker) {
            attacker.hurt(damageSources().thorns(this), 3.0F);
        }
        return hurt;
    }

    @Override
    public void playerTouch(Player player) {
        super.playerTouch(player);
        if (!level().isClientSide && isAlive()) {
            player.hurt(damageSources().thorns(this), 2.0F);
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + random.nextFloat() * 0.1F;
    }
}
