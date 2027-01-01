package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.item.DnaDartItem;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Un dardo de ADN por el aire. Lleno o vacío, cae al lado del animal: hay que ir a buscarlo. */
public class ThrownDart extends ThrowableItemProjectile {
    public ThrownDart(EntityType<? extends ThrownDart> type, Level level) {
        super(type, level);
    }

    public ThrownDart(Level level, LivingEntity thrower) {
        super(ModEntities.DNA_DART.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.DNA_DART.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!level().isClientSide) {
            ItemStack blood = DnaDartItem.draw(hit.getEntity(), getOwner() instanceof Player player ? player : null, DnaDartItem.THROWN, damageSources().thrown(this, getOwner()));
            playSound(blood.isEmpty() ? SoundEvents.ARROW_HIT : SoundEvents.BEE_STING, 0.8F, 0.9F);
            spawnAtLocation(blood.isEmpty() ? ModItems.DNA_DART.toStack() : blood);
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) {
            playSound(SoundEvents.ARROW_HIT, 0.8F, 1.3F);
            spawnAtLocation(ModItems.DNA_DART.toStack());
            discard();
        }
    }

    /** Es del jugador: en el campo de un titán, donde los animales están callados, se tiene que oír igual. */
    @Override
    public SoundSource getSoundSource() {
        return SoundSource.PLAYERS;
    }
}
