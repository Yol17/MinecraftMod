package io.github.yol17.finalera.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.level.Level;

/** El tiburón del yunque. Los machos llevan en el lomo una columna que termina en una chapa llena de dentículos. */
public class Stethacanthus extends WaterHunter {
    private static final EntityDataAccessor<Boolean> MALE = SynchedEntityData.defineId(Stethacanthus.class, EntityDataSerializers.BOOLEAN);

    public Stethacanthus(EntityType<? extends Stethacanthus> type, Level level) {
        super(type, level, 1.05, 120);
        if (!level.isClientSide) {
            entityData.set(MALE, random.nextBoolean());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 1.05).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MALE, true);
    }

    public boolean isMale() {
        return entityData.get(MALE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", isMale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Male")) {
            entityData.set(MALE, tag.getBoolean("Male"));
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new AvoidEntityGoal<>(this, Edestus.class, 9.0F, 1.2, 1.6));
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Iniopteryx || prey instanceof Tullimonstrum || prey instanceof Goniatite shell && !shell.isShut();
    }
}
