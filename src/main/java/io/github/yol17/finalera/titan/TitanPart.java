package io.github.yol17.finalera.titan;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** Un pedazo de titán: es a lo que se le pega. El cuerpo entero no entra en una sola caja. */
public class TitanPart extends PartEntity<Titan> {
    /** 0 es la cabeza. */
    public final int index;
    private final EntityDimensions size;

    TitanPart(Titan parent, int index, float width, float height) {
        super(parent);
        this.index = index;
        size = EntityDimensions.scalable(width, height);
        refreshDimensions();
        noPhysics = true;
    }

    /** La mueve guardando de dónde venía, para que se vea parejo. */
    void place(Vec3 spot) {
        Vec3 before = position();
        setPos(spot);
        xo = before.x;
        yo = before.y;
        zo = before.z;
        xOld = before.x;
        yOld = before.y;
        zOld = before.z;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean isPickable() {
        return !getParent().isBuried();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getParent().hurtPart(this, source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
