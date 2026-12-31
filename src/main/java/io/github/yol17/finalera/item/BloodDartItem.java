package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Sangre de un animal vivo. Guarda de cuál es (ANIMAL) y cuánta hay (GENOME), para la clonación nueva. */
public class BloodDartItem extends Item {
    public BloodDartItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (stack.has(ModDataComponents.ANIMAL.get())) {
            lines.add(BuiltInRegistries.ENTITY_TYPE.get(stack.get(ModDataComponents.ANIMAL.get())).getDescription().copy().withStyle(ChatFormatting.GREEN));
        }
        lines.add(Component.translatable("tooltip.finalera.blood_dart", stack.getOrDefault(ModDataComponents.GENOME.get(), 0)).withStyle(ChatFormatting.RED));
        lines.add(Component.translatable("tooltip.finalera.not_yet").withStyle(ChatFormatting.GRAY));
    }
}
