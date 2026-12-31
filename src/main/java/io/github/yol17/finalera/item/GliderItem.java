package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Planeador de alas de Meganeura: con él en la mano no se cae, se baja planeando hacia donde se mira. Agachándose se cierra. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class GliderItem extends Item {
    /** Lo que baja por tick, y lo que avanza. */
    private static final double SINK = -0.09;
    private static final double GLIDE = 0.52;

    public GliderItem(Properties properties) {
        super(properties);
    }

    /** En qué mano lo tiene abierto, o nulo si no está planeando. */
    public static InteractionHand hand(Player player) {
        if (player.onGround() || player.isInWaterOrBubble() || player.isInLava() || player.isPassenger() || player.isShiftKeyDown() || player.getAbilities().flying || player.isFallFlying()
                || player.isSpectator() || player.onClimbable()) {
            return null;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof GliderItem) {
                return hand;
            }
        }
        return null;
    }

    /** Corre en los dos lados: el jugador se mueve en el suyo, y el servidor le perdona la caída. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        InteractionHand hand = hand(player);
        // Mientras tira el gancho, manda el gancho.
        if (hand == null || HookItem.isPulled(player)) {
            return;
        }
        Vec3 move = player.getDeltaMovement();
        if (player instanceof ServerPlayer) {
            // La velocidad del jugador la sabe su cliente; acá alcanza con que no se lastime y con gastar el planeador.
            player.resetFallDistance();
            if (player.tickCount % 40 == 0) {
                player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return;
        }
        if (move.y < 0.0) {
            Vec3 way = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(GLIDE);
            // Mirando para abajo se baja más rápido.
            double sink = SINK - Math.max(0.0F, player.getXRot() - 20.0F) * 0.006;
            player.setDeltaMovement(move.x + (way.x - move.x) * 0.09, Math.max(move.y, sink), move.z + (way.z - move.z) * 0.09);
            player.resetFallDistance();
            if (player.isLocalPlayer() && player.tickCount % 30 == 0) {
                player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.4F, 1.2F, false);
            }
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return Ingredient.of(ModItems.MEGANEURA_WING.get()).test(with) || super.isValidRepairItem(stack, with);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.glider").withStyle(ChatFormatting.GOLD));
    }
}
