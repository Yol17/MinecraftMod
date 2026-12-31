package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.Titan;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/** Escudo con escamas de Megalichthys: el animal que lo choca sale rebotado. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class ScaleShieldItem extends ShieldItem {
    /** Lo que tarda en poder levantarse otra vez después del golpe de un titán, en ticks. */
    public static final int STAGGER = 100;

    public ScaleShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack shield, ItemStack repair) {
        return repair.is(ModItems.HARD_SCALE.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.scale_shield").withStyle(ChatFormatting.GOLD));
    }

    /** Contra un titán, cualquier escudo frena solo la mitad y queda abajo unos segundos: la pelea no se gana escondido atrás. */
    @SubscribeEvent
    public static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity holder = event.getEntity();
        if (!event.getBlocked() || holder.level().isClientSide) {
            return;
        }
        ItemStack shield = holder.getUseItem();
        if (event.getDamageSource().getEntity() instanceof Titan) {
            event.setBlockedDamage(event.getBlockedDamage() * 0.5F);
            if (holder instanceof Player player) {
                player.getCooldowns().addCooldown(shield.getItem(), STAGGER);
                player.stopUsingItem();
                player.level().broadcastEntityEvent(player, (byte) 30);
            }
        } else if (shield.getItem() instanceof ScaleShieldItem && event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker) {
            attacker.knockback(1.3, holder.getX() - attacker.getX(), holder.getZ() - attacker.getZ());
            attacker.hurtMarked = true;
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
    }
}
