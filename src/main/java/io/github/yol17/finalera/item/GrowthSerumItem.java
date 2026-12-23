package io.github.yol17.finalera.item;

import io.github.yol17.finalera.entity.Dinosaur;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Herramienta de prueba, sin receta: acelera el crecimiento y, en un clon adulto, completa la confianza. */
public class GrowthSerumItem extends Item {
    public GrowthSerumItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Dinosaur dinosaur)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            apply(dinosaur, player.isSecondaryUseActive());
            dinosaur.playSound(SoundEvents.BREWING_STAND_BREW, 1.0F, 1.4F);
            player.displayClientMessage(Component.translatable("message.finalera.status", dinosaur.getTrust(), dinosaur.getFood(),
                    dinosaur.getGenome(), Math.round(dinosaur.getGrowth() * 100)), true);
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Suma un cuarto del crecimiento, o todo de una vez. */
    public static void apply(Dinosaur dinosaur, boolean full) {
        if (dinosaur.isBaby()) {
            dinosaur.setAge(full ? 0 : Math.min(0, dinosaur.getAge() + dinosaur.species().growthTicks / 4));
        } else if (dinosaur.isClone()) {
            dinosaur.addTrust(Dinosaur.MAX_TRUST);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 1; i <= 3; i++) {
            tooltip.add(Component.translatable("tooltip.finalera.growth_serum." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
