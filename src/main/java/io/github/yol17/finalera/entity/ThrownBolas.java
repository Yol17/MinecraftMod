package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Boleadoras en el aire. Al que le pegan en las patas no se mueve por un rato, salvo que sea enorme. */
public class ThrownBolas extends ThrowableItemProjectile {
    private static final int TANGLED = 160;

    public ThrownBolas(EntityType<? extends ThrownBolas> type, Level level) {
        super(type, level);
    }

    public ThrownBolas(Level level, LivingEntity thrower) {
        super(ModEntities.BOLAS.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BOLAS.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide || !(hit.getEntity() instanceof LivingEntity prey)) {
            return;
        }
        if (prey.getBbWidth() > 2.0F) {
            if (getOwner() instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.finalera.bolas_too_big"), true);
            }
        } else {
            prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TANGLED, 9));
            prey.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, TANGLED, 2));
            prey.setDeltaMovement(0.0, prey.getDeltaMovement().y, 0.0);
            playSound(SoundEvents.LEASH_KNOT_PLACE, 1.0F, 0.7F);
        }
        spawnAtLocation(new ItemStack(ModItems.BOLAS.get()));
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) {
            spawnAtLocation(new ItemStack(ModItems.BOLAS.get()));
            discard();
        }
    }

    /** Es del jugador: en el campo de un titán, donde los animales están callados, se tiene que oír igual. */
    @Override
    public SoundSource getSoundSource() {
        return SoundSource.PLAYERS;
    }
}
