package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.gas.GasPocket;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Un frasco de gas por el aire. Contra algo duro se rompe y suelta el gas; en el barro o el agua se hunde, burbujea y revienta. */
public class ThrownGasBottle extends ThrowableItemProjectile {
    /** Lo que tarda en reventar desde que se hunde, en ticks. */
    public static final int FUSE = 26;
    private int sunk;

    public ThrownGasBottle(EntityType<? extends ThrownGasBottle> type, Level level) {
        super(type, level);
    }

    public ThrownGasBottle(Level level, LivingEntity thrower) {
        super(ModEntities.GAS_BOTTLE.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.GAS_BOTTLE.get();
    }

    @Override
    public void tick() {
        if (sunk == 0 && level().getFluidState(blockPosition()).isEmpty()) {
            super.tick();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        baseTick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        double top = blockPosition().getY();
        while (!level.getFluidState(BlockPos.containing(getX(), top, getZ())).isEmpty() && top < getY() + 12.0) {
            top++;
        }
        if (sunk++ == 0) {
            playSound(SoundEvents.BOTTLE_EMPTY, 1.0F, 0.6F);
        }
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), top + 0.05, getZ(), 5, 0.5, 0.02, 0.5, 0.02);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), top + 0.1, getZ(), 1, 0.3, 0.02, 0.3, 0.01);
        if (sunk >= FUSE) {
            discard();
            GasPocket.burst(level, new Vec3(getX(), top, getZ()));
        }
    }

    /** Al Pholiderpeton hundido le pasa por al lado: se tiene que hundir con él para que sirva. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof TitanPart part && part.getParent() instanceof TitanPholiderpeton titan && titan.isMud(titan.getX(), titan.getZ()));
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level && !isRemoved()) {
            playSound(SoundEvents.GLASS_BREAK, 1.0F, 1.0F);
            for (BlockPos pos : BlockPos.withinManhattan(BlockPos.containing(hit.getLocation()), 1, 1, 1)) {
                if (level.isEmptyBlock(pos) || level.getBlockState(pos).is(ModBlocks.TITAN_FIRE.get())) {
                    level.setBlockAndUpdate(pos, ModBlocks.SWAMP_GAS.get().defaultBlockState());
                    break;
                }
            }
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Sunk", sunk);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sunk = tag.getInt("Sunk");
    }
}
