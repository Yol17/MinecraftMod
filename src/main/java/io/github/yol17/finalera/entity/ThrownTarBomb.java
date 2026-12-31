package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.block.TarPuddleBlock;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Una vasija de brea por el aire: donde cae deja un charco pegajoso. */
public class ThrownTarBomb extends ThrowableItemProjectile {
    public ThrownTarBomb(EntityType<? extends ThrownTarBomb> type, Level level) {
        super(type, level);
    }

    public ThrownTarBomb(Level level, LivingEntity thrower) {
        super(ModEntities.TAR_BOMB.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.TAR_BOMB.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level && !isRemoved()) {
            BlockPos at = hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : BlockPos.containing(hit.getLocation());
            TarPuddleBlock.splash(level, at, isOnFire());
            playSound(SoundEvents.SLIME_BLOCK_BREAK, 1.0F, 0.6F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ModItems.TAR.toStack()), getX(), getY() + 0.2, getZ(), 30, 0.6, 0.2, 0.6, 0.12);
            discard();
        }
    }

    /** Es del jugador: en el campo de un titán, donde los animales están callados, se tiene que oír igual. */
    @Override
    public SoundSource getSoundSource() {
        return SoundSource.PLAYERS;
    }
}
