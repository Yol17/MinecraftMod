package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Pariente de los amonites: nada de espaldas, a chorro. Si lo lastiman se mete en la concha y se deja caer. */
public class Goniatite extends WaterFauna {
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(Goniatite.class, EntityDataSerializers.BOOLEAN);
    private int shut;

    public Goniatite(EntityType<? extends Goniatite> type, Level level) {
        super(type, level, 0.5);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHUT, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new ShutGoal());
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, WaterHunter.class, 7.0F, 1.4, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 3.5F, 1.2, 1.6, WildAnimal::scary));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 15));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public boolean isShut() {
        return entityData.get(SHUT);
    }

    @Override
    public String pose() {
        return isShut() ? "hide" : null;
    }

    /** Con la concha cerrada casi nada lo lastima. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean covered = isShut() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        boolean hurt = super.hurt(source, covered ? amount * 0.25F : amount);
        if (hurt && isAlive() && !level().isClientSide && isInWater()) {
            shut = 100;
            entityData.set(SHUT, true);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isShut()) {
            // Suelta el gas y se hunde despacio.
            if (isInWater() && !onGround()) {
                setDeltaMovement(getDeltaMovement().multiply(0.8, 1.0, 0.8).add(0.0, -0.012, 0.0));
            }
            if (--shut <= 0) {
                entityData.set(SHUT, false);
            }
        }
    }

    @Override
    public float getVoicePitch() {
        return 1.5F + random.nextFloat() * 0.2F;
    }

    private class ShutGoal extends Goal {
        ShutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isShut();
        }

        @Override
        public void start() {
            navigation.stop();
        }
    }
}
