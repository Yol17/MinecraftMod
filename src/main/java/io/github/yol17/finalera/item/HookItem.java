package io.github.yol17.finalera.item;

import io.github.yol17.finalera.titan.TitanMeganeura;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Gancho: se clava donde se apunta y, mientras se mantenga apretado, tira para allá. */
public class HookItem extends Item {
    private static final double REACH = 32.0;
    /** Dónde está clavado el de cada uno. Cliente y servidor llevan su propia cuenta. */
    private static final Map<LivingEntity, Vec3> ANCHORS = Collections.synchronizedMap(new WeakHashMap<>());

    public HookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Arriba o en las patas de la Meganeura, es para agarrarse.
        if (player.getVehicle() instanceof TitanMeganeura) {
            ANCHORS.remove(player);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        TitanMeganeura prey = aimed(player);
        if (prey != null) {
            ANCHORS.remove(player);
            level.playSound(player, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.2F);
            if (!level.isClientSide) {
                prey.mount(player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            level.playSound(player, player.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.6F, 0.7F);
            return InteractionResultHolder.fail(stack);
        }
        ANCHORS.put(player, hit.getLocation().add(Vec3.atLowerCornerOf(((BlockHitResult) hit).getDirection().getNormal()).scale(0.6)));
        level.playSound(player, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.playSound(player, ((BlockHitResult) hit).getBlockPos(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** La Meganeura a la que le apunta, si se le puede clavar y no hay nada en el medio. */
    private static TitanMeganeura aimed(Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(REACH));
        HitResult wall = player.pick(REACH, 1.0F, false);
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        for (TitanMeganeura titan : player.level().getEntitiesOfClass(TitanMeganeura.class, player.getBoundingBox().inflate(REACH + 8.0), TitanMeganeura::canBeHooked)) {
            for (var part : titan.getParts()) {
                // Un poco más grande que el cuerpo: pasa rápido.
                if (part.getBoundingBox().inflate(0.8).clip(from, end).isPresent()) {
                    return titan;
                }
            }
        }
        return null;
    }

    /** Si está apretando el gancho, clavado o no: así se agarra uno de la Meganeura. */
    public static boolean isGripping(LivingEntity user) {
        return user.isUsingItem() && user.getUseItem().getItem() instanceof HookItem;
    }

    /** Si lo tiene clavado en este momento. */
    public static boolean isHooked(LivingEntity user) {
        return ANCHORS.containsKey(user) && user.isUsingItem() && user.getUseItem().getItem() instanceof HookItem;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        Vec3 anchor = ANCHORS.get(user);
        if (anchor == null) {
            return;
        }
        Vec3 way = anchor.subtract(user.position().add(0.0, user.getBbHeight() * 0.6, 0.0));
        double distance = way.length();
        user.resetFallDistance();
        if (distance < 1.6) {
            // Llegó: queda colgado, con un empujoncito para poder subirse.
            user.setDeltaMovement(user.getDeltaMovement().scale(0.4).add(0.0, 0.1, 0.0));
        } else {
            Vec3 pull = way.normalize().scale(Math.min(1.15, 0.35 + distance * 0.09));
            user.setDeltaMovement(user.getDeltaMovement().scale(0.55).add(pull.scale(0.45)).add(0.0, 0.05, 0.0));
        }
        if (level.isClientSide) {
            Vec3 from = user.position().add(0.0, user.getBbHeight() * 0.7, 0.0);
            for (double along = 0.8; along < distance; along += 0.7) {
                Vec3 point = from.add(anchor.subtract(from).scale(along / distance));
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), point.x, point.y, point.z, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        ANCHORS.remove(user);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.hook").withStyle(ChatFormatting.GRAY));
    }
}
